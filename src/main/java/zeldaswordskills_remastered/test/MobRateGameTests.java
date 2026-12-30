package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.entity.CreatureSpawnRules;
import zeldaswordskills_remastered.entity.ZssNaturalSpawner;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.HashMap;
import java.util.List;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MobRateGameTests {
    private MobRateGameTests() {}

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void mobRatesScaleAttemptsAndPreserveRareWeights(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(BlockPos.ZERO);
        // At Y=0 only Darknuts and Skulltulas are eligible, with weights 1, 1, 8 and 1.
        var cave = new BlockPos(origin.getX(), 0, origin.getZ());
        var config = ZSSConfig.SERVER;
        var rates = config.mobMultipliers;
        var oldRates = new HashMap<String, Number>();
        rates.forEach((id, setting) -> oldRates.put(id, setting.get()));
        int oldGrace = config.darknutGraceDays.get();
        try {
            config.darknutGraceDays.set(0);
            rates.values().forEach(setting -> setting.set(1.0));
            var random = RandomSource.create(37189L);
            var original = RandomSource.create(37189L);
            for (int i = 0; i < 100; i++) {
                var groups = ZssNaturalSpawner.selectGroups(level, cave, random);
                int roll = original.nextInt(11);
                var expected = roll == 0 ? ZSSRegistries.DARKNUT : roll == 1 ? ZSSRegistries.DARKNUT_MIGHTY
                        : roll == 10 ? ZSSRegistries.SKULLTULA_GOLD : ZSSRegistries.SKULLTULA;
                helper.assertTrue(groups.size() == 1 && groups.get(0).type() == expected,
                        "Default rates changed the original spawn sequence");
            }
            for (double rate : new double[]{0.0, 0.2, 2.5, 3.0}) {
                rates.values().forEach(setting -> setting.set(rate));
                int groups = 0;
                for (int i = 0; i < 1000; i++) groups += ZssNaturalSpawner.selectGroups(level, cave, random).size();
                helper.assertTrue(Math.abs(groups - rate * 1000) <= (rate % 1 == 0 ? 0 : 60),
                        "Unexpected group count at " + rate + "x: " + groups);
            }
            rates.get("darknut").set(0.2);
            rates.get("darknut_mighty").set(0);
            rates.get("skulltula").set(1.0);
            rates.get("skulltula_gold").set(3.0);
            var counts = new HashMap<String, Integer>();
            for (int i = 0; i < 11000; i++) {
                for (var group : ZssNaturalSpawner.selectGroups(level, cave, random))
                    counts.merge(group.type().getId().getPath(), 1, Integer::sum);
            }
            helper.assertTrue(!counts.containsKey("darknut_mighty")
                            && Math.abs(counts.getOrDefault("darknut", 0) - 200) < 70
                            && Math.abs(counts.getOrDefault("skulltula_gold", 0) - 3000) < 250
                            && Math.abs(counts.getOrDefault("skulltula", 0) - 8000) < 250,
                    "Independent multipliers altered another species or rounded away a rare monster: " + counts);
        } finally {
            oldRates.forEach((id, value) -> rates.get(id).set(value));
            config.darknutGraceDays.set(oldGrace);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssConfigQuest")
    public static void gracePeriodsAndFairyRatesOnlyAffectNaturalSpawns(GameTestHelper helper) {
        var level = helper.getLevel();
        var config = ZSSConfig.SERVER;
        int oldDarknut = config.darknutGraceDays.get(), oldWizzrobe = config.wizzrobeGraceDays.get();
        var fairy = config.mobMultipliers.get("fairy");
        Number oldFairy = fairy.get();
        boolean oldMonsterSwitch = config.naturalMonsterSpawning.get();
        var spawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean oldRule = spawning.get();
        // A flat GameTest world can place the template below the surface habitat cutoff.
        var floor = helper.absolutePos(new BlockPos(1, 0, 1)).atY(CreatureSpawnRules.DEEP_CAVE_MAX_Y + 2);
        var previousFloor = level.getBlockState(floor);
        try {
            config.darknutGraceDays.set(1);
            config.wizzrobeGraceDays.set(3);
            for (var type : List.of(ZSSRegistries.DARKNUT, ZSSRegistries.DARKNUT_MIGHTY,
                    ZSSRegistries.WIZZROBE, ZSSRegistries.WIZZROBE_ICE, ZSSRegistries.WIZZROBE_LIGHTNING,
                    ZSSRegistries.WIZZROBE_WIND)) {
                int cutoff = type == ZSSRegistries.DARKNUT || type == ZSSRegistries.DARKNUT_MIGHTY ? 24000 : 72000;
                helper.assertTrue(CreatureSpawnRules.naturalRateTenths(type.get(), cutoff - 1) == 0
                                && CreatureSpawnRules.naturalRateTenths(type.get(), cutoff) == 10,
                        "Wrong grace period for " + type.getId());
            }
            config.naturalMonsterSpawning.set(false);
            spawning.set(true, level.getServer());
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            var pos = floor.above();
            for (double rate : new double[]{0.2, 1.0, 2.5, 3.0}) {
                fairy.set(rate);
                helper.assertTrue(SpawnPlacements.checkSpawnRules(ZSSRegistries.FAIRY.get(), level,
                                MobSpawnType.NATURAL, pos, draw((rate - 0.05) / 5000))
                                && !SpawnPlacements.checkSpawnRules(ZSSRegistries.FAIRY.get(), level,
                                MobSpawnType.NATURAL, pos, draw((rate + 0.05) / 5000)),
                        "Wrong wild fairy probability at " + rate + "x in " + level.getBiome(pos) + " at " + pos);
            }
            fairy.set(0);
            helper.assertTrue(!SpawnPlacements.checkSpawnRules(ZSSRegistries.FAIRY.get(), level,
                    MobSpawnType.NATURAL, pos, draw(0)), "Disabled wild fairy passed a natural spawn check");
            for (var reason : List.of(MobSpawnType.COMMAND, MobSpawnType.SPAWN_EGG, MobSpawnType.SPAWNER)) {
                helper.assertTrue(SpawnPlacements.checkSpawnRules(ZSSRegistries.FAIRY.get(), level, reason, pos, draw(0))
                                && SpawnPlacements.checkSpawnRules(ZSSRegistries.DARKNUT.get(), level, reason, pos, draw(0)),
                        "Natural spawn settings prevented " + reason);
            }
        } finally {
            level.setBlockAndUpdate(floor, previousFloor);
            config.darknutGraceDays.set(oldDarknut);
            config.wizzrobeGraceDays.set(oldWizzrobe);
            config.naturalMonsterSpawning.set(oldMonsterSwitch);
            fairy.set(oldFairy);
            spawning.set(oldRule, level.getServer());
        }
        helper.succeed();
    }

    // Exercise both sides of the rare fairy probability boundary without thousands of placement events.
    private static RandomSource draw(double fraction) {
        return new LegacyRandomSource(0L) {
            @Override public int nextInt(int bound) {
                return (int) (fraction * bound);
            }
        };
    }
}
