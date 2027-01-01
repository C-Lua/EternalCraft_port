package com.eternalcraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel.VersionTest;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** Sends the client the data shown by the interface. */
final class Net {
    record Stats(int level, int xp, int cap, int points, float damage, float mining, boolean underLevel, int target,
                 int targetLevel, float toughness) {
        static final StreamCodec<RegistryFriendlyByteBuf, Stats> CODEC = StreamCodec.ofMember(Stats::encode, Stats::decode);

        static void encode(Stats s, RegistryFriendlyByteBuf buf) {
            buf.writeInt(s.level);
            buf.writeInt(s.xp);
            buf.writeInt(s.cap);
            buf.writeInt(s.points);
            buf.writeFloat(s.damage);
            buf.writeFloat(s.mining);
            buf.writeBoolean(s.underLevel);
            buf.writeInt(s.target);
            buf.writeInt(s.targetLevel);
            buf.writeFloat(s.toughness);
        }

        static Stats decode(RegistryFriendlyByteBuf buf) {
            return new Stats(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(),
                buf.readFloat(), buf.readFloat(), buf.readBoolean(), buf.readInt(),
                buf.readInt(), buf.readFloat());
        }

        static void handle(Stats stats, CustomPayloadEvent.Context context) {
            latest = stats;
        }
    }

    /** Stamina bar: ticks left out of max. The client counts it down by itself. */
    record Stamina(int combo, int left, int max) {
        static final StreamCodec<RegistryFriendlyByteBuf, Stamina> CODEC = StreamCodec.ofMember(Stamina::encode, Stamina::decode);

        static void encode(Stamina s, RegistryFriendlyByteBuf buf) {
            buf.writeInt(s.combo);
            buf.writeInt(s.left);
            buf.writeInt(s.max);
        }

        static Stamina decode(RegistryFriendlyByteBuf buf) {
            return new Stamina(buf.readInt(), buf.readInt(), buf.readInt());
        }

        static void handle(Stamina s, CustomPayloadEvent.Context context) {
            // a negative combo marks the beam bar, which has its own values and no countdown
            if (s.combo < 0) {
                beamLeft = s.left;
                beamMax = s.max;
                return;
            }
            Net.combo = s.combo;
            staminaLeft = s.left;
            staminaMax = s.max;
        }
    }

    /** Blue screen flash of a mastery level. */
    record Flash(int ticks) {
        static final StreamCodec<RegistryFriendlyByteBuf, Flash> CODEC = StreamCodec.ofMember(Flash::encode, Flash::decode);

        static void encode(Flash f, RegistryFriendlyByteBuf buf) {
            buf.writeInt(f.ticks);
        }

        static Flash decode(RegistryFriendlyByteBuf buf) {
            return new Flash(buf.readInt());
        }

        static void handle(Flash f, CustomPayloadEvent.Context context) {
            flashLeft = f.ticks;
        }
    }

    /** A Nightmare Ghost looms over the screen, like the curse of the Elder Guardian. */
    record Haunt(int ticks) {
        static final StreamCodec<RegistryFriendlyByteBuf, Haunt> CODEC = StreamCodec.ofMember(Haunt::encode, Haunt::decode);

        static void encode(Haunt h, RegistryFriendlyByteBuf buf) {
            buf.writeInt(h.ticks);
        }

        static Haunt decode(RegistryFriendlyByteBuf buf) {
            return new Haunt(buf.readInt());
        }

        static void handle(Haunt h, CustomPayloadEvent.Context context) {
            hauntLeft = h.ticks;
        }
    }

    /** Red flash when Infernos is summoned. */
    record Ember(int ticks, int color) {
        static final StreamCodec<RegistryFriendlyByteBuf, Ember> CODEC = StreamCodec.ofMember(Ember::encode, Ember::decode);

        static void encode(Ember e, RegistryFriendlyByteBuf buf) {
            buf.writeInt(e.ticks);
            buf.writeInt(e.color);
        }

