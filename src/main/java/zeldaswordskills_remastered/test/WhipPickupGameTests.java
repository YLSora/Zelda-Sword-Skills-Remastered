package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.List;
import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WhipPickupGameTests {
    private WhipPickupGameTests() {}

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void whipRecoversOneShotKeyAfterInterruptedOrBlockedPull(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(6, 2, 10));
        BlockPos display = base.east(8);
        for (int x = 0; x < 8; x++) level.setBlockAndUpdate(base.east(x).below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(display.below(), ZSSRegistries.PUZZLE_CONTROLLER.get().defaultBlockState());
        var controller = (PuzzleControllerBlockEntity) level.getBlockEntity(display.below());
        controller.configure(List.of(new PuzzleControllerBlockEntity.Condition(
                        PuzzleControllerBlockEntity.ConditionKind.BLOCK_AIR, 0, 1, 0, 0, false)),
                List.of(new PuzzleControllerBlockEntity.Action(PuzzleControllerBlockEntity.ActionKind.DROP_KEY,
                        0, 1, 0, 0, 1, 0, true, "", Direction.NORTH)), false, true);
        controller.evaluate(level);
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "whip_key"));
        player.setPos(Vec3.atBottomCenterOf(base));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                level.getEntitiesOfClass(ItemEntity.class, new AABB(display)).size() == 1, "Missing displayed key"))
                .thenExecute(() -> {
                    ItemEntity key = level.getEntitiesOfClass(ItemEntity.class, new AABB(display)).get(0);
                    Vec3 home = key.position();
                    helper.assertTrue(key.isInvulnerable() && key.saveWithoutId(new CompoundTag()).getShort("Age") == Short.MIN_VALUE,
                            "The one-shot key must survive damage and despawn time");
                    key.playerTouch(player);
                    castAtKey(helper, player, key, ToolProjectile.Mode.HOOKSHOT, 40);
                    castAtKey(helper, player, key, ToolProjectile.Mode.BOOMERANG, 40);
                    helper.assertTrue(key.isAlive() && key.position().equals(home), "Collected key without a whip");

                    for (int i = 0; i < player.getInventory().items.size(); i++)
                        player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
                    castAtKey(helper, player, key, ToolProjectile.Mode.WHIP, 40);
                    helper.assertTrue(key.isAlive() && key.position().equals(home), "Full inventory lost the key");
                    player.getInventory().clearContent();
                    castAtKey(helper, player, key, ToolProjectile.Mode.WHIP, 9);
                    helper.assertTrue(key.isAlive() && key.position().equals(home), "Discarded whip stranded the key");

                    // Let the outgoing whip through, but block the low return path.
                    level.setBlockAndUpdate(base.east(2), Blocks.STONE.defaultBlockState());
                    castAtKey(helper, player, key, ToolProjectile.Mode.WHIP, 40);
                    helper.assertTrue(key.isAlive() && key.position().equals(home), "Key passed through a closed wall");
                    level.removeBlock(base.east(2), false);
                    castAtKey(helper, player, key, ToolProjectile.Mode.WHIP, 40);
                    helper.assertTrue(!key.isAlive() && player.getInventory().countItem(ZSSRegistries.getItem("dungeon_key")) == 1,
                            "A clear whip pull must return exactly one Dungeon Key");
                }).thenSucceed();
    }

    private static void castAtKey(GameTestHelper helper, FakePlayer player, ItemEntity key, ToolProjectile.Mode mode, int ticks) {
        var type = switch (mode) {
            case WHIP -> ZSSRegistries.WHIP;
            case HOOKSHOT -> ZSSRegistries.HOOKSHOT;
            default -> ZSSRegistries.BOOMERANG;
        };
        var tool = new ToolProjectile(type.get(), helper.getLevel(), player, mode);
        if (mode == ToolProjectile.Mode.WHIP) tool.configureWhip(1);
        if (mode == ToolProjectile.Mode.HOOKSHOT) tool.configureHook(12, false, false);
        Vec3 aim = key.getBoundingBox().getCenter().subtract(player.getEyePosition());
        float pitch = (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance()));
        tool.shootFromRotation(player, pitch, -90, 0, mode.isBoomerang() ? 1.1F : 1.5F, 0);
        boolean moved = false;
        for (int t = 0; t < ticks && !tool.isRemoved(); t++) {
            tool.tick();
            moved |= key.distanceToSqr(player) < 49;
        }
        tool.discard();
        helper.assertTrue(moved == (mode == ToolProjectile.Mode.WHIP), "Unexpected key movement with " + mode);
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void whipCollectsWholeStackWithinTwelveTicks(GameTestHelper helper) {
        verifyLootPickup(helper, ToolProjectile.Mode.WHIP, 1, new ItemStack(Items.EMERALD, 3), 4.0D, 12);
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void magicWhipCollectsWholeStackAtLongRange(GameTestHelper helper) {
        verifyLootPickup(helper, ToolProjectile.Mode.WHIP, 2, new ItemStack(Items.DIAMOND, 2), 14.0D, 40);
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void magicWhipPicksUpSmallHeartWithoutCrashing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(6, 2, 10));
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "whip_heart"));
        player.setPos(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        player.setHealth(10.0F);

        ItemEntity heart = new ItemEntity(level, base.getX() + 6.5, base.getY() + 0.25, base.getZ() + 0.5,
                new ItemStack(ZSSRegistries.getItem("small_heart"), 1));
        heart.setDefaultPickUpDelay();
        heart.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(heart);

        ToolProjectile whip = new ToolProjectile(ZSSRegistries.WHIP.get(), level, player, ToolProjectile.Mode.WHIP)
                .configureWhip(2);
        whip.setPos(heart.getX() - 0.5, heart.getY() + 0.1, heart.getZ());
        whip.shoot(1.0D, 0.0D, 0.0D, 1.5F, 0.0F);
        level.addFreshEntity(whip);

        helper.runAfterDelay(35, () -> {
            helper.assertTrue(player.getHealth() > 10.0F,
                    "Magic Whip picking up Small Heart should heal player without crashing");
            helper.assertTrue(!heart.isAlive(), "Consumed Small Heart entity should be discarded");
            helper.assertTrue(whip.isRemoved(), "Magic Whip should discard cleanly after collecting Small Heart");
            helper.succeed();
        });
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void whipPickupWhenInventoryFullDoesNotCrashOrLoseItem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(10, 2, 10));
        // Provide a real solid floor so gravity does not drop the uncollected item two blocks beneath the FakePlayer.
        for (int dx = -1; dx <= 6; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(base.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            }
        }
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "whip_full_inv"));
        player.setPos(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.COBBLESTONE, 64));
        }

        ItemEntity loot = new ItemEntity(level, base.getX() + 4.5, base.getY() + 0.25, base.getZ() + 0.5,
                new ItemStack(Items.GOLD_INGOT, 1));
        loot.setDefaultPickUpDelay();
        loot.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(loot);

        ToolProjectile whip = new ToolProjectile(ZSSRegistries.WHIP.get(), level, player, ToolProjectile.Mode.WHIP)
                .configureWhip(1);
        whip.setPos(loot.getX() - 0.5, loot.getY() + 0.1, loot.getZ());
        whip.shoot(1.0D, 0.0D, 0.0D, 1.5F, 0.0F);
        level.addFreshEntity(whip);

        helper.runAfterDelay(30, () -> {
            helper.assertTrue(whip.isRemoved(), "Whip should discard cleanly after pull completes");
            helper.assertTrue(loot.isAlive() && loot.getItem().is(Items.GOLD_INGOT),
                    "Loot item must remain alive when player inventory is full");
            helper.assertTrue(loot.distanceToSqr(player) < 2.25D,
                    "Whip should still pull loot to the player even when inventory is full");
            loot.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssWhipPickup", timeoutTicks = 120)
    public static void hookshotCollectsWholeStackWithinTwelveTicks(GameTestHelper helper) {
        verifyLootPickup(helper, ToolProjectile.Mode.HOOKSHOT, 1, new ItemStack(Items.DIAMOND, 3), 4.0D, 12);
    }

    private static void verifyLootPickup(GameTestHelper helper, ToolProjectile.Mode mode, int toolLevel,
                                         ItemStack drop, double distance, int deadline) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(6, 2, 10));
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "loot_" + mode + toolLevel));
        player.setPos(Vec3.atBottomCenterOf(base));
        ItemEntity loot = new ItemEntity(level, player.getX() + distance, player.getY() + 0.25, player.getZ(), drop.copy());
        loot.setPickUpDelay(deadline + 10);
        loot.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(loot);

        boolean hook = mode == ToolProjectile.Mode.HOOKSHOT;
        ToolProjectile tool = hook
                ? new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level, player, mode).configureHook(12.0D, false, false)
                : new ToolProjectile(ZSSRegistries.WHIP.get(), level, player, mode).configureWhip(toolLevel);
        tool.setPos(loot.getX() - 0.5, loot.getY() + 0.1, loot.getZ());
        tool.shoot(1.0D, 0.0D, 0.0D, hook ? 1.6F : 1.5F, 0.0F);
        level.addFreshEntity(tool);

        helper.runAfterDelay(deadline, () -> {
            helper.assertTrue(player.getInventory().countItem(drop.getItem()) == drop.getCount(),
                    mode + " must bypass pickup delay and collect the whole stack once within " + deadline + " ticks");
            helper.assertTrue(!loot.isAlive() && tool.isRemoved(), mode + " left the loot or projectile in the world");
            helper.succeed();
        });
    }
}
