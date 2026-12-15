package skyburst;

import static skyburst.SkyBurst.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import skyburst.Config.Rule;
import java.util.function.IntConsumer;

class Settings extends Screen {
    static final String[] tabs={"General","Combo","Drops","Audio","HUD","Preview"};
    int tab,offset,index,rank=3,n=Math.min(10,c.max),left,top;
    Rule draft;
    boolean dragging;
    double dx,dy;
    Settings(){super(Component.literal("SkyBurst"));}
    public boolean isPauseScreen(){return false;}
    public void removed(){save();}
    void go(int t){tab=t;offset=0;rebuildWidgets();}
    void button(int x,int row,int w,String s,Runnable action){
        addRenderableWidget(Button.builder(Component.literal(s),b->action.run())
            .bounds(left+x,top+row*22,w,20).build());
    }
    void row(int i,String s,Runnable action){button(78,i,214,s,action);}
    void toggle(int i,String s,boolean v,Runnable action){
        row(i,s+"   "+(v?"ON":"OFF"),()->{action.run();reset();rebuildWidgets();});
    }
    void number(int i,String s,int v,int min,int max,int step,IntConsumer set){
        button(78,i,29,"-",()->{set.accept(Math.max(min,v-step));rebuildWidgets();});
        button(109,i,152,s+"   "+v,()->{});
        button(263,i,29,"+",()->{set.accept(Math.min(max,v+step));rebuildWidgets();});
    }
    void field(int i,String label,String value,java.util.function.Consumer<String> change){
        button(78,i,50,label,()->{});
        var box=new EditBox(font,left+130,top+i*22,162,20,Component.literal(label));
        box.setMaxLength(80);box.setValue(value);box.setResponder(change);addRenderableWidget(box);
    }
    void edit(int i,ItemStack item){
        index=i;
        draft=i<0?new Rule():Config.JSON.fromJson(Config.JSON.toJson(c.rules.get(i)),Rule.class);
        if(item!=null){draft.name=item.getHoverName().getString();draft.id=mc.isLocalServer()?id(item):"";}
        go(7);
    }
    protected void init(){
        left=width/2-148;top=height/2-88;
        if(tab==8)return;
        for(int i=0;i<tabs.length;i++){
            int j=i;button(0,i,73,tabs[i],()->go(j));
        }
        button(0,8,73,"保存・終了",this::onClose);
        switch(tab){
            case 0->{
                toggle(0,"全体",c.enabled,()->c.enabled=!c.enabled);
                number(1,"演出強度",c.intensity,0,100,5,v->c.intensity=v);
                row(4,"設定と登録品を初期化",()->go(9));
            }
            case 1->{
                toggle(0,"コンボ",c.combo,()->c.combo=!c.combo);
                number(1,"最大コンボ",c.max,2,100,1,v->{c.max=v;c.bgmAt=Math.min(c.bgmAt,v);reset();});
                number(2,"継続秒数",c.seconds,1,60,1,v->c.seconds=v);
                toggle(3,"アニメーション",c.animate,()->c.animate=!c.animate);
                toggle(4,"ゲージ",c.gauge,()->c.gauge=!c.gauge);
                toggle(7,"HIT 攻撃回数モード",c.hitMode,()->c.hitMode=!c.hitMode);
                if(!c.hitMode)toggle(5,"SkyBlock 消失 + Combat XP",c.combatAssist,()->c.combatAssist=!c.combatAssist);
                if(!c.hitMode&&c.combatAssist)toggle(6,"XP 単独推定 (遠距離・誤検出あり)",c.xpOnly,()->c.xpOnly=!c.xpOnly);
            }
            case 2,6->{
                var items=bag();
                int length=tab==2?c.rules.size():items.size();
                if(tab==2){
                    toggle(0,"獲得通知",c.drops,()->c.drops=!c.drops);
                    row(1,"手動登録",()->edit(-1,null));
                    row(2,"所持品から選択",()->go(6));
                }else row(0,"戻る",()->go(2));
                for(int j=offset;j<Math.min(length,offset+5);j++){
                    int i=j;
                    if(tab==2){
                        Rule r=c.rules.get(i);
                        row(3+i-offset,font.plainSubstrByWidth((r.active?"":"OFF ")+(r.name.isBlank()?r.id:r.name),202),()->edit(i,null));
                    }else row(3+i-offset,font.plainSubstrByWidth(items.get(i).getHoverName().getString(),202),()->edit(-1,items.get(i)));
                }
                button(78,8,105,"<",()->{offset=Math.max(0,offset-5);rebuildWidgets();});
                button(187,8,105,">",()->{if(offset+5<length)offset+=5;rebuildWidgets();});
            }
            case 3->{
                toggle(0,"コンボ音",c.sound,()->c.sound=!c.sound);
                toggle(1,"獲得音",c.lootSound,()->c.lootSound=!c.lootSound);
                toggle(2,"音程変化",c.pitch,()->c.pitch=!c.pitch);
                number(3,"マスター %",c.volume,0,100,5,v->c.volume=v);
                toggle(4,"爆発",c.explosions,()->c.explosions=!c.explosions);
                toggle(5,"雷鳴",c.thunder,()->c.thunder=!c.thunder);
                row(6,"音量・音程・重低音・試聴",()->go(10));
                row(7,"ローカル BGM",()->go(11));
            }
            case 10->{
                number(0,"初期音量 %",c.initial,0,c.ceiling,5,v->c.initial=v);
                number(1,"最大音量 %",c.ceiling,c.initial,100,5,v->c.ceiling=v);
                number(2,"音程上昇率 %",c.rise,0,150,5,v->c.rise=v);
                number(3,"重低音 %",c.bass,0,100,5,v->c.bass=v);
                n=Math.min(n,c.max);
                number(5,"試聴コンボ",n,1,c.max,1,v->n=v);
                row(6,"試聴",()->Impact.preview(n));
                row(7,"MAX 試聴",()->Impact.preview(c.max));
                row(8,"戻る",()->go(3));
            }
            case 11->{
                toggle(0,"BGM",c.bgm,()->c.bgm=!c.bgm);
                number(1,"開始コンボ",c.bgmAt,1,c.max,1,v->c.bgmAt=v);
                number(2,"BGM 音量 %",c.bgmVolume,0,100,5,v->c.bgmVolume=v);
                row(4,"config/skyburst.ogg (Vorbis)",()->{onClose();msg(LocalMusic.path.toString());});
                row(5,"15 秒試聴",()->{onClose();LocalMusic.preview();});
                row(6,"停止",LocalMusic::silence);
                row(8,"戻る",()->go(3));
            }
            case 4->{
                row(0,"ドラッグで移動",()->go(8));
                number(1,"サイズ",c.size,50,200,5,v->c.size=v);
                number(2,"不透明度",c.opacity,5,100,5,v->c.opacity=v);
                row(3,"配置リセット",()->{c.x=96;c.y=10;c.size=100;c.opacity=90;rebuildWidgets();});
            }
            case 5->{
                n=Math.min(n,c.max);
                number(0,"コンボ",n,1,c.max,1,v->n=v);
                row(1,"コンボ再生",()->{onClose();preview=n;previewEnd=now()+2000;Impact.preview(n);});
                row(3,Hud.ranks[rank],()->{rank=(rank+1)%6;rebuildWidgets();});
                row(4,"獲得演出を再生",()->{
                    var r=new Rule();r.rank=rank;var item=mc.player.getMainHandItem();
                    onClose();show(new Award(r,item.isEmpty()?new ItemStack(Items.DIAMOND):item.copy()),now());
                });
            }
            case 7->{
                field(0,"名前",draft.name,v->draft.name=v);
                field(1,"ID",draft.id,v->draft.id=v);
                field(2,"表示文",draft.label,v->draft.label=v);
                row(3,Hud.ranks[draft.rank],()->{draft.rank=(draft.rank+1)%6;rebuildWidgets();});
                number(4,"表示秒数",draft.duration,1,15,1,v->draft.duration=v);
                row(5,"音 / "+new String[]{"Auto","Bell","Bass","Off"}[draft.tone],()->{draft.tone=(draft.tone+1)%4;rebuildWidgets();});
                toggle(6,"有効",draft.active,()->draft.active=!draft.active);
                row(7,"登録・更新",()->{
                    draft.id=draft.id.trim();draft.name=draft.name.trim();
                    if(draft.name.isEmpty()&&draft.id.isEmpty())return;
                    if(index<0)c.rules.add(draft);else c.rules.set(index,draft);
                    reset();save();go(2);
                });
                row(8,index<0?"キャンセル":"削除",()->{if(index>=0)c.rules.remove(index);reset();save();go(2);});
            }
            case 9->{
                row(1,"全設定と登録品を削除する",()->{c=new Config();reset();save();go(0);});
                row(2,"キャンセル",()->go(0));
            }
        }
    }
    public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float f){
        if(tab==8){
            Hud.comboBox(g,Math.min(c.max,12),0);
            g.text(font,"ドラッグで移動 / Esc で保存",width/2-65,height/2,-1);
            return;
        }
        super.extractRenderState(g,x,y,f);
        g.text(font,"SKYBURST   /   "+(tab<6?tabs[tab]:"Settings"),left,top-16,0xffffbf42);
    }
    public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        if(tab!=8)return super.mouseClicked(e,dbl);
        dx=e.x()-(width-c.size)*c.x/100.;dy=e.y()-(height-c.size*.32)*c.y/100.;
        return dragging=dx>=0&&dx<=c.size&&dy>=0&&dy<=c.size*.32;
    }
    public boolean mouseDragged(MouseButtonEvent e,double a,double b){
        if(!dragging)return super.mouseDragged(e,a,b);
        c.x=Math.clamp(Math.round(100*(e.x()-dx)/(width-c.size)),0,100);
        c.y=Math.clamp(Math.round(100*(e.y()-dy)/(height-c.size*.32)),0,100);
        return true;
    }
    public boolean mouseReleased(MouseButtonEvent e){dragging=false;return super.mouseReleased(e);}
}
