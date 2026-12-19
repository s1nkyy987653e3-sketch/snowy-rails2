package com.snowyrails.client.screen;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Original winter railway title UI. Vanilla world selection remains available for players. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class SnowyMainMenuScreen extends Screen {
    private static final ResourceLocation BACKDROP=new ResourceLocation("snowyrails","textures/gui/main_menu_winter.png");
    private int age;
    private java.time.LocalTime clockTime=java.time.LocalTime.now();
    private String clockText=MenuInstruments.clockText(clockTime);
    private String version="";
    private int cardY,cardWidth,left;
    public SnowyMainMenuScreen(){super(Component.translatable("menu.snowyrails.title"));}
    @SubscribeEvent public static void open(ScreenEvent.Opening e){
        if(e.getNewScreen() instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen){
            e.setNewScreen(new SurvivalDifficultyScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new SnowyMainMenuScreen())));return;
        }
        if(e.getNewScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)e.setNewScreen(new SnowyMainMenuScreen());
    }
    @Override protected void init(){
        version=net.minecraftforge.fml.ModList.get().getModContainerById("snowyrails").map(c->c.getModInfo().getVersion().toString()).orElse("");
        int total=Math.min(500,width-24);left=(width-total)/2;cardWidth=(total-10)/2;
        cardY=Math.min(height-82,Math.max(92,height/2+9));
        addRenderableWidget(new RailButton(left,cardY,cardWidth,48,"player","01",()->minecraft.setScreen(new SurvivalDifficultyScreen(this))));
        addRenderableWidget(new RailButton(left+cardWidth+10,cardY,cardWidth,48,"developer","02",()->minecraft.setScreen(new DeveloperWorldScreen(this))));
        int footY=height-27;
        int fw=Math.min(100,(width-32)/3),fx=(width-(fw*3+16))/2;
        addRenderableWidget(new RailButton(fx,footY,fw,19,"worlds","",()->minecraft.setScreen(new SelectWorldScreen(this))));
        addRenderableWidget(new RailButton(fx+fw+8,footY,fw,19,"options","",()->minecraft.setScreen(new OptionsScreen(this,minecraft.options))));
        addRenderableWidget(new RailButton(fx+fw*2+16,footY,fw,19,"quit","",()->minecraft.stop()));
    }
    @Override public void tick(){age++;if(age%20==0){clockTime=java.time.LocalTime.now();clockText=MenuInstruments.clockText(clockTime);}}
    @Override public boolean shouldCloseOnEsc(){return false;}
    public static void backdrop(GuiGraphics g,int width,int height,float time){
        float scale=Math.max(width/1600F,height/900F);
        g.pose().pushPose();g.pose().translate((width-1600*scale)/2,(height-900*scale)/2,0);g.pose().scale(scale,scale,1);
        g.blit(BACKDROP,0,0,0,0,1600,900,1600,900);g.pose().popPose();
        g.fillGradient(0,0,width,height,0x30101B24,0xA0081016);
        // Warm window glow and a faint cold glass wash over the painted scene.
        g.fillGradient(0,height*2/3,width,height,0x001B343B,0x55101E28);
        for(int i=0;i<64;i++){
            int x=Math.floorMod((int)(i*97+Math.sin(time*.009+i)*16),width);
            int y=(int)((i*43+time*(.15+(i%4)*.055))%height);
            g.fill(x,y,x+1+(i%9==0?1:0),y+1,0x668AB1BF);
        }
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x+2,y+3,x+w+2,y+h+3,0x66000000);
        g.fill(x,y,x+w,y+h,0xEE101C23);g.fill(x+1,y+1,x+w-1,y+h-1,0xEE243238);
        g.fillGradient(x+2,y+2,x+w-2,y+h-2,0xEE1A292D,0xEE101A20);
        // Recessed bevels, brushed-metal grain and a fine lower shadow rail.
        for(int yy=y+4;yy<y+h-3;yy+=4)g.hLine(x+3,x+w-4,yy,0x103D5960);
        g.hLine(x+2,x+w-3,y+2,0x668FA09A);
        g.hLine(x+3,x+w-4,y+h-3,0xFF0A1418);
        g.hLine(x,x+w-1,y,0xFFBFA373);g.hLine(x,x+w-1,y+h-1,0xFF65563E);
        g.vLine(x,y,y+h,0xFF877449);g.vLine(x+w-1,y,y+h,0xFF877449);
        for(int xx:new int[]{x+4,x+w-6})for(int yy:new int[]{y+4,y+h-6}){
            g.fill(xx,yy,xx+2,yy+2,0xFFB6A17B);g.fill(xx,yy+1,xx+2,yy+2,0xFF554B39);
        }
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        backdrop(g,width,height,age+partial);
        MenuInstruments.frame(g,width,height,age+partial);
        MenuInstruments.nameplate(g,font);
        MenuInstruments.clock(g,font,width,clockTime,clockText);
        int total=cardWidth*2+10;
        int top=Math.max(12,cardY-85);
        // Floating enamel title plate: engraved outlines, layered brass and glass.
        int plaqueY=top+12,plaqueW=Math.min(total-12,290);
        g.fill(width/2-plaqueW/2-2,plaqueY-2,width/2+plaqueW/2+2,plaqueY+30,0x774F5E59);
        g.fillGradient(width/2-plaqueW/2,plaqueY,width/2+plaqueW/2,plaqueY+28,0xBB15252C,0x55111C22);
        g.hLine(width/2-plaqueW/2,width/2+plaqueW/2,plaqueY,0xBBBEA779);
        g.hLine(width/2-plaqueW/2,width/2+plaqueW/2,plaqueY+28,0x995D736F);
        // Small engraved railway badge and twin fine rules.
        g.hLine(left+14,width/2-62,top+5,0x998BA5A5);g.hLine(width/2+62,left+total-14,top+5,0x998BA5A5);
        g.drawCenteredString(font,Component.literal("S R  /  4 7"),width/2,top,0xFFC5B38E);
        g.pose().pushPose();
        float titleScale=Math.min(2.5F,(width-38)/(float)font.width("SNOWY RAILS"));
        g.pose().translate(width/2F,top+17,0);g.pose().scale(titleScale,titleScale,1);
        g.drawCenteredString(font,"SNOWY RAILS",0,0,0xFFF3E4C3);g.pose().popPose();
        g.drawCenteredString(font,Component.translatable("menu.snowyrails.subtitle"),width/2,top+47,0xFFBCD0D1);
        g.drawCenteredString(font,Component.translatable("menu.snowyrails.choose"),width/2,cardY-15,0xFFD7BC87);
        // Dispatch line: stations are dots, not tiny unreadable paragraphs.
        int ry=cardY+60;
        if(ry<height-39){
            MenuInstruments.route(g,font,left,ry,total,age+partial);
        }
        if(total>=450&&cardY+125<height-36){
            MenuInstruments.dispatch(g,font,left,cardY+78,total,age+partial);
        }
        g.drawString(font,"SR / "+version,8,height-10,0xFF7E969B,false);
        super.render(g,mouseX,mouseY,partial);
    }
    private static final class RailButton extends AbstractButton {
        private final String kind,serial;private final Runnable action;
        RailButton(int x,int y,int w,int h,String kind,String serial,Runnable action){
            super(x,y,w,h,Component.translatable("menu.snowyrails."+kind));this.kind=kind;this.serial=serial;this.action=action;
            if(h>20)setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("menu.snowyrails."+kind+"_hint")));
        }
        @Override public void onPress(){if(active)action.run();}
        @Override protected void updateWidgetNarration(NarrationElementOutput output){
            defaultButtonNarrationText(output);
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            var font=Minecraft.getInstance().font;int x=getX(),y=getY(),w=getWidth(),h=getHeight();boolean hot=isHoveredOrFocused();
            panel(g,x,y,w,h);
            if(hot){g.fill(x+2,y+2,x+w-2,y+h-2,0x334F9CA2);g.hLine(x+1,x+w-2,y+1,0xFFE6C58D);}
            if(h<=20){g.drawCenteredString(font,getMessage(),x+w/2,y+6,hot?0xFFFFE5AD:0xFFB7C5C2);return;}
            g.fill(x+9,y+12,x+27,y+32,0xFF101C21);
            g.hLine(x+9,x+26,y+12,0xFFAD9364);g.hLine(x+9,x+26,y+32,0xFF786748);
            g.drawString(font,serial,x+12,y+18,hot?0xFFFFD18A:0xFFBCA777,false);
            // Mechanical latch, lower ventilation slots and a warm status lamp.
            g.fill(x+w-14,y+7,x+w-8,y+10,hot?0xFFE6C58D:0xFF6B8A80);
            g.fill(x+w-13,y+7,x+w-10,y+8,hot?0xFFFFE4A4:0xFFADC0A4);
            for(int i=0;i<5;i++)g.fill(x+10+i*3,y+h-8,x+11+i*3,y+h-5,0xFF536C70);
            g.hLine(x+34,x+w-10,y+h-7,0xFF445C5E);
            g.vLine(x+30,y+9,y+h-9,0xFF425758);
            int tx=x+34;
            // Never shrink labels: clip descriptive subtitle to the card, retain full narration.
            g.enableScissor(tx,y+5,x+w-8,y+h-4);
            g.drawString(font,getMessage(),tx,y+11,hot?0xFFFFE6B5:0xFFECDFC4,true);
            var line=font.plainSubstrByWidth(Component.translatable("menu.snowyrails."+kind+"_hint").getString(),w-44);
            g.drawString(font,line,tx,y+27,0xFF9FB5B7,false);g.disableScissor();
        }
    }
}
