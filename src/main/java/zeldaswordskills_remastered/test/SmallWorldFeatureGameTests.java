package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.Storage;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.data.DungeonLootTables;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmallWorldFeatureGameTests {
    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void placedFeaturesProduceSupportedLootAndFlowers(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var jars = configured.get(DungeonLootTables.id("jars"));
        var flowers = configured.get(DungeonLootTables.id("bomb_flowers"));
        BlockPos origin = helper.absolutePos(new BlockPos(4, 2, 4));
        for (var pos : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, -1, 3)))
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        var setting = ZSSConfig.SERVER.maxJarsPerCluster;
        int previous = setting.get();
        try {
            for (int limit : new int[]{1, 20}) {
                setting.set(limit);
                helper.assertTrue(jars.place(level, generator, RandomSource.create(12345L), origin), "No jar cluster");
                int count = 0;
                for (var pos : BlockPos.betweenClosed(origin.offset(-3, 0, -3), origin.offset(3, 3, 3))) {
                    if (!(level.getBlockEntity(pos) instanceof Storage storage)) continue;
                    helper.assertTrue(DungeonLootTables.JAR.toString().equals(storage.saveWithoutMetadata().getString("LootTable")),
                            "World jar has no deferred loot");
                    storage.clearContent();
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    count++;
                }
                helper.assertTrue(limit == 1 ? count == 1 : count > 4 && count <= limit,
                        "Expected a configurable cluster, got " + count + " jars at limit " + limit);
            }
        } finally {
            setting.set(previous);
        }
        helper.assertTrue(!flowers.place(level, generator, RandomSource.create(12345L), origin), "Flowers grew without lava");
        for (int dz = -3; dz <= 3; dz++) level.setBlock(origin.offset(0, -1, dz), Blocks.LAVA.defaultBlockState(), 2);
        helper.assertTrue(flowers.place(level, generator, RandomSource.create(12345L), origin), "Flowers did not grow by lava");
        helper.succeed();
    }
}
