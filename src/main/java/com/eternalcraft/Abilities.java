package com.eternalcraft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Ice Elemental bolt, Crypt Guardian ranged toss, Wraith floating (server side). */
final class Abilities {
    static final SoundEvent GLASS_BREAK = vanilla("block.glass.break");
    private static final SoundEvent GLASS_PLACE = vanilla("block.glass.place");
    private static final SoundEvent STONE_BREAK = vanilla("block.stone.break");

    private static SoundEvent vanilla(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
    }

    // ---- slow projectiles drawn with particles ----

    private static final ParticleOptions ICE_DUST = new DustParticleOptions(0x8FD8FF, 1.3F);
    private static final ParticleOptions STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
    private static final ParticleOptions VENOM_TRAIL = new DustParticleOptions(0x1C5E20, 0.7F);
    /** Ice bolts and venom balls in flight: vanilla snowballs that show the ice orb sprite. */
    private static final List<ThrowableItemProjectile> BOLTS = new ArrayList<>();

    static void tick() {
        Hundir.tickWorld();
        Colossus.tickWorld();
        BOLTS.removeIf(bolt -> {
            if (bolt.isRemoved()) return true;
            if (bolt.tickCount > 70) {
                bolt.discard();
                return true;
            }
            boolean venom = bolt.getPersistentData().getBooleanOr("ec_venom", false);
            send((ServerLevel) bolt.level(), venom ? VENOM_TRAIL : ParticleTypes.SNOWFLAKE, bolt.position(), 1, 0.08);
            return false;
        });
    }

    static void venomBall(EternalMob mob, String sprite, Vec3 from, Vec3 velocity) {
        shootBall(mob, sprite, "ec_venom", from, velocity);
    }

    private static void iceBolt(EternalMob mob, Vec3 from, Vec3 velocity) {
        shootBall(mob, "ice_bolt", "ec_ice", from, velocity);
    }

