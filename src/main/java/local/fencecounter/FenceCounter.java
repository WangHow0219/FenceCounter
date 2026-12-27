package local.fencecounter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FenceCounter implements ClientModInitializer {
    private static final int RADIUS = 32;
    private static final int DISCOVERY = 20;
    private static final int HEIGHT = 6;
    private static final int MAX_CELLS = (2 * RADIUS + 1) * (2 * RADIUS + 1);
    private ClientLevel world;
    private List<Display> displays = List.of();
    private int wait;

    private record Display(int y, Enclosure.Pen pen, List<Panel.Species> species, int total) {}

    private static final class Count {
        int adults;
        int young;
        void add(Animal animal) {
            if (animal.isBaby()) {
                young++;
            } else {
                adults++;
            }
        }
    }

    @Override public void onInitializeClient() {
        Settings.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(this::render);
    }

    private void tick(Minecraft client) {
        if (world != client.level) {
            world = client.level;
            displays = List.of();
            wait = 0;
        }
        if (world == null || client.player == null || !Settings.current.enabled) {
            displays = List.of();
            wait = 0;
            return;
        }
        if (wait-- > 0) return;
        wait = 9;
        displays = discover(world, client.player.blockPosition());
    }

    private static List<Display> discover(ClientLevel level, BlockPos origin) {
        var result = new ArrayList<Display>();
        var owners = new HashMap<BlockPos, Integer>();
        var counts = new ArrayList<Map<EntityType<?>, Count>>();
        for (int y = origin.getY() - HEIGHT; y <= origin.getY() + HEIGHT; y++) {
            final int floor = y;
            if (level.isOutsideBuildHeight(floor)) continue;
            var tiles = new HashMap<Enclosure.Cell, Enclosure.Tile>();
            var visited = new HashSet<Enclosure.Cell>();
            for (int x = origin.getX() - DISCOVERY; x <= origin.getX() + DISCOVERY; x++) {
                for (int z = origin.getZ() - DISCOVERY; z <= origin.getZ() + DISCOVERY; z++) {
                    if (!isFence(level, x, floor, z)) continue;
                    var fence = new Enclosure.Cell(x, z);
                    for (var side : Enclosure.Side.values()) {
                        var seed = fence.step(side);
                        if (visited.contains(seed)) continue;
                        var scan = Enclosure.scan(seed, cell -> tiles.computeIfAbsent(cell,
                            key -> tileAt(level, origin, floor, key)), MAX_CELLS);
                        visited.addAll(scan.visited());
                        if (scan.pen() == null) continue;
                        int index = result.size();
                        for (var cell : scan.pen().inside()) owners.put(new BlockPos(cell.x(), floor, cell.z()), index);
                        result.add(new Display(floor, scan.pen(), List.of(), 0));
                        counts.add(new HashMap<>());
                    }
                }
            }
        }
        for (var entity : level.entitiesForRendering()) {
            if (!(entity instanceof Animal animal) || !animal.isAlive()) continue;
            Integer owner = owners.get(animal.blockPosition());
            if (owner == null) continue;
            counts.get(owner).computeIfAbsent(animal.getType(), type -> new Count()).add(animal);
        }
        for (int index = 0; index < result.size(); index++) {
            Display display = result.get(index);
            var species = counts.get(index).entrySet().stream()
                .sorted(Comparator.comparing(entry -> BuiltInRegistries.ENTITY_TYPE.getKey(entry.getKey()).toString()))
                .map(entry -> {
                    Count count = entry.getValue();
                    return new Panel.Species(entry.getKey(), count.adults, count.young);
                }).toList();
            result.set(index, new Display(display.y, display.pen, species,
                species.stream().mapToInt(entry -> entry.adults() + entry.young()).sum()));
        }
        return List.copyOf(result);
    }

    private static boolean isFence(ClientLevel level, int x, int y, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return false;
        var state = level.getBlockState(new BlockPos(x, y, z));
        return state.is(BlockTags.FENCES) || state.getBlock() instanceof FenceGateBlock;
    }

    private static Enclosure.Tile tileAt(ClientLevel level, BlockPos origin, int y, Enclosure.Cell cell) {
        int x = cell.x();
        int z = cell.z();
        if (Math.abs(x - origin.getX()) > RADIUS || Math.abs(z - origin.getZ()) > RADIUS
            || !level.hasChunk(x >> 4, z >> 4)) return Enclosure.Tile.UNKNOWN;
        var pos = new BlockPos(x, y, z);
        var state = level.getBlockState(pos);
        if (state.is(BlockTags.FENCES) || state.getBlock() instanceof FenceGateBlock) return Enclosure.Tile.FENCE;
        if (state.isCollisionShapeFullBlock(level, pos)) {
            var above = pos.above();
            if (level.getBlockState(above).isCollisionShapeFullBlock(level, above)) return Enclosure.Tile.WALL;
        }
        return Enclosure.Tile.OPEN;
    }

    private void render(LevelRenderContext context) {
        var client = Minecraft.getInstance();
        Settings settings = Settings.current;
        if (!settings.enabled || settings.opacity == 0 || client.level != world || displays.isEmpty()) return;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        for (var display : displays) {
            double panelY = Enclosure.faceY(display.y, settings.heightPixels);
            Enclosure.Edge face = Enclosure.nearestFace(display.pen, panelY, camera.x, camera.y, camera.z, settings.distance);
            if (face == null) continue;
            var side = face.outward();
            var stack = context.poseStack();
            stack.pushPose();
            stack.translate(face.fence().x() + 0.5 + Enclosure.FACE_OFFSET * side.dx - camera.x,
                panelY - camera.y,
                face.fence().z() + 0.5 + Enclosure.FACE_OFFSET * side.dz - camera.z);
            float angle = switch (side) {
                case NORTH -> 180;
                case EAST -> 90;
                case SOUTH -> 0;
                case WEST -> -90;
            };
            stack.mulPose(new Matrix4f().rotationY((float) Math.toRadians(angle)));
            Panel.drawWorld(context.submitNodeCollector(), stack, client.font, settings, display.species, display.total);
            stack.popPose();
        }
    }

}