const defaults={enabled:true,combo:true,max:20,seconds:5,sound:true,volume:70,pitch:true,animate:true,gauge:true,x:96,y:10,size:100,opacity:90,intensity:80,drops:true,lootSound:true}
const limits={max:[2,100],seconds:[1,60],volume:[0,100],x:[0,100],y:[0,100],size:[50,200],opacity:[5,100],intensity:[0,100],rank:[0,5],duration:[1,15],tone:[0,3]}
const rule={name:"",id:"",rank:1,duration:3,tone:0,label:"ITEM GET",active:true}
const ranks=["COMMON","RARE","EPIC","LEGENDARY","MYTHIC","RNGESUS"]
const tones=["Auto","Bell","Bass","Off"]
function clamp(n,a,b){return Math.max(a,Math.min(n,b))}
function clean(src,base){
    let out={}
    Object.keys(base).forEach(k=>{
        let v=src && src[k], d=base[k]
        if(typeof v!==typeof d)v=d
        if(typeof d==="number")v=isFinite(v)?clamp(Math.round(v),limits[k][0],limits[k][1]):d
        if(typeof d==="string")v=v.trim().slice(0,80)
        out[k]=v
    })
    return out
}
let cfg, rules
function load(){
    let obj={}
    try{obj=JSON.parse(FileLib.read("SkyBurst","settings.json")||"{}")||{}}catch(e){}
    cfg=clean(obj.settings,defaults)
    rules=Array.isArray(obj.rules)?obj.rules.map(r=>clean(r,rule)).filter(r=>r.name||r.id):[]
}
function save(){
    try{FileLib.write("SkyBurst","settings.json",JSON.stringify({settings:cfg,rules:rules}))}
    catch(e){ChatLib.chat("&cSkyBurst: save failed")}
}
load()
let count=0,last=0,peak=0,hits={},seen={},baseline=null,queue=[],current=null,recent={},notes=[],lastBeat=-1000
function reset(){
    count=last=peak=0
    hits={};seen={};baseline=null;queue=[];current=null;recent={};notes=[]
}
function stage(n){return Math.floor(4*n/cfg.max)}
let debugging=false
function trace(message){
    if(debugging)ChatLib.chat("&6[SkyBurst] &7"+message)
}
function kill(id,t){
    if(!cfg.enabled||!cfg.combo||seen[id])return
    seen[id]=t
    if(t-last>cfg.seconds*1000||count>=cfg.max)count=0
    last=t
    if(++count===cfg.max)peak=t+450
    trace("Kill / combo "+count+"/"+cfg.max)
    beat(count,t)
}
function beat(n,t){
    if(!cfg.sound||!cfg.volume||t-lastBeat<85&&n!==cfg.max)return
    if(t-lastBeat<85&&n===cfg.max&&peakSound>t)return
    lastBeat=t
    let level=stage(n),p=cfg.pitch?0.72+1.15*n/cfg.max:1
    play("note.bd",p,1)
    if(level>=1)play("note.bass",p*0.8,0.65)
    if(level>=2)play("note.pling",p,0.35)
    if(level>=3)play("note.snare",1,0.35)
    if(level===4){peakSound=t+250;play("random.levelup",1.3,0.8)}
}
let peakSound=0,voices=[]
function play(name,p,v){
    voices=voices.filter(end=>end>Date.now())
    if(!cfg.volume||voices.length>=12)return
    voices.push(Date.now()+250)
    World.playSound(name,v*cfg.volume/100,clamp(p,0.5,2))
}
function identify(item){
    let vanilla=String(item.getRegistryName()),id=""
    let tag=item.getNBT().getCompoundTag("tag")
    if(tag)id=String(tag.getCompoundTag("ExtraAttributes").getString("id")||"")
    return {name:String(ChatLib.removeFormatting(item.getName())),id:id||vanilla,vanilla:vanilla,item:item}
}
function inventory(){
    let inv=Player.getInventory(),items=[]
    if(!inv)return null
    for(let i=0;i<inv.getSize();i++){
        let item=inv.getStackInSlot(i)
        if(item)items.push(identify(item))
    }
    return items
}
function scan(items,t){
    let next={}
    items.forEach(a=>{
        for(let i=0;i<rules.length;i++){
            let r=rules[i]
            if(!r.active||!(r.id?r.id===a.id||r.id===a.vanilla:r.name===a.name))continue
            let key="r"+i
            if(!next[key])next[key]={qty:0,a:a,r:r}
            next[key].qty+=a.item.getStackSize()
            break
        }
    })
    if(baseline)Object.keys(next).forEach(k=>{
        let entry=next[k]
        if(entry.qty>(baseline[k]?baseline[k].qty:0)&&!(recent[k]>t)&&queue.length<16){
            trace("Drop / rule "+(Number(k.slice(1))+1)+" / total "+entry.qty)
            queue.push(entry);recent[k]=t+1500
        }
    })
    baseline=next
}
function start(entry,t){
    current=entry
    let r=entry.r
    entry.start=t;entry.end=t+1000*r.duration
    notes=[]
    if(!cfg.lootSound||r.tone===3)return
    let melody=[1,1.25,1.5,2,1.5,1.67,2,1.25,1.5,2,1.67,2]
    for(let i=0;i<[1,2,3,5,7,12][r.rank];i++)
        notes.push({at:t+i*135,p:melody[i],name:r.tone===2?"note.bass":r.tone===1?"note.pling":r.rank===5?"note.harp":"note.pling"})
    if(r.rank>=3&&r.tone===0)play("random.levelup",1,0.65)
}
function skip(){current=null;notes=[]}
function update(t){
    if(count&&t-last>cfg.seconds*1000){count=0;trace("Combo expired")}
    if(current&&current.end<=t)skip()
    if(!current&&queue.length)start(queue.shift(),t)
    if(notes.length&&notes[0].at<=t){
        let note=notes.shift()
        while(notes.length&&notes[0].at<=t)note=notes.shift()
        play(note.name,note.p,0.75)
    }
}

