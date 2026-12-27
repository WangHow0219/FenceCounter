package local.fencecounter;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.slf4j.LoggerFactory;

final class AnimalIcons {
    record Icon(Identifier texture, int width, int height) {}

    private static final EnumMap<PortraitPixels.Face, Optional<Icon>> PORTRAITS = new EnumMap<>(PortraitPixels.Face.class);
    private static final HashMap<String, Icon> SPECIES = new HashMap<>();

    private static Optional<Icon> bake(PortraitPixels.Face face) {
        var client = Minecraft.getInstance();
        Identifier source = Identifier.withDefaultNamespace(face.path);
        try (var stream = client.getResourceManager().open(source)) {
            var image = PortraitPixels.compose(face, ImageIO.read(stream));
            return Optional.of(upload("portrait/" + face.name().toLowerCase(Locale.ROOT), image));
        } catch (IOException exception) {
            LoggerFactory.getLogger("Fence Counter").warn("Could not bake portrait {}", source, exception);
            return Optional.empty();
        }
    }

    private static Icon upload(String path, BufferedImage image) {
        Identifier id = Identifier.fromNamespaceAndPath("fencecounter", path);
        int width = image.getWidth();
        int height = image.getHeight();
        var nativeImage = new NativeImage(width, height, false);
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) nativeImage.setPixel(col, row, image.getRGB(col, row));
        }
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, nativeImage));
        return new Icon(id, width, height);
    }

    static Icon forType(EntityType<?> type, boolean young) {
        PortraitPixels.Face face = null;
        if (type == EntityTypes.COW) face = young ? PortraitPixels.Face.CALF : PortraitPixels.Face.COW;
        if (type == EntityTypes.SHEEP) face = young ? PortraitPixels.Face.LAMB : PortraitPixels.Face.SHEEP;
        if (type == EntityTypes.PIG) face = young ? PortraitPixels.Face.PIGLET : PortraitPixels.Face.PIG;
        if (type == EntityTypes.CHICKEN) face = young ? PortraitPixels.Face.CHICK : PortraitPixels.Face.CHICKEN;
        if (face != null) {
            var portrait = PORTRAITS.computeIfAbsent(face, AnimalIcons::bake);
            if (portrait.isPresent()) return portrait.get();
        }
        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (entityId.getNamespace().equals("minecraft")) {
            String key = entityId.getPath();
            var art = SpeciesIcons.PORTRAITS.get(key);
            if (art != null) return SPECIES.computeIfAbsent(key, path -> upload("species/" + path, art.image()));
        }
        Identifier texture = entityId.withPath(path -> "textures/item/" + path + "_spawn_egg.png");
        if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) return null;
        return new Icon(texture, 16, 16);
    }

    static void drawWorld(SubmitNodeCollector collector, PoseStack stack, Icon icon, int x, int y, int size, int color) {
        int width = scaled(icon.width, icon.height, size);
        int height = scaled(icon.height, icon.width, size);
        float left = x + (size - width) / 2f;
        float top = y + (size - height) / 2f;
        collector.order(1).submitCustomGeometry(stack, RenderTypes.text(icon.texture), (pose, vertices) -> {
            vertex(vertices, pose, left, top, 0, 0, color);
            vertex(vertices, pose, left, top + height, 0, 1, color);
            vertex(vertices, pose, left + width, top + height, 1, 1, color);
            vertex(vertices, pose, left + width, top, 1, 0, color);
        });
    }

    static void drawPreview(GuiGraphicsExtractor gui, Icon icon, int x, int y, int size, int color) {
        int width = scaled(icon.width, icon.height, size);
        int height = scaled(icon.height, icon.width, size);
        int left = x + (size - width) / 2;
        int top = y + (size - height) / 2;
        gui.blit(RenderPipelines.GUI_TEXTURED, icon.texture, left, top,
            0, 0, width, height, icon.width, icon.height, icon.width, icon.height, color);
    }

    private static int scaled(int axis, int otherAxis, int size) {
        return Math.max(1, Math.round((float) size * axis / Math.max(axis, otherAxis)));
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
        vertices.addVertex(pose, x, y, 0.8f).setColor(color).setUv(u, v).setLight(LightCoordsUtil.FULL_BRIGHT);
    }
}