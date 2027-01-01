package com.eternalcraft;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

/** Runes, special items, villager shop and the Nightmare dimension. */
final class Arcane {
    private static final String DIMENSION = "eternalcraft:nightmare";
    private static final List<String> RUNES = List.of("assassin", "spirit_diamond", "titan", "nightmare", "colossus",
        "eternium", "spirit_diamond_sword", "force_sword", "bone_crusher", "regeneration", "colossus_damage", "occult",
        "eternium_sword", "stamina", "slow_fall", "living", "frenetic", "fatality", "inferno", "inferno_set",
        "abyssal_scepter", "permafrost_set", "permafrost_sword", "thorn", "water");
    /** Prices in emeralds, taken from the original trade table. */
    static final Map<String, Integer> SHOP = new LinkedHashMap<>();
    static {
        SHOP.put("life_reaper", 2);
        SHOP.put("abyssal_scepter", 6);
        SHOP.put("rune", 6);
        SHOP.put("rune_regeneration", 8);
        SHOP.put("life_essence", 8);
        SHOP.put("spirit_diamond_boots", 9);
        SHOP.put("spirit_diamond_helmet", 10);
        SHOP.put("rune_stamina", 10);
        SHOP.put("rune_occult", 11);
        SHOP.put("rune_water", 11);
        SHOP.put("regeneration_plate", 13);
        SHOP.put("spirit_diamond_leggings", 15);
        SHOP.put("spirit_diamond_sword", 16);
        SHOP.put("occult_sword", 16);
        SHOP.put("frenetic_sword", 20);
        SHOP.put("crypt_sword", 20);
        SHOP.put("spirit_diamond_chestplate", 21);
    }

    static void register() {
        item("rune", new Use(null));
        for (String rune : RUNES) item("rune_" + rune, new Use(null));
        item("abyssal_scepter", new Use(Arcane::scepter));
        item("home_pearl", new Use(Arcane::homePearl));
        item("level_boost", new Use((level, player, stack) -> {
            Progression.boost(player);
            return true;
        }));
        item("spirit_walker_scroll", new Use(null));
        item("void_orb", new Use(Arcane::voidOrb));
        Cataclysm.register();
        item("void_previewer", new Use((level, player, stack) -> {
            level.playSound(null, player, ModMobs.sound("voidboss.preview", null),
                net.minecraft.sounds.SoundSource.PLAYERS, 2.5F, 1.0F);
            return true;
        }));
        item("nightmare_necklace", new Use(null));
        item("infinite_necklace", new Use(null));
        plate("regeneration_plate", 0, 0, 0);
        plate("living_plate", 1, 7, 3);
    }

    private interface Action {
        boolean run(ServerLevel level, ServerPlayer player, ItemStack stack);
    }

    private record Use(Action action) { }

