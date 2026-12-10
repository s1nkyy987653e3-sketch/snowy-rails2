package com.snowyrails.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import java.util.List;

/** Hold-to-fire gun. Vanilla item-use state and server cooldowns authorize every shot. */
public final class AutomaticRifleItem extends GunItem {
    public static final int SHOT_INTERVAL=2, USE_DURATION=72000;
    public AutomaticRifleItem(Properties properties) {
        super(6.0F,1.4F,48.0,SHOT_INTERVAL,0.65F,1.7F,
                "tooltip.snowyrails.weapon.automatic_rifle",properties);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        var result=super.use(level,player,hand);
        if(result.getResult().consumesAction()&&!player.getItemInHand(hand).isEmpty())player.startUsingItem(hand);
        return result;
    }
    @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int remainingUseDuration) {
        if(!(user instanceof Player player))return;
        int elapsed=USE_DURATION-remainingUseDuration;
        if(level.isClientSide) {
            if(elapsed>0&&elapsed%SHOT_INTERVAL==0)
                player.setXRot(Math.max(-90,player.getXRot()-0.65F));
            return;
        }
        if(stack.isEmpty()||!stack.is(this)){player.stopUsingItem();return;}
        if(player.getCooldowns().isOnCooldown(this))return;
        InteractionHand hand=player.getUsedItemHand();
        var result=super.use(level,player,hand);
        if(result.getResult()==InteractionResult.FAIL||stack.isEmpty())player.stopUsingItem();
    }
    @Override public int getUseDuration(ItemStack stack){return USE_DURATION;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag) {
        super.appendHoverText(stack,level,tooltip,flag);
        tooltip.add(Component.translatable("tooltip.snowyrails.gun.full_auto").withStyle(ChatFormatting.AQUA));
    }
}
