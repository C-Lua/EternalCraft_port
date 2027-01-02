package com.eternalcraft;

import java.util.Map;
import net.minecraft.util.RandomSource;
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

    /** Potential of each item in the original mod. Colossus and Occult Sword: their maximum (see PotentialTooltip). */
    private static final Map<String, Integer> ITEMS = Map.ofEntries(
        Map.entry("cobalt_helmet", 10), Map.entry("cobalt_chestplate", 24), Map.entry("cobalt_leggings", 20), Map.entry("cobalt_boots", 4),
        Map.entry("cobalt_sword", 15), Map.entry("titanium_helmet", 16), Map.entry("titanium_chestplate", 28), Map.entry("titanium_leggings", 26),
        Map.entry("titanium_boots", 10), Map.entry("titanium_sword", 18), Map.entry("korium_helmet", 8), Map.entry("korium_chestplate", 20),
        Map.entry("korium_leggings", 12), Map.entry("korium_boots", 8), Map.entry("korium_sword", 12), Map.entry("terrium_helmet", 14),
        Map.entry("terrium_chestplate", 24), Map.entry("terrium_leggings", 20), Map.entry("terrium_boots", 10), Map.entry("terrium_sword", 15),
        Map.entry("felcobalt_helmet", 10), Map.entry("felcobalt_chestplate", 26), Map.entry("felcobalt_leggings", 22), Map.entry("felcobalt_boots", 6),
        Map.entry("felcobalt_sword", 18), Map.entry("adamantite_helmet", 16), Map.entry("adamantite_chestplate", 40), Map.entry("adamantite_leggings", 30),
        Map.entry("adamantite_boots", 14), Map.entry("adamantite_sword", 21), Map.entry("spirit_diamond_helmet", 22), Map.entry("spirit_diamond_chestplate", 52),
        Map.entry("spirit_diamond_leggings", 38), Map.entry("spirit_diamond_boots", 16), Map.entry("saphir_helmet", 14), Map.entry("saphir_chestplate", 34),
        Map.entry("saphir_leggings", 28), Map.entry("saphir_boots", 8), Map.entry("force_helmet", 28), Map.entry("force_chestplate", 54),
        Map.entry("force_leggings", 42), Map.entry("force_boots", 24), Map.entry("force_sword", 30), Map.entry("nightmare_helmet", 38),
        Map.entry("nightmare_chestplate", 68), Map.entry("nightmare_leggings", 54), Map.entry("nightmare_boots", 30), Map.entry("nightmare_sword", 51),
        Map.entry("colossus_helmet", 30), Map.entry("colossus_chestplate", 56), Map.entry("colossus_leggings", 44), Map.entry("colossus_boots", 24),
        Map.entry("eternium_helmet", 38), Map.entry("eternium_chestplate", 72), Map.entry("eternium_leggings", 54), Map.entry("eternium_boots", 32),
        Map.entry("eternium_sword", 48), Map.entry("void_helmet", 20), Map.entry("void_chestplate", 46), Map.entry("void_leggings", 38),
        Map.entry("void_boots", 18), Map.entry("void_sword", 21), Map.entry("inferno_helmet", 54), Map.entry("inferno_chestplate", 94),
        Map.entry("inferno_leggings", 76), Map.entry("inferno_boots", 48), Map.entry("inferno_sword", 60), Map.entry("permafrost_helmet", 64),
        Map.entry("permafrost_chestplate", 100), Map.entry("permafrost_leggings", 82), Map.entry("permafrost_boots", 56), Map.entry("permafrost_sword", 75),
        Map.entry("assassin_helmet", 8), Map.entry("assassin_chestplate", 20), Map.entry("assassin_leggings", 14), Map.entry("assassin_boots", 6),
        Map.entry("spirit_diamond_sword", 21), Map.entry("emerald_sword", 18), Map.entry("crypt_helmet", 22), Map.entry("crypt_boots", 16),
        Map.entry("crypt_sword", 24), Map.entry("juggernaut_chestplate", 52), Map.entry("juggernaut_leggings", 38), Map.entry("regeneration_plate", 16),
        Map.entry("living_plate", 48), Map.entry("life_reaper", 30), Map.entry("frenetic_sword", 18), Map.entry("plague_sword", 18),
        Map.entry("war_hammer", 21), Map.entry("bone_crusher", 45), Map.entry("fatality", 24), Map.entry("nightmare_necklace", 6),
        Map.entry("infinite_necklace", 912), Map.entry("colossus_sword", 63), Map.entry("occult_sword", 45));

    /** Value shown on weapons and armor. */
    static int of(ItemStack stack) {
        return ITEMS.getOrDefault(Extras.idOf(stack), 0);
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
