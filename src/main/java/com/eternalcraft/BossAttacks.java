package com.eternalcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Special attacks of the Titan, Hundir, Decaying Giant and Skeletal Warrior (server side). */
final class BossAttacks {
    /** How far from the Titan's center meteors and creepers may appear. */
    private static final int ARENA = 8;
    /** Length of the meteor cast, in ticks (6 s). The other cast of the Titan lasts 60. */
    static final int METEOR_CAST = 120;
    /** Length of the creeper summoning, in ticks (1.2 s). */
    static final int CREEPER_CAST = 24;

    // ---- Titan ----

    static void titan(EternalMob boss, LivingEntity target) {
        ServerLevel level = (ServerLevel) boss.level();
        var data = boss.getPersistentData();
        // the arena center is where the Titan first appeared
        if (!data.getBooleanOr("ec_home", false)) {
            data.putBoolean("ec_home", true);
            data.putDouble("ec_hx", boss.getX());
            data.putDouble("ec_hy", boss.getY());
            data.putDouble("ec_hz", boss.getZ());
        }
        Vec3 home = new Vec3(data.getDoubleOr("ec_hx", boss.getX()), data.getDoubleOr("ec_hy", boss.getY()),
            data.getDoubleOr("ec_hz", boss.getZ()));
        int t = boss.animTicks;
        // during the fight the arena itself brings one stone creeper every 4 s
        if (target != null && boss.tickCount % 80 == 0) creepers(level, boss, home, target, 1);

        if (boss.anim() == Anim.ARMS_OPEN) {
            hold(boss, target);
            int attack = data.getIntOr("ec_attack", 0);
            if (t % 4 == 0) send(level, ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 3, boss.getZ(), 12, 1.5, 0.5);
            if (attack == 0 && t == 10) creepers(level, boss, home, target, 4);
            if (attack == 1 && t >= 20 && t <= METEOR_CAST - 12 && t % 4 == 0) meteor(level, boss, home, target);
            if (t >= (attack == 1 ? METEOR_CAST : CREEPER_CAST)) finish(boss);
            return;
        }
        if (boss.anim() == Anim.JUMP) {
            if (t > 8 && (boss.onGround() || t > 60)) {
                slam(level, boss);
                finish(boss);
            }
            return;
        }
        boss.repositioning = false;
        if (target == null) return;
        if (boss.tickCount < data.getIntOr("ec_next", 0) && boss.tickCount + 200 >= data.getIntOr("ec_next", 0)) return;

        int attack = data.getIntOr("ec_attack", 0);
        if (attack == 0 && level.getEntitiesOfClass(EternalMob.class, boss.getBoundingBox().inflate(32.0),
                m -> m.kind == MobKind.STONE_CREEPER && m.isAlive()).size() > 4) {
            attack = 1; // enough creepers already: meteors instead
            data.putInt("ec_attack", attack);
        }
        if (attack == 2) {
            Vec3 to = target.position().subtract(boss.position());
            boss.getNavigation().stop();
            boss.setDeltaMovement(to.x / 16.0, 0.95, to.z / 16.0);
            boss.setAnim(Anim.JUMP);
            return;
        }
        // walk to the center first; give up and cast in place after 6 seconds
        int walking = data.getIntOr("ec_walk", 0) + 1;
        data.putInt("ec_walk", walking);
        if (boss.position().distanceTo(home) > 2.0 && walking < 120) {
            boss.repositioning = true;
            boss.getNavigation().moveTo(home.x, home.y, home.z, 1.4);
            return;
        }
        data.putInt("ec_walk", 0);
        boss.getNavigation().stop();
        boss.setExtra(attack == 1 ? 1 : 0); // meteors: aura and damage reduction
        boss.setAnim(Anim.ARMS_OPEN);
        boss.playSound(ModMobs.sound("titan.ambient", SoundEvents.WITHER_SPAWN), 3.0F, 0.7F);
    }

    private static void finish(EternalMob boss) {
        var data = boss.getPersistentData();
        data.putInt("ec_attack", (data.getIntOr("ec_attack", 0) + 1) % 3);
        data.putInt("ec_next", boss.tickCount + 140);
        boss.setExtra(0);
        boss.setAnim(Anim.NONE);
    }

