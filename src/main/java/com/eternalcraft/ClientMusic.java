package com.eternalcraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

/** Volume and mute of the boss songs, changed in the mod's Config screen (client only). */
final class ClientMusic {
    private static double volume = 1.0;
    private static boolean muted;

    static void register(FMLJavaModLoadingContext context) {
        load();
        PlaySoundEvent.BUS.addListener(ClientMusic::onPlaySound);
        ConfigScreenHandler.ConfigScreenFactory.register(context, parent -> new ConfigScreen(parent));
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("eternalcraft-music.properties");
    }

    private static void load() {
        if (!Files.exists(file())) return;
        var values = new Properties();
        try (var in = Files.newInputStream(file())) {
            values.load(in);
            volume = Math.max(0.0, Math.min(1.0, Double.parseDouble(values.getProperty("volume", "1.0"))));
            muted = Boolean.parseBoolean(values.getProperty("muted", "false"));
        } catch (IOException | NumberFormatException e) {
            volume = 1.0;
        }
    }

    private static void save() {
        var values = new Properties();
        values.setProperty("volume", Double.toString(volume));
        values.setProperty("muted", Boolean.toString(muted));
        try (var out = Files.newOutputStream(file())) {
            values.store(out, "EternalCraft music");
        } catch (IOException e) {
            System.err.println("EternalCraft: could not save the music settings: " + e);
        }
    }

    private static void onPlaySound(PlaySoundEvent event) {
        var sound = event.getSound();
        if (sound == null || sound instanceof Song) return;
        var id = sound.getIdentifier();
        if (id.getNamespace().equals(EternalCraft.MODID) && id.getPath().startsWith("music.")) {
            event.setSound(new Song(sound));
        }
    }

    /** The same song, with a volume that follows the settings while it plays. */
    private static final class Song extends AbstractTickableSoundInstance {
        private final double songX, songY, songZ;

        Song(SoundInstance original) {
            super(SoundEvent.createVariableRangeEvent(original.getIdentifier()), original.getSource(),
                SoundInstance.createUnseededRandom());
            songX = original.getX();
            songY = original.getY();
            songZ = original.getZ();
            // the distance fade is done in tick()
            attenuation = SoundInstance.Attenuation.NONE;
            relative = true;
            tick();
        }

        @Override
        public boolean canStartSilent() {
            return true; // a muted song can be unmuted in the middle
        }

        @Override
        public void tick() {
            var player = Minecraft.getInstance().player;
            double distance = player == null ? 0 : Math.sqrt(player.distanceToSqr(songX, songY, songZ));
            volume = muted ? 0.0F : (float) (ClientMusic.volume * Math.max(0.0, 1.0 - distance / 64.0));
        }
    }

    private static final class ConfigScreen extends Screen {
        private final Screen parent;

        ConfigScreen(Screen parent) {
            super(Component.literal("EternalCraft"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int x = width / 2 - 100, y = height / 4;
            addRenderableWidget(new StringWidget(x, y, 200, 20, Component.literal("EternalCraft music"), font));
            addRenderableWidget(new VolumeSlider(x, y + 28));
            addRenderableWidget(Button.builder(muteText(), button -> {
                muted = !muted;
                button.setMessage(muteText());
            }).bounds(x, y + 52, 200, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(x, y + 88, 200, 20).build());
        }

        private static Component muteText() {
            return Component.literal("Music: " + (muted ? "Muted" : "On"));
        }

        @Override
        public void onClose() {
            save();
            minecraft.gui.setScreen(parent);
        }
    }

    private static final class VolumeSlider extends AbstractSliderButton {
        VolumeSlider(int x, int y) {
            super(x, y, 200, 20, Component.empty(), ClientMusic.volume);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Music volume: " + Math.round(value * 100) + "%"));
        }

        @Override
        protected void applyValue() {
            ClientMusic.volume = value;
        }
    }
}
