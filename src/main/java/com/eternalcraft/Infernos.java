package com.eternalcraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Infernos, ported from EntityNetherBoss, EntityBoulder, EntityMissile and EntityFireStorm. Server side. */
final class Infernos {
    private static final int CONFLAGRATE = 1, BURN = 2, FIRESTORM = 3, SOULMARK = 4, LEAP = 5, FIREBALL = 6,
        ENGAGE = 7, DOOM = 8;
    private static final double LEASH = 30.0;
    /** Most Fel Guards alive at the same time. */
    private static final int MAX_GUARDS = 6;
    /** Height of the middle of the original model (half of 5.4). */
    private static final double MIDDLE = 2.7;

    /** Everything one boss is doing. Dropped when the world is reloaded. */
    static final class State {
        int spell, timer, cooldown, previous, conflagrateCooldown;
        final boolean[] done = new boolean[7];
        final List<Boulder> boulders = new ArrayList<>();
        final List<Flame> flames = new ArrayList<>();
        final List<Storm> storms = new ArrayList<>();
    }

    private static final class Boulder {
        ThrowableItemProjectile visual;
        Vec3 pos, speed, pull;
        boolean spawns;
        int age;
    }

    private static final class Flame {
        Vec3 pos, speed, pull;
        int life = 16;
    }

    private static final class Storm {
        Vec3 pos;
        int age;
    }

    private static final class Mark {
        int ticks = 160;
        float damage;
        ServerPlayer player;
    }

    private static final Map<UUID, Mark> MARKS = new HashMap<>();

    // ---- boss ----

    static void tick(EternalMob boss) {
        ServerLevel level = (ServerLevel) boss.level();
        if (boss.infernos == null) boss.infernos = new State();
        State s = boss.infernos;
        var data = boss.getPersistentData();
        if (!data.getBooleanOr("ec_home", false)) {
            data.putBoolean("ec_home", true);
            data.putDouble("ec_hx", boss.getX());
            data.putDouble("ec_hy", boss.getY());
            data.putDouble("ec_hz", boss.getZ());
            data.putBoolean("ec_arena", arenaStone(level, boss.blockPosition().below()));
        }
        Vec3 home = new Vec3(data.getDoubleOr("ec_hx", boss.getX()), data.getDoubleOr("ec_hy", boss.getY()),
            data.getDoubleOr("ec_hz", boss.getZ()));
        boolean arena = data.getBooleanOr("ec_arena", false);

        // it rises out of a column of fire
        if (boss.tickCount <= 25) {
            for (int i = 0; i < 15; i++) {
                directed(level, ParticleTypes.FLAME, scatter(boss, boss.position(), 1.0), 0, 0.5, 0);
            }
            for (int i = 0; i < 5; i++) {
                directed(level, ParticleTypes.LARGE_SMOKE, scatter(boss, boss.position(), 1.0), 0, 0.2, 0);
            }
        }
        Vec3 chest = boss.position().add(0, MIDDLE + 0.5, 0);
        send(level, ParticleTypes.FLAME, chest, 3, 0.05, 0.02);

        if (arena && boss.tickCount % 10 == 0) clearBuildings(level, home);
        projectiles(level, boss, s, arena);

        ServerPlayer target = target(level, home);
        boss.setTarget(target);
        boss.repositioning = target == null;
        var speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        if (target == null) {
            // out of reach: goes back to the altar, forgets the spell and heals 1% per tick
            reset(boss, s);
            if (boss.position().distanceTo(home) > 1.0) {
                speed.setBaseValue(boss.kind.speed);
                boss.getNavigation().moveTo(home.x, home.y, home.z, 1.0);
            }
            if (boss.getHealth() < boss.getMaxHealth()) boss.heal(boss.getMaxHealth() / 100.0F);
            else data.putBoolean("ec_engaged", false);
            data.putBoolean("ec_final", false);
            boss.setExtra(0);
            return;
        }

        double distance = boss.distanceTo(target);
        if (distance < 25 && s.spell == 0 && s.cooldown == 0 && boss.getRandom().nextInt(14) == 0) pick(boss, s);
        if (s.spell == 0 && !data.getBooleanOr("ec_engaged", false)) s.spell = ENGAGE;
        float threshold = lastStand(boss);
        if (s.spell == 0 && boss.getHealth() <= threshold && !data.getBooleanOr("ec_final", false)) {
            s.spell = DOOM;
            boss.setHealth(threshold);
        }

        // a meteor every 8 s
        if (distance < 32 && boss.tickCount % 160 == 0) meteor(level, boss, s, sideways(boss), sideways(boss), true);

        int pose = s.spell == BURN ? Anim.INF_BURN : s.spell == FIREBALL ? Anim.INF_FIREBALL
            : s.spell == ENGAGE ? Anim.INF_RAGE : s.spell == DOOM ? Anim.INF_DOOM : Anim.NONE;
        if (boss.anim() != pose) boss.setAnim(pose);
        boolean rooted = s.spell == BURN || s.spell == ENGAGE || s.spell == DOOM;
        speed.setBaseValue(rooted ? 0.0 : s.spell == FIREBALL ? boss.kind.speed * 0.47 : boss.kind.speed);
        if (rooted) {
            boss.getNavigation().stop();
            face(boss, target);
        }
        if ((s.spell == ENGAGE || s.spell == DOOM) && distance < 6 && boss.tickCount % 2 == 0) push(boss, target);

        if (s.spell != 0) {
            cast(level, boss, s, target, home);
            if (s.spell != 0) s.timer++;
        }
        if (s.spell == 0) {
            s.timer = 0;
            if (s.cooldown > 0) s.cooldown--;
        }
        if (s.conflagrateCooldown > 0) s.conflagrateCooldown--;
        // the orange aura stays on after the last stand
        boss.setExtra(s.spell == ENGAGE || s.spell == DOOM || data.getBooleanOr("ec_final", false) ? 1 : 0);
    }

