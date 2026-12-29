package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import zeldaswordskills_remastered.registry.ZSSRegistries;

/**
 * Serialized structure piece for all five Zelda puzzle chamber themes.
 * Delegates deterministic block placement to {@link OverworldPuzzleChambers} or {@link NetherPuzzleChambers}.
 */
public final class PuzzleChamberPiece extends StructurePiece {
    private final PuzzleChamberTheme theme;
    private final int variant;
    private final int paletteStyle;
    private final BlockPos origin;
    private final Rotation rotation;
    private final int surfaceRelY;
    private final long seed;

    public PuzzleChamberPiece(PuzzleChamberTheme theme, int variant, int paletteStyle,
                              BlockPos origin, Rotation rotation, int surfaceRelY, long seed) {
        super(ZSSRegistries.PUZZLE_CHAMBER_PIECE.get(), 0,
                computeBounds(theme, variant, origin, rotation, surfaceRelY));
        this.theme = theme;
        this.variant = Math.floorMod(variant, theme.variantCount());
        this.paletteStyle = paletteStyle;
        this.origin = origin.immutable();
        this.rotation = rotation;
        this.surfaceRelY = surfaceRelY;
        this.seed = seed;
    }

    public PuzzleChamberPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ZSSRegistries.PUZZLE_CHAMBER_PIECE.get(), tag);
        this.theme = PuzzleChamberTheme.byName(tag.getString("Theme"));
        this.variant = Math.floorMod(tag.getInt("Variant"), theme.variantCount());
        this.paletteStyle = tag.getInt("PaletteStyle");
        this.origin = new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"));
        this.rotation = Rotation.values()[Math.floorMod(tag.getInt("Rotation"), 4)];
        this.surfaceRelY = tag.getInt("SurfaceRelY");
        this.seed = tag.getLong("ChamberSeed");
    }

    private static BoundingBox wingBounds(BoundingBox room, BlockPos origin, Rotation rotation) {
        int width = TimeCorridorBuilder.WIDTH, depth = TimeCorridorBuilder.DEPTH;
        BlockPos a = PuzzleChamberStructure.localOffset(room.minX(), room.minZ(), width, depth, rotation);
        BlockPos b = PuzzleChamberStructure.localOffset(room.maxX(), room.maxZ(), width, depth, rotation);
        return BoundingBox.fromCorners(origin.offset(a).above(room.minY()), origin.offset(b).above(room.maxY()));
    }

    private static BoundingBox computeBounds(PuzzleChamberTheme theme, int variant, BlockPos origin, Rotation rotation, int surfaceRelY) {
        int totalHeight = theme.isNether()
                ? theme.height()
                : Math.max(theme.height(), surfaceRelY + 8);
        BoundingBox bounds = PuzzleChamberCanvas.rotatedBounds(origin, theme.width(), totalHeight, theme.depth(), rotation);
        if (theme == PuzzleChamberTheme.TIME_CORRIDOR) {
            boolean mirror = Math.floorMod(variant, 2) == 1;
            bounds.encapsulate(wingBounds(TimeCorridorCistern.relayRoom(mirror), origin, rotation));
            bounds.encapsulate(wingBounds(TimeCorridorCistern.pumpWing(mirror), origin, rotation));
        }
        if (theme.isNether()) {
            BlockPos center = origin.offset(bounds.getXSpan() / 2, 0, bounds.getZSpan() / 2);
            bounds.encapsulate(center.relative(rotation.rotate(net.minecraft.core.Direction.NORTH),
                    theme.depth() / 2 + PuzzleChamberStructure.APPROACH_DEPTH));
        }
        return bounds;
    }

    public PuzzleChamberTheme theme() { return theme; }
    public int variant() { return variant; }
    public int paletteStyle() { return paletteStyle; }
    public BlockPos origin() { return origin; }
    public Rotation rotation() { return rotation; }
    public int surfaceRelY() { return surfaceRelY; }

    public boolean containsInterior(BlockPos pos) {
        int y = pos.getY() - origin.getY();
        if (y < 0 || !getBoundingBox().isInside(pos)) return false;
        // Generation also clears an outdoor approach in the Nether and space above the entrance pavilion.
        if (y < theme.height()) {
            if (pos.getX() >= origin.getX() && pos.getX() < origin.getX() + theme.width()
                    && pos.getZ() >= origin.getZ() && pos.getZ() < origin.getZ() + theme.depth()) return true;
            if (theme != PuzzleChamberTheme.TIME_CORRIDOR) return false;
            return wingBounds(TimeCorridorCistern.relayRoom(variant == 1), origin, rotation).isInside(pos)
                    || wingBounds(TimeCorridorCistern.pumpWing(variant == 1), origin, rotation).isInside(pos);
        }
        if (theme.isNether() || y > surfaceRelY) return false;
        BlockPos shaft = origin.offset(PuzzleChamberStructure.localOffset(OverworldPuzzleChambers.ENTRANCE_CX,
                OverworldPuzzleChambers.ENTRANCE_CZ, theme.width(), theme.depth(), rotation));
        return Math.abs(pos.getX() - shaft.getX()) <= 2 && Math.abs(pos.getZ() - shaft.getZ()) <= 2;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Theme", theme.getSerializedName());
        tag.putInt("Variant", variant);
        tag.putInt("PaletteStyle", paletteStyle);
        tag.putInt("OriginX", origin.getX());
        tag.putInt("OriginY", origin.getY());
        tag.putInt("OriginZ", origin.getZ());
        tag.putInt("Rotation", rotation.ordinal());
        tag.putInt("SurfaceRelY", surfaceRelY);
        tag.putLong("ChamberSeed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                            RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
        PuzzleChamberCanvas canvas = new PuzzleChamberCanvas(
                level, clip, origin, theme.width(), theme.depth(), rotation, seed);
        if (theme.isNether()) {
            NetherPuzzleChambers.build(canvas, theme, variant, paletteStyle);
            // Clear fungi and decoration placed after the noise sampling step. Keep the approach
            // within the structure bounds so a chunk border never cuts off the last few steps.
            int cx = theme.width() / 2;
            int y = NetherPuzzleChambers.PORTAL_FLOOR_Y;
            int start = -PuzzleChamberStructure.APPROACH_DEPTH;
            canvas.fillAir(cx - 2, y + 1, start, cx + 2, y + 4, -1);
            canvas.fill(cx - 1, y, start, cx + 1, y, -1,
                    PuzzleChamberCanvas.Palette.netherBlackstone().unbreakableFloor());
        } else {
            OverworldPuzzleChambers.build(canvas, theme, variant, paletteStyle, surfaceRelY);
        }
    }
}
