package com.eternalcraft;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Boss armor, special weapons, set bonuses, level requirements and spells. */
final class Extras {
    static final Map<String, Integer> LEVELS = Map.ofEntries(Map.entry("assassin_boots", 5), Map.entry("assassin_chestplate", 5), Map.entry("assassin_helmet", 5), Map.entry("assassin_leggings", 5), Map.entry("bone_crusher", 26), Map.entry("colossus_boots", 25), Map.entry("colossus_chestplate", 25), Map.entry("colossus_helmet", 25), Map.entry("colossus_leggings", 25), Map.entry("colossus_sword", 25), Map.entry("crypt_boots", 16), Map.entry("crypt_helmet", 16), Map.entry("crypt_sword", 16), Map.entry("eternium_sword", 30), Map.entry("fatality", 17), Map.entry("force_boots", 20), Map.entry("force_chestplate", 20), Map.entry("force_helmet", 20), Map.entry("force_leggings", 20), Map.entry("force_sword", 20), Map.entry("frenetic_sword", 15), Map.entry("inferno_boots", 35), Map.entry("inferno_chestplate", 35), Map.entry("inferno_helmet", 35), Map.entry("inferno_leggings", 35), Map.entry("inferno_sword", 35), Map.entry("juggernaut_chestplate", 17), Map.entry("living_plate", 18), Map.entry("regeneration_plate", 6), Map.entry("juggernaut_leggings", 15), Map.entry("nightmare_boots", 30), Map.entry("nightmare_chestplate", 30), Map.entry("nightmare_helmet", 30), Map.entry("nightmare_leggings", 30), Map.entry("nightmare_sword", 30), Map.entry("permafrost_boots", 40), Map.entry("permafrost_chestplate", 40), Map.entry("permafrost_helmet", 40), Map.entry("permafrost_leggings", 40), Map.entry("permafrost_sword", 40), Map.entry("war_hammer", 8), Map.entry("plague_sword", 7));

    static void register() {
        ArmorMaterial assassin = Gear.armor("assassin", 15, 1, 3, 2, 1, 15);
        armor("assassin_helmet", assassin, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 1, 2, 0, 0);
        armor("assassin_chestplate", assassin, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 3, 4, -2, 0);
        armor("assassin_leggings", assassin, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 2, 3, 0, 0);
        armor("assassin_boots", assassin, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 1, 1, 0, 0);
        ArmorMaterial force = Gear.armor("force", 43, 3, 7, 5, 3, 10);
        armor("force_helmet", force, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 3, 3, 4, 4);
        armor("force_chestplate", force, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 7, 5, 6, 7);
        armor("force_leggings", force, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 5, 4, 5, 5);
        armor("force_boots", force, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 3, 2, 3, 2);
        ArmorMaterial nightmare = Gear.armor("nightmare", 45, 3, 6, 5, 2, 9);
        armor("nightmare_helmet", nightmare, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 3, 7, 3, 2);
        armor("nightmare_chestplate", nightmare, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 6, 11, 6, 5);
        armor("nightmare_leggings", nightmare, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 5, 9, 4, 3);
        armor("nightmare_boots", nightmare, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 2, 6, 2, 1);
        ArmorMaterial colossus = Gear.armor("colossus", 80, 3, 8, 6, 3, 9);
        armor("colossus_helmet", colossus, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 3, 2, 6, 3);
        armor("colossus_chestplate", colossus, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 8, 3, 8, 6);
        armor("colossus_leggings", colossus, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 6, 2, 7, 4);
        armor("colossus_boots", colossus, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 3, 1, 5, 2);
        ArmorMaterial juggernaut = Gear.armor("juggernaut", 38, 3, 8, 6, 3, 10);
        armor("juggernaut_chestplate", juggernaut, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 8, 3, 6, 1);
        armor("juggernaut_leggings", juggernaut, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 6, 2, 4, 2);
        ArmorMaterial crypt = Gear.armor("crypt", 27, 2, 6, 5, 2, 9);
        armor("crypt_helmet", crypt, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 2, 4, 1, 3);
        armor("crypt_boots", crypt, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 2, 3, 0, 2);
        ArmorMaterial inferno = Gear.armor("inferno", 80, 3, 8, 6, 3, 9);
        armor("inferno_helmet", inferno, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 3, 10, 6, 3);
        armor("inferno_chestplate", inferno, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 8, 14, 10, 5);
        armor("inferno_leggings", inferno, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 6, 12, 8, 3);
        armor("inferno_boots", inferno, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 3, 9, 5, 1);
        ArmorMaterial permafrost = Gear.armor("permafrost", 80, 3, 8, 6, 3, 9);
        armor("permafrost_helmet", permafrost, ArmorType.HELMET, EquipmentSlotGroup.HEAD, 3, 10, 11, 5);
        armor("permafrost_chestplate", permafrost, ArmorType.CHESTPLATE, EquipmentSlotGroup.CHEST, 8, 13, 15, 8);
        armor("permafrost_leggings", permafrost, ArmorType.LEGGINGS, EquipmentSlotGroup.LEGS, 6, 11, 13, 7);
        armor("permafrost_boots", permafrost, ArmorType.BOOTS, EquipmentSlotGroup.FEET, 3, 8, 10, 3);
        weapon("frenetic_sword", 6);
        weapon("plague_sword", 8);
        weapon("occult_sword", 8);
        weapon("death", 4);
        weapon("bone_crusher", 26);
        weapon("eternium_sword", 30);
        weapon("life_reaper", 12);
        weapon("war_hammer", 14);
        weapon("crypt_sword", 13);
        weapon("emerald_sword", 11);
        weapon("void_sword", 20);
        arenaSpawner("titan_spawner", MobKind.TITAN, "boss_spawner");
        spawner("nightmare_spawner", MobKind.NIGHTMARE);
        rechargeStone("colossus_spawner");
        arenaSpawner("infernos_spawner", MobKind.INFERNOS, "infernal_stone");
    }