// Minecraft 1.8.9 bridge. Never cancel an event or send packets.
const Mob=Java.type("net.minecraft.entity.EntityLiving")
const gui=new Gui()
let warning=0,ticks=0
function guard(fn){
    return function(){
        try{return fn.apply(null,arguments)}
        catch(e){
            if(Date.now()>warning){
                warning=Date.now()+30000
                ChatLib.chat("&6SkyBurst &7"+String(e).slice(0,130))
            }
        }
    }
}
register(Java.type("net.minecraftforge.event.entity.player.AttackEntityEvent").class,guard(event=>{
    if(!cfg.enabled||!cfg.combo||!Player.getPlayer()||!Player.getPlayer().equals(event.entityPlayer))return
    let mob=event.target
    if(mob instanceof Mob&&mob.func_110143_aJ()>0){
        trace("Attack tracked")
        hits[String(mob.func_110124_au())]={mob:mob,until:Date.now()+1300}
    }
}))
register("worldUnload",reset)
register("worldLoad",()=>{reset();ticks=0})
register("tick",guard(()=>{
    let t=Date.now()
    update(t)
    if(!cfg.enabled||!Player.getPlayer())return
    ticks++
    Object.keys(hits).forEach(id=>{
        let h=hits[id]
        if(h.until<t)delete hits[id]
        else if(h.mob.field_70725_aQ>0||h.mob.func_110143_aJ()<=0){
            delete hits[id]
            kill(id,t)
        }
    })
    if(ticks%100===0)Object.keys(seen).forEach(id=>{if(t-seen[id]>30000)delete seen[id]})
    if(cfg.drops&&rules.length&&ticks%5===0){
        if(Client.isInGui()||ticks<40){baseline=null;return}
        let items=inventory()
        if(items)scan(items,t)
    }
}))
new KeyBind("Skip drop",Keyboard.KEY_J,"SkyBurst").registerKeyPress(skip)

