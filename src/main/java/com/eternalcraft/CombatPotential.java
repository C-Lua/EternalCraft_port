package com.eternalcraft;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The Combat Potential of the original mod: how strong a player or a piece of gear is. */
final class CombatPotential {
    /** attack = the attack damage attribute, which counts the bare hand as 1; the original did not. */
    static int of(double attack, float maxHealth, int armor) {
        return (int) (Math.max(0.0, attack - 1.0) * 1.5 + (maxHealth - 20.0) + armor * 2) * 2;
    }

    static int of(Player player) {
        return of(player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getMaxHealth(), player.getArmorValue());
    }

    /** Value shown on an item, from its own attributes: attack x3 + health x2 + armor x4, as for the player. */
    static int of(ItemStack stack) {
        // the necklaces give their bonus while carried (Arcane.tick), not as item attributes
        String name = Extras.idOf(stack);
        if (name.equals("nightmare_necklace")) return 2 * 3;
        if (name.equals("infinite_necklace")) return 300 * 3;
        var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return 0;
        double potential = 0;
        for (var entry : modifiers.modifiers()) {
            if (entry.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
            double amount = entry.modifier().amount();
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) potential += amount * 3;
            else if (entry.attribute().equals(Attributes.MAX_HEALTH)) potential += amount * 2;
            else if (entry.attribute().equals(Attributes.ARMOR)) potential += amount * 4;
        }
        return (int) Math.max(0.0, potential);
    }

    /** Level (1 to 50) of a mob that appears near this player, with the ranges of the original. */
    static int mobLevel(Player player, RandomSource random) {
        int potential = of(player);
        int level;
        if (potential < 50) level = 1 + random.nextInt(6);
        else if (potential < 120) level = 6 + random.nextInt(15);
        else if (potential < 200) level = 19 + random.nextInt(20);
        else level = player.getPersistentData().getIntOr("ec_level", 0) - 11 + random.nextInt(20);
        return Math.max(1, Math.min(50, level));
    }
}
