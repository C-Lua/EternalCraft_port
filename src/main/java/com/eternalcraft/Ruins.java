package com.eternalcraft;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.List;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Boss dungeons, extracted from the original generators. */
final class Ruins {
    private record Job(ServerLevel level, String name, BlockPos origin) {}
    private static final ArrayDeque<Job> QUEUE = new ArrayDeque<>();
    static void onChunk(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)) return;
        var pos = event.getChunk().getPos();
        int x = pos.getMinBlockX(), z = pos.getMinBlockZ();
        var random = new java.util.Random(level.getSeed() ^ (x * 341873128712L + z * 132897987541L));
        if (level.dimension() == Level.NETHER) {
            if (random.nextInt(100) == 0) add(level, "infernos", x, 70, z);
        } else if (level.dimension() == Level.OVERWORLD) {
            add(level, "chest", x + random.nextInt(16), random.nextInt(128), z + random.nextInt(16));
            if (random.nextInt(125) == 0) add(level, "titan", x, 64, z);
            // the Colossus temple: the desert check happens when it is built
            else if (random.nextInt(100) == 0) add(level, "colossus", x, 0, z);
            else if (random.nextInt(150) == 0) add(level, "ice", x, 40, z);
            if (random.nextInt(60) == 0) add(level, "surface", x + random.nextInt(16), 0, z + random.nextInt(16));
        }
    }

    private static void loot(ServerLevel level, BlockPos pos, String table) {
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "execute in " + level.dimension().identifier() + " run loot insert " + pos.getX() + " " + pos.getY() + " "
            + pos.getZ() + " loot eternalcraft:chests/" + table);
    }

    /** Loose chest: one try per chunk, only where there is air over solid ground. */
    private static void looseChest(ServerLevel level, BlockPos pos) {
        var below = pos.below();
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(below).isSolidRender()) return;
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        loot(level, pos, "loose");
    }

    /** Small chest on the ground, under the open sky. */
    private static void surfaceChest(ServerLevel level, BlockPos column) {
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            column.getX(), column.getZ());
        BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isSolidRender()) return;
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        loot(level, pos, "surface");
    }

    private static void add(ServerLevel level, String name, int x, int y, int z) {
        synchronized (QUEUE) {
            QUEUE.add(new Job(level, name, new BlockPos(x, y, z)));
        }
    }

    static void onTick(TickEvent.ServerTickEvent.Post event) {
        for (int i = 0; i < 8; i++) if (!next()) break;
    }

    private static boolean next() {
        Job job;
        synchronized (QUEUE) {
            job = QUEUE.poll();
        }
        if (job == null) return false;
        if (job.name.equals("chest")) {
            looseChest(job.level, job.origin);
            return true;
        }
        // the ice palace only appears in snowy biomes
        if (job.name.equals("surface")) {
            surfaceChest(job.level, job.origin);
            return true;
        }
        if (job.name.equals("colossus")) {
            var temple = onDesert(job);
            if (temple != null) build(temple);
            return false;
        }
        if (job.name.equals("ice")) {
            var palace = onSnow(job);
            if (palace != null) build(palace);
            return false;
        }
        build(job);
        return false;
    }

    /** Buries the palace: only the pillar with the chest (above layer 22) stays over the ground. */
    private static Job onSnow(Job job) {
        int x = job.origin.getX() + 19, z = job.origin.getZ() + 37; // the chest pillar
        job.level.getChunk(x >> 4, z >> 4);
        int ground = job.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!snowy(job.level.getBiome(new BlockPos(x, ground, z)))) return null;
        return new Job(job.level, job.name, new BlockPos(job.origin.getX(), ground - 23, job.origin.getZ()));
    }

    /** Moves the temple to the surface, with its floor at ground level. Null outside deserts and badlands. */
    private static Job onDesert(Job job) {
        int x = job.origin.getX() + 8, z = job.origin.getZ() + 22; // the entrance door
        job.level.getChunk(x >> 4, z >> 4); // an unloaded chunk would report the bottom of the world
        int ground = job.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var biome = job.level.getBiome(new BlockPos(x, ground, z));
        if (!desert(biome)) return null;
        return new Job(job.level, job.name, new BlockPos(job.origin.getX(), ground - 4, job.origin.getZ()));
    }

    /** Ice and snow biomes. The vanilla ones are listed so none depends on the tag alone. */
    private static boolean snowy(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        return biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES)
            || biome.is(Biomes.SNOWY_TAIGA) || biome.is(Biomes.SNOWY_BEACH) || biome.is(Biomes.SNOWY_SLOPES)
            || biome.is(Biomes.GROVE) || biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.JAGGED_PEAKS)
            || biome.is(Biomes.FROZEN_RIVER) || biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN);
    }

    private static boolean desert(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        return biome.is(Biomes.DESERT) || biome.is(Biomes.BADLANDS) || biome.is(Biomes.ERODED_BADLANDS)
            || biome.is(Biomes.WOODED_BADLANDS);
    }

    /**
     * Door of the nearest Colossus temple, built or not yet. Repeats the rolls of onChunk, ring by ring,
     * without loading chunks. Null if there is none within 400 chunks.
     */
    static BlockPos findColossus(ServerLevel overworld, BlockPos from) {
        int cx = from.getX() >> 4, cz = from.getZ() >> 4;
        for (int r = 0; r <= 400; r++) {
            BlockPos best = null;
            for (int dx = -r; dx <= r; dx++) {
                // only the edge of the ring
                for (int dz = -r; dz <= r; dz += Math.abs(dx) == r ? 1 : Math.max(1, 2 * r)) {
                    int x = (cx + dx) << 4, z = (cz + dz) << 4;
                    var random = new java.util.Random(overworld.getSeed() ^ (x * 341873128712L + z * 132897987541L));
                    random.nextInt(16);
                    random.nextInt(128);
                    random.nextInt(16);
                    if (random.nextInt(125) == 0 || random.nextInt(100) != 0) continue;
                    BlockPos door = new BlockPos(x + 8, 70, z + 22);
                    if (!desert(overworld.getBiome(door))) continue;
                    if (best == null || door.distSqr(from) < best.distSqr(from)) best = door;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /** Joins the redstone wires and starts the torch under the stone switched off, so the trap stays armed. */
    private static void arm(Job job) {
        for (BlockPos pos : BlockPos.betweenClosed(job.origin, job.origin.offset(17, 3, 42))) {
            var state = job.level.getBlockState(pos);
            if (state.is(Blocks.REDSTONE_WIRE)) {
                job.level.setBlock(pos, Block.updateFromNeighbourShapes(state, job.level, pos),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        BlockPos torch = job.origin.offset(8, 2, 37);
        var state = job.level.getBlockState(torch);
        if (state.is(Blocks.REDSTONE_TORCH)) {
            job.level.setBlock(torch, state.setValue(BlockStateProperties.LIT, false),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static void build(Job job) {
        var path = "/data/eternalcraft/ruins/" + job.name + ".txt.gz";
        try (var in = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(Ruins.class.getResourceAsStream(path)), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                String[] p = line.split(" ");
                BlockPos pos = job.origin.offset(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                Block block = ForgeRegistries.BLOCKS.getValue(Identifier.parse(p[3]));
                job.level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (job.level.getBlockEntity(pos) instanceof ChestBlockEntity) loot(job.level, pos, job.name.equals("ice") ? "hundir" : job.name);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (job.name.equals("colossus")) arm(job);
        if (job.name.equals("ice")) summon(job.level, MobKind.HUNDIR, job.origin.offset(20, 1, 20));
    }

    private static void summon(ServerLevel level, MobKind kind, BlockPos pos) {
        ModMobs.TYPES.get(kind).get().spawn(level, pos, EntitySpawnReason.TRIGGERED);
    }
}