    private static void hold(EternalMob boss, LivingEntity target) {
        boss.getNavigation().stop();
        boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
        if (target != null) boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private static void creepers(ServerLevel level, EternalMob boss, Vec3 home, LivingEntity target, int amount) {
        int alive = level.getEntitiesOfClass(EternalMob.class, boss.getBoundingBox().inflate(24.0),
            m -> m.kind == MobKind.STONE_CREEPER && m.summoned()).size();
        var random = boss.getRandom();
        for (int i = alive; i < Math.min(alive + amount, 6); i++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = 3 + random.nextDouble() * (ARENA - 4);
            var pos = BlockPos.containing(home.x + Math.cos(angle) * radius, home.y + 1, home.z + Math.sin(angle) * radius);
            var creeper = ModMobs.TYPES.get(MobKind.STONE_CREEPER).get().spawn(level, pos, EntitySpawnReason.MOB_SUMMONED);
            if (creeper == null) continue;
            creeper.getPersistentData().putBoolean("ec_summoned", true);
            creeper.getAttribute(Attributes.MAX_HEALTH).setBaseValue(6.0);
            creeper.setHealth(6.0F);
            if (target != null) creeper.setTarget(target);
            send(level, ParticleTypes.POOF, creeper.getX(), creeper.getY() + 0.5, creeper.getZ(), 20, 0.4, 0.05);
        }
    }

    private static void meteor(ServerLevel level, EternalMob boss, Vec3 home, LivingEntity target) {
        var random = boss.getRandom();
        double x = home.x + (random.nextDouble() * 2 - 1) * ARENA;
        double z = home.z + (random.nextDouble() * 2 - 1) * ARENA;
        // some of them aim near the player, still inside the arena
        if (target != null && random.nextInt(3) == 0) {
            x = Math.max(home.x - ARENA, Math.min(home.x + ARENA, target.getX() + random.nextInt(3) - 1));
            z = Math.max(home.z - ARENA, Math.min(home.z + ARENA, target.getZ() + random.nextInt(3) - 1));
        }
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("fireball"));
        var ball = type.spawn(level, BlockPos.containing(x, home.y + 16, z), EntitySpawnReason.TRIGGERED);
        if (ball == null) return;
        ball.getPersistentData().putBoolean("ec_meteor", true);
        ball.setDeltaMovement(0, -0.5, 0);
    }

    /** Meteors use their own explosion, so they hurt players but never break blocks or light fires. */
    static void onImpact(ProjectileImpactEvent event) {
        if (Hundir.onImpact(event)) return;
        if (Abilities.onImpact(event)) return;
        if (Infernos.onImpact(event)) return;
        var ball = event.getProjectile();
        if (!(ball.level() instanceof ServerLevel level) || !ball.getPersistentData().getBooleanOr("ec_meteor", false)) return;
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        Vec3 spot = event.getRayTraceResult().getLocation();
        level.explode(ball, spot.x, spot.y, spot.z, 1.2F, Level.ExplosionInteraction.NONE);
        ball.discard();
    }

    private static void slam(ServerLevel level, EternalMob boss) {
        for (Player player : level.getEntitiesOfClass(Player.class, boss.getBoundingBox().inflate(10.0))) {
            double distance = Math.hypot(player.getX() - boss.getX(), player.getZ() - boss.getZ());
            if (distance > 10.0) continue;
            // damage only up close; the throw gets lower the farther the player is (1.15 down to 0.4)
            if (distance <= 3.0) player.hurtServer(level, level.damageSources().mobAttack(boss), boss.kind.damage);
            launch(player, boss.position(), 0.8, 1.15 - 0.75 * distance / 10.0);
        }
        for (int radius = 1; radius <= 10; radius++) {
            ring(level, ParticleTypes.CLOUD, boss.position().add(0, 0.2, 0), radius, radius * 8);
        }
        send(level, ParticleTypes.CLOUD, boss.getX(), boss.getY() + 0.5, boss.getZ(), 60, 1.5, 0.08);
        boss.playSound(ModMobs.sound("titan.smash", SoundEvents.GENERIC_EXPLODE.value()), 2.0F, 1.0F);
    }

