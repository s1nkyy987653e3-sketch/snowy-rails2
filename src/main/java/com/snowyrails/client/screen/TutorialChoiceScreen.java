package com.snowyrails.client.screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
public final class TutorialChoiceScreen extends Screen {
    private final Consumer<Boolean> chosen;
    public TutorialChoiceScreen(Consumer<Boolean> chosen){super(Component.translatable("tutorial.snowyrails.choose"));this.chosen=chosen;}
    @Override protected void init(){
        int x=width/2-130,y=height/2;
        addRenderableWidget(Button.builder(Component.translatable("tutorial.snowyrails.play"),b->chosen.accept(true)).bounds(x,y,260,24).build());
        addRenderableWidget(Button.builder(Component.translatable("tutorial.snowyrails.skip"),b->chosen.accept(false)).bounds(x,y+32,260,24).build());
    }
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        SnowyMainMenuScreen.backdrop(g,width,height,0);
        g.drawCenteredString(font,title,width/2,height/2-45,0xFFF3DCAC);
        super.render(g,x,y,partial);
    }
}