    /** Health (666 of 1666) where the last stand starts. */
    static float lastStand(EternalMob boss) {
        return boss.getMaxHealth() * 666.0F / 1666.0F;
    }

    /** Random spell from 1 to 6, without repeating until all were used. */
    private static void pick(EternalMob boss, State s) {
        boolean open = false;
        for (int i = 1; i <= 6; i++) open |= !s.done[i] && i != s.previous;
        if (!open) java.util.Arrays.fill(s.done, false);
        int spell;
        do {
            spell = 1 + boss.getRandom().nextInt(6);
        } while (s.done[spell] || spell == s.previous);
        s.spell = spell;
        s.previous = spell;
        s.done[spell] = true;
        s.cooldown = 40;
        s.timer = 0;
    }

    private static void cast(ServerLevel level, EternalMob boss, State s, ServerPlayer target, Vec3 home) {
        var random = boss.getRandom();
        int t = s.timer;
        switch (s.spell) {
            case CONFLAGRATE -> {
                if (s.conflagrateCooldown > 0) {
                    s.spell = 0;
                    return;
                }
                if (boss.distanceTo(target) >= 20) return; // waits until the player is close enough
                sound(boss, "conflagrate");
                Vec3 at = target.position().add(0, 0.9, 0);
                send(level, ParticleTypes.EXPLOSION, at, 4, 0.4, 0);
                send(level, ParticleTypes.LAVA, at, 17, 0.4, 0);
                send(level, ParticleTypes.FLAME, at, 16, 0.4, 0.02);
                send(level, ParticleTypes.DRIPPING_LAVA, at, 5, 0.4, 0);
                target.hurtServer(level, level.damageSources().lava(), 4.0F);
                s.conflagrateCooldown = 120;
                s.spell = 0;
            }
            case BURN -> { // flamethrower
                if (t == 1) sound(boss, "burn");
                if (t < 35) return;
                level.playSound(null, boss.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 1.0F);
                Flame flame = new Flame();
                flame.pos = boss.position().add(0, MIDDLE + 0.5, 0);
                flame.pull = aim(boss, target, flame.pos, 1.0).scale(0.1);
                flame.speed = Vec3.ZERO;
                s.flames.add(flame);
                if (t >= 65) s.spell = 0;
            }
            case FIRESTORM -> {
                sound(boss, "firestorm");
                storm(s, new Vec3(home.x + random.nextInt(15) - random.nextInt(15), boss.getY(),
                    home.z + random.nextInt(15) - random.nextInt(15)));
                s.spell = 0;
            }
            case SOULMARK -> {
                if (!MARKS.containsKey(target.getUUID())) {
                    sound(boss, "soulmark");
                    Mark mark = new Mark();
                    mark.player = target;
                    MARKS.put(target.getUUID(), mark);
                    target.sendSystemMessage(Component.literal("Your soul has been marked."));
                }
                s.spell = 0;
            }
            case LEAP -> {
                if (boss.onGround()) {
                    sound(boss, "leap");
                    Vec3 way = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
                    Vec3 old = boss.getDeltaMovement();
                    boss.setDeltaMovement(way.x * 0.4 + old.x * 0.2, 0.4, way.z * 0.4 + old.z * 0.2);
                }
                s.spell = 0;
            }
            case FIREBALL -> {
                if (t == 1) sound(boss, "fireball");
                if (t % 35 == 34) {
                    face(boss, target);
                    Vec3 from = boss.position().add(0, MIDDLE + 0.5, 0);
                    boulder(level, s, from, Vec3.ZERO, aim(boss, target, from, 1.0).scale(0.1), true);
                }
                if (t >= 70) s.spell = 0;
            }
            case ENGAGE -> { // opening: untouchable, meteors for 10 s
                if (t == 1) sound(boss, "tasteflame");
                if (t % 20 == 0) meteor(level, boss, s, sideways(boss), sideways(boss), true);
                if (t >= 200) {
                    boss.getPersistentData().putBoolean("ec_engaged", true);
                    s.spell = 0;
                }
            }
            case DOOM -> doom(level, boss, s, home);
            default -> s.spell = 0;
        }
    }

