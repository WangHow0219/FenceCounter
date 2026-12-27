package local.fencecounter;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

public final class PortraitPixelsTest {
    public static void main(String[] args) throws Exception {
        var grid = new BufferedImage(480, 236, BufferedImage.TYPE_INT_RGB);
        var graphics = grid.createGraphics();
        graphics.setColor(new Color(0xB0AC9E));
        graphics.fillRect(0, 0, grid.getWidth(), grid.getHeight());
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        var distinct = new HashSet<String>();
        try (var game = new ZipFile(args[0])) {
            for (var face : PortraitPixels.Face.values()) {
                var resource = game.getEntry("assets/minecraft/" + face.path);
                try (var stream = game.getInputStream(resource)) {
                    var image = PortraitPixels.compose(face, ImageIO.read(stream));
                    int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
                    if (!distinct.add(Arrays.toString(pixels)) || Arrays.stream(pixels).noneMatch(pixel -> pixel == 0xFF000000)
                        || Arrays.stream(pixels).filter(pixel -> pixel != 0 && pixel != 0xFF000000).count() < 10) {
                        throw new AssertionError("Missing face details or outline: " + face);
                    }
                    int left = (face.ordinal() / 2) * 120;
                    int top = (face.ordinal() % 2) * 118;
                    int scale = 72 / Math.max(image.getWidth(), image.getHeight());
                    graphics.drawImage(image, left + (120 - image.getWidth() * scale) / 2, top + 8,
                        image.getWidth() * scale, image.getHeight() * scale, null);
                    graphics.setColor(Color.BLACK);
                    graphics.drawString(face.name(), left + 12, top + 102);
                }
            }
        } finally {
            graphics.dispose();
        }
        if (args.length > 1) ImageIO.write(grid, "PNG", new File(args[1]));
        System.out.println("Eight distinct outlined portraits verified");
        var speciesGrid = new BufferedImage(720, 500, BufferedImage.TYPE_INT_RGB);
        var speciesGraphics = speciesGrid.createGraphics();
        try {
            speciesGraphics.setColor(new Color(0xB0AC9E));
            speciesGraphics.fillRect(0, 0, speciesGrid.getWidth(), speciesGrid.getHeight());
            speciesGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int index = 0;
            for (String key : new java.util.TreeSet<>(SpeciesIcons.PORTRAITS.keySet())) {
                var image = SpeciesIcons.PORTRAITS.get(key).image();
                int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
                if (!distinct.add(Arrays.toString(pixels)) || Arrays.stream(pixels).noneMatch(pixel -> pixel == 0xFF000000)
                    || Arrays.stream(pixels).filter(pixel -> pixel != 0 && pixel != 0xFF000000).count() < 10) {
                    throw new AssertionError("Missing distinct outlined icon for " + key);
                }
                int left = index % 6 * 120;
                int top = index / 6 * 100;
                speciesGraphics.drawImage(image, left + (120 - image.getWidth() * 6) / 2, top + 8,
                    image.getWidth() * 6, image.getHeight() * 6, null);
                speciesGraphics.setColor(Color.BLACK);
                speciesGraphics.drawString(key, left + 8, top + 85);
                index++;
            }
        } finally {
            speciesGraphics.dispose();
        }
        if (args.length > 1) ImageIO.write(speciesGrid, "PNG", new File(new File(args[1]).getParentFile(), "species-icons.png"));
        System.out.println(SpeciesIcons.PORTRAITS.size() + " distinct species icons verified");
    }
}