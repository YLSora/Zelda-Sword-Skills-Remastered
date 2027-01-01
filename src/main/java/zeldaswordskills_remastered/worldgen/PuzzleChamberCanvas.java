package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.DropperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import zeldaswordskills_remastered.block.BombFlowerBlock;
import zeldaswordskills_remastered.block.DungeonBlocks;
import zeldaswordskills_remastered.block.DungeonIronDoorBlock;
import zeldaswordskills_remastered.block.LockedChestBlock;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.block.ReturnCircleBlock;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Deterministic, rotation-aware, chunk-clipped 3D architectural builder for 3-floor puzzle chambers
 * and the Royal Crest Crypt.
 *
 * <p>Structural walls, outer shells, inter-floor decks, room dividers, stairwells, redstone casings,
 * and hidden-room shells use unbreakable dungeon masonry ({@link MechanismBlocks.SecretStone} with
 * {@code UNBREAKABLE=true} and {@link DungeonBlocks.Stone} with {@code SEALED=true}), keeping them
 * visually and mechanically distinct from cracked blastable {@code SecretStone[UNBREAKABLE=false]}
 * and tool-breakable mechanism blocks.
 */
public final class PuzzleChamberCanvas {
    /** Fixed synthetic owner UUID so generated inscriptions and gossip stones cannot be cycled or overwritten. */
    public static final UUID WORLDGEN_OWNER = UUID.fromString("7a550000-0000-4000-8000-7a55c8a3be01");

    public record Palette(
            Block wallPrimary,
            Block wallCracked,
            Block wallMossy,
            Block floorPrimary,
            Block floorAccent,
            Block trimBlock,
            Block pillarBlock,
            Block stairBlock,
            Block slabBlock,
            Block wallFenceBlock,
            Block lanternBlock,
            Block carpetPrimary,
            Block carpetAccent,
            MechanismBlocks.SecretStone secretStone,
            BlockState unbreakableWall,
            BlockState unbreakableTrim,
            BlockState unbreakableFloor
    ) {
        private static BlockState unbreakable(MechanismBlocks.SecretStone stone) {
            return stone.defaultBlockState().setValue(MechanismBlocks.SecretStone.UNBREAKABLE, true);
        }

        private static BlockState sealed(DungeonBlocks.Stone stone) {
            return stone.defaultBlockState().setValue(DungeonBlocks.Stone.SEALED, true);
        }

        public BlockState blastableSecret() {
            return secretStone.defaultBlockState().setValue(MechanismBlocks.SecretStone.UNBREAKABLE, false);
        }

        public static Palette stoneRuin() {
            MechanismBlocks.SecretStone stoneBricks = ZSSRegistries.SECRET_STONE_STONE_BRICKS.get();
            return new Palette(
                    Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
                    Blocks.POLISHED_ANDESITE, Blocks.CHISELED_STONE_BRICKS, Blocks.DEEPSLATE_BRICKS,
                    Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                    Blocks.MOSSY_STONE_BRICK_WALL, Blocks.LANTERN, Blocks.GREEN_CARPET, Blocks.LIME_CARPET,
                    stoneBricks,
                    unbreakable(stoneBricks),
                    unbreakable(ZSSRegistries.SECRET_STONE_MOSSY_COBBLESTONE.get()),
                    sealed(ZSSRegistries.DUNGEON_STONE_STONE.get()));
        }

        public static Palette desertTomb() {
            MechanismBlocks.SecretStone sandstone = ZSSRegistries.SECRET_STONE_SANDSTONE.get();
            return new Palette(
                    Blocks.CUT_SANDSTONE, Blocks.SANDSTONE, Blocks.CHISELED_SANDSTONE,
                    Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_TERRACOTTA, Blocks.RED_SANDSTONE,
                    Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB,
                    Blocks.SANDSTONE_WALL, Blocks.LANTERN, Blocks.YELLOW_CARPET, Blocks.ORANGE_CARPET,
                    sandstone,
                    unbreakable(sandstone),
                    unbreakable(ZSSRegistries.SECRET_STONE_END_STONE_BRICKS.get()),
                    sealed(ZSSRegistries.DUNGEON_STONE_SANDSTONE.get()));
        }

        public static Palette frostCrypt() {
            MechanismBlocks.SecretStone ice = ZSSRegistries.SECRET_STONE_ICE.get();
            return new Palette(
                    Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.PACKED_ICE,
                    Blocks.POLISHED_DEEPSLATE, Blocks.BLUE_ICE, Blocks.CHISELED_DEEPSLATE,
                    Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_SLAB,
                    Blocks.DEEPSLATE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.LIGHT_BLUE_CARPET, Blocks.CYAN_CARPET,
                    ice,
                    unbreakable(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get()),
                    unbreakable(ZSSRegistries.SECRET_STONE_STONE.get()),
                    sealed(ZSSRegistries.DUNGEON_STONE_STONE.get()));
        }

        public static Palette timeSanctuary() {
            MechanismBlocks.SecretStone stoneBricks = ZSSRegistries.SECRET_STONE_STONE_BRICKS.get();
            return new Palette(
                    Blocks.QUARTZ_BRICKS, Blocks.SMOOTH_QUARTZ, Blocks.CHISELED_QUARTZ_BLOCK,
                    Blocks.POLISHED_DIORITE, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS,
                    Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB,
                    Blocks.DEEPSLATE_TILE_WALL, Blocks.SOUL_LANTERN, Blocks.CYAN_CARPET, Blocks.BLUE_CARPET,
                    stoneBricks,
                    unbreakable(ZSSRegistries.SECRET_STONE_END_STONE_BRICKS.get()),
                    unbreakable(ZSSRegistries.SECRET_STONE_PURPUR_BLOCK.get()),
                    sealed(ZSSRegistries.DUNGEON_STONE_STONE.get()));
        }

        public static Palette fortressHammer() {
            MechanismBlocks.SecretStone cobble = ZSSRegistries.SECRET_STONE_COBBLESTONE.get();
            return new Palette(
                    Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE,
                    Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_BASALT,
                    Blocks.CHISELED_DEEPSLATE, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_SLAB,
                    Blocks.COBBLED_DEEPSLATE_WALL, Blocks.LANTERN, Blocks.RED_CARPET, Blocks.BROWN_CARPET,
                    cobble,
                    unbreakable(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get()),
                    unbreakable(cobble),
                    sealed(ZSSRegistries.DUNGEON_STONE_STONE.get()));
        }

        public static Palette netherBlackstone() {
            MechanismBlocks.SecretStone netherBricks = ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get();
            return new Palette(
                    Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE,
                    Blocks.POLISHED_BLACKSTONE, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.NETHER_BRICKS,
                    Blocks.POLISHED_BASALT, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
                    Blocks.POLISHED_BLACKSTONE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.CYAN_CARPET, Blocks.PURPLE_CARPET,
                    netherBricks,
                    unbreakable(netherBricks),
                    unbreakable(ZSSRegistries.SECRET_STONE_NETHER_WART_BLOCK.get()),
                    unbreakable(netherBricks));
        }

        public static Palette warpedForest() {
            MechanismBlocks.SecretStone planks = ZSSRegistries.SECRET_STONE_WARPED_PLANKS.get();
            return new Palette(
                    Blocks.WARPED_PLANKS, Blocks.WARPED_STEM, Blocks.WARPED_WART_BLOCK,
                    Blocks.WARPED_PLANKS, Blocks.STRIPPED_WARPED_STEM, Blocks.WARPED_WART_BLOCK,
                    Blocks.WARPED_STEM, Blocks.WARPED_STAIRS, Blocks.WARPED_SLAB,
                    Blocks.POLISHED_BLACKSTONE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.CYAN_CARPET, Blocks.GREEN_CARPET,
                    planks, unbreakable(planks), unbreakable(ZSSRegistries.SECRET_STONE_WARPED_WART_BLOCK.get()),
                    unbreakable(planks));
        }

        public static Palette netherMagma() {
            MechanismBlocks.SecretStone wart = ZSSRegistries.SECRET_STONE_NETHER_WART_BLOCK.get();
            return new Palette(
                    Blocks.NETHER_BRICKS, Blocks.CRACKED_NETHER_BRICKS, Blocks.RED_NETHER_BRICKS,
                    Blocks.POLISHED_BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.CHISELED_NETHER_BRICKS,
                    Blocks.POLISHED_BASALT, Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICK_SLAB,
                    Blocks.NETHER_BRICK_WALL, Blocks.LANTERN, Blocks.RED_CARPET, Blocks.ORANGE_CARPET,
                    ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get(),
                    unbreakable(ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get()),
                    unbreakable(wart),
                    unbreakable(ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get()));
        }

        public static Palette royalCrypt() {
            MechanismBlocks.SecretStone stoneBricks = ZSSRegistries.SECRET_STONE_STONE_BRICKS.get();
            return new Palette(
                    Blocks.QUARTZ_BRICKS, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.DEEPSLATE_BRICKS,
                    Blocks.POLISHED_DEEPSLATE, Blocks.QUARTZ_BLOCK, Blocks.GOLD_BLOCK,
                    Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB,
                    Blocks.DEEPSLATE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.PURPLE_CARPET, Blocks.YELLOW_CARPET,
                    stoneBricks,
                    unbreakable(stoneBricks),
                    unbreakable(ZSSRegistries.SECRET_STONE_PURPUR_BLOCK.get()),
                    sealed(ZSSRegistries.DUNGEON_STONE_STONE.get()));
        }
    }

