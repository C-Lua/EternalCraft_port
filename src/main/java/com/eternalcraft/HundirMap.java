package com.eternalcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Map dropped by Infernos: a vanilla filled map marked with a tag. Right click in the Overworld draws the
 * Hundir arena nearest to the player; right click in the Nether burns. Also makes the Infernos drops fireproof.
 */
final class HundirMap {
    private static final String TAG = "ec_hundir_map";
    private static final String FIREPROOF = "ec_fireproof_drop";
    private static final int CURSE_ORANGE = 0xFF8C1A;
    private static final int CURSE_COOLDOWN = 600; // 30 s
    private static final float CURSE_DAMAGE = 2.0F; // one heart

    /** Adds the map to the Infernos loot; none of it burns in the fire and lava of his arena. */
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof EternalMob boss) || boss.kind != MobKind.INFERNOS
                || !(boss.level() instanceof ServerLevel level) || event.getDrops().isEmpty()) return;
        event.getDrops().forEach(HundirMap::fireproof);
        // the blank rune is spawned before the loot is collected, so it is not in the list
        level.getEntitiesOfClass(ItemEntity.class, boss.getBoundingBox().inflate(2.0), item -> item.tickCount == 0)
            .forEach(HundirMap::fireproof);
        var killer = event.getSource().getEntity() instanceof ServerPlayer player ? player
            : level.getNearestPlayer(boss, 64.0) instanceof ServerPlayer near ? near : null;
        var map = boss.spawnAtLocation(level, create(killer));
        if (map != null) fireproof(map);
    }

    /** Gives the dropped stack the fire resistance of netherite, marked so that it is removed on pickup. */
    private static void fireproof(ItemEntity drop) {
        ItemStack stack = drop.getItem().copy();
        if (stack.has(DataComponents.DAMAGE_RESISTANT)) return;
        stack.set(DataComponents.DAMAGE_RESISTANT,
            new ItemStack(Items.NETHERITE_INGOT).get(DataComponents.DAMAGE_RESISTANT));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(FIREPROOF, true));
        drop.setItem(stack);
    }

    /** Back to a normal item before it enters the inventory, so that it still stacks with the others. */
    static void onPickup(EntityItemPickupEvent event) {
        ItemStack stack = event.getItem().getItem();
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!data.getBooleanOr(FIREPROOF, false)) return;
        stack.remove(DataComponents.DAMAGE_RESISTANT);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(FIREPROOF));
    }

    private static ItemStack create(ServerPlayer owner) {
        var stack = new ItemStack(Items.FILLED_MAP);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(TAG, true));
        stack.set(DataComponents.ITEM_NAME, name(owner));
        return stack;
    }

    private static boolean isHundirMap(ItemStack stack) {
        return stack.is(Items.FILLED_MAP)
            && stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(TAG, false);
    }

    private static Component name(ServerPlayer player) {
        boolean known = player != null && Progression.earned(player, "kill_hundir");
        return Component.literal(known ? "Hundir's Sanctuary" : "???");
    }

    /** The name follows the player holding the map: it is revealed once they have killed the Hundir. */
    static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!isHundirMap(stack)) continue;
            Component name = name(player);
            if (!name.equals(stack.get(DataComponents.ITEM_NAME))) stack.set(DataComponents.ITEM_NAME, name);
        }
    }

    static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (!isHundirMap(stack)) return;
        var level = (ServerLevel) player.level();
        if (level.dimension() == Level.NETHER) curse(level, player);
        else if (level.dimension() == Level.OVERWORLD) reveal(level, player, stack);
    }

    private static void reveal(ServerLevel overworld, ServerPlayer player, ItemStack stack) {
        BlockPos arena = find(overworld, player.blockPosition());
        if (arena == null) {
            message(player, "The map stays blank...");
            return;
        }
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        // already showing this arena: no need for a new map
        if (stack.has(DataComponents.MAP_ID) && data.getIntOr("ec_x", 0) == arena.getX()
                && data.getIntOr("ec_z", 0) == arena.getZ()) return;
        var id = overworld.getFreeMapId();
        overworld.setMapData(id, MapItemSavedData.createFresh(
            arena.getX(), arena.getZ(), (byte) 2, true, true, Level.OVERWORLD));
        stack.set(DataComponents.MAP_ID, id);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt("ec_x", arena.getX());
            tag.putInt("ec_z", arena.getZ());
        });
        MapItem.renderBiomePreviewMap(overworld, stack);
        MapItemSavedData.addTargetDecoration(stack, arena, "+", MapDecorationTypes.RED_X);
    }

    /**
     * Chest pillar (the only part above the ground) of the Hundir arena nearest to the player, built or not
     * yet. Repeats the rolls of Ruins.onChunk without loading chunks. Null if there is none within 400 chunks.
     */
    private static BlockPos find(ServerLevel overworld, BlockPos from) {
        int cx = from.getX() >> 4, cz = from.getZ() >> 4;
        BlockPos best = null;
        for (int r = 0; r <= 400; r++) {
            // the pillar is up to 37 blocks from its chunk corner: farther rings cannot be closer than this
            double reach = r * 16 - 37;
            if (best != null && reach > 0 && reach * reach > best.distSqr(from.atY(70))) break;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz += Math.abs(dx) == r ? 1 : Math.max(1, 2 * r)) {
                    int x = (cx + dx) << 4, z = (cz + dz) << 4;
                    var random = new java.util.Random(overworld.getSeed() ^ (x * 341873128712L + z * 132897987541L));
                    random.nextInt(16);
                    random.nextInt(128);
                    random.nextInt(16);
                    if (random.nextInt(125) == 0 || random.nextInt(100) == 0 || random.nextInt(150) != 0) continue;
                    BlockPos pillar = new BlockPos(x + 19, 70, z + 37);
                    // asked high up, so a cave biome never hides the surface one
                    if (!snowy(overworld.getBiome(pillar.atY(256)))) continue;
                    if (best == null || pillar.distSqr(from.atY(70)) < best.distSqr(from.atY(70))) best = pillar;
                }
            }
        }
        return best;
    }

    /** Same biomes where Ruins builds the arena. */
    private static boolean snowy(Holder<Biome> biome) {
        return biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES)
            || biome.is(Biomes.SNOWY_TAIGA) || biome.is(Biomes.SNOWY_BEACH) || biome.is(Biomes.SNOWY_SLOPES)
            || biome.is(Biomes.GROVE) || biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.JAGGED_PEAKS)
            || biome.is(Biomes.FROZEN_RIVER) || biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN);
    }

    private static void message(ServerPlayer player, String text) {
        player.connection.send(new ClientboundSetActionBarTextPacket(
            Component.literal(text).withStyle(style -> style.withColor(CURSE_ORANGE))));
    }

    private static void curse(ServerLevel level, ServerPlayer player) {
        // kept on the player, so another copy of the map does not skip the wait
        var data = player.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr("ec_curse_until", 0L)) return;
        data.putLong("ec_curse_until", now + CURSE_COOLDOWN);
        message(player, "Looks cursed in this dimension...");
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(),
            40, 0.35, 0.6, 0.35, 0.02);
        player.hurtServer(level, level.damageSources().magic(), CURSE_DAMAGE);
    }
}
