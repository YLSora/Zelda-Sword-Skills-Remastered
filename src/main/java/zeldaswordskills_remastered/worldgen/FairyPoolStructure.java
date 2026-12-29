package zeldaswordskills_remastered.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.Optional;

public final class FairyPoolStructure extends Structure {
    public static final Codec<FairyPoolStructure> CODEC = simpleCodec(FairyPoolStructure::new);

    public FairyPoolStructure(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return ZSSRegistries.FAIRY_POOL_STRUCTURE.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!ZSSConfig.SERVER.generateStructures.get()) return Optional.empty();
        int x = context.chunkPos().getMiddleBlockX() - FairyPoolPiece.RADIUS;
        int z = context.chunkPos().getMiddleBlockZ() - FairyPoolPiece.RADIUS;
        int size = FairyPoolPiece.SIZE;

        // Fast-reject non-matching biomes or steep/wet terrain on center + 4 corners before full footprint scan.
        int probeLow = Integer.MAX_VALUE;
        int probeHigh = Integer.MIN_VALUE;
        int[] probeOffsets = {FairyPoolPiece.RADIUS, 0, size - 1};
        for (int ox : probeOffsets) {
            for (int oz : probeOffsets) {
                int py = context.chunkGenerator().getBaseHeight(x + ox, z + oz, Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(), context.randomState()) - 1;
                probeLow = Math.min(probeLow, py);
                probeHigh = Math.max(probeHigh, py);
                if (probeHigh - probeLow > 4) return Optional.empty();
                var biome = context.biomeSource().getNoiseBiome((x + ox) >> 2, py >> 2, (z + oz) >> 2,
                        context.randomState().sampler());
                if (!biome.is(BiomeTags.IS_OVERWORLD) || !context.validBiome().test(biome)) return Optional.empty();
            }
        }

        int[] heights = new int[size * size];
        // Compact per-column natural-rock bitmask for depths [y - 13 .. y - 4] (10 bits, 1.25 KB total vs 625 retained NoiseColumns).
        short[] foundationMasks = new short[heights.length];
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int dx = 0; dx < size; dx++) for (int dz = 0; dz < size; dz++) {
            int index = dx * size + dz;
            int y = context.chunkGenerator().getBaseHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState()) - 1;
            heights[index] = y;
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (high - low > 4) return Optional.empty();
            var biome = context.biomeSource().getNoiseBiome((x + dx) >> 2, y >> 2, (z + dz) >> 2,
                    context.randomState().sampler());
            if (!biome.is(BiomeTags.IS_OVERWORLD) || !context.validBiome().test(biome)) return Optional.empty();
            NoiseColumn col = context.chunkGenerator().getBaseColumn(x + dx, z + dz,
                    context.heightAccessor(), context.randomState());
            if (!natural(col.getBlock(y)) || !col.getBlock(y + 1).isAir()) return Optional.empty();
            int mask = 0;
            for (int depth = 4; depth <= 13; depth++) {
                if (natural(col.getBlock(y - depth))) mask |= (1 << (depth - 4));
            }
            foundationMasks[index] = (short) mask;
        }
        int waterY = low - 1;
        if (waterY - 8 <= context.heightAccessor().getMinBuildHeight()
                || high + 4 >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        // Inspect every foundation column across [waterY - 8 .. waterY - 3] using the compact bitmask.
        for (int i = 0; i < heights.length; i++) {
            int y = heights[i];
            int mask = foundationMasks[i] & 0xFFFF;
            for (int cy = waterY - 8; cy <= waterY - 3; cy++) {
                int depth = y - cy;
                if (depth < 4 || depth > 13 || (mask & (1 << (depth - 4))) == 0) return Optional.empty();
            }
        }
        BlockPos origin = new BlockPos(x, waterY, z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(origin.offset(FairyPoolPiece.RADIUS, 0, FairyPoolPiece.RADIUS),
                builder -> builder.addPiece(new FairyPoolPiece(origin, heights, seed))));
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.TERRACOTTA)
                || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.SNOW_BLOCK);
    }
}
