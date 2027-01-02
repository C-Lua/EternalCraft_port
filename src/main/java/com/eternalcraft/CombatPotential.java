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

    /** Value shown on weapons and armor. */
    static int of(ItemStack stack) {
        var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return 0;
        double damage = 0, health = 0, armor = 0;
        for (var entry : modifiers.modifiers()) {
            if (entry.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
            double amount = entry.modifier().amount();
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) damage += amount;
            else if (entry.attribute().equals(Attributes.MAX_HEALTH)) health += amount;
            else if (entry.attribute().equals(Attributes.ARMOR)) armor += amount;
        }
        // weapons: damage x3; armor: (damage x1.5 + health + protection x2) x2
        if (armor == 0 && health == 0) return (int) (damage * 3);
        return (int) (damage * 1.5 + health + armor * 2) * 2;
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
