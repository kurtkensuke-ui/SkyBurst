package skyburst;
import java.nio.file.*;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
public class Test {
    public static void main(String[] args)throws Exception{
        var requirement=VersionPredicate.parse(args[1]);
        assert args[0].equals("0.161.0+26.2") : "Compile against the minimum supported Fabric API";
        assert requirement.test(Version.parse(args[0]));
        assert requirement.test(Version.parse("0.161.2+26.2"));
        assert !requirement.test(Version.parse("0.160.0+26.2"));
        System.out.println("Fabric API "+args[0]+" accepted by "+args[1]);
        Config c=new Config();
        Combo b=new Combo();
        b.hit(0,c);b.hit(5000,c);assert b.n==2;
        b.tick(10001,c);assert b.n==0;
        c.max=3;
        for(int i=0;i<3;i++)b.hit(11000,c);
        assert b.n==3&&b.peak==11450;
        assert !b.hit(11001,c)&&b.n==3;
        b.tick(16002,c);assert b.n==0;
        assert !b.hit(16003,c)&&!b.hit(16004,c)&&b.hit(16005,c);
        testAudio();testSignals();
        Config.Rule r=new Config.Rule();
        r.name="Gem";assert r.matches("Gem","A","B");
        r.id="X";assert !r.matches("Gem","A","B");
        assert r.matches("Other","X","B")&&r.matches("Other","A","X");
        assert r.accepts("Gem","minecraft:stone","minecraft:stone",false);
        assert !r.accepts("Other","X","minecraft:stone",false);
        r.id="minecraft:stone";
        assert r.accepts("Other","minecraft:stone","minecraft:stone",false);
        r.id="X";
        r.active=false;assert !r.matches("Gem","X","B");
        assert !c.hitMode&&!c.bgm;
        c.hitMode=true;c.bgm=true;c.bgmAt=100;c.bgmVolume=115;
        c.rules.add(r);c.size=500;
        Path p=Files.createTempFile("skyburst",".json");
        try{
            Files.writeString(p,Config.JSON.toJson(c));
            Config copy=Config.load(p);
            assert copy.hitMode&&copy.bgm&&copy.bgmAt==3&&copy.bgmVolume==100;
            assert copy.size==200&&copy.max==3&&copy.rules.getFirst().id.equals("X");
            Files.writeString(p,"{");
            assert Config.load(p).max==20;
        }finally{Files.deleteIfExists(p);}
        for(String name:new String[]{"SkyBurst","Settings","Hud"})
            Class.forName("skyburst."+name,false,Test.class.getClassLoader());
        System.out.println("SkyBurst Fabric checks passed");
    }

    static void testAudio(){
        Config c=new Config();
        for(int max=2;max<=100;max++){
            c.max=max;
            float lastPitch=0,lastGain=0;
            for(int i=1;i<=max;i++){
                var layers=Mix.plan(c,i,true);
                var base=layers.getFirst();
                assert base.pitch()>lastPitch&&base.gain()>lastGain;
                lastPitch=base.pitch();lastGain=base.gain();
                int stage=i*4/max;
                var parts=layers.stream().map(Mix.Layer::part).toList();
                assert parts.contains(Mix.Part.BLAST)==(stage>=1);
                assert parts.contains(Mix.Part.THUNDER)==(stage>=2);
                assert parts.contains(Mix.Part.ECHO)==(stage>=3);
                assert parts.contains(Mix.Part.BRASS)==(stage==4);
                assert layers.size()<=10;
                for(var layer:layers)assert layer.gain()<=1&&layer.pitch()>=.5f&&layer.pitch()<=2;
            }
        }
        assert Mix.plan(c,100,false).stream().noneMatch(l->l.part()==Mix.Part.BRASS);
        c.thunder=c.explosions=false;
        assert Mix.plan(c,100,true).stream().noneMatch(l->switch(l.part()){
            case BLAST,ECHO,THUNDER -> true;default -> false;});
        c.volume=0;assert Mix.plan(c,20,false).isEmpty();
    }
    static void testSignals(){
        assert CombatSignals.skyblock("mc.hypixel.net:25565","§eSKYBLOCK");
        assert !CombatSignals.skyblock("otherhypixel.net","SKYBLOCK");
        assert !CombatSignals.skyblock("mc.hypixel.net","BED WARS");
        String line="❤  §3+23.5 Combat (2,501/5,000)  400✎";
        var a=new CombatSignals();
        var id=java.util.UUID.randomUUID();
        a.lost(id,100);
        assert a.resolve(200,false)==0;
        assert a.overlay(line,400)&&!a.overlay(line,450);
        assert a.resolve(450,false)==1&&!a.death(id,500,true);
        assert !a.overlay("+10 Mining (25%)",600);
        assert a.overlay("+40 Combat (35%)",700);
        assert a.death(java.util.UUID.randomUUID(),750,true);
        assert a.resolve(1500,true)==0;
        assert a.death(java.util.UUID.randomUUID(),2000,true);
        assert a.overlay(line,2100)&&a.resolve(2900,true)==0;
        assert a.overlay("+2 Combat (40%)",3100)&&a.resolve(3900,false)==0;
        assert a.resolve(3900,true)==1&&a.resolve(3950,true)==0;
        a.lost(id,5000);assert a.resolve(6000,true)==0;
        var burst=new CombatSignals();
        for(int i=0;i<30;i++){
            var mob=java.util.UUID.randomUUID();
            assert burst.death(mob,10000,true);
            assert !burst.death(mob,10001,true);
            assert burst.overlay("+10 Combat ("+i+"/100)",10002);
        }
        assert burst.resolve(10800,true)==0;
        var reverse=new CombatSignals();
        assert reverse.overlay(line,100);
        reverse.lost(java.util.UUID.randomUUID(),500);
        assert reverse.resolve(501,false)==1&&reverse.resolve(502,false)==0;
        var chain=new Combo();
        Config c=new Config();
        int finales=0;
        for(int i=0;i<200;i++)if(chain.hit(5000+10*i,c))finales++;
        assert chain.n==20&&finales==1;
        assert !chain.hit(13000,c)&&chain.n==1;
    }
}
