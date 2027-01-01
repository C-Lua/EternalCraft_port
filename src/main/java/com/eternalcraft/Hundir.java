package com.eternalcraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** The whole Hundir fight (server side): intro, attacks, enraged form, freezing and ghost. */
final class Hundir {

    // ---- balance (damage is before armor) ----

    private static final float SHARD = 7, SHARD_RAGE = 8;
    private static final float HAIL = 8, HAIL_RAGE = 9;
    private static final float BLAST = 24, BLAST_RAGE = 30;
    private static final float CHASE = 16, CHASE_RAGE = 20;
    private static final float WATER = 4;
    private static final float MELEE = 10, MELEE_RAGE = 13;
    /** Melee hits between abilities: reach in blocks and ticks between hits. */
    private static final double MELEE_REACH = 3.2;
    private static final int MELEE_DELAY = 20;
    /** Reach of each hail explosion, in blocks. */
    private static final double HAIL_RADIUS = 3.0;

    /** Pause between abilities (he keeps moving): 4 s, 3 s enraged, 2 s at 10% health or less. */
    private static final int COOLDOWN = 80, COOLDOWN_RAGE = 60, COOLDOWN_LAST = 40;
    /** Shown health at which the enraged form starts (of 4000). */
    private static final float RAGE_HEALTH = 1300.0F;
    /** Intro timing over start.ogg (12.6 s): he only stands up during the last word, from 10 s on. */
    static final int RISE_AT = 200, RISE_END = 240, INTRO_END = 252;
    /** How long the ghost stays before he turns dormant again: 3 Minecraft days. */
    private static final long GHOST_TIME = 3 * 24000L;
    private static final int ARENA = 18;
    /** Half side of the square ice sheet of the enraged form (49 x 49 blocks). */
    private static final int ICE_HALF = 24;
    /** Ticks of final.ogg before the "ice ticks roooo" line ends and the enrage attack goes off. */
    private static final int RELEASE = 76;
    /** Summoned elementals: hard limit, and how many make him stop using the cascade. */
    private static final int ELEMENTAL_MAX = 6, ELEMENTAL_ENOUGH = 4;
    /** Length of his death: long enough for the whole "noooooo". */
    static final int DEATH_TICKS = 100;
    /** Game time of the last ice contact sound, so a volley does not stack dozens of them. */
    private static long lastCrack;

    /** Same colour as the Ice Elemental's dust. */
    private static final int ICE_COLOR = 0x8FD8FF;
    private static final ParticleOptions BLUE = new DustParticleOptions(ICE_COLOR, 1.6F);
    private static final ParticleOptions PALE = new DustParticleOptions(ICE_COLOR, 1.2F);
    private static final ParticleOptions BIG_BLUE = new DustParticleOptions(ICE_COLOR, 4.0F);
    private static final ParticleOptions BIG_WHITE = new DustParticleOptions(ICE_COLOR, 4.0F);

    /** The two tones of the cloud a hailstone leaves. */
    private static final ParticleOptions HAIL_CLOUD = new DustParticleOptions(ICE_COLOR, 3.0F);
    private static final ParticleOptions HAIL_CLOUD_TEAL = new DustParticleOptions(0x7FBFC4, 3.0F);

    /** The thick column in the middle of the vortex. */
    private static final ParticleOptions CORE_LIGHT = new DustParticleOptions(0xB8EEFF, 4.0F);

    // ---- main tick ----

    /** Returns true if the normal boss behaviour (music, spells) may run. */
    static boolean tick(EternalMob boss) {
        ServerLevel level = (ServerLevel) boss.level();
        var data = boss.getPersistentData();
        if (boss.isInvisible()) boss.setInvisible(false);
        if (!boss.isAlive()) return false; // the long death is run by death()

        if (data.getBooleanOr("ec_ghost", false)) {
            ghost(boss, level);
            return false;
        }
        if (!boss.awake()) {
            if (boss.anim() != Anim.DORMANT) boss.setAnim(Anim.DORMANT);
            boss.setExtra(0);
            boss.setNoAi(true);
            if (boss.tickCount % 20 == 0) send(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1, 0), 4, 1.2, 0.01);
            return false;
        }
        if (boss.isNoAi()) boss.setNoAi(false);
        Vec3 home = home(boss);
        boolean rage = data.getBooleanOr("ec_rage", false);
        // the aura appears once he is at the center and shouts
        boss.setExtra(rage && (boss.anim() != Anim.ENRAGE || data.getBooleanOr("ec_centered", false)) ? 1 : 0);
        int t = boss.animTicks;
        // like the original, he floats above the floor while the vortex turns
        boolean floating = boss.anim() == Anim.VORTEX;
        boss.setNoGravity(floating);

        if (boss.anim() == Anim.WAKING) {
            intro(boss, level, t);
            return false;
        }

        ServerPlayer target = target(level, home);
        boss.setTarget(target);
        if (target == null) {
            abandoned(boss, level, home);
            return false;
        }
        data.putInt("ec_alone", 0);

        if (!rage && boss.getHealth() / boss.getMaxHealth() <= RAGE_HEALTH / boss.kind.health) {
            startRage(boss, level);
            return true;
        }

        // the cluster of ice that always churns under him
        if (boss.anim() != Anim.VORTEX && boss.tickCount % 2 == 0) send(level, BLUE, boss.position().add(0, 0.6, 0), 5, 0.28, 0);

