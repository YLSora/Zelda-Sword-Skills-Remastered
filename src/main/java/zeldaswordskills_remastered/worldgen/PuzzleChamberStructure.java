package zeldaswordskills_remastered.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Biome-classified 3-floor Zelda puzzle chambers (three Overworld themes, two Nether themes).
 * Overworld chambers bury their full unbreakable shell deeply beneath the lowest terrain point
 * across their footprint and connect upward to a compact surface ruin pavilion via a sealed stairwell;
 * Nether chambers orient their grand portal toward an open cavern ledge.
 */
public final class PuzzleChamberStructure extends Structure {
    public static final Codec<PuzzleChamberStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            PuzzleChamberTheme.CODEC.fieldOf("theme").forGetter(PuzzleChamberStructure::theme)
    ).apply(instance, PuzzleChamberStructure::new));

    private final PuzzleChamberTheme theme;

    public PuzzleChamberStructure(StructureSettings settings, PuzzleChamberTheme theme) {
        super(settings);
        this.theme = theme;
    }

    public PuzzleChamberTheme theme() {
        return theme;
    }

    public boolean isEnabledInConfig() {
        if (!ZSSConfig.SERVER.generateStructures.get()) return false;
        return theme.isNether()
                ? ZSSConfig.SERVER.generateNetherPuzzleChambers.get()
                : ZSSConfig.SERVER.generateOverworldPuzzleChambers.get();
    }

    @Override
    public StructureType<?> type() {
        return ZSSRegistries.PUZZLE_CHAMBER_STRUCTURE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!isEnabledInConfig()) return Optional.empty();
        return theme.isNether() ? findNetherPoint(context) : findOverworldPoint(context);
    }

    private Optional<GenerationStub> findOverworldPoint(GenerationContext context) {
        long seed = context.random().nextLong();
        Rotation rotation = Rotation.values()[Math.floorMod(context.random().nextInt(), 4)];
        int variant = Math.floorMod(context.random().nextInt(), theme.variantCount());
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int sx = swapped ? theme.depth() : theme.width();
        int sz = swapped ? theme.width() : theme.depth();
        int originX = context.chunkPos().getMiddleBlockX() - sx / 2;
        int originZ = context.chunkPos().getMiddleBlockZ() - sz / 2;
        int centerX = originX + sx / 2;
        int centerZ = originZ + sz / 2;

        // Fast biome reject BEFORE any expensive 3D density/noise column evaluation.
        Holder<Biome> approxBiome = context.biomeSource().getNoiseBiome(
                centerX >> 2, 16, centerZ >> 2, context.randomState().sampler());
        if (!approxBiome.is(BiomeTags.IS_OVERWORLD) || !context.validBiome().test(approxBiome)) {
            return Optional.empty();
        }

        // Entrance spiral stairwell center sits at local (width / 2, z = 3)
        BlockPos entranceOffset = localOffset(theme.width() / 2, 3, theme.width(), theme.depth(), rotation);
        int entX = originX + entranceOffset.getX();
        int entZ = originZ + entranceOffset.getZ();
        int entY = context.chunkGenerator().getBaseHeight(entX, entZ, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState()) - 1;
        int entSurface = context.chunkGenerator().getBaseHeight(entX, entZ, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState()) - 1;
        if (entSurface != entY) return Optional.empty();

        Holder<Biome> biome = context.biomeSource().getNoiseBiome(
                centerX >> 2, entY >> 2, centerZ >> 2, context.randomState().sampler());
        if (!biome.is(BiomeTags.IS_OVERWORLD) || !context.validBiome().test(biome)) return Optional.empty();

        NoiseColumn entCol = context.chunkGenerator().getBaseColumn(entX, entZ,
                context.heightAccessor(), context.randomState());
        if (!isSolidOverworldGround(entCol.getBlock(entY)) || !entCol.getBlock(entY + 1).isAir()) {
            return Optional.empty();
        }

        // Probe a 3x3 footprint grid (4 corners + 4 edge midpoints + center) using heightmaps only
        // (zero NoiseColumn[384] heap allocations; WORLD_SURFACE_WG != OCEAN_FLOOR_WG detects surface fluids).
        int low = entY;
        int high = entY;
        for (int gx = 0; gx <= 2; gx++) {
            int px = originX + ((sx - 1) * gx) / 2;
            for (int gz = 0; gz <= 2; gz++) {
                int pz = originZ + ((sz - 1) * gz) / 2;
                int y = context.chunkGenerator().getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(), context.randomState()) - 1;
                int surf = context.chunkGenerator().getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(), context.randomState()) - 1;
                if (surf != y) return Optional.empty();
                low = Math.min(low, y);
                high = Math.max(high, y);
                if (high - low > 16) return Optional.empty();
            }
        }

        // Place the dungeon shell deeply below the lowest surface point across the entire footprint.
        int originY = low - theme.height() - theme.surfaceDepth();
        int minBuild = context.heightAccessor().getMinBuildHeight();
        int maxBuild = context.heightAccessor().getMaxBuildHeight();
        if (originY <= minBuild + 8 || entY + 10 >= maxBuild) return Optional.empty();

        // Check both outer roofs against the slope without shifting the entrance.
        if (theme == PuzzleChamberTheme.TIME_CORRIDOR) {
            var relay = TimeCorridorCistern.relayRoom(variant == 1);
            var pump = TimeCorridorCistern.pumpWing(variant == 1);
            int outerX = variant == 1 ? pump.maxX() : pump.minX();
            for (int i = 0; i <= 2; i++) {
                int x = relay.minX() + (relay.getXSpan() - 1) * i / 2;
                int z = pump.minZ() + (pump.getZSpan() - 1) * i / 2;
                if (!hasCover(context, rotation, originX, originZ, x, relay.minZ(), originY + relay.maxY())
                        || !hasCover(context, rotation, originX, originZ, outerX, z, originY + pump.maxY())) {
                    return Optional.empty();
                }
            }
        }

        // surfaceRelY is always strictly above the underground roof (at least theme.height() + surfaceDepth).
        int surfaceRelY = Math.max(theme.height() + theme.surfaceDepth(), entY - originY);
        int paletteStyle = pickOverworldStyle(biome);
        BlockPos origin = new BlockPos(originX, originY, originZ);
        BlockPos locatePoint = new BlockPos(entX, entY + 1, entZ);
        return Optional.of(new GenerationStub(locatePoint, builder ->
                builder.addPiece(new PuzzleChamberPiece(theme, variant, paletteStyle, origin, rotation, surfaceRelY, seed))));
    }

    private boolean hasCover(GenerationContext context, Rotation rotation, int originX, int originZ,
                             int x, int z, int roofY) {
        BlockPos edge = localOffset(x, z, theme.width(), theme.depth(), rotation);
        int ground = context.chunkGenerator().getBaseHeight(originX + edge.getX(), originZ + edge.getZ(),
                Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()) - 1;
        return ground >= roofY + theme.surfaceDepth();
    }

    private Optional<GenerationStub> findNetherPoint(GenerationContext context) {
        long seed = context.random().nextLong();
        int variant = Math.floorMod(context.random().nextInt(), theme.variantCount());
        int midX = context.chunkPos().getMiddleBlockX();
        int midZ = context.chunkPos().getMiddleBlockZ();

        // Fast biome reject before allocating any NoiseColumns.
        Holder<Biome> midBiome = context.biomeSource().getNoiseBiome(
                midX >> 2, 16, midZ >> 2, context.randomState().sampler());
        if (!context.validBiome().test(midBiome)) {
            Holder<Biome> lowBiome = context.biomeSource().getNoiseBiome(
                    midX >> 2, 10, midZ >> 2, context.randomState().sampler());
            if (!context.validBiome().test(lowBiome)) return Optional.empty();
        }

        NoiseColumn centerCol = context.chunkGenerator().getBaseColumn(midX, midZ,
                context.heightAccessor(), context.randomState());

        // Sample the center first. Only pay for the outer columns if a walkable ledge exists.
        int startRot = Math.floorMod(context.random().nextInt(), 4);
        Rotation[] rotations = new Rotation[4];
        int[] originXs = new int[4];
        int[] originZs = new int[4];
        int[] portalXs = new int[4];
        int[] portalZs = new int[4];
        NoiseColumn[][][] portalCols = new NoiseColumn[4][5][APPROACH_DEPTH];
        for (int rIdx = 0; rIdx < 4; rIdx++) {
            Rotation rotation = Rotation.values()[(startRot + rIdx) % 4];
            rotations[rIdx] = rotation;
            boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
            int sx = swapped ? theme.depth() : theme.width();
            int sz = swapped ? theme.width() : theme.depth();
            originXs[rIdx] = midX - sx / 2;
            originZs[rIdx] = midZ - sz / 2;
            BlockPos portalFront = localOffset(theme.width() / 2, -2, theme.width(), theme.depth(), rotation);
            portalXs[rIdx] = originXs[rIdx] + portalFront.getX();
            portalZs[rIdx] = originZs[rIdx] + portalFront.getZ();
        }

        // Nether chambers are self-contained fortified citadels and may freely protrude into open caverns;
        // we only ensure they sit cleanly between the lava sea (y >= 32) and the Nether roof (y + h <= 122),
        // with an unobstructed non-lava entry ledge immediately outside the portal.
        int maxOriginY = 122 - theme.height();
        for (int floorY = 34; floorY <= Math.min(82, maxOriginY + 2); floorY++) {
            BlockState floorState = centerCol.getBlock(floorY);
            if (!isNaturalNether(floorState) && !floorState.isAir()) continue;
            Holder<Biome> biome = context.biomeSource().getNoiseBiome(
                    midX >> 2, (floorY + 3) >> 2, midZ >> 2, context.randomState().sampler());
            if (!context.validBiome().test(biome)) continue;

            int originY = floorY - 2;
            if (originY < 32 || originY + theme.height() > 122) continue;

            for (int rIdx = 0; rIdx < 4; rIdx++) {
                Rotation rotation = rotations[rIdx];
                NoiseColumn[][] columns = portalCols[rIdx];
                int ox = originXs[rIdx], oz = originZs[rIdx];
                if (!hasOpenApproach(floorY, (side, distance) -> {
                    int index = side + 2;
                    NoiseColumn col = columns[index][distance - 1];
                    if (col == null) {
                        BlockPos offset = localOffset(theme.width() / 2 + side, -distance,
                                theme.width(), theme.depth(), rotation);
                        col = context.chunkGenerator().getBaseColumn(ox + offset.getX(), oz + offset.getZ(),
                                context.heightAccessor(), context.randomState());
                        columns[index][distance - 1] = col;
                    }
                    return col;
                })) continue;
                BlockPos origin = new BlockPos(originXs[rIdx], originY, originZs[rIdx]);
                BlockPos locatePoint = new BlockPos(portalXs[rIdx], floorY + 1, portalZs[rIdx]);
                int paletteStyle = theme == PuzzleChamberTheme.MAGMA_VAULT ? 1 : 0;
                return Optional.of(new GenerationStub(locatePoint, builder ->
                        builder.addPiece(new PuzzleChamberPiece(theme, variant, paletteStyle, origin, rotation, 2, seed))));
            }
        }
        return Optional.empty();
    }

    static final int APPROACH_DEPTH = 6;

    /** Local coordinates relative to the rotated threshold. The middle three lanes need footing. */
    public static boolean hasOpenApproach(int floorY, BiFunction<Integer, Integer, NoiseColumn> sample) {
        for (int side : new int[]{0, -1, 1, -2, 2}) {
            for (int depth = 1; depth <= APPROACH_DEPTH; depth++) {
                NoiseColumn col = sample.apply(side, depth);
                BlockState foot = col.getBlock(floorY);
                if (!foot.getFluidState().isEmpty()) return false;
                if (Math.abs(side) <= 1 && !isNaturalNether(foot)
                        && !(foot.isAir() && isNaturalNether(col.getBlock(floorY - 1)))) return false;
                for (int dy = 1; dy <= 4; dy++) {
                    if (!col.getBlock(floorY + dy).isAir()) return false;
                }
            }
        }
        return true;
    }

    static BlockPos localOffset(int lx, int lz, int width, int depth, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new BlockPos(depth - 1 - lz, 0, lx);
            case CLOCKWISE_180 -> new BlockPos(width - 1 - lx, 0, depth - 1 - lz);
            case COUNTERCLOCKWISE_90 -> new BlockPos(lz, 0, width - 1 - lx);
            default -> new BlockPos(lx, 0, lz);
        };
    }

    private static int pickOverworldStyle(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_BADLANDS) || biome.is(Biomes.DESERT)) return 1;
        if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.SNOWY_TAIGA) || biome.is(Biomes.GROVE)
                || biome.is(Biomes.FROZEN_PEAKS) || biome.is(Biomes.ICE_SPIKES) || biome.is(Biomes.SNOWY_SLOPES)) {
            return 2;
        }
        return 0;
    }

    private static boolean isSolidOverworldGround(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE);
    }

    private static boolean isNaturalNether(BlockState state) {
        return state.is(Blocks.NETHERRACK) || state.is(Blocks.BASALT) || state.is(Blocks.BLACKSTONE)
                || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)
                || state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.WARPED_NYLIUM);
    }
}
