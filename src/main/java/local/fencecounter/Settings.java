package local.fencecounter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

final class Settings {
    enum Layout { COMPACT, SEPARATE, NONZERO }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fencecounter.json");
    static volatile Settings current = new Settings();

    boolean enabled = true;
    Layout layout = Layout.SEPARATE;
    String font = "minecraft:default";
    int size = 100;
    int textColor = 0xFFFFFF;
    int backgroundColor = 0x212121;
    int backgroundOpacity = 92;
    int opacity = 100;
    boolean border = true;
    int borderColor = 0xF3F3F3;
    int borderWidth = 1;
    boolean icons = true;
    int iconSize = 8;
    int distance = 18;
    int heightPixels = Enclosure.DEFAULT_HEIGHT_PIXELS;

    static void load() {
        if (!Files.isRegularFile(FILE)) return;
        try (var reader = Files.newBufferedReader(FILE)) {
            Settings saved = GSON.fromJson(reader, Settings.class);
            if (saved != null) current = saved.normalized();
        } catch (IOException | RuntimeException exception) {
            LoggerFactory.getLogger("Fence Counter").warn("Could not read Fence Counter settings", exception);
        }
    }

    static void save(Settings settings) {
        current = settings.normalized();
        try {
            Files.createDirectories(FILE.getParent());
            try (var writer = Files.newBufferedWriter(FILE)) { GSON.toJson(current, writer); }
        } catch (IOException exception) {
            LoggerFactory.getLogger("Fence Counter").warn("Could not write Fence Counter settings", exception);
        }
    }

    private Settings normalized() {
        if (layout == null) layout = Layout.SEPARATE;
        if (font == null || Identifier.tryParse(font) == null) font = "minecraft:default";
        size = Math.clamp(size, 60, 150);
        backgroundOpacity = Math.clamp(backgroundOpacity, 0, 100);
        opacity = Math.clamp(opacity, 0, 100);
        borderWidth = Math.clamp(borderWidth, 1, 4);
        iconSize = Math.clamp(iconSize, 5, 12);
        distance = Math.clamp(distance, 4, 24);
        heightPixels = Math.clamp(heightPixels, 0, Enclosure.MAX_HEIGHT_PIXELS);
        return this;
    }
}