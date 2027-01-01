package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.Storage;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FeatureRateGameTests {
    private FeatureRateGameTests() {}

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void featureRatesRepeatIndependentVanillaRolls(GameTestHelper helper) {
        var level = helper.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var rates = ZSSConfig.SERVER.featureMultipliers;
        helper.assertTrue(rates.keySet().equals(java.util.Set.of("surface_jars", "underground_jars", "nether_jars",
                        "surface_bomb_flowers", "underground_bomb_flowers", "gossip_stone", "song_pillar")),
                "Small feature settings no longer match the seven registered placements");
        for (var entry : rates.entrySet()) {
            String key = entry.getKey();
            var feature = registry.getOptional(DungeonLootTables.id(key)).orElseThrow();
            var context = new PlacementContext(level, level.getChunkSource().getGenerator(), Optional.of(feature));
            var modifiers = feature.placement();
            helper.assertTrue(modifiers.get(0).type() == ZSSRegistries.FEATURE_RATE.get()
                            && modifiers.get(1).type() == PlacementModifierType.RARITY_FILTER
                            && modifiers.get(2).type() == PlacementModifierType.IN_SQUARE,
                    "Expected multiplier before vanilla chance and position rolls for " + key);
            var setting = entry.getValue();
            Number previous = setting.get();
            try {
                for (int rate : new int[]{0, 1, 3}) {
                    setting.set(rate);
                    var original = RandomSource.create(34129L);
                    var scaled = RandomSource.create(34129L);
                    for (int i = 0; i < 128; i++) {
                        var expected = IntStream.range(0, rate).boxed().flatMap(attempt ->
                                positions(modifiers.subList(1, 3), context, original)).toList();
                        var actual = positions(modifiers.subList(0, 3), context, scaled).toList();
                        helper.assertTrue(actual.equals(expected), "Incorrect position rolls for " + key + " at " + rate);
                    }
                    helper.assertTrue(original.nextLong() == scaled.nextLong(), "Unexpected random consumption for " + key);
                }
                setting.set(2.5);
                var random = RandomSource.create(35791L);
                long count = 0;
                for (int i = 0; i < 1024; i++)
                    count += modifiers.get(0).getPositions(context, random, BlockPos.ZERO).count();
                helper.assertTrue(Math.abs(count - 2560) < 80, "Unexpected 2.5x attempt count for " + key + ": " + count);
            } finally {
                setting.set(previous);
            }
        }
        helper.succeed();
    }

    private static Stream<BlockPos> positions(List<PlacementModifier> modifiers, PlacementContext context, RandomSource random) {
        Stream<BlockPos> positions = Stream.of(BlockPos.ZERO);
        for (var modifier : modifiers)
            positions = positions.flatMap(pos -> modifier.getPositions(context, random, pos));
        return positions;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void underwaterJarsKeepWaterAndLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var jars = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(DungeonLootTables.id("jars"));
        var generator = level.getChunkSource().getGenerator();
        var config = ZSSConfig.SERVER;
        boolean previousWater = config.allowJarsInWater.get();
        int previousMax = config.maxJarsPerCluster.get();
        var origin = helper.absolutePos(new BlockPos(4, 2, 4));
        try {
            for (var pos : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, 4, 3)))
                level.setBlock(pos, (pos.getY() < origin.getY() ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
            config.maxJarsPerCluster.set(1);
            config.allowJarsInWater.set(false);
            helper.assertTrue(!jars.place(level, generator, RandomSource.create(12345L), origin.above(5)),
                    "Jars generated underwater with the option off");
            config.allowJarsInWater.set(true);
            helper.assertTrue(jars.place(level, generator, RandomSource.create(12345L), origin.above(5)),
                    "A surface jar cluster failed to reach the seabed");
            int found = 0;
            for (var pos : BlockPos.betweenClosed(origin.offset(-3, 0, -3), origin.offset(3, 0, 3))) {
                if (!(level.getBlockEntity(pos) instanceof Storage jar)) continue;
                found++;
                helper.assertTrue(level.getFluidState(pos).isSource()
                                && DungeonLootTables.JAR.toString().equals(jar.saveWithoutMetadata().getString("LootTable")),
                        "Submerged jars must retain source water and deferred loot");
                jar.clearContent();
                jar.setJarContents(new ItemStack(Items.STICK));
                level.destroyBlock(pos, false);
                helper.assertTrue(level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource(),
                        "Breaking a submerged jar must leave source water");
                helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                        entity -> entity.getItem().is(Items.STICK)).size() == 1, "Expected one jar contents drop");
            }
            helper.assertTrue(found == 1, "Expected a single jar at cluster cap 1, got " + found);
        } finally {
            config.allowJarsInWater.set(previousWater);
            config.maxJarsPerCluster.set(previousMax);
        }
        helper.succeed();
    }
}