    // ---- Decaying Giant ----

    private static final ParticleOptions VENOM = new net.minecraft.core.particles.DustParticleOptions(0x1C5E20, 0.7F);
    private static final ParticleOptions VENOM_DARK = new net.minecraft.core.particles.DustParticleOptions(0x0E3A12, 1.0F);

    /** 7 s, shared by the slam and the venom beam. */
    private static final int GIANT_COOLDOWN = 140;

    static void giant(EternalMob mob, LivingEntity target) {
        ServerLevel level = (ServerLevel) mob.level();
        var data = mob.getPersistentData();
        ParticleOptions moss = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
            net.minecraft.world.level.block.Blocks.MOSS_BLOCK.defaultBlockState());
        if (mob.anim() == Anim.POISON) {
            hold(mob, target);
            int t = mob.animTicks;
            if (t < 28 && t % 3 == 0) send(level, moss, mob.getX(), mob.getY() + 3, mob.getZ(), 10, 0.8, 0.05);
            if (t == 31) {
                for (Player player : level.getEntitiesOfClass(Player.class, mob.getBoundingBox().inflate(4.5, 1.0, 4.5))) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 0));
                }
                // ground slam: flying moss and a dark cloud
                for (int radius = 1; radius <= 5; radius++) {
                    ring(level, moss, mob.position().add(0, 0.2, 0), radius, radius * 14);
                }
                send(level, ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 0.3, mob.getZ(), 50, 2.0, 0.05);
                send(level, ParticleTypes.SNEEZE, mob.getX(), mob.getY() + 0.5, mob.getZ(), 40, 2.0, 0.1);
            }
            if (t >= 45) {
                data.putInt("ec_next", mob.tickCount + GIANT_COOLDOWN);
                mob.setAnim(Anim.NONE);
            }
            return;
        }
        if (mob.anim() == Anim.BEAM) {
            hold(mob, target);
            int t = mob.animTicks;
            // 1.5 s of charging and 2 s of beam, then both abilities rest
            if (t >= BEAM_CHARGE + 40 || !(target instanceof Player player) || !player.isAlive() || !mob.hasLineOfSight(player)) {
                data.putInt("ec_next", mob.tickCount + GIANT_COOLDOWN);
                mob.setAnim(Anim.NONE);
                return;
            }
            venomBeam(level, mob, player, t);
            return;
        }
        if (target == null || mob.anim() != Anim.NONE) return;
        int next = data.getIntOr("ec_next", 0);
        // the second test repairs a timer saved before the world was reloaded
        if (mob.tickCount < next && mob.tickCount + GIANT_COOLDOWN >= next) return;
        // one ability at a time, chosen by distance: slam when close, venom beam when far
        if (mob.distanceTo(target) < 5.0F) {
            mob.setAnim(Anim.POISON);
            sound(mob, ModMobs.sound("decaying_giant.melee", SoundEvents.GENERIC_EXPLODE.value()), 1.6F);
        } else if (target instanceof Player && mob.distanceTo(target) <= 16.0F && mob.hasLineOfSight(target)) {
            mob.setAnim(Anim.BEAM);
            sound(mob, ModMobs.sound("decaying_giant.spit", SoundEvents.FIRE_EXTINGUISH), 1.6F);
        }
    }

    private static final int BEAM_CHARGE = 30;
    /** Blocks a venom ball travels per tick. */
    private static final double BALL_SPEED = 0.75;
    private static final String[] VOMIT = {"venom_ball_big", "venom_ball", "venom_ball_small", "venom_ball_drops"};

    /** A growing ball of venom, then a vomit of venom balls of several sizes. */
    private static void venomBeam(ServerLevel level, EternalMob mob, Player player, int t) {
        Vec3 ahead = player.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(0.8);
        Vec3 from = new Vec3(mob.getX() + ahead.x, mob.getEyeY() - 0.4, mob.getZ() + ahead.z);
        Vec3 wanted = player.position().add(0, 1.0, 0).subtract(from).normalize();
        if (t < BEAM_CHARGE) {
            double grown = (double) t / BEAM_CHARGE;
            // venom drawn in from around, into a ball that swells
            send(level, VENOM_DARK, from.x, from.y, from.z, 4 + t / 2, 0.1 + 0.3 * grown, 0.0);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + t * 0.25, radius = 2.0 * (1.0 - grown) + 0.3;
                level.sendParticles(VENOM, from.x + Math.cos(a) * radius, from.y + Math.sin(a * 2) * 0.4,
                    from.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
            }
            if (t % 8 == 0) mob.playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 0.5F);
            mob.beamAim = wanted;
            return;
        }
        if (t == BEAM_CHARGE || mob.beamAim == null) {
            sound(mob, SoundEvents.FIRE_EXTINGUISH, 1.2F);
            if (mob.beamAim == null) mob.beamAim = wanted;
        }
        // a stream of balls whose aim turns slowly: it can be dodged
        mob.beamAim = mob.beamAim.lerp(wanted, 0.06).normalize();
        // a beam: two balls every tick, half a step apart, cycling big, medium, small or drops
        var random = mob.getRandom();
        for (int i = 0; i < 2; i++) {
            int step = ((t - BEAM_CHARGE) * 2 + i) % 3;
            String sprite = VOMIT[step < 2 ? step : 2 + random.nextInt(2)];
            Vec3 jitter = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
            Vec3 velocity = mob.beamAim.add(jitter.scale(0.04)).normalize().scale(BALL_SPEED);
            Abilities.venomBall(mob, sprite, from.add(velocity.scale(i * 0.5)).add(jitter.scale(0.15)), velocity);
        }
    }

    // ---- Nether Hound ----

    /** Every 12 s: half a second of warning, then a 1.5 s stream of fire at the player. */
    static void hound(EternalMob mob, LivingEntity target) {
        ServerLevel level = (ServerLevel) mob.level();
        boolean seen = target instanceof Player && target.isAlive() && mob.distanceTo(target) <= 12.0F
            && mob.hasLineOfSight(target);
        if (mob.anim() != Anim.BREATH) {
            if (seen && mob.tickCount >= mob.fireReady) {
                mob.fireReady = mob.tickCount + 240;
                mob.setAnim(Anim.BREATH);
                sound(mob, SoundEvents.BLAZE_AMBIENT, 2.0F);
            }
            return;
        }
        int t = mob.animTicks;
        if (!seen || t >= 40) {
            mob.setAnim(Anim.NONE);
            return;
        }
        hold(mob, target);
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - mob.getX()), target.getZ() - mob.getZ()));
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        Vec3 ahead = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(2.1);
        Vec3 mouth = mob.position().add(ahead.x, 1.6, ahead.z);
        if (t < 10) {
            send(level, ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 6, 0.2, 0.02);
            return;
        }
        if (t % 5 == 0) sound(mob, SoundEvents.BLAZE_SHOOT.value(), 1.0F);
        Vec3 line = target.position().add(0, 1.0, 0).subtract(mouth);
        double length = line.length();
        Vec3 dir = line.normalize();
        for (double d = 0.0; d < length; d += 0.6) {
            Vec3 point = mouth.add(dir.scale(d));
            send(level, ParticleTypes.FLAME, point.x, point.y, point.z, 3, 0.08 + d * 0.04, 0.02);
        }
        if (t % 10 == 2 && target.hurtServer(level, level.damageSources().mobAttack(mob), 4.0F)) {
            target.igniteForSeconds(4);
        }
    }

    // ---- Skeletal Warrior ----

    static void warrior(EternalMob mob, LivingEntity target) {
        ServerLevel level = (ServerLevel) mob.level();
        int t = mob.animTicks;
        int anim = mob.anim();
        // a player interrupts any social moment
        if (target != null && anim != Anim.NONE && (anim != Anim.SPIN || mob.showSpin)) {
            endSocial(mob);
            return;
        }
        if (anim == Anim.SPIN) {
            spin(level, mob, target, t);
            return;
        }
        if (target != null) {
            // without its skull it runs around the player in a panic
            if (mob.headless() && anim == Anim.NONE) flail(mob, target);
            if (mob.distanceTo(target) < 3.5F && mob.tickCount >= mob.spinReady) startSpin(mob, false);
            return;
        }
        switch (anim) {
            case Anim.NONE -> {
                if (startDance(mob)) return;
                socialize(mob);
                if (mob.anim() == Anim.NONE) gather(mob);
            }
            case Anim.SIXSEVEN, Anim.ANGRY -> sixSeven(level, mob, target, t);
            case Anim.DUEL, Anim.JUGGLE -> play(level, mob, t);
            case Anim.RPS -> rockPaperScissors(mob, t);
            case Anim.FUME -> fume(mob, t);
            case Anim.PANIC -> panic(mob, t);
            case Anim.DANCE -> dance(mob, t);
            case Anim.CHEER -> {
                if (t % 10 == 2) sound(mob, SoundEvents.SKELETON_STEP, 0.8F);
                if (t >= CHEER_TICKS) endSocial(mob);
            }
            case Anim.BORED -> bored(mob, t);
            case Anim.CLAP -> {
                face(mob, mob.buddy);
                if (t % 8 == 4) mob.playSound(SoundEvents.SKELETON_STEP, 1.2F, 1.6F);
                if (t >= 40) endSocial(mob);
            }
            case Anim.WATCH -> {
                face(mob, mob.buddy);
                if (mob.buddy == null || !mob.buddy.isAlive() || mob.buddy.anim() == Anim.NONE || t >= 220) endSocial(mob);
            }
            default -> endSocial(mob);
        }
    }

    /** Internal cooldown between social moments, shared by the warriors around (6.7 s after one ends). */
    private static final int SOCIAL_COOLDOWN = 134;

    private static final int DANCE_TICKS = 95, CHEER_TICKS = 40, BORED_TICKS = 55;

    /** Now and then, with a player around to see it, a warrior shows off a dance with its sword. */
    private static boolean startDance(EternalMob mob) {
        if (mob.headless() || !idle(mob) || mob.tickCount < mob.danceReady || mob.getRandom().nextInt(1800) != 0
                || mob.level().getNearestPlayer(mob, 40.0) == null) return false;
        mob.getNavigation().stop();
        mob.danceFailed = mob.getRandom().nextBoolean();
        mob.danceReady = mob.tickCount + 600;
        mob.buddy = null;
        mob.setAnim(Anim.DANCE);
        // the others that can see it stop to watch
        for (EternalMob fan : warriors(mob, 15.0)) {
            if (!idle(fan) || fan.headless() || !fan.hasLineOfSight(mob)) continue;
            fan.danceReady = fan.tickCount + 600;
            fan.buddy = mob;
            fan.getNavigation().stop();
            fan.setAnim(Anim.WATCH);
        }
        return true;
    }

    /** A good dance ends in cheers and applause; after a bad one the audience is bored, and one takes it badly. */
    private static void dance(EternalMob mob, int t) {
        mob.getNavigation().stop();
        if (t % 12 == 0) sound(mob, SoundEvents.SKELETON_STEP, 0.6F);
        if (t < DANCE_TICKS) return;
        var fans = warriors(mob, 16.0);
        fans.removeIf(fan -> fan.anim() != Anim.WATCH || fan.buddy != mob);
        if (!mob.danceFailed) {
            for (EternalMob fan : fans) fan.setAnim(Anim.CLAP);
            mob.setAnim(Anim.CHEER);
            startCooldown(mob);
            return;
        }
        if (fans.isEmpty()) {
            endSocial(mob);
            return;
        }
        for (EternalMob fan : fans) fan.setAnim(Anim.BORED);
        // the first one will walk up; the dancer waits, looking at it
        fans.get(0).punisher = true;
        mob.buddy = fans.get(0);
        mob.setAnim(Anim.WATCH);
        startCooldown(mob);
    }

    private static void bored(EternalMob mob, int t) {
        EternalMob dancer = mob.buddy;
        if (dancer == null || !dancer.isAlive() || t >= 160) {
            endSocial(mob);
            return;
        }
        if (t < BORED_TICKS) {
            face(mob, dancer);
            return;
        }
        if (!mob.punisher || dancer.anim() != Anim.WATCH || dancer.buddy != mob) {
            endSocial(mob);
            return;
        }
        if (mob.distanceTo(dancer) > 2.0F) {
            if (t % 10 == 5) mob.getNavigation().moveTo(dancer, 1.0);
            return;
        }
        // a short spin at the failed dancer
        face(mob, dancer);
        mob.punisher = false;
        startSpin(mob, true);
        mob.punishing = dancer;
        mob.setExtra(40);
        mob.spinTicks = 40;
    }

    /** Headless: erratic runs to spots around the target. */
    private static void flail(EternalMob mob, LivingEntity target) {
        var random = mob.getRandom();
        if (mob.flailSpot == null || mob.tickCount % 15 == 0 || mob.distanceToSqr(mob.flailSpot) < 1.0) {
            mob.flailSpot = target.position().add(random.nextDouble() * 6.0 - 3.0, 0, random.nextDouble() * 6.0 - 3.0);
        }
        mob.getNavigation().stop();
        mob.getMoveControl().setWantedPosition(mob.flailSpot.x, mob.flailSpot.y, mob.flailSpot.z, 1.2);
    }

    private static void startSpin(EternalMob mob, boolean show) {
        mob.showSpin = show;
        mob.setExtra(100 + mob.getRandom().nextInt(81));
        mob.spinTicks = mob.extra();
        mob.setAnim(Anim.SPIN);
    }

    private static void spin(ServerLevel level, EternalMob mob, LivingEntity target, int t) {
        if (t % 5 == 0) sound(mob, SoundEvents.FIRE_EXTINGUISH, 0.7F);
        if (mob.punishing != null) {
            mob.getNavigation().stop();
            EternalMob victim = mob.punishing;
            if (t == 20 && victim.isAlive() && !victim.headless() && mob.distanceTo(victim) < 3.0F
                    && mob.getRandom().nextInt(3) == 0) behead(victim);
            if (t >= mob.spinTicks) endSocial(mob);
            return;
        }
        // the combat spin may take the skull off a companion caught in it
        if (!mob.showSpin && t >= 40 && t < mob.spinTicks - 10 && t % 10 == 0) {
            for (EternalMob near : warriors(mob, 1.6)) {
                if (!near.headless() && mob.getRandom().nextInt(9) == 0) near.loseHead();
            }
        }
        if (mob.showSpin) {
            mob.getNavigation().stop();
        } else if (t >= 20 && t < mob.spinTicks - 10) { // harmless while starting and braking
            // continuous contact damage (the normal hurt delay spaces the hits)
            float damage = (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(1.6, 0.2, 1.6),
                    e -> e != mob && e.isAlive() && !(e instanceof EternalMob ally && ally.skeleton()))) {
                other.hurtServer(level, level.damageSources().mobAttack(mob), damage);
            }
        }
        if (t < mob.spinTicks) return;
        if (!mob.showSpin) {
            mob.setAnim(Anim.NONE);
            mob.spinReady = mob.tickCount + 300;
            return;
        }
        // the show is over: the audience claps
        mob.showSpin = false;
        mob.buddy = null;
        for (EternalMob fan : warriors(mob, 10.0)) {
            if (fan.anim() == Anim.WATCH && fan.buddy == mob) {
                fan.setAnim(Anim.CLAP);
                mob.buddy = fan;
            }
        }
        mob.setAnim(mob.buddy == null ? Anim.NONE : Anim.WATCH);
    }

    private static java.util.List<EternalMob> warriors(EternalMob mob, double radius) {
        return mob.level().getEntitiesOfClass(EternalMob.class, mob.getBoundingBox().inflate(radius),
            m -> m != mob && m.kind == MobKind.SKELETAL_WARRIOR && m.isAlive());
    }

    private static boolean idle(EternalMob mob) {
        return mob.anim() == Anim.NONE && mob.getTarget() == null && mob.tickCount >= mob.socialReady;
    }

    /** Idle warriors tend to walk back to each other. */
    private static void gather(EternalMob mob) {
        if (mob.tickCount % 20 != 0 || mob.getRandom().nextInt(4) == 0) return;
        EternalMob goal = null;
        for (EternalMob other : warriors(mob, 32.0)) {
            if (goal == null || mob.distanceToSqr(other) < mob.distanceToSqr(goal)) goal = other;
        }
        if (goal != null && mob.distanceTo(goal) > 4.0F) mob.getNavigation().moveTo(goal, 1.0);
    }

    private static void startCooldown(EternalMob mob) {
        mob.socialReady = mob.tickCount + SOCIAL_COOLDOWN;
        for (EternalMob other : warriors(mob, 12.0)) other.socialReady = other.tickCount + SOCIAL_COOLDOWN;
    }

    private static void socialize(EternalMob mob) {
        var random = mob.getRandom();
        if (!idle(mob) || mob.tickCount % 10 != 0) return;

        var friends = new java.util.ArrayList<>(warriors(mob, 3.5));
        friends.removeIf(m -> !idle(m));
        if (friends.isEmpty()) return;
        EternalMob other = friends.get(0);
        startCooldown(mob);
        mob.buddy = other;
        other.buddy = mob;
        if (random.nextInt(1000) == 0 && !mob.headless()) {
            // 0.1% chance: one does the "67" and the other one hates it
            mob.setAnim(Anim.SIXSEVEN);
            mob.setCustomName(net.minecraft.network.chat.Component.literal("67"));
            mob.setCustomNameVisible(true);
            other.setAnim(Anim.ANGRY);
            return;
        }
        int roll = random.nextInt(18);
        if (roll < 6) {
            int first = random.nextInt(3);
            int second = (first + 1 + random.nextInt(2)) % 3; // never a draw
            mob.setExtra(first + 1);
            other.setExtra(second + 1);
            mob.setAnim(Anim.RPS);
            other.setAnim(Anim.RPS);
        } else if (roll < 10) {
            // spin show: the others watch and clap at the end
            startSpin(mob, true);
            for (EternalMob fan : friends) {
                fan.buddy = mob;
                fan.getNavigation().stop();
                fan.setAnim(Anim.WATCH);
            }
        } else {
            int play = random.nextBoolean() ? Anim.DUEL : Anim.JUGGLE;
            mob.setAnim(play);
            other.setAnim(play);
        }
    }

    private static void endSocial(EternalMob mob) {
        if (mob.anim() == Anim.SIXSEVEN) {
            mob.setCustomName(null);
            mob.setCustomNameVisible(false);
        }
        mob.showSpin = false;
        mob.punisher = false;
        mob.punishing = null;
        if (mob.anim() != Anim.NONE) startCooldown(mob);
        mob.setAnim(Anim.NONE);
    }

    private static void face(EternalMob mob, EternalMob other) {
        if (other == null) return;
        mob.getNavigation().stop();
        float yaw = (float) Math.toDegrees(Math.atan2(-(other.getX() - mob.getX()), other.getZ() - mob.getZ()));
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(other, 30.0F, 30.0F);
    }

    /** Sword duel and juggling. */
    private static void play(ServerLevel level, EternalMob mob, int t) {
        EternalMob other = mob.buddy;
        boolean juggling = mob.anim() == Anim.JUGGLE;
        if (other == null || !other.isAlive() || other.anim() != mob.anim() || t >= (juggling ? 100 : 60)) {
            endSocial(mob);
            return;
        }
        face(mob, other);
        if (juggling) {
            // three small bone balls flying in arcs between the two
            if (mob.getId() < other.getId() && t % 2 == 0) {
                for (int ball = 0; ball < 3; ball++) {
                    int time = t + ball * 10;
                    double p = (time % 30) / 30.0;
                    if ((time / 30) % 2 == 1) p = 1.0 - p;
                    Vec3 point = mob.position().add(other.position().subtract(mob.position()).scale(p));
                    send(level, BONE_BALL, point.x, point.y + 1.3 + Math.sin(Math.PI * p) * 1.2, point.z, 2, 0.03, 0.0);
                }
            }
            if (t % 10 == 0) sound(mob, SoundEvents.SKELETON_STEP, 0.8F);
            return;
        }
        if (t % 30 == 2) sound(mob, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F);
        if (t % 30 == 24 && mob.getId() < other.getId()) sound(mob, SoundEvents.ANVIL_LAND, 0.25F);
    }

    private static final ParticleOptions BONE_BALL = new net.minecraft.core.particles.DustParticleOptions(0xE8E4D0, 0.8F);

    /** Three shakes, then both bubbles show the choice. Only the loser ends the round. */
    private static void rockPaperScissors(EternalMob mob, int t) {
        EternalMob other = mob.buddy;
        if (other == null || !other.isAlive() || other.anim() != Anim.RPS) {
            endSocial(mob);
            return;
        }
        face(mob, other);
        if (t < 36 && t % 12 == 0) sound(mob, SoundEvents.SKELETON_STEP, 0.8F);
        // paper beats rock, scissors beat paper, rock beats scissors
        boolean lost = (other.extra() - mob.extra() + 3) % 3 == 1;
        if (!lost || t < 80) return;
        // 15% chance of losing his temper
        if (!other.headless() && mob.getRandom().nextInt(100) < 15) {
            other.setAnim(Anim.WATCH);
            mob.setAnim(Anim.FUME);
        } else {
            endSocial(other);
            endSocial(mob);
        }
    }

    /** The sore loser turns red and bursts the winner's skull. */
    private static void fume(EternalMob mob, int t) {
        EternalMob other = mob.buddy;
        if (other == null || !other.isAlive()) {
            endSocial(mob);
            return;
        }
        face(mob, other);
        if (t == 2) sound(mob, SoundEvents.FIRE_EXTINGUISH, 1.0F);
        if (t == 32 && !other.headless() && other.anim() == Anim.WATCH) {
            behead(other);
        }
        if (t >= 50) endSocial(mob);
    }

    /** Losing the skull while socializing always ends in the headless run. */
    private static void behead(EternalMob mob) {
        endSocial(mob);
        mob.loseHead();
        mob.panicCenter = mob.position();
        mob.setAnim(Anim.PANIC);
    }

    /** 4 s running in circles, then down on the floor, then back to normal (still headless). */
    private static void panic(EternalMob mob, int t) {
        mob.getNavigation().stop();
        Vec3 center = mob.panicCenter;
        if (center != null && t < 80) {
            double angle = t * 0.22;
            mob.getMoveControl().setWantedPosition(center.x + Math.cos(angle) * 1.8, center.y,
                center.z + Math.sin(angle) * 1.8, 1.4);
            if (t % 6 == 0) sound(mob, SoundEvents.SKELETON_STEP, 1.0F);
        }
        if (t == 86) sound(mob, SoundEvents.SKELETON_HURT, 0.8F);
        if (center == null || t >= 135) endSocial(mob);
    }

    private static void sixSeven(ServerLevel level, EternalMob mob, LivingEntity target, int t) {
        EternalMob other = mob.buddy;
        if (target != null || other == null || !other.isAlive() || t >= 50) {
            if (mob.anim() == Anim.SIXSEVEN) {
                mob.setCustomName(null);
                mob.setCustomNameVisible(false);
            }
            mob.setAnim(Anim.NONE);
            return;
        }
        mob.getNavigation().stop();
        float yaw = (float) Math.toDegrees(Math.atan2(-(other.getX() - mob.getX()), other.getZ() - mob.getZ()));
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(other, 30.0F, 30.0F);
        if (mob.anim() == Anim.ANGRY && t == 33 && !other.headless()) behead(other);
    }

    // ---- shared ----

    private static java.util.List<Player> players(ServerLevel level, EternalMob boss, double radius) {
        return level.getEntitiesOfClass(Player.class, new AABB(boss.blockPosition()).inflate(radius, 6.0, radius));
    }

    private static void launch(Player player, Vec3 from, double away, double up) {
        Vec3 out = player.position().subtract(from).multiply(1, 0, 1).normalize().scale(away);
        player.setDeltaMovement(out.x, up, out.z);
        if (player instanceof ServerPlayer server) server.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void sound(EternalMob mob, SoundEvent sound, float volume) {
        mob.playSound(sound, volume, 1.0F);
    }

    private static void send(ServerLevel level, ParticleOptions particle, double x, double y, double z,
                             int count, double spread, double speed) {
        level.sendParticles(particle, x, y, z, count, spread, spread * 0.5, spread, speed);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
                1, 0, 0, 0, 0);
        }
    }
}
