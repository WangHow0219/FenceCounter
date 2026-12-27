package local.fencecounter;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

final class Panel {
    record Species(EntityType<?> type, int adults, int young) {}
    private record Row(Component text, AnimalIcons.Icon icon) {}

    private interface Painter {
        void rect(int x, int y, int width, int height, int color);
        void text(Component text, int x, int y, int color);
        void icon(AnimalIcons.Icon icon, int x, int y, Settings settings);
    }

    static void drawWorld(SubmitNodeCollector collector, PoseStack stack, Font font, Settings settings,
                          List<Species> species, int total) {
        draw(font, settings, species, total, (width, height) -> {
            float scale = Math.min(0.0105f * settings.size / 100, Math.min(0.92f / width, 0.74f / height));
            stack.scale(scale, -scale, scale);
            stack.translate(-width / 2f, 0, 0);
            return new Painter() {
                public void rect(int x, int y, int w, int h, int color) {
                    collector.submitTextBackground(stack, x, y, x + w, y + h, color, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT);
                }

                public void icon(AnimalIcons.Icon icon, int x, int y, Settings settings) {
                    AnimalIcons.drawWorld(collector, stack, icon, x, y, settings.iconSize, argb(0xFFFFFF, settings.opacity));
                }

                public void text(Component text, int x, int y, int color) {
                    if (color >>> 24 < 4) return;
                    stack.pushPose();
                    stack.translate(0, 0, 0.8f);
                    collector.submitText(stack, x, y, text.getVisualOrderText(), false, Font.DisplayMode.NORMAL,
                        LightCoordsUtil.FULL_BRIGHT, color, 0, 0);
                    stack.popPose();
                }
            };
        });
    }

    static void drawPreview(GuiGraphicsExtractor gui, Font font, Settings settings, int centerX, int baselineY, int availableWidth) {
        if (settings.opacity == 0) return;
        gui.pose().pushMatrix();
        try {
            draw(font, settings, List.of(new Species(EntityTypes.COW, 3, 2), new Species(EntityTypes.SHEEP, 4, 0)), 9,
                (width, height) -> {
                    float scale = Math.min(settings.size / 100f, Math.min((float) availableWidth / width, 48f / height));
                    float previewY = baselineY - 1.25f * settings.heightPixels;
                    gui.pose().translate(centerX - width * scale / 2f, previewY);
                    gui.pose().scale(scale, scale);
                    return new Painter() {
                        public void rect(int x, int y, int w, int h, int color) { gui.fill(x, y, x + w, y + h, color); }
                        public void icon(AnimalIcons.Icon icon, int x, int y, Settings settings) {
                            AnimalIcons.drawPreview(gui, icon, x, y, settings.iconSize, argb(0xFFFFFF, settings.opacity));
                        }
                        public void text(Component text, int x, int y, int color) {
                            if (color >>> 24 >= 4) gui.text(font, text, x, y, color, false);
                        }
                    };
                });
        } finally {
            gui.pose().popMatrix();
        }
    }

    @FunctionalInterface
    private interface LayoutPainter { Painter create(int width, int height); }

    private static void draw(Font font, Settings settings, List<Species> species, int total, LayoutPainter target) {
        var rows = new ArrayList<Row>();
        Identifier id = settings.font == null ? null : Identifier.tryParse(settings.font);
        var face = id == null ? FontDescription.DEFAULT : new FontDescription.Resource(id);
        rows.add(new Row(Component.translatable("fencecounter.panel.total", total).withStyle(style -> style.withFont(face)), null));
        for (Species entry : species) {
            var name = entry.type.getDescription();
            if (settings.layout == Settings.Layout.COMPACT) {
                rows.add(new Row(Component.translatable("fencecounter.panel.compact", name, entry.adults, entry.young)
                    .withStyle(style -> style.withFont(face)), settings.icons ? AnimalIcons.forType(entry.type, entry.adults == 0) : null));
            } else {
                if (settings.layout != Settings.Layout.NONZERO || entry.adults != 0) {
                    rows.add(new Row(Component.translatable("fencecounter.panel.adults", name, entry.adults)
                        .withStyle(style -> style.withFont(face)), settings.icons ? AnimalIcons.forType(entry.type, false) : null));
                }
                if (settings.layout != Settings.Layout.NONZERO || entry.young != 0) {
                    rows.add(new Row(Component.translatable("fencecounter.panel.young", name, entry.young)
                        .withStyle(style -> style.withFont(face)), settings.icons ? AnimalIcons.forType(entry.type, true) : null));
                }
            }
        }
        int iconSpace = settings.icons && !species.isEmpty() ? settings.iconSize + 3 : 0;
        int line = Math.max(font.lineHeight, settings.icons ? settings.iconSize : 0) + 2;
        int inset = settings.border ? settings.borderWidth : 0;
        int margin = inset + 4;
        int width = Math.max(48, rows.stream().mapToInt(row -> font.width(row.text) + (row.icon != null ? iconSpace : 0))
            .max().orElse(0) + 2 * margin);
        int height = rows.size() * line + 2 * margin - 2;
        Painter painter = target.create(width, height);
        int background = argb(settings.backgroundColor, settings.opacity * settings.backgroundOpacity / 100);
        int border = argb(settings.borderColor, settings.opacity);
        int foreground = argb(settings.textColor, settings.opacity);
        if (inset > 0) {
            painter.rect(0, 0, width, inset, border);
            painter.rect(0, height - inset, width, inset, border);
            painter.rect(0, inset, inset, height - 2 * inset, border);
            painter.rect(width - inset, inset, inset, height - 2 * inset, border);
        }
        if (background >>> 24 != 0) painter.rect(inset, inset, width - 2 * inset, height - 2 * inset, background);
        for (int index = 0; index < rows.size(); index++) {
            Row row = rows.get(index);
            int y = margin + index * line;
            if (row.icon != null) painter.icon(row.icon, margin, y + (line - 2 - settings.iconSize) / 2, settings);
            painter.text(row.text, margin + (row.icon != null ? iconSpace : 0), y + (line - 2 - font.lineHeight) / 2, foreground);
        }
    }

    private static int argb(int color, int opacity) {
        return (opacity * 255 / 100 << 24) | (color & 0xFFFFFF);
    }
}