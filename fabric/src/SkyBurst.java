package skyburst;

import java.util.*;
import java.nio.file.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionResult;
import net.minecraft.sounds.SoundEvent;
import static net.minecraft.sounds.SoundEvents.*;
import skyburst.Config.Rule;

public class SkyBurst implements ClientModInitializer {
    static final Path file=FabricLoader.getInstance().getConfigDir().resolve("skyburst.json");
    static Config c=Config.load(file);
    static Minecraft mc;
    static Combo combo=new Combo();
    static boolean debug,open;
    static KeyMapping skip;
    static Object owner,level;
    static final Map<Mob,Long> tracked=new HashMap<>();
    static CombatSignals signals=new CombatSignals();
    static boolean sky;
    static final Map<Rule,Long> cooldown=new HashMap<>();
    static Map<Rule,Integer> totals;
    record Award(Rule rule,ItemStack stack){}
    static final Queue<Award> queue=new ArrayDeque<>();
    static Award active;
    static long start,previewEnd;
    static int preview,step,ticks;
    static long now(){return System.nanoTime()/1000000;}
    static void msg(String s){if(mc.player!=null)mc.player.sendSystemMessage(Component.literal("[SkyBurst] "+s));}
    static void trace(String s){if(debug)msg(s);}
    static void save(){
        try{Files.writeString(file,Config.JSON.toJson(c));}
        catch(Exception e){msg("設定の保存に失敗しました");}
        totals=null;
    }
    static void reset(){
        tracked.clear();signals=new CombatSignals();sky=false;Impact.clear();LocalMusic.fade();cooldown.clear();queue.clear();
        active=null;totals=null;combo=new Combo();ticks=0;previewEnd=0;
    }
    public void onInitializeClient(){
        mc=Minecraft.getInstance();
        skip=KeyMappingHelper.registerKeyMapping(new KeyMapping("SkyBurst / Skip",74,KeyMapping.Category.MISC));
        ClientCommandRegistrationCallback.EVENT.register((d,r)->d.register(literal("skyburst")
            .executes(ctx->{open=true;return 1;})
            .then(literal("bgm").executes(ctx->{
                msg("BGM "+LocalMusic.status());
                msg(LocalMusic.path.toString());return 1;
            }).then(literal("test").executes(ctx->{LocalMusic.preview();return 1;}))
              .then(literal("stop").executes(ctx->{LocalMusic.silence();return 1;})))
            .then(literal("debug").executes(ctx->{debug=!debug;msg("Debug "+debug);return 1;}))
            .then(literal("status").executes(ctx->{msg("enabled="+c.enabled+" combo="+combo.n+"/"+c.max+
                " skyblock="+sky+" tracked="+tracked.size()+" rules="+c.rules.size()+" baseline="+(totals!=null)+" queued="+queue.size());return 1;}))));
        AttackEntityCallback.EVENT.register((player,world,hand,target,hit)->{
            if(world.isClientSide() && player==mc.player && c.enabled && c.combo
                    && target instanceof Mob m && !player.isSpectator() && m.deathTime==0
                    && !m.isInvisibleTo(player) && player.hasLineOfSight(m)){
                if(c.hitMode)kill(now(),"attack");
                else {tracked.put(m,now()+1800);trace("Attack tracked");}
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            try{tick(now());}catch(RuntimeException e){failure(e);}
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyburst","hud"),(g,delta)->{
            try{Hud.draw(g,now());}catch(RuntimeException e){failure(e);}
        });
    }
    static long nextWarning;
    static void failure(Exception e){
        reset();
        if(now()>=nextWarning){nextWarning=now()+30000;System.err.println("[SkyBurst] "+e);}
    }
    static String vanilla(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    static String id(ItemStack s){
        // Remote servers: never read private custom tags for item identification.
        if(!mc.isLocalServer())return vanilla(s);
        var data=s.get(DataComponents.CUSTOM_DATA);
        if(data==null)return vanilla(s);
        var tag=data.copyTag();
        return tag.getCompoundOrEmpty("ExtraAttributes").getStringOr("id",tag.getStringOr("id",vanilla(s)));
    }
    static List<ItemStack> bag(){
        var inv=mc.player.getInventory();
        List<ItemStack> list=new ArrayList<>();
        for(int i=0;i<inv.getContainerSize();i++)if(!inv.getItem(i).isEmpty())list.add(inv.getItem(i));
        return list;
    }
    static void scan(long t){
        Map<Rule,Integer> next=new LinkedHashMap<>();
        Map<Rule,ItemStack> icons=new HashMap<>();
        for(var s:bag()){
            String title=s.getHoverName().getString(), key=id(s), base=vanilla(s);
            for(var r:c.rules)if(r.accepts(title,key,base,mc.isLocalServer())){
                next.merge(r,s.getCount(),Integer::sum);icons.put(r,s);break;
            }
        }
        if(totals!=null)next.forEach((r,n)->{
            if(n>totals.getOrDefault(r,0)&&cooldown.getOrDefault(r,0L)<=t&&queue.size()<16){
                queue.add(new Award(r,icons.get(r).copy()));cooldown.put(r,t+1500);trace("Drop / total "+n);
            }
        });
        totals=next;
    }
    public static void observe(Component text){
        if(c.hitMode||!sky||text==null||!c.enabled||!c.combo||!c.combatAssist)return;
        try{
            if(mc.player!=null&&!mc.player.isSpectator()&&signals.overlay(text.getString(),now()))
                trace("Combat XP");
        }catch(RuntimeException ignored){}
    }
    static boolean isSkyBlock(){
        var server=mc.getCurrentServer();
        if(server==null||mc.level==null)return false;
        var side=mc.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR);
        return side!=null&&CombatSignals.skyblock(server.ip,side.getDisplayName().getString());
    }
    static void kill(long t,String reason){
        boolean reached=combo.hit(t,c);
        trace("Kill / "+reason+" / combo "+combo.n);
        Impact.request(combo.n,reached,t);
    }
    static void tick(long t){
        if(owner!=mc.player||level!=mc.level){
            owner=mc.player;level=mc.level;open=false;reset();
        }
        if(mc.player==null)return;
        if(open){open=false;mc.gui.setScreen(new Settings());}
        while(skip.consumeClick())active=null;
        if(active!=null&&t-start>=active.rule.duration*1000L)active=null;
        if(active==null&&!queue.isEmpty())show(queue.remove(),t);
        if(active!=null)music(t);
        Impact.tick(t);
        if(!c.enabled){LocalMusic.update(0,c);return;}
        int previous=combo.n;
        combo.tick(t,c);
        if(previous>0&&combo.n==0)trace("Combo expired");
        ticks++;
        if(ticks%10==1){
            boolean detected=isSkyBlock();
            if(detected!=sky){
                sky=detected;signals=new CombatSignals();tracked.clear();
                trace("SkyBlock "+sky);
            }
        }
        boolean assist=!c.hitMode&&sky&&c.combatAssist;
        tracked.entrySet().removeIf(e->{
            Mob m=e.getKey();
            if(t>e.getValue()||mc.player.isSpectator()||m.isInvisibleTo(mc.player))return true;
            if(m.deathTime>0&&mc.player.hasLineOfSight(m)){
                if(signals.death(m.getUUID(),t,assist))kill(t,"death");
                return true;
            }
            if(!m.isRemoved())return false;
            if(assist)signals.lost(m.getUUID(),t);
            return true;
        });
        if(assist){
            int extra=signals.resolve(t,c.xpOnly);
            for(int i=0;i<extra;i++)kill(t,"combat XP");
        }else if(ticks%100==0)signals.prune(t);
        Impact.flush(t);
        LocalMusic.update(combo.n,c);
        var screen=mc.gui.screen();
        boolean blocked=screen!=null&&!(screen instanceof net.minecraft.client.gui.screens.ChatScreen);
        if(blocked||ticks<40||!mc.player.isAlive())totals=null;
        else if(c.drops&&!c.rules.isEmpty()&&ticks%5==0)scan(t);
    }
    static void play(SoundEvent s,float pitch,float gain){
        if(c.volume>0)mc.player.playSound(s,gain*c.volume/100f,pitch);
    }
    static void show(Award a,long t){active=a;start=t;step=0;}
    static final float[] notes={1,1.25f,1.5f,2,1.5f,1.67f,2,1.25f,1.5f,2,1.67f,2};
    static final int[] lengths={1,2,3,5,7,12};
    static void music(long t){
        Rule r=active.rule;
        if(!c.lootSound||r.tone==3||step>=lengths[r.rank]||t-start<step*135)return;
        if(step==0&&r.rank>=3&&r.tone==0)play(PLAYER_LEVELUP,1,.6f);
        play((r.tone==2?NOTE_BLOCK_BASS:r.tone==0&&r.rank==5?NOTE_BLOCK_HARP:NOTE_BLOCK_PLING).value(),notes[step++],.75f);
    }
}
