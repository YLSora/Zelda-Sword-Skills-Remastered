package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.BombFlowerBlock;
import zeldaswordskills_remastered.block.LockedChestBlock;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.entity.projectile.ThrownBomb;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.item.ZeldaCombatItems;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlaytestFixesGameTests {
    private PlaytestFixesGameTests() {}

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPlaytestFixes")
    public static void lockedChestConsumesSmallKeyFromEitherHandAndSupportsSneak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Key_Fix]"));
        player.getAbilities().instabuild = false;

        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        LockedChestBlock chest = ZSSRegistries.CHEST_LOCKED.get();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);

        // 1. Main-hand single small_key unlocks chest, becomes empty, and makes chest breakable
        level.setBlockAndUpdate(pos, chest.defaultBlockState());
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F,
                "Locked chest must remain unmineable before unlocking");
        ItemStack singleMain = new ItemStack(ZSSRegistries.getItem("small_key"), 1);
        helper.assertTrue(singleMain.doesSneakBypassUse(level, pos, player),
                "small_key must bypass sneak on LockedChestBlock");
        player.setItemInHand(InteractionHand.MAIN_HAND, singleMain);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        chest.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED),
                "Main-hand small_key failed to unlock LockedChestBlock");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Single main-hand small_key was not consumed to empty");
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) > 0.0F,
                "Unlocked chest should become breakable in survival");

        // 2. Off-hand small_key unlocks chest when Minecraft dispatches MAIN_HAND first
        level.setBlockAndUpdate(pos, chest.defaultBlockState());
        ItemStack offhandKey = new ItemStack(ZSSRegistries.getItem("small_key"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, offhandKey);
        chest.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED),
                "Off-hand small_key failed to unlock LockedChestBlock via MAIN_HAND dispatch");
        helper.assertTrue(offhandKey.getCount() == 1,
                "Off-hand small_key did not decrement from 2 to 1, got " + offhandKey.getCount());

        helper.succeed();
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssPlaytestFixes", timeoutTicks = 120)
    public static void bombBlastsCrackedSecretWallToAirWhileUnbreakableSurvives(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Bomb_Fix]"));
        BlockState unbreakable = ZSSRegistries.SECRET_STONE_STONE_BRICKS.get().defaultBlockState()
                .setValue(MechanismBlocks.SecretStone.UNBREAKABLE, true);
        BlockState cracked = ZSSRegistries.SECRET_STONE_STONE_BRICKS.get().defaultBlockState()
                .setValue(MechanismBlocks.SecretStone.UNBREAKABLE, false);

        // Build a 5x5 unbreakable wall frame at z=6 with a 3x3 cracked blastable center panel
        for (int dx = 2; dx <= 6; dx++) {
            for (int dy = 2; dy <= 6; dy++) {
                boolean inner = dx >= 3 && dx <= 5 && dy >= 3 && dy <= 5;
                helper.setBlock(new BlockPos(dx, dy, 6), inner ? cracked : unbreakable);
            }
        }
        // Solid floor so bomb stays cleanly in front of the wall
        for (int dx = 2; dx <= 6; dx++) {
            for (int dz = 3; dz <= 8; dz++) {
                helper.setBlock(new BlockPos(dx, 1, dz), unbreakable);
            }
        }

        BlockPos bombPos = helper.absolutePos(new BlockPos(4, 3, 5));
        ThrownBomb bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
        bomb.setNoGravity(true);
        bomb.setPos(bombPos.getX() + 0.5, bombPos.getY() + 0.5, bombPos.getZ() + 0.5);
        level.addFreshEntity(bomb);

        // Also test a Water Bomb completely submerged in water breaking a cracked SecretStone wall
        for (int dx = 12; dx <= 16; dx++) {
            for (int dy = 2; dy <= 6; dy++) {
                for (int dz = 4; dz <= 8; dz++) {
                    helper.setBlock(new BlockPos(dx, dy, dz), dz == 6 && dx >= 13 && dx <= 15 && dy >= 3 && dy <= 5
                            ? cracked : (dz == 6 ? unbreakable : Blocks.WATER.defaultBlockState()));
                }
            }
        }
        BlockPos waterBombPos = helper.absolutePos(new BlockPos(14, 4, 5));
        ThrownBomb waterBomb = new ThrownBomb(level, player, ThrownBomb.BombKind.WATER);
        waterBomb.setNoGravity(true);
        waterBomb.setPos(waterBombPos.getX() + 0.5, waterBombPos.getY() + 0.5, waterBombPos.getZ() + 0.5);
        level.addFreshEntity(waterBomb);

        helper.runAfterDelay(46, () -> {
            int breachedAir = 0;
            for (int dx = 2; dx <= 6; dx++) {
                for (int dy = 2; dy <= 6; dy++) {
                    BlockState state = level.getBlockState(helper.absolutePos(new BlockPos(dx, dy, 6)));
                    boolean inner = dx >= 3 && dx <= 5 && dy >= 3 && dy <= 5;
                    if (inner) {
                        if (state.isAir()) breachedAir++;
                    } else {
                        helper.assertTrue(state.is(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get())
                                        && state.getValue(MechanismBlocks.SecretStone.UNBREAKABLE),
                                "Unbreakable SecretStone frame was damaged at " + dx + "," + dy);
                    }
                }
            }
            helper.assertTrue(breachedAir >= 7,
                    "Expected single standard bomb to blast open >= 7 of 9 cracked stone bricks to air, got " + breachedAir);
            helper.assertTrue(level.getBlockState(helper.absolutePos(new BlockPos(4, 3, 6))).isAir()
                            && level.getBlockState(helper.absolutePos(new BlockPos(4, 4, 6))).isAir(),
                    "Center 1x2 walkable doorway was not cleared to air by standard bomb");

            BlockState underwaterCenter = level.getBlockState(helper.absolutePos(new BlockPos(14, 4, 6)));
            helper.assertTrue(underwaterCenter.isAir() || underwaterCenter.is(Blocks.WATER),
                    "Water Bomb underwater failed to shatter cracked SecretStone: " + underwaterCenter);
            helper.succeed();
        });
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPlaytestFixes")
    public static void bombArrowTogglesExposedCrystalsOncePerImpact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Bomb_Arrow]"));
        BlockPos crystal = helper.absolutePos(new BlockPos(4, 4, 5));
        BlockPos wall = crystal.east().south();
        BlockState off = ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState();
        BlockState on = off.setValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE, true);
        level.setBlockAndUpdate(crystal, off);
        level.setBlockAndUpdate(wall, Blocks.BEDROCK.defaultBlockState());
        level.setBlockAndUpdate(wall.south(), off);

        // Exercise Forge's impact event and the arrow's own onHit in the same tick.
        for (BlockState expected : new BlockState[]{on, off}) {
            shootAt(new ZeldaArrow(ZSSRegistries.ARROW_BOMB.get(), level, player, ZeldaCombatItems.ArrowKind.BOMB), crystal);
            helper.assertTrue(level.getBlockState(crystal) == expected, "Each direct bomb arrow must toggle once");
        }
        shootAt(new ZeldaArrow(ZSSRegistries.ARROW_BOMB.get(), level, player, ZeldaCombatItems.ArrowKind.BOMB), wall);
        helper.assertTrue(level.getBlockState(crystal) == on && level.getBlockState(wall.south()) == off,
                "A nearby bomb arrow must reach only the exposed crystal");
        shootAt(new Arrow(level, player), crystal);
        helper.assertTrue(level.getBlockState(crystal) == off, "A regular arrow must still toggle a crystal");
        Arrow tagged = new Arrow(level, player);
        tagged.getPersistentData().putString("zss_arrow", "bomb");
        shootAt(tagged, crystal);
        helper.assertTrue(level.getBlockState(crystal) == on, "A tagged arrow must also toggle only once");
        helper.succeed();
    }

    private static void shootAt(AbstractArrow arrow, BlockPos target) {
        arrow.setPos(Vec3.atCenterOf(target.north(2)));
        arrow.setDeltaMovement(0, 0, 3);
        arrow.tick();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPlaytestFixes")
    public static void inscriptionTeachesSongFromEitherHandAndSupportsSneak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(pos, ZSSRegistries.INSCRIPTION.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof StageNineBlockEntities.Inscription inscription) {
            inscription.setSong(new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Editor]")), ZSSContentIds.LULLABY);
        }

        ItemStack ocarina = new ItemStack(ZSSRegistries.OCARINA_OF_TIME.get());
        ItemStack mudora = new ItemStack(ZSSRegistries.getItem("book_of_mudora"));
        FakePlayer mainPlayer = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Ocarina_Main]"));
        helper.assertTrue(ocarina.doesSneakBypassUse(level, pos, mainPlayer),
                "InstrumentItem must bypass sneak on InscriptionBlock");
        helper.assertTrue(mudora.doesSneakBypassUse(level, pos, mainPlayer),
                "book_of_mudora must bypass sneak on InscriptionBlock");

        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        mainPlayer.setItemInHand(InteractionHand.MAIN_HAND, ocarina);
        ZSSRegistries.INSCRIPTION.get().use(level.getBlockState(pos), level, pos, mainPlayer, InteractionHand.MAIN_HAND, hit);
        boolean mainLearned = ZSSCapabilities.get(mainPlayer).map(d -> d.songs().contains(ZSSContentIds.LULLABY)).orElse(false);
        helper.assertTrue(mainLearned, "Main-hand instrument failed to learn song from InscriptionBlock");

        FakePlayer offPlayer = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[Ocarina_Off]"));
        offPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        offPlayer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZSSRegistries.FAIRY_OCARINA.get()));
        ZSSRegistries.INSCRIPTION.get().use(level.getBlockState(pos), level, pos, offPlayer, InteractionHand.MAIN_HAND, hit);
        boolean offLearned = ZSSCapabilities.get(offPlayer).map(d -> d.songs().contains(ZSSContentIds.LULLABY)).orElse(false);
        helper.assertTrue(offLearned, "Off-hand instrument failed to learn song from InscriptionBlock via MAIN_HAND dispatch");

        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPlaytestFixes")
    public static void timeAndRoyalBlockEtherealPropertiesAreTranslucentSafe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (MechanismBlocks.TimeBlock block : new MechanismBlocks.TimeBlock[]{
                ZSSRegistries.TIME_BLOCK.get(), ZSSRegistries.ROYAL_BLOCK.get()}) {
            BlockState ethereal = block.defaultBlockState().setValue(MechanismBlocks.TimeBlock.ETHEREAL, true);
            BlockState solid = block.defaultBlockState().setValue(MechanismBlocks.TimeBlock.ETHEREAL, false);
            level.setBlockAndUpdate(pos, ethereal);
            helper.assertTrue(ethereal.getShadeBrightness(level, pos) == 1.0F,
                    block + " ethereal shade brightness must be 1.0F");
            helper.assertTrue(ethereal.propagatesSkylightDown(level, pos),
                    block + " ethereal must propagate skylight");
            helper.assertTrue(ethereal.skipRendering(ethereal, Direction.NORTH),
                    block + " adjacent ethereal blocks must cull shared faces");
            helper.assertTrue(!ethereal.skipRendering(solid, Direction.NORTH),
                    block + " ethereal must not cull face against solid block");
            helper.assertTrue(ethereal.getVisualShape(level, pos, net.minecraft.world.phys.shapes.CollisionContext.empty()) == Shapes.empty(),
                    block + " ethereal visual shape must be empty");
            helper.assertTrue(!ethereal.isViewBlocking(level, pos),
                    block + " ethereal must not block player view");
        }
        helper.succeed();
    }
}