    private static void add(String name, java.util.function.Supplier<Item> item) {
        EternalCraft.ALL.add(EternalCraft.ITEMS.register(name, item));
    }

    private static Item.Properties props(String name) {
        return new Item.Properties().setId(EternalCraft.ITEMS.key(name));
    }

    private static void armor(String name, ArmorMaterial material, ArmorType type, EquipmentSlotGroup slot,
                              int defense, int damage, int health, int mining) {
        add(name, () -> new Item(props(name).humanoidArmor(material, type)
            .attributes(Gear.stats(name, slot, defense, damage, health, mining))));
    }

    private static void spawner(String name, MobKind kind) {
        add(name, () -> new Item(props(name).stacksTo(1)) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                if (level instanceof ServerLevel server) {
                    var pos = player.blockPosition().relative(player.getDirection(), 6);
                    ModMobs.TYPES.get(kind).get().spawn(server, pos, EntitySpawnReason.TRIGGERED);
                    player.getItemInHand(hand).shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    /** Turns a spent Ancient Stone back into the powered one. */
    private static void rechargeStone(String name) {
        add(name, () -> new Item(props(name).stacksTo(1)) {
            @Override
            public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                Level level = context.getLevel();
                var pos = context.getClickedPos();
                var id = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
                if (id == null || !id.getNamespace().equals(EternalCraft.MODID) || !id.getPath().equals("ancient_stone")) {
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide()) {
                    var powered = ForgeRegistries.BLOCKS.getValue(EternalCraft.BLOCKS.key("powered_ancient_stone").identifier());
                    level.setBlockAndUpdate(pos, powered.defaultBlockState());
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.7F);
                    context.getItemInHand().shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    /** Summons the boss above its spawner block; does nothing anywhere else. */
    private static void arenaSpawner(String name, MobKind kind, String block) {
        add(name, () -> new Item(props(name).stacksTo(1)) {
            @Override
            public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                Level level = context.getLevel();
                var pos = context.getClickedPos();
                var id = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
                if (id == null || !id.getNamespace().equals(EternalCraft.MODID) || !id.getPath().equals(block)) {
                    return InteractionResult.PASS;
                }
                if (level instanceof ServerLevel server
                        && ModMobs.TYPES.get(kind).get().spawn(server, pos.above(), EntitySpawnReason.TRIGGERED) != null) {
                    context.getItemInHand().shrink(1);
                    if (kind == MobKind.INFERNOS && context.getPlayer() instanceof ServerPlayer summoner) {
                        server.playSound(null, pos, net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE,
                            net.minecraft.sounds.SoundSource.HOSTILE, 9.0F, 0.5F);
                        Net.sendEmber(summoner);
                    }
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    private static void weapon(String name, int damage) {
        add(name, () -> new Item(EternalCraft.swordProps(name, damage)) {
            @Override
            public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
                super.hurtEnemy(stack, target, attacker);
                if (name.equals("plague_sword")) target.addEffect(new MobEffectInstance(MobEffects.POISON, 300, 1));
            }

            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                // the Bone Crusher only works on a block (useOn below)
                return name.equals("bone_crusher") ? InteractionResult.PASS : useWeapon(name, level, player, hand);
            }

            @Override
            public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
                if (!name.equals("bone_crusher") || context.getPlayer() == null) return InteractionResult.PASS;
                return useWeapon(name, context.getLevel(), context.getPlayer(), context.getHand());
            }
        });
    }

    static InteractionResult useWeapon(String name, Level world, Player player, InteractionHand hand) {
        if (!List.of("death", "bone_crusher", "eternium_sword", "life_reaper").contains(name)) return InteractionResult.PASS;
        if (!(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        if (locked(player, stack) || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        switch (name) {
            case "bone_crusher" -> {
                boolean seismic = Arcane.rune(player, "bone_crusher");
                quake(level, player, seismic ? 9.0 : 6.0, seismic ? 1.3 : 1.0);
            }
            case "eternium_sword" -> {
                // the original: a bolt on the targeted block face, up to 650 blocks away;
                // capped at the view distance so that aiming far does not load new chunks
                double reach = Math.min(650.0, level.getServer().getPlayerList().getViewDistance() * 16.0);
                if (!(player.pick(reach, 0.0F, false) instanceof net.minecraft.world.phys.BlockHitResult hit)
                        || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    return InteractionResult.FAIL;
                }
                var spot = hit.getBlockPos().relative(hit.getDirection());
                ForgeRegistries.ENTITY_TYPES.getValue(Identifier.withDefaultNamespace("lightning_bolt"))
                    .spawn(level, spot, EntitySpawnReason.TRIGGERED);
                // with the rune it also explodes: breaks blocks (about 30% drop) and sets fire
                if (Arcane.rune(player, "eternium_sword")) {
                    level.explode(null, spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 3.8F, true,
                        Level.ExplosionInteraction.BLOCK);
                }
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            case "death" -> endOfLife(level, player);
            default -> {
                if (player.getHealth() <= 4.0F) return InteractionResult.FAIL;
                player.setHealth(player.getHealth() - 4.0F);
                stack.setDamageValue(0);
            }
        }
        if (!name.equals("death") && !Arcane.has(player, "infinite_necklace")) player.getCooldowns().addCooldown(stack, name.equals("bone_crusher") ? 134 : 100);
        return InteractionResult.SUCCESS;
    }

    /**
     * Death, "End of life", as in the original: every mob within 200 blocks is gone at once, bosses included,
     * with no drops. The Ender Dragon is spared, or the End would be left without its exit.
     */
    private static void endOfLife(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(), ModMobs.sound("death.end_of_life", net.minecraft.sounds.SoundEvents.WITHER_SPAWN),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        if (player instanceof ServerPlayer server) Net.sendFlashColor(server, 27, 0x66330000);
        for (var mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(200.0),
                m -> !(m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon))) {
            mob.discard();
        }
    }

    /** Right-click abilities of the swords registered in EternalCraft.weapon. */
    static InteractionResult useBossWeapon(String name, Level world, Player player, InteractionHand hand) {
        if (!List.of("force_sword", "nightmare_sword", "inferno_sword").contains(name)) {
            return InteractionResult.PASS;
        }
        if (!(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        if (locked(player, stack) || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        var source = level.damageSources().playerAttack(player);
        switch (name) {
            case "force_sword" -> shockwave(level, player, Arcane.rune(player, "force_sword") ? 9.0 : 6.0, 4.0F);
            case "nightmare_sword" -> {
                for (var mob : nearby(level, player, 4.0)) {
                    if (mob.hurtServer(level, source, 20.0F)) player.heal(4.0F);
                }
            }
            default -> {
                boolean safe = Arcane.rune(player, "inferno");
                if (!safe && player.getHealth() <= 7.0F) return InteractionResult.FAIL;
                for (var mob : nearby(level, player, 4.0)) {
                    if (mob.isOnFire() && !(mob instanceof EternalMob e && e.kind.isBoss())) {
                        mob.hurtServer(level, source, 1000.0F);
                        if (!safe) player.setHealth(player.getHealth() - 7.0F);
                        break;
                    }
                }
            }
        }
        if (!Arcane.has(player, "infinite_necklace")) player.getCooldowns().addCooldown(stack, 100);
        return InteractionResult.SUCCESS;
    }

    /** Temporary ice made by the freezing ray: position and the game time at which it melts. */
    private record Ice(ServerLevel level, net.minecraft.core.BlockPos pos, long until) { }
    private static final java.util.List<Ice> ICE = new java.util.ArrayList<>();

    /** Longest continuous use of the beam: 5 s. */
    private static final int BEAM_STAMINA = 100;

    /** Every tick: the beam stamina refills after 1 s of rest and its bar is kept up to date. */
    static void beamStamina(ServerPlayer player) {
        var data = player.getPersistentData();
        int used = data.getIntOr("ec_beam_used", 0);
        boolean holding = idOf(player.getMainHandItem()).equals("permafrost_sword")
            || idOf(player.getOffhandItem()).equals("permafrost_sword");
        int since = player.tickCount - data.getIntOr("ec_beam_at", 0);
        if (used > 0 && (since > 20 || since < 0)) {
            data.putInt("ec_beam_used", --used);
            // once emptied, it needs a quarter back before working again
            if (used <= BEAM_STAMINA * 3 / 4) data.putBoolean("ec_beam_empty", false);
        }
        // the bar stays on screen while the sword is held; it is only sent when it changes
        int shown = holding ? BEAM_STAMINA - used : -1;
        if (shown != data.getIntOr("ec_beam_shown", -1) || holding && player.tickCount % 20 == 0) {
            data.putInt("ec_beam_shown", shown);
            Net.sendStamina(player, -1, Math.max(0, shown), holding ? BEAM_STAMINA : 0);
        }
    }

    /** Permafrost Sword: the beam lasts while right click is held, as long as there is stamina. */
    static Item freezingSword(Item.Properties props) {
        return new Item(props) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                if (locked(player, player.getItemInHand(hand))
                        || player.getPersistentData().getBooleanOr("ec_beam_empty", false)) return InteractionResult.FAIL;
                player.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }

            @Override
            public int getUseDuration(ItemStack stack, LivingEntity user) {
                return 72000;
            }

            @Override
            public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
                return net.minecraft.world.item.ItemUseAnimation.NONE;
            }

            @Override
            public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
                if (!(level instanceof ServerLevel server) || !(user instanceof Player player)) return;
                var data = player.getPersistentData();
                int used = data.getIntOr("ec_beam_used", 0);
                if (used >= BEAM_STAMINA || data.getBooleanOr("ec_beam_empty", false)) {
                    data.putBoolean("ec_beam_empty", true);
                    player.stopUsingItem();
                    return;
                }
                data.putInt("ec_beam_used", used + 1);
                data.putInt("ec_beam_at", player.tickCount);
                if (remaining % 2 != 0) return;
                freezingRay(server, player, Arcane.rune(player, "permafrost_sword") ? 10.0F : 6.0F);
                if (remaining % 20 == 0) {
                    server.playSound(null, player, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, 1.6F);
                }
            }
        };
    }

    /** A 16 block ray of blue smoke that damages, slows and freezes the water it touches. */
    private static void freezingRay(ServerLevel level, Player player, float damage) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double length = player.pick(16.0, 0.0F, false).getLocation().distanceTo(eye);
        var smoke = new net.minecraft.core.particles.DustParticleOptions(0x4AA8FF, 1.2F);
        var targets = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(18.0));
        var hit = new java.util.HashSet<net.minecraft.world.entity.Mob>();
        for (double step = 0.8; step <= length; step += 0.4) {
            Vec3 point = eye.add(look.scale(step));
            // drawn slightly below the eyes so it does not cover the view
            level.sendParticles(smoke, point.x, point.y - 0.25, point.z, 1, 0.08, 0.08, 0.08, 0.01);
            for (var mob : targets) {
                if (mob.getBoundingBox().inflate(0.6).contains(point) && hit.add(mob)) {
                    mob.hurtServer(level, level.damageSources().playerAttack(player), damage);
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
                }
            }
            var pos = net.minecraft.core.BlockPos.containing(point);
            if (!level.getFluidState(pos).isEmpty()) {
                freeze(level, pos);
                break;
            }
        }
    }

    /** Turns only the water source the ray touched into ice for 8 seconds. */
    private static void freeze(ServerLevel level, net.minecraft.core.BlockPos pos) {
        if (!level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WATER)
                || !level.getFluidState(pos).isSource()) return;
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.FROSTED_ICE.defaultBlockState());
        ICE.add(new Ice(level, pos, level.getGameTime() + 160));
    }

    static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent.Post event) {
        THROWN.removeIf(Thrown::update);
        Infernos.serverTick();
        Abilities.tick();
        ICE.removeIf(ice -> {
            if (ice.level().getGameTime() < ice.until()) return false;
            if (ice.level().getBlockState(ice.pos()).is(net.minecraft.world.level.block.Blocks.FROSTED_ICE)) {
                ice.level().setBlockAndUpdate(ice.pos(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            }
            return true;
        });
    }

    private static List<Monster> nearby(ServerLevel level, Player player, double radius) {
        return level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(radius));
    }

    /** Bone Crusher: throws every mob around into the air (never players). */
    private static void quake(ServerLevel level, Player player, double radius, double lift) {
        var around = player.getBoundingBox().inflate(radius);
        for (var mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, around)) {
            if (mob instanceof Monster) mob.hurtServer(level, level.damageSources().playerAttack(player), 8.0F);
            if (mob instanceof EternalMob boss && boss.heavy()) continue;
            var motion = mob.getDeltaMovement();
            mob.push(0.0, lift - motion.y, 0.0);
        }
        // white smoke wave out to the edge of the area, with the smash sound
        for (double ring = 1.5; ring <= radius; ring += 1.5) {
            int points = (int) (ring * 7);
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    player.getX() + Math.cos(angle) * ring, player.getY() + 0.2, player.getZ() + Math.sin(angle) * ring,
                    1, 0.1, 0.05, 0.1, 0.02);
            }
        }
        level.playSound(null, player, ModMobs.sound("titan.smash", net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value()),
            net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 1.0F);
    }

    /** Damage of the Force Sword, taken again by a mob thrown into a wall. */
    private static final float WALL_DAMAGE = 20.0F;
    private static final java.util.List<Thrown> THROWN = new java.util.ArrayList<>();

    /** A mob sent flying by the Force Sword, watched for one second. */
    private static final class Thrown {
        final ServerLevel level;
        final Monster mob;
        final Player player;
        final int start;
        /** Damage of the shockwave hit that threw it. */
        final float first;
        int seen;
        double speed;

        Thrown(ServerLevel level, Monster mob, Player player, float first) {
            this.first = first;
            this.level = level;
            this.mob = mob;
            this.player = player;
            this.start = mob.tickCount;
            this.seen = mob.tickCount;
            this.speed = mob.getDeltaMovement().horizontalDistance();
        }

        /** True when there is nothing left to watch. */
        boolean update() {
            if (!mob.isAlive() || mob.isRemoved() || mob.tickCount - start > 20) return true;
            if (mob.tickCount == seen) return false; // it has not moved yet
            seen = mob.tickCount;
            // only a fast hit counts, not a mob walking against a wall
            if (mob.horizontalCollision && speed > 0.25) {
                // for half a second after a hit the game only applies what exceeds it, so add it back
                float amount = mob.tickCount - start < 10 ? WALL_DAMAGE + first : WALL_DAMAGE;
                mob.hurtServer(level, level.damageSources().playerAttack(player), amount);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 30, 0.3, 0.4, 0.3, 0.06);
                level.playSound(null, mob, ModMobs.sound("titan.smash", net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value()),
                    net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 1.0F);
                return true;
            }
            speed = mob.getDeltaMovement().horizontalDistance();
            return false;
        }
    }

    private static void shockwave(ServerLevel level, Player player, double radius, float damage) {
        for (var mob : nearby(level, player, radius)) {
            mob.hurtServer(level, level.damageSources().playerAttack(player), damage);
            mob.knockback(1.5, player.getX() - mob.getX(), player.getZ() - mob.getZ(),
                level.damageSources().playerAttack(player), damage);
            THROWN.removeIf(thrown -> thrown.mob == mob);
            THROWN.add(new Thrown(level, mob, player, damage));
        }
    }

    static String idOf(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(EternalCraft.MODID) ? id.getPath() : "";
    }

    static boolean locked(Player player, ItemStack stack) {
        return !player.isCreative()
            && player.getPersistentData().getIntOr("ec_level", 0) < LEVELS.getOrDefault(idOf(stack), 0);
    }

    /** Every mob, vanilla or from the mod, has a 1% chance to drop a blank rune. */
    static void dropRune(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.Mob mob)
                || !(mob.level() instanceof ServerLevel level)) return;
        if (mob instanceof EternalMob summon && summon.summoned()) return; // no farming the Titan's summons
        if (mob.getRandom().nextInt(100) >= 1) return;
        var rune = ForgeRegistries.ITEMS.getValue(Identifier.fromNamespaceAndPath(EternalCraft.MODID, "rune"));
        mob.spawnAtLocation(level, new ItemStack(rune));
    }

    /** Time to land the next hit before the Frenetic Sword combo resets (4 s). */
    private static final int FRENZY_TICKS = 80;

    static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) return;
        ServerLevel level = (ServerLevel) player.level();
        String held = idOf(player.getMainHandItem());
        if (wears(player, "nightmare") && player.getRandom().nextInt(3) == 0) player.heal(1.0F);
        Arcane.onAttack(player, target);
        if (held.equals("frenetic_sword")) combo(player);
    }

    /** Highest Frenetic Sword combo: +9, or +15 with the Rune of Frenzy. */
    private static int frenzyCap(Player player) {
        return Arcane.rune(player, "frenetic") ? 15 : 9;
    }

    private static void combo(ServerPlayer player) {
        var data = player.getPersistentData();
        if (player.tickCount >= data.getIntOr("ec_frenzy_end", 0)) data.putInt("ec_frenzy", 0);
        data.putInt("ec_frenzy", Math.min(frenzyCap(player), data.getIntOr("ec_frenzy", 0) + 1));
        data.putInt("ec_frenzy_end", player.tickCount + FRENZY_TICKS);
        Net.sendStamina(player, data.getIntOr("ec_frenzy", 0), FRENZY_TICKS, FRENZY_TICKS);
    }

    /** A single mob hit worth 60% of max health or more blinds the player for 0.5 s. */
    static void onDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getSource().getEntity() instanceof net.minecraft.world.entity.Mob)) return;
        if (event.getAmount() >= player.getMaxHealth() * 0.6F) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 10, 0));
        }
    }

    /** Fatality bonus damage (weapon and rune), added to melee hits. */
    static void onHurt(LivingHurtEvent event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) return;
        float bonus = 0.0F;
        if (idOf(player.getMainHandItem()).equals("fatality") && player.getRandom().nextInt(4) == 0) bonus += 9.0F;
        if (Arcane.rune(player, "fatality") && player.getRandom().nextInt(4) == 0) {
            bonus += (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F;
        }
        if (bonus > 0.0F) event.setAmount(event.getAmount() + bonus);
    }

    private static boolean wears(Player player, String set) {
        return idOf(player.getItemBySlot(EquipmentSlot.HEAD)).equals(set + "_helmet")
            && idOf(player.getItemBySlot(EquipmentSlot.CHEST)).equals(set + "_chestplate")
            && idOf(player.getItemBySlot(EquipmentSlot.LEGS)).equals(set + "_leggings")
            && idOf(player.getItemBySlot(EquipmentSlot.FEET)).equals(set + "_boots");
    }

    private static void effect(Player player, Holder<MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, 40, amplifier, true, false));
    }

    private static void modifier(Player player, Holder<Attribute> attribute, String name, double value) {
        var instance = player.getAttribute(attribute);
        var id = Identifier.fromNamespaceAndPath(EternalCraft.MODID, name);
        instance.removeModifier(id);
        if (value != 0) instance.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Is any held or worn item above the player's level? */
    static boolean underLevel(Player player) {
        boolean under = false;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
                EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            // armor only counts when worn, not when held in a hand
            boolean held = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
            if (held && idOf(stack).matches(".*_(helmet|chestplate|leggings|boots|plate)")) continue;
            under |= locked(player, stack);
        }
        return under;
    }

    /**
     * The game's own spawner rarely picks the surface, so once a minute a Juggernaut and a Decaying Giant
     * also appear on the ground 24 to 48 blocks from the player, day or night.
     */
    private static void surfaceSpawn(ServerPlayer player, MobKind kind) {
        ServerLevel level = (ServerLevel) player.level();
        if (player.isSpectator() || level.dimension() != Level.OVERWORLD
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        // at night the Juggernaut and the Decaying Giant come half as often
        if (level.getSkyDarken() >= 4 && player.getRandom().nextBoolean()) return;
        // a few tries to find dry, open ground in a loaded chunk
        for (int i = 0; i < 10; i++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2, far = 24 + player.getRandom().nextInt(25);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            var pos = new net.minecraft.core.BlockPos(x,
                level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!level.getBlockState(pos.below()).isSolidRender() || !level.getFluidState(pos).isEmpty()
                    || !level.noCollision(ModMobs.TYPES.get(kind).get().getDimensions()
                        .makeBoundingBox(x + 0.5, pos.getY(), z + 0.5))) continue;
            ModMobs.TYPES.get(kind).get().spawn(level, pos, EntitySpawnReason.EVENT);
            return;
        }
    }

    /**
     * Every tick: regeneration from armor and runes, only the strongest one. The Living Chestplate gives
     * Regeneration I to IV at 75%, 50%, 20% and 5% health or less. The effect lasts one healing interval and
     * is only renewed when it ends: renewing it earlier resets the countdown, and the weaker levels would
     * never heal.
     */
    static void regeneration(ServerPlayer player) {
        String chest = idOf(player.getItemBySlot(EquipmentSlot.CHEST));
        float health = player.getHealth() / player.getMaxHealth();
        int amplifier = -1;
        if (chest.equals("regeneration_plate") || Arcane.rune(player, "regeneration")) amplifier = 0;
        if (health < 0.25F && Arcane.rune(player, "living")) amplifier = 1;
        if (chest.equals("living_plate")) {
            int plate = health <= 0.05F ? 3 : health <= 0.20F ? 2 : health <= 0.50F ? 1 : health <= 0.75F ? 0 : -1;
            amplifier = Math.max(amplifier, plate);
        }
        if (amplifier < 0) return;
        var current = player.getEffect(MobEffects.REGENERATION);
        if (current != null && current.getAmplifier() >= amplifier) return;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50 >> amplifier, amplifier, true, false));
    }

    /** Called every 10 ticks for each player on the server. */
    static void tick(ServerPlayer player) {
        if (player.tickCount % 1200 == 200) surfaceSpawn(player, MobKind.JUGGERNAUT);
        if (player.tickCount % 1200 == 800) surfaceSpawn(player, MobKind.DECAYING_GIANT);
        if (underLevel(player)) {
            effect(player, MobEffects.WEAKNESS, 2);
            effect(player, MobEffects.SLOWNESS, 1);
            // one heart of damage per second while using the item
            if (player.tickCount % 20 == 0) {
                player.hurtServer((ServerLevel) player.level(), player.damageSources().magic(), 2.0F);
            }
        }
        if (wears(player, "assassin") && player.isShiftKeyDown()) {
            effect(player, MobEffects.INVISIBILITY, 0);
            Progression.award(player, "sneaky");
        }
        if (wears(player, "inferno")) {
            effect(player, MobEffects.FIRE_RESISTANCE, 0);
            for (var mob : nearby((ServerLevel) player.level(), player, 4.0)) mob.igniteForSeconds(3);
        }
        if (wears(player, "colossus") && player.tickCount - player.getLastHurtByMobTimestamp() > 140) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1, true, false));
        }
        if (wears(player, "permafrost") && player.getHealth() < player.getMaxHealth() / 3) {
            effect(player, MobEffects.RESISTANCE, 2);
        }
        String chest = idOf(player.getItemBySlot(EquipmentSlot.CHEST));
        boolean steady = wears(player, "force")
            || (chest.equals("juggernaut_chestplate") && player.getHealth() < player.getMaxHealth() / 2);
        modifier(player, Attributes.KNOCKBACK_RESISTANCE, "steady", steady ? 1.0 : 0.0);

        String held = idOf(player.getMainHandItem());
        int frenzy = player.tickCount < player.getPersistentData().getIntOr("ec_frenzy_end", 0)
            ? player.getPersistentData().getIntOr("ec_frenzy", 0) : 0;
        if (frenzy == 0) player.getPersistentData().putInt("ec_frenzy", 0);
        double bonus = 0;
        if (held.equals("frenetic_sword")) bonus = Math.min(frenzy, frenzyCap(player));
        if (held.equals("colossus_sword")) bonus = Math.max(0, player.getMaxHealth() - 25);
        if (held.equals("occult_sword")) bonus = Math.min(7, player.getPersistentData().getIntOr("ec_level", 0) / 5);
        modifier(player, Attributes.ATTACK_DAMAGE, "held", bonus);
    }

    static void spells(EternalMob boss, LivingEntity target, int timer) {
        // the Colossus has its own attacks (Abilities)
        if (boss.kind == MobKind.COLOSSUS || boss.kind == MobKind.HUNDIR || boss.kind == MobKind.TITAN
                || boss.kind == MobKind.INFERNOS || boss.kind == MobKind.NIGHTMARE || !(target instanceof Player) || timer % 160 != 0) return;
        ServerLevel level = (ServerLevel) boss.level();
        var players = level.getEntitiesOfClass(Player.class, new AABB(boss.blockPosition()).inflate(16.0));
        Arcane.particles(boss, switch (boss.kind) {
            case HUNDIR -> "minecraft:snowflake";
            case INFERNOS -> "minecraft:flame";
            case NIGHTMARE -> "minecraft:large_smoke";
            default -> "minecraft:witch";
        }, 80);
        switch (boss.kind) {
            case NIGHTMARE -> {
                players.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0)));
                minion(level, boss, MobKind.WRAITH);
            }
            case HUNDIR -> {
                players.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2)));
                minion(level, boss, MobKind.ICE_ELEMENTAL);
            }
            case INFERNOS -> {
                players.forEach(p -> p.igniteForSeconds(5));
                minion(level, boss, MobKind.FEL_GUARD);
            }
            case LEVIATHAN -> target.hurtServer(level, level.damageSources().magic(), 10.0F);
            default -> { }
        }
    }

    private static void minion(ServerLevel level, EternalMob boss, MobKind kind) {
        var around = boss.getBoundingBox().inflate(24.0);
        if (level.getEntitiesOfClass(EternalMob.class, around, m -> m.kind == kind).size() < 3) {
            ModMobs.TYPES.get(kind).get().spawn(level, boss.blockPosition(), EntitySpawnReason.MOB_SUMMONED);
        }
    }

    /** Random piece of the boss's armor set. */
    static String armorDrop(MobKind kind, int roll) {
        String set = switch (kind) {
            case TITAN -> "force";
            case NIGHTMARE -> "nightmare";
            case COLOSSUS -> "colossus";
            case INFERNOS -> "inferno";
            case HUNDIR -> "permafrost";
            case JUGGERNAUT -> "juggernaut";
            case CRYPT_GUARDIAN -> "crypt";
            case ASSASSIN -> "assassin";
            default -> null;
        };
        if (set == null) return null;
        String[] parts = switch (set) {
            case "juggernaut" -> new String[]{"chestplate", "leggings"};
            case "crypt" -> new String[]{"helmet", "boots"};
            default -> new String[]{"helmet", "chestplate", "leggings", "boots"};
        };
        return set + "_" + parts[roll % parts.length];
    }
}
