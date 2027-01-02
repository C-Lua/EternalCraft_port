package com.eternalcraft;

import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** Tooltip texts: rune effects, weapon abilities, set bonuses and tool attributes. */
final class ItemInfo {
    private static final int GREEN = 0x55FF55, RED = 0xFF5555, GOLD = 0xFFAA00, YELLOW = 0xFFFF55, BLUE = 0x729BC4, GRAY = 0xAAAAAA;

    private static final Map<String, String> RUNES = Map.ofEntries(
        Map.entry("assassin", "Invisible while sneaking; sneak faster"),
        Map.entry("spirit_diamond", "Permanent Speed I"),
        Map.entry("titan", "Immune to knockback"),
        Map.entry("nightmare", "1 in 3 chance to heal when you attack"),
        Map.entry("colossus", "9 absorption back after 7s without damage"),
        Map.entry("eternium", "Attacks give absorption that slowly fades"),
        Map.entry("spirit_diamond_sword", "Spirit Diamond Sword ability: +5 damage instead of +2"),
        Map.entry("force_sword", "Force Sword shockwave: radius 9 instead of 6"),
        Map.entry("bone_crusher", "Bone Crusher: radius 9 instead of 6, throws higher"),
        Map.entry("regeneration", "Permanent Regeneration I"),
        Map.entry("colossus_damage", "Attack damage +12.5% of your max health"),
        Map.entry("occult", "+1 attack damage every 5 levels"),
        Map.entry("eternium_sword", "Eternium Sword lightning explodes and sets fire"),
        Map.entry("stamina", "+5 max health"),
        Map.entry("slow_fall", "No fall damage"),
        Map.entry("living", "Regeneration II below 1/4 health"),
        Map.entry("frenetic", "Frenetic Sword combo goes up to +15"),
        Map.entry("fatality", "25% chance of +50% attack damage"),
        Map.entry("inferno", "Attacks burn; Inferno Sword ability costs no health"),
        Map.entry("inferno_set", "Fire immunity, burns nearby mobs and bare-hand hits"),
        Map.entry("abyssal_scepter", "Zombie form drains your health more slowly"),
        Map.entry("permafrost_set", "Resistance III at low health; freeze water below you"),
        Map.entry("permafrost_sword", "Permafrost Sword beam: 10 damage per hit instead of 6"),
        Map.entry("thorn", "Deals 3 damage back to attackers"),
        Map.entry("water", "Heals you while in water"));

    private static final Map<String, String> ITEMS = Map.ofEntries(
        Map.entry("plague_sword", "Poisons what it hits"),
        Map.entry("frenetic_sword", "+1 damage per hit in a row (up to +9), 4 s between hits"),
        Map.entry("colossus_sword", "Damage +1 per max health point above 25"),
        Map.entry("occult_sword", "+1 damage every 5 levels (up to +7)"),
        Map.entry("death", "Right click: end of life around you"),
        Map.entry("bone_crusher", "Right click a block: throws mobs into the air (6.7s)"),
        Map.entry("eternium_sword", "Right click: calls lightning"),
        Map.entry("life_reaper", "Right click: spend 2 hearts to fully repair"),
        Map.entry("force_sword", "Right click: shockwave. Mobs thrown into walls take 20 damage"),
        Map.entry("nightmare_sword", "Right click: drains life from nearby mobs"),
        Map.entry("inferno_sword", "Burns targets. Right click: executes a burning mob"),
        Map.entry("permafrost_sword", "Hold right click: freezing beam (5 s of stamina)"),
        Map.entry("fatality", "25% chance of +9 damage"),
        Map.entry("spirit_diamond_sword", "Right click: extra damage for 10s"),
        Map.entry("inferno_bow", "Crossbow: Infernal Arrows explode on impact"),
        Map.entry("nightmare_necklace", "In inventory: +2 attack damage. Wear it and sleep to enter the Nightmare"),
        Map.entry("infinite_necklace", "In inventory: +300 attack, +7.5 mining, no cooldowns"),
        Map.entry("juggernaut_chestplate", "Below half health: immune to knockback"),
        Map.entry("regeneration_plate", "Permanent Regeneration"),
        Map.entry("living_plate", "Regeneration, stronger at low health"));

    private static final Map<String, String> SETS = Map.of(
        "assassin", "invisible while sneaking",
        "force", "immune to knockback",
        "nightmare", "1 in 3 chance to heal when you attack",
        "colossus", "absorption after 7s without damage",
        "inferno", "fire immunity and burns nearby mobs",
        "permafrost", "Resistance III below 1/3 health",
        "spirit_diamond", "Speed");

    private static final Map<String, Integer> MINING_SPEED = Map.of("cobalt", 7, "titanium", 9, "korium", 5,
        "spirit_diamond", 10, "terrium", 5, "felcobalt", 8, "saphir", 9, "adamantite", 9, "eternium", 13, "void", 10);

    private static String number(double value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static void change(BiConsumer<String, Integer> out, double value, String attribute) {
        if (value != 0) out.accept((value > 0 ? "+" : "") + number(value) + " " + attribute, value > 0 ? GREEN : RED);
    }

    static void describe(ItemStack stack, BiConsumer<String, Integer> out) {
        String name = Extras.idOf(stack);
        if (name.equals("rune")) {
            out.accept("Blank rune, used to craft other runes", GRAY);
            return;
        }
        if (name.startsWith("rune_")) {
            String text = RUNES.get(name.substring(5));
            if (text != null) out.accept(text, YELLOW);
            return;
        }
        toolAttributes(stack, name, out);
        boolean digger = name.endsWith("_pickaxe") || name.endsWith("_axe") || name.endsWith("_shovel");
        int potential = digger ? 0 : CombatPotential.of(stack);
        if (potential > 0) out.accept("Combat Potential: " + potential, GOLD);
        String ability = ITEMS.get(name);
        if (ability != null) out.accept(ability, YELLOW);
        SETS.forEach((set, bonus) -> {
            if (name.equals(set + "_helmet") || name.equals(set + "_chestplate")
                    || name.equals(set + "_leggings") || name.equals(set + "_boots")) {
                out.accept("Full set bonus (4 pieces):", GOLD);
                out.accept("  " + bonus, YELLOW);
            }
        });
    }

    /** Swords, tools and bows: what each one adds or takes away. */
    private static void toolAttributes(ItemStack stack, String name, BiConsumer<String, Integer> out) {
        boolean digger = name.endsWith("_pickaxe") || name.endsWith("_axe") || name.endsWith("_shovel");
        boolean weapon = name.endsWith("_sword") || name.equals("war_hammer") || ITEMS.containsKey(name) && stack.getMaxDamage() > 0
            && !name.endsWith("_plate") && !name.endsWith("_chestplate");
        if (!digger && !weapon) return;
        out.accept("Attributes when held:", GOLD);
        var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            for (var entry : modifiers.modifiers()) {
                if (entry.attribute().equals(Attributes.ATTACK_DAMAGE)) change(out, entry.modifier().amount(), "Attack Damage");
                if (entry.attribute().equals(Attributes.ATTACK_SPEED)) change(out, entry.modifier().amount(), "Attack Speed");
            }
        }
        if (digger) {
            Integer speed = MINING_SPEED.get(name.substring(0, name.lastIndexOf('_')));
            if (speed != null) change(out, speed, "Mining Speed");
        }
        if (stack.getMaxDamage() > 0) out.accept("Durability: " + stack.getMaxDamage(), GRAY);
    }
}
