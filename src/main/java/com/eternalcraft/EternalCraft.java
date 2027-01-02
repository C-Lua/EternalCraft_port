package com.eternalcraft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(EternalCraft.MODID)
public final class EternalCraft {
    public static final String MODID = "eternalcraft";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    static {
        // only the look of the Ice Elemental's projectile: not in the creative tab
        ITEMS.register("ice_vortex", () -> new Item(new Item.Properties().setId(ITEMS.key("ice_vortex"))));
        ITEMS.register("ice_hail", () -> new Item(new Item.Properties().setId(ITEMS.key("ice_hail"))));
        ITEMS.register("ice_bolt", () -> new Item(new Item.Properties().setId(ITEMS.key("ice_bolt"))));
        ITEMS.register("ice_shard_big", () -> new Item(new Item.Properties().setId(ITEMS.key("ice_shard_big"))));
        ITEMS.register("ice_giant", () -> new Item(new Item.Properties().setId(ITEMS.key("ice_giant"))));
        ITEMS.register("water_ball", () -> new Item(new Item.Properties().setId(ITEMS.key("water_ball"))));
        ITEMS.register("venom_ball", () -> new Item(new Item.Properties().setId(ITEMS.key("venom_ball"))));
        // other sizes, only used as sprites of the Decaying Giant's vomit
        ITEMS.register("venom_ball_big", () -> new Item(new Item.Properties().setId(ITEMS.key("venom_ball_big"))));
        ITEMS.register("venom_ball_small", () -> new Item(new Item.Properties().setId(ITEMS.key("venom_ball_small"))));
        ITEMS.register("venom_ball_drops", () -> new Item(new Item.Properties().setId(ITEMS.key("venom_ball_drops"))));
        List.of("cobalt_bar", "titanium_bar", "korium_bar", "terrium_bar", "felcobalt_bar", "adamantite_bar", "eternium_bar", "spirit_dust", "spirit_diamond", "saphir", "void_gem", "infernal_gem", "titan_soul", "titan_gem", "essence_of_colossus").forEach(name ->
            ALL.add(ITEMS.register(name, () -> new Item(new Item.Properties().setId(ITEMS.key(name))))));
        ALL.add(ITEMS.register("life_essence", () -> new LifeEssence(
            new Item.Properties().setId(ITEMS.key("life_essence")).stacksTo(16))));
        block("cobalt_ore", 3F, 3F, 0, true);
        block("titanium_ore", 3F, 3F, 0, true);
        block("korium_ore", 3F, 3F, 0, true);
        block("terrium_ore", 3F, 3F, 0, true);
        block("felcobalt_ore", 3F, 3F, 0, true);
        block("adamantite_ore", 5F, 3F, 0, true);
        block("saphir_ore", 3F, 3F, 0, true);
        block("void_ore", 3F, 3F, 0, true);
        block("eternium_ore", 9F, 30F, 11, true);
        block("boss_spawner", -1F, 30F, 0, false);
        block("powered_ancient_stone", -1F, 30F, 0, false);
        block("ancient_stone", -1F, 30F, 0, false);
        block("infernal_stone", -1F, 30F, 0, false);
        block("decorative", -1F, 30F, 0, false);
        block("decorative2", -1F, 30F, 0, false);
        block("decorative3", -1F, 30F, 1, false);
        Gear.register((name, props) -> ALL.add(ITEMS.register(name,
            () -> {
                var props2 = props.apply(new Item.Properties().setId(ITEMS.key(name)));
                return name.equals("spirit_diamond_sword") ? Arcane.spiritSword(props2) : new Item(props2);
            })));
        weapon("force_sword", 20, 0);
        weapon("nightmare_sword", 30, 0);
        weapon("colossus_sword", 25, 0);
        weapon("inferno_sword", 35, 8);
        weapon("permafrost_sword", 40, 0);
        weapon("fatality", 17, 0);
        ModMobs.eggs(ALL);
        Extras.register();
        Arcane.register();
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.eternalcraft"))
        .icon(() -> ALL.get(0).get().getDefaultInstance())
        .displayItems((params, output) -> ALL.forEach(item -> output.accept(item.get())))
        .build());

