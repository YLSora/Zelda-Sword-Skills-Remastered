package zeldaswordskills_remastered.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariants;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The local origin is the center of the raised floor. The ladder faces north before rotation. */
final class LinksTreeHouse {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final BlockPos origin;
    private final Rotation rotation;

    private LinksTreeHouse(BlockPos foot, Direction direction) {
        rotation = switch (direction) {
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.NONE;
        };
        origin = foot.relative(direction, 7).above(6);
    }

    static boolean place(ServerPlayer player, BlockPos foot, Direction direction) {
        var house = new LinksTreeHouse(foot, direction);
        house.trunk();
        house.porch();
        house.room();
        house.crown();
        ServerLevel level = player.serverLevel();
        // Check the entire plan, including the doorway and ladder clearance, before writing.
        for (var entry : house.blocks.entrySet()) {
            BlockPos pos = entry.getKey();
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).canBeReplaced() || !level.mayInteract(player, pos)
                    || (!entry.getValue().isAir() && player.getBoundingBox().intersects(new AABB(pos)))) return false;
        }
        house.build(level);
        return true;
    }

    private BlockPos pos(int x, int y, int z) {
        return origin.offset(new BlockPos(x, y, z).rotate(rotation));
    }

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    private void put(int x, int y, int z, BlockState state) {
        blocks.put(pos(x, y, z), state.rotate(rotation));
    }

    private void trunk() {
        // Run the bark continuously from the roots past the room to the fork of the tree.
        for (int y = -6; y <= 6; y++) {
            int radius = y <= -5 ? 5 : y <= 4 ? 4 : 3;
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius + 4) continue;
                put(x, y, z, Blocks.OAK_WOOD);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = 0; i < 3; i++) {
                BlockPos root = BlockPos.ZERO.relative(side, 4 + i).relative(side.getClockWise(), i + 1);
                for (int y = -6; y <= -2 - 2 * i; y++) {
                    put(root.getX(), y, root.getZ(), Blocks.OAK_WOOD);
                    BlockPos inner = root.relative(side.getOpposite());
                    put(inner.getX(), y, inner.getZ(), Blocks.OAK_WOOD);
                }
                blocks.putIfAbsent(pos(root.getX(), -1 - 2 * i, root.getZ()), Blocks.MOSS_CARPET.defaultBlockState());
            }
            for (int y = -6; y <= 4; y++) {
                BlockPos ridge = BlockPos.ZERO.relative(side, 3).relative(side.getCounterClockWise(), 3);
                put(ridge.getX(), y, ridge.getZ(), Blocks.OAK_LOG);
            }
        }
    }

    private void porch() {
        for (int y = -6; y < 0; y++) {
            put(0, y, -5, Blocks.OAK_WOOD);
            put(0, y, -6, Blocks.OAK_WOOD);
            if (y < -3 || y == -1) for (int side : new int[] {-1, 1}) put(side, y, -5, Blocks.OAK_WOOD);
        }
        for (int x = -3; x <= 3; x++) {
            int front = Math.abs(x) == 3 ? -5 : -6;
            for (int z = front; z <= -4; z++) {
                boolean rail = Math.abs(x) == 3 || z == front && x != 0;
                put(x, 0, z, rail ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS);
                put(x, 1, z, rail ? Blocks.SPRUCE_FENCE : Blocks.AIR);
                put(x, 2, z, Blocks.AIR);
            }
        }
        for (int y = -6; y <= 0; y++) {
            put(0, y, -7, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        put(0, 1, -7, Blocks.AIR);
        put(0, 2, -7, Blocks.AIR);
        for (int s : new int[] {-1, 1}) {
            put(2 * s, -1, -5, Blocks.OAK_WOOD);
            put(2 * s, 1, -5, Blocks.SPRUCE_FENCE);
            put(2 * s, 2, -6, Blocks.LANTERN);
            put(s, 1, -4, Blocks.OAK_WOOD);
            put(s, 2, -4, Blocks.OAK_WOOD);
            put(s * 2, 1, -4, Blocks.OAK_WOOD);
            put(s * 2, 2, -4, Blocks.GLASS_PANE);
            put(s * 2, 2, -3, Blocks.AIR);
        }
    }

    private void room() {
        // Hollow out the trunk. Keep the bark behind the painting and recess the windows.
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            put(x, 0, z, Blocks.OAK_PLANKS);
            for (int y = 1; y <= 3; y++) put(x, y, z, Blocks.AIR);
        }
        for (int y = 2; y <= 3; y++) {
            for (int i = -1; i <= 1; i++) {
                put(i, y, 3, Blocks.GLASS_PANE);
                put(i, y, 4, Blocks.AIR);
                put(3, y, i, Blocks.GLASS_PANE);
                put(4, y, i, Blocks.AIR);
            }
        }
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        put(0, 1, -3, door);
        put(0, 2, -3, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        var bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        put(-1, 1, 2, bed);
        put(0, 1, 2, bed.setValue(BedBlock.PART, BedPart.HEAD));
        put(2, 1, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
        put(-2, 1, 0, Blocks.OAK_FENCE);
        put(-2, 2, 0, Blocks.OAK_PRESSURE_PLATE);
        put(-1, 1, 0, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        put(-2, 1, -2, Blocks.CRAFTING_TABLE);
        put(-2, 1, -1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.EAST));
        put(0, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void crown() {
        // Large limbs emerge from different heights, with smaller crowns at their tips.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int rise = side.getAxis() == Direction.Axis.X ? 2 : 4;
            for (int i = 0; i <= 4; i++) {
                BlockPos limb = BlockPos.ZERO.relative(side, 3 + i).relative(side.getClockWise(), 2 - i / 3);
                int y = rise + i;
                put(limb.getX(), y, limb.getZ(), Blocks.OAK_WOOD);
                put(limb.getX(), y + 1, limb.getZ(), Blocks.OAK_WOOD);
                BlockPos elbow = limb.relative(side.getOpposite());
                if (i > 0) put(elbow.getX(), y, elbow.getZ(), Blocks.OAK_WOOD);
                if (i == 4) foliage(limb.getX(), y + 1, limb.getZ(), 3);
            }
        }
        foliage(-3, 6, -2, 4);
        foliage(2, 6, 3, 4);
        foliage(2, 8, -2, 5);
        foliage(-2, 9, 1, 4);
        foliage(0, 10, 0, 3);
    }

    private void foliage(int cx, int cy, int cz, int radius) {
        for (int y = -1; y <= 1; y++) {
            int r = radius - Math.abs(y);
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r + 1) continue;
                int variation = Math.floorMod(31 * (cx + x) + 17 * (cz + z) + 7 * y, 23);
                Block leaf = variation < 2 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES;
                var state = leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                blocks.putIfAbsent(pos(cx + x, cy + y, cz + z), state);
                if (y == -1 && variation < 4) blocks.putIfAbsent(pos(cx + x, cy - 2, cz + z), state);
            }
        }
    }

    private void build(ServerLevel level) {
        // Install both halves of doors and beds, and supports for hanging lights, before shape updates.
        blocks.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        blocks.forEach((pos, state) -> {
            if (state.getBlock() instanceof CrossCollisionBlock) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
            }
        });
        if (level.getBlockEntity(pos(2, 1, 1)) instanceof ChestBlockEntity chest) {
            List<Item> supplies = List.of(ZSSRegistries.getItem("hero_tunic_helmet"),
                    ZSSRegistries.getItem("hero_tunic_chestplate"), ZSSRegistries.getItem("hero_tunic_leggings"),
                    ZSSRegistries.getItem("hero_tunic_boots"), ZSSRegistries.KOKIRI_SWORD.get(),
                    ZSSRegistries.DEKU_SHIELD.get(), ZSSRegistries.NAVI_BOTTLE.get());
            for (int slot = 0; slot < supplies.size(); slot++) chest.setItem(slot, new ItemStack(supplies.get(slot)));
            chest.setChanged();
        }
        var painting = new Painting(level, pos(-2, 2, 1), rotation.rotate(Direction.EAST),
                level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT).getHolderOrThrow(PaintingVariants.PLANT));
        if (painting.survives()) level.addFreshEntity(painting);
    }
}
