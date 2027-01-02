package com.eternalcraft;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;

/** Inventory panel, mod XP bar, combat health bar, rune screen and item tooltips. */
public final class ClientGui {
    private static final Identifier ICONS = id("textures/gui/inventory.png");
    private static final Identifier RUNES = id("textures/gui/runes.png");
    private static final Identifier FROZEN_ICE = id("textures/gui/frozen_overlay.png");
    private static final Identifier HAUNT_FACE = id("textures/gui/haunt_face.png");
    private static final Identifier HAUNT_EYES = id("textures/gui/haunt_eyes.png");
    private static final Identifier XP_BACK = id("textures/gui/xp_bar_background.png");
    private static final Identifier BEAM_GUI = id("textures/gui/original_gui.png");
    private static final Identifier XP_FILL = id("textures/gui/xp_bar_progress.png");
    private static final int PANEL_WIDTH = 92, PANEL_HEIGHT = 138;

    private static final KeyMapping TOGGLE_XP = new KeyMapping("key.eternalcraft.toggle_xp",
        InputConstants.Type.KEYBOARD, InputConstants.KEY_G, KeyMapping.Category.register(id("main")));
    /** true: the mod level bar replaces the vanilla XP bar. */
    private static boolean modBar = true;

    private static InventoryScreen inventory;
    private static Button runeButton, resetButton;
    private static final List<Button> plusButtons = new ArrayList<>();

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(EternalCraft.MODID, path);
    }

    static void register(BusGroup bus) {
        DeferredRegister<MenuScreens.ScreenConstructor<?, ?>> screens =
            DeferredRegister.create(ClientRegistries.MENU_SCREEN, EternalCraft.MODID);
        screens.register("runes", () -> (MenuScreens.ScreenConstructor<RuneMenu, RuneScreen>) RuneScreen::new);
        screens.register(bus);
        AddGuiOverlayLayersEvent.BUS.addListener(ClientGui::layers);
        RegisterKeyMappingsEvent.BUS.addListener(ClientGui::keys);
        TickEvent.ClientTickEvent.Post.BUS.addListener(ClientGui::clientTick);
        ScreenEvent.Init.Post.BUS.addListener(ClientGui::inventoryInit);
        ScreenEvent.Render.Pre.BUS.addListener(ClientGui::inventoryUpdate);
        ScreenEvent.BackgroundRendered.BUS.addListener(ClientGui::inventoryPanel);
        ItemTooltipEvent.BUS.addListener(ClientGui::tooltip);
        PotentialTooltip.register();
    }

    private static void keys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_XP);
    }

    private static void clientTick(TickEvent.ClientTickEvent.Post event) {
        while (TOGGLE_XP.consumeClick()) modBar = !modBar;
        var mc = Minecraft.getInstance();
        if (mc.player == null) Net.beamMax = 0;
        if (mc.player == null) Net.staminaLeft = 0;
        else if (Net.staminaLeft > 0 && !mc.isPaused()) Net.staminaLeft--;
        if (mc.player == null) Net.frozenLeft = 0;
        else if (Net.frozenLeft > 0 && !mc.isPaused()) Net.frozenLeft--;
        if (mc.player == null) Net.flashLeft = 0;
        else if (Net.flashLeft > 0 && !mc.isPaused()) Net.flashLeft--;
        if (mc.player == null) Net.hauntLeft = 0;
        else if (Net.hauntLeft > 0 && !mc.isPaused()) Net.hauntLeft--;
        if (mc.player == null) Net.emberLeft = 0;
        else if (Net.emberLeft > 0 && !mc.isPaused()) Net.emberLeft--;
    }

    // ---- HUD ----

    private static boolean showModBar() {
        var mc = Minecraft.getInstance();
        return modBar && Net.latest != null && mc.player != null && mc.gameMode != null
            && mc.gameMode.canHurtPlayer() && !mc.player.isPassenger();
    }

    private static void layers(AddGuiOverlayLayersEvent event) {
        var draw = event.getLayeredDraw();
        // hide the vanilla XP bar and level number while the mod bar is on
        draw.addConditionTo(ForgeLayeredDraw.HOTBAR_AND_DECOS, ForgeLayeredDraw.BACKGROUND, () -> !showModBar());
        draw.addConditionTo(ForgeLayeredDraw.HOTBAR_AND_DECOS, ForgeLayeredDraw.EXPERIENCE_LEVEL, () -> !showModBar());
        draw.addConditionTo(ForgeLayeredDraw.HOTBAR_AND_DECOS, ForgeLayeredDraw.CONTEXTUAL_INFO, () -> !showModBar());
        draw.add(ForgeLayeredDraw.PRE_SLEEP_STACK, id("hud"), ClientGui::hud);
    }

    /** Half transparent ice over the screen, with the warning above the XP bar. */
    private static void frozen(GuiGraphicsExtractor graphics) {
        var font = Minecraft.getInstance().font;
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        // the original mod's frozenOverlay.png (already half transparent), stretched over the screen
        graphics.blit(GuiPipeline.TEXTURED, FROZEN_ICE, 0, 0, 0, 0, w, h, w, h, 0xFFFFFFFF);
        graphics.centeredText(font, "FROZEN!  Mash movement / attack", w / 2, h - 62, 0xFFFFFFFF);
    }

    /** Only the ghost's face, watching: the eyes open first, the face comes out of the dark, one blink. */
    private static void haunt(GuiGraphicsExtractor graphics) {
        int left = Net.hauntLeft, t = Net.HAUNT_TICKS - left;
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float out = Math.min(1.0F, left / 12.0F);
        graphics.fill(0, 0, w, h, (int) (150 * out * Math.min(1.0F, t / 8.0F)) << 24);
        // slowly comes closer, swaying a little
        int size = (int) (h * (0.55F + 0.3F * t / Net.HAUNT_TICKS));
        int x = (w - size) / 2 + (int) (Math.sin(t * 0.13) * size * 0.03);
        int y = (h - size) / 2 + (int) (Math.sin(t * 0.09) * size * 0.02);
        int face = (int) (230 * out * Math.max(0.0F, Math.min(1.0F, (t - 10) / 25.0F)));
        if (face > 0) graphics.blit(GuiPipeline.TEXTURED, HAUNT_FACE, x, y, 0, 0, size, size, size, size, face << 24 | 0xFFFFFF);
        boolean blink = t >= 44 && t < 47;
        int eyes = (int) (255 * out * Math.min(1.0F, t / 8.0F));
        if (!blink && eyes > 0) graphics.blit(GuiPipeline.TEXTURED, HAUNT_EYES, x, y, 0, 0, size, size, size, size, eyes << 24 | 0xFFFFFF);
    }

    private static void hud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        Net.Stats stats = Net.latest;
        if (mc.player != null && Net.frozenLeft > 0) frozen(graphics);
        if (mc.player != null && Net.hauntLeft > 0) haunt(graphics);
        if (mc.player != null && Net.emberLeft > 0) {
            int alpha = (Net.emberColor >>> 24) * Net.emberLeft / Math.max(1, Net.emberTicks);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | Net.emberColor & 0xFFFFFF);
        }
        if (mc.player == null || mc.level == null || stats == null) return;
        int center = graphics.guiWidth() / 2;
        stamina(graphics);
        beamBar(graphics);
        if (Net.flashLeft > 0) {
            int alpha = 150 * Net.flashLeft / Net.FLASH_TICKS;
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | 0x2070FF);
        }

        if (showModBar()) {
            int x = center - 91, y = graphics.guiHeight() - 29, width = 182;
            int filled = stats.level() >= 50 ? width : Math.min(width, stats.xp() * width / Math.max(1, stats.cap()));
            graphics.blit(GuiPipeline.TEXTURED, XP_BACK, x, y, 0, 0, width, 5, width, 5);
            if (filled > 0) graphics.blit(GuiPipeline.TEXTURED, XP_FILL, x, y, 0, 0, filled, 5, width, 5);
            // only the number, outlined like the vanilla level
            String level = Integer.toString(stats.level());
            int tx = center - mc.font.width(level) / 2, ty = y - 6;
            graphics.text(mc.font, level, tx + 1, ty, 0xFF000000, false);
            graphics.text(mc.font, level, tx - 1, ty, 0xFF000000, false);
            graphics.text(mc.font, level, tx, ty + 1, 0xFF000000, false);
            graphics.text(mc.font, level, tx, ty - 1, 0xFF000000, false);
            graphics.text(mc.font, level, tx, ty, 0xFF55C8FF, false);
        }

        // health bar of the mob being fought: bosses get the full bar, other mobs a short one
        if (stats.target() >= 0 && mc.level.getEntity(stats.target()) instanceof net.minecraft.world.entity.Mob mob && mob.isAlive()) {
            float fraction = Math.max(0, Math.min(1, mob.getHealth() / mob.getMaxHealth()));
            EternalMob eternal = mob instanceof EternalMob own ? own : null;
            boolean boss = eternal != null ? eternal.kind.isBoss() : mob.getMaxHealth() >= 200;
            float max = (eternal != null && boss ? eternal.kind.health : mob.getMaxHealth()) * stats.toughness();
            int width = boss ? 182 : 92;
            // the Ender Dragon and the Wither already have the vanilla bar at the top
            int top = eternal == null && boss ? 24 : 0;
            int x = center - width / 2, y = 13 + top;
            graphics.centeredText(mc.font, mob.getType().getDescription().getString() + " "
                + (int) Math.ceil(fraction * max) + " / " + (int) max, center, 3 + top, 0xFFFFFFFF);
            graphics.fill(x, y, x + width, y + 5, 0xFF000000);
            graphics.fill(x + 1, y + 1, x + width - 1, y + 4, 0xFF3A0808);
            int red = (int) Math.ceil((width - 2) * fraction);
            graphics.fill(x + 1, y + 1, x + 1 + red, y + 4, 0xFFB81410);
            graphics.fill(x + 1, y + 1, x + 1 + red, y + 2, 0xFFFF4A3A);
            if (stats.targetLevel() > 0) {
                graphics.centeredText(mc.font, "Lvl " + stats.targetLevel(), center, y + 8, 0xFFFFD700);
            }
        }

        if (stats.underLevel()) {
            graphics.centeredText(mc.font, "Your level is too low for this equipment!",
                center, graphics.guiHeight() - 68, 0xFFFF5555);
        }
    }

    /** Just left of the hotbar: the original blue bar, red when it is about to run out, with the combo count above. */
    private static void stamina(GuiGraphicsExtractor graphics) {
        int left = Net.staminaLeft, max = Net.staminaMax;
        if (left <= 0 || max <= 0) return;
        float fraction = Math.min(1.0F, (float) left / max);
        var player = Minecraft.getInstance().player;
        int width = 70;
        // hotbar starts 91 px left of the center; leave room for the offhand slot when it is used
        int gap = player != null && !player.getOffhandItem().isEmpty() ? 30 : 1;
        int x = Math.max(2, graphics.guiWidth() / 2 - 91 - gap - width), y = graphics.guiHeight() - 11;
        boolean low = fraction <= 0.35F;
        int filled = (int) Math.ceil(width * fraction);
        // original_gui.png: dark track at (0, 8), blue bar at (0, 0), red bar at (158, 16); bars are 8 px tall, middle 6 used
        graphics.blit(GuiPipeline.TEXTURED, BEAM_GUI, x - 1, y - 1, 0, 8, width + 2, 8, 256, 256); // 1 px outline
        graphics.blit(GuiPipeline.TEXTURED, BEAM_GUI, x, y, low ? 158 : 0, low ? 17 : 1, filled, 6, 256, 256);
        if (Net.combo > 0) {
            graphics.text(Minecraft.getInstance().font, "Combo x" + Net.combo, x, y - 11,
                low ? 0xFFFF5555 : 0xFFFFFFFF, true);
        }
    }

    /** Permafrost Sword: the original channeling bar (100x5, empty at v 77 and full at v 82). */
    private static void beamBar(GuiGraphicsExtractor graphics) {
        int max = Net.beamMax;
        var player = Minecraft.getInstance().player;
        if (max <= 0 || player == null) return;
        int filled = Math.max(0, Math.min(100, 100 * Net.beamLeft / max));
        // original place: bottom, left of the hotbar; on narrow screens it moves above the hearts
        int x = graphics.guiWidth() / 2 - 205 - (player.getOffhandItem().isEmpty() ? 0 : 20);
        int y = graphics.guiHeight() - 15;
        if (x < 2) {
            x = 2;
            y = graphics.guiHeight() - 62;
        }
        graphics.blit(GuiPipeline.TEXTURED, BEAM_GUI, x, y, 0, 77, 100, 5, 256, 256);
        if (filled > 0) graphics.blit(GuiPipeline.TEXTURED, BEAM_GUI, x, y, 0, 82, filled, 5, 256, 256);
    }

    // ---- inventory ----

    private static void command(String command) {
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    private static Button button(ScreenEvent.Init.Post event, String text, String command, int width, int height) {
        Button button = Button.builder(Component.literal(text), b -> command(command)).bounds(0, 0, width, height).build();
        event.addListener(button);
        return button;
    }

    private static void inventoryInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        inventory = screen;
        runeButton = button(event, "Runes", "ec runes", 50, 18);
        plusButtons.clear();
        for (String attribute : new String[]{"damage", "health", "mining"}) {
            plusButtons.add(button(event, "+", "ec add " + attribute, 14, 14));
        }
        resetButton = button(event, "Reset Masteries", "ec resetmasteries", PANEL_WIDTH - 6, 16);
        place();
    }

    /** The panel is hidden while the recipe book is open, because the book uses the same space. */
    private static boolean panelVisible() {
        return inventory.getGuiLeft() == (inventory.width - inventory.getXSize()) / 2 && Net.latest != null;
    }

    private static int panelX() {
        return Math.max(0, inventory.getGuiLeft() - PANEL_WIDTH - 2);
    }

    private static void place() {
        runeButton.setX(inventory.getGuiLeft());
        runeButton.setY(inventory.getGuiTop() + inventory.getYSize() + 2);
        boolean visible = panelVisible();
        int x = panelX(), y = inventory.getGuiTop();
        for (int i = 0; i < plusButtons.size(); i++) {
            Button plus = plusButtons.get(i);
            // AbstractWidget.visible is protected, so hidden buttons are moved off screen
            plus.setX(visible && Net.latest.points() > 0 ? x + PANEL_WIDTH - 18 : -2000);
            plus.setY(y + 30 + i * 18);
        }
        resetButton.setX(visible ? x + 3 : -2000);
        resetButton.setY(y + PANEL_HEIGHT - 19);
    }

    private static void inventoryUpdate(ScreenEvent.Render.Pre event) {
        if (event.getScreen() == inventory && runeButton != null) place();
    }

    private static void inventoryPanel(ScreenEvent.BackgroundRendered event) {
        if (event.getScreen() != inventory || inventory == null || !panelVisible()) return;
        var graphics = event.getGuiGraphics();
        var mc = Minecraft.getInstance();
        Net.Stats stats = Net.latest;
        var player = mc.player;
        int x = panelX(), y = inventory.getGuiTop();
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFF555555);
        graphics.fill(x + 1, y + 1, x + PANEL_WIDTH - 1, y + PANEL_HEIGHT - 1, 0xFF222222);
        graphics.text(mc.font, "Level " + stats.level(), x + 5, y + 5, 0xFFFFD700);
        graphics.text(mc.font, "Points: " + stats.points(), x + 5, y + 17, stats.points() > 0 ? 0xFF55FF55 : 0xFFAAAAAA);
        row(graphics, x, y + 28, 177, 7, number(stats.damage()));
        row(graphics, x, y + 46, 177, 37, (int) Math.ceil(player.getHealth()) + "/" + (int) player.getMaxHealth());
        row(graphics, x, y + 64, 178, 66, "+" + number(stats.mining()));
        row(graphics, x, y + 82, 178, 95, Integer.toString(player.getArmorValue()));
        row(graphics, x, y + 100, 178, 123, Integer.toString(CombatPotential.of(stats.damage(), player.getMaxHealth(),
            player.getArmorValue())));
    }

    private static void row(GuiGraphicsExtractor graphics, int x, int y, int u, int v, String text) {
        graphics.blit(GuiPipeline.TEXTURED, ICONS, x + 3, y, u, v, 17, 17, 256, 256);
        graphics.text(Minecraft.getInstance().font, text, x + 23, y + 5, 0xFFFFFFFF);
    }

    private static String number(float value) {
        return value == Math.round(value) ? Integer.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    // ---- tooltips ----

    private static void line(ItemTooltipEvent event, String text, int color) {
        event.getToolTip().add(Component.literal(text).withStyle(style -> style.withColor(color)));
    }

    private static void tooltip(ItemTooltipEvent event) {
        String name = Extras.idOf(event.getItemStack());
        if (name.isEmpty()) return;
        Integer required = Extras.LEVELS.get(name);
        if (required != null) {
            Net.Stats stats = Net.latest;
            boolean low = stats != null && stats.level() < required;
            line(event, "Requires level " + required, low ? 0xFF5555 : 0xAAAAAA);
            if (low) line(event, "Hurts you until you reach that level", 0xFF5555);
        }
        ItemInfo.describe(event.getItemStack(), (text, color) -> line(event, text, color));
    }

    private static final class RuneScreen extends AbstractContainerScreen<RuneMenu> {
        RuneScreen(RuneMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor graphics) {
            super.extractBackground(graphics);
            graphics.blit(GuiPipeline.TEXTURED, RUNES, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        }
    }
}
