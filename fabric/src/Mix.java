package skyburst;

import java.util.ArrayList;
import java.util.List;

/** One beat, expressed as independently limited, short-lived voices. */
final class Mix {
    enum Part { DRUM, BASS, METAL, BLAST, THUNDER, BOOM, ECHO, GROWL, BRASS, CHIME }
    record Layer(Part part,float pitch,float gain,int delay,int duration){}
    static List<Layer> plan(Config c,int n,boolean firstMax){
        List<Layer> out=new ArrayList<>(10);
        if(!c.sound||c.volume==0)return out;
        int level=4*n/c.max;
        float progress=(n-1f)/(c.max-1);
        float gain=(c.initial+(c.ceiling-c.initial)*progress)*c.volume/10000f;
        if(gain<=0)return out;
        float pitch=.82f+(c.pitch?.007f*c.rise*progress:0);
        float bass=c.bass/100f;
        out.add(new Layer(Part.DRUM,pitch,.57f*gain,0,210));
        if(bass>0)out.add(new Layer(Part.BASS,.58f+pitch*.17f,(.30f+.05f*level)*bass*gain,0,305));
        out.add(new Layer(Part.METAL,Math.min(2,pitch*1.28f),.24f*gain,0,195));
        if(level>=1&&c.explosions)
            out.add(new Layer(Part.BLAST,level==4?.64f:.83f+pitch*.20f,(.18f+.043f*level)*gain,0,420));
        if(level>=2){
            if(c.thunder)out.add(new Layer(Part.THUNDER,.75f+pitch*.26f,.21f*gain,45,580));
            out.add(new Layer(Part.BOOM,pitch*.94f,.23f*gain,0,400));
        }
        if(level>=3){
            if(c.explosions)out.add(new Layer(Part.ECHO,1.47f,.20f*gain,85,320));
            if(bass>0)out.add(new Layer(Part.GROWL,.65f,.16f*gain*bass,50,480));
        }
        if(level==4&&firstMax){
            out.add(new Layer(Part.BRASS,1.14f,.64f*gain,90,3100));
            out.add(new Layer(Part.CHIME,1.26f,.34f*gain,145,900));
        }
        return out;
    }
}
