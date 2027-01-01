package com.eternalcraft;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Colossus fight, translated from the original EntityColossus, EntityBoulder, EntityRupture and
 * EntityMissile (server side). Numbers (ticks, damage, areas) are the original ones.
 */
final class Colossus {
    static final int RISE_TICKS = 50;

    private static final ParticleOptions STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
    private static final ParticleOptions SAND = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
    private static final SoundEvent GHAST_SHOOT =
        SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("entity.ghast.shoot"));

    /** An eruption: 55 ticks of warning on the ground, then a column that rises until tick 90. */
    private static final class Rupture {
        EternalMob boss;
        Vec3 base;
        int age;
        boolean launched;
    }

    /** A clump of sand of the Sand Throw. */
    private static final class Sand {
        EternalMob boss;
        Vec3 from, way;
        int age;
    }

    /** A falling rock; the snowball only shows it. */
    private static final class Boulder {
        EternalMob boss;
        ThrowableItemProjectile ball;
        Vec3 from;
        int age;
        boolean spawns;
    }

    private static final List<Rupture> RUPTURES = new ArrayList<>();
    private static final List<Sand> SANDS = new ArrayList<>();
    private static final List<Boulder> BOULDERS = new ArrayList<>();

    // ---- the boss ----

    static void tick(EternalMob boss, LivingEntity target) {
        ServerLevel level = (ServerLevel) boss.level();
        var data = boss.getPersistentData();
        int anim = boss.anim(), t = boss.animTicks;
        if (anim == Anim.RISE) {
            still(boss);
            if (t % 3 == 0) send(level, STONE, boss.position().add(0, 0.3, 0), 40, 1.0);
            if (t % 3 == 0) send(level, ParticleTypes.POOF, boss.position().add(0, 1.5, 0), 10, 0.8);
            if (t >= RISE_TICKS) {
                boss.playSound(ModMobs.sound("colossus.hurt", SoundEvents.WITHER_SPAWN), 3.0F, 0.6F);
                boss.setAnim(Anim.NONE);
            }
            return;
        }
        if (!data.getBooleanOr("ec_homed", false)) {
            data.putBoolean("ec_homed", true);
            data.putDouble("ec_hx", boss.getX());
            data.putDouble("ec_hz", boss.getZ());
        }
        double hx = data.getDoubleOr("ec_hx", boss.getX()), hz = data.getDoubleOr("ec_hz", boss.getZ());
        boolean casting = anim == Anim.ROCKFALL || anim == Anim.SAND || anim == Anim.AVALANCHE || anim == Anim.ERUPT;

        // no fight: too far from him (25) or from his place (18)
        boolean fighting = target instanceof Player player && player.isAlive() && !player.isCreative()
            && !player.isSpectator() && boss.distanceTo(player) <= 25.0F
            && Math.hypot(player.getX() - hx, player.getZ() - hz) <= 18.0;
        if (!fighting) {
            if (casting) boss.setAnim(Anim.NONE);
            if (target != null) boss.setTarget(null);
            if (target != null || data.getBooleanOr("ec_returning", false)) {
                data.putBoolean("ec_returning", Math.hypot(hx - boss.getX(), hz - boss.getZ()) > 0.5);
                goHome(boss, hx, hz);
            }
            // heals 1% of his health every tick while nobody fights him
            if (boss.getHealth() < boss.getMaxHealth()) boss.heal(boss.getMaxHealth() / 100.0F);
            return;
        }

        if (boss.tickCount % 10 == 0) calm(boss, (ServerLevel) boss.level(), boss.getBoundingBox().inflate(30.0));

        var random = boss.getRandom();
        if (casting) {
            still(boss);
            face(boss, target);
            if (anim == Anim.ROCKFALL) {
                if (t % 5 == 0) rupture(boss);
                if (t % 10 == 0) boulder(boss, true);
            } else if (anim == Anim.SAND) {
                if (t > 10) sand(boss, target);
            } else if (anim == Anim.AVALANCHE) {
                if (t % 4 == 0) boulder(boss, false);
            } else if (t % 2 == 0) {
                rupture(boss);
            }
            if (anim == Anim.AVALANCHE || anim == Anim.ERUPT) {
                repel(boss, target);
                goHome(boss, hx, hz);
            }
            if (t > (anim == Anim.SAND ? 76 : 110)) boss.setAnim(Anim.NONE);
        } else {
            // 50 ticks between spells; each of the four is used once before any repeats
            int cooldown = data.getIntOr("ec_cool", 0);
            if (cooldown > 0) {
                data.putInt("ec_cool", cooldown - 1);
            } else if (boss.distanceTo(target) < 15.0F && random.nextInt(50) == 0 && boss.hasLineOfSight(target)) {
                int used = data.getIntOr("ec_used", 0), previous = data.getIntOr("ec_prev", -1);
                if (used == 15) used = 0;
                List<Integer> open = new ArrayList<>();
                for (int i = 0; i < 4; i++) if ((used & 1 << i) == 0 && i != previous) open.add(i);
                if (open.isEmpty()) {
                    used = 0;
                    for (int i = 0; i < 4; i++) if (i != previous) open.add(i);
                }
                int spell = open.get(random.nextInt(open.size()));
                data.putInt("ec_used", used | 1 << spell);
                data.putInt("ec_prev", spell);
                data.putInt("ec_cool", 50);
                boss.setAnim(new int[]{Anim.ROCKFALL, Anim.SAND, Anim.AVALANCHE, Anim.ERUPT}[spell]);
            }
        }
        // during the whole fight: a rock every 6 s and loose eruptions
        if (boss.tickCount % 120 == 0) boulder(boss, true);
        if (random.nextInt(50) == 0) rupture(boss);
    }

    private static void still(EternalMob boss) {
        boss.getNavigation().stop();
        boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
    }

    private static void face(EternalMob boss, LivingEntity target) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - boss.getX()), target.getZ() - boss.getZ()));
        boss.setYRot(yaw);
        boss.yBodyRot = yaw;
        boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private static void goHome(EternalMob boss, double x, double z) {
        double dx = x - boss.getX(), dz = z - boss.getZ(), far = Math.hypot(dx, dz);
        if (far <= 0.5) return;
        boss.getNavigation().stop();
        boss.setDeltaMovement(dx / far * 0.25, boss.getDeltaMovement().y, dz / far * 0.25);
    }

    private static void repel(EternalMob boss, LivingEntity target) {
        double dx = target.getX() - boss.getX(), dz = target.getZ() - boss.getZ();
        if (boss.distanceTo(target) >= 4.0F || !(target instanceof ServerPlayer player)) return;
        var motion = player.getDeltaMovement();
        push(player, new Vec3(motion.x * 2 + dx / 4 * 0.7, motion.y, motion.z * 2 + dz / 4 * 0.7));
    }

    private static void push(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    /** A random spot of the arena around him: up to 11 blocks in x and 12 in z. */
    private static Vec3 spot(EternalMob boss) {
        var random = boss.getRandom();
        double x = random.nextInt(12) - random.nextInt(12), z = random.nextInt(13) - random.nextInt(13);
        if (x == 0) x = random.nextBoolean() ? 0.5 : -0.5;
        if (z == 0) z = random.nextBoolean() ? 0.5 : -0.5;
        return boss.position().add(x, 0, z);
    }

    // ---- attacks ----

    private static void rupture(EternalMob boss) {
        Vec3 base = floorSpot(boss);
        if (base == null) return;
        Rupture rupture = new Rupture();
        rupture.boss = boss;
        rupture.base = base;
        RUPTURES.add(rupture);
        // one sound for every few eruptions, so a barrage does not turn into noise
        if (RUPTURES.size() % 4 == 1) {
            boss.level().playSound(null, BlockPos.containing(base),
                ModMobs.sound("colossus.rupture", SoundEvents.FIRE_EXTINGUISH), SoundSource.HOSTILE, 1.0F, 1.2F);
        }
    }

    /** A free spot on the floor, away from the other eruptions. Null if none of the tries fits. */
    private static Vec3 floorSpot(EternalMob boss) {
        Level level = boss.level();
        next:
        for (int attempt = 0; attempt < 6; attempt++) {
            Vec3 at = spot(boss);
            for (Rupture other : RUPTURES) {
                if (other.boss == boss && other.base.distanceToSqr(at) < 2.25) continue next;
            }
            // one block up or down, never inside a wall
            for (int dy : new int[]{0, -1, 1}) {
                BlockPos pos = BlockPos.containing(at.x, at.y + dy + 0.1, at.z);
                if (!solid(level, pos) && solid(level, pos.below())) return new Vec3(at.x, pos.getY(), at.z);
            }
        }
        return null;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void sand(EternalMob boss, LivingEntity target) {
        var random = boss.getRandom();
        double spread = Math.sqrt(boss.distanceTo(target)) * 0.5;
        Sand sand = new Sand();
        sand.boss = boss;
        sand.from = boss.position().add(0, boss.getBbHeight() / 2 + 0.5, 0);
        sand.way = new Vec3(target.getX() - boss.getX() + random.nextGaussian() * spread,
            target.getY() + target.getBbHeight() / 2 - (boss.getY() + boss.getBbHeight() / 2),
            target.getZ() - boss.getZ() + random.nextGaussian() * spread).normalize();
        SANDS.add(sand);
        if (boss.animTicks % 8 == 0) boss.playSound(SoundEvents.SNOWBALL_THROW, 2.0F, 0.5F);
    }

    private static void boulder(EternalMob boss, boolean spawns) {
        ServerLevel level = (ServerLevel) boss.level();
        Vec3 from = spot(boss).add(0, boss.getBbHeight() / 2 + 7, 0);
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("snowball"));
        var entity = type.spawn(level, BlockPos.containing(from), EntitySpawnReason.TRIGGERED);
        if (!(entity instanceof ThrowableItemProjectile ball)) return;
        ball.setItem(new ItemStack(ForgeRegistries.ITEMS.getValue(Identifier.withDefaultNamespace("fire_charge"))));
        ball.setOwner(boss);
        ball.setNoGravity(true);
        ball.setPos(from.x, from.y, from.z);
        ball.getPersistentData().putBoolean("ec_boulder", true);
        Boulder boulder = new Boulder();
        boulder.boss = boss;
        boulder.ball = ball;
        boulder.from = from;
        boulder.spawns = spawns;
        aim(boulder);
        BOULDERS.add(boulder);
    }

    /** Falls starting at 0.35 a tick, gaining 0.1 a tick with 0.95 drag. */
    private static void aim(Boulder boulder) {
        int age = boulder.age + 1;
        double y = boulder.from.y - (1.9 * age - 31.0 * (1 - Math.pow(0.95, age)));
        boulder.ball.setDeltaMovement(new Vec3(boulder.from.x, y, boulder.from.z).subtract(boulder.ball.position()));
        boulder.ball.syncVelocity = true;
    }

    /** True when the projectile was a rock of the Colossus. */
    static boolean onImpact(ProjectileImpactEvent event) {
        var ball = event.getProjectile();
        if (!(ball.level() instanceof ServerLevel level) || !ball.getPersistentData().getBooleanOr("ec_boulder", false)) return false;
        Boulder boulder = null;
        for (Boulder b : BOULDERS) if (b.ball == ball) boulder = b;
        var hit = event.getRayTraceResult() instanceof EntityHitResult result ? result.getEntity() : null;
        if (boulder != null && hit == boulder.boss) { // the rocks fall through him
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return true;
        }
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        if (boulder != null) {
            BOULDERS.remove(boulder);
            if (hit instanceof LivingEntity living && !isAdd(living)) {
                living.hurtServer(level, level.damageSources().mobAttack(boulder.boss), 4.0F);
            }
            explode(boulder, level, ball.position());
        }
        ball.discard();
        return true;
    }

    /** A small blast that breaks no blocks; most rocks release a silverfish (20 health). */
    private static void explode(Boulder boulder, ServerLevel level, Vec3 at) {
        level.explode(boulder.boss, at.x, at.y, at.z, 1.3F, Level.ExplosionInteraction.NONE);
        send(level, STONE, at, 30, 0.35);
        calm(boulder.boss, level, new AABB(at, at).inflate(6.0));
        if (!boulder.spawns) return;
        var type = ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("silverfish"));
        var fish = type.spawn(level, BlockPos.containing(at.add(0, 0.5, 0)), EntitySpawnReason.MOB_SUMMONED);
        if (fish instanceof LivingEntity living) {
            living.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
            living.setHealth(20.0F);
            living.getPersistentData().putBoolean("ec_colossus_add", true);
        }
    }

    private static boolean isAdd(LivingEntity entity) {
        return entity.getPersistentData().getBooleanOr("ec_colossus_add", false);
    }

    /** His silverfish forget any damage that came from him and never keep him as a target. */
    private static void calm(EternalMob boss, ServerLevel level, AABB area) {
        for (Mob fish : level.getEntitiesOfClass(Mob.class, area, Colossus::isAdd)) {
            if (fish.getLastHurtByMob() == boss) fish.setLastHurtByMob(null);
            if (fish.getTarget() == boss) fish.setTarget(null);
        }
    }

    /** His silverfish die with him. */
    static void cleanup(EternalMob boss, ServerLevel level) {
        for (LivingEntity fish : level.getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(30.0),
                e -> e.getPersistentData().getBooleanOr("ec_colossus_add", false))) {
            fish.discard();
        }
    }

    // ---- every server tick ----

    static void tickWorld() {
        for (int i = BOULDERS.size() - 1; i >= 0; i--) {
            if (i >= BOULDERS.size()) continue; // an impact removed some
            Boulder boulder = BOULDERS.get(i);
            if (boulder.ball.isRemoved() || !boulder.boss.isAlive() || ++boulder.age > 60) {
                boulder.ball.discard();
                BOULDERS.remove(boulder);
                continue;
            }
            send((ServerLevel) boulder.ball.level(), STONE, boulder.ball.position(), 8, 0.25);
            aim(boulder);
        }
        RUPTURES.removeIf(Colossus::update);
        SANDS.removeIf(Colossus::update);
    }

    /** True when it is gone. */
    private static boolean update(Rupture rupture) {
        if (!rupture.boss.isAlive() || ++rupture.age > 90) return true;
        ServerLevel level = (ServerLevel) rupture.boss.level();
        if (rupture.age < 55) {
            // warning on the floor, stronger right before the blast
            if (rupture.age % 5 == 1) send(level, ParticleTypes.SNOWFLAKE, rupture.base.add(0, 0.2, 0), 5, 0.2);
            if (rupture.age >= 45 && rupture.age % 3 == 0) send(level, STONE, rupture.base.add(0, 0.1, 0), 4, 0.3);
            return false;
        }
        if (rupture.age == 55 && rupture.boss.getRandom().nextInt(3) == 0) {
            level.playSound(null, BlockPos.containing(rupture.base), GHAST_SHOOT, SoundSource.HOSTILE, 0.8F, 1.1F);
        }
        Vec3 tip = rupture.base.add(0, (rupture.age - 55) * 0.85, 0);
        if (solid(level, BlockPos.containing(tip))) return true; // the ceiling stops it
        if (rupture.age % 2 == 1) {
            send(level, ParticleTypes.POOF, tip, 5, 0.2);
            send(level, STONE, tip, 5, 0.25);
        }
        if (rupture.launched) return false;
        AABB column = new AABB(tip.x - 0.6, tip.y - 0.85, tip.z - 0.6, tip.x + 0.6, tip.y + 0.6, tip.z + 0.6);
        for (Player player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !player.getBoundingBox().intersects(column)) continue;
            // it throws every player close to the column into the air, once
            rupture.launched = true;
            for (ServerPlayer near : level.players()) {
                if (near.isSpectator() || near.isCreative()
                        || Math.abs(near.getX() - tip.x) > 4.6 || Math.abs(near.getZ() - tip.z) > 4.6
                        || Math.abs(near.getY() - tip.y) > 3.0) continue;
                var motion = near.getDeltaMovement();
                push(near, new Vec3(motion.x, 1.5, motion.z));
            }
            break;
        }
        return false;
    }

    /** True when it is gone. Same movement as the original fireball: starts still and speeds up. */
    private static boolean update(Sand sand) {
        if (!sand.boss.isAlive() || ++sand.age > 50) return true;
        ServerLevel level = (ServerLevel) sand.boss.level();
        double keep = 0.855, top = 0.1 * keep / (1 - keep);
        Vec3 pos = sand.from.add(sand.way.scale(top * (sand.age - (1 - Math.pow(keep, sand.age)) / (1 - keep))));
        BlockPos block = BlockPos.containing(pos);
        if (!level.getBlockState(block).getCollisionShape(level, block).isEmpty()) return true;
        send(level, SAND, pos, 4, 0.1);
        for (Player player : level.players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()
                    || !player.getBoundingBox().inflate(0.3).contains(pos)) continue;
            for (Player near : level.players()) {
                if (near.isCreative() || near.isSpectator() || Math.abs(near.getX() - pos.x) > 4.5
                        || Math.abs(near.getY() - pos.y) > 3.0 || Math.abs(near.getZ() - pos.z) > 4.5) continue;
                near.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
            }
            player.hurtServer(level, level.damageSources().mobAttack(sand.boss), 2.0F);
            return true;
        }
        return false;
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.01);
    }
}
