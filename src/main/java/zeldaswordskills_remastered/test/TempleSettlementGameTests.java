package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.SacredFlameBlock;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.DungeonCore;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.SacredFlame;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.data.DungeonStructureDataProvider;
import zeldaswordskills_remastered.entity.LegacyCreatureDrops;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.world.ZSSWorldData;
import zeldaswordskills_remastered.worldgen.DungeonArena;
import zeldaswordskills_remastered.worldgen.DungeonController;
import zeldaswordskills_remastered.worldgen.DungeonType;

import java.util.List;
import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TempleSettlementGameTests {
    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssTempleSettlement")
    public static void peacefulRestartAndBossRewards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Difficulty previous = level.getDifficulty();
        var rule = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean previousDrops = rule.get();
        try {
            for (boolean drops : new boolean[]{false, true}) {
                rule.set(drops, level.getServer());
                verifyBattles(helper, drops);
            }
        } finally {
            rule.set(previousDrops, level.getServer());
            level.getServer().setDifficulty(previous, true);
        }
        helper.succeed();
    }

    private static void verifyBattles(GameTestHelper helper, boolean drops) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 1, 2));
        AABB area = new AABB(origin, origin.offset(46, 28, 46));
        var inside = player(level, "TempleInside");
        var outside = player(level, "TempleOutside");
        var spectator = player(level, "TempleObserver");
        spectator.setGameMode(GameType.SPECTATOR);
        try {
            for (DungeonType type : DungeonType.values()) {
                helper.assertTrue(!ZSSCapabilities.get(inside).orElseThrow(IllegalStateException::new).hasCompletedDungeon(type.id()),
                        "Unexpected prior completion for " + type + " with doMobLoot=" + drops);
                level.getServer().setDifficulty(Difficulty.NORMAL, true);
                var template = level.getStructureManager().get(DungeonStructureDataProvider.templateId(type, 0)).orElseThrow();
                template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
                BlockPos pos = origin.offset(1 + DungeonStructureDataProvider.roomSize(0) / 2, 0,
                        1 + DungeonStructureDataProvider.roomSize(0) / 2);
                DungeonCore core = (DungeonCore) level.getBlockEntity(pos);
                var instance = DungeonController.instanceId(level, pos);
                ZSSWorldData.get(level).setDungeonState(instance, false, 0L);
                inside.setPos(Vec3.atCenterOf(pos.above(5)));
                spectator.setPos(inside.position());
                outside.setPos(DungeonArena.interior(core).maxX + 2, inside.getY(), inside.getZ());
                var first = DungeonController.spawnBoss(level, core).orElseThrow();
                var ids = core.bossUuids();
                level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
                first.checkDespawn();
                DungeonController.tick(level, core);
                var idle = core.saveWithoutMetadata();
                DungeonController.tick(level, core);
                helper.assertTrue(ids.stream().noneMatch(id -> level.getEntity(id) != null)
                        && !core.completed() && !core.battleCancelling() && core.bossUuids().isEmpty()
                        && core.saveWithoutMetadata().equals(idle) && DungeonController.spawnBoss(level, core).isEmpty(),
                        "Peaceful cancellation was incomplete or unstable in " + type);
                level.getServer().setDifficulty(Difficulty.NORMAL, true);
                DungeonController.spawnBoss(level, core).orElseThrow();
                helper.assertTrue(core.bossUuids().size() == ids.size(), "Restart lost bosses in " + type);
                // On soul sand a player's feet sit 1/8 block below the normal floor surface.
                if (type == DungeonType.DESERT) inside.setPos(pos.getX() + 3.5, pos.getY() + .875, pos.getZ() + .5);
                BlockPos flame = switch (type) {
                    case EARTH -> pos.offset(-1, 2, 0);
                    case FIRE -> pos.above(2);
                    case END -> pos.above(3);
                    default -> null;
                };
                if (flame != null) checkFlame(helper, inside, flame, false);
                core.bossUuids().stream().map(level::getEntity).forEach(entity ->
                        entity.hurt(level.damageSources().genericKill(), Float.MAX_VALUE));
                for (UUID id : core.desertReinforcements()) level.getEntity(id).hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                core.waterReinforcement().ifPresent(id -> level.getEntity(id).hurt(level.damageSources().genericKill(), Float.MAX_VALUE));
                DungeonController.tick(level, core);
                DungeonController.tick(level, core);
                var dropsHere = level.getEntitiesOfClass(ItemEntity.class, area);
                helper.assertTrue(core.completed() && ZSSWorldData.get(level).dungeons().get(instance).completed()
                        && core.bossUuids().isEmpty() && DungeonController.spawnBoss(level, core).isEmpty()
                        && dropsHere.stream().filter(item -> ItemStack.isSameItemSameTags(item.getItem(),
                        LegacyCreatureDrops.bonusHeartOrb())).count() == 1,
                        "Expected one settlement in " + type + " with doMobLoot=" + drops);
                if (type == DungeonType.END) helper.assertTrue(dropsHere.stream()
                                .filter(item -> item.getItem().is(Items.ENDER_PEARL)).mapToInt(item -> item.getItem().getCount()).sum() == 1,
                        "Grand Wizzrobe loot table missing or doubled with doMobLoot=" + drops);
                if (flame != null) checkFlame(helper, inside, flame, true);
                for (FakePlayer player : List.of(inside, outside, spectator))
                    helper.assertTrue(ZSSCapabilities.get(player).orElseThrow(IllegalStateException::new)
                                    .hasCompletedDungeon(type.id()) == (player == inside),
                            "Wrong temple credit for " + player.getName().getString() + " at " + type);
                level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof FakePlayer)).forEach(Entity::discard);
            }
        } finally {
            inside.discard();
            outside.discard();
            spectator.discard();
        }
    }

    private static void checkFlame(GameTestHelper h, FakePlayer player, BlockPos pos, boolean cleared) {
        var level = h.getLevel();
        var sword = new ItemStack(ZSSRegistries.GOLDEN_SWORD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        var state = level.getBlockState(pos);
        h.assertTrue(sword.getOrCreateTag().contains("sacred_flames") == cleared
                        && state.getValue(SacredFlameBlock.EXTINGUISHED) == cleared,
                "Sacred flame did not respect the local temple victory at " + pos);
        var flame = (SacredFlame) level.getBlockEntity(pos);
        h.assertTrue(flame != null && flame.resetAt() == (cleared ? level.getGameTime() + 24000L : 0L),
                "Wrong sacred flame reset deadline");
        if (cleared) {
            flame.extinguish(level.getGameTime());
            state.getTicker(level, ZSSRegistries.SACRED_FLAME_BLOCK_ENTITY.get()).tick(level, pos, state, flame);
            h.assertTrue(!level.getBlockState(pos).getValue(SacredFlameBlock.EXTINGUISHED) && flame.resetAt() == 0,
                    "Sacred flame did not reignite");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static FakePlayer player(ServerLevel level, String name) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), name));
        level.addFreshEntity(player);
        return player;
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssCasterIntervals")
    public static void wizzrobesActuallyFireAtTheirOwnCadence(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 10, 4)));
        var target = EntityType.PIG.create(level);
        target.setPos(origin.add(12, 0, 0));
        var area = AABB.ofSize(origin, 8, 8, 8);
        for (var kind : List.of(ZSSRegistries.WIZZROBE_GRAND, ZSSRegistries.WIZZROBE)) {
            var caster = (Mob) kind.get().create(level);
            caster.setPos(origin);
            caster.setTarget(target);
            var goal = caster.goalSelector.getAvailableGoals().stream().map(wrapped -> wrapped.getGoal())
                    .filter(RangedAttackGoal.class::isInstance).findFirst().orElseThrow();
            helper.assertTrue(goal.canUse(), "No caster target");
            // At 12 blocks the Grand uses 20 + (40-20)*12/24, the ordinary uses 40 + (60-40)*12/16.
            int interval = kind == ZSSRegistries.WIZZROBE_GRAND ? 30 : 55;
            for (int i = 0; i < interval; i++) goal.tick();
            helper.assertTrue(level.getEntitiesOfClass(ToolProjectile.class, area).isEmpty(), "Early spell from " + kind.getId());
            goal.tick();
            var spells = level.getEntitiesOfClass(ToolProjectile.class, area);
            helper.assertTrue(spells.size() == 1, "Wrong first spell interval for " + kind.getId());
            spells.forEach(Entity::discard);
        }
        helper.succeed();
    }
}
