package com.snowyrails.client.screen;
import com.snowyrails.client.ClientTutorial;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
public final class CampaignCreationScreen extends Screen {
    private final Screen parent;private final Difficulty difficulty;private EditBox name;private boolean tutorial=true;
    public CampaignCreationScreen(Screen parent,Difficulty difficulty){super(Component.translatable("menu.snowyrails.create_campaign"));this.parent=parent;this.difficulty=difficulty;}
    @Override protected void init(){
        int x=width/2-140,y=height/2-45;
        name=new EditBox(font,x,y,280,22,Component.translatable("menu.snowyrails.world_name"));name.setMaxLength(80);name.setValue("Snowy Rails");addRenderableWidget(name);
        addRenderableWidget(Button.builder(tutorialLabel(),b->{tutorial=!tutorial;b.setMessage(tutorialLabel());}).bounds(x,y+34,280,24).build());
        addRenderableWidget(Button.builder(Component.translatable("menu.snowyrails.start_campaign"),b->{
            ClientTutorial.selectForNewWorld(tutorial);minecraft.setScreen(new SurvivalWorldScreen(this,difficulty,name.getValue().strip()));
        }).bounds(x,y+70,280,24).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"),b->onClose()).bounds(x,y+104,280,20).build());
    }
    private Component tutorialLabel(){return Component.translatable(tutorial?"tutorial.snowyrails.play":"tutorial.snowyrails.skip");}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        SnowyMainMenuScreen.backdrop(g,width,height,0);g.drawCenteredString(font,title,width/2,height/2-85,0xFFF3DCAC);
        g.drawString(font,Component.translatable("menu.snowyrails.world_name"),width/2-140,height/2-59,0xFFB9C9CA);
        super.render(g,x,y,partial);
    }
}
