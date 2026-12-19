package com.snowyrails.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;

/** Explicit choice before any save is created; back never creates a world. */
public final class SurvivalDifficultyScreen extends Screen {
    private final Screen parent;
    public SurvivalDifficultyScreen(Screen parent){super(Component.translatable("menu.snowyrails.difficulty"));this.parent=parent;}
    @Override protected void init(){
        int w=Math.min(300,width-30),x=(width-w)/2,y=height/2-42;
        for(var difficulty:new Difficulty[]{Difficulty.EASY,Difficulty.NORMAL,Difficulty.HARD}){
            var chosen=difficulty;
            addRenderableWidget(Button.builder(Component.translatable("menu.snowyrails.difficulty."+difficulty.getKey()),
                    b->minecraft.setScreen(new CampaignCreationScreen(this,chosen))).bounds(x,y,w,24).build());
            y+=30;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"),b->onClose()).bounds(x,y+8,w,20).build());
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        SnowyMainMenuScreen.backdrop(g,width,height,0);
        g.drawCenteredString(font,title,width/2,height/2-84,0xFFF3DCAC);
        g.drawCenteredString(font,Component.translatable("menu.snowyrails.difficulty.hint"),width/2,height/2-64,0xFFB9C9CA);
        super.render(g,x,y,partial);
    }
}
