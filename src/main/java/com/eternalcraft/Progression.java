package com.eternalcraft;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Levels (up to 50), a mastery point every 5 levels, and advancements. */
final class Progression {
    private static final String LEVEL = "ec_level", XP = "ec_xp", POINTS = "ec_points";
    private static final String DAMAGE = "ec_damage", HEALTH = "ec_health", MINING = "ec_mining";

    private static int get(ServerPlayer p, String key) {
        return p.getPersistentData().getIntOr(key, 0);
    }

    private static void set(ServerPlayer p, String key, int value) {
        p.getPersistentData().putInt(key, value);
    }

    private static int cap(int level) {
        return 7 + (level * 7 >> 1);
    }

    static void award(ServerPlayer p, String name) {
        var holder = p.level().getServer().getAdvancements()
            .get(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
        if (holder != null) p.getAdvancements().award(holder, "done");
    }

    static boolean earned(ServerPlayer p, String name) {
        var holder = p.level().getServer().getAdvancements()
            .get(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
        return holder != null && p.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static final int NIGHTMARE_ARMOR = 0x555C8E, INFERNO_ORANGE = 0xFF5A1F, HUNDIR_ICE = 0x8FD8FF;

    private static net.minecraft.network.chat.Component colored(String text, int color) {
        return net.minecraft.network.chat.Component.literal(text).withStyle(style -> style.withColor(color));
    }

    private static void actionBar(ServerPlayer p, String text, int color) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(colored(text, color)));
    }

    /** The warning after Infernos, 3 s after arriving in the Overworld so the loading screen does not hide it. */
    static void coldWarning(ServerPlayer p) {
        var data = p.getPersistentData();
        if (!data.getBooleanOr("ec_cold", false) || !p.isAlive()) return;
        if (!p.level().dimension().identifier().toString().equals("minecraft:overworld")) {
            data.putInt("ec_cold_wait", 0);
            return;
        }
        int wait = data.getIntOr("ec_cold_wait", 0) + 1;
        data.putInt("ec_cold_wait", wait);
        if (wait < 60) return;
        data.remove("ec_cold");
        data.remove("ec_cold_wait");
        actionBar(p, "The air feels colder now...", HUNDIR_ICE);
    }

    static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)
                || !(event.getEntity() instanceof net.minecraft.world.entity.Mob mob)) return;
        if (mob instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isTame()) return;
        // hostile mobs give 5, the others just a little
        int reward = mob instanceof net.minecraft.world.entity.monster.Enemy ? 5 : 1;
        if (mob instanceof EternalMob summon && summon.summoned()) return; // no XP for summons
        if (mob instanceof EternalMob eternal) {
            // the first Colossus kill wakes the nightmares (checked before the advancement is given)
            if (eternal.kind == MobKind.COLOSSUS && !earned(p, "kill_colossus")) {
                p.sendSystemMessage(colored("You feel your nightmares crawl from below...", NIGHTMARE_ARMOR));
            }
            if (eternal.kind == MobKind.NIGHTMARE && !earned(p, "kill_nightmare")) {
                actionBar(p, "The flames of the Inferno burn...", INFERNO_ORANGE);
            }
            // shown only once the player is back in the Overworld (Arcane)
            if (eternal.kind == MobKind.INFERNOS && !earned(p, "kill_infernos")) {
                p.getPersistentData().putBoolean("ec_cold", true);
            }
            award(p, "kill_" + eternal.kind.id);
            hardKill(p, eternal.kind);
            reward = switch (eternal.kind) {
                case TITAN -> 60;
                case NIGHTMARE -> 100;
                case JUGGERNAUT -> 12;
                case COLOSSUS -> 15;
                case HUNDIR -> 300;
                case INFERNOS -> 250;
                case REAPER -> 8;
                case LEVIATHAN -> 25;
                default -> 5;
            };
        }
        addXp(p, reward);
    }

    private static void hardKill(ServerPlayer p, MobKind kind) {
        if (p.level().getDifficulty() != net.minecraft.world.Difficulty.HARD) return;
        double damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double potential = 3 * damage + 2 * (p.getMaxHealth() - 20) + 4 * p.getArmorValue();
        boolean done = switch (kind) {
            case TITAN -> potential <= 110;
            case NIGHTMARE -> potential <= 150;
            case COLOSSUS -> damage <= 20;
            case INFERNOS -> potential <= 195;
            case HUNDIR -> potential <= 230;
            default -> false;
        };
        if (done) award(p, "hard_" + kind.id);
    }

    private static void addXp(ServerPlayer p, int amount) {
        int level = get(p, LEVEL), xp = get(p, XP) + amount;
        while (level < 50 && xp >= cap(level)) {
            xp -= cap(level);
            level++;
            if (level % 5 == 0) {
                set(p, POINTS, get(p, POINTS) + 1);
                award(p, "xp");
                Net.sendFlash(p);
                p.level().playSound(null, p.blockPosition(),
                    ModMobs.sound("masteries", net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP),
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            if (level == 25) award(p, "xp2");
            if (level == 50) award(p, "xp3");
        }
        set(p, LEVEL, level);
        set(p, XP, level < 50 ? xp : 0);
        sync(p);
    }

    static void sync(ServerPlayer p) {
        int level = get(p, LEVEL);
        int target = Combat.target(p);
        int targetLevel = 0;
        float toughness = 1.0F;
        if (target >= 0 && p.level().getEntity(target) instanceof net.minecraft.world.entity.Mob mob) {
            toughness = Scaling.toughness(mob);
            int bonus = mob.getPersistentData().getIntOr("ec_bonus", 0);
            if (mob instanceof EternalMob eternal) targetLevel = eternal.shownLevel();
            else if (bonus > 0) targetLevel = 1 + bonus;
        }
        Net.send(p, new Net.Stats(level, get(p, XP), cap(level), get(p, POINTS),
            (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE),
            (float) p.getAttributeValue(Attributes.MINING_EFFICIENCY), Extras.underLevel(p), target, targetLevel, toughness));
    }

    static void boost(ServerPlayer p) {
        if (get(p, LEVEL) < 50) addXp(p, cap(get(p, LEVEL)) - get(p, XP));
    }

    private static int menu(ServerPlayer p) {
        int level = get(p, LEVEL);
        return Arcane.masteries(p, "Level " + level + " | XP " + get(p, XP) + "/" + cap(level) + " | Points: " + get(p, POINTS),
            get(p, DAMAGE), get(p, HEALTH), get(p, MINING));
    }

    private static int spend(ServerPlayer p, String key) {
        add(p, key);
        return menu(p);
    }

    /** Spends one point without opening any screen (inventory buttons). */
    private static int add(ServerPlayer p, String key) {
        if (get(p, POINTS) > 0) {
            set(p, POINTS, get(p, POINTS) - 1);
            set(p, key, get(p, key) + 1);
            apply(p);
            sync(p);
        }
        return 1;
    }

    private static int reset(ServerPlayer p) {
        clear(p);
        return menu(p);
    }

    /** Returns every point earned from levels so it can be spent again. */
    private static int clear(ServerPlayer p) {
        set(p, POINTS, get(p, LEVEL) / 5);
        set(p, DAMAGE, 0);
        set(p, HEALTH, 0);
        set(p, MINING, 0);
        apply(p);
        sync(p);
        return 1;
    }

    private static void modifier(ServerPlayer p, Holder<Attribute> attribute, String name, double value) {
        var instance = p.getAttribute(attribute);
        var id = Identifier.fromNamespaceAndPath(EternalCraft.MODID, "mastery_" + name);
        instance.removeModifier(id);
        if (value > 0) instance.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void apply(ServerPlayer p) {
        modifier(p, Attributes.ATTACK_DAMAGE, "damage", get(p, DAMAGE));
        modifier(p, Attributes.MAX_HEALTH, "health", 2 * get(p, HEALTH));
        modifier(p, Attributes.MINING_EFFICIENCY, "mining", get(p, MINING)); // 2 points, worth half
    }

    static void commands(RegisterCommandsEvent event) {
        // one literal subcommand per shop item: 26.4 cannot serialize Brigadier's StringArgumentType
        var buy = Commands.literal("buy");
        for (String item : Arcane.SHOP.keySet()) {
            buy.then(Commands.literal(item).executes(c -> Arcane.buy(c.getSource().getPlayerOrException(), item)));
        }
        var add = Commands.literal("add")
            .then(Commands.literal("damage").executes(c -> add(c.getSource().getPlayerOrException(), DAMAGE)))
            .then(Commands.literal("health").executes(c -> add(c.getSource().getPlayerOrException(), HEALTH)))
            .then(Commands.literal("mining").executes(c -> add(c.getSource().getPlayerOrException(), MINING)));
        event.getDispatcher().register(Commands.literal("ec")
            .executes(c -> menu(c.getSource().getPlayerOrException()))
            .then(Commands.literal("shop").executes(c -> Arcane.shop(c.getSource().getPlayerOrException())))
            .then(buy)
            .then(add)
            .then(Commands.literal("runes").executes(c -> RuneMenu.open(c.getSource().getPlayerOrException())))
            .then(Commands.literal("resetmasteries").executes(c -> clear(c.getSource().getPlayerOrException())))
            .then(Commands.literal("damage").executes(c -> spend(c.getSource().getPlayerOrException(), DAMAGE)))
            .then(Commands.literal("health").executes(c -> spend(c.getSource().getPlayerOrException(), HEALTH)))
            .then(Commands.literal("mining").executes(c -> spend(c.getSource().getPlayerOrException(), MINING)))
            .then(Commands.literal("reset").executes(c -> reset(c.getSource().getPlayerOrException()))));
    }

    static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer now && event.getOriginal() instanceof ServerPlayer old) {
            for (String key : new String[]{LEVEL, XP, POINTS, DAMAGE, HEALTH, MINING}) set(now, key, get(old, key));
            // a warning still waiting to be shown survives death
            now.getPersistentData().putBoolean("ec_cold", old.getPersistentData().getBooleanOr("ec_cold", false));
            for (int i = 0; i < RuneMenu.SLOTS; i++) {
                now.getPersistentData().putString(RuneMenu.key(i), old.getPersistentData().getStringOr(RuneMenu.key(i), ""));
            }
        }
    }

    static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && is(event.getCrafting().getItem(), "spirit_diamond_pickaxe")) {
            award(p, "spirit_pickaxe");
        }
        if (event.getEntity() instanceof ServerPlayer p) {
            if (is(event.getCrafting().getItem(), "home_pearl")) award(p, "lazy");
            if (is(event.getCrafting().getItem(), "spirit_walker_scroll")) award(p, "spirit_walker");
        }
    }

    private static boolean is(net.minecraft.world.item.Item item, String name) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
        return id != null && id.equals(Identifier.fromNamespaceAndPath(EternalCraft.MODID, name));
    }

    static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player) {
            Extras.beamStamina(player);
            Extras.regeneration(player);
        }
        if (!(event.player() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        Extras.tick(p);
        apply(p);
        Arcane.tick(p);
        sync(p);
        award(p, "root");
        double damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (damage > 15) award(p, "attack1");
        if (damage > 30) award(p, "attack2");
        if (damage > 60) award(p, "attack3");
        if (p.getMaxHealth() > 30) award(p, "health1");
        if (p.getMaxHealth() > 46) award(p, "health2");
        if (p.getMaxHealth() > 60) award(p, "health3");
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (is(p.getInventory().getItem(i).getItem(), "eternium_ore")) award(p, "eternium");
        }
    }
}
