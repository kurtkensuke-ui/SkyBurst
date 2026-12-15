const vm=require('node:vm'), assert=require('node:assert/strict')
let disk='',events={},time=50000
class Mob{
    func_110143_aJ(){return 20}
    func_110124_au(){return 'uuid'}
}
const stub=()=>new Proxy({},{get:()=>()=>{}})
const messages=[]
const context={
    Java:{type:s=>s.endsWith('EntityLiving')?Mob:{class:s}},Gui:stubConstructor,KeyBind:stubConstructor,Keyboard:{},Renderer:{...stub(),screen:{getWidth:()=>420,getHeight:()=>260},getStringWidth:s=>s.length*6,drawRect(){},color(){},scale(){},colorize(){},drawString(){}},
    ChatLib:{chat(s){messages.push(s)}},World:{playSound(){}},Player:{getPlayer:()=>({equals:()=>true})},
    FileLib:{read:()=>disk,write:(a,b,s)=>{disk=s}},register:(s,f)=>{events[s]=f;return stub()},
    Date:{now:()=>time},assert,events,Mob
}
function stubConstructor(){return stub()}
vm.runInNewContext(require('fs').readFileSync(__dirname+'/SkyBurst/index.js','utf8')+'\n'+`
events.command("debug");events.command("status")
assert.equal(cfg.max,20)
events["net.minecraftforge.event.entity.player.AttackEntityEvent"]({target:new Mob()})
events.tick()
assert.equal(count,0)
hits.uuid.mob.field_70725_aQ=1
events.tick()
assert.equal(count,1)
kill("uuid",50000);assert.equal(count,1)
kill("b",55000);assert.equal(count,2)
update(60001);assert.equal(count,0)
for(let i=1;i<=20;i++){
    kill("mob"+i,61000)
    assert.equal(count,i)
    assert.equal(stage(count),Math.floor(i/5))
}
assert.equal(peak,61450)
kill("next",61001);assert.equal(count,1)
cfg.max=3
assert.equal(stage(2),2)
rules=[clean({id:"GEM"},rule),clean({name:"Stone"},rule)]
function stack(n,id){return {name:id,id:id,item:{getStackSize:()=>n}}}
scan([stack(4,"GEM")],1)
scan([stack(1,"GEM"),stack(3,"GEM")],2)
assert.equal(queue.length,0)
scan([stack(5,"GEM"),stack(1,"Stone")],3)
scan([stack(6,"GEM")],4)
assert.equal(queue.length,2)
update(5);assert.equal(current.a.name,"GEM")
skip();update(6);assert.equal(current.a.name,"Stone")
save();reset();rules=[];load();assert.equal(cfg.max,3);assert.equal(rules.length,2)
assert.equal(clean({max:300},defaults).max,100)
for(let s of ["General","Combo","Drops","Audio","HUD","Preview","Move","Inventory","Reset"]){go(s);panel(0,0)}
edit(0);panel(0,0)
`,context,{filename:__dirname+'/SkyBurst/index.js'})
assert.match(messages[0],/Debug ON/)
assert.match(messages[1],/enabled=true/)
assert.ok(messages.some(m=>m.includes('Attack tracked')))
assert.ok(messages.some(m=>m.includes('Kill / combo 20')))
assert.equal(messages.filter(m=>m.includes('Drop / rule')).length,2)
assert.ok(messages.every(m=>m.includes('[SkyBurst]')))
disk='{'
vm.runInNewContext('load();assert.equal(cfg.max,20)',context)
console.log('SkyBurst tests passed')
