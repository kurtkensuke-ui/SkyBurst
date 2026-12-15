package skyburst;
import java.nio.file.*;
public class Test {
    public static void main(String[] args)throws Exception{
        Config c=new Config();
        Combo b=new Combo();
        b.hit(0,c);b.hit(5000,c);assert b.n==2;
        b.tick(10001,c);assert b.n==0;
        c.max=3;
        for(int i=0;i<3;i++)b.hit(11000,c);
        assert b.n==3&&b.peak==11450;
        b.hit(11001,c);assert b.n==1;
        Config.Rule r=new Config.Rule();
        r.name="Gem";assert r.matches("Gem","A","B");
        r.id="X";assert !r.matches("Gem","A","B");
        assert r.matches("Other","X","B")&&r.matches("Other","A","X");
        r.active=false;assert !r.matches("Gem","X","B");
        c.rules.add(r);c.size=500;
        Path p=Files.createTempFile("skyburst",".json");
        try{
            Files.writeString(p,Config.JSON.toJson(c));
            Config copy=Config.load(p);
            assert copy.size==200&&copy.max==3&&copy.rules.getFirst().id.equals("X");
            Files.writeString(p,"{");
            assert Config.load(p).max==20;
        }finally{Files.deleteIfExists(p);}
        for(String name:new String[]{"SkyBurst","Settings","Hud"})
            Class.forName("skyburst."+name,false,Test.class.getClassLoader());
        System.out.println("SkyBurst Fabric checks passed");
    }
}
