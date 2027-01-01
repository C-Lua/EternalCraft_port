package com.eternalcraft;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Remembers which mob each player is fighting, for the health bar at the top of the screen. */
final class Combat {
    private static final int DURATION = 200;
    private record Fight(int mobId, long until) { }
    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

    static void onHurt(LivingHurtEvent event) {
        var attacker = event.getSource().getEntity();
        if (attacker instanceof ServerPlayer player && event.getEntity() instanceof Mob mob) {
            engage(player, mob);
        } else if (event.getEntity() instanceof ServerPlayer player && attacker instanceof Mob mob) {
            engage(player, mob);
        }
    }

    static void engage(ServerPlayer player, Mob mob) {
        int before = target(player);
        FIGHTS.put(player.getUUID(), new Fight(mob.getId(), player.level().getGameTime() + DURATION));
        if (before != mob.getId()) Progression.sync(player);
    }

    /** Entity id of the mob being fought, or -1. */
    static int target(ServerPlayer player) {
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight == null || player.level().getGameTime() > fight.until()) return -1;
        var entity = player.level().getEntity(fight.mobId());
        if (!(entity instanceof Mob mob) || !mob.isAlive() || mob.distanceTo(player) > 32.0F) return -1;
        return fight.mobId();
    }
}
