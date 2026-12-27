package local.fencecounter;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

final class Enclosure {
    static final double FACE_OFFSET = 0.505;
    static final int DEFAULT_HEIGHT_PIXELS = 7;
    static final int MAX_HEIGHT_PIXELS = 16;

    static double faceY(int fenceY, int heightPixels) {
        return fenceY + heightPixels / 16.0;
    }

    record Cell(int x, int z) {
        Cell step(Side side) { return new Cell(x + side.dx, z + side.dz); }
    }

    enum Side {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);

        final int dx;
        final int dz;

        Side(int dx, int dz) { this.dx = dx; this.dz = dz; }
    }

    enum Tile { OPEN, FENCE, WALL, UNKNOWN }
    record Edge(Cell fence, Side outward) {}
    record Pen(Set<Cell> inside, Set<Edge> edges) {}
    record Scan(Set<Cell> visited, Pen pen) {}

    static Edge nearestFace(Pen pen, double panelY, double eyeX, double eyeY, double eyeZ, int distance) {
        Edge chosen = null;
        double best = Double.POSITIVE_INFINITY;
        double vertical = eyeY - panelY;
        for (var edge : pen.edges()) {
            var side = edge.outward();
            double dx = eyeX - (edge.fence().x() + 0.5 + FACE_OFFSET * side.dx);
            double dz = eyeZ - (edge.fence().z() + 0.5 + FACE_OFFSET * side.dz);
            double facing = dx * side.dx + dz * side.dz;
            double squared = dx * dx + dz * dz + vertical * vertical;
            if (facing <= 0.10 || squared > distance * distance) continue;
            double score = squared + (dx * dx + dz * dz - facing * facing) * 2;
            if (score < best) {
                best = score;
                chosen = edge;
            }
        }
        return chosen;
    }

    static Scan scan(Cell start, Function<Cell, Tile> tileAt, int limit) {
        var visited = new HashSet<Cell>();
        if (tileAt.apply(start) != Tile.OPEN) return new Scan(visited, null);
        var pending = new ArrayDeque<Cell>();
        var edges = new HashSet<Edge>();
        boolean escaped = false;
        visited.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            Cell current = pending.removeFirst();
            for (Side side : Side.values()) {
                Cell next = current.step(side);
                switch (tileAt.apply(next)) {
                    case FENCE -> edges.add(new Edge(next, side));
                    case WALL -> { }
                    case UNKNOWN -> escaped = true;
                    case OPEN -> {
                        if (visited.add(next)) {
                            if (visited.size() > limit) return new Scan(visited, null);
                            pending.addLast(next);
                        }
                    }
                }
            }
        }
        return new Scan(visited, escaped || edges.isEmpty() ? null : new Pen(Set.copyOf(visited), Set.copyOf(edges)));
    }
}