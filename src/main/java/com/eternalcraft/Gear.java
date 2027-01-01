package com.eternalcraft;

import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraftforge.event.TickEvent;

final class Gear {
    static void register(BiConsumer<String, UnaryOperator<Item.Properties>> item) {
        ToolMaterial cobaltTool = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 180, 7.0F, 0.0F, 14, repairs("cobalt"));
        ArmorMaterial cobaltArmor = armor("cobalt", 10, 2, 5, 4, 1, 9);
        item.accept("cobalt_sword", p -> p.sword(cobaltTool, 5.0F, -2.4F));
        item.accept("cobalt_pickaxe", p -> p.pickaxe(cobaltTool, 3.0F, -2.8F));
        item.accept("cobalt_axe", p -> p.axe(cobaltTool, 4.0F, -3.0F));
        item.accept("cobalt_shovel", p -> p.shovel(cobaltTool, 2.0F, -3.0F));
        item.accept("cobalt_helmet", p -> p.humanoidArmor(cobaltArmor, ArmorType.HELMET).attributes(stats("cobalt_helmet", EquipmentSlotGroup.HEAD, 2, 1, 0, 0)));
        item.accept("cobalt_chestplate", p -> p.humanoidArmor(cobaltArmor, ArmorType.CHESTPLATE).attributes(stats("cobalt_chestplate", EquipmentSlotGroup.CHEST, 5, 1, 1, 0)));
        item.accept("cobalt_leggings", p -> p.humanoidArmor(cobaltArmor, ArmorType.LEGGINGS).attributes(stats("cobalt_leggings", EquipmentSlotGroup.LEGS, 4, 1, 1, 0)));
        item.accept("cobalt_boots", p -> p.humanoidArmor(cobaltArmor, ArmorType.BOOTS).attributes(stats("cobalt_boots", EquipmentSlotGroup.FEET, 1, 0, 0, 0)));
        ToolMaterial titaniumTool = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 861, 9.0F, 0.0F, 10, repairs("titanium"));
        ArmorMaterial titaniumArmor = armor("titanium", 24, 3, 6, 5, 2, 11);
        item.accept("titanium_sword", p -> p.sword(titaniumTool, 6.0F, -2.4F));
        item.accept("titanium_pickaxe", p -> p.pickaxe(titaniumTool, 4.0F, -2.8F));
        item.accept("titanium_axe", p -> p.axe(titaniumTool, 5.0F, -3.0F));
        item.accept("titanium_shovel", p -> p.shovel(titaniumTool, 3.0F, -3.0F));
        item.accept("titanium_helmet", p -> p.humanoidArmor(titaniumArmor, ArmorType.HELMET).attributes(stats("titanium_helmet", EquipmentSlotGroup.HEAD, 3, 0, 2, 0)));
        item.accept("titanium_chestplate", p -> p.humanoidArmor(titaniumArmor, ArmorType.CHESTPLATE).attributes(stats("titanium_chestplate", EquipmentSlotGroup.CHEST, 6, -1, 4, 0)));
        item.accept("titanium_leggings", p -> p.humanoidArmor(titaniumArmor, ArmorType.LEGGINGS).attributes(stats("titanium_leggings", EquipmentSlotGroup.LEGS, 5, 0, 3, 0)));
        item.accept("titanium_boots", p -> p.humanoidArmor(titaniumArmor, ArmorType.BOOTS).attributes(stats("titanium_boots", EquipmentSlotGroup.FEET, 2, 0, 1, 0)));
        ToolMaterial koriumTool = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 640, 5.0F, 0.0F, 22, repairs("korium"));
        ArmorMaterial koriumArmor = armor("korium", 23, 2, 5, 3, 2, 25);
        item.accept("korium_sword", p -> p.sword(koriumTool, 4.0F, -2.4F));
        item.accept("korium_pickaxe", p -> p.pickaxe(koriumTool, 2.0F, -2.8F));
        item.accept("korium_axe", p -> p.axe(koriumTool, 3.0F, -3.0F));
        item.accept("korium_shovel", p -> p.shovel(koriumTool, 1.0F, -3.0F));
        item.accept("korium_helmet", p -> p.humanoidArmor(koriumArmor, ArmorType.HELMET).attributes(stats("korium_helmet", EquipmentSlotGroup.HEAD, 2, 0, 0, 1)));
        item.accept("korium_chestplate", p -> p.humanoidArmor(koriumArmor, ArmorType.CHESTPLATE).attributes(stats("korium_chestplate", EquipmentSlotGroup.CHEST, 5, 0, 0, 2)));
        item.accept("korium_leggings", p -> p.humanoidArmor(koriumArmor, ArmorType.LEGGINGS).attributes(stats("korium_leggings", EquipmentSlotGroup.LEGS, 3, 0, 0, 2)));
        item.accept("korium_boots", p -> p.humanoidArmor(koriumArmor, ArmorType.BOOTS).attributes(stats("korium_boots", EquipmentSlotGroup.FEET, 2, 0, 0, 1)));
        ToolMaterial spirit_diamondTool = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1753, 10.0F, 0.0F, 10, repairs("spirit_diamond"));
        ArmorMaterial spirit_diamondArmor = armor("spirit_diamond", 38, 3, 8, 6, 3, 10);
        item.accept("spirit_diamond_sword", p -> p.sword(spirit_diamondTool, 7.0F, -2.4F));
        item.accept("spirit_diamond_pickaxe", p -> p.pickaxe(spirit_diamondTool, 5.0F, -2.8F));
        item.accept("spirit_diamond_axe", p -> p.axe(spirit_diamondTool, 6.0F, -3.0F));
        item.accept("spirit_diamond_shovel", p -> p.shovel(spirit_diamondTool, 4.0F, -3.0F));
        item.accept("spirit_diamond_helmet", p -> p.humanoidArmor(spirit_diamondArmor, ArmorType.HELMET).attributes(stats("spirit_diamond_helmet", EquipmentSlotGroup.HEAD, 3, 2, 2, 1)));
        item.accept("spirit_diamond_chestplate", p -> p.humanoidArmor(spirit_diamondArmor, ArmorType.CHESTPLATE).attributes(stats("spirit_diamond_chestplate", EquipmentSlotGroup.CHEST, 8, 4, 4, 3)));
        item.accept("spirit_diamond_leggings", p -> p.humanoidArmor(spirit_diamondArmor, ArmorType.LEGGINGS).attributes(stats("spirit_diamond_leggings", EquipmentSlotGroup.LEGS, 6, 3, 3, 2)));
        item.accept("spirit_diamond_boots", p -> p.humanoidArmor(spirit_diamondArmor, ArmorType.BOOTS).attributes(stats("spirit_diamond_boots", EquipmentSlotGroup.FEET, 3, 1, 1, 0)));
        ToolMaterial terriumTool = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 314, 5.0F, 0.0F, 14, repairs("terrium"));
        ArmorMaterial terriumArmor = armor("terrium", 15, 3, 5, 4, 2, 25);
        item.accept("terrium_sword", p -> p.sword(terriumTool, 5.0F, -2.4F));
        item.accept("terrium_pickaxe", p -> p.pickaxe(terriumTool, 3.0F, -2.8F));
        item.accept("terrium_axe", p -> p.axe(terriumTool, 4.0F, -3.0F));
        item.accept("terrium_shovel", p -> p.shovel(terriumTool, 2.0F, -3.0F));
        item.accept("terrium_helmet", p -> p.humanoidArmor(terriumArmor, ArmorType.HELMET).attributes(stats("terrium_helmet", EquipmentSlotGroup.HEAD, 3, 0, 1, 1)));
        item.accept("terrium_chestplate", p -> p.humanoidArmor(terriumArmor, ArmorType.CHESTPLATE).attributes(stats("terrium_chestplate", EquipmentSlotGroup.CHEST, 5, 0, 2, 2)));
        item.accept("terrium_leggings", p -> p.humanoidArmor(terriumArmor, ArmorType.LEGGINGS).attributes(stats("terrium_leggings", EquipmentSlotGroup.LEGS, 4, 0, 2, 1)));
        item.accept("terrium_boots", p -> p.humanoidArmor(terriumArmor, ArmorType.BOOTS).attributes(stats("terrium_boots", EquipmentSlotGroup.FEET, 2, 0, 1, 0)));
        ToolMaterial felcobaltTool = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 160, 8.0F, 0.0F, 14, repairs("felcobalt"));
        ArmorMaterial felcobaltArmor = armor("felcobalt", 10, 2, 5, 4, 1, 12);
        item.accept("felcobalt_sword", p -> p.sword(felcobaltTool, 6.0F, -2.4F));
        item.accept("felcobalt_pickaxe", p -> p.pickaxe(felcobaltTool, 4.0F, -2.8F));
        item.accept("felcobalt_axe", p -> p.axe(felcobaltTool, 5.0F, -3.0F));
        item.accept("felcobalt_shovel", p -> p.shovel(felcobaltTool, 3.0F, -3.0F));
        item.accept("felcobalt_helmet", p -> p.humanoidArmor(felcobaltArmor, ArmorType.HELMET).attributes(stats("felcobalt_helmet", EquipmentSlotGroup.HEAD, 2, 1, 0, 0)));
        item.accept("felcobalt_chestplate", p -> p.humanoidArmor(felcobaltArmor, ArmorType.CHESTPLATE).attributes(stats("felcobalt_chestplate", EquipmentSlotGroup.CHEST, 5, 2, 0, 0)));
        item.accept("felcobalt_leggings", p -> p.humanoidArmor(felcobaltArmor, ArmorType.LEGGINGS).attributes(stats("felcobalt_leggings", EquipmentSlotGroup.LEGS, 4, 2, 0, 0)));
        item.accept("felcobalt_boots", p -> p.humanoidArmor(felcobaltArmor, ArmorType.BOOTS).attributes(stats("felcobalt_boots", EquipmentSlotGroup.FEET, 1, 1, 0, 0)));
        ToolMaterial saphirTool = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 950, 9.0F, 0.0F, 14, repairs("saphir"));
        ArmorMaterial saphirArmor = armor("saphir", 27, 2, 6, 5, 2, 9);
        item.accept("saphir_sword", p -> p.sword(saphirTool, 6.0F, -2.4F));
        item.accept("saphir_pickaxe", p -> p.pickaxe(saphirTool, 4.0F, -2.8F));
        item.accept("saphir_axe", p -> p.axe(saphirTool, 5.0F, -3.0F));
        item.accept("saphir_shovel", p -> p.shovel(saphirTool, 3.0F, -3.0F));
        item.accept("saphir_helmet", p -> p.humanoidArmor(saphirArmor, ArmorType.HELMET).attributes(stats("saphir_helmet", EquipmentSlotGroup.HEAD, 2, 2, 0, 0)));
        item.accept("saphir_chestplate", p -> p.humanoidArmor(saphirArmor, ArmorType.CHESTPLATE).attributes(stats("saphir_chestplate", EquipmentSlotGroup.CHEST, 6, 3, 1, 0)));
        item.accept("saphir_leggings", p -> p.humanoidArmor(saphirArmor, ArmorType.LEGGINGS).attributes(stats("saphir_leggings", EquipmentSlotGroup.LEGS, 5, 3, 0, 0)));
        item.accept("saphir_boots", p -> p.humanoidArmor(saphirArmor, ArmorType.BOOTS).attributes(stats("saphir_boots", EquipmentSlotGroup.FEET, 2, 0, 0, 0)));
        ToolMaterial adamantiteTool = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1689, 9.0F, 0.0F, 14, repairs("adamantite"));
        ArmorMaterial adamantiteArmor = armor("adamantite", 38, 3, 8, 6, 3, 10);
        item.accept("adamantite_sword", p -> p.sword(adamantiteTool, 7.0F, -2.4F));
        item.accept("adamantite_pickaxe", p -> p.pickaxe(adamantiteTool, 5.0F, -2.8F));
        item.accept("adamantite_axe", p -> p.axe(adamantiteTool, 6.0F, -3.0F));
        item.accept("adamantite_shovel", p -> p.shovel(adamantiteTool, 4.0F, -3.0F));
        item.accept("adamantite_helmet", p -> p.humanoidArmor(adamantiteArmor, ArmorType.HELMET).attributes(stats("adamantite_helmet", EquipmentSlotGroup.HEAD, 3, 0, 2, 0)));
        item.accept("adamantite_chestplate", p -> p.humanoidArmor(adamantiteArmor, ArmorType.CHESTPLATE).attributes(stats("adamantite_chestplate", EquipmentSlotGroup.CHEST, 8, 0, 4, 0)));
        item.accept("adamantite_leggings", p -> p.humanoidArmor(adamantiteArmor, ArmorType.LEGGINGS).attributes(stats("adamantite_leggings", EquipmentSlotGroup.LEGS, 6, 0, 3, 0)));
        item.accept("adamantite_boots", p -> p.humanoidArmor(adamantiteArmor, ArmorType.BOOTS).attributes(stats("adamantite_boots", EquipmentSlotGroup.FEET, 3, 0, 1, 0)));
        ToolMaterial eterniumTool = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, 13.0F, 0.0F, 10, repairs("eternium"));
        ArmorMaterial eterniumArmor = armor("eternium", 80, 3, 8, 6, 3, 9);
        item.accept("eternium_pickaxe", p -> p.pickaxe(eterniumTool, 8.0F, -2.8F));
        item.accept("eternium_axe", p -> p.axe(eterniumTool, 9.0F, -3.0F));
        item.accept("eternium_shovel", p -> p.shovel(eterniumTool, 7.0F, -3.0F));
        item.accept("eternium_helmet", p -> p.humanoidArmor(eterniumArmor, ArmorType.HELMET).attributes(stats("eternium_helmet", EquipmentSlotGroup.HEAD, 3, 6, 4, 5)));
        item.accept("eternium_chestplate", p -> p.humanoidArmor(eterniumArmor, ArmorType.CHESTPLATE).attributes(stats("eternium_chestplate", EquipmentSlotGroup.CHEST, 8, 9, 7, 8)));
        item.accept("eternium_leggings", p -> p.humanoidArmor(eterniumArmor, ArmorType.LEGGINGS).attributes(stats("eternium_leggings", EquipmentSlotGroup.LEGS, 6, 7, 5, 6)));
        item.accept("eternium_boots", p -> p.humanoidArmor(eterniumArmor, ArmorType.BOOTS).attributes(stats("eternium_boots", EquipmentSlotGroup.FEET, 3, 5, 3, 4)));
        ToolMaterial voidTool = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1753, 10.0F, 0.0F, 10, repairs("void"));
        ArmorMaterial voidArmor = armor("void", 27, 2, 6, 5, 2, 9);
        item.accept("void_pickaxe", p -> p.pickaxe(voidTool, 5.0F, -2.8F));
        item.accept("void_axe", p -> p.axe(voidTool, 6.0F, -3.0F));
        item.accept("void_shovel", p -> p.shovel(voidTool, 4.0F, -3.0F));
        item.accept("void_helmet", p -> p.humanoidArmor(voidArmor, ArmorType.HELMET).attributes(stats("void_helmet", EquipmentSlotGroup.HEAD, 2, 3, 2, 2)));
        item.accept("void_chestplate", p -> p.humanoidArmor(voidArmor, ArmorType.CHESTPLATE).attributes(stats("void_chestplate", EquipmentSlotGroup.CHEST, 6, 5, 4, 4)));
        item.accept("void_leggings", p -> p.humanoidArmor(voidArmor, ArmorType.LEGGINGS).attributes(stats("void_leggings", EquipmentSlotGroup.LEGS, 5, 4, 3, 3)));
        item.accept("void_boots", p -> p.humanoidArmor(voidArmor, ArmorType.BOOTS).attributes(stats("void_boots", EquipmentSlotGroup.FEET, 2, 2, 2, 1)));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(EternalCraft.MODID, path);
    }

    static TagKey<Item> repairs(String set) {
        return TagKey.create(Registries.ITEM, id("repairs_" + set));
    }

    static ArmorMaterial armor(String set, int durability, int head, int chest, int legs, int feet, int enchant) {
        return new ArmorMaterial(durability,
            Map.of(ArmorType.HELMET, head, ArmorType.CHESTPLATE, chest, ArmorType.LEGGINGS, legs, ArmorType.BOOTS, feet),
            enchant, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F, repairs(set),
            ResourceKey.create(EquipmentAssets.ROOT_ID, id(set)));
    }

    static ItemAttributeModifiers stats(String name, EquipmentSlotGroup slot, int armor, int damage, int health, int mining) {
        var builder = ItemAttributeModifiers.builder();
        var key = id(name);
        builder.add(Attributes.ARMOR, new AttributeModifier(key, armor, AttributeModifier.Operation.ADD_VALUE), slot);
        if (damage != 0) builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(key, damage, AttributeModifier.Operation.ADD_VALUE), slot);
        if (health != 0) builder.add(Attributes.MAX_HEALTH, new AttributeModifier(key, 2 * health, AttributeModifier.Operation.ADD_VALUE), slot); // health is in hearts
        // as in the original, mining points are worth half as mining speed
        if (mining != 0) builder.add(Attributes.MINING_EFFICIENCY, new AttributeModifier(key, mining * 0.5, AttributeModifier.Operation.ADD_VALUE), slot);
        return builder.build();
    }

    static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (!player.level().isClientSide() && wears(player, "spirit_diamond")) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, true, false));
        }
    }

    private static boolean wears(Player player, String set) {
        return is(player, EquipmentSlot.HEAD, set + "_helmet") && is(player, EquipmentSlot.CHEST, set + "_chestplate")
            && is(player, EquipmentSlot.LEGS, set + "_leggings") && is(player, EquipmentSlot.FEET, set + "_boots");
    }

    private static boolean is(Player player, EquipmentSlot slot, String name) {
        return EternalCraft.ITEMS.key(name).equals(
            net.minecraftforge.registries.ForgeRegistries.ITEMS.getResourceKey(player.getItemBySlot(slot).getItem()).orElse(null));
    }
}
