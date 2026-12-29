package zeldaswordskills_remastered.entity.projectile;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.Storage;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CeramicJarGameTests {
    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssLoot")
    public static void magicJarUsesTheBreakersMagicAtImpact(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Jar_Magic]"));
        var data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing player magic"));
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var state = ZSSRegistries.CERAMIC_JAR.get().defaultBlockState();
        var magic = ZSSRegistries.getItem("small_magic_jar");
        long seed = 9L; // A winning seed for all four comparisons.

        data.setMagic(10, 10);
        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setLootTable(DungeonLootTables.JAR, seed);
        state.onDestroyedByPlayer(level, pos, player, true, state.getFluidState());
        ItemStack ordinary = singleDrop(helper, pos);
        helper.assertTrue(!ordinary.is(magic), "Full magic yielded a magic jar");

        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setLootTable(DungeonLootTables.JAR, seed);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        state.use(level, player, InteractionHand.MAIN_HAND, hit);
        var thrown = new ThrownJar(level, player, player.getMainHandItem());
        data.consumeMagic(1);
        thrown.onHit(hit);
        helper.assertTrue(singleDrop(helper, pos).is(magic), "Throwing used magic at pickup instead of impact");

        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setLootTable(DungeonLootTables.JAR, seed);
        level.destroyBlock(pos, false);
        helper.assertTrue(ItemStack.matches(singleDrop(helper, pos), ordinary), "Unowned break changed seeded loot");

        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setLootTable(DungeonLootTables.JAR, seed);
        state.onDestroyedByPlayer(level, pos, player, true, state.getFluidState());
        helper.assertTrue(singleDrop(helper, pos).is(magic), "Mining ignored the player's missing magic");

        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setLootTable(DungeonLootTables.JAR, seed);
        var bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
        var center = Vec3.atCenterOf(pos);
        bomb.setPos(center);
        ZSSBombExplosion.explode(level, bomb, player, center.x, center.y, center.z, 1F,
                zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions.ExplosionKind.BOMB,
                false, true, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
        helper.assertTrue(singleDrop(helper, pos).is(magic), "A bomb lost its owner's jar reward");

        level.setBlockAndUpdate(pos, state);
        ((Storage) level.getBlockEntity(pos)).setJarContents(new ItemStack(ZSSRegistries.MASTER_ORE.get()));
        state.onDestroyedByPlayer(level, pos, player, true, state.getFluidState());
        helper.assertTrue(singleDrop(helper, pos).is(ZSSRegistries.MASTER_ORE.get()), "Stored contents were replaced");
        helper.succeed();
    }

    private static ItemStack singleDrop(GameTestHelper helper, BlockPos pos) {
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
        helper.assertTrue(drops.size() == 1, "Expected exactly one jar drop, got " + drops.size());
        var drop = drops.get(0);
        drop.discard();
        return drop.getItem();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssLoot")
    public static void pickedUpJarDropsSeededLootOnceAtImpact(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Jar_Test]"));
        player.getAbilities().instabuild = false;
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        player.setPos(Vec3.atBottomCenterOf(pos.north()));
        player.setYRot(0);
        player.setXRot(0);
        BlockPos wall = pos.south(2).above();
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var jar = ZSSRegistries.CERAMIC_JAR.get();
        level.setBlockAndUpdate(pos, jar.defaultBlockState());
        var storage = (Storage) level.getBlockEntity(pos);
        storage.setLootTable(DungeonLootTables.JAR, 12345L);
        var pending = storage.saveWithoutMetadata();
        ItemStack expected = storage.getItem(0).copy();
        storage.load(pending);

        jar.use(jar.defaultBlockState(), level, pos, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(level.isEmptyBlock(pos) && held.is(ZSSRegistries.CERAMIC_JAR_ITEM.get())
                && pending.equals(held.getTagElement("BlockEntityTag")), "Picking up the jar changed its pending loot");
        held.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(held.isEmpty(), "Throwing a jar did not consume it");
        helper.startSequence().thenWaitUntil(() -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1, 2, 2));
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(expected, drops.get(0).getItem())
                    && drops.get(0).getZ() > wall.getZ() - 1 && drops.get(0).getZ() < wall.getZ(),
                    "Jar did not release its original loot exactly once on the near side of the wall");
            drops.get(0).discard();
        }).thenSucceed();
    }
}