const javaColor=Java.type("java.awt.Color")
const gold=0xffc65c,white=0xf6f4ff,ink=0x11111c
const palette=[0xcad5e8,0x59bfff,0xbc89ff,gold,0xff84ce,0xff8247]
function width(){return Renderer.screen.getWidth()}
function height(){return Renderer.screen.getHeight()}
function rect(c,x,y,w,h,a){
    Renderer.drawRect(Renderer.color(c>>16&255,c>>8&255,c&255,Math.round(255*a)),x,y,w,h)
}
function label(s,x,y,z,c,a){
    Renderer.scale(z)
    Renderer.colorize(c>>16&255,c>>8&255,c&255,Math.max(5,Math.round(255*a)))
    Renderer.drawString(String(s),x/z-Renderer.getStringWidth(String(s))/2,y/z)
}
function fit(s,w){
    if(Renderer.getStringWidth(s)<=w)return s
    while(s.length&&Renderer.getStringWidth(s+"...")>w)s=s.slice(0,-1)
    return s+"..."
}
function sparks(x,y,c,f,n,a){
    if(f>=1)return
    for(let i=0;i<n*cfg.intensity/100;i++){
        let angle=i*2.4+f,r=(14+f*(18+i%6*6))
        rect(c,x+Math.cos(angle)*r*1.6,y+Math.sin(angle)*r,2,2,a*(1-f))
    }
}
function pos(){
    let z=cfg.size/100
    return {x:(width()-100*z)*cfg.x/100,y:(height()-32*z)*cfg.y/100,z:z}
}
function hud(n,age){
    let p=pos(),z=p.z,x=p.x,y=p.y,l=stage(n),a=cfg.opacity/100
    let c=[white,0x60e5fa,0xc890ff,0xff804e,gold][l]
    let f=cfg.animate?clamp(age/420,0,1):1
    let pulse=(1-f)*(1-f)*cfg.intensity/100
    rect(c,x-2*z,y-2*z,104*z,36*z,a*(0.07+pulse*0.4+l*0.04))
    rect(ink,x,y,100*z,32*z,a*0.92)
    rect(c,x,y,2*z,32*z,a)
    label(n,x+24*z,y+7*z,z*(1.7+0.5*pulse),c,a)
    label(l===4?"MAX COMBO":"COMBO",x+70*z,y+11*z,z,c,a)
    if(cfg.gauge)rect(c,x+5*z,y+28*z,90*z*clamp(1-age/(1000*cfg.seconds),0,1),2*z,a)
    sparks(x+50*z,y+15*z,c,f,5+5*l,a)
}
function loot(t){
    let r=current.r,k=r.rank,x=width()/2,y=height()*0.22
    let f=clamp((t-current.start)/650,0,1),c=palette[k]
    if(k===4)c=javaColor.HSBtoRGB((t%2200)/2200,0.65,1)
    if(k===5&&f<1){
        for(let i=0;i<12;i++){
            Renderer.translate(x-74,y+22)
            Renderer.rotate(i*30+f*45)
            rect(c,0,14,1,32*(1-f),0.7*cfg.intensity/100)
        }
    }
    let power=cfg.intensity/100
    for(let i=k;i>0;i--)rect(c,x-98-i*2,y-i*2,196+i*4,44+i*4,0.08*power)
    rect(ink,x-98,y,196,44,0.93)
    rect(c,x-98,y,196,1,1)
    label(ranks[k]+"   /   "+fit(r.label,88),x+17,y+9,0.9,c,1)
    label(fit(current.a.name,142),x+17,y+24,1,white,1)
    if(k>=2)sparks(x-74,y+22,c,f,k*8,1)
    let scale=1.55+Math.sin(f*Math.PI)*power*0.55
    if(current.a.item){
        Renderer.translate(x-74,y+22)
        Renderer.rotate(k>=4?360*f*power-360*power:0)
        current.a.item.draw(-8*scale,-8*scale,scale)
    }else label("*",x-74,y+14,2,c,1)
}
let demo=0,preview=10,rank=3
register("renderOverlay",guard(()=>{
    if(gui.isOpen())return
    let t=Date.now()
    if(t<demo)hud(Math.min(preview,cfg.max),Math.min(t-demo+2000,cfg.seconds*1000))
    else if(count)hud(t<peak?cfg.max:count,t<peak?450-peak+t:t-last)
    if(current)loot(t)
}))