    private final WorldGenLevel level;
    private final BoundingBox clip;
    private final BlockPos origin;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final int width;
    private final int depth;
    private final Rotation rotation;
    private final long seed;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public PuzzleChamberCanvas(WorldGenLevel level, BoundingBox clip, BlockPos origin,
                               int width, int depth, Rotation rotation, long seed) {
        this.level = level;
        this.clip = clip;
        this.origin = origin;
        this.originX = origin.getX();
        this.originY = origin.getY();
        this.originZ = origin.getZ();
        this.width = width;
        this.depth = depth;
        this.rotation = rotation;
        this.seed = seed;
    }

    public int width() { return width; }
    public int depth() { return depth; }
    public long seed() { return seed; }
    public Rotation rotation() { return rotation; }
    public boolean isCrestActive(PuzzleMechanismBlocks.CrestKind kind) { return kind.isActive(level.getLevel()); }

    private int worldX(int lx, int lz) {
        return originX + switch (rotation) {
            case CLOCKWISE_90 -> depth - 1 - lz;
            case CLOCKWISE_180 -> width - 1 - lx;
            case COUNTERCLOCKWISE_90 -> lz;
            default -> lx;
        };
    }

    private int worldZ(int lx, int lz) {
        return originZ + switch (rotation) {
            case CLOCKWISE_90 -> lx;
            case CLOCKWISE_180 -> depth - 1 - lz;
            case COUNTERCLOCKWISE_90 -> width - 1 - lx;
            default -> lz;
        };
    }

    public BlockPos toWorld(int lx, int ly, int lz) {
        return new BlockPos(worldX(lx, lz), originY + ly, worldZ(lx, lz));
    }

    public boolean clipIntersects(int x0, int y0, int z0, int x1, int y1, int z1) {
        int wx0 = worldX(x0, z0);
        int wz0 = worldZ(x0, z0);
        int wx1 = worldX(x1, z1);
        int wz1 = worldZ(x1, z1);
        int minX = Math.min(wx0, wx1);
        int maxX = Math.max(wx0, wx1);
        int minY = originY + Math.min(y0, y1);
        int maxY = originY + Math.max(y0, y1);
        int minZ = Math.min(wz0, wz1);
        int maxZ = Math.max(wz0, wz1);
        return maxX >= clip.minX() && minX <= clip.maxX()
                && maxY >= clip.minY() && minY <= clip.maxY()
                && maxZ >= clip.minZ() && minZ <= clip.maxZ();
    }

    public static BoundingBox rotatedBounds(BlockPos origin, int width, int height, int depth, Rotation rotation) {
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int sx = swapped ? depth : width;
        int sz = swapped ? width : depth;
        return new BoundingBox(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + sx - 1, origin.getY() + height - 1, origin.getZ() + sz - 1);
    }

    public RandomSource cellRandom(int lx, int ly, int lz) {
        long h = seed ^ ((long) lx * 341873128712L) ^ ((long) ly * 42317861L) ^ ((long) lz * 132897987541L);
        return RandomSource.create(h);
    }

    /** Zero-allocation deterministic [0, 1) hash for per-block decorative variation. */
    private float cellFloat(int lx, int ly, int lz) {
        long h = seed ^ ((long) lx * 341873128712L) ^ ((long) ly * 42317861L) ^ ((long) lz * 132897987541L);
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        return ((h ^ (h >>> 31)) >>> 40) * 0x1.0p-24f;
    }

    public void set(int lx, int ly, int lz, BlockState state) {
        int wx = worldX(lx, lz);
        int wy = originY + ly;
        int wz = worldZ(lx, lz);
        if (!clip.isInside(wx, wy, wz)) return;
        BlockState rotated = rotation == Rotation.NONE ? state : state.rotate(rotation);
        level.setBlock(cursor.set(wx, wy, wz), rotated, Block.UPDATE_CLIENTS);
    }

    public void set(int lx, int ly, int lz, Block block) {
        set(lx, ly, lz, block.defaultBlockState());
    }