    /** damage = total damage in the original; fire = seconds of fire on hit. */
    private static void weapon(String name, int damage, int fire) {
        ALL.add(ITEMS.register(name, () -> {
            var props = swordProps(name, damage);
            if (name.equals("permafrost_sword")) return Extras.freezingSword(props);
            return new Item(props) {
                @Override
                public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
                    super.hurtEnemy(stack, target, attacker);
                    if (fire > 0) target.igniteForSeconds(fire);
                }

                @Override
                public net.minecraft.world.InteractionResult use(net.minecraft.world.level.Level level,
                        net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
                    return Extras.useBossWeapon(name, level, player, hand);
                }
            };
        }));
    }

    static Item.Properties swordProps(String name, int damage) {
        var material = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            name.equals("life_reaper") ? 15 : name.equals("plague_sword") ? 750 : 2000, 9.0F, 0.0F, 15, ItemTags.NETHERITE_TOOL_MATERIALS);
        var props = new Item.Properties().setId(ITEMS.key(name)).sword(material, damage - 1.0F,
            // attack speed is 4 plus this value: 1.0, 1.2 for the Life Reaper, 1.6 for the rest
            name.equals("bone_crusher") || name.equals("war_hammer") ? -3.0F : name.equals("life_reaper") ? -2.8F : -2.4F);
        if (name.equals("frenetic_sword") || name.equals("bone_crusher")) {
            props.component(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        }
        return props;
    }

    private static void block(String name, float hardness, float resistance, int light, boolean needsTool) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> {
            var props = BlockBehaviour.Properties.of()
                .setId(BLOCKS.key(name))
                .strength(hardness, resistance)
                .lightLevel(state -> light);
            if (needsTool) props.requiresCorrectToolForDrops();
            if (name.equals("eternium_ore")) return new EterniumOre(props);
            return name.equals("powered_ancient_stone") ? new ColossusStone(props) : new Block(props);
        });
        ALL.add(ITEMS.register(name, () -> new BlockItem(block.get(),
            new Item.Properties().setId(ITEMS.key(name)).useBlockDescriptionPrefix())));
    }

    public EternalCraft(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        ModMobs.ENTITIES.register(bus);
        ModMobs.SOUNDS.register(bus);
        RuneMenu.MENUS.register(bus);
        Net.init();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            ClientMobs.register(bus);
            ClientGui.register(bus);
            ClientMusic.register(context);
        }
        net.minecraftforge.event.entity.EntityAttributeCreationEvent.BUS.addListener(ModMobs::attributes);
        net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.BUS.addListener(ModMobs::placements);
        net.minecraftforge.event.TickEvent.PlayerTickEvent.Post.BUS.addListener(Gear::onPlayerTick);
        net.minecraftforge.event.level.ChunkEvent.Load.BUS.addListener(Ruins::onChunk);
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(Ruins::onTick);
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(Extras::onServerTick);
        net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(Progression::onDeath);
        net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(Extras::dropRune);
        net.minecraftforge.event.entity.living.LivingDeathEvent.BUS.addListener(Nightmare::onDeath);
        net.minecraftforge.event.entity.player.AttackEntityEvent.BUS.addListener(Extras::onAttack);
        net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(Extras::onHurt);
        net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(Combat::onHurt);
        net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(Scaling::onHurt);
        net.minecraftforge.event.entity.EntityJoinLevelEvent.BUS.addListener(Scaling::onJoin);
        net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed.BUS.addListener(Mining::onBreakSpeed);
        net.minecraftforge.event.entity.living.LivingDamageEvent.BUS.addListener(Extras::onDamage);
        net.minecraftforge.event.entity.living.LivingHurtEvent.BUS.addListener(Infernos::onHurt);
        net.minecraftforge.event.entity.living.LivingDamageEvent.BUS.addListener(Infernos::onDamage);
        net.minecraftforge.event.entity.ProjectileImpactEvent.BUS.addListener(BossAttacks::onImpact);
        net.minecraftforge.event.RegisterCommandsEvent.BUS.addListener(Progression::commands);
        net.minecraftforge.event.entity.player.PlayerEvent.Clone.BUS.addListener(Progression::onClone);
        net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent.BUS.addListener(Progression::onCraft);
        net.minecraftforge.event.TickEvent.PlayerTickEvent.Post.BUS.addListener(Progression::onTick);
        net.minecraftforge.event.TickEvent.PlayerTickEvent.Post.BUS.addListener(HundirMap::onTick);
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem.BUS.addListener(HundirMap::onUse);
        net.minecraftforge.event.entity.living.LivingDropsEvent.BUS.addListener(HundirMap::onDrops);
        net.minecraftforge.event.entity.player.EntityItemPickupEvent.BUS.addListener(HundirMap::onPickup);
    }
}