    private static void item(String name, Use use) {
        EternalCraft.ALL.add(EternalCraft.ITEMS.register(name, () -> {
            var props = new Item.Properties().setId(EternalCraft.ITEMS.key(name));
            // can be worn on the head: sleeping with it leads to the Nightmare dimension
            if (name.equals("nightmare_necklace")) props.stacksTo(1).equippable(EquipmentSlot.HEAD);
            if (use.action() == null) return new Item(props);
            return new Item(props.stacksTo(1)) {
                @Override
                public InteractionResult use(Level level, Player player, InteractionHand hand) {
                    if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
                    ItemStack stack = player.getItemInHand(hand);
                    if (Extras.locked(player, stack) || player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
                    return use.action().run(server, p, stack) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
                }
            };
        }));
    }

    private static void plate(String name, int damage, int health, int mining) {
        var material = Gear.armor("juggernaut", 38, 3, 8, 6, 3, 10);
        EternalCraft.ALL.add(EternalCraft.ITEMS.register(name, () -> new Item(new Item.Properties()
            .setId(EternalCraft.ITEMS.key(name)).humanoidArmor(material, ArmorType.CHESTPLATE)
            .attributes(Gear.stats(name, net.minecraft.world.entity.EquipmentSlotGroup.CHEST, 8, damage, health, mining)))));
    }

    /** Spirit Diamond sword: right click gives extra damage for 10 seconds. */
    static Item spiritSword(Item.Properties props) {
        return new Item(props) {
            @Override
            public InteractionResult use(Level level, Player player, InteractionHand hand) {
                ItemStack stack = player.getItemInHand(hand);
                if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
                if (!level.isClientSide()) {
                    player.getPersistentData().putInt("ec_spirit_end", player.tickCount + 200);
                    player.getCooldowns().addCooldown(stack, 600);
                }
                return InteractionResult.SUCCESS;
            }
        };
    }

    static boolean has(Player player, String name) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (Extras.idOf(inventory.getItem(i)).equals(name)) return true;
        }
        return false;
    }

    /** A rune only counts while it sits in one of the 3 rune slots. */
    static boolean rune(Player player, String name) {
        for (int i = 0; i < RuneMenu.SLOTS; i++) {
            if (player.getPersistentData().getStringOr(RuneMenu.key(i), "").equals("rune_" + name)) return true;
        }
        return false;
    }

    static void run(ServerPlayer player, String command) {
        var server = player.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static String dimensionOf(ServerPlayer player) {
        return player.level().dimension().identifier().toString();
    }

    private static boolean voidOrb(ServerLevel level, ServerPlayer player, ItemStack stack) {
        String from = dimensionOf(player), name = player.getScoreboardName();
        if (from.equals("minecraft:the_nether")) return false;
        int x = player.getBlockX(), z = player.getBlockZ();
        player.getCooldowns().addCooldown(stack, 200);
        if (from.equals(DIMENSION)) {
            run(player, "execute in minecraft:overworld run spreadplayers " + x + " " + z + " 0 8 false " + name);
        } else {
            run(player, "execute in " + DIMENSION + " run tp " + name + " " + x + " 64 " + z);
        }
        return true;
    }

    private static boolean homePearl(ServerLevel level, ServerPlayer player, ItemStack stack) {
        var home = player.getRespawnConfig();
        if (home == null) {
            player.sendSystemMessage(Component.literal("You don't have a bed set yet."));
            return false;
        }
        var data = home.respawnData();
        var pos = data.pos();
        player.getCooldowns().addCooldown(stack, 2000);
        run(player, "execute in " + data.dimension().identifier() + " run tp " + player.getScoreboardName()
            + " " + pos.getX() + " " + (pos.getY() + 1) + " " + pos.getZ());
        return true;
    }

    private static boolean scepter(ServerLevel level, ServerPlayer player, ItemStack stack) {
        var data = player.getPersistentData();
        boolean zombie = data.getIntOr("ec_zombie", 0) == 0;
        data.putInt("ec_zombie", zombie ? 1 : 0);
        player.getCooldowns().addCooldown(stack, 40);
        player.sendSystemMessage(Component.literal(zombie ? "You turned into a zombie." : "You are back to normal."));
        if (zombie) Progression.award(player, "zombie");
        return true;
    }

    /** Called on melee attacks. */
    static void onAttack(ServerPlayer player, LivingEntity target) {
        ServerLevel level = (ServerLevel) player.level();
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (rune(player, "nightmare") && player.getRandom().nextInt(3) == 0) player.heal(1.0F);
        if (rune(player, "eternium")) {
            player.setAbsorptionAmount(Math.min(player.getMaxAbsorption(), player.getAbsorptionAmount() + damage * 0.05F));
        }
        if (rune(player, "inferno") || (player.getMainHandItem().isEmpty() && rune(player, "inferno_set"))) target.igniteForSeconds(5);
    }

    private static void modifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                 String name, double value) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        var id = Identifier.fromNamespaceAndPath(EternalCraft.MODID, "arcane_" + name);
        var old = instance.getModifier(id);
        if (old != null && old.amount() == value) return;
        instance.removeModifier(id);
        if (value != 0) instance.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void effect(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false));
    }

    /** Called every 10 ticks. */
    static void tick(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        var data = player.getPersistentData();
        int ecLevel = data.getIntOr("ec_level", 0);
        boolean low = player.getHealth() < player.getMaxHealth() / 4;

        double attack = 0;
        if (rune(player, "colossus_damage")) attack += Math.floor(player.getMaxHealth() * 0.125F);
        if (rune(player, "occult")) attack += ecLevel / 5;
        if (player.tickCount < data.getIntOr("ec_spirit_end", 0)
                && Extras.idOf(player.getMainHandItem()).equals("spirit_diamond_sword")) {
            attack += rune(player, "spirit_diamond_sword") ? 5 : 2;
        }
        if (has(player, "nightmare_necklace")) attack += 2;
        if (has(player, "infinite_necklace")) attack += 300;
        boolean zombie = data.getIntOr("ec_zombie", 0) == 1;
        if (zombie && !has(player, "abyssal_scepter")) {
            data.putInt("ec_zombie", 0);
            zombie = false;
        }
        if (zombie) attack += 8;
        modifier(player, Attributes.ATTACK_DAMAGE, "attack", attack);
        modifier(player, Attributes.MINING_EFFICIENCY, "mining", has(player, "infinite_necklace") ? 7.5 : 0);
        modifier(player, Attributes.MAX_HEALTH, "stamina", rune(player, "stamina") ? 5 : 0);
        modifier(player, Attributes.KNOCKBACK_RESISTANCE, "titan", rune(player, "titan") ? 1 : 0);
        modifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, "fall", rune(player, "slow_fall") ? -1 : 0);
        modifier(player, Attributes.SNEAKING_SPEED, "sneak", rune(player, "assassin") ? 0.35 : 0);
        double shield = (rune(player, "colossus") ? 9 : 0) + (rune(player, "eternium") ? 9 : 0);
        modifier(player, Attributes.MAX_ABSORPTION, "shield", shield);

        if (zombie && player.tickCount % (rune(player, "abyssal_scepter") ? 80 : 30) == 0 && player.getHealth() > 2.0F) {
            player.setHealth(player.getHealth() - 1.0F);
        }
        if (rune(player, "assassin") && player.isShiftKeyDown()) effect(player, MobEffects.INVISIBILITY, 0);
        if (rune(player, "spirit_diamond")) effect(player, MobEffects.SPEED, 0);
        if (rune(player, "regeneration")) effect(player, MobEffects.REGENERATION, 0);
        if (low && (rune(player, "living") || Extras.idOf(player.getItemBySlot(EquipmentSlot.CHEST)).equals("living_plate"))) {
            effect(player, MobEffects.REGENERATION, 1);
        }
        if (rune(player, "water") && player.isInWater()) player.heal(0.5F);
        if (rune(player, "colossus") && player.tickCount - player.getLastHurtByMobTimestamp() > 140
                && player.getAbsorptionAmount() < 9.0F) {
            player.setAbsorptionAmount(9.0F);
        }
        if (rune(player, "eternium") && player.tickCount % 40 == 0 && player.getAbsorptionAmount() > 0) {
            player.setAbsorptionAmount(Math.max(0, player.getAbsorptionAmount() - 1.0F));
        }
        var attacker = player.getLastHurtByMob();
        if (attacker instanceof EternalMob ghost && ghost.kind == MobKind.NIGHTMARE_GHOST) Progression.award(player, "haunted");
        int hurtAt = player.getLastHurtByMobTimestamp();
        if (rune(player, "thorn") && attacker != null && hurtAt != data.getIntOr("ec_thorn", -1)
                && player.tickCount - hurtAt <= 10) {
            data.putInt("ec_thorn", hurtAt);
            attacker.hurtServer(level, level.damageSources().magic(), 3.0F);
        }
        if (rune(player, "inferno_set")) {
            effect(player, MobEffects.FIRE_RESISTANCE, 0);
            for (var mob : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(4.0))) mob.igniteForSeconds(3);
        }
        if (rune(player, "permafrost_set")) {
            if (player.getHealth() < player.getMaxHealth() / 3) effect(player, MobEffects.RESISTANCE, 2);
            var below = player.blockPosition().below();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    var pos = below.offset(x, 0, z);
                    if (level.getBlockState(pos).is(Blocks.WATER)) level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                }
            }
        }
        // falls asleep wearing the necklace: wakes up in the Nightmare dimension (before the night is skipped)
        if (player.isSleeping() && player.getSleepTimer() >= 60 && !dimensionOf(player).equals(DIMENSION)
                && Extras.idOf(player.getItemBySlot(EquipmentSlot.HEAD)).equals("nightmare_necklace")) {
            int x = player.getBlockX(), z = player.getBlockZ();
            player.stopSleepInBed(true, true);
            run(player, "execute in " + DIMENSION + " run tp " + player.getScoreboardName() + " " + x + " 64 " + z);
            return;
        }
        // extra ghosts (caves and new moon nights) only after the player has killed the Colossus
        if (player.tickCount % 200 == 0 && Progression.earned(player, "kill_colossus")) {
            hauntedCave(level, player, ecLevel);
            newMoonGhost(level, player);
        }
        apparition(level, player);
        Progression.coldWarning(player);
        exitPortal(level, player);
    }

    /**
     * In a cave after 2 days without sleeping, the Nightmare Ghost comes looking for the player:
     * every 10 s, 6% chance plus 1% per mod level (56% at level 50).
     */
    private static void hauntedCave(ServerLevel level, ServerPlayer player, int ecLevel) {
        if (player.isCreative() || player.isSpectator() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !dimensionOf(player).equals("minecraft:overworld")) return;
        var at = player.blockPosition();
        if (at.getY() >= level.getSeaLevel() || level.canSeeSky(at)) return;
        int awake = player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST));
        if (awake < 48000) return;
        var random = player.getRandom();
        if (random.nextInt(1000) >= 60 + 10 * Math.min(ecLevel, 50)) return;
        if (level.getEntitiesOfClass(EternalMob.class, player.getBoundingBox().inflate(48.0),
                mob -> mob.kind == MobKind.NIGHTMARE_GHOST).size() >= 2) return;
        // a dark spot with a floor, some blocks away
        for (int attempt = 0; attempt < 40; attempt++) {
            var pos = at.offset(random.nextInt(25) - 12, random.nextInt(9) - 4, random.nextInt(25) - 12);
            if (pos.distSqr(at) < 36.0 || !level.getBlockState(pos.below()).isSolidRender()
                    || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || level.canSeeSky(pos) || level.getMaxLocalRawBrightness(pos) > 7) continue;
            summonGhost(level, player, pos);
            return;
        }
    }

    /** On the surface, on new moon nights only, and rarely: 0.8% every 10 s. */
    private static void newMoonGhost(ServerLevel level, ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !dimensionOf(player).equals("minecraft:overworld")) return;
        var at = player.blockPosition();
        // the moon gives no light only when it is new
        if (level.getSkyDarken() < 4 || level.isThundering() || !level.canSeeSky(at)
                || level.getMoonBrightness(at) > 0.0F) return;
        var random = player.getRandom();
        if (random.nextInt(1000) >= 8) return;
        if (!level.getEntitiesOfClass(EternalMob.class, player.getBoundingBox().inflate(48.0),
                mob -> mob.kind == MobKind.NIGHTMARE_GHOST).isEmpty()) return;
        for (int attempt = 0; attempt < 40; attempt++) {
            var pos = at.offset(random.nextInt(25) - 12, random.nextInt(9) - 4, random.nextInt(25) - 12);
            if (pos.distSqr(at) < 36.0 || !level.getBlockState(pos.below()).isSolidRender()
                    || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                    || !level.canSeeSky(pos)) continue;
            summonGhost(level, player, pos);
            return;
        }
    }

    private static void summonGhost(ServerLevel level, ServerPlayer player, net.minecraft.core.BlockPos pos) {
        ModMobs.TYPES.get(MobKind.NIGHTMARE_GHOST).get().spawn(level, pos, EntitySpawnReason.TRIGGERED);
    }

    /** A new Nightmare Ghost close by shows itself on the screen; at most once every 2 minutes. */
    private static void apparition(ServerLevel level, ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) return;
        var data = player.getPersistentData();
        long now = level.getGameTime(), next = data.getLongOr("ec_haunt_next", 0L);
        // the second test repairs a timer carried over from another world
        if (now < next && next - now <= 2400) return;
        // no haunting during the Nightmare fight, nor from anything he brought
        if (!level.getEntitiesOfClass(EternalMob.class, player.getBoundingBox().inflate(64.0),
                mob -> mob.kind == MobKind.NIGHTMARE && mob.isAlive()).isEmpty()) return;
        var ghosts = level.getEntitiesOfClass(EternalMob.class, player.getBoundingBox().inflate(32.0),
            mob -> mob.kind == MobKind.NIGHTMARE_GHOST && mob.isAlive() && !Nightmare.summonedByHim(mob)
                && !mob.getPersistentData().getBooleanOr("ec_shown", false));
        if (ghosts.isEmpty()) return;
        var ghost = ghosts.get(0);
        ghost.getPersistentData().putBoolean("ec_shown", true);
        data.putLong("ec_haunt_next", now + 2400);
        Net.sendHaunt(player);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        ghost.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
        level.playSound(null, player.blockPosition(),
            ModMobs.sound("nightmare_ghost.haunt", net.minecraft.sounds.SoundEvents.ELDER_GUARDIAN_CURSE),
            net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /**
     * The way out of the Nightmare: an obsidian frame standing on crying obsidian, built near where the
     * player arrives. Stepping into it takes the player back to the Overworld.
     */
    private static void exitPortal(ServerLevel level, ServerPlayer player) {
        var data = player.getPersistentData();
        if (!dimensionOf(player).equals(DIMENSION)) {
            data.putBoolean("ec_exit_known", false);
            data.putBoolean("ec_exit_armed", false);
            return;
        }
        var feet = player.blockPosition();
        if (!level.hasChunkAt(feet)) return;
        // the portal must not fire for someone who arrives already standing on it
        boolean inside = level.getBlockState(feet.below()).is(Blocks.CRYING_OBSIDIAN);
        if (!inside) data.putBoolean("ec_exit_armed", true);
        if (inside && data.getBooleanOr("ec_exit_armed", false)) {
            data.putBoolean("ec_exit_armed", false);
            run(player, "execute in minecraft:overworld run spreadplayers " + feet.getX() + " " + feet.getZ()
                + " 0 8 false " + player.getScoreboardName());
            return;
        }
        if (!data.getBooleanOr("ec_exit_known", false)) {
            if (player.tickCount % 20 != 0) return;
            var portal = findPortal(level, feet);
            if (portal == null) portal = buildPortal(level, new net.minecraft.core.BlockPos(feet.getX() + 6, 63, feet.getZ()));
            if (portal == null) return;
            data.putBoolean("ec_exit_known", true);
            data.putInt("ec_exit_x", portal.getX());
            data.putInt("ec_exit_z", portal.getZ());
            player.sendSystemMessage(Component.literal("An exit portal stands nearby."));
        }
        if (player.tickCount % 5 == 0) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, data.getIntOr("ec_exit_x", 0) + 0.5,
                65.0, data.getIntOr("ec_exit_z", 0) + 0.5, 20, 0.15, 0.8, 0.6, 0.1);
        }
    }

    /** Middle of the floor of a portal within 24 blocks, or null. */
    private static net.minecraft.core.BlockPos findPortal(ServerLevel level, net.minecraft.core.BlockPos from) {
        for (int x = -24; x <= 24; x++) {
            for (int z = -24; z <= 24; z++) {
                var pos = new net.minecraft.core.BlockPos(from.getX() + x, 63, from.getZ() + z);
                if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.CRYING_OBSIDIAN)
                        && level.getBlockState(pos.north()).is(Blocks.CRYING_OBSIDIAN)
                        && level.getBlockState(pos.south()).is(Blocks.CRYING_OBSIDIAN)) return pos;
            }
        }
        return null;
    }

    private static net.minecraft.core.BlockPos buildPortal(ServerLevel level, net.minecraft.core.BlockPos base) {
        if (!level.hasChunkAt(base.north(2)) || !level.hasChunkAt(base.south(2))) return null;
        for (int z = -2; z <= 2; z++) {
            for (int y = 0; y <= 4; y++) {
                boolean frame = Math.abs(z) == 2 || y == 0 || y == 4;
                var block = y == 0 && Math.abs(z) < 2 ? Blocks.CRYING_OBSIDIAN : frame ? Blocks.OBSIDIAN : Blocks.AIR;
                level.setBlockAndUpdate(base.offset(0, y, z), block.defaultBlockState());
            }
        }
        return base;
    }

    static void particles(EternalMob mob, String particle, int count) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        var server = level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "execute in " + level.dimension().identifier() + " run particle " + particle + " "
            + mob.getBlockX() + " " + (mob.getBlockY() + 1) + " " + mob.getBlockZ() + " 1 1 1 0.02 " + count);
    }

    private static String button(String label, String command) {
        return "{label:" + label + ",action:{type:\"minecraft:run_command\",command:\"" + command + "\"}}";
    }

    /** Opens a native game dialog with buttons that run commands. */
    static void dialog(ServerPlayer player, String title, String body, List<String> buttons) {
        run(player, "dialog show " + player.getScoreboardName() + " {type:\"minecraft:multi_action\",title:\"" + title
            + "\",body:{type:\"minecraft:plain_message\",contents:\"" + body + "\"},columns:2,pause:false,"
            + "after_action:\"close\",actions:[" + String.join(",", buttons) + "],exit_action:{label:\"Close\"}}");
    }

    static int masteries(ServerPlayer player, String body, int damage, int health, int mining) {
        dialog(player, "EternalCraft - Masteries", body, List.of(
            button("\"+1 damage (" + damage + ")\"", "ec damage"),
            button("\"+2 health (" + health + ")\"", "ec health"),
            button("\"+1 mining (" + mining + ")\"", "ec mining"),
            button("\"Reset Masteries\"", "ec reset"),
            button("\"Shop\"", "ec shop"),
            button("\"Runes\"", "ec runes")));
        return 1;
    }

    static int shop(ServerPlayer player) {
        var buttons = new java.util.ArrayList<String>();
        SHOP.forEach((name, price) -> buttons.add(button(
            "{translate:\"item.eternalcraft." + name + "\",extra:[\" - " + price + "\"]}", "ec buy " + name)));
        dialog(player, "Villager Shop", "Stand near a villager. Prices are in emeralds.", buttons);
        return 1;
    }

    static int buy(ServerPlayer player, String name) {
        Integer price = SHOP.get(name);
        ServerLevel level = (ServerLevel) player.level();
        boolean villager = !level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6.0), e -> {
            var type = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            return type != null && type.toString().equals("minecraft:villager");
        }).isEmpty();
        if (price == null || !villager) {
            player.sendSystemMessage(Component.literal(price == null ? "Unknown item." : "Get closer to a villager."));
            return 0;
        }
        var inventory = player.getInventory();
        int owned = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(net.minecraft.world.item.Items.EMERALD)) owned += inventory.getItem(i).getCount();
        }
        if (owned < price) {
            player.sendSystemMessage(Component.literal("Not enough emeralds."));
            return 0;
        }
        int left = price;
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(net.minecraft.world.item.Items.EMERALD)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        run(player, "give " + player.getScoreboardName() + " eternalcraft:" + name);
        return 1;
    }
}
