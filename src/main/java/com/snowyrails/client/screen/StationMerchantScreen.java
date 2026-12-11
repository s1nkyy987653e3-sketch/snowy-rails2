package com.snowyrails.client.screen;

import com.snowyrails.client.hud.HudTheme;
import com.snowyrails.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import org.lwjgl.glfw.GLFW;

/** Original railway catalogue; vanilla MerchantMenu alone validates payment and output. */
public final class StationMerchantScreen extends AbstractContainerScreen<MerchantMenu> {
    private static final int ROWS=5, ROW_H=25, LIST_X=7, LIST_Y=30, LIST_W=92;
    private int selected=-1,scroll;
    public StationMerchantScreen(MerchantMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);imageWidth=284;imageHeight=190;
        // MerchantMenu slot coordinates intentionally remain vanilla: no moved click targets.
        inventoryLabelX=108;inventoryLabelY=73;
    }
    private void select(int index) {
        if(index<0||index>=menu.getOffers().size()||minecraft==null||minecraft.getConnection()==null)return;
        selected=index;menu.setSelectionHint(index);menu.tryMoveItems(index);
        minecraft.getConnection().send(new ServerboundSelectTradePacket(index));
        if(index<scroll)scroll=index;
        if(index>=scroll+ROWS)scroll=index-ROWS+1;
    }
    private void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x,y,x+w,y+h,0xFF1B1713);
        g.fillGradient(x+1,y+1,x+w-1,y+h-1,0xFF3D3023,0xFF211A15);
        g.fill(x,y,x+w,y+1,0xFFB69A62);g.fill(x,y+h-1,x+w,y+h,0xFF725B38);
        g.fill(x,y,x+1,y+h,0xFF8A724C);g.fill(x+w-1,y,x+w,y+h,0xFF8A724C);
    }
    private void text(GuiGraphics g,Component text,int x,int y,int color,int maxWidth) {
        g.drawString(font,font.plainSubstrByWidth(text.getString(),maxWidth),x,y,color,false);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        int x=leftPos,y=topPos;
        panel(g,x,y,imageWidth,imageHeight);
        // Walnut slats, brass trim and corner fasteners, matching the survival HUD.
        for(int n=20;n<imageHeight-2;n+=17)g.fill(x+2,y+n,x+imageWidth-2,y+n+1,0x16200D03);
        g.fillGradient(x+2,y+2,x+imageWidth-2,y+25,0xFF29443F,0xFF172B2B);
        g.fill(x+4,y+25,x+imageWidth-4,y+26,0xFFA98C53);
        for(int dx:new int[]{3,imageWidth-5})for(int dy:new int[]{3,imageHeight-5})g.fill(x+dx,y+dy,x+dx+2,y+dy+2,0xFFE0CA92);
        g.fill(x+103,y+29,x+104,y+164,0xFF745C39);
        panel(g,x+108,y+29,158,37);
        g.fill(x+110,y+31,x+264,y+64,0xFF152521);
        // Outline actual input/output slots. Inventory starts x108/y84 as in MerchantMenu.
        for(int i=0;i<menu.slots.size();i++) {
            var slot=menu.slots.get(i);int sx=x+slot.x-1,sy=y+slot.y-1;
            g.fill(sx,sy,sx+18,sy+18,i==2?0xFFD2B26D:0xFF82745A);
            g.fill(sx+1,sy+1,sx+17,sy+17,i==2?0xFF30473B:0xFF141A18);
            g.fill(sx+1,sy+1,sx+17,sy+2,0xFF090D0C);
        }
        g.drawString(font,"+",x+154,y+42,0xFFBCA775,false);
        g.drawString(font,"→",x+194,y+42,0xFFE0C48A,false);
        var offers=menu.getOffers();scroll=Mth.clamp(scroll,0,Math.max(0,offers.size()-ROWS));
        for(int row=0;row<ROWS;row++) {
            int index=scroll+row;if(index>=offers.size())break;
            var offer=offers.get(index);int rx=x+LIST_X,ry=y+LIST_Y+row*ROW_H;
            boolean hover=mouseX>=rx&&mouseX<rx+LIST_W&&mouseY>=ry&&mouseY<ry+ROW_H-1;
            g.fill(rx,ry,rx+LIST_W,ry+ROW_H-1,index==selected?0xFF435145:hover?0xFF3B3C31:0xFF252621);
            g.fill(rx,ry,rx+2,ry+ROW_H-1,index==selected?0xFFE0BD72:0xFF6A634D);
            g.renderItem(offer.getResult(),rx+4,ry+4);
            g.renderItemDecorations(font,offer.getResult(),rx+4,ry+4);
            text(g,offer.getResult().getHoverName(),rx+24,ry+3,offer.isOutOfStock()?0xFF998B7B:0xFFEBD9AE,LIST_W-27);
            var cost=offer.getCostA();
            String price=cost.getCount()+" × "+cost.getHoverName().getString()+(offer.getCostB().isEmpty()?"":" +");
            text(g,Component.literal(price),rx+24,ry+14,offer.isOutOfStock()?0xFFC97E69:0xFFA8C0B3,LIST_W-27);
            if(offer.isOutOfStock())g.fill(rx+3,ry+11,rx+21,ry+13,0xEED78E77);
        }
        int trackY=y+LIST_Y,trackH=ROWS*ROW_H-1;
        g.fill(x+100,trackY,x+102,trackY+trackH,0xFF101B19);
        if(offers.size()>ROWS) {
            int thumb=Math.max(12,trackH*ROWS/offers.size());
            int ty=trackY+(trackH-thumb)*scroll/(offers.size()-ROWS);
            g.fill(x+100,ty,x+102,ty+thumb,0xFFBEA572);
        }
        HudTheme.drawFrostTrim(g,x,y,imageWidth,imageHeight,.18F,false,4);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY) {
        text(g,Component.translatable("shop.snowyrails.title"),8,6,0xFFECD5A3,160);
        text(g,title,8,16,0xFFAEC7BD,260);
        Component balance=Component.translatable("shop.snowyrails.balance",balance());
        text(g,balance,190,8,0xFFE4C785,87);
        text(g,playerInventoryTitle,108,73,0xFFC5B390,155);
        text(g,Component.translatable("shop.snowyrails.catalog"),7,159,0xFFB5BBA2,92);
        if(selected>=0&&selected<menu.getOffers().size()) {
            var offer=menu.getOffers().get(selected);
            Component status=offer.isOutOfStock()?Component.translatable("shop.snowyrails.sold_out"):
                    Component.translatable("shop.snowyrails.stock",Math.max(0,offer.getMaxUses()-offer.getUses()));
            if(!offer.isOutOfStock()&&!offer.satisfiedBy(menu.getSlot(0).getItem(),menu.getSlot(1).getItem()))
                status=Component.translatable("shop.snowyrails.insufficient");
            text(g,status,111,56,offer.isOutOfStock()?0xFFE19A87:0xFFD4C49C,150);
        } else text(g,Component.translatable("shop.snowyrails.choose"),111,56,0xFFD4C49C,160);
        text(g,Component.translatable("shop.snowyrails.help"),8,174,0xFFBFC8B8,imageWidth-16);
    }
    private long balance() {
        if(minecraft==null||minecraft.player==null)return 0;
        long value=0;
        for(var stack:minecraft.player.getInventory().items) {
            int denomination=stack.is(ModItems.DUBLES_100.get())?100:stack.is(ModItems.DUBLES_500.get())?500:
                    stack.is(ModItems.DUBLES_1000.get())?1000:stack.is(ModItems.DUBLES_5000.get())?5000:0;
            value+=(long)denomination*stack.getCount();
        }
        return value;
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);
        int row=(mouseY-topPos-LIST_Y)/ROW_H;
        if(mouseX>=leftPos+LIST_X&&mouseX<leftPos+LIST_X+LIST_W&&mouseY>=topPos+LIST_Y&&row>=0&&row<ROWS) {
            int index=scroll+row;if(index<menu.getOffers().size()) {
                MerchantOffer o=menu.getOffers().get(index);
                // Full names, both payment stacks and exact quantities remain available even on small rows.
                var lines=new java.util.ArrayList<Component>();lines.add(o.getResult().getHoverName());
                lines.add(Component.translatable("shop.snowyrails.cost",o.getCostA().getCount(),o.getCostA().getHoverName()));
                if(!o.getCostB().isEmpty())lines.add(Component.translatable("shop.snowyrails.cost",o.getCostB().getCount(),o.getCostB().getHoverName()));
                lines.add(Component.translatable(o.isOutOfStock()?"shop.snowyrails.sold_out":"shop.snowyrails.select"));
                g.renderComponentTooltip(font,lines,mouseX,mouseY);
            }
        }
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0&&x>=leftPos+LIST_X&&x<leftPos+LIST_X+LIST_W&&y>=topPos+LIST_Y&&y<topPos+LIST_Y+ROWS*ROW_H) {
            select(scroll+(int)(y-topPos-LIST_Y)/ROW_H);return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        if(x>=leftPos+LIST_X&&x<leftPos+104&&y>=topPos+LIST_Y&&y<topPos+LIST_Y+ROWS*ROW_H) {
            scroll=Mth.clamp(scroll-(int)Math.signum(delta),0,Math.max(0,menu.getOffers().size()-ROWS));return true;
        }
        return super.mouseScrolled(x,y,delta);
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(key==GLFW.GLFW_KEY_DOWN||key==GLFW.GLFW_KEY_UP) {
            select(Mth.clamp(selected+(key==GLFW.GLFW_KEY_DOWN?1:-1),0,menu.getOffers().size()-1));return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}
