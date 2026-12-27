package local.fencecounter;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

final class PortraitPixels {
    record Part(int u, int v, int width, int height, int x, int y) {}

    enum Face {
        COW("cow/cow_temperate", 64, 64, 10, 9,
            part(6, 6, 8, 8, 1, 1), part(23, 1, 1, 3, 0, 0), part(23, 1, 1, 3, 9, 0), part(2, 34, 6, 3, 2, 6)),
        CALF("cow/cow_temperate_baby", 64, 64, 8, 7,
            part(5, 23, 6, 6, 1, 1), part(5, 30, 1, 2, 0, 0), part(9, 30, 1, 2, 7, 0), part(13, 30, 4, 3, 2, 4)),
        SHEEP("sheep/sheep", 64, 32, 6, 6, part(8, 8, 6, 6, 0, 0)),
        LAMB("sheep/sheep_baby", 64, 32, 5, 5, part(5, 5, 5, 5, 0, 0)),
        PIG("pig/pig_temperate", 64, 64, 8, 8, part(8, 8, 8, 8, 0, 0), part(17, 17, 4, 3, 2, 4)),
        PIGLET("pig/pig_temperate_baby", 32, 32, 7, 6,
            part(6, 21, 7, 6, 0, 0), part(7, 28, 3, 2, 2, 3)),
        CHICKEN("chicken/chicken_temperate", 64, 32, 4, 6,
            part(3, 3, 4, 6, 0, 0), part(16, 2, 4, 2, 0, 2), part(16, 6, 2, 2, 1, 4)),
        CHICK("chicken/chicken_temperate_baby", 16, 16, 4, 4, part(4, 4, 4, 4, 0, 0), part(11, 9, 2, 1, 1, 2));

        final String path;
        final int sourceWidth;
        final int sourceHeight;
        final int width;
        final int height;
        final List<Part> parts;

        Face(String path, int sourceWidth, int sourceHeight, int width, int height, Part... parts) {
            this.path = "textures/entity/" + path + ".png";
            this.sourceWidth = sourceWidth;
            this.sourceHeight = sourceHeight;
            this.width = width;
            this.height = height;
            this.parts = List.of(parts);
        }
    }

    private static Part part(int u, int v, int width, int height, int x, int y) {
        return new Part(u, v, width, height, x, y);
    }

    static BufferedImage compose(Face face, BufferedImage source) throws IOException {
        if (source == null || source.getWidth() % face.sourceWidth != 0
            || source.getHeight() % face.sourceHeight != 0
            || source.getWidth() / face.sourceWidth != source.getHeight() / face.sourceHeight) {
            throw new IOException("Unexpected portrait texture dimensions: " + face.path);
        }
        int scale = source.getWidth() / face.sourceWidth;
        var output = new BufferedImage(face.width + 2, face.height + 2, BufferedImage.TYPE_INT_ARGB);
        for (Part part : face.parts) {
            for (int row = 0; row < part.height; row++) {
                for (int col = 0; col < part.width; col++) {
                    int pixel = source.getRGB((part.u + col) * scale + scale / 2, (part.v + row) * scale + scale / 2);
                    if ((pixel >>> 24) != 0) output.setRGB(part.x + col + 1, part.y + row + 1, pixel);
                }
            }
        }
        int width = output.getWidth();
        int height = output.getHeight();
        int[] pixels = output.getRGB(0, 0, width, height, null, 0, width);
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                if ((pixels[row * width + col] >>> 24) == 0) continue;
                for (int yy = Math.max(0, row - 1); yy <= Math.min(height - 1, row + 1); yy++) {
                    for (int xx = Math.max(0, col - 1); xx <= Math.min(width - 1, col + 1); xx++) {
                        if ((pixels[yy * width + xx] >>> 24) == 0) output.setRGB(xx, yy, 0xFF000000);
                    }
                }
            }
        }
        return output;
    }
}