package skyburst;

import java.util.*;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import static net.minecraft.sounds.SoundEvents.*;
import static skyburst.SkyBurst.*;
import static skyburst.Mix.Part;

final class Impact {
    private static final Map<Part,Voice> playing=new EnumMap<>(Part.class);
    private static final Map<Part,Pending> delayed=new EnumMap<>(Part.class);
    private record Pending(Mix.Layer layer,long due){}
    private static int requested;
    private static boolean finish;
    private static long next;
    private static SoundEvent event(Part p){
        return switch(p){
            case DRUM -> NOTE_BLOCK_BASEDRUM.value();
            case BASS -> NOTE_BLOCK_BASS.value();
            case METAL -> ANVIL_LAND;
            case BLAST -> GENERIC_EXPLODE.value();
            case THUNDER -> LIGHTNING_BOLT_THUNDER;
            case BOOM -> WARDEN_SONIC_BOOM;
            case ECHO -> LIGHTNING_BOLT_IMPACT;
            case GROWL -> ENDER_DRAGON_GROWL;
            case BRASS -> UI_TOAST_CHALLENGE_COMPLETE;
            case CHIME -> PLAYER_LEVELUP;
        };
    }
    private static final class Voice extends AbstractTickableSoundInstance {
        final float gain;
        final long born,life;
        Voice(Mix.Layer l,long t){
            super(event(l.part()),SoundSource.PLAYERS,SoundInstance.createUnseededRandom());
            gain=volume=l.gain();pitch=l.pitch();relative=true;
            attenuation=SoundInstance.Attenuation.NONE;
            born=t;life=l.duration();
        }
        public void tick(){
            long left=born+life-now();
            if(left<=0)stop();
            else volume=gain*Math.min(1f,left/Math.min(160f,life*.48f));
        }
    }
    static void clear(){
        if(mc!=null)playing.values().forEach(v->mc.getSoundManager().stop(v));
        playing.clear();delayed.clear();requested=0;finish=false;next=0;
    }
    static void request(int n,boolean first,long t){
        requested=Math.max(n,requested);finish|=first;
    }
    static void preview(int n){
        clear();request(n,n==c.max,now());flush(now());
    }
    static void flush(long t){
        if(requested==0||t<next&&!finish)return;
        for(var layer:Mix.plan(c,requested,finish)){
            // A sustained rumble needn't restart on every hit in a burst.
            Voice old=playing.get(layer.part());
            if(old!=null&&layer.duration()>=300&&t-old.born<210&&!finish)continue;
            delayed.put(layer.part(),new Pending(layer,t+layer.delay()));
        }
        requested=0;finish=false;next=t+90;
        tick(t);
    }
    static void tick(long t){
        if(!c.sound||c.volume==0){
            if(!playing.isEmpty()||!delayed.isEmpty())clear();
            return;
        }
        playing.values().removeIf(Voice::isStopped);
        if(delayed.isEmpty())return;
        var it=delayed.values().iterator();
        while(it.hasNext()){
            var pending=it.next();
            if(t<pending.due())continue;
            it.remove();
            if(t-pending.due()>450)continue;
            var layer=pending.layer();
            try{
                var manager=mc.getSoundManager();
                Voice voice=new Voice(layer,t);
                Voice old=playing.put(layer.part(),voice);
                if(old!=null)manager.stop(old);
                manager.play(voice);
            }catch(RuntimeException ex){trace("Sound unavailable: "+layer.part());}
        }
    }
}
