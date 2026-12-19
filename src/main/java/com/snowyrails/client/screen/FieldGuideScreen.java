package com.snowyrails.client.screen;

import com.snowyrails.client.ClientFieldGuide;
import com.snowyrails.client.ClientProgressionState;
import com.snowyrails.client.ClientJourneyState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import java.util.List;
import java.util.ArrayList;

/** Four short, scrollable pages about existing mechanics; no new progression system. */
public final class FieldGuideScreen extends Screen {
    private int page,scroll,left,top,panelWidth,panelHeight,contentY,visibleLines;
    private long lastProgress=-1,lastJourney=-1;
    private int refreshTicks;
    private com.snowyrails.train.DepartureReadiness.Plan departure=com.snowyrails.train.DepartureReadiness.plan(
            false,false,false,0,com.snowyrails.train.TrainConstants.MAX_COAL_TICKS,0,true,0);
    private com.snowyrails.cold.WarmthPreparation.Plan warmth;
    private com.snowyrails.progression.CampaignPreparation.Plan preparation=com.snowyrails.progression.CampaignPreparation.Plan.EMPTY;
    private List<FormattedCharSequence> lines=List.of();
    private final List<Button> tabs=new ArrayList<>();
    public FieldGuideScreen(){super(Component.translatable("guide.snowyrails.title"));}
    @Override protected void init(){
        panelWidth=Math.min(460,width-24);panelHeight=Math.min(272,height-24);
        left=(width-panelWidth)/2;top=(height-panelHeight)/2;
        contentY=top+61;visibleLines=Math.max(1,(panelHeight-111)/11);
        tabs.clear();int tabWidth=(panelWidth-24)/4;
        for(int i=0;i<4;i++){
            final int selected=i;
            tabs.add(addRenderableWidget(Button.builder(Component.translatable("guide.snowyrails.tab."+i),b->{page=selected;scroll=0;rebuild();})
                    .bounds(left+12+i*tabWidth,top+30,tabWidth-3,20).build()));
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose())
                .bounds(left+panelWidth-88,top+panelHeight-29,76,20).build());
        rebuild();
    }
    private void rebuild(){
        lastProgress=ClientProgressionState.revision();lastJourney=ClientJourneyState.revision();
        preparation=currentPreparation();warmth=currentWarmth();departure=currentDeparture();
        Component body=pageText();
        if(page==0)body=warmthText().copy().append("\n\n").append(body);
        if(page==3){
            body=goalText()
                    .withStyle(ChatFormatting.GOLD).append(Component.literal("\n\n").withStyle(ChatFormatting.RESET))
                    .append(warmthText().copy().withStyle(ChatFormatting.RESET)).append("\n\n")
                    .append(Component.translatable("brief.snowyrails.prepare."+ClientProgressionState.getStageLevel()).withStyle(ChatFormatting.GOLD)).append("\n\n")
                    .append(departureText().copy().withStyle(ChatFormatting.RESET)).append("\n\n")
                    .append(preparationText().copy().withStyle(ChatFormatting.RESET)).append("\n\n")
                    .append(landmarkText().copy().withStyle(ChatFormatting.RESET)).append("\n\n")
                    .append(statusText().copy().withStyle(ChatFormatting.RESET)).append("\n\n")
                    .append(pageText().copy().withStyle(ChatFormatting.RESET));
        }
        lines=font.split(body,panelWidth-38);scroll=Mth.clamp(scroll,0,maxScroll());
        for(int i=0;i<tabs.size();i++)tabs.get(i).active=i!=page;
    }
    private net.minecraft.network.chat.MutableComponent goalText(){
        return Component.translatable("guide.snowyrails.goal",Component.translatable(ClientJourneyState.goalKey(ClientProgressionState.getStageLevel())));
    }
    private Component statusText(){
        var text=Component.empty();
        for(int tier=2;tier<=4;tier++)text.append(Component.translatable("guide.snowyrails.team_set",tier,ClientProgressionState.getTierCount(tier))).append("\n");
        var journey=ClientJourneyState.get();
        if(!journey.initialized())return text.append(Component.translatable("guide.snowyrails.route_unknown"));
        for(int station=1;station<=3;station++)text.append(Component.translatable("guide.snowyrails.reserve_state",station,
                Component.translatable(journey.claimed(station)?"guide.snowyrails.claimed":"guide.snowyrails.unclaimed"))).append("\n");
        return text.append(Component.translatable("guide.snowyrails.crowbar_state",Component.translatable(journey.crowbarClaimed()?"guide.snowyrails.claimed":"guide.snowyrails.unclaimed")));
    }
    private com.snowyrails.progression.CampaignPreparation.Plan currentPreparation(){
        var player=net.minecraft.client.Minecraft.getInstance().player;
        int stage=ClientProgressionState.getStageLevel();
        return com.snowyrails.progression.CampaignPreparation.plan(stage,ClientProgressionState.getTierMask(stage+2),
                player==null?null:player.getInventory());
    }
    private Component preparationText(){
        if(preparation.tier()==0)return Component.translatable("guide.snowyrails.preparation.finale");
        var text=Component.translatable("guide.snowyrails.preparation.title",preparation.tier()).append("\n");
        if(preparation.carriedMask()!=0)text.append(Component.translatable("guide.snowyrails.preparation.equip")).append("\n");
        for(var material:preparation.materials())text.append(Component.translatable("guide.snowyrails.preparation.material",
                material.item().getDescription(),material.held(),material.required(),material.missing())).append("\n");
        text.append(Component.translatable(preparation.actionKey())).append("\n");
        return text.append(Component.translatable("guide.snowyrails.preparation.scope"));
    }
    private com.snowyrails.train.DepartureReadiness.Plan currentDeparture(){
        return com.snowyrails.train.DepartureReadiness.plan(
                com.snowyrails.client.ClientTrainState.hasSnapshot(),com.snowyrails.client.ClientTrainState.hasTrain(),
                com.snowyrails.client.ClientTrainState.isVsActive(),com.snowyrails.client.ClientTrainState.getCoalTicks(),
                com.snowyrails.client.ClientTrainState.getMaxCoalTicks(),com.snowyrails.client.ClientTrainState.getThrottleLevel(),
                com.snowyrails.client.ClientTrainState.isBrakeEngaged(),com.snowyrails.client.ClientTrainState.getCurrentSpeed());
    }
    private Component departureText(){
        var text=Component.translatable("guide.snowyrails.departure.title").append("\n");
        text.append(Component.translatable("guide.snowyrails.departure."+departure.action().name().toLowerCase(java.util.Locale.ROOT))).append("\n");
        if(departure.action()!=com.snowyrails.train.DepartureReadiness.Action.WAITING
                &&departure.action()!=com.snowyrails.train.DepartureReadiness.Action.NO_TRAIN){
            text.append(Component.translatable("guide.snowyrails.departure.values",departure.coalTicks(),departure.maxCoalTicks(),
                    departure.throttle(),Component.translatable(departure.brake()?"command.snowyrails.train.on":"command.snowyrails.train.off"),
                    String.format(java.util.Locale.ROOT,"%.1f",(double)departure.commandedSpeed()*3.6D))).append("\n");
        }
        return text.append(Component.translatable("guide.snowyrails.departure.scope"));
    }
    private Component landmarkText(){
        var journey=ClientJourneyState.get();
        if(!journey.initialized())return Component.translatable("guide.snowyrails.route_unknown");
        var text=Component.translatable("guide.snowyrails.landmark.title").append("\n");
        int stage=ClientProgressionState.getStageLevel();
        if(stage<3){
            int station=stage+1;
            text.append(Component.translatable("guide.snowyrails.landmark.station."+station)).append("\n");
            int stationOffset=com.snowyrails.world.RouteConstants.getStation(station).zOffset();
            for(var pos:com.snowyrails.world.CampaignLandmarks.clothingCaches(station))
                text.append(Component.translatable("guide.snowyrails.landmark.cache",
                        (long)journey.originX()+pos.getX(),(long)journey.bedY()+pos.getY(),
                        (long)journey.originZ()+stationOffset+pos.getZ())).append("\n");
            for(var pos:com.snowyrails.world.CampaignLandmarks.cacheEntrances(station))
                text.append(Component.translatable("guide.snowyrails.landmark.entrance",
                        (long)journey.originX()+pos.getX(),(long)journey.bedY()+pos.getY(),
                        (long)journey.originZ()+stationOffset+pos.getZ())).append("\n");
            if(station==1){
                text.append(Component.translatable("guide.snowyrails.landmark.heat_intro")).append("\n");
                for(var pos:com.snowyrails.world.CampaignLandmarks.stationOneHeatRestSpots(minecraft.level==null?net.minecraft.world.Difficulty.NORMAL:minecraft.level.getDifficulty()))
                    text.append(Component.translatable("guide.snowyrails.landmark.heat",
                            (long)journey.originX()+pos.getX(),(long)journey.bedY()+pos.getY(),
                            (long)journey.originZ()+stationOffset+pos.getZ())).append("\n");
            }
            text.append(Component.translatable("guide.snowyrails.landmark.reserve")).append("\n");
        }else if(!journey.completed()){
            text.append(Component.translatable(journey.yetiDefeated()?"guide.snowyrails.landmark.depot":"guide.snowyrails.landmark.yeti",
                    (long)journey.originX()+(journey.yetiDefeated()?0:com.snowyrails.world.YetiEncounter.LAIR_SIDE_X),
                    (long)journey.bedY()+1,
                    (long)journey.originZ()+(journey.yetiDefeated()?com.snowyrails.world.RouteConstants.getStation(4).zOffset():com.snowyrails.world.YetiEncounter.LAIR_OFFSET))).append("\n");
        }else text.append(Component.translatable("guide.snowyrails.goal.completed")).append("\n");
        return text.append(Component.translatable("guide.snowyrails.landmark.scope"));
    }
    private com.snowyrails.cold.WarmthPreparation.Plan currentWarmth(){
        var player=net.minecraft.client.Minecraft.getInstance().player;
        var snap=player==null?null:com.snowyrails.client.ClientColdState.get(player.getId());
        return snap==null?null:com.snowyrails.cold.WarmthPreparation.plan(snap.coldTimerTicks(),snap.maxColdTicks(),
                snap.activeInCold(),snap.knockedDown(),snap.cozyReason(),snap.mansionHeatTicks());
    }
    private Component warmthText(){
        if(warmth==null)return Component.translatable("guide.snowyrails.warmth.unknown");
        var text=Component.translatable("guide.snowyrails.warmth.gauge",
                com.snowyrails.cold.ColdConstants.formatTicksAsTimer(warmth.currentTicks()),
                com.snowyrails.cold.ColdConstants.formatTicksAsTimer(warmth.maxTicks())).append("\n")
                .append(Component.translatable("guide.snowyrails.warmth."+warmth.state().name().toLowerCase(java.util.Locale.ROOT))).append("\n");
        if(warmth.state()==com.snowyrails.cold.WarmthPreparation.State.WARMING
                ||warmth.state()==com.snowyrails.cold.WarmthPreparation.State.COLD)
            text.append(Component.translatable("guide.snowyrails.warmth.recovery",
                    com.snowyrails.cold.ColdConstants.formatTicksAsTimer(warmth.recoveryTicks()))).append("\n");
        if(warmth.reason()!=com.snowyrails.cold.CozyReason.NONE)
            text.append(Component.translatable(warmth.reason().getTranslationKey())).append("\n");
        if(warmth.reason()==com.snowyrails.cold.CozyReason.MANSION_COOLING||warmth.reason()==com.snowyrails.cold.CozyReason.TRAIN_COOLING)
            text.append(Component.translatable("guide.snowyrails.warmth.cooling",
                    com.snowyrails.cold.ColdConstants.formatTicksAsTimer(warmth.coolingTicks()))).append("\n");
        if(warmth.coolingMayEndBeforeFull())text.append(Component.translatable("guide.snowyrails.warmth.short_cooling")).append("\n");
        text.append(Component.translatable("guide.snowyrails.warmth.scope"));
        if(page==0)text.append("\n\n").append(Component.translatable("guide.snowyrails.warmth.fire"));
        return text;
    }
    /** The live guide is not a single-player pause exploit; cold and fire keep ticking. */
    @Override public boolean isPauseScreen(){return false;}
    private Component pageText(){
        return Component.translatable("guide.snowyrails.page."+page,Component.keybind("key.use"),Component.keybind("key.attack"));
    }
    private int maxScroll(){return Math.max(0,lines.size()-visibleLines);}
    @Override public void tick(){
        boolean refresh=++refreshTicks%10==0;
        boolean inventoryChanged=page==3&&refresh&&!preparation.equals(currentPreparation());
        boolean warmthChanged=(page==0||page==3)&&refresh&&!java.util.Objects.equals(warmth,currentWarmth());
        if(lastProgress!=ClientProgressionState.revision()||lastJourney!=ClientJourneyState.revision()||inventoryChanged||warmthChanged
                ||(page==3&&refresh&&!java.util.Objects.equals(departure,currentDeparture())))rebuild();
    }
    @Override public Component getNarrationMessage(){
        return Component.empty().append(title).append(". ").append(Component.translatable("guide.snowyrails.tab."+page))
                .append(". ").append(page==3?Component.empty().append(goalText()).append(". ").append(departureText()).append(". ").append(preparationText()).append(". ").append(landmarkText()).append(". ").append(statusText()):Component.empty())
                .append(". ").append(page==0||page==3?warmthText():Component.empty()).append(". ").append(pageText());
    }
    @Override public boolean mouseScrolled(double x,double y,double amount){
        if(x>=left&&x<left+panelWidth&&y>=contentY&&y<contentY+visibleLines*11){
            scroll=Mth.clamp(scroll-(int)Math.signum(amount)*3,0,maxScroll());return true;
        }
        return super.mouseScrolled(x,y,amount);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(ClientFieldGuide.matches(key,scan)){onClose();return true;}
        if(key==GLFW.GLFW_KEY_PAGE_DOWN||key==GLFW.GLFW_KEY_PAGE_UP){
            scroll=Mth.clamp(scroll+(key==GLFW.GLFW_KEY_PAGE_DOWN?visibleLines:-visibleLines),0,maxScroll());return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        SnowyMainMenuScreen.panel(g,left,top,panelWidth,panelHeight);
        g.drawString(font,title,left+14,top+12,0xFFF3DCAC,true);
        g.drawString(font,(page+1)+" / 4",left+panelWidth-42,top+12,0xFFACC1C2,false);
        g.enableScissor(left+12,contentY,left+panelWidth-12,contentY+visibleLines*11);
        for(int row=0;row<visibleLines&&scroll+row<lines.size();row++)
            g.drawString(font,lines.get(scroll+row),left+16,contentY+row*11,0xFFE0DDD0,false);
        g.disableScissor();
        if(maxScroll()>0){
            int x=left+panelWidth-17,h=visibleLines*11,thumb=Math.max(8,h*visibleLines/lines.size());
            g.fill(x,contentY,x+2,contentY+h,0xFF354A50);
            int y=contentY+(h-thumb)*scroll/maxScroll();g.fill(x,y,x+2,y+thumb,0xFFD1B27F);
        }
        g.drawString(font,Component.translatable("guide.snowyrails.server_warning"),left+14,top+panelHeight-47,0xFFB5C5C4,false);
        g.drawString(font,Component.translatable("guide.snowyrails.close",ClientFieldGuide.keyName()),left+14,top+panelHeight-23,0xFFBBA982,false);
        super.render(g,mx,my,partial);
    }
}
