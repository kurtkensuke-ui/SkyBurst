package skyburst;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.*;
import net.minecraft.util.valueproviders.ConstantFloat;
import static skyburst.SkyBurst.*;

/** Stream the local file through the same OpenAL device as Minecraft. */
final class LocalMusic {
    static final Path path=file.resolveSibling("skyburst.ogg").toAbsolutePath().normalize();
    private static Track current;
    private static long previewEnd;
    private static String error;
    private static boolean manualStop;
    static void fade(){
        previewEnd=0;manualStop=false;error=null;
        if(current!=null)current.wanted=false;
    }
    static String status(){
        if(error!=null)return error;
        if(c.volume==0||c.bgmVolume==0)return "SkyBurst の音量が 0 です";
        if(mc.options.getSoundSourceVolume(SoundSource.MASTER)==0)return "Minecraft 主音量が 0 です";
        if(current!=null&&current.wanted&&!current.isStopped())return current.loaded?"再生中":"読み込み中";
        if(manualStop)return "停止中";
        if(!c.enabled||!c.combo||!c.bgm)return "自動再生 OFF";
        return "開始待ち "+combo.n+" / "+c.bgmAt;
    }
    static void preview(){
        fade();
        previewEnd=now()+15000;
        update(combo.n,c);
        msg("BGM "+status());
    }
    static void silence(){
        fade();manualStop=true;
        if(current!=null)current.stopNow();
    }
    static void update(int count,Config config){
        try{
            if(current!=null&&current.problem!=null){
                error=current.problem;current.stopNow();current=null;
                msg(error);previewEnd=0;
            }
            boolean automatic=config.enabled&&config.combo&&config.bgm&&count>=config.bgmAt;
            boolean preview=now()<previewEnd;
            if(!automatic&&!preview){
                if(current!=null)current.wanted=false;
                manualStop=false;
                if(previewEnd==0&&count==0)error=null;
                return;
            }
            if(manualStop||error!=null)return;
            float gain=.8f*config.volume*config.bgmVolume/10000f;
            if(gain<=0||mc.options.getSoundSourceVolume(SoundSource.MASTER)==0){
                if(current!=null)current.wanted=false;
                return;
            }
            if(current==null||current.isStopped()){
                current=new Track(gain);
                if(mc.getSoundManager().play(current)==SoundEngine.PlayResult.NOT_STARTED){
                    current.stopNow();error="Minecraft の音声出力を確認してください";msg(error);
                }
            }else{
                current.wanted=true;current.gain=gain;
            }
        }catch(RuntimeException ex){
            error="BGM の初期化に失敗しました";msg(error);current=null;
        }
    }
    private static final class Track extends AbstractTickableSoundInstance implements FabricSoundInstance {
        float gain;
        boolean wanted=true;
        volatile boolean loaded;
        volatile String problem;
        Track(float gain){
            super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("skyburst","local_music")),
                SoundSource.MASTER,SoundInstance.createUnseededRandom());
            this.gain=volume=gain;relative=true;looping=true;
            attenuation=SoundInstance.Attenuation.NONE;
        }
        public WeighedSoundEvents resolve(SoundManager manager){
            var one=ConstantFloat.of(1);
            sound=new Sound(FabricSoundInstance.EMPTY_SOUND,one,one,1,Sound.Type.FILE,true,false,16);
            var event=new WeighedSoundEvents(identifier,null);
            event.addSound(sound);
            return event;
        }
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary library,Identifier unused,boolean loop){
            return CompletableFuture.supplyAsync(()->{
                try{
                    if(!Files.isRegularFile(path)){
                        problem=Files.exists(path.resolveSibling("skyburst.ogg.ogg"))?
                            "拡張子が重複しています。skyburst.ogg に変更してください":"config/skyburst.ogg が見つかりません";
                        throw new FileNotFoundException();
                    }
                    if(Files.size(path)>128L*1024*1024){
                        problem="OGG が 128 MiB を超えています";throw new IOException();
                    }
                    var in=new BufferedInputStream(Files.newInputStream(path));
                    try{
                        byte[] header=in.readNBytes(36);
                        String type=new String(header,java.nio.charset.StandardCharsets.ISO_8859_1);
                        if(!type.startsWith("OggS")||!type.contains("vorbis")){
                            problem=type.contains("OpusHead")?"Opus を OGG Vorbis に変換してください":"OGG Vorbis 形式を確認してください";
                            throw new IOException();
                        }
                        var stream=new LoopingAudioStream(JOrbisAudioStream::new,
                            new SequenceInputStream(new ByteArrayInputStream(header),in));
                        loaded=true;
                        return stream;
                    }catch(Exception ex){in.close();throw ex;}
                }catch(Exception ex){
                    if(problem==null)problem="OGG を読み込めません。形式と権限を確認してください";
                    throw new CompletionException(ex);
                }
            });
        }
        void stopNow(){stop();mc.getSoundManager().stop(this);}
        public void tick(){
            volume=wanted?gain:Math.max(0,volume-gain/18);
            if(volume<=0)stop();
        }
    }
}