    /** Last stand at 40% health: walks to the altar and buries the arena in meteors. */
    private static void doom(ServerLevel level, EternalMob boss, State s, Vec3 home) {
        int t = s.timer;
        var data = boss.getPersistentData();
        Vec3 way = home.subtract(boss.position()).multiply(1, 0, 1);
        if (way.length() > 0.5) {
            Vec3 step = way.normalize().scale(0.25);
            boss.setDeltaMovement(step.x, boss.getDeltaMovement().y, step.z);
        } else {
            boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
        }
        if (t == 1) sound(boss, "doomed");
        Vec3 sky = boss.position().add(0, MIDDLE + 11, 0);
        boolean cast = data.getBooleanOr("ec_final", false);
        if (t < 75 && !cast) {
            send(level, ParticleTypes.SMOKE, sky, 5, 0.1, 0.18);
            send(level, ParticleTypes.POOF, sky, 5, 0.1, 0.18);
        }
        if (t >= 75 && !cast) {
            var ghast = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("ghast"));
            var spawned = ghast.spawn(level, BlockPos.containing(boss.getX(), boss.getY() + 12.8, boss.getZ()),
                EntitySpawnReason.MOB_SUMMONED);
            if (spawned != null) tag(spawned);
            for (int x = -4; x <= 4; x += 4) {
                for (int z = -4; z <= 4; z += 4) {
                    if (x == 0 && z == 0) continue;
                    boulder(level, s, sky.add(x, 0, z), new Vec3(0, -0.35, 0), new Vec3(0, -0.1, 0), true);
                }
            }
            data.putBoolean("ec_final", true);
        }
        if (t >= 100 && t % 10 == 0) meteor(level, boss, s, sideways(boss) * 2, sideways(boss) * 2, false);
        if (t >= 320) s.spell = 0;
    }

    /** -11 to 11, never closer than 3 to the middle. */
    private static int sideways(EternalMob boss) {
        var random = boss.getRandom();
        int value = random.nextInt(12) - random.nextInt(12);
        return Math.abs(value) <= 3 ? random.nextBoolean() ? 3 : -3 : value;
    }

    private static void meteor(ServerLevel level, EternalMob boss, State s, int x, int z, boolean spawns) {
        Vec3 from = boss.position().add(x, MIDDLE + 11, z);
        boulder(level, s, from, new Vec3(0, -0.22, 0), new Vec3(0, -0.05, 0), spawns);
    }

    // ---- boulders, flames and fire storms ----

    private static void boulder(ServerLevel level, State s, Vec3 from, Vec3 speed, Vec3 pull, boolean spawns) {
        Boulder b = new Boulder();
        b.pos = from;
        b.speed = speed;
        b.pull = pull;
        b.spawns = spawns;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("snowball"));
        var entity = type.spawn(level, BlockPos.containing(from), EntitySpawnReason.TRIGGERED);
        if (entity instanceof ThrowableItemProjectile ball) {
            ball.setItem(new ItemStack(Items.FIRE_CHARGE));
            ball.setNoGravity(true);
            ball.setPos(from.x, from.y, from.z);
            ball.getPersistentData().putBoolean("ec_ishot", true);
            b.visual = ball;
        }
        s.boulders.add(b);
    }

    private static void storm(State s, Vec3 at) {
        Storm storm = new Storm();
        storm.pos = at;
        s.storms.add(storm);
    }

    private static void projectiles(ServerLevel level, EternalMob boss, State s, boolean arena) {
        var random = boss.getRandom();
        var bursting = new ArrayList<Boulder>();
        s.boulders.removeIf(b -> {
            b.speed = b.speed.add(b.pull).scale(0.95);
            Vec3 next = b.pos.add(b.speed);
            Vec3 hit = trace(level, b.pos, next, 0.3);
            if (hit != null) {
                b.pos = hit;
                bursting.add(b);
                return true;
            }
            b.pos = next;
            if (b.visual != null) {
                b.visual.setDeltaMovement(next.subtract(b.visual.position()));
                b.visual.syncVelocity = true;
            }
            send(level, ParticleTypes.FLAME, next, 10, 0.4, 0);
            send(level, ParticleTypes.DRIPPING_LAVA, next, 2, 0.4, 0);
            send(level, ParticleTypes.LAVA, next, 1, 0, 0);
            if (++b.age < 100) return false;
            if (b.visual != null) b.visual.discard();
            return true;
        });
        bursting.forEach(b -> burst(level, boss, s, b, arena));

        s.flames.removeIf(f -> {
            f.speed = f.speed.add(f.pull).scale(0.95 * 0.92);
            Vec3 next = f.pos.add(f.speed);
            Vec3 hit = trace(level, f.pos, next, 0.5);
            f.pos = next;
            send(level, ParticleTypes.FLAME, next, 2, 0.15, 0);
            if (random.nextInt(3) == 0) send(level, ParticleTypes.LAVA, next, 1, 0, 0);
            if (hit == null) return --f.life <= 0;
            for (ServerPlayer player : level.players()) {
                if (fighting(player) && player.getBoundingBox().inflate(0.5).contains(hit)) {
                    player.igniteForSeconds(4);
                    player.hurtServer(level, level.damageSources().mobAttack(boss), 3.0F);
                }
            }
            return true;
        });

        s.storms.removeIf(storm -> {
            for (int i = 0; i < 6; i++) {
                directed(level, ParticleTypes.FLAME, scatter(boss, storm.pos, 1.0), 0, 0.2, 0);
            }
            if (random.nextInt(2) == 0) send(level, ParticleTypes.LAVA, storm.pos, 1, 0.5, 0);
            for (ServerPlayer player : level.players()) {
                if (fighting(player) && player.position().distanceTo(storm.pos) < 2.0) player.igniteForSeconds(6);
            }
            return ++storm.age >= 195;
        });
    }

    /** First point of the step that touches a solid block or a player. Null if the way is free. */
    private static Vec3 trace(ServerLevel level, Vec3 from, Vec3 to, double margin) {
        Vec3 way = to.subtract(from);
        int steps = 1 + (int) (way.length() / 0.25);
        for (int i = 1; i <= steps; i++) {
            Vec3 point = from.add(way.scale((double) i / steps));
            if (level.getBlockState(BlockPos.containing(point)).isSolidRender()) return point;
            for (ServerPlayer player : level.players()) {
                if (fighting(player) && player.getBoundingBox().inflate(margin).contains(point)) return point;
            }
        }
        return null;
    }

    /** A boulder breaking: blast, fire, and often a Fel Guard inside a fire storm. */
    private static void burst(ServerLevel level, EternalMob boss, State s, Boulder b, boolean arena) {
        Vec3 at = b.pos;
        if (b.visual != null) b.visual.discard();
        for (ServerPlayer player : level.players()) {
            if (fighting(player) && player.getBoundingBox().inflate(0.4).contains(at)) {
                player.hurtServer(level, level.damageSources().mobAttack(boss), 4.0F);
            }
        }
        level.explode(boss, at.x, at.y, at.z, 1.65F, Level.ExplosionInteraction.NONE);
        BlockPos center = BlockPos.containing(at);
        if (arena) {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                if (boss.getRandom().nextInt(3) == 0 && level.getBlockState(pos).isAir()
                        && level.getBlockState(pos.below()).isSolidRender()) {
                    level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                }
            }
        }
        if (!b.spawns) return;
        BlockPos spot = level.getBlockState(center).isSolidRender() ? center.above() : center;
        int guards = level.getEntitiesOfClass(EternalMob.class, boss.getBoundingBox().inflate(150.0),
            m -> m.kind == MobKind.FEL_GUARD && m.isAlive()
                && m.getPersistentData().getBooleanOr("ec_infernal", false)).size();
        if (guards < MAX_GUARDS) {
            var guard = ModMobs.TYPES.get(MobKind.FEL_GUARD).get().spawn(level, spot, EntitySpawnReason.MOB_SUMMONED);
            if (guard != null) {
                tag(guard);
                guard.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
                guard.setHealth(60.0F);
            }
        }
        storm(s, at);
    }

    /** Marks what Infernos brought: no loot, and gone when he dies. */
    private static void tag(net.minecraft.world.entity.Entity entity) {
        entity.getPersistentData().putBoolean("ec_summoned", true);
        entity.getPersistentData().putBoolean("ec_infernal", true);
    }

    static boolean onImpact(ProjectileImpactEvent event) {
        var ball = event.getProjectile();
        if (ball.level().isClientSide() || !ball.getPersistentData().getBooleanOr("ec_ishot", false)) return false;
        // the damage and the blast are worked out by the boss: this one is only the picture
        event.setImpactResult(event.getRayTraceResult() instanceof EntityHitResult
            ? ProjectileImpactEvent.ImpactResult.SKIP_ENTITY
            : ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        return true;
    }

    // ---- death and cleanup ----

    static void death(EternalMob boss, ServerLevel level, int time) {
        if (boss.anim() != Anim.INF_FIREBALL) boss.setAnim(Anim.INF_FIREBALL); // arms open while he falls apart
        Vec3 chest = boss.position().add(0, MIDDLE + 0.5, 0);
        send(level, ParticleTypes.FLAME, chest, 40, 0.1, 0.17);
        if (time < 20) return;
        send(level, ParticleTypes.LAVA, chest, 45, 0.3, 0);
        send(level, ParticleTypes.LARGE_SMOKE, chest, 45, 0.3, 0.17);
    }

    /** Called when the boss dies or leaves the world. */
    static void cleanup(EternalMob boss, ServerLevel level, boolean killed) {
        if (boss.infernos != null) reset(boss, boss.infernos);
        if (!killed) return;
        for (var entity : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                boss.getBoundingBox().inflate(150.0), m -> m.getPersistentData().getBooleanOr("ec_infernal", false))) {
            entity.discard();
        }
    }

    private static void reset(EternalMob boss, State s) {
        s.boulders.forEach(b -> {
            if (b.visual != null) b.visual.discard();
        });
        s.boulders.clear();
        s.flames.clear();
        s.storms.clear();
        s.spell = 0;
        s.timer = 0;
        if (boss.anim() != Anim.NONE && boss.isAlive()) boss.setAnim(Anim.NONE);
    }

    // ---- Soul Mark ----

    static void serverTick() {
        var ended = new ArrayList<Mark>();
        MARKS.values().removeIf(mark -> {
            if (!mark.player.isAlive() || mark.player.isRemoved()) return true;
            var level = (ServerLevel) mark.player.level();
            if (mark.ticks % 5 == 0) {
                send(level, new DustParticleOptions(0xFF1010, 1.0F), mark.player.position().add(0, 2.1, 0), 4, 0.25, 0);
            }
            if (--mark.ticks > 0) return false;
            ended.add(mark);
            return true;
        });
        // outside the loop: the damage must not count for the mark that just ended
        for (Mark mark : ended) {
            if (mark.damage <= 0) continue;
            var level = (ServerLevel) mark.player.level();
            mark.player.hurtServer(level, level.damageSources().magic(), mark.damage / 2.0F);
            send(level, new DustParticleOptions(0xFF1010, 1.5F), mark.player.position().add(0, 1, 0), 14, 0.4, 0);
            send(level, ParticleTypes.LARGE_SMOKE, mark.player.position().add(0, 1, 0), 3, 0.3, 0.02);
        }
    }

    /** A marked player takes 50% more damage... */
    static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && MARKS.containsKey(player.getUUID())) {
            event.setAmount(event.getAmount() * 1.5F);
        }
    }

    /** ...and half of everything taken while marked comes back at the end. */
    static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Mark mark = MARKS.get(player.getUUID());
        if (mark != null) mark.damage += event.getAmount();
    }

    // ---- helpers ----

    private static boolean arenaStone(ServerLevel level, BlockPos pos) {
        var id = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
        return id != null && id.getNamespace().equals(EternalCraft.MODID) && id.getPath().equals("infernal_stone");
    }

    /** "Can't build near bosses": whatever is put inside the arena disappears. Chests are left alone. */
    private static void clearBuildings(ServerLevel level, Vec3 home) {
        BlockPos base = BlockPos.containing(home);
        boolean removed = false;
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-19, 0, -19), base.offset(18, 5, 18))) {
            var state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.is(Blocks.FIRE)
                    || state.is(Blocks.SOUL_FIRE) || level.getBlockEntity(pos) != null) continue;
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            removed = true;
        }
        if (!removed) return;
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(home) < LEASH) {
                player.sendSystemMessage(Component.literal("Can't build near bosses"));
            }
        }
    }

    private static boolean fighting(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static ServerPlayer target(ServerLevel level, Vec3 home) {
        ServerPlayer best = null;
        for (ServerPlayer player : level.players()) {
            if (!fighting(player) || player.position().distanceTo(home) > LEASH) continue;
            if (best == null || player.position().distanceToSqr(home) < best.position().distanceToSqr(home)) best = player;
        }
        return best;
    }

    /** Direction to the player, with a little scatter that grows with the distance. */
    private static Vec3 aim(EternalMob boss, ServerPlayer target, Vec3 from, double height) {
        var random = boss.getRandom();
        double spread = Math.sqrt(boss.distanceTo(target)) * 0.5;
        return target.position().add(random.nextGaussian() * spread, height, random.nextGaussian() * spread)
            .subtract(from).normalize();
    }

    private static void face(EternalMob boss, ServerPlayer target) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - boss.getX()), target.getZ() - boss.getZ()));
        boss.setYRot(yaw);
        boss.yBodyRot = yaw;
        boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private static void push(EternalMob boss, ServerPlayer target) {
        Vec3 out = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(0.6);
        target.setDeltaMovement(out.x, target.onGround() ? 0.08 : -0.1, out.z);
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
    }

    private static void sound(EternalMob boss, String name) {
        SoundEvent event = ModMobs.sound("infernos." + name, SoundEvents.BLAZE_SHOOT.value());
        boss.playSound(event, 3.0F, 1.0F);
    }

    private static Vec3 scatter(EternalMob boss, Vec3 at, double radius) {
        var random = boss.getRandom();
        return at.add((random.nextDouble() - random.nextDouble()) * radius, 0,
            (random.nextDouble() - random.nextDouble()) * radius);
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** One particle moving in the given direction. */
    private static void directed(ServerLevel level, ParticleOptions particle, Vec3 at, double x, double y, double z) {
        level.sendParticles(particle, at.x, at.y, at.z, 0, x, y, z, 1.0);
    }
}
