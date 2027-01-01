package com.eternalcraft;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class ModMobs {
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, EternalCraft.MODID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, EternalCraft.MODID);
    static final Map<MobKind, RegistryObject<EntityType<EternalMob>>> TYPES = new EnumMap<>(MobKind.class);
    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = new HashMap<>();

    static {
        for (String name : List.of("assassin.ambient", "assassin.death", "ghoul.ambient", "ghoul.death", "wraith.ambient", "wraith.hurt", "wraith.death", "decaying_giant.ambient", "decaying_giant.death", "decaying_giant.melee", "decaying_giant.spit", "nether_hound.hurt", "nether_hound.death", "ice_elemental.ambient", "ice_elemental.hurt", "ice_elemental.death", "titan.ambient", "titan.hurt", "titan.death", "nightmare.ambient", "nightmare.hurt", "nightmare.death", "nightmare.add", "nightmare.confusion", "nightmare.dark", "nightmare.dash", "nightmare.laugh", "nightmare.missile", "juggernaut.ambient", "juggernaut.hurt", "juggernaut.death", "colossus.hurt", "colossus.death", "colossus.rupture", "reaper.ambient", "reaper.hurt", "reaper.death", "hundir.hurt", "hundir.death", "infernos.hurt", "infernos.death", "infernos.burn", "infernos.conflagrate", "infernos.doomed", "infernos.fireball", "infernos.firestorm", "infernos.leap", "infernos.soulmark", "infernos.tasteflame", "titan.smash", "nightmare.laststand", "nightmare_ghost.haunt", "nightmare_ghost.dash", "nightmare_ghost.hit", "voidboss.preview", "masteries", "ice_elemental.shoot", "hundir.ambient", "hundir.start", "hundir.final", "hundir.freeze", "hundir.freeze2", "hundir.freeze3", "hundir.icevortex", "hundir.iceblast", "hundir.iceblastthrow", "hundir.iceblastexplode", "hundir.charge", "hundir.charge2", "hundir.charge3", "hundir.cascade", "hundir.hail", "music.hundir_end", "death.end_of_life")) {
            BY_NAME.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(EternalCraft.MODID, name))));
        }
        for (String boss : List.of("titan", "nightmare", "colossus", "infernos", "hundir")) {
            String name = "music." + boss;
            BY_NAME.put(name, SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(EternalCraft.MODID, name))));
        }
        for (MobKind kind : MobKind.values()) {
            TYPES.put(kind, ENTITIES.register(kind.id, () -> {
                var builder = EntityType.Builder
                    .<EternalMob>of((type, level) -> new EternalMob(type, level, kind), MobCategory.MONSTER)
                    .sized(0.6F * kind.scale, 1.95F * kind.scale);
                if (kind == MobKind.INFERNOS) builder.fireImmune();
                return builder.build(ENTITIES.key(kind.id));
            }));
        }
    }

    static SoundEvent sound(String name, SoundEvent fallback) {
        var found = BY_NAME.get(name);
        return found == null ? fallback : found.get();
    }

    static void eggs(List<RegistryObject<Item>> all) {
        for (MobKind kind : MobKind.values()) {
            if (kind == MobKind.LEVIATHAN) continue; // disabled
            String name = kind.id + "_spawn_egg";
            all.add(EternalCraft.ITEMS.register(name, () -> new SpawnEggItem(
                new Item.Properties().setId(EternalCraft.ITEMS.key(name)).spawns(TYPES.get(kind).get()))));
        }
    }

    static void attributes(EntityAttributeCreationEvent event) {
        TYPES.forEach((kind, type) -> event.put(type.get(), EternalMob.attributes(kind)));
    }

    static void placements(SpawnPlacementRegisterEvent event) {
        TYPES.forEach((kind, type) -> event.register(type.get(), SpawnPlacementTypes.ON_GROUND,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (EntityType<EternalMob> t, ServerLevelAccessor world, EntitySpawnReason reason, BlockPos pos, RandomSource random) ->
                !naturalInNightmare(world, reason) && !ghostOutsideCave(kind, world, reason, pos) && (isDayHunter(kind)
                    ? Monster.checkAnyLightMonsterSpawnRules(t, world, reason, pos, random) && dayLimit(t, world, reason, pos, random)
                    : Monster.checkMonsterSpawnRules(t, world, reason, pos, random)
                        || kind == MobKind.DECAYING_GIANT && giantByDay(t, world, reason, pos, random))
                && onSurface(kind, world, reason, pos)
                && nightThinning(kind, world, reason, random),
            SpawnPlacementRegisterEvent.Operation.REPLACE));
    }

    /** The Nightmare Ghost only appears by itself in caves; on the surface it comes on new moon nights (Arcane). */
    private static boolean ghostOutsideCave(MobKind kind, ServerLevelAccessor world, EntitySpawnReason reason, BlockPos pos) {
        return kind == MobKind.NIGHTMARE_GHOST
            && (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)
            && (pos.getY() >= world.getSeaLevel() || world.canSeeSky(pos));
    }

    /** Nothing appears by itself in the Nightmare dimension (chunks made before v89 kept the old biome). */
    private static boolean naturalInNightmare(ServerLevelAccessor world, EntitySpawnReason reason) {
        return (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION)
            && world.getLevel().dimension().identifier().toString().equals("eternalcraft:nightmare");
    }

    /** At night only half of the natural Juggernaut and Decaying Giant spawns happen. */
    private static boolean nightThinning(MobKind kind, ServerLevelAccessor world, EntitySpawnReason reason, RandomSource random) {
        if (kind != MobKind.JUGGERNAUT && kind != MobKind.DECAYING_GIANT) return true;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        return world.getLevel().getSkyDarken() < 4 || random.nextBoolean();
    }

    private static boolean isDayHunter(MobKind kind) {
        return kind == MobKind.JUGGERNAUT || kind == MobKind.REAPER;
    }

    /** They also spawn in daylight, so they are limited: only the Reaper is limited (1 in 8 attempts, 2 nearby). */
    private static boolean dayLimit(EntityType<EternalMob> type, ServerLevelAccessor world, EntitySpawnReason reason,
                                    BlockPos pos, RandomSource random) {
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        if (type == TYPES.get(MobKind.JUGGERNAUT).get()) return true;
        if (random.nextInt(8) != 0) return false;
        return world.getLevel().getEntitiesOfClass(EternalMob.class, new AABB(pos).inflate(64.0),
            mob -> mob.getType() == type).size() < 2;
    }

    /** The Decaying Giant keeps its dark spawns and also appears in the light under the open sky, without limit. */
    private static boolean giantByDay(EntityType<EternalMob> type, ServerLevelAccessor world, EntitySpawnReason reason,
                                      BlockPos pos, RandomSource random) {
        return world.getLevel().dimension() == Level.OVERWORLD && world.canSeeSky(pos)
            && Monster.checkAnyLightMonsterSpawnRules(type, world, reason, pos, random);
    }

    /** Juggernaut and Reaper only appear naturally under the open sky in the Overworld. */
    private static boolean onSurface(MobKind kind, ServerLevelAccessor world, EntitySpawnReason reason, BlockPos pos) {
        if (!isDayHunter(kind)) return true;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        return world.getLevel().dimension() != Level.OVERWORLD || world.canSeeSky(pos);
    }
}