// Local settings editor
let page="General",buttons=[],field="",draft,index=-1,offset=0,bag=[],drag=null
function go(s){page=s;field="";offset=0;drag=null}
function edit(i,a){
    index=i
    draft=clean(i>=0?rules[i]:rule,rule)
    if(a){draft.name=a.name;draft.id=a.id}
    go("Edit")
}
function panel(mx,my){
    buttons=[]
    if(page==="Move"){
        hud(Math.min(12,cfg.max),0)
        label("Drag HUD   /   Esc to save",width()/2,height()/2,1,gold,1)
        return
    }
    let x=Math.round(width()/2)-150,y=Math.round(height()/2)-111
    rect(ink,x,y,300,222,0.98)
    rect(gold,x,y,300,2,1)
    label("SKYBURST   /   "+page,width()/2,y+10,1,gold,1)
    function button(i,s,fn,col,cols,selected){
        cols=cols||1
        let w=222/cols-3,bx=x+73+(col||0)*(w+3),by=y+27+i*21
        let test=(a,b)=>a>=bx&&a<bx+w&&b>=by&&b<by+18
        let hover=test(mx,my)
        rect(selected?0x70478e:hover?0x49405e:0x252535,bx,by,w,18,1)
        label(fit(s,w-6),bx+w/2,by+5,1,hover?gold:white,1)
        buttons.push({test:test,fn:fn})
    }
    ;["General","Combo","Drops","Audio","HUD","Preview"].forEach((s,i)=>{
        let by=y+27+i*23
        let test=(a,b)=>a>=x+4&&a<x+69&&b>=by&&b<by+19
        rect(page===s?0x70478e:0x232330,x+4,by,65,19,1)
        label(s,x+36,by+6,1,test(mx,my)?gold:white,1)
        buttons.push({test:test,fn:()=>go(s)})
    })
    label("Esc / Save",x+36,y+198,0.9,gold,1)
    function toggle(i,k){button(i,k+"   "+(cfg[k]?"ON":"OFF"),()=>{cfg[k]=!cfg[k];reset()})}
    function number(i,k,v,min,max,step,set){
        let change=d=>set(clamp(v+d*step,min,max))
        button(i,"-",()=>change(-1),0,4)
        button(i,k,()=>change(-1),1,4)
        button(i,String(v),()=>change(1),2,4)
        button(i,"+",()=>change(1),3,4)
    }
    function option(i,k,step){number(i,k,cfg[k],limits[k][0],limits[k][1],step,v=>{cfg[k]=v;if(k==="max")reset()})}
    function list(arr,select){
        offset=Math.min(offset,Math.max(0,Math.floor((arr.length-1)/5)*5))
        arr.slice(offset,offset+5).forEach((a,i)=>button(i+3,(a.active===false?"OFF  ":"")+(a.name||a.id),()=>select(offset+i)))
        button(8,"<",()=>{offset=Math.max(0,offset-5)},0,3)
        button(8,Math.floor(offset/5)+1+" / "+Math.max(1,Math.ceil(arr.length/5)),()=>{},1,3)
        button(8,">",()=>{if(offset+5<arr.length)offset+=5},2,3)
    }
    if(page==="General"){
        toggle(0,"enabled");option(1,"intensity",5)
        button(4,"Reset settings and rules",()=>go("Reset"))
        button(7,"Save and close",()=>gui.close())
    }else if(page==="Reset"){
        button(1,"Delete all rules and reset?",()=>{})
        button(3,"Confirm",()=>{cfg=clean({},defaults);rules=[];reset();save();go("General")})
        button(4,"Cancel",()=>go("General"))
    }else if(page==="Combo"){
        toggle(0,"combo");option(1,"max",1);option(2,"seconds",1)
        toggle(3,"animate");toggle(4,"gauge")
    }else if(page==="Audio"){
        toggle(0,"sound");toggle(1,"lootSound");toggle(2,"pitch");option(3,"volume",5)
    }else if(page==="HUD"){
        button(0,"Drag position",()=>go("Move"))
        option(1,"size",5);option(2,"opacity",5)
        button(3,"Reset HUD",()=>{cfg.x=96;cfg.y=10;cfg.size=100;cfg.opacity=90})
    }else if(page==="Drops"){
        toggle(0,"drops")
        button(1,"New rule",()=>edit(-1))
        button(2,"From inventory",()=>{bag=inventory()||[];go("Inventory")})
        list(rules,i=>edit(i))
    }else if(page==="Inventory"){
        button(0,"Back",()=>go("Drops"))
        list(bag,i=>edit(-1,bag[i]))
    }else if(page==="Edit"){
        ;["name","id","label"].forEach((k,i)=>button(i,k+"   "+draft[k]+(field===k?"_":""),()=>{field=k},0,1,field===k))
        button(3,ranks[draft.rank],()=>{draft.rank=(draft.rank+1)%6})
        number(4,"seconds",draft.duration,1,15,1,v=>{draft.duration=v})
        button(5,"Sound  /  "+tones[draft.tone],()=>{draft.tone=(draft.tone+1)%4})
        button(6,draft.active?"ON":"OFF",()=>{draft.active=!draft.active})
        button(7,"Apply",()=>{
            let r=clean(draft,rule)
            if(!r.id&&!r.name)return
            rules[index<0?rules.length:index]=r
            reset();save();go("Drops")
        })
        button(8,index<0?"Cancel":"Delete",()=>{if(index>=0)rules.splice(index,1);reset();save();go("Drops")})
    }else if(page==="Preview"){
        preview=Math.min(preview,cfg.max)
        number(0,"Combo",preview,1,cfg.max,1,v=>{preview=v})
        button(1,"Play combo",()=>{gui.close();demo=Date.now()+2000;beat(preview,Date.now())})
        button(3,ranks[rank],()=>{rank=(rank+1)%6})
        button(4,"Play drop",()=>{
            let a=(inventory()||[])[0]||{name:"SkyBurst"}
            gui.close()
            start({a:a,r:clean({rank:rank},rule)},Date.now())
        })
    }
}
gui.registerDraw(guard(panel))
gui.registerClicked(guard((x,y,b)=>{
    if(b!==0)return
    if(page==="Move"){
        let p=pos()
        if(x>=p.x&&x<=p.x+100*p.z&&y>=p.y&&y<=p.y+32*p.z)drag=[x-p.x,y-p.y]
        return
    }
    for(let i=0;i<buttons.length;i++)if(buttons[i].test(x,y)){buttons[i].fn();break}
}))
gui.registerMouseDragged((x,y)=>{
    if(!drag)return
    cfg.x=clamp(Math.round(100*(x-drag[0])/(width()-cfg.size)),0,100)
    cfg.y=clamp(Math.round(100*(y-drag[1])/(height()-cfg.size*0.32)),0,100)
})
gui.registerMouseReleased(()=>{drag=null})
gui.registerKeyTyped(guard((ch,key)=>{
    if(!field)return
    if(key===14)draft[field]=draft[field].slice(0,-1)
    else if(key===28)field=""
    else if(key===47&&gui.isControlDown())draft[field]=(draft[field]+Java.type("net.minecraft.client.gui.GuiScreen").func_146277_j()).slice(0,80)
    else if(String(ch)>=" "&&draft[field].length<80)draft[field]+=String(ch)
}))
gui.registerClosed(()=>{baseline=null;save()})
register("command",(arg)=>{
    if(arg==="debug"){
        debugging=!debugging
        ChatLib.chat("&6[SkyBurst] &fDebug "+(debugging?"ON":"OFF"))
    }else if(arg==="status"){
        ChatLib.chat("&6[SkyBurst] &fenabled="+cfg.enabled+" combo="+count+"/"+cfg.max+
            " tracked="+Object.keys(hits).length+" rules="+rules.length+
            " baseline="+(baseline!==null)+" queued="+queue.length)
    }else{go("General");gui.open()}
}).setName("skyburst")
