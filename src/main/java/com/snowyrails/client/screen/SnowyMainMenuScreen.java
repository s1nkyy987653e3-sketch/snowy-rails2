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
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Original winter railway title UI. Vanilla world selection remains available for players. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class SnowyMainMenuScreen extends Screen {
    private static final ResourceLocation BACKDROP=new ResourceLocation("snowyrails","textures/gui/main_menu_winter.png");
    private int age;
    private int cardY,cardWidth,left;
    public SnowyMainMenuScreen(){super(Component.translatable("menu.snowyrails.title"));}
    @SubscribeEvent public static void open(ScreenEvent.Opening e){
        if(e.getNewScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)e.setNewScreen(new SnowyMainMenuScreen());
    }
    @Override protected void init(){
        int total=Math.min(500,width-24);left=(width-total)/2;cardWidth=(total-10)/2;
        cardY=Math.min(height-82,Math.max(92,height/2+9));
        addRenderableWidget(new RailButton(left,cardY,cardWidth,48,"player","01",()->minecraft.setScreen(new SelectWorldScreen(this))));
        addRenderableWidget(new RailButton(left+cardWidth+10,cardY,cardWidth,48,"developer","02",()->minecraft.setScreen(new DeveloperWorldScreen(this))));
        int footY=height-27;
        addRenderableWidget(new RailButton(width/2-104,footY,100,19,"options","",()->minecraft.setScreen(new OptionsScreen(this,minecraft.options))));
        addRenderableWidget(new RailButton(width/2+4,footY,100,19,"quit","",()->minecraft.stop()));
    }
    @Override public void tick(){age++;}
    @Override public boolean shouldCloseOnEsc(){return false;}
    public static void backdrop(GuiGraphics g,int width,int height,float time){
        float scale=Math.max(width/1600F,height/900F);
        g.pose().pushPose();g.pose().translate((width-1600*scale)/2,(height-900*scale)/2,0);g.pose().scale(scale,scale,1);
        g.blit(BACKDROP,0,0,0,0,1600,900,1600,900);g.pose().popPose();
        g.fillGradient(0,0,width,height,0x30101B24,0xA0081016);
        for(int i=0;i<42;i++){
            int x=(int)((i*97+Math.sin(time*.009+i)*16)%width);
            int y=(int)((i*43+time*(.15+(i%4)*.055))%height);
            g.fill(x,y,x+1+(i%9==0?1:0),y+1,0x668AB1BF);
        }
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x+2,y+3,x+w+2,y+h+3,0x66000000);
        g.fill(x,y,x+w,y+h,0xEE101C23);g.fill(x+1,y+1,x+w-1,y+h-1,0xEE243238);
        g.fillGradient(x+2,y+2,x+w-2,y+h-2,0xEE1A292D,0xEE101A20);
        g.hLine(x,x+w-1,y,0xFFBFA373);g.hLine(x,x+w-1,y+h-1,0xFF65563E);
        g.vLine(x,y,y+h,0xFF877449);g.vLine(x+w-1,y,y+h,0xFF877449);
        for(int xx:new int[]{x+4,x+w-6})for(int yy:new int[]{y+4,y+h-6}){
            g.fill(xx,yy,xx+2,yy+2,0xFFB6A17B);g.fill(xx,yy+1,xx+2,yy+2,0xFF554B39);
        }
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
        backdrop(g,width,height,age+partial);
        int total=cardWidth*2+10;
        int top=Math.max(12,cardY-85);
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
            g.hLine(left+14,left+total-14,ry,0x777C999C);
            for(int i=0;i<5;i++){
                int x=left+14+(total-28)*i/4;
                g.fill(x-2,ry-2,x+3,ry+3,0xFF1A2C32);g.fill(x-1,ry-1,x+2,ry+2,i==0?0xFFE6BD77:0xFF8DA4A4);
            }
        }
        String version=net.minecraftforge.fml.ModList.get().getModContainerById("snowyrails").map(c->c.getModInfo().getVersion().toString()).orElse("");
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
            int tx=x+34;
            // Never shrink labels: clip descriptive subtitle to the card, retain full narration.
            g.enableScissor(tx,y+5,x+w-8,y+h-4);
            g.drawString(font,getMessage(),tx,y+11,hot?0xFFFFE6B5:0xFFECDFC4,true);
            var line=font.plainSubstrByWidth(Component.translatable("menu.snowyrails."+kind+"_hint").getString(),w-44);
            g.drawString(font,line,tx,y+27,0xFF9FB5B7,false);g.disableScissor();
        }
    }
}
