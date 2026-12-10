package com.snowyrails.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;

/** Keeps vanilla server offers, input validation and scrolling; applies the railway palette. */
public final class StationMerchantScreen extends MerchantScreen {
    public StationMerchantScreen(MerchantMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        RenderSystem.setShaderColor(0.56F,0.68F,0.66F,1);
        super.renderBg(g,partial,mouseX,mouseY);
        RenderSystem.setShaderColor(1,1,1,1);
        int x=leftPos,y=topPos;
        g.fill(x,y,x+imageWidth,y+3,0xFFAC9870);
        g.fill(x,y+imageHeight-3,x+imageWidth,y+imageHeight,0xFFAC9870);
        g.fill(x,y+3,x+3,y+imageHeight-3,0xFF354640);
        g.fill(x+imageWidth-3,y+3,x+imageWidth,y+imageHeight-3,0xFF354640);
        for(int dx:new int[]{5,imageWidth-7})for(int dy:new int[]{5,imageHeight-7})g.fill(x+dx,y+dy,x+dx+2,y+dy+2,0xFFD5C69E);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY) {
        g.drawString(font,title,titleLabelX,titleLabelY,0x24382F,false);
        g.drawString(font,playerInventoryTitle,inventoryLabelX,inventoryLabelY,0x24382F,false);
    }
}