        switch (boss.anim()) {
            case Anim.ENRAGE -> enrage(boss, level, home, t);
            case Anim.VORTEX -> vortex(boss, level, home, t, rage);
            case Anim.HAIL -> hail(boss, level, home, t, rage);
            case Anim.CASCADE -> cascade(boss, level, home, target, t, rage);
            case Anim.BLAST -> blast(boss, level, target, t, rage);
            case Anim.PUSH -> shards(boss, level, target, t, rage);
            case Anim.CHASE -> chase(boss, level, home, target, t, rage);
            case Anim.FREEZE -> frostRay(boss, level, target, t);
            default -> idle(boss, level, home, target, rage);
        }
        return true;
    }

    // ---- intro, idle, reset ----

    static void wake(EternalMob boss) {
        boss.getPersistentData().remove("ec_scaled");
        boss.getPersistentData().remove("ec_mob_level");
        boss.applyLevel();
        var data = boss.getPersistentData();
        data.putBoolean("ec_awake", true);
        data.putBoolean("ec_rage", false);
        data.putBoolean("ec_frozen_once", false);
        data.putDouble("ec_hx", boss.getX());
        data.putDouble("ec_hy", boss.getY());
        data.putDouble("ec_hz", boss.getZ());
        data.putBoolean("ec_home", true);
        data.putInt("ec_last", 0);
        data.putInt("ec_done", 0);
        boss.setNoAi(false);
        boss.setAnim(Anim.WAKING);
        voice(boss, "hundir.start", 4.0F);
    }

    private static void intro(EternalMob boss, ServerLevel level, int t) {
        hold(boss, null);
        if (t < RISE_AT) {
            if (t % 8 == 0) send(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 1, 0), 6, 1.2, 0.02);
            return;
        }
        if (t % 2 == 0) {
            send(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 0.5, 0), 30, 0.8, 0.16);
            ring(level, PALE, boss.position().add(0, 0.2, 0), 1 + (t - RISE_AT) * 0.2, 40);
        }
        if (t >= INTRO_END) {
            boss.setAnim(Anim.NONE);
            boss.getPersistentData().putInt("ec_next", boss.tickCount + 5);
            awakeningBlast(boss, level);
            for (ServerPlayer player : level.players()) {
                if (player.distanceTo(boss) < 32) Combat.engage(player, boss);
            }
        }
    }

    /** Original: as he stands up, whoever is within 20 blocks is thrown back and slowed. */
    private static void awakeningBlast(EternalMob boss, ServerLevel level) {
        burst(level, boss.position().add(0, 2.0, 0), 2.5);
        voice(boss, "hundir.iceblastexplode", 2.0F, 0.6F);
        for (ServerPlayer player : level.players()) {
            if (!fighting(player) || player.distanceTo(boss) >= 20) continue;
            knock(player, boss.position(), 1.4, 0.4);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
        }
    }

    private static void idle(EternalMob boss, ServerLevel level, Vec3 home, ServerPlayer target, boolean rage) {
        var data = boss.getPersistentData();
        face(boss, target);
        stalk(boss, home, target, rage);
        melee(boss, level, target, rage);

        int next = data.getIntOr("ec_next", 0);
        // dropping to 10% during a longer pause shortens it right away
        if (boss.getHealth() <= boss.getMaxHealth() * 0.10F && next > boss.tickCount + COOLDOWN_LAST) {
            next = boss.tickCount + COOLDOWN_LAST;
            data.putInt("ec_next", next);
        }
        if (boss.tickCount < next && boss.tickCount + 200 >= next) return;
        begin(boss, pick(boss, level, target));
    }

    /** Between abilities he goes after the player to fight up close. */
    private static void stalk(EternalMob boss, Vec3 home, ServerPlayer target, boolean rage) {
        double distance = boss.position().subtract(target.position()).multiply(1, 0, 1).length();
        Vec3 to = target.position();
        if (to.subtract(home).multiply(1, 0, 1).length() > ARENA - 3) {
            to = home.add(to.subtract(home).multiply(1, 0, 1).normalize().scale(ARENA - 3));
        }
        glide(boss, to, distance < 2.4 ? 0 : rage ? 0.3 : 0.23);
    }

    private static void melee(EternalMob boss, ServerLevel level, ServerPlayer target, boolean rage) {
        var data = boss.getPersistentData();
        if (boss.tickCount < data.getIntOr("ec_melee", 0)) return;
        double distance = boss.position().subtract(target.position()).multiply(1, 0, 1).length();
        if (distance > MELEE_REACH || Math.abs(target.getY() - boss.getY()) >= 4) return;
        data.putInt("ec_melee", boss.tickCount + MELEE_DELAY);
        if (hurt(level, boss, target, rage ? MELEE_RAGE : MELEE)) {
            knock(target, boss.position(), 0.5, 0.25);
            send(level, BLUE, target.position().add(0, 1, 0), 12, 0.4, 0);
            boss.playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.5F, 0.8F);
        }
    }

    /** Like the original: every spell is used once before any of them comes back, and it opens with the vortex. */
    private static int pick(EternalMob boss, ServerLevel level, ServerPlayer target) {
        var data = boss.getPersistentData();
        int last = data.getIntOr("ec_last", 0);
        if (last == 0) return Anim.VORTEX;
        int[] list = {Anim.VORTEX, Anim.BLAST, Anim.CHASE, Anim.CASCADE, Anim.PUSH, Anim.HAIL, Anim.FREEZE};
        boolean enough = elementals(boss, level).size() >= ELEMENTAL_ENOUGH;
        boolean noRay = FROZEN.containsKey(target.getUUID()) || !boss.hasLineOfSight(target);
        int done = data.getIntOr("ec_done", 0);
        List<Integer> open = new ArrayList<>();
        for (int pass = 0; pass < 2 && open.isEmpty(); pass++) {
            if (pass == 1) done = 0;
            for (int i = 0; i < list.length; i++) {
                int spell = list[i];
                if ((done & 1 << i) != 0 || spell == last || enough && spell == Anim.CASCADE || noRay && spell == Anim.FREEZE) continue;
                open.add(i);
            }
        }
        int index = open.get(boss.getRandom().nextInt(open.size()));
        data.putInt("ec_done", done | 1 << index);
        return list[index];
    }

    private static void begin(EternalMob boss, int attack) {
        boss.getPersistentData().putInt("ec_last", attack);
        boss.getNavigation().stop();
        boss.setAnim(attack);
    }

    private static void rest(EternalMob boss) {
        var data = boss.getPersistentData();
        int pause = boss.getHealth() <= boss.getMaxHealth() * 0.10F ? COOLDOWN_LAST
            : data.getBooleanOr("ec_rage", false) ? COOLDOWN_RAGE : COOLDOWN;
        data.putInt("ec_next", boss.tickCount + pause);
        boss.setAnim(Anim.NONE);
    }

    /** Nobody left in the arena: after 20 s he heals, calms down and the floor returns. */
    private static void abandoned(EternalMob boss, ServerLevel level, Vec3 home) {
        var data = boss.getPersistentData();
        if (boss.anim() != Anim.NONE) boss.setAnim(Anim.NONE);
        clearShots(boss);
        glide(boss, home, 0.2);
        int alone = data.getIntOr("ec_alone", 0) + 1;
        data.putInt("ec_alone", alone);
        if (alone == 400) {
            boss.setHealth(boss.getMaxHealth());
            data.putBoolean("ec_rage", false);
            data.putInt("ec_last", 0);
            data.putInt("ec_done", 0);
            thawFloor(boss, level);
        }
    }

    // ---- enraged form ----

    private static void startRage(EternalMob boss, ServerLevel level) {
        boss.getPersistentData().putBoolean("ec_rage", true);
        clearShots(boss);
        boss.getPersistentData().putBoolean("ec_centered", false);
        boss.setAnim(Anim.ENRAGE);
    }

    private static void enrage(EternalMob boss, ServerLevel level, Vec3 home, int t) {
        int c = clock(boss, home, t);
        if (c < 0) return;
        if (c == 0) voice(boss, "hundir.final", 5.0F);
        Vec3 core = boss.position().add(0, 3, 0);
        if (c < RELEASE) { // charging: the cold is pulled into him while he speaks
            double p = c / (double) RELEASE;
            if (c % 2 == 0) {
                ring(level, BLUE, boss.position().add(0, 0.3, 0), 9 * (1 - (c % 20) / 20.0), 40);
                send(level, PALE, core, 6 + (int) (30 * p), 2.5 - 2.0 * p, 0);
                send(level, ParticleTypes.SNOWFLAKE, core, 4 + (int) (20 * p), 2.5 - 1.8 * p, 0.02);
            }
            if (c % 20 == 0) boss.playSound(SoundEvents.PLAYER_HURT_FREEZE, 2.0F, 0.5F + (float) p);
            return;
        }
        if (c == RELEASE) {
            for (ServerPlayer player : targets(level, home)) freeze(player, boss, 100, 16, true);
            // original: the final spell shatters every elemental still standing
            for (EternalMob elemental : elementals(boss, level)) {
                send(level, ParticleTypes.SNOWFLAKE, elemental.position().add(0, 1, 0), 30, 0.5, 0.1);
                elemental.discard();
            }
            iceFloor(boss, level, home);
            burst(level, core, 2.5);
            level.playSound(null, boss.blockPosition(), ModMobs.sound("hundir.iceblastexplode", SoundEvents.GENERIC_EXPLODE.value()),
                net.minecraft.sounds.SoundSource.HOSTILE, 4.0F, 0.8F);
        }
        if (c % 2 == 0 && c < RELEASE + 30) {
            ring(level, BLUE, boss.position().add(0, 0.3, 0), (c - RELEASE) * 0.5, 50);
            send(level, ParticleTypes.SNOWFLAKE, core, 40, 1.0, 0.3);
        }
        if (c >= RELEASE + 24) begin(boss, Anim.VORTEX); // the enraged form always opens with the vortex
    }

    // ---- attacks ----

    /** Walks back to the arena center; the attack clock only starts there. */
    private static boolean toCenter(EternalMob boss, Vec3 home, int t) {
        var data = boss.getPersistentData();
        if (data.getBooleanOr("ec_centered", false) && t > 0) return true;
        double away = boss.position().multiply(1, 0, 1).distanceTo(home.multiply(1, 0, 1));
        if (away > 0.6 && t < 40) {
            glide(boss, home, 0.6);
            return false;
        }
        data.putBoolean("ec_centered", true);
        data.putInt("ec_clock", boss.tickCount);
        glide(boss, boss.position(), 0);
        return true;
    }

    /** Ticks since he reached the center, or -1 while still on the way. */
    private static int clock(EternalMob boss, Vec3 home, int t) {
        var data = boss.getPersistentData();
        if (t <= 1) data.putBoolean("ec_centered", false);
        if (!toCenter(boss, home, t)) return -1;
        hold(boss, null);
        return boss.tickCount - data.getIntOr("ec_clock", boss.tickCount);
    }

    // ---- ice vortex, translated from EntityIceBoss (spells 2 and 8) and EntityIceBolt ----

    /** Damage of one EntityIceBolt. */
    private static final float BOLT = 9;

    private static void vortex(EternalMob boss, ServerLevel level, Vec3 home, int t, boolean rage) {
        int c = clock(boss, home, t);
        if (c < 0) return;
        // he rises to y=45 over an arena floor at 41; the enraged ice sheet (home) is one block higher
        double hover = rage ? 3.0 : 4.0;
        double lift = Math.max(-0.1, Math.min(0.1, (home.y + hover - boss.getY()) * 0.2));
        Vec3 move = boss.getDeltaMovement();
        boss.setDeltaMovement(move.x, lift, move.z);
        if (c == 0) voice(boss, "hundir.icevortex", 4.0F);
        int start = rage ? 20 : 50, stop = rage ? start + 370 : 144;
        if (c < stop && c % 3 == 0) { // big flakes from the floor up to him
            for (double h = 0.3; h <= hover; h += 0.55) {
                send(level, BIG_BLUE, home.add(0, h, 0), 2, 0.35, 0);
                send(level, CORE_LIGHT, home.add(0, h, 0), 1, 0.3, 0);
            }
        }
        if (c >= start && c < stop) {
            int n = c - start;
            // iceVortexAngle: from -90, back to -90 once it reaches 90. Slower when enraged.
            double angle = rage ? -90 + 2.0 * (n % 90 + 1) : -90 + 8.182 * (n % 22 + 1);
            double[][] ways = {{angle, 90}, {-angle, -90}, {90, -angle}, {-90, angle}};
            Vec3 from = home.add(0, 0.7, 0);
            for (double[] d : ways) {
                Vec3 way = new Vec3(d[0], 0, d[1]).normalize();
                style(shoot(boss, "ice_vortex", age -> from.add(way.scale(boltDistance(age))), 26, BOLT, 1), 4, true);
            }
            if (rage) dome(boss, home.add(0, hover + 2.7 + 8.5, 0), n); // 8.5 over the middle of his body
            if (c % 4 == 0) voice(boss, "hundir.iceblastthrow", 1.0F, 1.54F);
        }
        // original: the elementals drift up while the vortex turns
        for (EternalMob elemental : elementals(boss, level)) {
            Vec3 v = elemental.getDeltaMovement();
            if (c < stop) elemental.setDeltaMovement(v.x, 0.037, v.z);
        }
        if (c >= stop) {
            // original: the final spell closes by lobbing three water balls
            if (rage) for (int i = 0; i < 3; i++) waterBall(boss, level, randomSpot(boss, home));
            rest(boss);
        }
    }

    /** EntityFireball with acceleration 0.1 and drag 0.95 * 0.98: it starts still and speeds up. */
    private static double boltDistance(int age) {
        double keep = 0.95 * 0.98, top = 0.1 * keep / (1 - keep);
        return top * (age - (1 - Math.pow(keep, age)) / (1 - keep));
    }

    /**
     * The upper vortex: four drops a tick, born high over him on a circle that turns 8 degrees a tick.
     * The circle (AZmult) widens by 0.085 a tick for 185 ticks, then closes at the same pace.
     */
    private static void dome(EternalMob boss, Vec3 top, int n) {
        double turn = Math.toRadians(8.0 * n);
        int k = n + 1;
        double radius = 0.085 * (k <= 185 ? k : 370 - k);
        double cos = Math.cos(turn) * radius, sin = Math.sin(turn) * radius;
        double[][] spots = {{cos, -sin}, {-cos, sin}, {sin, cos}, {-sin, -cos}};
        for (double[] p : spots) {
            Vec3 born = top.add(p[0], 0, p[1]);
            // starts falling at 0.2, gains 0.2 a tick, drag 0.95
            style(shoot(boss, "ice_vortex", age -> born.add(0, -(3.8 * age - 72 * (1 - Math.pow(0.95, age))), 0), 20, BOLT, 1), 4, true);
        }
    }

    private static void hail(EternalMob boss, ServerLevel level, Vec3 home, int t, boolean rage) {
        int c = clock(boss, home, t);
        if (c < 0) return;
        if (c == 0) voice(boss, "hundir.hail", 4.0F);
        var random = boss.getRandom();
        if (c % 10 == 0) repel(boss, level, home);
        int count = rage ? 5 : 4;
        if (c >= 24 && c < 150 && c % 2 == 0) { // the spray at the source
            send(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 6.8, 0), 6, 0.15, 0.22);
            send(level, BLUE, boss.position().add(0, 7.6, 0), 4, 0.35, 0);
        }
        if (c >= 30 && c < 150 && c % 3 == 0) {
            for (int i = 0; i < count; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * (ARENA - 1);
                Vec3 spot = home.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                // one in four lands near a player
                var near = targets(level, home);
                if (i == 0 && random.nextInt(4) == 0 && !near.isEmpty()) {
                    spot = near.get(random.nextInt(near.size())).position().multiply(1, 0, 1).add(0, home.y, 0);
                }
                Vec3 to = spot;
                Vec3 from = boss.position().add(0, 6.8, 0);
                double lift = 3.0 + random.nextDouble() * 2.0;
                int flight = rage ? 30 : 36;
                ring(level, PALE, to.add(0, 0.1, 0), HAIL_RADIUS, 20); // warning on the floor, the size of the blast
                // a parabola: it climbs slowly and comes down faster and faster
                Shot shot = shoot(boss, "ice_hail", age -> {
                    double p = age / (double) flight;
                    return from.lerp(to, p).add(0, 4 * lift * p * (1 - p), 0);
                }, flight + 8, rage ? HAIL_RAGE : HAIL, 1);
                if (shot != null) shot.heavy = true;
                style(shot, 1, false);
            }
            if (c % 6 == 0) voice(boss, "hundir.iceblastthrow", 1.0F, 1.05F);
        }
        if (c >= 156) rest(boss);
    }

    /** Water balls in two volleys (ticks 20 and 40), as in the original; he casts where he is. */
    private static void cascade(EternalMob boss, ServerLevel level, Vec3 home, ServerPlayer target, int t, boolean rage) {
        hold(boss, target);
        if (t == 1) voice(boss, "hundir.cascade", 4.0F);
        if (t % 10 == 0) repel(boss, level, home);
        Vec3 core = boss.position().add(0, 2.5, 0);
        send(level, BLUE, core, 8, 1.4, 0);
        send(level, PALE, core, 6, 1.4, 0);
        send(level, ParticleTypes.SPLASH, core, 5, 1.2, 0.1);
        send(level, ParticleTypes.FALLING_WATER, core, 3, 1.6, 0);
        if (t == 20 || t == 40) {
            int balls = t == 20 ? (rage ? 3 : 2) : (rage ? 2 : 1);
            for (int i = 0; i < balls; i++) {
                waterBall(boss, level, i == 0 ? new Vec3(target.getX(), home.y, target.getZ()) : randomSpot(boss, home));
            }
            voice(boss, "hundir.iceblastthrow", 1.5F, 0.63F);
        }
        if (t >= 52) rest(boss);
    }

    private static Vec3 randomSpot(EternalMob boss, Vec3 home) {
        var random = boss.getRandom();
        double a = random.nextDouble() * Math.PI * 2, r = 5 + random.nextDouble() * (ARENA - 6);
        return home.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private static void waterBall(EternalMob boss, ServerLevel level, Vec3 to) {
        Vec3 from = boss.position().add(0, 5.5, 0);
        Vec3 end = to.add(0, 5.0, 0); // bursts in mid-air
        Shot shot = shoot(boss, "water_ball", age -> {
            double p = Math.min(1.0, age / 34.0);
            return from.lerp(end, p).add(0, Math.sin(Math.PI * p) * 3, 0);
        }, 34, 0, 0);
        if (shot != null) shot.pool = end;
    }

    /** Original spell 4 (frost ray): he points both arms and, after 2 s, the target is frozen solid. */
    private static void frostRay(EternalMob boss, ServerLevel level, ServerPlayer target, int t) {
        hold(boss, target);
        if (t == 1) {
            int line = boss.getRandom().nextInt(3);
            voice(boss, line == 0 ? "hundir.freeze" : line == 1 ? "hundir.freeze2" : "hundir.freeze3", 4.0F);
        }
        Vec3 head = boss.position().add(forward(boss).scale(1.5)).add(0, 6.0, 0);
        if (t >= 30) { // the ray reaching out to the player
            Vec3 way = target.position().add(0, 1.0, 0).subtract(head);
            double reach = Math.min(1.0, (t - 29) / 10.0);
            for (double p = 0; p <= reach; p += 0.04) {
                send(level, PALE, head.add(way.scale(p)), 1, 0.08, 0);
                if (t % 2 == 0) send(level, ParticleTypes.SNOWFLAKE, head.add(way.scale(p)), 1, 0.1, 0.01);
            }
        } else {
            send(level, BLUE, head, 3 + t / 4, 1.2 - t * 0.03, 0);
        }
        if (t >= 40) {
            // breaking line of sight (behind a pillar) dodges it
            if (boss.hasLineOfSight(target)) freeze(target, boss, 190, 12, true);
            rest(boss);
        }
    }

    /** Original repelTarget: nobody stays next to him during the hail and the cascade. */
    private static void repel(EternalMob boss, ServerLevel level, Vec3 home) {
        for (ServerPlayer player : targets(level, home)) {
            if (player.distanceTo(boss) < 5.0F && !FROZEN.containsKey(player.getUUID())) knock(player, boss.position(), 0.7, 0.25);
        }
    }

    private static void blast(EternalMob boss, ServerLevel level, ServerPlayer target, int t, boolean rage) {
        hold(boss, target);
        if (t == 1) voice(boss, "hundir.iceblast", 4.0F);
        Vec3 above = boss.position().add(0, 7.2, 0);
        if (t < 54) {
            send(level, BLUE, above, 6 + t / 3, 0.2 + t * 0.02, 0.01);
            send(level, ParticleTypes.SNOWFLAKE, above, 3, 1.5, 0.02);
        }
        if (t == 54) {
            voice(boss, "hundir.iceblastthrow", 3.0F, 0.56F);
            Vec3 aim = target.position().add(0, 0.3, 0);
            Vec3 way = aim.subtract(above);
            double speed = rage ? 0.85 : 0.65;
            int flight = Math.max(8, (int) (way.length() / speed));
            Shot core = shoot(boss, "ice_giant", age -> above.add(way.scale(Math.min(1.2, age / (double) flight))),
                flight + 2, 0, 0);
            if (core != null) {
                core.blast = rage ? BLAST_RAGE : BLAST;
                core.radius = rage ? 10.0 : 8.0;
            }
        }
        if (t >= 62) rest(boss);
    }

    private static void shards(EternalMob boss, ServerLevel level, ServerPlayer target, int t, boolean rage) {
        // original spell 7 ("chill"): he backs away from a player who gets close while firing
        Vec3 away = boss.position().subtract(target.position()).multiply(1, 0, 1);
        if (away.length() < 9) {
            Vec3 back = boss.position().add(away.normalize().scale(3));
            glide(boss, back.subtract(home(boss)).multiply(1, 0, 1).length() > ARENA - 2 ? boss.position() : back, 0.14);
            face(boss, target);
        } else {
            hold(boss, target);
        }
        if (t == 1) voice(boss, "hundir.ambient", 4.0F); // the three "chill" lines
        if (t >= 20 && t % 4 == 0 && t < 20 + boss.getPersistentData().getIntOr("ec_gun", 80)) voice(boss, "hundir.iceblastthrow", 0.55F, 1.54F);
        Vec3 ahead = forward(boss);
        Vec3 hands = boss.position().add(ahead.scale(2.3)).add(0, 3.6, 0);
        if (t < 20) send(level, BLUE, hands, 4 + t / 2, 0.1 + t * 0.015, 0);
        var data = boss.getPersistentData();
        if (t <= 1) data.putInt("ec_gun", 60 + boss.getRandom().nextInt(41)); // 3 to 5 s of fire
        int gap = rage ? 1 : 2, end = 20 + data.getIntOr("ec_gun", 80);
        if (t >= 20 && t < end && t % gap == 0) {
            var random = boss.getRandom();
            Vec3 aim = target.position().add(0, 0.9, 0).subtract(hands).normalize();
            Vec3 way = aim.yRot((random.nextFloat() - 0.5F) * 0.14F)
                .add(0, (random.nextDouble() - 0.5) * 0.05, 0).scale(rage ? 1.0 : 0.85);
            style(shoot(boss, "ice_shard_big", age -> hands.add(way.scale(age)), 40, rage ? SHARD_RAGE : SHARD, 1), 2, false);
            if (t % 6 == 0) { // a fan to both sides, so running sideways is not enough
                for (float turn : new float[]{-0.22F, 0.22F}) {
                    Vec3 side = way.yRot(turn);
                    style(shoot(boss, "ice_shard_big", age -> hands.add(side.scale(age)), 40, rage ? SHARD_RAGE : SHARD, 1), 2, false);
                }
            }
        }
        if (t >= end + 2) rest(boss);
    }

    private static void chase(EternalMob boss, ServerLevel level, Vec3 home, ServerPlayer target, int t, boolean rage) {
        face(boss, target);
        if (t == 1) {
            int line = boss.getRandom().nextInt(3);
            voice(boss, line == 0 ? "hundir.charge" : line == 1 ? "hundir.charge2" : "hundir.charge3", 4.0F);
            // original: charging frees a frozen player, so the rush can be dodged
            for (ServerPlayer player : targets(level, home)) {
                Ice ice = FROZEN.get(player.getUUID());
                if (ice != null) ice.age = ice.max;
            }
        }
        // big blue and white particles pouring from the hands down to the floor
        Vec3 side = forward(boss).yRot((float) (Math.PI / 2)).scale(2.1);
        for (int k = -1; k <= 1; k += 2) {
            Vec3 hand = boss.position().add(side.scale(k));
            for (double h = 0.1; h <= 2.2; h += 0.35) {
                double spread = 0.05 + (2.2 - h) * 0.12;
                send(level, BIG_BLUE, hand.add(0, h, 0), 2, spread, 0);
                send(level, BIG_WHITE, hand.add(0, h, 0), 1, spread, 0);
            }
        }
        if (t < 8) {
            glide(boss, boss.position(), 0);
            return;
        }
        double distance = boss.position().multiply(1, 0, 1).distanceTo(target.position().multiply(1, 0, 1));
        // lunges from far away and brakes as he closes in, down to a crawl next to the player
        double near = rage ? 0.14 : 0.1, far = rage ? 0.7 : 0.58;
        double speed = distance < 2.2 ? 0 : near + (far - near) * Math.max(0, Math.min(1, (distance - 3) / 7));
        if (t % 2 == 0) dropFromHands(boss, side, rage);
        if (t % 4 == 0) voice(boss, "hundir.iceblastthrow", 0.45F, 1.54F);
        Vec3 to = target.position();
        if (to.distanceTo(home) > ARENA) to = home.add(to.subtract(home).normalize().scale(ARENA));
        glide(boss, to, speed);
        if (distance < 2.9 && Math.abs(target.getY() - boss.getY()) < 4) {
            // contact damage: only Minecraft's own half second of invulnerability spaces the hits
            if (hurt(level, boss, target, rage ? CHASE_RAGE : CHASE)) {
                knock(target, boss.position(), 1.1, 0.45);
                chill(target, boss, 1);
            }
        }
        if (t >= 120) rest(boss);
    }

    /** One ice ball from each hand, falling straight to the floor. */
    private static void dropFromHands(EternalMob boss, Vec3 side, boolean rage) {
        for (int k = -1; k <= 1; k += 2) {
            Vec3 hand = boss.position().add(side.scale(k)).add(0, 2.4, 0);
            style(shoot(boss, "ice_vortex", age -> hand.add(0, -0.35 * age, 0), 14, rage ? SHARD_RAGE : SHARD, 1), 2, false);
        }
    }

    // ---- projectiles ----

    private static final class Shot {
        ThrowableItemProjectile entity;
        EternalMob boss;
        IntFunction<Vec3> path;
        int age, life, chill;
        float damage, blast;
        double radius;
        Vec3 pool;
        /** Where it struck a surface, if it did. */
        Vec3 struck;
        boolean heavy;
        /** Particles that follow it: 0 none, 1 white streak (hail), 2 white (machine gun), 4 vortex (light, no white flakes even on impact). */
        int trail;
        boolean noSlow;
    }

    private static final List<Shot> SHOTS = new ArrayList<>();

    private static Shot shoot(EternalMob boss, String sprite, IntFunction<Vec3> path, int life, float damage, int chill) {
        ServerLevel level = (ServerLevel) boss.level();
        Vec3 from = path.apply(0);
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("snowball"));
        var entity = type.spawn(level, BlockPos.containing(from), EntitySpawnReason.TRIGGERED);
        if (!(entity instanceof ThrowableItemProjectile ball)) return null;
        ball.setItem(new ItemStack(ForgeRegistries.ITEMS.getValue(
            Identifier.fromNamespaceAndPath(EternalCraft.MODID, sprite))));
        ball.setOwner(boss);
        ball.setNoGravity(true);
        ball.setPos(from.x, from.y, from.z);
        ball.getPersistentData().putBoolean("ec_hshot", true);
        Shot shot = new Shot();
        shot.entity = ball;
        shot.boss = boss;
        shot.path = path;
        shot.life = life;
        shot.damage = damage;
        shot.chill = chill;
        aim(shot);
        SHOTS.add(shot);
        return shot;
    }

    private static void aim(Shot shot) {
        shot.entity.setDeltaMovement(shot.path.apply(shot.age + 1).subtract(shot.entity.position()));
        shot.entity.syncVelocity = true; // sends the new speed to the clients
    }

    private static void style(Shot shot, int trail, boolean noSlow) {
        if (shot == null) return;
        shot.trail = trail;
        shot.noSlow = noSlow;
    }

    private static void clearShots(EternalMob boss) {
        SHOTS.removeIf(shot -> {
            if (shot.boss != boss) return false;
            shot.entity.discard();
            return true;
        });
    }

    /** True when the projectile was one of Hundir's. */
    static boolean onImpact(ProjectileImpactEvent event) {
        var ball = event.getProjectile();
        if (!(ball.level() instanceof ServerLevel level) || !ball.getPersistentData().getBooleanOr("ec_hshot", false)) return false;
        Shot shot = null;
        for (Shot s : SHOTS) if (s.entity == ball) shot = s;
        boolean entity = event.getRayTraceResult() instanceof EntityHitResult;
        if (shot == null) { // left over from a restart
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            ball.discard();
            return true;
        }
        if (entity && !(((EntityHitResult) event.getRayTraceResult()).getEntity() instanceof ServerPlayer)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return true;
        }
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        if (entity) {
            ServerPlayer player = (ServerPlayer) ((EntityHitResult) event.getRayTraceResult()).getEntity();
            if (shot.damage > 0 && hurt(level, shot.boss, player, shot.damage)) {
                if (!shot.noSlow) player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
                chill(player, shot.boss, shot.chill);
            }
        }
        if (!entity) shot.struck = event.getRayTraceResult().getLocation();
        // removed from the list on the next tick, which also runs the blast or the water
        shot.life = 0;
        return true;
    }

    private static void finish(Shot shot) {
        ServerLevel level = (ServerLevel) shot.entity.level();
        Vec3 at = shot.entity.position();
        shot.entity.discard();
        if (shot.trail == 4) { // vortex: only a little blue puff where it breaks on a wall
            if (shot.struck != null) send(level, BLUE, shot.struck, 2, 0.2, 0);
            return;
        }
        if (shot.heavy) {
            hailBlast(shot, level, shot.struck != null ? shot.struck.add(0, 0.15, 0) : at);
        } else if (shot.pool != null) {
            splash(shot.boss, level, shot.pool);
        } else if (shot.blast > 0) {
            level.playSound(null, BlockPos.containing(at), ModMobs.sound("hundir.iceblastexplode", SoundEvents.GENERIC_EXPLODE.value()),
                net.minecraft.sounds.SoundSource.HOSTILE, 6.0F, 0.52F);
            burst(level, at, shot.radius * 0.45);
            ring(level, BLUE, at.add(0, 0.2, 0), shot.radius, 60);
            for (ServerPlayer player : level.players()) {
                double away = player.position().distanceTo(at);
                if (!fighting(player) || away > shot.radius) continue;
                float damage = shot.blast * (float) (1.0 - 0.4 * away / shot.radius);
                if (hurt(level, shot.boss, player, damage)) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2)); // Slowness III
                    chill(player, shot.boss, 2);
                }
            }
        } else if (shot.struck != null) {
            shatter(level, shot.struck.add(0, 0.15, 0));
        } else {
            send(level, ParticleTypes.SNOWFLAKE, at, 6, 0.15, 0.05);
        }
    }

    /** A hailstone bursting: hurts everyone inside its radius, with particles that fill that area. */
    private static void hailBlast(Shot shot, ServerLevel level, Vec3 at) {
        send(level, ParticleTypes.SNOWFLAKE, at, 36, HAIL_RADIUS * 0.4, 0.18);
        send(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at, 24, HAIL_RADIUS * 0.4, 0.15);
        send(level, ParticleTypes.POOF, at, 10, HAIL_RADIUS * 0.35, 0.06);
        // the wide, low cloud of the original: about as big as the area it hurts
        send(level, HAIL_CLOUD, at.add(0, 0.8, 0), 18, HAIL_RADIUS * 0.38, 0);
        send(level, HAIL_CLOUD_TEAL, at.add(0, 0.6, 0), 14, HAIL_RADIUS * 0.42, 0);
        ring(level, PALE, at.add(0, 0.2, 0), HAIL_RADIUS, 24);
        crack(level, at, 1.3F, 0.8F);
        for (ServerPlayer player : level.players()) {
            Vec3 away = player.position().subtract(at);
            if (!fighting(player) || Math.abs(away.y) > HAIL_RADIUS || away.x * away.x + away.z * away.z > HAIL_RADIUS * HAIL_RADIUS) continue;
            // a direct hit already hurt; the half second of invulnerability keeps it from counting twice
            if (hurt(level, shot.boss, player, shot.damage)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
                chill(player, shot.boss, shot.chill);
            }
        }
    }

    /** Ice breaking on a surface: white flakes, and the cracking sound when a player is close. */
    private static void shatter(ServerLevel level, Vec3 at) {
        send(level, ParticleTypes.SNOWFLAKE, at, 24, 0.25, 0.1);
        crack(level, at, 0.8F, 1.3F);
    }

    private static void crack(ServerLevel level, Vec3 at, float volume, float pitch) {
        long now = level.getGameTime();
        if (now - lastCrack < 2) return;
        for (ServerPlayer player : level.players()) {
            if (fighting(player) && player.position().distanceTo(at) < 6.0) {
                lastCrack = now;
                level.playSound(null, BlockPos.containing(at), Abilities.GLASS_BREAK,
                    net.minecraft.sounds.SoundSource.HOSTILE, volume, pitch);
                return;
            }
        }
    }

    // ---- water and elementals ----

    private record Pool(ServerLevel level, EternalMob boss, List<BlockPos> blocks, Vec3 center, long until) { }

    private static final List<Pool> POOLS = new ArrayList<>();

    private static void splash(EternalMob boss, ServerLevel level, Vec3 at) {
        if (!boss.isAlive()) return;
        List<BlockPos> placed = new ArrayList<>();
        BlockPos center = BlockPos.containing(at.x, at.y + 0.1, at.z);
        for (BlockPos pos : List.of(center)) {
            if (level.getBlockState(pos).isAir()) {
                // no neighbour updates: the water stays as a small pool instead of flooding the arena
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                placed.add(pos.immutable());
            }
        }
        POOLS.add(new Pool(level, boss, placed, at, level.getGameTime() + 20)); // drains right after the elemental appears
        send(level, BLUE, at.add(0, 0.8, 0), 30, 0.9, 0);
        send(level, ParticleTypes.SPLASH, at.add(0, 0.5, 0), 20, 0.6, 0.1);
        level.playSound(null, center, SoundEvents.GENERIC_SPLASH, net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.8F);
        for (ServerPlayer player : level.players()) {
            if (fighting(player) && player.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < 1.8 && hurt(level, boss, player, WATER)) {
                freeze(player, boss, 80, 12, false);
            }
        }
        if (elementals(boss, level).size() >= ELEMENTAL_MAX) return;
        var mob = ModMobs.TYPES.get(MobKind.ICE_ELEMENTAL).get().spawn(level, center, EntitySpawnReason.MOB_SUMMONED);
        if (mob != null) {
            mob.getPersistentData().putBoolean("ec_summoned", true); // no items and no XP
            mob.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0)); // born in the air
        }
    }

    private static List<EternalMob> elementals(EternalMob boss, ServerLevel level) {
        return level.getEntitiesOfClass(EternalMob.class, boss.getBoundingBox().inflate(48.0),
            m -> m.kind == MobKind.ICE_ELEMENTAL && m.summoned() && m.isAlive());
    }

    private static void drain(Pool pool) {
        for (BlockPos pos : pool.blocks()) {
            if (pool.level().getBlockState(pos).is(Blocks.WATER)) pool.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    // ---- freezing ----

    private static final class Ice {
        ServerPlayer player;
        int age, max, presses, needed;
        boolean f, b, l, r, j, swing;
    }

    private static final Map<UUID, Ice> FROZEN = new HashMap<>();
    /** Cold hits taken, and the game time of the last one. */
    private static final Map<UUID, long[]> CHILL = new HashMap<>();
    private static final Map<UUID, Long> IMMUNE = new HashMap<>();

    /** Cold hits build up (one fades every 5 s); enough of them freeze the player. */
    static void chill(ServerPlayer player, EternalMob boss, int amount) {
        if (amount <= 0 || FROZEN.containsKey(player.getUUID())) return;
        long now = player.level().getGameTime();
        long[] c = CHILL.computeIfAbsent(player.getUUID(), id -> new long[]{0, now});
        c[0] = Math.max(0, c[0] - Math.max(0, now - c[1]) / 100) + amount;
        c[1] = now;
        boolean rage = boss.getPersistentData().getBooleanOr("ec_rage", false);
        if (c[0] >= (rage ? 4 : 5)) freeze(player, boss, 100, rage ? 14 : 10, false);
    }

    private static void freeze(ServerPlayer player, EternalMob boss, int ticks, int needed, boolean forced) {
        UUID id = player.getUUID();
        long now = player.level().getGameTime();
        if (!fighting(player) || FROZEN.containsKey(id) && !forced) return;
        if (!forced && now < IMMUNE.getOrDefault(id, 0L) && IMMUNE.get(id) - now < 1000) return;
        Ice ice = new Ice();
        ice.player = player;
        ice.max = ticks;
        ice.needed = needed;
        FROZEN.put(id, ice);
        CHILL.remove(id);
        lock(player, true);
        Net.sendFrozen(player, ticks, 0, needed);
        send((ServerLevel) player.level(), ParticleTypes.SNOWFLAKE, player.position().add(0, 1, 0), 60, 0.5, 0.05);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE,
            net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.8F);
        if (forced) return; // the enrage has its own line
        var data = boss.getPersistentData();
        boolean first = !data.getBooleanOr("ec_frozen_once", false);
        data.putBoolean("ec_frozen_once", true);
        voice(boss, first ? "hundir.freeze" : boss.getRandom().nextBoolean() ? "hundir.freeze2" : "hundir.freeze3", 4.0F);
    }

    private static void lock(ServerPlayer player, boolean on) {
        var id = Identifier.fromNamespaceAndPath(EternalCraft.MODID, "frozen");
        for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.ATTACK_DAMAGE)) {
            var instance = player.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(id);
            if (on) instance.addTransientModifier(new AttributeModifier(id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** True when the frozen player broke free (or the ice melted). */
    private static boolean struggle(Ice ice) {
        ServerPlayer player = ice.player;
        if (!player.isAlive() || player.isRemoved() || player.hasDisconnected()) return true;
        var in = player.getLastClientInput();
        int before = ice.presses;
        if (in.forward() && !ice.f) ice.presses++;
        if (in.backward() && !ice.b) ice.presses++;
        if (in.left() && !ice.l) ice.presses++;
        if (in.right() && !ice.r) ice.presses++;
        if (in.jump() && !ice.j) ice.presses++;
        if (player.isSwinging() && !ice.swing) ice.presses++;
        ice.f = in.forward();
        ice.b = in.backward();
        ice.l = in.left();
        ice.r = in.right();
        ice.j = in.jump();
        ice.swing = player.isSwinging();
        ice.age++;
        boolean free = ice.age >= ice.max || ice.presses >= ice.needed && ice.age >= 20;
        if (!free && (ice.presses != before || ice.age % 10 == 0)) {
            Net.sendFrozen(player, ice.max - ice.age, Math.min(ice.presses, ice.needed), ice.needed);
        }
        return free;
    }

    // ---- server tick ----

    static void tickWorld() {
        for (int i = SHOTS.size() - 1; i >= 0; i--) {
            Shot shot = SHOTS.get(i);
            if (shot.entity.isRemoved() || !shot.boss.isAlive()) {
                shot.entity.discard();
                SHOTS.remove(i);
                continue;
            }
            shot.age++;
            if (shot.age >= shot.life) {
                SHOTS.remove(i);
                finish(shot);
                continue;
            }
            aim(shot);
            if (shot.trail > 0) {
                ServerLevel world = (ServerLevel) shot.entity.level();
                Vec3 at = shot.entity.position();
                if (shot.trail == 1) {
                    send(world, ParticleTypes.SNOWFLAKE, at, 2, 0.08, 0.01);
                    if (shot.age % 2 == 0) send(world, BLUE, at, 1, 0.15, 0);
                } else if (shot.trail == 2) {
                    send(world, ParticleTypes.SNOWFLAKE, at, 4, 0.15, 0.02);
                } // vortex: bare balls, as in the original
            }
            if (shot.pool != null) {
                ServerLevel world = (ServerLevel) shot.entity.level();
                send(world, BLUE, shot.entity.position(), 4, 0.25, 0);
                send(world, ParticleTypes.SPLASH, shot.entity.position(), 6, 0.3, 0.05);
            }
            if (shot.blast > 0) { // a thick frosty cloud makes the big blast look big
                ServerLevel world = (ServerLevel) shot.entity.level();
                // short-lived particles that fly apart quickly
                send(world, ParticleTypes.POOF, shot.entity.position(), 14, 0.6, 0.3);
                send(world, ParticleTypes.SNOWFLAKE, shot.entity.position(), 24, 0.6, 0.35);
                send(world, BLUE, shot.entity.position(), 6, 0.9, 0);
            }
        }
        for (int i = POOLS.size() - 1; i >= 0; i--) {
            Pool pool = POOLS.get(i);
            if (pool.level().getGameTime() >= pool.until() || !pool.boss().isAlive()) {
                drain(pool);
                POOLS.remove(i);
                continue;
            }
            for (ServerPlayer player : pool.level().players()) {
                if (fighting(player) && player.isInWater() && player.position().distanceTo(pool.center()) < 2.8) {
                    freeze(player, pool.boss(), 80, 12, false);
                }
            }
        }
        FROZEN.values().removeIf(ice -> {
            if (!struggle(ice)) return false;
            lock(ice.player, false);
            IMMUNE.put(ice.player.getUUID(), ice.player.level().getGameTime() + 160);
            if (!ice.player.hasDisconnected()) Net.sendFrozen(ice.player, 0, 0, 0);
            send((ServerLevel) ice.player.level(), ParticleTypes.SNOWFLAKE, ice.player.position().add(0, 1, 0), 30, 0.4, 0.1);
            return true;
        });
    }

    // ---- death and ghost ----

    /** Death: he cries out while the arena floor melts, then bursts and stays slumped, as when dormant. */
    static void death(EternalMob boss, ServerLevel level, int time) {
        if (time == 1) {
            clearFight(boss, level);
            boss.finaleMusic();
            voice(boss, "hundir.death", 5.0F);
        }
        boss.setNoGravity(false);
        boss.setDeltaMovement(0, Math.min(0, boss.getDeltaMovement().y), 0);
        // melts from the walls toward him
        if (time >= 10 && time <= 90 && time % 4 == 2) thawFloor(boss, level, ICE_HALF * (90 - time) / 80.0);
        if (time % 3 == 0) send(level, ParticleTypes.SNOWFLAKE, boss.position().add(0, 2.5, 0), 6 + time / 6, 1.2, 0.08);
        if (time == DEATH_TICKS - 4) {
            burst(level, boss.position().add(0, 2.5, 0), 2.5);
            level.playSound(null, boss.blockPosition(), ModMobs.sound("hundir.iceblastexplode", SoundEvents.GENERIC_EXPLODE.value()),
                net.minecraft.sounds.SoundSource.HOSTILE, 4.0F, 1.0F);
        }
        if (time == DEATH_TICKS - 2) {
            var ghost = ModMobs.TYPES.get(MobKind.HUNDIR).get().spawn(level, boss.blockPosition(), EntitySpawnReason.MOB_SUMMONED);
            if (ghost == null) return;
            Vec3 home = home(boss);
            var data = ghost.getPersistentData();
            data.putBoolean("ec_ghost", true);
            data.putLong("ec_until", level.getGameTime() + GHOST_TIME);
            data.putDouble("ec_hx", home.x);
            data.putDouble("ec_hy", home.y);
            data.putDouble("ec_hz", home.z);
            data.putBoolean("ec_home", true);
        }
    }

    private static void ghost(EternalMob boss, ServerLevel level) {
        var data = boss.getPersistentData();
        Vec3 home = home(boss);
        boss.setExtra(2);
        boss.setTarget(null);
        if (boss.anim() != Anim.DORMANT) boss.setAnim(Anim.DORMANT);
        boss.setNoGravity(false);
        if (boss.isNoAi()) boss.setNoAi(false);
        glide(boss, home, 0.15);
        if (boss.tickCount % 10 == 0) send(level, ParticleTypes.END_ROD, boss.position().add(0, 2.5, 0), 2, 1.0, 0.01);
        if (level.getGameTime() >= data.getLongOr("ec_until", 0L)) {
            data.putBoolean("ec_ghost", false);
            data.putBoolean("ec_awake", false);
            data.putBoolean("ec_rage", false);
            boss.setHealth(boss.getMaxHealth());
            boss.setPos(home.x, home.y, home.z);
            boss.setDeltaMovement(Vec3.ZERO);
            boss.setExtra(0);
        }
    }

    /** Removes everything the fight created: projectiles, water, elementals and the ice floor. */
    static void cleanup(EternalMob boss, ServerLevel level) {
        clearFight(boss, level);
        thawFloor(boss, level);
    }

    private static void clearFight(EternalMob boss, ServerLevel level) {
        clearShots(boss);
        POOLS.removeIf(pool -> {
            if (pool.boss() != boss) return false;
            drain(pool);
            return true;
        });
        elementals(boss, level).forEach(EternalMob::discard);
    }

    // ---- ice floor ----

    /**
     * Lays a new sheet of packed ice on top of the floor the player stands on, over the whole arena, lifts whoever
     * is there and remembers what it replaced ("ids;one letter per column"). The floor under it is not touched.
     */
    private static void iceFloor(EternalMob boss, ServerLevel level, Vec3 home) {
        var data = boss.getPersistentData();
        if (!data.getStringOr("ec_floor", "").isEmpty()) return;
        POOLS.removeIf(pool -> { // water still in the air would be saved and come back with the thaw
            if (pool.boss() != boss) return false;
            drain(pool);
            return true;
        });
        int base = BlockPos.containing(home.x, home.y + 0.1, home.z).getY();
        int layer = base;
        ServerPlayer target = target(level, home);
        if (target != null) { // a jumping player still counts from the ground below
            BlockPos feet = BlockPos.containing(target.getX(), target.getY() + 0.1, target.getZ());
            while (feet.getY() > base - 2 && level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
                feet = feet.below();
            }
            layer = Math.max(base - 2, Math.min(base + 2, feet.getY()));
        }
        BlockPos center = new BlockPos(BlockPos.containing(home).getX(), layer, BlockPos.containing(home).getZ());
        List<String> ids = new ArrayList<>();
        StringBuilder grid = new StringBuilder();
        for (int dx = -ICE_HALF; dx <= ICE_HALF; dx++) {
            for (int dz = -ICE_HALF; dz <= ICE_HALF; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                var state = level.getBlockState(pos);
                if (!state.canBeReplaced() || level.getBlockEntity(pos) != null) {
                    grid.append('.');
                    continue;
                }
                String id = ForgeRegistries.BLOCKS.getKey(state.getBlock()).toString();
                if (!ids.contains(id)) ids.add(id);
                grid.append((char) ('A' + ids.indexOf(id)));
                level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        if (ids.isEmpty()) return;
        data.putString("ec_floor", String.join(",", ids) + ";" + grid);
        data.putLong("ec_floorpos", center.asLong());
        data.putInt("ec_floorsize", ICE_HALF);
        // the arena floor is now one block up: attacks are aimed from there until it melts
        data.putDouble("ec_hbase", home.y);
        data.putDouble("ec_hy", layer + 1);
        AABB area = new AABB(center).inflate(ICE_HALF, 0, ICE_HALF);
        for (var living : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, area,
                e -> e.getY() < center.getY() + 1 && e.getY() > center.getY() - 0.6)) {
            if (level.getBlockState(BlockPos.containing(living.getX(), center.getY(), living.getZ())).is(Blocks.PACKED_ICE)) {
                living.teleportTo(living.getX(), center.getY() + 1, living.getZ());
            }
        }
    }

    private static void thawFloor(EternalMob boss, ServerLevel level) {
        thawFloor(boss, level, 0);
    }

    /** Melts the ice sheet from this distance to the center outward. */
    private static void thawFloor(EternalMob boss, ServerLevel level, double from) {
        var data = boss.getPersistentData();
        String saved = data.getStringOr("ec_floor", "");
        if (saved.isEmpty()) return;
        String[] parts = saved.split(";", 2);
        String[] ids = parts[0].split(",");
        BlockPos center = BlockPos.of(data.getLongOr("ec_floorpos", 0L));
        int half = data.getIntOr("ec_floorsize", ARENA); // sheets laid by older versions are smaller
        int i = 0;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                char c = parts[1].charAt(i++);
                BlockPos pos = center.offset(dx, 0, dz);
                if (c == '.' || Math.max(Math.abs(dx), Math.abs(dz)) < from || !level.getBlockState(pos).is(Blocks.PACKED_ICE)) continue;
                if (from > 0 && boss.getRandom().nextInt(7) == 0) {
                    send(level, ParticleTypes.SNOWFLAKE, Vec3.atCenterOf(pos).add(0, 0.6, 0), 2, 0.3, 0.02);
                }
                Block block = ForgeRegistries.BLOCKS.getValue(Identifier.parse(ids[c - 'A']));
                if (block == Blocks.WATER) block = Blocks.AIR; // the ice just vanishes
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        if (from <= 0) {
            data.putString("ec_floor", "");
            data.putDouble("ec_hy", data.getDoubleOr("ec_hbase", data.getDoubleOr("ec_hy", boss.getY())));
            data.remove("ec_hbase");
        }
    }

    // ---- helpers ----

    private static Vec3 home(EternalMob boss) {
        var data = boss.getPersistentData();
        if (!data.getBooleanOr("ec_home", false)) {
            data.putBoolean("ec_home", true);
            data.putDouble("ec_hx", boss.getX());
            data.putDouble("ec_hy", boss.getY());
            data.putDouble("ec_hz", boss.getZ());
        }
        return new Vec3(data.getDoubleOr("ec_hx", boss.getX()), data.getDoubleOr("ec_hy", boss.getY()),
            data.getDoubleOr("ec_hz", boss.getZ()));
    }

    private static boolean fighting(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private static List<ServerPlayer> targets(ServerLevel level, Vec3 home) {
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(BlockPos.containing(home)).inflate(ARENA + 6, 16, ARENA + 6),
            Hundir::fighting);
    }

    private static ServerPlayer target(ServerLevel level, Vec3 home) {
        ServerPlayer best = null;
        for (ServerPlayer player : targets(level, home)) {
            if (best == null || player.position().distanceToSqr(home) < best.position().distanceToSqr(home)) best = player;
        }
        return best;
    }

    private static boolean hurt(ServerLevel level, EternalMob boss, ServerPlayer player, float damage) {
        return player.hurtServer(level, level.damageSources().mobAttack(boss), damage);
    }

    private static void knock(ServerPlayer player, Vec3 from, double away, double up) {
        Vec3 out = player.position().subtract(from).multiply(1, 0, 1).normalize().scale(away);
        player.setDeltaMovement(out.x, up, out.z);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void glide(EternalMob boss, Vec3 to, double speed) {
        boss.getNavigation().stop();
        Vec3 way = to.subtract(boss.position()).multiply(1, 0, 1);
        double length = way.length();
        Vec3 step = length < 0.05 ? Vec3.ZERO : way.scale(Math.min(speed, length) / length);
        boss.setDeltaMovement(step.x, boss.getDeltaMovement().y, step.z);
    }

    private static void face(EternalMob boss, ServerPlayer target) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - boss.getX()), target.getZ() - boss.getZ()));
        boss.setYRot(yaw);
        boss.yBodyRot = yaw;
        boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private static void hold(EternalMob boss, ServerPlayer target) {
        glide(boss, boss.position(), 0);
        if (target != null) face(boss, target);
    }

    private static Vec3 forward(EternalMob boss) {
        double yaw = Math.toRadians(boss.yBodyRot);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private static void voice(EternalMob boss, String name, float volume) {
        voice(boss, name, volume, 1.0F);
    }

    private static void voice(EternalMob boss, String name, float volume, float pitch) {
        boss.playSound(ModMobs.sound(name, SoundEvents.WITHER_AMBIENT), volume, pitch);
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread * 0.5, spread, speed);
    }

    private static void burst(ServerLevel level, Vec3 at, double spread) {
        send(level, BIG_BLUE, at, 220, spread, 0);
        send(level, BIG_WHITE, at, 160, spread, 0);
        send(level, BLUE, at, 250, spread * 1.5, 0);
        send(level, ParticleTypes.SNOWFLAKE, at, 300, spread * 0.6, 0.35);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
                1, 0, 0, 0, 0);
        }
    }
}
