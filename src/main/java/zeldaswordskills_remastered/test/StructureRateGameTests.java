package zeldaswordskills_remastered.test;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.config.StructureRate;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.worldgen.RoyalCastleHooks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StructureRateGameTests {
    private StructureRateGameTests() {}

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void structureRatesChangeSingleAndSharedCandidateDensity(GameTestHelper helper) {
        var level = helper.getLevel();
        var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var forest = new FixedBiomeSource(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.FOREST));
        var poolPlacement = sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, id("fairy_pools"))).placement();
        var chamberPlacement = sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, id("overworld_puzzle_chambers"))).placement();
        var pool = structure(level, StructureRate.FAIRY_POOL.id());
        var bomb = structure(level, StructureRate.BOMB_CHAMBER.id());
        var time = structure(level, StructureRate.TIME_CORRIDOR.id());
        var poolRate = ZSSConfig.SERVER.structureMultipliers.get(StructureRate.FAIRY_POOL);
        var bombRate = ZSSConfig.SERVER.structureMultipliers.get(StructureRate.BOMB_CHAMBER);
        Number oldPool = poolRate.get(), oldBomb = bombRate.get();
        double[] rates = {0.0, 0.2, 1.0, 2.5, 3.0};
        try {
            for (int i = 0; i < rates.length; i++) {
                double poolMultiplier = rates[i], bombMultiplier = rates[rates.length - 1 - i];
                poolRate.set(poolMultiplier);
                bombRate.set(bombMultiplier);
                var state = ChunkGeneratorStructureState.createForNormal(
                        level.getChunkSource().randomState(), 42137L, forest, sets.asLookup());
                var poolGrid = candidates(state, List.of(poolPlacement));
                var chamberGrid = candidates(state, List.of(chamberPlacement));
                checkRate(helper, state, pool, poolGrid, poolMultiplier);
                checkRate(helper, state, bomb, chamberGrid, bombMultiplier);
                checkRate(helper, state, time, chamberGrid, 1.0);
            }
        } finally {
            poolRate.set(oldPool);
            bombRate.set(oldBomb);
        }
        // Fire temples use a 12.5% frequency gate. Extra positions should roll independently.
        var fireRate = ZSSConfig.SERVER.structureMultipliers.get(StructureRate.FIRE_DUNGEON);
        var previous = fireRate.get();
        try {
            fireRate.set(3.0);
            var crimson = new FixedBiomeSource(level.registryAccess().registryOrThrow(Registries.BIOME)
                    .getHolderOrThrow(Biomes.CRIMSON_FOREST));
            var state = ChunkGeneratorStructureState.createForNormal(
                    level.getChunkSource().randomState(), 42137L, crimson, sets.asLookup());
            var fire = structure(level, StructureRate.FIRE_DUNGEON.id());
            var spread = (RandomSpreadStructurePlacement) sets.getOrThrow(
                    ResourceKey.create(Registries.STRUCTURE_SET, id("nether_boss_dungeons"))).placement();
            var original = candidates(state, List.of(spread));
            var boosted = candidates(state, state.getPlacementsForStructure(fire));
            helper.assertTrue(boosted.containsAll(original) && boosted.size() > 700 && boosted.size() < 1020,
                    "Expected roughly 3 × 48 × 48 × 12.5% fire temple candidates, got " + boosted.size());
            helper.assertTrue(boosted.stream().anyMatch(pos -> !original.contains(
                    spread.getPotentialStructureChunk(state.getLevelSeed(), pos.x, pos.z))),
                    "Boosted fire temples must be able to appear outside the original successful regions");
        } finally {
            fireRate.set(previous);
        }
        helper.succeed();
    }

    private static void checkRate(GameTestHelper helper, ChunkGeneratorStructureState state, Holder<Structure> structure,
                                  Set<ChunkPos> original, double multiplier) {
        var actual = candidates(state, state.getPlacementsForStructure(structure));
        double observed = (double) actual.size() / original.size();
        boolean matches = multiplier == 1 ? actual.equals(original)
                : Math.abs(observed - multiplier) <= (multiplier == 0 || multiplier == 3 ? 0 : 0.06);
        helper.assertTrue(!original.isEmpty() && matches, structure.unwrapKey().orElseThrow().location()
                + " candidate grid mismatch at " + multiplier + "x, measured " + observed + "x");
    }

    // Count distinct eligible chunks, including negative grid coordinates, without generating terrain.
    private static Set<ChunkPos> candidates(ChunkGeneratorStructureState state, List<StructurePlacement> placements) {
        Set<ChunkPos> result = new HashSet<>();
        for (var placement : placements) {
            var spread = (RandomSpreadStructurePlacement) placement;
            for (int x = -24; x < 24; x++) {
                for (int z = -24; z < 24; z++) {
                    var pos = spread.getPotentialStructureChunk(state.getLevelSeed(), x * spread.spacing(), z * spread.spacing());
                    if (spread.isStructureChunk(state, pos.x, pos.z)) result.add(pos);
                }
            }
        }
        return result;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void structureRatesFilterLocateIndividually(GameTestHelper helper) {
        var level = helper.getLevel();
        var config = ZSSConfig.SERVER;
        var castle = structure(level, "royal_castle");
        var village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(
                ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse("minecraft:village_plains")));
        List<Holder<Structure>> structures = new ArrayList<>(List.of(castle, village));
        for (var rate : StructureRate.values()) structures.add(structure(level, rate.id()));
        var all = HolderSet.direct(structures);
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(true, all).size() == all.size(),
                "Default settings must allow every structure");
        for (var rate : StructureRate.values()) {
            var setting = config.structureMultipliers.get(rate);
            Number previous = setting.get();
            try {
                setting.set(0);
                var enabled = RoyalCastleHooks.filterLocateStructures(true, all);
                helper.assertTrue(enabled.size() == all.size() - 1 && !enabled.contains(structure(level, rate.id())),
                        "Zero multiplier must hide only " + rate.id() + " from locate");
            } finally {
                setting.set(previous);
            }
        }
        boolean oldCastle = config.generateRoyalCastle.get(), oldMaster = config.generateStructures.get();
        try {
            config.generateRoyalCastle.set(false);
            var enabled = RoyalCastleHooks.filterLocateStructures(true, all);
            helper.assertTrue(enabled.size() == all.size() - 1 && !enabled.contains(castle),
                    "The castle switch must hide only the unique castle");
            config.generateRoyalCastle.set(true);
            config.generateStructures.set(false);
            enabled = RoyalCastleHooks.filterLocateStructures(true, all);
            helper.assertTrue(enabled.size() == 1 && enabled.contains(village),
                    "The master switch must hide every mod structure and keep vanilla structures");
        } finally {
            config.generateRoyalCastle.set(oldCastle);
            config.generateStructures.set(oldMaster);
        }
        helper.succeed();
    }

    private static Holder<Structure> structure(ServerLevel level, String path) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, id(path)));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, path);
    }
}