        static Ember decode(RegistryFriendlyByteBuf buf) {
            return new Ember(buf.readInt(), buf.readInt());
        }

        static void handle(Ember e, CustomPayloadEvent.Context context) {
            emberLeft = e.ticks;
            emberTicks = e.ticks;
            emberColor = e.color;
        }
    }

    static volatile int emberLeft, emberTicks, emberColor;

    static void sendEmber(ServerPlayer player) {
        sendFlashColor(player, 25, 0x7FFF4D1A);
    }

    /** Screen flash that fades out; the colour is ARGB. */
    static void sendFlashColor(ServerPlayer player, int ticks, int color) {
        CHANNEL.send(new Ember(ticks, color), PacketDistributor.PLAYER.with(player));
    }

    static final int HAUNT_TICKS = 70;
    static volatile int hauntLeft;

    static void sendHaunt(ServerPlayer player) {
        CHANNEL.send(new Haunt(HAUNT_TICKS), PacketDistributor.PLAYER.with(player));
    }

    /** Frozen overlay: ticks left (0 removes it) and the struggle progress. */
    record Frozen(int left, int presses, int needed) {
        static final StreamCodec<RegistryFriendlyByteBuf, Frozen> CODEC = StreamCodec.ofMember(Frozen::encode, Frozen::decode);

        static void encode(Frozen f, RegistryFriendlyByteBuf buf) {
            buf.writeInt(f.left);
            buf.writeInt(f.presses);
            buf.writeInt(f.needed);
        }

        static Frozen decode(RegistryFriendlyByteBuf buf) {
            return new Frozen(buf.readInt(), buf.readInt(), buf.readInt());
        }

        static void handle(Frozen f, CustomPayloadEvent.Context context) {
            frozenLeft = f.left;
            frozenPresses = f.presses;
            frozenNeeded = f.needed;
        }
    }

    static volatile int frozenLeft, frozenPresses, frozenNeeded;

    static void sendFrozen(ServerPlayer player, int left, int presses, int needed) {
        CHANNEL.send(new Frozen(left, presses, needed), PacketDistributor.PLAYER.with(player));
    }

    static final int FLASH_TICKS = 24;
    static volatile int flashLeft;

    static void sendFlash(ServerPlayer player) {
        CHANNEL.send(new Flash(FLASH_TICKS), PacketDistributor.PLAYER.with(player));
    }

    /** Stamina bar being shown (client only). A combo of 0 hides the counter. */
    static volatile int combo, staminaLeft, staminaMax, beamLeft, beamMax;

    /** Last packet received (client only). */
    static volatile Stats latest;

    private static final SimpleChannel CHANNEL = ChannelBuilder
        .named(Identifier.fromNamespaceAndPath(EternalCraft.MODID, "main"))
        .clientAcceptedVersions(VersionTest.exact(9))
        .serverAcceptedVersions(VersionTest.exact(9))
        .networkProtocolVersion(9)
        .simpleChannel()
            .play()
                .clientbound()
                    .addMain(Stats.class, Stats.CODEC, Stats::handle)
                    .addMain(Stamina.class, Stamina.CODEC, Stamina::handle)
                    .addMain(Flash.class, Flash.CODEC, Flash::handle)
                    .addMain(Frozen.class, Frozen.CODEC, Frozen::handle)
                    .addMain(Haunt.class, Haunt.CODEC, Haunt::handle)
                    .addMain(Ember.class, Ember.CODEC, Ember::handle)
        .build();

    /** Forces the channel to be registered while the mod is being built. */
    static void init() { }

    /** Any item with stamina can use this; combo 0 shows only the bar. */
    static void sendStamina(ServerPlayer player, int combo, int left, int max) {
        CHANNEL.send(new Stamina(combo, left, max), PacketDistributor.PLAYER.with(player));
    }

    static void send(ServerPlayer player, Stats stats) {
        CHANNEL.send(stats, PacketDistributor.PLAYER.with(player));
    }
}
