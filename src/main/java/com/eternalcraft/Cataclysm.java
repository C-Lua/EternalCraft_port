package com.eternalcraft;

import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** The Cataclysm crossbow and its exploding Infernal Arrow. */
final class Cataclysm {
    static void register() {
        EternalCraft.ALL.add(EternalCraft.ITEMS.register("inferno_bow", () -> new Crossbow(new Item.Properties()
            .setId(EternalCraft.ITEMS.key("inferno_bow")).stacksTo(1).durability(1200)
            .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).enchantable(14))));
        EternalCraft.ALL.add(EternalCraft.ITEMS.register("infernal_arrow", () -> new ArrowItem(
            new Item.Properties().setId(EternalCraft.ITEMS.key("infernal_arrow")))));
    }

    private static final class Crossbow extends CrossbowItem {
        Crossbow(Item.Properties properties) {
            super(properties);
        }

        private static Predicate<ItemStack> infernal() {
            return stack -> Extras.idOf(stack).equals("infernal_arrow");
        }

        @Override
        public Predicate<ItemStack> getSupportedHeldProjectiles() {
            return infernal().or(super.getSupportedHeldProjectiles());
        }

        @Override
        public Predicate<ItemStack> getAllSupportedProjectiles() {
            return infernal().or(super.getAllSupportedProjectiles());
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (Extras.locked(player, player.getItemInHand(hand))) return InteractionResult.FAIL;
            return super.use(level, player, hand);
        }

        @Override
        protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon,
                                              ItemStack projectile, boolean crit) {
            // the Infernal Arrow is its own arrow, which explodes where it hits
            if (infernal().test(projectile)) {
                var arrow = new ExplosiveArrow(level, shooter, projectile.copyWithCount(1), weapon);
                arrow.setCritArrow(crit);
                arrow.igniteForSeconds(100.0F);
                return arrow;
            }
            Projectile shot = super.createProjectile(level, shooter, weapon, projectile, crit);
            if (shot instanceof AbstractArrow arrow) arrow.igniteForSeconds(100.0F);
            return shot;
        }
    }

    private static final class ExplosiveArrow extends Arrow {
        private boolean exploded;

        ExplosiveArrow(Level level, LivingEntity owner, ItemStack ammo, ItemStack weapon) {
            super(level, owner, ammo, weapon);
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            Vec3 spot = hit.getEntity().position().add(0, hit.getEntity().getBbHeight() * 0.5, 0);
            super.onHitEntity(hit);
            explode(spot);
        }

        @Override
        protected void onHitBlock(BlockHitResult hit) {
            super.onHitBlock(hit);
            explode(hit.getLocation());
        }

        private void explode(Vec3 spot) {
            if (exploded || !(level() instanceof ServerLevel level)) return;
            exploded = true;
            // the shooter is the source, so the blast never hurts them or breaks blocks
            var source = getOwner() != null ? getOwner() : this;
            level.explode(source, spot.x, spot.y, spot.z, 2.8F, Level.ExplosionInteraction.NONE);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, spot.x, spot.y, spot.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.FLAME, spot.x, spot.y, spot.z, 60, 0.3, 0.3, 0.3, 0.18);
            level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y, spot.z, 14, 0.6, 0.3, 0.6, 0);
            discard();
        }
    }
}
