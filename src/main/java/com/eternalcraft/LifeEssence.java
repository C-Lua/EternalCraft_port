package com.eternalcraft;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Stacks up to 16; each unit has 20 uses, counted on the stack because damageable items cannot stack. */
final class LifeEssence extends Item {
    private static final int USES = 20;

    LifeEssence(Properties properties) {
        super(properties);
    }

    private static int used(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("ec_used", 0);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            player.getCooldowns().addCooldown(stack, 20);
            if (!player.isCreative()) {
                int used = used(stack) + 1;
                if (used >= USES) {
                    stack.remove(DataComponents.CUSTOM_DATA);
                    stack.shrink(1);
                } else {
                    CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("ec_used", used));
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return used(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (USES - used(stack)) / USES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x55FF55;
    }
}
