package com.eternalcraft;

import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Health of hostile and neutral mobs: by the player's Combat Potential; bosses by the player's level. */
final class Scaling {
    /** Extra health of bosses per bonus level (1 bonus level = 2 player levels). */
    private static final double PER_LEVEL_BOSS = 0.04;
    /** Neutral mobs that do not implement NeutralMob. */
    private static final Set<String> OTHER_NEUTRAL =
        Set.of("llama", "trader_llama", "goat", "panda", "dolphin", "pufferfish");

    static void onJoin(EntityJoinLevelEvent event) {
        // the mod's mobs call apply() on their first tick
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob
                && !(mob instanceof EternalMob) && targeted(mob)) {
            apply(mob, event.getLevel());
        }
    }

    private static boolean targeted(Mob mob) {
        if (mob instanceof TamableAnimal pet && pet.isTame()) return false;
        if (mob instanceof Enemy || mob instanceof NeutralMob) return true;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return id != null && OTHER_NEUTRAL.contains(id.getPath());
    }

    /** Scales the mob once. Returns the bonus levels it has. */
    static int apply(Mob mob, Level level) {
        var data = mob.getPersistentData();
        if (data.getBooleanOr("ec_scaled", false)) return data.getIntOr("ec_bonus", 0);
        Player player = level.getNearestPlayer(mob, -1.0);
        var health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (player == null || health == null) return 0;
        int bonus = player.getPersistentData().getIntOr("ec_level", 0) / 2;
        boolean modBoss = mob instanceof EternalMob eternal && eternal.kind.isBoss();
        boolean boss = modBoss || mob.getMaxHealth() >= 200.0F;
        double factor = 1.0 + PER_LEVEL_BOSS * bonus;
        if (!boss) {
            // as in the original: a level from the Combat Potential, health x (1 + 4% per level) + level - 1
            int mobLevel = CombatPotential.mobLevel(player, mob.getRandom());
            bonus = mobLevel - 1;
            double base = mob.getMaxHealth();
            factor = mobLevel > 1 ? Math.ceil(base * (1.0 + 0.04 * mobLevel) + mobLevel - 1) / base : 1.0;
            // and hostile mobs hit harder in melee: +1 damage every 4 levels
            if (mob instanceof Enemy) data.putInt("ec_mob_damage", mobLevel / 4);
        }
        double toughness = factor;
        // mod bosses keep their health (their attacks depend on it) and take less damage instead
        if (!modBoss && factor > 1.0) {
            double before = mob.getMaxHealth();
            health.addPermanentModifier(new AttributeModifier(
                Identifier.fromNamespaceAndPath(EternalCraft.MODID, "level_health"),
                factor - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            mob.setHealth(mob.getMaxHealth());
            // the game caps health at 1024: what does not fit becomes damage reduction
            toughness = factor * before / mob.getMaxHealth();
        }
        data.putBoolean("ec_scaled", true);
        data.putInt("ec_bonus", bonus);
        data.putDouble("ec_toughness", Math.max(1.0, toughness));
        return bonus;
    }

    static float toughness(Mob mob) {
        // Infernos takes full damage, whatever the player's level (also the ones already saved)
        if (mob instanceof EternalMob eternal && eternal.kind == MobKind.INFERNOS) return 1.0F;
        return (float) mob.getPersistentData().getDoubleOr("ec_toughness", 1.0);
    }

    static void onHurt(LivingHurtEvent event) {
        // melee only: the mob is both the cause and what touched the victim
        if (event.getSource().getDirectEntity() instanceof Mob attacker && event.getSource().getEntity() == attacker
                && event.getAmount() > 0.0F) {
            event.setAmount(event.getAmount() + attacker.getPersistentData().getIntOr("ec_mob_damage", 0));
        }
        if (event.getEntity() instanceof Mob mob
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float toughness = toughness(mob);
            if (toughness > 1.0F) event.setAmount(event.getAmount() / toughness);
        }
    }
}