    public void air(int lx, int ly, int lz) {
        set(lx, ly, lz, Blocks.AIR.defaultBlockState());
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        if (!clipIntersects(x0, y0, z0, x1, y1, z1)) return;
        BlockState rotated = rotation == Rotation.NONE ? state : state.rotate(rotation);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int wx = worldX(x, z);
                int wz = worldZ(x, z);
                if (wx < clip.minX() || wx > clip.maxX() || wz < clip.minZ() || wz > clip.maxZ()) continue;
                int minY = Math.max(y0, clip.minY() - originY);
                int maxY = Math.min(y1, clip.maxY() - originY);
                for (int y = minY; y <= maxY; y++) {
                    level.setBlock(cursor.set(wx, originY + y, wz), rotated, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    public void fillAir(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
    }

    /** Fills a solid structural volume using 100% unbreakable dungeon masonry (zero mineable blocks). */
    public void fillUnbreakable(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        if (!clipIntersects(x0, y0, z0, x1, y1, z1)) return;
        BlockState trim = rotation == Rotation.NONE ? palette.unbreakableTrim() : palette.unbreakableTrim().rotate(rotation);
        BlockState wall = rotation == Rotation.NONE ? palette.unbreakableWall() : palette.unbreakableWall().rotate(rotation);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int wx = worldX(x, z);
                int wz = worldZ(x, z);
                if (wx < clip.minX() || wx > clip.maxX() || wz < clip.minZ() || wz > clip.maxZ()) continue;
                int minY = Math.max(y0, clip.minY() - originY);
                int maxY = Math.min(y1, clip.maxY() - originY);
                for (int y = minY; y <= maxY; y++) {
                    level.setBlock(cursor.set(wx, originY + y, wz), cellFloat(x, y, z) < 0.14F ? trim : wall, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Decorative weathered fill (for surface ruins or purely interior non-structural accents). */
    public void fillWeathered(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        if (!clipIntersects(x0, y0, z0, x1, y1, z1)) return;
        BlockState cracked = palette.wallCracked().defaultBlockState();
        BlockState mossy = palette.wallMossy().defaultBlockState();
        BlockState primary = palette.wallPrimary().defaultBlockState();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int wx = worldX(x, z);
                int wz = worldZ(x, z);
                if (wx < clip.minX() || wx > clip.maxX() || wz < clip.minZ() || wz > clip.maxZ()) continue;
                int minY = Math.max(y0, clip.minY() - originY);
                int maxY = Math.min(y1, clip.maxY() - originY);
                for (int y = minY; y <= maxY; y++) {
                    float roll = cellFloat(x, y, z);
                    BlockState s = roll < 0.14F ? cracked : roll < 0.24F ? mossy : primary;
                    level.setBlock(cursor.set(wx, originY + y, wz), s, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Builds a protective unbreakable outer shell around the full structure volume. */
    public void buildProtectedBox(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        if (!clipIntersects(x0, y0, z0, x1, y1, z1)) return;
        BlockState shell = palette.unbreakableWall();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    boolean boundary = x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1;
                    if (boundary) {
                        set(x, y, z, shell);
                    }
                }
            }
        }
    }

    /**
     * Builds a completely sealed 100% unbreakable room box: unbreakable checkerboard floor at {@code y0},
     * unbreakable ceiling at {@code y1}, unbreakable walls at {@code x0, x1, z0, z1}, and air inside.
     * Players cannot mine through any face of this room with pickaxes or vanilla explosives.
     */
    public void buildUnbreakableRoom(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        if (!clipIntersects(x0, y0, z0, x1, y1, z1)) return;
        fillAir(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean border = x <= x0 + 1 || x >= x1 - 1 || z <= z0 + 1 || z >= z1 - 1;
                boolean checker = ((x + z) & 1) == 0;
                BlockState floor = border ? palette.unbreakableTrim()
                        : (checker ? palette.unbreakableFloor() : palette.unbreakableWall());
                set(x, y0, z, floor);
                set(x, y1, z, border ? palette.unbreakableTrim() : palette.unbreakableWall());
            }
        }
        for (int y = y0 + 1; y <= y1 - 1; y++) {
            boolean band = y == y0 + 1 || y == y1 - 1;
            for (int x = x0; x <= x1; x++) {
                set(x, y, z0, band ? palette.unbreakableTrim() : unbreakableWallCell(x, y, z0, palette));
                set(x, y, z1, band ? palette.unbreakableTrim() : unbreakableWallCell(x, y, z1, palette));
            }
            for (int z = z0 + 1; z <= z1 - 1; z++) {
                set(x0, y, z, band ? palette.unbreakableTrim() : unbreakableWallCell(x0, y, z, palette));
                set(x1, y, z, band ? palette.unbreakableTrim() : unbreakableWallCell(x1, y, z, palette));
            }
        }
    }

    /** Legacy alias kept for RoyalCrestCrypt; now builds 100% unbreakable structural walls/floor/ceiling. */
    public void buildChamberInterior(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        buildUnbreakableRoom(x0, y0, z0, x1, y1, z1, palette);
    }

    private BlockState unbreakableWallCell(int x, int y, int z, Palette palette) {
        return cellFloat(x, y, z) < 0.12F ? palette.unbreakableTrim() : palette.unbreakableWall();
    }

    /** Builds a full-height unbreakable dividing wall along constant X. */
    public void buildUnbreakableDividerX(int x, int y0, int z0, int y1, int z1, Palette palette) {
        if (!clipIntersects(x, y0, z0, x, y1, z1)) return;
        for (int y = y0; y <= y1; y++) {
            boolean band = y == y0 || y == y1;
            for (int z = z0; z <= z1; z++) {
                set(x, y, z, band ? palette.unbreakableTrim() : unbreakableWallCell(x, y, z, palette));
            }
        }
    }

    /** Builds a full-height unbreakable dividing wall along constant Z. */
    public void buildUnbreakableDividerZ(int x0, int y0, int z, int x1, int y1, Palette palette) {
        if (!clipIntersects(x0, y0, z, x1, y1, z)) return;
        for (int y = y0; y <= y1; y++) {
            boolean band = y == y0 || y == y1;
            for (int x = x0; x <= x1; x++) {
                set(x, y, z, band ? palette.unbreakableTrim() : unbreakableWallCell(x, y, z, palette));
            }
        }
    }

    /** Carves an unbreakable-framed doorway through a Z-divider wall (air opening + unbreakable jambs & lintel). */
    public void carveArchwayZ(int cx, int floorY, int z, int halfWidth, int clearHeight, Palette palette) {
        fill(cx - halfWidth - 1, floorY, z, cx + halfWidth + 1, floorY + clearHeight + 1, z, palette.unbreakableTrim());
        fillAir(cx - halfWidth, floorY + 1, z, cx + halfWidth, floorY + clearHeight, z);
    }

    /** Carves an unbreakable-framed doorway through an X-divider wall. */
    public void carveArchwayX(int x, int floorY, int cz, int halfWidth, int clearHeight, Palette palette) {
        fill(x, floorY, cz - halfWidth - 1, x, floorY + clearHeight + 1, cz + halfWidth + 1, palette.unbreakableTrim());
        fillAir(x, floorY + 1, cz - halfWidth, x, floorY + clearHeight, cz + halfWidth);
    }

    /**
     * Builds a 5x5 outer (3x3 interior) 100% unbreakable-cased spiral stairwell from {@code bottomFloorY}
     * up to {@code topFloorY}, with a solid unbreakable center column and clockwise climbable stair steps.
     * Step cycle around center (cx, cz): (0,-1) -> (+1,-1) -> (+1,0) -> (+1,+1) -> (0,+1) -> (-1,+1) -> (-1,0) -> (-1,-1).
     */
    public void buildUnbreakableSpiralStairwell(int cx, int cz, int bottomFloorY, int topFloorY, Palette palette) {
        buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, palette, palette);
    }

    // Match the top landing and the slab directly beneath it to the room above.
    void buildUnbreakableSpiralStairwell(int cx, int cz, int bottomFloorY, int topFloorY, Palette lower, Palette upper) {
        if (!clipIntersects(cx - 2, bottomFloorY, cz - 2, cx + 2, topFloorY + 4, cz + 2)) return;
        int[][] ring = {
                {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}
        };
        Direction[] climbFacing = {
                Direction.EAST, Direction.SOUTH, Direction.SOUTH, Direction.WEST,
                Direction.WEST, Direction.NORTH, Direction.NORTH, Direction.EAST
        };
        for (int y = bottomFloorY; y <= topFloorY; y++) {
            Palette palette = y >= topFloorY - 1 ? upper : lower;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (outer) {
                        set(cx + dx, y, cz + dz, (y % 4 == 0) ? palette.unbreakableTrim() : palette.unbreakableWall());
                    } else if (dx == 0 && dz == 0) {
                        set(cx, y, cz, palette.unbreakableTrim());
                    } else {
                        air(cx + dx, y, cz + dz);
                    }
                }
            }
        }
        // Solid unbreakable floor beneath the stairwell
        fill(cx - 2, bottomFloorY, cz - 2, cx + 2, bottomFloorY, cz + 2, lower.unbreakableFloor());
        // Spiral steps ascending from bottomFloorY + 1 to topFloorY
        for (int y = bottomFloorY + 1; y <= topFloorY; y++) {
            Palette palette = y >= topFloorY - 1 ? upper : lower;
            int idx = Math.floorMod(y - (bottomFloorY + 1), 8);
            int[] p = ring[idx];
            // Corner cells use full unbreakable landing blocks; edge cells use climbable stairs backed beneath
            boolean corner = p[0] != 0 && p[1] != 0;
            if (corner) {
                set(cx + p[0], y, cz + p[1], palette.unbreakableTrim());
            } else {
                stair(cx + p[0], y, cz + p[1], palette.stairBlock(), climbFacing[idx], Half.BOTTOM);
            }
            // Subtle torch lighting every 6 vertical blocks on the central column
            if ((y - bottomFloorY) % 6 == 3) {
                int oppIdx = (idx + 4) % 8;
                int[] lp = ring[oppIdx];
                if (lp[0] == 0 || lp[1] == 0) {
                    Direction face = Direction.fromDelta(lp[0], 0, lp[1]);
                    if (face != null) {
                        wallTorch(cx + lp[0], y, cz + lp[1],
                                palette.lanternBlock() == Blocks.SOUL_LANTERN ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH,
                                face);
                    }
                }
            }
        }
    }

    public void stair(int x, int y, int z, Block stairBlock, Direction facing, Half half) {
        set(x, y, z, stairBlock.defaultBlockState()
                .setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, half));
    }

    public void slab(int x, int y, int z, Block slabBlock, SlabType type) {
        set(x, y, z, slabBlock.defaultBlockState().setValue(SlabBlock.TYPE, type));
    }

    public void pillar(int x, int y0, int y1, int z, Palette palette) {
        set(x, y0, z, palette.unbreakableTrim());
        for (int y = y0 + 1; y < y1; y++) {
            set(x, y, z, palette.pillarBlock());
        }
        set(x, y1, z, palette.unbreakableTrim());
    }

    public void unbreakablePillar(int x, int y0, int y1, int z, Palette palette) {
        for (int y = y0; y <= y1; y++) {
            set(x, y, z, (y == y0 || y == y1) ? palette.unbreakableTrim() : palette.unbreakableWall());
        }
    }

    public void hangingLantern(int x, int ceilingY, int chainLength, int z, Block lanternBlock) {
        for (int i = 1; i <= chainLength; i++) {
            set(x, ceilingY - i, z, Blocks.CHAIN);
        }
        set(x, ceilingY - chainLength - 1, z, lanternBlock.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    public void standingLantern(int x, int y, int z, Block lanternBlock) {
        set(x, y, z, lanternBlock.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    public void wallTorch(int x, int y, int z, Block torchBlock, Direction facing) {
        set(x, y, z, torchBlock.defaultBlockState().setValue(WallTorchBlock.FACING, facing));
    }

    public void archRibX(int x0, int x1, int topY, int z, Palette palette) {
        for (int x = x0; x <= x1; x++) {
            set(x, topY, z, palette.unbreakableTrim());
        }
        stair(x0, topY - 1, z, palette.stairBlock(), Direction.WEST, Half.TOP);
        stair(x1, topY - 1, z, palette.stairBlock(), Direction.EAST, Half.TOP);
    }

    public void archRibZ(int x, int topY, int z0, int z1, Palette palette) {
        for (int z = z0; z <= z1; z++) {
            set(x, topY, z, palette.unbreakableTrim());
        }
        stair(x, topY - 1, z0, palette.stairBlock(), Direction.NORTH, Half.TOP);
        stair(x, topY - 1, z1, palette.stairBlock(), Direction.SOUTH, Half.TOP);
    }

    /**
     * Places a live Bomb Flower [AGE=3] on an unbreakable pedestal with a concealed lava source
     * horizontally adjacent to the pedestal block so BombFlowerBlock.canSurvive always holds.
     */
    public void placeBombFlowerPlinth(int x, int floorY, int z, Direction lavaPocketDir, Palette palette) {
        set(x, floorY + 1, z, palette.unbreakableTrim());
        int lx = x + lavaPocketDir.getStepX();
        int lz = z + lavaPocketDir.getStepZ();
        // Seal the pocket before adding lava, even when a face replaces pool water.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = lx + d.getStepX();
            int nz = lz + d.getStepZ();
            if (nx == x && nz == z) continue;
            set(nx, floorY + 1, nz, palette.unbreakableWall());
        }
        set(lx, floorY, lz, palette.unbreakableTrim());
        set(lx, floorY + 2, lz, palette.unbreakableTrim());
        set(lx, floorY + 1, lz, Blocks.LAVA);
        set(x, floorY + 2, z, ZSSRegistries.BOMB_FLOWER.get().defaultBlockState().setValue(BombFlowerBlock.AGE, 3));
    }

    /** Places a cracked blastable SecretStone wall panel (UNBREAKABLE=false). */
    public void placeBlastWall(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
        fill(x0, y0, z0, x1, y1, z1, palette.blastableSecret());
    }

    /** Places a SecretStone block (blastable when unbreakable=false, protective when true). */
    public void placeSecretWall(int x0, int y0, int z0, int x1, int y1, int z1,
                                MechanismBlocks.SecretStone stone, boolean unbreakable) {
        BlockState state = stone.defaultBlockState().setValue(MechanismBlocks.SecretStone.UNBREAKABLE, unbreakable);
        fill(x0, y0, z0, x1, y1, z1, state);
    }

    /**
     * Places a Peg atop an Observer(UP) -> normal Piston -> RedstoneBlock permanent latch,
     * encased underneath in unbreakable dungeon masonry so players cannot mine into the wiring.
     * The active socket sits at (x + pushDir*2, pegY - 2, z + pushDir*2).
     */
    public void placePegLatch(int x, int pegY, int z, Block pegBlock, Direction pushDir, Palette palette) {
        set(x, pegY, z, pegBlock.defaultBlockState().setValue(MechanismBlocks.Peg.HITS, 0));
        set(x, pegY - 1, z, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.UP));
        set(x, pegY - 2, z, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, pushDir));
        int rx = x + pushDir.getStepX();
        int rz = z + pushDir.getStepZ();
        int sx = x + pushDir.getStepX() * 2;
        int sz = z + pushDir.getStepZ() * 2;
        set(rx, pegY - 2, rz, Blocks.REDSTONE_BLOCK);
        air(sx, pegY - 2, sz);
        // Unbreakable casing below and directly covering the moving redstone block / socket
        set(x, pegY - 3, z, palette.unbreakableTrim());
        set(rx, pegY - 3, rz, palette.unbreakableTrim());
        set(sx, pegY - 3, sz, palette.unbreakableTrim());
        set(rx, pegY - 1, rz, palette.unbreakableFloor());
        set(sx, pegY - 1, sz, palette.unbreakableFloor());
    }

    /**
     * Places a GiantLever framed in a tight 1x1 unbreakable alcove (open only in front for Whip line-of-sight,
     * completely sealed on top, bottom, sides, and back so Ender Pearls cannot pass through) with a Repeater
     * directly touching the back face inside an unbreakable conduit.
     */
    public void placeWhipLeverWithRepeater(int x, int y, int z, Direction facingPlayer) {
        Direction backDir = facingPlayer.getOpposite();
        set(x, y, z, ZSSRegistries.LEVER_GIANT.get().defaultBlockState()
                .setValue(MechanismBlocks.GiantLever.FACING, facingPlayer)
                .setValue(MechanismBlocks.GiantLever.POWERED, false));
        air(x + facingPlayer.getStepX(), y, z + facingPlayer.getStepZ());
        int rx = x + backDir.getStepX();
        int rz = z + backDir.getStepZ();
        set(rx, y, rz, Blocks.REPEATER.defaultBlockState()
                .setValue(RepeaterBlock.FACING, facingPlayer)
                .setValue(RepeaterBlock.DELAY, 1));
    }

    /**
     * Places a GiantLever inside a fully enclosed 1x1 unbreakable wall pocket (anti-Ender-Pearl safe)
     * plus an unbreakable-cased Repeater directly behind it at (x + backDir, y, z + backDir).
     */
    public void placeSealedWhipLever(int x, int y, int z, Direction facingPlayer, Palette palette) {
        Direction backDir = facingPlayer.getOpposite();
        Direction left = facingPlayer.getCounterClockWise();
        Direction right = facingPlayer.getClockWise();
        int rx = x + backDir.getStepX();
        int rz = z + backDir.getStepZ();
        // Seal around the lever and repeater in unbreakable stone
        set(x, y - 1, z, palette.unbreakableTrim());
        set(x, y + 1, z, palette.unbreakableTrim());
        set(x + left.getStepX(), y, z + left.getStepZ(), palette.unbreakableTrim());
        set(x + right.getStepX(), y, z + right.getStepZ(), palette.unbreakableTrim());
        set(rx, y - 1, rz, palette.unbreakableTrim());
        set(rx, y + 1, rz, palette.unbreakableTrim());
        set(rx + left.getStepX(), y, rz + left.getStepZ(), palette.unbreakableTrim());
        set(rx + right.getStepX(), y, rz + right.getStepZ(), palette.unbreakableTrim());
        placeWhipLeverWithRepeater(x, y, z, facingPlayer);
    }

    /** Places a two-block-tall Iron Door tightly framed on all 4 sides in unbreakable trim (zero pearl gaps). */
    public void placeSealedIronDoor(int x, int y, int z, Direction facing, Palette palette) {
        Direction side = facing.getClockWise();
        set(x, y - 1, z, palette.unbreakableTrim());
        set(x, y + 2, z, palette.unbreakableTrim());
        for (int dy = 0; dy <= 1; dy++) {
            set(x + side.getStepX(), y + dy, z + side.getStepZ(), palette.unbreakableTrim());
            set(x - side.getStepX(), y + dy, z - side.getStepZ(), palette.unbreakableTrim());
        }
        placeIronDoor(x, y, z, facing);
    }

    public void placeIronDoor(int x, int y, int z, Direction facing) {
        set(x, y, z, Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    public void placeWallButton(int x, int y, int z, Direction facingOut) {
        set(x, y, z, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL)
                .setValue(ButtonBlock.FACING, facingOut));
    }

    public void placeRedstoneTorch(int x, int y, int z) {
        placeRedstoneTorch(x, y, z, true);
    }

    public void placeRedstoneTorch(int x, int y, int z, boolean lit) {
        set(x, y, z, Blocks.REDSTONE_TORCH.defaultBlockState().setValue(RedstoneTorchBlock.LIT, lit));
    }

    public void placeRedstoneWallTorch(int x, int y, int z, Direction facingOut) {
        placeRedstoneWallTorch(x, y, z, facingOut, true);
    }

    public void placeRedstoneWallTorch(int x, int y, int z, Direction facingOut, boolean lit) {
        set(x, y, z, Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
                .setValue(RedstoneWallTorchBlock.FACING, facingOut)
                .setValue(RedstoneWallTorchBlock.LIT, lit));
    }

    public void placeRepeater(int x, int y, int z, Direction outputDir, int delay) {
        placeRepeater(x, y, z, outputDir, delay, false);
    }

    public void placeRepeater(int x, int y, int z, Direction outputDir, int delay, boolean powered) {
        set(x, y, z, Blocks.REPEATER.defaultBlockState()
                .setValue(RepeaterBlock.FACING, outputDir.getOpposite())
                .setValue(RepeaterBlock.DELAY, delay)
                .setValue(RepeaterBlock.POWERED, powered));
    }

    /** Places rotation-safe redstone wire with explicit side connections and initial steady-state power. */
    public void placeRedstoneWire(int x, int y, int z, int power, Direction... connectedDirs) {
        BlockState state = Blocks.REDSTONE_WIRE.defaultBlockState()
                .setValue(RedStoneWireBlock.POWER, Math.max(0, Math.min(15, power)))
                .setValue(RedStoneWireBlock.NORTH, RedstoneSide.NONE)
                .setValue(RedStoneWireBlock.SOUTH, RedstoneSide.NONE)
                .setValue(RedStoneWireBlock.EAST, RedstoneSide.NONE)
                .setValue(RedStoneWireBlock.WEST, RedstoneSide.NONE);
        for (Direction dir : connectedDirs) {
            state = switch (dir) {
                case NORTH -> state.setValue(RedStoneWireBlock.NORTH, RedstoneSide.SIDE);
                case SOUTH -> state.setValue(RedStoneWireBlock.SOUTH, RedstoneSide.SIDE);
                case EAST -> state.setValue(RedStoneWireBlock.EAST, RedstoneSide.SIDE);
                case WEST -> state.setValue(RedStoneWireBlock.WEST, RedstoneSide.SIDE);
                default -> state;
            };
        }
        set(x, y, z, state);
    }

    public void placeLamp(int x, int y, int z, boolean lit) {
        set(x, y, z, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, lit));
    }

    /** Places an indestructible arcane-blue dungeon viewing glass block. */
    public void placeSealedGlass(int x, int y, int z) {
        set(x, y, z, ZSSRegistries.SEALED_GLASS.get());
    }

    /** Places an indestructible crimson dungeon viewing glass block (for through-wall Quake windows). */
    public void placeSealedRedGlass(int x, int y, int z) {
        set(x, y, z, ZSSRegistries.SEALED_RED_GLASS.get());
    }

    public void placeWeightSocket(int x, int y, int z, boolean active) {
        placeWeightSocket(x, y, z, Direction.UP, active);
    }

    public void placeWeightSocket(int x, int y, int z, Direction face, boolean active) {
        set(x, y, z, ZSSRegistries.WEIGHT_SOCKET.get().defaultBlockState()
                .setValue(MechanismBlocks.WeightSocket.FACING, face)
                .setValue(MechanismBlocks.WeightSocket.ACTIVE, active));
    }

    /** Places a rotation-safe Redstone Comparator whose output points in {@code outputDir}. */
    public void placeComparator(int x, int y, int z, Direction outputDir, boolean subtractMode, boolean powered) {
        set(x, y, z, Blocks.COMPARATOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ComparatorBlock.FACING, outputDir.getOpposite())
                .setValue(net.minecraft.world.level.block.ComparatorBlock.MODE,
                        subtractMode ? net.minecraft.world.level.block.state.properties.ComparatorMode.SUBTRACT
                                : net.minecraft.world.level.block.state.properties.ComparatorMode.COMPARE)
                .setValue(net.minecraft.world.level.block.ComparatorBlock.POWERED, powered));
    }

    /** Inlay the remaining height using the chamber's own material. */
    public void inlayPegHeight(int wallX, int baseY, int wallZ, int hits, Block material) {
        inlayPegHeight(wallX, baseY, wallZ, hits, material.defaultBlockState());
    }

    public void inlayPegHeight(int wallX, int baseY, int wallZ, int hits, BlockState material) {
        fill(wallX, baseY, wallZ, wallX, baseY + 3 - hits, wallZ, material);
    }

    public void placePeg(int x, int y, int z, Block pegBlock, int hits) {
        placePeg(x, y, z, pegBlock, Direction.UP, hits);
    }

    public void placePeg(int x, int y, int z, Block pegBlock, Direction face, int hits) {
        set(x, y, z, pegBlock.defaultBlockState()
                .setValue(MechanismBlocks.Peg.FACING, face)
                .setValue(MechanismBlocks.Peg.HITS, Math.max(0, Math.min(3, hits))));
    }

    /** Places a destructible fuse base (e.g. blastable SecretStone or QuakeStone) topped by a lit Redstone Torch. */
    public void placeFuseTorch(int x, int y, int z, BlockState baseBlock) {
        set(x, y, z, baseBlock);
        placeRedstoneTorch(x, y + 1, z, true);
    }

    /** Places an Observer whose sensing face points in {@code watchDir} and emits pulse out {@code watchDir.getOpposite()}. */
    public void placeObserver(int x, int y, int z, Direction watchDir) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, watchDir);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        // Use UPDATE_KNOWN_SHAPE so placing stacked or adjacent observers during worldgen never triggers false pulses.
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /**
     * Places a permanent Observer -> normal Piston -> RedstoneBlock latch.
     * The Observer at (x, y, z) watches {@code watchDir} and triggers a Piston at {@code (x,y,z) - watchDir}
     * which pushes a RedstoneBlock one step in {@code pushDir} into the active air socket at
     * {@code (x,y,z) - watchDir + pushDir*2}.
     */
    public void placeObserverLatch(int x, int y, int z, Direction watchDir, Direction pushDir, Palette palette) {
        placeObserver(x, y, z, watchDir);
        int px = x - watchDir.getStepX();
        int py = y - watchDir.getStepY();
        int pz = z - watchDir.getStepZ();
        set(px, py, pz, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, pushDir));
        int rx = px + pushDir.getStepX();
        int ry = py + pushDir.getStepY();
        int rz = pz + pushDir.getStepZ();
        int sx = rx + pushDir.getStepX();
        int sy = ry + pushDir.getStepY();
        int sz = rz + pushDir.getStepZ();
        set(rx, ry, rz, Blocks.REDSTONE_BLOCK);
        air(sx, sy, sz);
        set(px, py - 1, pz, palette.unbreakableTrim());
        set(rx, ry - 1, rz, palette.unbreakableTrim());
        set(sx, sy - 1, sz, palette.unbreakableTrim());
    }

    /** Places an unextended Sticky Piston facing {@code facing} (100% chunk-boundary safe). */
    public void placeStickyPiston(int x, int y, int z, Direction facing) {
        set(x, y, z, Blocks.STICKY_PISTON.defaultBlockState()
                .setValue(PistonBaseBlock.FACING, facing)
                .setValue(PistonBaseBlock.EXTENDED, false));
    }

    public void placeIronTrapdoor(int x, int y, int z, Direction facing, Half half, boolean open) {
        set(x, y, z, Blocks.IRON_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, facing)
                .setValue(TrapDoorBlock.HALF, half)
                .setValue(TrapDoorBlock.OPEN, open)
                .setValue(TrapDoorBlock.POWERED, open));
    }

    public void placeTargetBlock(int x, int y, int z) {
        set(x, y, z, Blocks.TARGET);
    }

    /** Places a Dropper loaded with {@code count} of {@code item} in slot 0 (rotation-safe). */
    public void placeDropperWithItem(int x, int y, int z, Direction facing, Item item, int count) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = Blocks.DROPPER.defaultBlockState()
                .setValue(DropperBlock.FACING, facing)
                .setValue(DropperBlock.TRIGGERED, false);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof DropperBlockEntity dropper) {
            dropper.setItem(0, new ItemStack(item, Math.max(1, count)));
            dropper.setChanged();
        }
    }

    /** Places a Dispenser loaded with {@code count} arrows in slot 0 (for trap alcoves). */
    public void placeDispenserWithArrows(int x, int y, int z, Direction facing, int count) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = Blocks.DISPENSER.defaultBlockState()
                .setValue(DispenserBlock.FACING, facing)
                .setValue(DispenserBlock.TRIGGERED, false);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof DispenserBlockEntity dispenser) {
            dispenser.setItem(0, new ItemStack(Items.ARROW, Math.max(1, count)));
            dispenser.setChanged();
        }
    }

    public void placeTimeBlock(int x, int y, int z, boolean ethereal) {
        set(x, y, z, ZSSRegistries.TIME_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.TimeBlock.ETHEREAL, ethereal));
    }

    public void placeRoyalBlock(int x, int y, int z, boolean ethereal) {
        set(x, y, z, ZSSRegistries.ROYAL_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.TimeBlock.ETHEREAL, ethereal));
    }

    public void placeHookTarget(int x, int y, int z, Direction facing) {
        set(x, y, z, ZSSRegistries.HOOK_TARGET.get().defaultBlockState()
                .setValue(MechanismBlocks.HookTarget.FACING, facing));
    }

    public void placeHookTargetAll(int x, int y, int z) {
        set(x, y, z, ZSSRegistries.HOOK_TARGET_ALL.get().defaultBlockState());
    }

    public void placeBeam(int x, int y, int z, Direction.Axis axis) {
        set(x, y, z, ZSSRegistries.BEAM_WOODEN.get().defaultBlockState()
                .setValue(MechanismBlocks.Beam.AXIS, axis));
    }

    public void placeChest(int x, int y, int z, Direction facing, ResourceLocation lootTable) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(lootTable, cellRandom(x, y, z).nextLong());
        }
    }

    public void placeLockedChest(int x, int y, int z, Direction facing, ResourceLocation lootTable) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = ZSSRegistries.CHEST_LOCKED.get().defaultBlockState()
                .setValue(LockedChestBlock.FACING, facing);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof StageNineBlockEntities.Storage storage) {
            storage.setLootTable(lootTable, cellRandom(x, y, z).nextLong());
        }
    }

    public void placeInvisibleChest(int x, int y, int z, Direction facing, ResourceLocation lootTable) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = ZSSRegistries.CHEST_INVISIBLE.get().defaultBlockState()
                .setValue(LockedChestBlock.FACING, facing)
                .setValue(LockedChestBlock.VISIBLE, false)
                .setValue(LockedChestBlock.UNLOCKED, false);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof StageNineBlockEntities.Storage storage) {
            storage.setLootTable(lootTable, cellRandom(x, y, z).nextLong());
        }
    }

    public void placeJar(int x, int y, int z) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        level.setBlock(worldPos, ZSSRegistries.CERAMIC_JAR.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof StageNineBlockEntities.Storage storage) {
            storage.setLootTable(DungeonLootTables.JAR, cellRandom(x, y, z).nextLong());
        }
    }

    public void placeReturnCircle(int x, int y, int z, BlockPos entrance) {
        BlockPos pos = toWorld(x, y, z);
        if (!clip.isInside(pos)) return;
        level.setBlock(pos, ZSSRegistries.RETURN_CIRCLE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(pos) instanceof ReturnCircleBlock.Destination circle) {
            circle.bind(entrance);
        }
    }

    public void placeGossipStone(int x, int y, int z, String messageKey) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        level.setBlock(worldPos, ZSSRegistries.GOSSIP_STONE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof StageNineBlockEntities.GossipStone stone) {
            CompoundTag tag = new CompoundTag();
            tag.putString("message", messageKey);
            tag.putUUID("owner", WORLDGEN_OWNER);
            stone.load(tag);
            stone.setChanged();
        }
    }

    public void placeInscription(int x, int y, int z, Direction facing, ResourceLocation songId) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = ZSSRegistries.INSCRIPTION.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, facing);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof StageNineBlockEntities.Inscription inscription) {
            CompoundTag tag = new CompoundTag();
            tag.putString("song", songId.toString());
            tag.putUUID("owner", WORLDGEN_OWNER);
            inscription.load(tag);
            inscription.setChanged();
        }
    }

    // ==================== Event-Driven Zelda Dungeon Primitives ====================

    /**
     * Places an unbreakable, redstone-immune {@code dungeon_iron_door} framed tightly in unbreakable trim.
     * Strictly requires right-clicking with a {@code dungeon_key} to unlock.
     */
    public void placeDungeonIronDoor(int x, int y, int z, Direction facing, Palette palette) {
        Direction side = facing.getClockWise();
        set(x, y - 1, z, palette.unbreakableTrim());
        set(x, y + 2, z, palette.unbreakableTrim());
        for (int dy = 0; dy <= 1; dy++) {
            set(x + side.getStepX(), y + dy, z + side.getStepZ(), palette.unbreakableTrim());
            set(x - side.getStepX(), y + dy, z - side.getStepZ(), palette.unbreakableTrim());
        }
        BlockState base = ZSSRegistries.DUNGEON_IRON_DOOR.get().defaultBlockState()
                .setValue(DungeonIronDoorBlock.FACING, facing)
                .setValue(DungeonIronDoorBlock.UNLOCKED, false)
                .setValue(DungeonIronDoorBlock.OPEN, false);
        set(x, y, z, base.setValue(DungeonIronDoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, base.setValue(DungeonIronDoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Places an event-controlled unbreakable portcullis gate volume ({@code OPEN=false} closed, {@code true} open). */
    public void placePuzzleGate(int x0, int y0, int z0, int x1, int y1, int z1, boolean open) {
        fill(x0, y0, z0, x1, y1, z1, ZSSRegistries.PUZZLE_GATE.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.PuzzleGate.OPEN, open));
    }

    /** Places a classic Zelda blue/gold Crystal Switch (toggled by arrows, boomerangs, whips, bombs, quake, melee). */
    public void placeCrystalSwitch(int x, int y, int z, boolean active) {
        set(x, y, z, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE, active));
    }

    /** Places a solar clock or a local Song of Storms intake. */
    public void placeAncientCrest(int x, int y, int z, PuzzleMechanismBlocks.CrestKind kind, boolean active) {
        set(x, y, z, ZSSRegistries.ANCIENT_CREST.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.AncientCrest.KIND, kind)
                .setValue(PuzzleMechanismBlocks.AncientCrest.ACTIVE, active));
    }

    /** Places an unlocked chest holding strictly one {@code dungeon_key} (mid-dungeon key progression). */
    public void placeKeyChest(int x, int y, int z, Direction facing) {
        BlockPos worldPos = toWorld(x, y, z);
        if (!clip.isInside(worldPos)) return;
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        if (rotation != Rotation.NONE) state = state.rotate(rotation);
        level.setBlock(worldPos, state, Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof ChestBlockEntity chest) {
            chest.setItem(13, new ItemStack(ZSSRegistries.getItem("dungeon_key"), 1));
            chest.setChanged();
        }
    }

    /** Places a subtle candle cluster (1..4 candles, lit or unlit) for abstract Zelda environmental clues. */
    public void placeCandleCluster(int x, int y, int z, Block candleBlock, int count, boolean lit) {
        set(x, y, z, candleBlock.defaultBlockState()
                .setValue(CandleBlock.CANDLES, Math.max(1, Math.min(4, count)))
                .setValue(CandleBlock.LIT, lit));
    }

    /** Local-coordinate condition for {@link #placePuzzleController}; automatically rotated into world deltas. */
    public record LocalCondition(PuzzleControllerBlockEntity.ConditionKind kind, int x, int y, int z, int param, boolean flag) {
        public static LocalCondition pegExact(int x, int y, int z, int hits) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.PEG_EXACT, x, y, z, hits, false);
        }
        public static LocalCondition pegMin(int x, int y, int z, int minHits) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.PEG_MIN, x, y, z, minHits, false);
        }
        public static LocalCondition pegShattered(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.PEG_SHATTERED, x, y, z, 0, false);
        }
        /** A passage is clear if the peg is flush or was smashed by a heavy hammer. */
        public static LocalCondition pegCleared(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.PEG_CLEARED, x, y, z, 0, false);
        }
        public static LocalCondition weightSocket(int x, int y, int z, boolean heavyOnly) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.WEIGHT_SOCKET, x, y, z, 0, heavyOnly);
        }
        public static LocalCondition forgeSet(int x, int y, int z, int spacing) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.FORGE_SET, x, y, z, spacing, true);
        }
        public static LocalCondition controllerTriggered(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.CONTROLLER_TRIGGERED, x, y, z, 0, true);
        }
        public static LocalCondition leverOn(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.LEVER_ON, x, y, z, 0, true);
        }
        public static LocalCondition doorUnlocked(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.DOOR_UNLOCKED, x, y, z, 0, true);
        }
        public static LocalCondition gateOpen(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.GATE_OPEN, x, y, z, 0, true);
        }
        public static LocalCondition crystal(int x, int y, int z, boolean active) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.CRYSTAL, x, y, z, 0, active);
        }
        public static LocalCondition linkedCrystal(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.LINKED_CRYSTAL, x, y, z, 0, true);
        }
        public static LocalCondition crest(int x, int y, int z, boolean active) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.CREST, x, y, z, 0, active);
        }
        public static LocalCondition timeBlock(int x, int y, int z, boolean ethereal) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.TIME_BLOCK, x, y, z, 0, ethereal);
        }
        public static LocalCondition blockAir(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.BLOCK_AIR, x, y, z, 0, false);
        }
        public static LocalCondition waterPresent(int x, int y, int z) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.WATER_PRESENT, x, y, z, 0, false);
        }
        public static LocalCondition nightOrSolar(int x, int y, int z, boolean expectedActive) {
            return new LocalCondition(PuzzleControllerBlockEntity.ConditionKind.NIGHT_OR_SOLAR, x, y, z, 0, expectedActive);
        }
    }

    /** Local-coordinate action for {@link #placePuzzleController}; automatically rotated into world deltas &amp; directions. */
    public record LocalAction(PuzzleControllerBlockEntity.ActionKind kind, int x0, int y0, int z0,
                              int x1, int y1, int z1, boolean flag, String strParam, Direction facing) {
        public static LocalAction openGate(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.SET_GATE_OPEN, x0, y0, z0, x1, y1, z1, true, "", Direction.NORTH);
        }
        public static LocalAction openGateWithChime(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.SET_GATE_OPEN, x0, y0, z0, x1, y1, z1,
                    true, PuzzleControllerBlockEntity.CHIME_ON_OPEN, Direction.NORTH);
        }
        public static LocalAction closeGate(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.SET_GATE_OPEN, x0, y0, z0, x1, y1, z1, false, "", Direction.NORTH);
        }
        public static LocalAction extendPeg(int x, int y, int z) {
            return extendPeg(x, y, z, true);
        }
        /** Move the installed wooden peg along its own axis. A reversible controller inverts this on release. */
        public static LocalAction extendPeg(int x, int y, int z, boolean extendWhenActive) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.EXTEND_PEG,
                    x, y, z, x, y, z, extendWhenActive, "", Direction.NORTH);
        }
        public static LocalAction clearVolume(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.CLEAR_VOLUME, x0, y0, z0, x1, y1, z1, true, "", Direction.NORTH);
        }
        public static LocalAction floodWater(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.FLOOD_WATER, x0, y0, z0, x1, y1, z1, true, "", Direction.NORTH);
        }
        public static LocalAction drainWater(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.DRAIN_WATER, x0, y0, z0, x1, y1, z1, true, "", Direction.NORTH);
        }
        public static LocalAction dischargeCrest(int x, int y, int z, String hint) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.DISCHARGE_CREST, x, y, z, x, y, z, true, hint, Direction.NORTH);
        }
        public static LocalAction lava(int x0, int y0, int z0, int x1, int y1, int z1, boolean fill) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.SET_LAVA, x0, y0, z0, x1, y1, z1, fill, "", Direction.NORTH);
        }
        public static LocalAction quenchWall(int x0, int y0, int z0, int x1, int y1, int z1) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.QUENCH_WALL, x0, y0, z0, x1, y1, z1, true, "", Direction.NORTH);
        }
        public static LocalAction spawnKeyChest(int x, int y, int z, Direction facing) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.SPAWN_KEY_CHEST, x, y, z, x, y, z, true, "", facing);
        }
        public static LocalAction dropKey(int x, int y, int z) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.DROP_KEY, x, y, z, x, y, z, true, "", Direction.NORTH);
        }
        public static LocalAction placeBlock(int x, int y, int z, String blockId, Direction facing) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.PLACE_BLOCK, x, y, z, x, y, z, true, blockId, facing);
        }
        public static LocalAction revealInvisibleChest(int x, int y, int z) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.REVEAL_INVISIBLE_CHEST, x, y, z, x, y, z, true, "", Direction.NORTH);
        }
        public static LocalAction triggerTrap(int x, int y, int z, Direction facing, String trapKind) {
            return new LocalAction(PuzzleControllerBlockEntity.ActionKind.TRIGGER_TRAP, x, y, z, x, y, z, true, trapKind, facing);
        }
    }

    /**
     * Places an unbreakable {@code puzzle_controller} keystone at local {@code (cx, cy, cz)} and serializes all
     * conditions and actions as exact world-rotated relative offsets (100% safe under all 4 structure rotations).
     */
    public void placePuzzleController(int cx, int cy, int cz, List<LocalCondition> conds,
                                      List<LocalAction> acts, boolean reversible, boolean silent) {
        placePuzzleController(cx, cy, cz, conds, acts, reversible, silent, false);
    }

    public void placePuzzleController(int cx, int cy, int cz, List<LocalCondition> conds,
                                      List<LocalAction> acts, boolean reversible, boolean silent, boolean initiallyActive) {
        int wxC = worldX(cx, cz);
        int wyC = originY + cy;
        int wzC = worldZ(cx, cz);
        if (!clip.isInside(wxC, wyC, wzC)) return;

        BlockPos worldPos = new BlockPos(wxC, wyC, wzC);
        level.setBlock(worldPos, ZSSRegistries.PUZZLE_CONTROLLER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(worldPos) instanceof PuzzleControllerBlockEntity controller) {
            List<PuzzleControllerBlockEntity.Condition> worldConds = new ArrayList<>(conds.size());
            for (LocalCondition c : conds) {
                worldConds.add(new PuzzleControllerBlockEntity.Condition(
                        c.kind(),
                        worldX(c.x(), c.z()) - wxC,
                        c.y() - cy,
                        worldZ(c.x(), c.z()) - wzC,
                        c.param(),
                        c.flag()));
            }
            List<PuzzleControllerBlockEntity.Action> worldActs = new ArrayList<>(acts.size());
            for (LocalAction a : acts) {
                Direction dir = a.facing() != null && rotation != Rotation.NONE
                        ? rotation.rotate(a.facing()) : a.facing();
                worldActs.add(new PuzzleControllerBlockEntity.Action(
                        a.kind(),
                        worldX(a.x0(), a.z0()) - wxC,
                        a.y0() - cy,
                        worldZ(a.x0(), a.z0()) - wzC,
                        worldX(a.x1(), a.z1()) - wxC,
                        a.y1() - cy,
                        worldZ(a.x1(), a.z1()) - wzC,
                        a.flag(),
                        a.strParam(),
                        dir));
            }
            controller.configure(worldConds, worldActs, reversible, silent, initiallyActive);
        }
    }
}
