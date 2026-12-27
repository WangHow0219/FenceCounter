package local.fencecounter;

import java.util.Set;
import java.util.function.Function;

public class EnclosureTest {
    public static void main(String[] args) {
        Function<Enclosure.Cell, Enclosure.Tile> fence = cell -> {
            if (cell.x() < -10 || cell.x() > 10 || cell.z() < -10 || cell.z() > 10) return Enclosure.Tile.UNKNOWN;
            boolean inRectangle = cell.x() >= 0 && cell.x() <= 6 && cell.z() >= 0 && cell.z() <= 3;
            return inRectangle && (cell.x() % 3 == 0 || cell.z() == 0 || cell.z() == 3)
                ? Enclosure.Tile.FENCE : Enclosure.Tile.OPEN;
        };
        var left = Enclosure.scan(new Enclosure.Cell(1, 1), fence, 64).pen();
        var right = Enclosure.scan(new Enclosure.Cell(4, 1), fence, 64).pen();
        check(left.inside().equals(Set.of(new Enclosure.Cell(1, 1), new Enclosure.Cell(1, 2),
            new Enclosure.Cell(2, 1), new Enclosure.Cell(2, 2))), "left enclosure excludes its neighbor and exterior");
        check(right.inside().size() == 4 && left.inside().stream().noneMatch(right.inside()::contains), "right enclosure is separate");
        var divider = new Enclosure.Cell(3, 1);
        check(left.edges().contains(new Enclosure.Edge(divider, Enclosure.Side.EAST))
            && right.edges().contains(new Enclosure.Edge(divider, Enclosure.Side.WEST)), "shared divider has opposite outward faces");
        double panelY = Enclosure.faceY(64, Enclosure.DEFAULT_HEIGHT_PIXELS);
        check(Enclosure.faceY(64, 0) == 64 && Enclosure.faceY(64, Enclosure.MAX_HEIGHT_PIXELS) == 65,
            "slider endpoints align the panel top with the block bottom and top");
        for (int pixels = 0; pixels < Enclosure.MAX_HEIGHT_PIXELS; pixels++) {
            check(Enclosure.faceY(-64, pixels + 1) - Enclosure.faceY(-64, pixels) == 1.0 / 16,
                "every slider step moves the panel exactly one block pixel");
        }
        var leftFront = Enclosure.nearestFace(left, panelY, 3.4, 66, -4, 18);
        var rightFront = Enclosure.nearestFace(right, panelY, 3.4, 66, -4, 18);
        check(leftFront.outward() == Enclosure.Side.NORTH && rightFront.outward() == Enclosure.Side.NORTH
            && leftFront.fence().x() < 3 && rightFront.fence().x() > 3, "both front signs are on their own pen");
        check(Enclosure.nearestFace(left, panelY, -3, 66, 1.8, 18).outward() == Enclosure.Side.WEST, "moving to the side switches the face");
        check(Enclosure.nearestFace(left, panelY, 3.4, 66, -30, 18) == null, "out-of-range signs are hidden");
        check(Enclosure.nearestFace(left, Enclosure.faceY(64, 0), 1.5, 68, -1, 4) == null
            && Enclosure.nearestFace(left, Enclosure.faceY(64, 16), 1.5, 68, -1, 4) != null,
            "display distance is measured from the adjusted height");
        check(Enclosure.scan(new Enclosure.Cell(1, 1), cell -> cell.equals(new Enclosure.Cell(1, 0))
            ? Enclosure.Tile.OPEN : fence.apply(cell), 64).pen() == null, "a gap does not accept the exterior");
        check(Enclosure.scan(new Enclosure.Cell(-1, 1), fence, 1024).pen() == null, "unknown boundary is not a wall");
        System.out.println("Enclosure tests passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}