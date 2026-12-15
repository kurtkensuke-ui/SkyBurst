package skyburst;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

class Config {
    boolean enabled=true, combo=true, sound=true, pitch=true, animate=true, gauge=true, drops=true, lootSound=true;
    int max=20, seconds=5, volume=70, intensity=80, size=100, opacity=90, x=96, y=10;
    boolean hitMode=false, combatAssist=true, xpOnly=false, explosions=true, thunder=true, bgm=false;
    int initial=70, ceiling=100, rise=85, bass=80, bgmAt=10, bgmVolume=35;
    List<Rule> rules=new ArrayList<>();
    static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static class Rule {
        String name="", id="", label="ITEM GET";
        boolean active=true;
        int rank=1, duration=3, tone;
        boolean accepts(String title,String key,String vanilla,boolean local){
            // Older SkyBlock rules may have only a non-namespaced custom ID.
            if(!local&&!id.isBlank()&&!id.contains(":"))
                return active&&!name.isBlank()&&name.equals(title);
            return matches(title,key,vanilla);
        }
        boolean matches(String title,String key,String vanilla){
            return active && (id.isBlank()?name.equals(title):id.equals(key)||id.equals(vanilla));
        }
    }
    static Config load(Path p){
        try{
            Config c=JSON.fromJson(Files.readString(p),Config.class);
            c.max=Math.clamp(c.max,2,100);
            c.seconds=Math.clamp(c.seconds,1,60);
            c.size=Math.clamp(c.size,50,200);
            c.initial=Math.clamp(c.initial,0,100);
            c.ceiling=Math.clamp(c.ceiling,c.initial,100);
            c.rise=Math.clamp(c.rise,0,150);
            c.bass=Math.clamp(c.bass,0,100);
            c.bgmAt=Math.clamp(c.bgmAt,1,c.max);
            c.bgmVolume=Math.clamp(c.bgmVolume,0,100);
            c.volume=Math.clamp(c.volume,0,100);
            c.intensity=Math.clamp(c.intensity,0,100);
            c.opacity=Math.clamp(c.opacity,5,100);
            c.x=Math.clamp(c.x,0,100);c.y=Math.clamp(c.y,0,100);
            c.rules.removeIf(r->r==null||r.id==null||r.name==null||r.label==null);
            for(Rule r:c.rules){
                r.rank=Math.clamp(r.rank,0,5);r.tone=Math.clamp(r.tone,0,3);
                r.duration=Math.clamp(r.duration,1,15);
            }
            return c;
        }catch(Exception e){return new Config();}
    }
}
class Combo {
    int n;
    long last,peak;
    void tick(long now,Config c){if(now-last>1000L*c.seconds)n=0;}
    boolean hit(long now,Config c){
        tick(now,c);
        boolean reached=n==c.max-1;
        n=Math.min(n+1,c.max);
        last=now;
        if(reached)peak=now+450;
        return reached;
    }
}
