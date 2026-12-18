package com.snowyrails.client.screen;

import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Decorative dispatch hardware only: never reads/writes world state or claims a live connection. */
final class MenuInstruments {
    private static final double[] DIAL_SIN=new double[48],DIAL_COS=new double[48];
    static{for(int i=0;i<48;i++){double a=i*Math.PI/24;DIAL_SIN[i]=Math.sin(a);DIAL_COS[i]=Math.cos(a);}}
    private MenuInstruments(){}
    static void screw(GuiGraphics g,int x,int y){
        g.fill(x-2,y-2,x+3,y+3,0xFF151D1E);g.fill(x-1,y-2,x+2,y+2,0xFFB1A080);
        g.hLine(x-1,x+1,y,0xFF474238);g.fill(x-1,y-2,x+1,y-1,0xFFDECCA3);
    }
    static void needle(GuiGraphics g,int x,int y,float degrees,int length,int color){
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        g.fill(0,-length,1,2,color);g.pose().popPose();
    }
    static void dial(GuiGraphics g,int x,int y,int radius,float angle){
        for(int i=0;i<48;i++){
            int px=x+(int)Math.round(DIAL_SIN[i]*radius),py=y-(int)Math.round(DIAL_COS[i]*radius);
            g.fill(px,py,px+1,py+1,i%4==0?0xFFDFC28B:0xFF647D80);
        }
        needle(g,x,y,angle,radius-3,0xFFE6B66B);g.fill(x-1,y-1,x+2,y+2,0xFFAE9975);
    }
    static void frame(GuiGraphics g,int width,int height,float time){
        g.hLine(9,width-10,5,0x775F7C80);g.hLine(9,width-10,height-5,0x775F7C80);
        for(int side:new int[]{0,1}){
            int x=side==0?5:width-6;
            g.vLine(x,9,height-10,0x665E777C);
            for(int y=18;y<height-12;y+=15){int n=y%3==0?4:2;g.hLine(side==0?x+1:x-n,side==0?x+n:x-1,y,0x77718C8D);}
            for(int top:new int[]{0,1}){
                int cy=top==0?9:height-10,dir=side==0?1:-1,dy=top==0?1:-1;
                // Overlapping cast-metal corner plates with fine ice crystals.
                for(int i=0;i<3;i++){
                    int xx=x+dir*(4+i*4),yy=cy+dy*(4+i*4);
                    g.fill(Math.min(x,xx),Math.min(cy,yy),Math.max(x,xx)+1,Math.max(cy,yy)+1,0x444E6D76);
                }
                screw(g,x+dir*5,cy+dy*5);
                for(int j=0;j<7;j++){
                    int xx=x+dir*(14+j*3),yy=cy+dy*(2+j%3);
                    g.vLine(xx,Math.min(yy,yy+dy*(5+j%4)),Math.max(yy,yy+dy*(5+j%4)),0x778EAFB5);
                }
            }
        }
        // Small asymmetrical pane reflections, away from the action labels.
        g.fillGradient(13,43,15,height-42,0x2275A0AF,0x006A9CAB);
    }
    static String clockText(java.time.LocalTime time){
        return (time.getHour()<10?"0":"")+time.getHour()+":"+(time.getMinute()<10?"0":"")+time.getMinute();
    }
    static void clock(GuiGraphics g,Font font,int width,java.time.LocalTime time,String value){
        int x=width-87,y=13;
        SnowyMainMenuScreen.panel(g,x,y,71,27);
        dial(g,x+15,y+13,9,time.getMinute()*6+time.getSecond()*.1F);
        needle(g,x+15,y+13,(time.getHour()%12)*30+time.getMinute()*.5F,4,0xFFEDE3C8);
        g.drawString(font,value,x+30,y+10,0xFFE1D4B5,false);
    }
    static void nameplate(GuiGraphics g,Font font){
        SnowyMainMenuScreen.panel(g,16,13,75,27);
        g.drawString(font,"P-47 / SR",24,18,0xFFC7B080,false);
        g.hLine(24,82,29,0xFF4D666A);
        for(int i=0;i<12;i++)g.fill(24+i*5,32,25+i*5,34,i%3==0?0xFFB99C68:0xFF587277);
    }
    static void route(GuiGraphics g,Font font,int left,int y,int total,float time){
        g.hLine(left+14,left+total-14,y,0xFF6B8587);
        g.hLine(left+14,left+total-14,y+2,0x554C696F);
        for(int i=0;i<5;i++){
            int x=left+14+(total-28)*i/4;
            g.vLine(x,y-5,y-3,0xFF9DA899);
            g.fill(x-3,y-3,x+4,y+4,0xFF14232A);g.fill(x-2,y-2,x+3,y+3,0xFFB69A68);
            g.fill(x-1,y-1,x+2,y+2,i==0?0xFFF1C77D:0xFF364E56);
        }
        // Traveling dispatch pulse, decorative only (not game progress).
        int pulse=left+14+(int)((time*.22F)%(total-28));
        g.fill(pulse,y-1,pulse+2,y+2,0xFFDFD3AC);
    }
    static void dispatch(GuiGraphics g,Font font,int x,int y,int w,float time){
        // Only large layouts have room for extra labels; never shrink this panel to fit.
        SnowyMainMenuScreen.panel(g,x,y,w,43);
        int third=w/3;
        g.vLine(x+third,y+7,y+35,0xFF4B5D5B);g.vLine(x+third*2,y+7,y+35,0xFF4B5D5B);
        dial(g,x+22,y+21,13,-48+(float)Math.sin(time*.012)*9);
        g.drawString(font,Component.translatable("menu.snowyrails.pressure"),x+42,y+11,0xFFB3C4BD,false);
        g.drawString(font,"P-47",x+42,y+25,0xFFE2C28A,false);
        g.drawString(font,Component.translatable("menu.snowyrails.dispatch"),x+third+12,y+10,0xFFB3C4BD,false);
        for(int i=0;i<7;i++){
            int xx=x+third+14+i*12;
            g.fill(xx,y+27,xx+5,y+32,0xFF0B191C);g.fill(xx+1,y+28,xx+4,y+31,i<4?0xFF92B5A3:0xFF4C6569);
        }
        g.drawString(font,Component.translatable("menu.snowyrails.frequency"),x+third*2+12,y+10,0xFFB3C4BD,false);
        for(int i=0;i<26;i++){
            int xx=x+third*2+12+i*4,bar=(int)(2+Math.abs(Math.sin(i*.8+time*.035))*9);
            g.fill(xx,y+34-bar,xx+2,y+34,0xFF829F9C);
        }
    }
}