    private static void shootBall(EternalMob mob, String sprite, String tag, Vec3 from, Vec3 velocity) {
        ServerLevel level = (ServerLevel) mob.level();
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("snowball"));
        var entity = type.spawn(level, BlockPos.containing(from), EntitySpawnReason.TRIGGERED);
        if (!(entity instanceof ThrowableItemProjectile bolt)) return;
        var item = ForgeRegistries.ITEMS.getValue(Identifier.fromNamespaceAndPath(EternalCraft.MODID, sprite));
        bolt.setItem(new ItemStack(item));
        bolt.setOwner(mob);
        bolt.setNoGravity(true);
        bolt.setPos(from.x, from.y, from.z);
        bolt.setDeltaMovement(velocity);
        bolt.getPersistentData().putBoolean(tag, true);
        BOLTS.add(bolt);
    }

    /** True when the projectile was an ice bolt: it replaces the harmless snowball hit. */
    static boolean onImpact(ProjectileImpactEvent event) {
        if (Colossus.onImpact(event)) return true;
        var bolt = event.getProjectile();
        if (!(bolt.level() instanceof ServerLevel level)) return false;
        if (bolt.getPersistentData().getBooleanOr("ec_venom", false)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof Player player) {
                var poison = player.getEffect(MobEffects.POISON);
                if (poison == null || poison.getDuration() <= 20) {
                    int strength = level.getDifficulty() == net.minecraft.world.Difficulty.HARD ? 1 : 0;
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, strength));
                }
            }
            send(level, VENOM_TRAIL, bolt.position(), 12, 0.2);
            bolt.discard();
            return true;
        }
        if (!bolt.getPersistentData().getBooleanOr("ec_ice", false)) return false;
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof Player player
                && bolt.getOwner() instanceof EternalMob mob) {
            player.hurtServer(level, level.damageSources().mobAttack(mob), mob.kind.damage);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
            // bolts of the elementals Hundir summons also build up cold
            if (mob.summoned() && player instanceof net.minecraft.server.level.ServerPlayer cold) Hundir.chill(cold, mob, 1);
        }
        send(level, ParticleTypes.SNOWFLAKE, bolt.position(), 30, 0.35);
        level.playSound(null, bolt.blockPosition(), GLASS_BREAK, net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, 1.3F);
        bolt.discard();
        return true;
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.01);
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius) {
        int points = (int) (radius * 7);
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y + 0.2, center.z + Math.sin(a) * radius,
                1, 0, 0, 0, 0);
        }
    }

    private static boolean valid(EternalMob mob, LivingEntity target) {
        return target instanceof Player player && player.isAlive() && !player.isCreative() && mob.hasLineOfSight(player);
    }

    private static void face(EternalMob mob, LivingEntity target) {
        if (target == null) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - mob.getX()), target.getZ() - mob.getZ()));
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private static void still(EternalMob mob) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
    }

    private static Vec3 aim(Vec3 from, LivingEntity target, double speed) {
        return target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from).normalize().scale(speed);
    }

    // ---- Ice Elemental ----

    /** While the player is far it stays in the casting pose, backing away slowly and throwing a bolt every 2 s. */
    static void iceElemental(EternalMob mob, LivingEntity target) {
        ServerLevel level = (ServerLevel) mob.level();
        if (mob.anim() != Anim.ICE_CAST) {
            if (valid(mob, target) && mob.anim() == Anim.NONE && mob.tickCount >= mob.abilityReady
                    && mob.distanceTo(target) > 5.0F && mob.distanceTo(target) <= 16.0F) {
                mob.getNavigation().stop();
                mob.setAnim(Anim.ICE_CAST);
            }
            return;
        }
        int t = mob.animTicks;
        // it only stops when the player comes close (melee) or gets out of reach or sight
        if (!valid(mob, target) || mob.distanceTo(target) <= 5.0F || mob.distanceTo(target) > 16.0F) {
            mob.abilityReady = mob.tickCount + 20;
            mob.getMoveControl().strafe(0.0F, 0.0F);
            mob.setZza(0.0F);
            mob.setSpeed(0.0F);
            mob.setAnim(Anim.NONE);
            return;
        }
        face(mob, target);
        mob.getNavigation().stop();
        mob.getMoveControl().strafe(-0.35F, 0.0F);
        Vec3 ahead = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(1.1);
        Vec3 hands = mob.position().add(ahead.x, 1.4, ahead.z);
        int c = t % 40; // 1 s of charge, the throw, and a short recovery
        if (c < 20) send(level, ICE_DUST, hands, 2 + c / 3, 0.05 + c * 0.008);
        if (c == 1) mob.playSound(GLASS_PLACE, 1.5F, 0.5F);
        if (c == 20) {
            iceBolt(mob, hands, aim(hands, target, 0.6));
            mob.playSound(ModMobs.sound("ice_elemental.shoot", SoundEvents.SNOWBALL_THROW), 1.5F, 1.0F);
        }
    }

    // ---- Crypt Guardian ----

    /** Length of the arm raising, in ticks. */
    static final int CRYPT_CAST = 12;

    /** Ranged toss: the player is thrown into the air, and briefly blinded, the moment the Guardian starts. */
    static void cryptGuardian(EternalMob mob, LivingEntity target) {
        if (mob.anim() == Anim.CAST) {
            still(mob);
            face(mob, target);
            if (mob.animTicks >= CRYPT_CAST) {
                mob.abilityReady = mob.tickCount + 93;
                mob.setAnim(Anim.NONE);
            }
            return;
        }
        if (!valid(mob, target) || mob.anim() != Anim.NONE || mob.tickCount < mob.abilityReady
                || mob.distanceTo(target) > 12.0F) return;
        ServerLevel level = (ServerLevel) mob.level();
        mob.setAnim(Anim.CAST);
        face(mob, target);
        mob.playSound(ModMobs.sound("titan.smash", SoundEvents.GENERIC_EXPLODE.value()), 2.0F, 1.0F);
        send(level, ParticleTypes.CLOUD, target.position().add(0, 0.1, 0), 30, 0.4);
        var motion = target.getDeltaMovement();
        target.setDeltaMovement(motion.x, 0.75, motion.z);
        if (target instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 10, 0));
        // Speed II, counted past the time it stands still
        mob.addEffect(new MobEffectInstance(MobEffects.SPEED, CRYPT_CAST + 60, 1, false, false));
    }

    // ---- Wraith ----

    /** Glides: falls slowly, rises toward a higher target, and burns in the sun. */
    static void wraith(EternalMob mob, LivingEntity target) {
        ServerLevel level = (ServerLevel) mob.level();
        var motion = mob.getDeltaMovement();
        double y = motion.y;
        if (target != null && target.getY() > mob.getY() + 0.5 && mob.distanceTo(target) < 12.0F) y = 0.18;
        else if (mob.onGround() && mob.tickCount % 40 == 0 && mob.getRandom().nextInt(3) != 0) y = 0.3;
        else if (!mob.onGround() && y < -0.035) y = -0.035;
        // keeps drifting toward its target while in the air
        if (target != null && !mob.onGround()) {
            var push = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(0.015);
            motion = motion.add(push);
        }
        mob.setDeltaMovement(motion.x, y, motion.z);
        mob.fallDistance = 0;
        if (mob.tickCount % 20 == 0 && level.getSkyDarken() < 4 && level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                && !mob.isInWaterOrRain() && level.canSeeSky(BlockPos.containing(mob.getEyePosition()))) {
            mob.igniteForSeconds(8);
        }
    }
}
