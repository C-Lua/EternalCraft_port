package com.eternalcraft;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;

/** Tooltip line with the Combat Potential icon of the original mod and the number. */
final class PotentialTooltip implements ClientTooltipComponent {
    record Line(int value) implements TooltipComponent {}

    private static final Identifier ICONS =
        Identifier.fromNamespaceAndPath(EternalCraft.MODID, "textures/gui/inventory.png");
    private static final String PREFIX = "Combat Potential: ";

    private final String text;

    private PotentialTooltip(Line line) {
        text = Integer.toString(line.value());
    }

    static void register() {
        RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(
            (RegisterClientTooltipComponentFactoriesEvent event) -> event.register(Line.class, PotentialTooltip::new));
        RenderTooltipEvent.GatherComponents.BUS.addListener(PotentialTooltip::gather);
    }

    /** Replaces the text line written by ItemInfo with the icon line. */
    private static void gather(RenderTooltipEvent.GatherComponents event) {
        var elements = event.getTooltipElements();
        for (int i = 0; i < elements.size(); i++) {
            var raw = new StringBuilder();
            elements.get(i).left().ifPresent(found -> found.visit(part -> {
                raw.append(part);
                return Optional.empty();
            }));
            String line = raw.toString();
            if (!line.startsWith(PREFIX)) continue;
            int value = Integer.parseInt(line.substring(PREFIX.length()));
            var player = Minecraft.getInstance().player;
            String name = Extras.idOf(event.getItemStack());
            // these two swords get extra attack from the player while held (Extras): add it
            if (player != null && name.equals("colossus_sword")) {
                value += (int) (Math.max(0, player.getMaxHealth() - 25) * 3);
            }
            if (name.equals("occult_sword") && Net.latest != null) value += Math.min(7, Net.latest.level() / 5) * 3;
            elements.set(i, Either.right(new Line(value)));
        }
    }

    @Override
    public int getHeight(Font font) {
        return 19;
    }

    @Override
    public int getWidth(Font font) {
        return 21 + font.width(text);
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        graphics.blit(GuiPipeline.TEXTURED, ICONS, x, y, 178, 123, 17, 17, 256, 256);
        graphics.text(font, text, x + 21, y + 5, 0xFFFFAA00);
    }
}
