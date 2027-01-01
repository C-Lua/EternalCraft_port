package com.eternalcraft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Nightmare, ported from EntityNightmare, EntityNightmareMissile and the two "Add" mobs. Server side. */
final class Nightmare {
    /** Values of the synced "extra", read by the client. */
    static final int AURA = 1, HIDDEN = 2;

    static final class State {
        final Set<UUID> fighters = new HashSet<>();
        final List<Missile> missiles = new ArrayList<>();
        /** The next hit after a dash blinds. */
        boolean dashing;
    }

    private static final class Missile {
        Vec3 pos, speed = Vec3.ZERO, pull;
        int age;
    }

    static void tick(EternalMob boss) {
        ServerLevel level = (ServerLevel) boss.level();
        if (boss.nightmare == null) boss.nightmare = new State();
        State s = boss.nightmare;
        var data = boss.getPersistentData();
        var random = boss.getRandom();

        send(level, ParticleTypes.LARGE_SMOKE, boss.position().add(0, 1.0, 0), 1, 0.3);
        missiles(level, boss, s);
        if (boss.isRemoved()) return; // that missile killed the last opponent

        // last stand: 20 health or less
        if (boss.getHealth() <= 20.0F) {
            if (!data.getBooleanOr("ec_last", false)) {
                data.putBoolean("ec_last", true);
                removeAdds(boss, level);
                sound(boss, "laststand");
                flash(level, boss, 8, 0x40FFFFFF);
                boss.setHealth(12.0F);
                boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(12.0);
            }
        } else if (data.getBooleanOr("ec_last", false)) {
            data.putBoolean("ec_last", false);
            boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(boss.kind.damage);
        }
        boolean last = data.getBooleanOr("ec_last", false);
        boolean hidden = data.getBooleanOr("ec_phase2", false);
        boss.setExtra(hidden ? HIDDEN : last ? AURA : 0);

        ServerPlayer target = target(level, boss);
        boss.setTarget(target);
        var speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.setBaseValue(hidden ? 0.0 : last ? boss.kind.speed * 1.08 : boss.kind.speed);
        boss.repositioning = hidden;
        if (target == null) {
            // nobody around: heals 1% per tick and the fight starts over
            if (boss.getHealth() < boss.getMaxHealth()) boss.heal(boss.getMaxHealth() / 100.0F);
            else reset(data);
            data.putBoolean("ec_phase2", false);
            return;
        }
        s.fighters.add(target.getUUID());
        double distance = boss.distanceTo(target);
        int stage = data.getIntOr("ec_stage", 0);

        if (!hidden && distance > 16 && distance < 38) {
            Vec3 way = flat(target.position().subtract(boss.position()));
            Vec3 old = boss.getDeltaMovement();
            boss.setDeltaMovement(way.x * 0.3 + old.x * 0.2, old.y, way.z * 0.3 + old.z * 0.2);
        }
        if (!hidden && (distance < 16 && random.nextInt(22) == 0 || last && random.nextInt(16) == 0)) {
            if (random.nextInt(3) == 0) {
                teleport(boss, level);
                if (random.nextInt(3) == 0) add(level, boss, MobKind.ASSASSIN, boss.position(), target);
                else if (!last) add(level, boss, MobKind.REAPER, boss.position(), target);
            } else {
                teleport(boss, level);
            }
        }
        if (!hidden && !last && distance < 16 && random.nextInt(20) == 0 && !target.hasEffect(MobEffects.BLINDNESS)) {
            s.dashing = true;
            Vec3 way = flat(target.position().subtract(boss.position()));
            boss.setDeltaMovement(way.x * 2.9, 0.1, way.z * 2.9);
            sound(boss, "dash");
        }
        if (boss.getHealth() < 160.0F && stage == 1) {
            // phase 2: he disappears and sends the reapers
            add(level, boss, MobKind.ASSASSIN, boss.position(), target);
            data.putInt("ec_stage", 2);
            data.putBoolean("ec_phase2", true);
            data.putInt("ec_timer", 0);
            data.putInt("ec_reapers", 0);
            hidden = true;
            sound(boss, "add");
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 440, 0));
            target.sendSystemMessage(Component.literal("Phase 2"));
        }
        if (hidden) {
            boss.getNavigation().stop();
            boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
            int timer = data.getIntOr("ec_timer", 0);
            if (timer == 30 && data.getIntOr("ec_reapers", 0) <= 10) {
                Vec3 spot = target.position().add(around(boss), 0, around(boss));
                add(level, boss, MobKind.REAPER, spot, target);
                data.putInt("ec_reapers", data.getIntOr("ec_reapers", 0) + 1);
                timer = 0;
            }
            if (++timer > 57) {
                data.putBoolean("ec_phase2", false);
                timer = 0;
                sound(boss, "laugh");
            }
            data.putInt("ec_timer", timer);
        }
        if (boss.getHealth() < 250.0F && stage == 0 && !hidden) {
            add(level, boss, MobKind.ASSASSIN, boss.position(), target);
            add(level, boss, MobKind.REAPER, boss.position(), target);
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 220, 0));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 260, 0));
            sound(boss, "confusion");
            data.putInt("ec_stage", 1);
        }
        if (!hidden && !last && distance < 16 && random.nextInt(80) == 0) shoot(boss, s, target);
    }

    private static void reset(net.minecraft.nbt.CompoundTag data) {
        data.putInt("ec_stage", 0);
        data.putInt("ec_reapers", 0);
        data.putInt("ec_timer", 0);
    }

    /** -9 to 9, never closer than 5. */
    private static int around(EternalMob boss) {
        var random = boss.getRandom();
        int value = random.nextInt(10) - random.nextInt(10);
        return Math.abs(value) <= 4 ? random.nextBoolean() ? 5 : -5 : value;
    }

    // ---- hits ----

    /** Damage he actually takes; 0 means the hit is ignored. */
    static float limit(EternalMob boss, Entity attacker, float amount) {
        var data = boss.getPersistentData();
        if (boss.level() instanceof ServerLevel level && boss.getRandom().nextInt(5) == 0
                && !data.getBooleanOr("ec_phase2", false)) {
            teleport(boss, level);
        }
        if (data.getBooleanOr("ec_phase2", false)) return 0.0F;
        // the level scaling divides the damage afterwards: the limit is on what he really takes
        float most = data.getBooleanOr("ec_last", false) ? 1.0F : cap(boss, attacker) * Scaling.toughness(boss);
        return Math.min(amount, most);
    }

    /** 10 per hit until the player has beaten him once, then 20. Chosen on the first hit of each fight. */
    private static float cap(EternalMob boss, Entity attacker) {
        var data = boss.getPersistentData();
        int cap = data.getIntOr("ec_cap", 0);
        if (cap == 0) {
            ServerPlayer player = attacker instanceof ServerPlayer hitter ? hitter
                : boss.getTarget() instanceof ServerPlayer target ? target : null;
            if (player == null) return 10.0F;
            cap = Progression.earned(player, "kill_nightmare") ? 20 : 10;
            data.putInt("ec_cap", cap);
        }
        return cap;
    }

    /** Runs after the other damage changes, so that bonuses (Fatality) can't go over the limit. */
    static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof EternalMob boss) || boss.kind != MobKind.NIGHTMARE
                || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float most = boss.getPersistentData().getBooleanOr("ec_last", false)
            ? 1.0F : cap(boss, event.getSource().getEntity());
        event.setAmount(Math.min(event.getAmount(), most));
    }

    static void onHit(EternalMob boss, ServerPlayer victim) {
        if (boss.nightmare == null || !boss.nightmare.dashing) return;
        boss.nightmare.dashing = false;
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 240, 0));
        sound(boss, "dark");
    }

    // ---- teleport ----

    private static void teleport(EternalMob boss, ServerLevel level) {
        var random = boss.getRandom();
        Vec3 from = boss.position();
        double x = from.x + (random.nextDouble() - 0.5) * 20.0;
        double z = from.z + (random.nextDouble() - 0.5) * 20.0;
        BlockPos pos = BlockPos.containing(x, from.y + random.nextInt(64) - 32, z);
        if (!level.hasChunkAt(pos)) return;
        int steps = 0;
        while (steps++ < 64 && !level.getBlockState(pos.below()).isSolidRender()) pos = pos.below();
        Vec3 to = new Vec3(x, pos.getY(), z);
        var box = boss.getBoundingBox().move(to.subtract(from));
        if (!level.getBlockState(pos.below()).isSolidRender() || !level.getFluidState(pos).isEmpty()
                || !level.noCollision(boss, box)) return;
        boss.teleportTo(to.x, to.y, to.z);
        for (int i = 0; i < 48; i++) {
            send(level, ParticleTypes.LARGE_SMOKE, from.lerp(to, i / 47.0).add(0, 1.0, 0), 3, 0.4);
        }
        sound(boss, "dash");
    }

    // ---- shadow missile ----

    private static void shoot(EternalMob boss, State s, ServerPlayer target) {
        Missile missile = new Missile();
        missile.pos = boss.position().add(0, 1.5, 0);
        var random = boss.getRandom();
        double spread = Math.sqrt(boss.distanceTo(target)) * 0.5;
        missile.pull = target.position().add(random.nextGaussian() * spread, 1.0, random.nextGaussian() * spread)
            .subtract(missile.pos).normalize().scale(0.1);
        s.missiles.add(missile);
        sound(boss, "missile");
    }

    private static void missiles(ServerLevel level, EternalMob boss, State s) {
        s.missiles.removeIf(m -> {
            m.speed = m.speed.add(m.pull).scale(0.95 * 0.9);
            Vec3 next = m.pos.add(m.speed);
            ServerPlayer hit = null;
            for (ServerPlayer player : level.players()) {
                if (fighting(player) && player.getBoundingBox().inflate(0.6).contains(next)) hit = player;
            }
            m.pos = next;
            send(level, ParticleTypes.LARGE_SMOKE, next, 5, 0.25);
            if (hit == null) return level.getBlockState(BlockPos.containing(next)).isSolidRender() || ++m.age > 200;
            for (ServerPlayer player : level.players()) {
                if (fighting(player) && player.distanceTo(hit) < 4.0F) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 180, 0));
                }
            }
            hit.hurtServer(level, level.damageSources().mobAttack(boss), 2.0F);
            return true;
        });
    }

    // ---- his mobs ----

    private static void add(ServerLevel level, EternalMob boss, MobKind kind, Vec3 at, ServerPlayer target) {
        var mob = ModMobs.TYPES.get(kind).get().spawn(level, BlockPos.containing(at), EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) return;
        var data = mob.getPersistentData();
        data.putString("ec_master", boss.getStringUUID());
        data.putBoolean("ec_summoned", true);
        data.putBoolean("ec_scaled", true); // level 1, as in the original
        boolean reaper = kind == MobKind.REAPER;
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(reaper ? 25.0 : 8.0);
        mob.setHealth(reaper ? 25.0F : 8.0F);
        mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(reaper ? 10.0 : 4.0);
        mob.setTarget(target);
        send(level, ParticleTypes.LARGE_SMOKE, mob.position().add(0, 1.0, 0), 12, 0.4);
    }

    static boolean summonedByHim(EternalMob mob) {
        return !mob.getPersistentData().getStringOr("ec_master", "").isEmpty();
    }

    /** A mob whose master is gone (it was out of reach when he left) disappears too. */
    static boolean orphan(EternalMob mob) {
        if (!summonedByHim(mob) || mob.tickCount < 100 || mob.tickCount % 20 != 0) return false;
        var master = ((ServerLevel) mob.level())
            .getEntity(UUID.fromString(mob.getPersistentData().getStringOr("ec_master", "")));
        return master == null || !master.isAlive();
    }

    static void removeAdds(EternalMob boss, ServerLevel level) {
        String id = boss.getStringUUID();
        for (EternalMob mob : level.getEntitiesOfClass(EternalMob.class, boss.getBoundingBox().inflate(200.0),
                m -> id.equals(m.getPersistentData().getStringOr("ec_master", "")))) {
            send(level, ParticleTypes.POOF, mob.position().add(0, 1.0, 0), 12, 0.4);
            mob.discard();
        }
    }

    // ---- the player dies, or he does ----

    /** The player he was fighting died: he and his mobs vanish, leaving a Nightmare Spawner behind. */
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var level = (ServerLevel) player.level();
        for (EternalMob boss : level.getEntitiesOfClass(EternalMob.class, player.getBoundingBox().inflate(200.0),
                m -> m.kind == MobKind.NIGHTMARE && m.isAlive() && m.nightmare != null
                    && m.nightmare.fighters.contains(player.getUUID()))) {
            boss.nightmare.fighters.remove(player.getUUID());
            // in multiplayer the fight goes on while another of his opponents is still there
            if (level.players().stream().anyMatch(other -> other != player && fighting(other)
                    && boss.nightmare.fighters.contains(other.getUUID()) && other.distanceTo(boss) < 100.0F)) continue;
            send(level, ParticleTypes.LARGE_SMOKE, boss.position().add(0, 1.0, 0), 40, 0.6);
            var spawner = ForgeRegistries.ITEMS.getValue(
                Identifier.fromNamespaceAndPath(EternalCraft.MODID, "nightmare_spawner"));
            var drop = boss.spawnAtLocation(level, new ItemStack(spawner));
            if (drop != null) drop.setUnlimitedLifetime(); // waits for the player to come back
            boss.discard(); // remove() takes his mobs and stops the music
        }
    }

    /** Smoke and white flash when he is killed. */
    static void death(EternalMob boss, ServerLevel level) {
        Vec3 at = boss.position().add(0, 1.0, 0);
        send(level, ParticleTypes.LARGE_SMOKE, at, 20, 0.5);
        send(level, ParticleTypes.POOF, at, 10, 0.5);
        send(level, ParticleTypes.SMOKE, at, 20, 0.5);
        flash(level, boss, 15, 0x73FFFFFF);
    }

    // ---- helpers ----

    private static void flash(ServerLevel level, EternalMob boss, int ticks, int color) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(boss) < 64.0F) Net.sendFlashColor(player, ticks, color);
        }
    }

    private static boolean fighting(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static ServerPlayer target(ServerLevel level, EternalMob boss) {
        ServerPlayer best = null;
        for (ServerPlayer player : level.players()) {
            if (!fighting(player) || player.distanceTo(boss) > 100.0F) continue;
            if (best == null || player.distanceTo(boss) < best.distanceTo(boss)) best = player;
        }
        return best;
    }

    private static Vec3 flat(Vec3 way) {
        return way.multiply(1, 0, 1).normalize();
    }

    private static void sound(EternalMob boss, String name) {
        SoundEvent event = ModMobs.sound("nightmare." + name, SoundEvents.WITHER_AMBIENT);
        boss.playSound(event, 2.0F, 1.0F);
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.0);
    }
}
