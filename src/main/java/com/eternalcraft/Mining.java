package com.eternalcraft;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Mining efficiency counts as base mining speed. */
final class Mining {
    static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        // the game already adds the efficiency when the held item is faster than the hand on this block
        if (player.getMainHandItem().getDestroySpeed(event.getState()) > 1.0F) return;
        float efficiency = (float) player.getAttributeValue(Attributes.MINING_EFFICIENCY);
        // the speed here is the hand's 1 with haste, water and the like applied, so it is multiplied
        if (efficiency > 0.0F) event.setNewSpeed(event.getOriginalSpeed() * (1.0F + efficiency));
    }
}
