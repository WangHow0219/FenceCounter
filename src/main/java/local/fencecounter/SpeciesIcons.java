package local.fencecounter;

import java.awt.image.BufferedImage;
import java.util.Map;

import static java.util.Map.entry;

final class SpeciesIcons {
    record Art(String palette, String rows) {
        BufferedImage image() {
            String[] scanlines = rows.split("/");
            String[] colors = palette.split(" ");
            int width = scanlines[0].length();
            var image = new BufferedImage(width + 2, scanlines.length + 2, BufferedImage.TYPE_INT_ARGB);
            for (int row = 0; row < scanlines.length; row++) {
                if (scanlines[row].length() != width) throw new IllegalArgumentException("Unaligned icon: " + rows);
                for (int col = 0; col < width; col++) {
                    char pixel = scanlines[row].charAt(col);
                    if (pixel == '.') continue;
                    for (int dy = 0; dy < 3; dy++) {
                        for (int dx = 0; dx < 3; dx++) image.setRGB(col + dx, row + dy, 0xFF000000);
                    }
                }
            }
            for (int row = 0; row < scanlines.length; row++) {
                for (int col = 0; col < width; col++) {
                    char pixel = scanlines[row].charAt(col);
                    if (pixel == '.') continue;
                    int rgb = pixel == '0' ? 0x251D20 : Integer.parseInt(colors[pixel - '1'], 16);
                    image.setRGB(col + 1, row + 1, 0xFF000000 | rgb);
                }
            }
            return image;
        }
    }

    static final Map<String, Art> PORTRAITS = Map.ofEntries(
        icon("armadillo", "b37159 d99777 edb095", "..1111../.122221./12222221/12022021/.233332./..2332.."),
        icon("axolotl", "e48eaa ffc9dc b94b81", "3......3/33....33/.222222./32222223/32022023/.221122."),
        icon("bee", "f6c244 5c3624 fff7d0 a9daea", ".4....4./444..444/.111111./.222222./.103301./.111111."),
        icon("camel", "bf8e55 e9bd7a a37245", "1......1/12....21/.222222./.202202./..2222../..3303../..3333.."),
        icon("camel_husk", "736d45 b4a166 544739", "1......1/12....21/.222222./.202202./..2222../..3033../..3333.."),
        icon("cat", "ca762f f7ba68 fff2d5 76a846", "1......1/12....21/12211221/12422421/12022021/.233332./..3003.."),
        icon("donkey", "725f57 a9988a d3c5b3", ".1....1./.2....2./.1....1./.222222./.202202./..3333../..3003.."),
        icon("fox", "d96b2c ff9a43 fcf5df", "0......0/1......1/12....21/12222221/12022021/.332233./..3003.."),
        icon("frog", "b87332 e1a85a f8dc9c", ".22..22./12022021/12222221/12222221/.133331./..1111.."),
        icon("goat", "e6ddd2 fcf8ec 76614c b7a492", ".3....3./.3....3./12222221/.204402./.114411./..4004../...44..."),
        icon("happy_ghast", "fff8f0 ddd8de 854757 40364b", ".111111./11111111/11111111/11411411/11133111/12222221/.2.22.2."),
        icon("hoglin", "b77975 e6a09c 71424a f5e9cf", "3......3/31111113/11222211/12022021/42222224/44233244/.443344."),
        icon("horse", "6d3c2a ac6c48 d3a083 f3d9bc", ".1....1./.2.11.2./.221122./.204402./..2442../..3333../..3003.."),
        icon("llama", "b78a58 f3dfbe 745144", ".1....1./.2....2./.222222./.202202./..2222../..3333../..3003.."),
        icon("mooshroom", "a5272d e14f50 f1e4cd 764f4f", "..1221../.123221./..3333../33222233/.203302./.122221./..4004.."),
        icon("mule", "684538 a67e63 c5a38c", ".1....1./.2....2./.21..12./.211112./.202202./..3333../..3003.."),
        icon("nautilus", "a96147 f4c099 e78377 fce4bd", "..2222../.211112./22122312/21224312/.214333./..3030../..3.3.3."),
        icon("ocelot", "ad682f ecb850 f8deb0", "1......1/12....21/12122212/12022021/.222122./.233332./..3003.."),
        icon("panda", "42434a f7f2e6 bebdba", "11....11/11222211/22222222/21022012/21233212/.223322./..3003.."),
        icon("parrot", "bf3238 f45051 f6eee5 738cb1", "...11.../..1221../.122221./.230032./.223322./..2442../...44..."),
        icon("polar_bear", "b5a9a0 ece5df fff8ed", "11....11/12222221/23333332/23033032/23333332/.223322./..3003.."),
        icon("rabbit", "9c633c c18e62 e7b3a2 f5d4ad", ".1....1./.3....3./.3....3./.222222./.202202./..4344../..4444.."),
        icon("skeleton_horse", "9b9987 e0ddd0 6b665f", ".3....3./.2....2./.222222./.200002./..2222../..1331../..2002.."),
        icon("sniffer", "a44845 de6459 668746 e6c442", "..3333../.333333./12222221/12022021/14444441/.444444./..4004.."),
        icon("strider", "9c262c d75051 954759 d1949c", "3......3/4.1111.4/31222213/41222214/31200213/.122221./..1331.."),
        icon("trader_llama", "746a61 ece0ca 4e84b8 d6a856", ".1....1./.2....2./.334433./.202202./.242242./..2222../..2002.."),
        icon("turtle", "487845 76aa51 ace176", "..1111../.122221./12233221/12022021/12333321/.122221./..1111.."),
        icon("wolf", "8e8580 cbc3ba e9ded2", "1......1/12....21/12222221/12022021/.233332./..3003../...33..."),
        icon("zombie_horse", "456d4c 86a471 bcc485", ".1....1./.2....2./.211122./.203302./..2222../..3333../..3003.."),
        icon("zombie_nautilus", "50664a 8a9266 a7bf79 d4b49b", "..2222../.211112./22122312/21243312/.213333./..3030../..3.3.3.")
    );

    private static Map.Entry<String, Art> icon(String id, String palette, String rows) {
        return entry(id, new Art(palette, rows));
    }
}