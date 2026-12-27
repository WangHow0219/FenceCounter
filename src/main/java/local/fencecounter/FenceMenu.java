package local.fencecounter;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class FenceMenu implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() { return FenceMenu::create; }

    private static Screen create(Screen parent) {
        Settings current = Settings.current;
        Settings defaults = new Settings();
        var builder = ConfigBuilder.create().setParentScreen(parent).setTitle(label("title"));
        var entries = builder.entryBuilder();
        var category = builder.getOrCreateCategory(label("appearance"));
        var enabled = entries.startBooleanToggle(label("enabled"), current.enabled).setDefaultValue(defaults.enabled).build();
        var layout = entries.startEnumSelector(label("layout"), Settings.Layout.class, current.layout)
            .setEnumNameProvider(value -> label("layout." + value.name().toLowerCase(Locale.ROOT)))
            .setDefaultValue(defaults.layout).build();
        var font = entries.startStrField(label("font"), current.font).setDefaultValue(defaults.font)
            .setTooltip(label("font.tooltip"))
            .setErrorSupplier(value -> Identifier.tryParse(value) == null ? Optional.of(label("font.invalid")) : Optional.empty()).build();
        var size = entries.startIntSlider(label("size"), current.size, 60, 150).setDefaultValue(defaults.size).build();
        var panelHeight = entries.startIntSlider(label("height"), current.heightPixels, 0, Enclosure.MAX_HEIGHT_PIXELS)
            .setDefaultValue(defaults.heightPixels).build();
        var text = entries.startColorField(label("text"), current.textColor).setDefaultValue(defaults.textColor).build();
        var background = entries.startColorField(label("background"), current.backgroundColor).setDefaultValue(defaults.backgroundColor).build();
        var backgroundOpacity = entries.startIntSlider(label("backgroundOpacity"), current.backgroundOpacity, 0, 100)
            .setDefaultValue(defaults.backgroundOpacity).build();
        var opacity = entries.startIntSlider(label("opacity"), current.opacity, 0, 100).setDefaultValue(defaults.opacity).build();
        var border = entries.startBooleanToggle(label("border"), current.border).setDefaultValue(defaults.border).build();
        var borderColor = entries.startColorField(label("borderColor"), current.borderColor).setDefaultValue(defaults.borderColor).build();
        var borderWidth = entries.startIntSlider(label("borderWidth"), current.borderWidth, 1, 4).setDefaultValue(defaults.borderWidth).build();
        var icons = entries.startBooleanToggle(label("icons"), current.icons).setDefaultValue(defaults.icons).build();
        var iconSize = entries.startIntSlider(label("iconSize"), current.iconSize, 5, 12).setDefaultValue(defaults.iconSize).build();
        var distance = entries.startIntSlider(label("distance"), current.distance, 4, 24).setDefaultValue(defaults.distance).build();
        Supplier<Settings> draft = () -> {
            var settings = new Settings();
            settings.enabled = enabled.getValue();
            settings.layout = layout.getValue();
            settings.font = font.getValue();
            settings.size = size.getValue();
            settings.heightPixels = panelHeight.getValue();
            settings.textColor = text.getValue();
            settings.backgroundColor = background.getValue();
            settings.backgroundOpacity = backgroundOpacity.getValue();
            settings.opacity = opacity.getValue();
            settings.border = border.getValue();
            settings.borderColor = borderColor.getValue();
            settings.borderWidth = borderWidth.getValue();
            settings.icons = icons.getValue();
            settings.iconSize = iconSize.getValue();
            settings.distance = distance.getValue();
            return settings;
        };
        category.addEntry(new Preview(draft));
        for (var entry : List.of(enabled, layout, font, size, panelHeight, text, background, backgroundOpacity, opacity,
                border, borderColor, borderWidth, icons, iconSize, distance)) category.addEntry(entry);
        return builder.setSavingRunnable(() -> Settings.save(draft.get())).build();
    }

    private static Component label(String key) { return Component.translatable("fencecounter.menu." + key); }

    private static final class Preview extends AbstractConfigListEntry<Boolean> {
        private final Supplier<Settings> settings;

        Preview(Supplier<Settings> settings) {
            super(label("preview"), false);
            this.settings = settings;
        }

        @Override public Boolean getValue() { return false; }
        @Override public Optional<Boolean> getDefaultValue() { return Optional.empty(); }
        @Override public List<? extends GuiEventListener> children() { return List.of(); }
        @Override public List<? extends NarratableEntry> narratables() { return List.of(); }
        @Override public int getItemHeight() { return 100; }

        @Override public void extractRenderState(GuiGraphicsExtractor gui, int index, int y, int x, int width,
                int height, int mouseX, int mouseY, boolean hovered, float tick) {
            var font = Minecraft.getInstance().font;
            gui.centeredText(font, getFieldName(), x + width / 2, y + 2, 0xFFFFFFFF);
            Panel.drawPreview(gui, font, settings.get(), x + width / 2, y + 51, Math.max(1, width - 10));
        }
    }
}