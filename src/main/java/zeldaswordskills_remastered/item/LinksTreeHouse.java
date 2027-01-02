package zeldaswordskills_remastered.item;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.IntStream;

/** The local origin is the center of the raised floor. The ladder faces north before rotation. */
final class LinksTreeHouse {
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int LADDER_Z = -7;
    private static final int SWORD_Z = LADDER_Z - 5;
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
        origin = foot.relative(direction, -LADDER_Z).above(6);
    }

    static boolean place(ServerPlayer player, BlockPos foot, Direction direction) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-4, 0, -4), feet.offset(4, 8, 4))) {
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }

        var house = new LinksTreeHouse(foot, direction);
        house.trunk();
        house.branches();
        house.porch();
        house.room();
        house.crown();
        house.cellar();
        house.swordChest();
        // Only the player's clearing needs to be empty. Check the entire build for permission before overwriting.
        for (BlockPos pos : house.blocks.keySet()) {
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) {
                return false;
            }
        }
        house.build(level, player);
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
        // Offset each cross-section so the roots lean into the room and the trunk bends back above it.
        layer(-6, -1, 0.5, 5.1, 4.9);
        layer(-5, -1.5, 0.65, 4.35, 4.3);
        layer(-4, -1.7, 0.5, 3.55, 3.7);
        layer(-3, -1.25, 0.25, 3.15, 3.4);
        layer(-2, -0.75, 0, 3.15, 3.5);
        layer(-1, -0.25, 0, 3.5, 3.7);
        layer(0, 0, 0, 3.9, 4.15);
        layer(1, 0, 0, 4, 4);
        layer(2, 0.15, 0, 4.2, 4.05);
        layer(3, 0.25, 0, 4.25, 4.1);
        layer(4, 0.45, 0.25, 4.25, 4.1);
        layer(5, 1, 0.5, 3.25, 2.8);
        layer(6, 1.5, 1, 2.35, 2.15);

        limb(1.45, new BlockPos(-3, -2, 1), new BlockPos(-5, -4, 0), new BlockPos(-7, -6, -2));
        limb(1.2, new BlockPos(-2, -3, -1), new BlockPos(-4, -4, -3), new BlockPos(-4, -5, -5), new BlockPos(-5, -6, -6));
        limb(1.2, new BlockPos(-2, -3, 2), new BlockPos(-5, -4, 3), new BlockPos(-6, -6, 5));
        limb(1.1, new BlockPos(-1, -4, 2), new BlockPos(0, -5, 5), new BlockPos(2, -6, 6));
        limb(1.3, new BlockPos(0, -3, 1), new BlockPos(4, -4, 2), new BlockPos(6, -6, 4));
        limb(1.15, new BlockPos(1, -3, 0), new BlockPos(3, -4, -1), new BlockPos(5, -5, -2), new BlockPos(7, -6, -1));
        limb(1.1, new BlockPos(0, -3, -2), new BlockPos(2, -4, -4), new BlockPos(4, -6, -5));
        limb(1.2, new BlockPos(-1, -3, -2), new BlockPos(-1, -4, -4), new BlockPos(0, -6, -6));
        limb(1, new BlockPos(-1, -3, -1), new BlockPos(0, -2, -4), new BlockPos(0, -1, -5));
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            if (Math.floorMod(x * 23 + z * 7, 5) >= 3) continue;
            for (int y = -4; y >= -6; y--) {
                BlockPos root = pos(x, y, z);
                if (blocks.containsKey(root)) {
                    blocks.putIfAbsent(root.above(), Blocks.MOSS_CARPET.defaultBlockState());
                    break;
                }
            }
        }
    }

    private void layer(int y, double cx, double cz, double rx, double rz) {
        for (int x = Mth.ceil(cx - rx); x <= cx + rx; x++) {
            for (int z = Mth.ceil(cz - rz); z <= cz + rz; z++) {
                if (Mth.square((x - cx) / rx) + Mth.square((z - cz) / rz) <= 1) put(x, y, z, Blocks.OAK_WOOD);
            }
        }
    }

    // Sweep overlapping wood spheres along each bend. The tip stays thick enough for diagonal joins.
    private void limb(double baseRadius, BlockPos... points) {
        for (int i = 0; i < points.length - 1; i++) {
            BlockPos start = points[i], end = points[i + 1];
            BlockPos delta = end.subtract(start);
            int steps = 3 * Math.max(Math.abs(delta.getY()), Math.max(Math.abs(delta.getX()), Math.abs(delta.getZ())));
            for (int j = 0; j <= steps; j++) {
                double t = (double) j / steps;
                double cx = start.getX() + t * delta.getX();
                double cy = start.getY() + t * delta.getY();
                double cz = start.getZ() + t * delta.getZ();
                double r = Mth.lerp((i + t) / (points.length - 1), baseRadius, 0.88);
                for (int x = Mth.ceil(cx - r); x <= cx + r; x++) {
                    for (int z = Mth.ceil(cz - r); z <= cz + r; z++) {
                        double horizontal = Mth.square(x - cx) + Mth.square(z - cz);
                        for (int y = Math.max(-6, Mth.ceil(cy - r)); y <= cy + r; y++) {
                            if (horizontal + Mth.square(y - cy) <= r * r) put(x, y, z, Blocks.OAK_WOOD);
                        }
                    }
                }
            }
        }
    }

    private void branches() {
        // The low fork sweeps left of the porch. The other major limbs rise behind the side window.
        limb(1.95, new BlockPos(1, 4, 1), new BlockPos(3, 7, 0), new BlockPos(2, 10, 0), new BlockPos(3, 12, 1));
        limb(1.24, new BlockPos(2, 7, 0), new BlockPos(5, 8, 1), new BlockPos(7, 10, 1));
        limb(1.12, new BlockPos(3, 7, 0), new BlockPos(4, 8, -3), new BlockPos(6, 9, -4));
        limb(1.4, new BlockPos(-2, 3, 0), new BlockPos(-4, 5, 0), new BlockPos(-4, 7, 1), new BlockPos(-6, 9, 1));
        limb(1.03, new BlockPos(-4, 6, 0), new BlockPos(-6, 6, -2), new BlockPos(-7, 7, -2));
        limb(1, new BlockPos(-4, 6, 1), new BlockPos(-4, 8, 4), new BlockPos(-5, 9, 5));
        limb(1.18, new BlockPos(-3, -1, 1), new BlockPos(-5, 1, -1), new BlockPos(-7, 1, -2), new BlockPos(-8, 3, -2));
        limb(0.95, new BlockPos(-5, 1, -1), new BlockPos(-6, 2, -4), new BlockPos(-6, 3, -5));
        limb(0.88, new BlockPos(-7, 1, -2), new BlockPos(-8, 3, 0));
        limb(1.32, new BlockPos(3, 2, 2), new BlockPos(6, 3, 3), new BlockPos(8, 5, 3), new BlockPos(8, 6, 3));
        limb(1, new BlockPos(6, 3, 3), new BlockPos(7, 4, 0), new BlockPos(8, 6, -1));
        limb(1.25, new BlockPos(2, 5, -1), new BlockPos(2, 7, -3), new BlockPos(0, 9, -4));
        limb(1.14, new BlockPos(-2, 4, -1), new BlockPos(-3, 5, -3), new BlockPos(-3, 7, -5));
        limb(0.93, new BlockPos(-3, 5, -3), new BlockPos(-4, 6, -5), new BlockPos(-5, 7, -5));
        limb(1.35, new BlockPos(0, 4, 2), new BlockPos(-2, 5, 4), new BlockPos(-2, 7, 6));
        limb(0.95, new BlockPos(-2, 5, 4), new BlockPos(-5, 6, 5));
        limb(1.18, new BlockPos(2, 5, 2), new BlockPos(4, 6, 5), new BlockPos(3, 8, 6));
        limb(1.12, new BlockPos(2, 7, 1), new BlockPos(0, 9, 3), new BlockPos(-1, 10, 4));
        limb(1.12, new BlockPos(2, 8, -1), new BlockPos(-1, 9, -2), new BlockPos(-3, 10, -2));
        limb(1.05, new BlockPos(4, 3, 2), new BlockPos(5, 4, -1), new BlockPos(7, 5, -3), new BlockPos(7, 6, -3));
    }

    private void porch() {
        for (int y = -6; y < 0; y++) {
            put(0, y, -5, Blocks.OAK_WOOD);
            put(0, y, -6, Blocks.OAK_WOOD);
            if (y < -3 || y == -1) for (int side : new int[] {-1, 1}) put(side, y, -5, Blocks.OAK_WOOD);
        }
        for (int x = -3; x <= 2; x++) {
            boolean edge = x == -3 || x == 2;
            int front = edge ? -5 : -6;
            for (int z = front; z <= -4; z++) {
                boolean rail = edge || z == front && x != 0;
                put(x, 0, z, rail ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS);
                put(x, 1, z, rail ? Blocks.SPRUCE_FENCE : Blocks.AIR);
                put(x, 2, z, Blocks.AIR);
            }
        }
        for (int y = -6; y <= 0; y++) {
            put(0, y, LADDER_Z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        put(0, 1, LADDER_Z, Blocks.AIR);
        put(0, 2, LADDER_Z, Blocks.AIR);
        for (int s : new int[] {-1, 1}) {
            put(2 * s, -1, -5, Blocks.OAK_WOOD);
            put(s, 1, -4, Blocks.OAK_WOOD);
            put(s, 2, -4, Blocks.OAK_WOOD);
            put(s * 2, 1, -4, Blocks.OAK_WOOD);
            put(s * 2, 2, -4, Blocks.OAK_WOOD);
        }
        put(-2, 1, -5, Blocks.SPRUCE_FENCE);
        put(1, 1, -5, Blocks.SPRUCE_FENCE);
        put(-2, 2, -6, Blocks.LANTERN);
        for (int y = 1; y <= 3; y++) put(3, y, -3, Blocks.OAK_WOOD);
        put(2, 2, -3, Blocks.GLASS_PANE);
        put(2, 2, -4, Blocks.AIR);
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

    private void cellar() {
        // A 3 x 3 room, two blocks high, sealed below ground even in loose soil or water.
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 3; z++) {
            put(x, -10, z, Blocks.COBBLESTONE);
            put(x, -7, z, Blocks.OAK_PLANKS);
            boolean wall = Math.abs(x) == 2 || z == -1 || z == 3;
            for (int y = -9; y <= -8; y++) put(x, y, z, wall ? Blocks.COBBLESTONE : Blocks.AIR);
        }
        // Align the open hatch with the ladder so the last step reaches the floor under the bed's foot.
        put(-1, 0, 2, Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.FACING, Direction.NORTH));
        for (int y = -9; y < 0; y++) {
            put(-1, y, 3, Blocks.OAK_WOOD);
            put(-1, y, 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        put(-1, -8, 0, Blocks.COBWEB);
        put(1, -8, 2, Blocks.COBWEB);
        put(1, -8, 1, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST));
        put(0, -9, 0, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
    }

    private void swordChest() {
        // Clear a walkable route from the foot of the ladder and a full block on every side of the chest.
        for (int z = SWORD_Z - 1; z < LADDER_Z; z++) for (int x = -1; x <= 1; x++) {
            put(x, -7, z, Blocks.GRASS_BLOCK);
            for (int y = -6; y <= -4; y++) put(x, y, z, Blocks.AIR);
        }
        put(0, -6, SWORD_Z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
    }

    private void crown() {
        // Rounded crowns at the forks, with smaller clusters trailing down the bark and roots.
        foliage(3, 11, 1, 4, 3, 4);
        foliage(-1, 10, 1, 4, 3, 4);
        foliage(7, 10, 1, 2, 2, 3);
        foliage(6, 10, -4, 3, 2, 3);
        foliage(-6, 10, 1, 3, 2, 3);
        foliage(-7, 8, -2, 2, 2, 3);
        foliage(-5, 9, 5, 3, 2, 3);
        foliage(-8, 4, -2, 2, 1, 2);
        foliage(-6, 4, -5, 2, 1, 2);
        foliage(-8, 4, 0, 2, 1, 2);
        foliage(8, 7, 3, 2, 2, 3);
        foliage(8, 7, -1, 2, 1, 2);
        foliage(0, 10, -4, 4, 3, 3);
        foliage(-3, 8, -5, 2, 2, 3);
        foliage(-5, 8, -5, 2, 1, 2);
        foliage(-2, 8, 6, 3, 2, 2);
        foliage(-5, 7, 5, 2, 1, 2);
        foliage(3, 10, 6, 4, 2, 2);
        foliage(-1, 10, 4, 3, 3, 3);
        foliage(-3, 10, -2, 3, 2, 3);
        foliage(7, 7, -3, 2, 1, 2);

        foliage(-5, -4, -1, 2, 1, 2);
        foliage(4, -5, -4, 1, 1, 1);
        foliage(4, -4, 3, 1, 1, 2);
        foliage(-4, -5, 5, 2, 1, 1);
        foliage(-3, 4, -4, 1, 1, 1);
        foliage(4, 5, -3, 1, 1, 1);
        foliage(-5, 2, -3, 1, 1, 1);
        foliage(-3, 3, -4, 1, 1, 1);
        foliage(-4, -5, -5, 2, 1, 1);
        foliage(3, -3, 0, 1, 1, 1);
        foliage(5, -5, -1, 2, 1, 1);
        foliage(-2, 6, -5, 1, 1, 1);
        foliage(-2, 5, -4, 1, 1, 1);
        foliage(6, 7, -5, 1, 1, 1);
        foliage(3, 12, 1, 3, 2, 3);
        foliage(-7, 7, -3, 1, 1, 1);
        foliage(-5, 6, -1, 1, 1, 1);
        foliage(5, 3, 3, 1, 1, 1);
    }

    private void foliage(int cx, int cy, int cz, int rx, int ry, int rz) {
        for (int x = cx - rx; x <= cx + rx; x++) {
            for (int y = cy - ry; y <= cy + ry; y++) {
                for (int z = cz - rz; z <= cz + rz; z++) {
                    double distance = Mth.square((x - cx) / (rx + 0.33)) + Mth.square((y - cy) / (ry + 0.33))
                            + Mth.square((z - cz) / (rz + 0.33));
                    // Use local coordinates so rotation never changes the outline or the flower patches.
                    int variation = Math.floorMod(x * 197 + y * 719 + z * 283 + x * z * 37 + y * x * 61 + z * y * 83, 101);
                    if (distance > 0.91 + variation * 0.002) continue;
                    Block leaf = variation < (y < 6 ? 21 : 9) ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES;
                    var state = leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
                    BlockPos at = pos(x, y, z);
                    blocks.putIfAbsent(at, state);
                    if (y > 6 && y < cy && variation > 83 && distance > 0.64) {
                        blocks.putIfAbsent(at.below(), state);
                        if (variation > 96) blocks.putIfAbsent(at.below(2), state);
                    }
                }
            }
        }
    }

    private void build(ServerLevel level, ServerPlayer player) {
        // Finish the landing before moving the player, then build over their former position.
        BlockPos floor = pos(0, 0, -1);
        for (int y = 0; y <= 3; y++) {
            BlockPos at = floor.above(y);
            level.setBlock(at, blocks.remove(at), PLACE_FLAGS);
        }
        Vec3 landing = Vec3.atBottomCenterOf(floor.above());
        player.teleportTo(level, landing.x, landing.y, landing.z, rotation.rotate(Direction.SOUTH).toYRot(), 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;

        // Install both halves of doors and beds, and supports for hanging lights, before shape updates.
        blocks.forEach((pos, state) -> {
            // Replacing a chest with the same block would retain its previous inventory and loot table.
            if (state.is(Blocks.CHEST) && level.getBlockState(pos).is(Blocks.CHEST)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
            }
            level.setBlock(pos, state, PLACE_FLAGS);
        });
        blocks.forEach((pos, state) -> {
            if (state.getBlock() instanceof CrossCollisionBlock) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
            }
        });
        fillShuffled(level, pos(2, 1, 1),
                new ItemStack(ZSSRegistries.getItem("hero_tunic_helmet")),
                new ItemStack(ZSSRegistries.getItem("hero_tunic_chestplate")),
                new ItemStack(ZSSRegistries.getItem("hero_tunic_leggings")),
                new ItemStack(ZSSRegistries.getItem("hero_tunic_boots")),
                new ItemStack(ZSSRegistries.DEKU_SHIELD.get()), new ItemStack(ZSSRegistries.NAVI_BOTTLE.get()),
                new ItemStack(Items.OAK_LOG, 8), new ItemStack(Items.STICK, 8),
                new ItemStack(Items.APPLE, 6), new ItemStack(Items.TORCH, 12),
                new ItemStack(ZSSRegistries.getItem("deku_nut"), 8), new ItemStack(ZSSRegistries.THROWING_ROCK.get(), 6));
        fillShuffled(level, pos(0, -9, 0),
                new ItemStack(Items.EMERALD, 20), new ItemStack(Items.IRON_INGOT, 5),
                new ItemStack(Items.CHARCOAL, 7), new ItemStack(Items.ARROW, 10),
                new ItemStack(ZSSRegistries.getItem("standard_bomb"), 3));
        if (level.getBlockEntity(pos(0, -6, SWORD_Z)) instanceof ChestBlockEntity chest) {
            chest.setItem(chest.getContainerSize() / 2, new ItemStack(ZSSRegistries.KOKIRI_SWORD.get()));
            chest.setChanged();
        }
        var painting = new Painting(level, pos(-2, 2, 1), rotation.rotate(Direction.EAST),
                level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT).getHolderOrThrow(PaintingVariants.PLANT));
        if (painting.survives()) level.addFreshEntity(painting);
    }

    private static void fillShuffled(ServerLevel level, BlockPos pos, ItemStack... stacks) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) return;
        var slots = Util.toShuffledList(IntStream.range(0, chest.getContainerSize()), level.random);
        // Reserve one shuffled slot per item, then use the rest for random portions.
        int extraSlot = stacks.length;
        for (int i = 0; i < stacks.length; i++) {
            var stack = stacks[i];
            int parts = Math.min(stack.getCount(), 2 + level.random.nextInt(2));
            while (parts > 1 && extraSlot < slots.size()) {
                int count = Mth.nextInt(level.random, 1, stack.getCount() - (parts - 1));
                chest.setItem(slots.getInt(extraSlot++), stack.split(count));
                parts--;
            }
            chest.setItem(slots.getInt(i), stack);
        }
        chest.setChanged();
    }
}
