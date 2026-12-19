package com.snowyrails.client.screen;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.WorldOptions;

/** One click -> new survival/no-commands world with the real data-driven Snowy Rails preset. */
public final class SurvivalWorldScreen extends Screen {
    private final Screen parent;
    private final net.minecraft.world.Difficulty difficulty;
    private String worldName="Snowy Rails";
    private boolean started;
    private int ticks;
    public SurvivalWorldScreen(Screen parent){this(parent,net.minecraft.world.Difficulty.NORMAL);}
    public SurvivalWorldScreen(Screen parent,net.minecraft.world.Difficulty difficulty){super(Component.translatable("menu.snowyrails.creating"));this.parent=parent;this.difficulty=difficulty;}
    public SurvivalWorldScreen(Screen parent,net.minecraft.world.Difficulty difficulty,String name){this(parent,difficulty);if(!name.isBlank())worldName=name;}
    @Override public void tick(){
        if(started||++ticks<3)return;
        started=true;
        String stamp=java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String folder="SnowyRails-Player-"+stamp+"-"+java.util.UUID.randomUUID().toString().substring(0,8);
        // Never load/replace an existing save, even on an extremely unlikely name collision.
        while(minecraft.getLevelSource().levelExists(folder))folder+="-new";
        try{
            minecraft.createWorldOpenFlows().createFreshLevel(folder,com.snowyrails.world.SurvivalWorldSetup.settings(worldName,difficulty),
                    WorldOptions.defaultWithRandomSeed(),com.snowyrails.world.DeveloperWorldSetup::dimensions);
            if(minecraft.screen==this)failure(); // vanilla flow can log+return on pack load failure
        }catch(Exception ex){SnowyRailsMod.LOGGER.error("Could not create Snowy Rails survival world",ex);failure();}
    }
    private void failure(){
        minecraft.setScreen(new AlertScreen(()->minecraft.setScreen(parent),Component.translatable("menu.snowyrails.error"),Component.translatable("menu.snowyrails.error_hint")));
    }
    @Override public boolean shouldCloseOnEsc(){return !started;}
    @Override public void onClose(){if(!started)minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        SnowyMainMenuScreen.backdrop(g,width,height,ticks+partial);
        int w=Math.min(350,width-24),px=(width-w)/2,py=height/2-35;
        SnowyMainMenuScreen.panel(g,px,py,w,70);
        g.drawCenteredString(font,title,width/2,py+15,0xFFF3DCAC);
        g.drawCenteredString(font,Component.translatable("menu.snowyrails.creating_survival_hint"),width/2,py+32,0xFFADC2C4);
        int progress=(ticks*3)%(w-30);
        g.fill(px+14,py+52,px+w-14,py+55,0xFF263C42);
        g.fill(px+14,py+52,px+14+progress,py+55,0xFFD3AD70);
        super.render(g,x,y,partial);
    }
}
