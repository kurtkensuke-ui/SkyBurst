package skyburst;

import java.io.*;
import java.nio.file.*;
import javax.sound.sampled.*;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.sounds.SoundSource;
import static skyburst.SkyBurst.*;

/** Optional local Vorbis stream. No file or device access on the game thread. */
final class LocalMusic {
    private static volatile float target;
    private static volatile boolean failed;
    private static Thread worker;
    private static boolean latched;
    static void fade(){target=0;latched=false;}
    static void update(int count,Config config){
        if(failed){
            failed=false;
            msg("BGM を再生できません。config/skyburst.ogg と音声出力を確認してください。");
        }
        if(!config.bgm||count<config.bgmAt){fade();return;}
        target=.60f*config.bgmVolume*config.volume/10000f*mc.options.getFinalSoundSourceVolume(SoundSource.MUSIC);
        if(latched||target<=0)return;
        latched=true;
        if(worker==null||!worker.isAlive()){
            Path path=file.resolveSibling("skyburst.ogg");
            worker=Thread.ofPlatform().daemon().name("SkyBurst Vorbis").start(()->stream(path));
        }
    }
    private static void stream(Path path){
        try{
            if(!Files.isRegularFile(path)||Files.size(path)>128L*1024*1024)throw new IOException();
            float gain=0;
            do{
                try(var input=new BufferedInputStream(Files.newInputStream(path));
                    var ogg=new JOrbisAudioStream(input)){
                    var format=ogg.getFormat();
                    if(format.getSampleSizeInBits()!=16||format.isBigEndian()||
                       format.getSampleRate()<8000||format.getSampleRate()>96000||
                       format.getChannels()>2)throw new IOException();
                    try(var line=AudioSystem.getSourceDataLine(format)){
                        int bytes=(int)(format.getSampleRate()/40)*format.getFrameSize();
                        line.open(format,bytes*4);line.start();
                        int frames=0;
                        while(target>0||gain>0){
                            var pcm=ogg.read(bytes);
                            if(!pcm.hasRemaining())break;
                            var data=new byte[pcm.remaining()];
                            pcm.get(data);
                            gain=scale(data,gain,target,format.getSampleRate()*format.getChannels());
                            line.write(data,0,data.length);frames+=data.length/format.getFrameSize();
                        }
                        line.drain();
                        if(target>0&&frames<format.getSampleRate()/4)throw new IOException();
                    }
                }
            }while(target>0);
        }catch(Exception|LinkageError ex){failed=true;}
    }
    static float scale(byte[] pcm,float gain,float to,float rate){
        float step=1/(rate*(to>gain?.25f:1.5f));
        for(int i=0;i+1<pcm.length;i+=2){
            gain+=Math.clamp(to-gain,-step,step);
            int sample=(short)((pcm[i]&255)|(pcm[i+1]<<8));
            int v=Math.round(sample*gain);
            pcm[i]=(byte)v;pcm[i+1]=(byte)(v>>8);
        }
        return gain;
    }
}
