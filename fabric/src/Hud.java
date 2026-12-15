package skyburst;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import static skyburst.SkyBurst.*;

class Hud {
    static final String[] ranks={"COMMON","RARE","EPIC","LEGENDARY","MYTHIC","RNGESUS"};
    static final int[] colors={0xffe5ecff,0xff52cbff,0xffc386ff,0xffffbf42,0xffff80cd,0xffff7040};
    static int alpha(int rgb,int a){return (rgb&0xffffff)|(a<<24);}
    static void draw(GuiGraphicsExtractor g,long t){
        if(mc.player==null||mc.gui.screen() instanceof Settings)return;
        if(t<previewEnd)comboBox(g,preview,t-previewEnd+2000);
        else if(combo.n>0)comboBox(g,t<combo.peak?c.max:combo.n,t<combo.peak?t-combo.peak+450:t-combo.last);
        if(active==null)return;
        var r=active.rule();
        int k=r.rank,x=g.guiWidth()/2,y=g.guiHeight()/5;
        int color=k==4?java.awt.Color.HSBtoRGB(t%2200/2200f,.65f,1):colors[k];
        float f=Math.clamp((t-start)/650f,0,1);
        for(int i=k;i>0;i--)g.fill(x-98-i*2,y-i*2,x+98+i*2,y+44+i*2,alpha(color,c.intensity/4));
        g.fill(x-98,y,x+98,y+44,0xed11111c);
        g.fill(x-98,y,x+98,y+1,color);
        g.text(mc.font,mc.font.plainSubstrByWidth(ranks[k]+" / "+r.label,149),x-54,y+10,color);
        g.text(mc.font,mc.font.plainSubstrByWidth(active.stack().getHoverName().getString(),149),x-54,y+25,-1);
        if(k>=2)sparks(g,x-76,y+22,color,f,k*8);
        var p=g.pose();
        p.pushMatrix();
        try{
            p.translate(x-76,y+22);
            if(k>=4)p.rotate((f-1)*6.283f*c.intensity/100);
            p.scale(1.55f+(float)Math.sin(f*Math.PI)*.005f*c.intensity);
            g.item(active.stack(),-8,-8);
        }finally{p.popMatrix();}
    }
    static void sparks(GuiGraphicsExtractor g,int x,int y,int color,float f,int count){
        if(f>=1)return;
        for(int i=0;i<count*c.intensity/100;i++){
            double a=i*2.4+f,r=14+f*(18+i%6*6);
            int u=x+(int)(Math.cos(a)*r*1.6),v=y+(int)(Math.sin(a)*r);
            g.fill(u,v,u+2,v+2,alpha(color,(int)((color>>>24)*(1-f))));
        }
    }
    static void comboBox(GuiGraphicsExtractor g,int n,long age){
        var p=g.pose();
        p.pushMatrix();
        try{
            float z=c.size/100f;
            p.translate((g.guiWidth()-c.size)*c.x/100f,(g.guiHeight()-32*z)*c.y/100f);
            p.scale(z);
            int l=Math.min(4,n*4/c.max),a=c.opacity*255/100;
            int color=alpha(colors[l==3?5:l==4?3:l],a);
            float f=c.animate?Math.clamp(age/420f,0,1):1;
            float pulse=(1-f)*(1-f)*c.intensity/100;
            g.fill(-2,-2,102,34,alpha(color,(int)(a*(.06+.4*pulse+.04*l))));
            g.fill(0,0,100,32,alpha(0x11111c,a));
            g.fill(0,0,2,32,color);
            g.text(mc.font,l==4?"MAX COMBO":"COMBO",43,11,color);
            if(c.gauge)g.fill(5,28,5+(int)(90*Math.clamp(1-age/(1000f*c.seconds),0,1)),30,color);
            sparks(g,50,15,color,f,5+l*5);
            p.translate(22,7);p.scale(1.7f+.5f*pulse);
            g.text(mc.font,""+n,-mc.font.width(""+n)/2,0,color);
        }finally{p.popMatrix();}
    }
}
