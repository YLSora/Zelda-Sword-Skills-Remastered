package zeldaswordskills_remastered.test;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.BombFlowerBlock;
import zeldaswordskills_remastered.block.DungeonIronDoorBlock;
import zeldaswordskills_remastered.block.LockedChestBlock;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.block.ReturnCircleBlock;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.entity.projectile.ZSSBombExplosion;
import zeldaswordskills_remastered.entity.projectile.ThrownBomb;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.song.SongCatalog;
import zeldaswordskills_remastered.song.SongDefinition;
import zeldaswordskills_remastered.song.SongService;
import zeldaswordskills_remastered.worldgen.BombChamberBuilder;
import zeldaswordskills_remastered.worldgen.MagmaVaultBuilder;
import zeldaswordskills_remastered.worldgen.NetherPuzzleChambers;
import zeldaswordskills_remastered.worldgen.OverworldPuzzleChambers;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas;
import zeldaswordskills_remastered.worldgen.PuzzleChamberPiece;
import zeldaswordskills_remastered.worldgen.PuzzleChamberStructure;
import zeldaswordskills_remastered.worldgen.PuzzleChamberTheme;
import zeldaswordskills_remastered.worldgen.RoyalCastleHooks;
import zeldaswordskills_remastered.worldgen.RoyalCastleSite;
import zeldaswordskills_remastered.worldgen.RoyalCrestCrypt;
import zeldaswordskills_remastered.worldgen.SecretRoomBounds;
import zeldaswordskills_remastered.worldgen.StrengthTrialBuilder;
import zeldaswordskills_remastered.worldgen.TimeCorridorBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PuzzleChamberGameTests {
    private PuzzleChamberGameTests() {}

    @BeforeBatch(batch = "zssPuzzleChambers")
    public static void useInMemoryConfig(ServerLevel level) {
        CommentedConfig config = CommentedConfig.inMemory();
        ZSSConfig.SERVER_SPEC.correct(config);
        ZSSConfig.SERVER_SPEC.setConfig(config);
    }

    @AfterBatch(batch = "zssPuzzleChambers")
    public static void restoreServerConfig(ServerLevel level) {
        ModConfig config = ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER).stream()
                .filter(candidate -> candidate.getSpec() == ZSSConfig.SERVER_SPEC)
                .findFirst().orElseThrow();
        ZSSConfig.SERVER_SPEC.setConfig(config.getConfigData());
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void structureRegistrationConfigTogglesAndPieceSerialization(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var structureSets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);

        helper.assertTrue(structureSets.containsKey(id("overworld_puzzle_chambers")),
                "Missing overworld_puzzle_chambers structure set");
        helper.assertTrue(structureSets.containsKey(id("nether_puzzle_chambers")),
                "Missing nether_puzzle_chambers structure set");

        var holders = java.util.Arrays.stream(PuzzleChamberTheme.values())
                .map(theme -> structures.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, theme.structureId())))
                .toList();
        HolderSet<net.minecraft.world.level.levelgen.structure.Structure> allFive = HolderSet.direct(holders);

        ZSSConfig.SERVER.generateStructures.set(true);
        ZSSConfig.SERVER.generateOverworldPuzzleChambers.set(true);
        ZSSConfig.SERVER.generateNetherPuzzleChambers.set(true);
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(true, allFive).size() == 5,
                "All 5 puzzle chambers should be locatable when enabled");
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(false, allFive).size() == 0,
                "Disabling world structures must block locating all puzzle chambers");

        ZSSConfig.SERVER.generateOverworldPuzzleChambers.set(false);
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(true, allFive).size() == 2,
                "Disabling Overworld puzzle chambers must leave only the 2 Nether chambers locatable");

        ZSSConfig.SERVER.generateOverworldPuzzleChambers.set(true);
        ZSSConfig.SERVER.generateNetherPuzzleChambers.set(false);
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(true, allFive).size() == 3,
                "Disabling Nether puzzle chambers must leave only the 3 Overworld chambers locatable");

        ZSSConfig.SERVER.generateNetherPuzzleChambers.set(true);
        ZSSConfig.SERVER.generateStructures.set(false);
        helper.assertTrue(RoyalCastleHooks.filterLocateStructures(true, allFive).size() == 0,
                "Disabling master generateStructures must block locating all puzzle chambers");

        var ctx = StructurePieceSerializationContext.fromLevel(level);
        for (PuzzleChamberTheme theme : PuzzleChamberTheme.values()) {
            int surfRelY = theme.isNether() ? 2 : theme.height() + theme.surfaceDepth();
            for (int v = 0; v < theme.variantCount(); v++) {
                Rotation rot = Rotation.values()[v % 4];
                PuzzleChamberPiece original = new PuzzleChamberPiece(theme, v, v % 3,
                        new BlockPos(100, 12, 200), rot, surfRelY, 4242L + v);
                CompoundTag tag = original.createTag(ctx);
                PuzzleChamberPiece reloaded = new PuzzleChamberPiece(ctx, tag);
                helper.assertTrue(reloaded.theme() == theme && reloaded.variant() == v
                                && reloaded.rotation() == rot && reloaded.origin().equals(original.origin())
                                && reloaded.getBoundingBox().equals(original.getBoundingBox()),
                        "PuzzleChamberPiece NBT round-trip failed for " + theme + " v" + v);
            }
        }
        var time = PuzzleChamberTheme.TIME_CORRIDOR;
        BlockPos origin = new BlockPos(16, -8, 0);
        for (Rotation turn : Rotation.values()) {
            for (int variant : new int[]{0, 1}) {
                var piece = new PuzzleChamberPiece(time, variant, 0, origin, turn, 43, 42L);
                var saved = new PuzzleChamberPiece(ctx, piece.createTag(ctx));
                var c = new PuzzleChamberCanvas(level, saved.getBoundingBox(), origin, time.width(), time.depth(), turn, 42L);
                int col = variant == 0 ? 25 : 5;
                helper.assertTrue(saved.containsInterior(c.toWorld(col, 8, -5))
                                && saved.containsInterior(c.toWorld(col + 4, 11, -7))
                                && saved.containsInterior(c.toWorld(col - 4, 6, -7))
                                && !saved.containsInterior(c.toWorld(30 - col, 8, -5))
                                && !saved.containsInterior(c.toWorld(col, 12, -5)),
                        "Incorrect B3 outer room bounds after reload: " + turn + " variant " + variant);
                int edge = variant == 0 ? -10 : 40;
                helper.assertTrue(saved.containsInterior(c.toWorld(edge, 0, 19))
                                && saved.containsInterior(c.toWorld(edge, 11, 29))
                                && !saved.containsInterior(c.toWorld(edge, 3, 18))
                                && !saved.containsInterior(c.toWorld(edge, 12, 24))
                                && !saved.containsInterior(c.toWorld(30 - edge, 3, 24)),
                        "Incorrect B3 gold pump bounds after reload: " + turn + " variant " + variant);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void geodeInNeighborCannotOverwriteTimeCorridor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        var geode = registries.registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(CaveFeatures.AMETHYST_GEODE);
        var theme = PuzzleChamberTheme.TIME_CORRIDOR;
        var structure = registries.registryOrThrow(Registries.STRUCTURE).get(theme.structureId());
        var piece = new PuzzleChamberPiece(theme, 0, 0, new BlockPos(16, -8, 0), Rotation.NONE,
                theme.height() + theme.surfaceDepth(), 42L);
        // Use identical stone in both runs. The geode starts in chunk 0, the entire room in chunk 1.
        BlockPos origin = new BlockPos(15, 0, 7);
        for (boolean protectedRoom : new boolean[]{false, true}) {
            List<ChunkAccess> chunks = new ArrayList<>();
            for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) {
                ChunkPos pos = new ChunkPos(x, z);
                var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, registries.registryOrThrow(Registries.BIOME), null);
                chunk.setStatus(ChunkStatus.CARVERS);
                if (protectedRoom && x == 1 && z == 0) {
                    chunk.setStartForStructure(structure, new StructureStart(structure, pos, 0, new PiecesContainer(List.of(piece))));
                    chunk.addReferenceForStructure(structure, pos.toLong());
                }
                chunks.add(chunk);
            }
            var region = new WorldGenRegion(level, chunks, ChunkStatus.FEATURES, 1);
            for (var pos : BlockPos.betweenClosed(origin.offset(-4, -4, -4), origin.offset(12, 12, 12))) {
                region.getChunk(pos).setBlockState(pos, Blocks.STONE.defaultBlockState(), false);
            }
            boolean placed = geode.place(region, level.getChunkSource().getGenerator(), RandomSource.create(42), origin);
            helper.assertTrue(placed != protectedRoom, protectedRoom ? "Geode intruded into adjacent chamber" : "Control geode failed");
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void dungeonIronDoorRequiresSmallKeyAndIgnoresRedstone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos doorLower = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos doorUpper = doorLower.above();

        BlockState lowerState = ZSSRegistries.DUNGEON_IRON_DOOR.get().defaultBlockState()
                .setValue(DungeonIronDoorBlock.FACING, Direction.SOUTH)
                .setValue(DungeonIronDoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DungeonIronDoorBlock.UNLOCKED, false)
                .setValue(DungeonIronDoorBlock.OPEN, false);
        level.setBlockAndUpdate(doorLower, lowerState);
        level.setBlockAndUpdate(doorUpper, lowerState.setValue(DungeonIronDoorBlock.HALF, DoubleBlockHalf.UPPER));

        helper.assertTrue(level.getBlockState(doorLower).getDestroySpeed(level, doorLower) == -1.0F,
                "Dungeon Iron Door must be unbreakable");

        // Adjacent Redstone Blocks must NOT open or unlock DungeonIronDoor
        level.setBlockAndUpdate(doorLower.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(doorUpper.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(!level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.UNLOCKED)
                        && !level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.OPEN),
                "Dungeon Iron Door must ignore redstone power");

        FakePlayer player = fakePlayer(level, "door_tester");
        player.getAbilities().instabuild = false;

        // Empty hand & Skeleton Key must both fail to unlock DungeonIronDoor
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        useBlock(level, doorLower, player);
        helper.assertTrue(!level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.UNLOCKED),
                "Empty hand must not unlock Dungeon Iron Door");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("skeleton_key"), 1));
        useBlock(level, doorLower, player);
        helper.assertTrue(!level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.UNLOCKED),
                "Skeleton Key must not unlock Small-Key-only Dungeon Iron Door");

        // Small Key consumes 1 key and opens both halves
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("small_key"), 2));
        useBlock(level, doorLower, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1,
                "Unlocking Dungeon Iron Door must consume exactly 1 Small Key");
        helper.assertTrue(level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.UNLOCKED)
                        && level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.OPEN)
                        && level.getBlockState(doorUpper).getValue(DungeonIronDoorBlock.UNLOCKED)
                        && level.getBlockState(doorUpper).getValue(DungeonIronDoorBlock.OPEN),
                "Unlocking Dungeon Iron Door must unlock and open both halves");

        // Once unlocked, empty hand toggles open/closed freely
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        useBlock(level, doorUpper, player);
        helper.assertTrue(!level.getBlockState(doorLower).getValue(DungeonIronDoorBlock.OPEN),
                "Unlocked Dungeon Iron Door did not close on toggle");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 200)
    public static void bombChamberEventFlowAndBlastSeparation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        int surfaceRelY = PuzzleChamberTheme.BOMB_CHAMBER.height() + PuzzleChamberTheme.BOMB_CHAMBER.surfaceDepth();
        PuzzleChamberCanvas canvas = buildOverworld(level, origin, PuzzleChamberTheme.BOMB_CHAMBER, 0, 0, Rotation.CLOCKWISE_90, surfaceRelY);

        assertCleanEventDungeon(helper, level, canvas, 31, 31, 31, "BombChamber v0");
        assertBombLightClue(helper, canvas, 0);

        // Verify >= 7-block horizontal separation between every pair of blast bays on the same floor across all 3 variants
        for (int v = 0; v < 3; v++) {
            List<BlockPos> bays = BombChamberBuilder.blastBaysForVariant(v);
            helper.assertTrue(bays.size() >= 6, "BombChamber v" + v + " reported too few blast bays: " + bays.size());
            for (int i = 0; i < bays.size(); i++) {
                for (int j = i + 1; j < bays.size(); j++) {
                    BlockPos a = bays.get(i);
                    BlockPos b = bays.get(j);
                    if (Math.abs(a.getY() - b.getY()) <= 3) {
                        double horiz = Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
                        helper.assertTrue(horiz >= 7.0D,
                                "BombChamber v" + v + " blast bays too close (" + String.format("%.2f", horiz)
                                        + " < 7.0): " + a + " vs " + b);
                    }
                }
            }
        }

        // All Bomb Flowers are ripe and survive updates
        for (BlockPos localFlower : new BlockPos[]{
                BombChamberBuilder.V0_B1_FLOWER, BombChamberBuilder.V0_B2_FLOWER, BombChamberBuilder.V0_B3_FLOWER}) {
            BlockPos flowerPos = toWorld(canvas, localFlower);
            BlockState flowerState = level.getBlockState(flowerPos);
            helper.assertTrue(flowerState.is(ZSSRegistries.BOMB_FLOWER.get())
                            && flowerState.getValue(BombFlowerBlock.AGE) == 3
                            && flowerState.canSurvive(level, flowerPos),
                    "Bomb Flower must be ripe and survive updates at " + localFlower);
        }

        FakePlayer player = fakePlayer(level, "bomb_solver");
        player.getAbilities().instabuild = false;

        // Verify B1/B2 doors are locked DUNGEON_IRON_DOORs and B2 cistern starts flooded
        BlockPos b1Door = toWorld(canvas, BombChamberBuilder.V0_B1_DOOR);
        BlockPos b2Door = toWorld(canvas, BombChamberBuilder.V0_B2_DOOR);
        BlockPos b2Water = toWorld(canvas, BombChamberBuilder.V0_B2_WATER_SAMPLE);
        assertLockedDungeonDoor(helper, level, b1Door, "BombChamber B1");
        assertLockedDungeonDoor(helper, level, b2Door, "BombChamber B2");
        helper.assertTrue(level.getBlockState(b2Water).is(Blocks.WATER),
                "BombChamber B2 cistern must start flooded");

        // Blast B1 decoy -> verify decoy trap triggers WITHOUT damaging true B1 blast wall!
        BlockPos b1DecoyBlast = toWorld(canvas, BombChamberBuilder.V0_B1_DECOY_BLAST);
        BlockPos b1TrueBlast = toWorld(canvas, BombChamberBuilder.V0_B1_TRUE_BLAST);
        BlockPos flower = toWorld(canvas, BombChamberBuilder.V0_B1_FLOWER);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        useBlock(level, flower, player);
        helper.assertTrue(player.getMainHandItem().is(ZSSRegistries.getItem("standard_bomb"))
                && level.getBlockTicks().hasScheduledTick(flower, ZSSRegistries.BOMB_FLOWER.get()),
                "Harvesting must provide a throw and start regrowth");
        player.setPos(Vec3.atBottomCenterOf(canvas.toWorld(15, 23, 8)));
        player.setYRot(canvas.rotation().rotate(Direction.SOUTH).toYRot());
        player.setXRot(0);
        player.getMainHandItem().getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Bomb was not consumed");

        helper.startSequence()
                .thenIdle(70)
                .thenExecute(() -> {
                    helper.assertTrue(level.getBlockState(b1DecoyBlast).isAir()
                                    && level.getBlockEntity(toWorld(canvas, BombChamberBuilder.V0_B1_DECOY_CTRL))
                                    instanceof PuzzleControllerBlockEntity ctrl && ctrl.hasTriggeredOnce(),
                            "A standard bomb must open the false panel and fire the trap");
                    helper.assertTrue(level.getBlockState(b1TrueBlast).is(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get()),
                            "Blasting a decoy damaged the main wall");
                    breachBombDam(helper, canvas, player, 0);
                })
                // Let the pool update before shooting and again after opening the two exits.
                .thenIdle(40)
                .thenExecute(() -> finishBombChamber(helper, canvas, player, 0))
                .thenIdle(40)
                .thenExecute(() -> {
                    assertCisternLevel(helper, canvas, false, false);
                    assertDryPassage(helper, canvas, 21, 16, 11, 22, 11, 3, true);
                    assertIronPassage(helper, canvas, false);
                    // Drain again after the refilled pool has had time to flow into the slit.
                    useBlock(level, canvas.toWorld(28, 18, 10), player);
                })
                .thenIdle(25)
                .thenExecute(() -> {
                    assertCisternLevel(helper, canvas, false, true);
                    assertIronPassage(helper, canvas, true);
                })
                .thenSucceed();
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 160)
    public static void timeCorridorZeroGlassWalkwaysSolarAndHydroEventFlow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        int surfaceRelY = PuzzleChamberTheme.TIME_CORRIDOR.height() + PuzzleChamberTheme.TIME_CORRIDOR.surfaceDepth();
        PuzzleChamberCanvas canvas = buildOverworld(level, origin, PuzzleChamberTheme.TIME_CORRIDOR, 0, 0, Rotation.CLOCKWISE_180, surfaceRelY);

        assertCleanEventDungeon(helper, level, canvas, 31, 33, 31, "TimeCorridor v0");
        assertTimeCorridorNoGlassWalkwaysAndTimeBudget(helper, level, canvas, "TimeCorridor v0");

        FakePlayer player = fakePlayer(level, "time_solver");
        player.getAbilities().instabuild = false;
        verifyTimeRoute(helper, canvas, player, false);
        helper.succeed();
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssTimeCorridorClock")
    public static void timeCorridorFollowsNaturalDuskAndDawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long originalTime = level.getDayTime();
        Runnable restoreWeather = saveWeather(level);
        var daylight = level.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean wasCycling = daylight.get();
        daylight.set(true, level.getServer());
        level.setDayTime(18000L);
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(true, level.getServer());
        level.setWeatherParameters(0, 1000, true, false);
        PuzzleChamberCanvas canvas = buildOverworld(level, helper.absolutePos(new BlockPos(12, 2, 9)),
                PuzzleChamberTheme.TIME_CORRIDOR, 0, 0, Rotation.NONE, 43);
        // Wait for a real controller update in the newly generated chunks before
        // measuring the first natural transition against the five-tick interval.
        assertSundial(helper, canvas, false, false);
        level.setDayTime(1000L);
        helper.startSequence()
                .thenWaitUntil(() -> assertSundial(helper, canvas, false, true))
                .thenExecute(() -> {
                    level.setDayTime(11999L);
                    assertSundial(helper, canvas, false, true);
                    assertCistern(helper, canvas, false, false, false);
                    level.getServer().getWorldData().overworldData().setRainTime(1);
                })
                .thenIdle(PuzzleControllerBlockEntity.CHECK_INTERVAL_TICKS + 1)
                .thenExecute(() -> {
                    assertSundial(helper, canvas, false, false);
                    assertCistern(helper, canvas, false, false, false);
                    assertTimeExitGate(helper, canvas, true);
                    level.setDayTime(23999L);
                    level.getServer().getWorldData().overworldData().setRainTime(1);
                })
                .thenIdle(PuzzleControllerBlockEntity.CHECK_INTERVAL_TICKS + 1)
                .thenExecute(() -> {
                    assertSundial(helper, canvas, false, true);
                    assertCistern(helper, canvas, false, false, false);
                    assertTimeExitGate(helper, canvas, true);
                    level.setDayTime(originalTime);
                    daylight.set(wasCycling, level.getServer());
                    restoreWeather.run();
                })
                .thenSucceed();
    }

    private static Runnable saveWeather(ServerLevel level) {
        var weather = level.getServer().getWorldData().overworldData();
        int clearTime = weather.getClearWeatherTime(), rainTime = weather.getRainTime(), thunderTime = weather.getThunderTime();
        boolean raining = weather.isRaining(), thundering = weather.isThundering();
        var cycle = level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        boolean wasCycling = cycle.get();
        return () -> {
            level.setWeatherParameters(clearTime, rainTime, raining, thundering);
            weather.setThunderTime(thunderTime);
            cycle.set(wasCycling, level.getServer());
        };
    }

    private static void verifyTimeRoute(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player, boolean mirror) {
        ServerLevel level = helper.getLevel();
        var times = new java.util.HashMap<ServerLevel, Long>();
        level.getServer().getAllLevels().forEach(world -> times.put(world, world.getDayTime()));
        Runnable restoreWeather = saveWeather(level);
        try {
            helper.assertTrue(!player.isCreative(), "Test repeated song effects without creative privileges");
            level.setWeatherParameters(2000, 0, false, false);
            level.setDayTime(18000L);
            solveTimeCorridor(helper, canvas, player, mirror);
        } finally {
            times.forEach(ServerLevel::setDayTime);
            restoreWeather.run();
        }
    }

    private static void solveTimeCorridor(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player, boolean mirror) {
        var level = helper.getLevel();
        var time = SongCatalog.get(ZSSContentIds.TIME).orElseThrow();
        var sun = SongCatalog.get(ZSSContentIds.SUN).orElseThrow();

        // Cast from the reachable side of the wall. The first performance cannot
        // reach the distant shutter. A second one from the center opens the shot.
        BlockPos entry = mirror ? TimeCorridorBuilder.V1_B1_TIME_PHASE_A : TimeCorridorBuilder.V0_B1_TIME_PHASE_A;
        BlockPos side = mirror ? TimeCorridorBuilder.V1_B1_TIME_PHASE_B : TimeCorridorBuilder.V0_B1_TIME_PHASE_B;
        BlockPos keyGate = mirror ? TimeCorridorBuilder.V1_B1_KEY_GATE : TimeCorridorBuilder.V0_B1_KEY_GATE;
        BlockPos b1Chest = toWorld(canvas, mirror ? TimeCorridorBuilder.V1_B1_KEY_CHEST : TimeCorridorBuilder.V0_B1_KEY_CHEST);
        BlockPos b1Crystal = toWorld(canvas, mirror ? TimeCorridorBuilder.V1_B1_CRYSTAL : TimeCorridorBuilder.V0_B1_CRYSTAL);
        BlockPos approach = entry.north();
        for (BlockPos tile : List.of(entry, entry.above())) {
            BlockPos pos = toWorld(canvas, tile);
            BlockState state = level.getBlockState(pos);
            helper.assertTrue(state.is(ZSSRegistries.TIME_BLOCK.get()) && !state.getValue(MechanismBlocks.TimeBlock.ETHEREAL)
                    && !state.getCollisionShape(level, pos).isEmpty(), "B1 entrance must start solid at " + tile);
        }
        playSongAt(player, canvas, approach, time);
        assertTimeClearance(helper, canvas, entry);
        assertTimeClearance(helper, canvas, side);
        BlockPos firingLine = new BlockPos(15, 24, 17);
        helper.assertTrue(canWalk(level, canvas, approach, firingLine), "First song did not open the route into B1");
        playSongAt(player, canvas, firingLine, time);
        helper.assertTrue(level.getBlockState(b1Chest).isAir() && !level.getBlockState(toWorld(canvas, keyGate))
                .getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN), "B1 time alone exposed the key");
        assertRawSightline(helper, level, player, toWorld(canvas, firingLine), b1Crystal, "B1 phase shutter");
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, b1Crystal, level.getBlockState(b1Crystal));
        playSongAt(player, canvas, firingLine, time);
        assertTimeClearance(helper, canvas, side);
        assertTimeClearance(helper, canvas, keyGate);
        assertTimeClearance(helper, canvas, new BlockPos(15, 24, 22));
        BlockPos keyApproach = new BlockPos(entry.getX(), 24, 25);
        helper.assertTrue(canWalk(level, canvas, firingLine, keyApproach)
                && canWalk(level, canvas, keyApproach, new BlockPos(15, 24, 26)), "B1 key route or exit is blocked");
        assertKeyChestAndUnlockDoor(helper, level, player, b1Chest,
                toWorld(canvas, mirror ? TimeCorridorBuilder.V1_B1_DOOR : TimeCorridorBuilder.V0_B1_DOOR), "TimeCorridor B1");

        // Enter the lunar wing at night. The key is behind the opposite lunar partition.
        int lunarX = mirror ? 25 : 5;
        int solarX = 30 - lunarX;
        BlockPos solarCrest = mirror ? TimeCorridorBuilder.V1_B2_SOLAR_CREST : TimeCorridorBuilder.V0_B2_SOLAR_CREST;
        BlockPos lunarGate = mirror ? TimeCorridorBuilder.V1_B2_LUNAR_GATE : TimeCorridorBuilder.V0_B2_LUNAR_GATE;
        BlockPos solarGate = mirror ? TimeCorridorBuilder.V1_B2_SOLAR_GATE : TimeCorridorBuilder.V0_B2_SOLAR_GATE;
        BlockPos shutter = toWorld(canvas, mirror ? TimeCorridorBuilder.V1_B2_SHUTTER : TimeCorridorBuilder.V0_B2_SHUTTER);
        BlockPos b2Chest = toWorld(canvas, mirror ? TimeCorridorBuilder.V1_B2_KEY_CHEST : TimeCorridorBuilder.V0_B2_KEY_CHEST);
        int lunarFace = mirror ? 20 : 10;
        helper.assertTrue(level.getBlockState(canvas.toWorld(lunarFace, 18, 14)).is(Blocks.CHISELED_DEEPSLATE)
                        && level.getBlockState(canvas.toWorld(lunarFace, 18, 16)).is(Blocks.CHISELED_DEEPSLATE)
                        && level.getBlockState(canvas.toWorld(lunarFace, 18, 15)).is(Blocks.BLUE_CONCRETE)
                        && level.getBlockState(canvas.toWorld(lunarFace, 17, 15)).is(Blocks.BLUE_CONCRETE)
                        && level.getBlockState(canvas.toWorld(30 - lunarFace, 17, 15)).is(Blocks.GOLD_BLOCK),
                "B2 portal clues do not match the two crystal colors");
        BlockPos lunar = canvas.toWorld(lunarX, 15, 9);
        BlockPos solar = canvas.toWorld(solarX, 15, 8);
        helper.assertTrue(!level.getBlockState(lunar).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE)
                        && level.getBlockState(solar).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                "B2 must start with a blue lunar crystal and a yellow solar crystal");
        assertTimeExitGate(helper, canvas, true);
        assertSundial(helper, canvas, mirror, false);
        assertTimeClearance(helper, canvas, lunarGate);
        helper.assertTrue(!level.getBlockState(shutter).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "B2 solar shot initially unguarded");
        playSongAt(player, canvas, new BlockPos(lunarX, 14, 15), time);
        assertTimeClearance(helper, canvas, new BlockPos(lunarX, 14, 12));
        verifyTimeGateChimes(helper, canvas, lunar);
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, lunar, level.getBlockState(lunar));
        helper.assertTrue(level.getBlockState(shutter).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                && level.getBlockState(b2Chest).isAir(), "B2 lunar switch should only open the solar shutter");
        assertTimeExitGate(helper, canvas, false);
        // Each performance must swap both wing gates immediately, even in the same tick.
        for (long expected : new long[]{24000L, 36000L, 48000L}) {
            performOcarinaSong(player, toWorld(canvas, solarCrest.south().below()), sun);
            helper.assertTrue(level.getDayTime() == expected, "Sun's Song did not advance to " + expected);
            assertSundial(helper, canvas, mirror, expected % 24000L == 0);
        }
        assertTimeClearance(helper, canvas, solarGate);
        helper.assertTrue(level.getBlockState(b2Chest).isAir()
                        && !level.getBlockState(canvas.toWorld(mirror ? 7 : 23, 14, 23)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "B2 solar crystal must be turned blue before releasing the key and shortcut");
        assertRawSightline(helper, level, player, canvas.toWorld(solarX, 14, 15), solar, "B2 solar shutter");
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, solar, level.getBlockState(solar));
        assertTimeClearance(helper, canvas, new BlockPos(mirror ? 7 : 23, 14, 23));
        helper.assertTrue(level.getBlockState(b2Chest).is(Blocks.CHEST), "B2 blue solar crystal did not release the key");
        assertTimeExitGate(helper, canvas, false);
        // Restoring solar yellow alone must not open the gate while lunar is yellow.
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, solar, level.getBlockState(solar));
        assertTimeExitGate(helper, canvas, false);
        var sundial = (PuzzleControllerBlockEntity) level.getBlockEntity(toWorld(canvas, solarCrest.below(2)));
        var saved = sundial.saveWithoutMetadata();
        level.setDayTime(60000L);
        sundial.load(saved);
        sundial.evaluate(level);
        assertSundial(helper, canvas, mirror, false);
        assertTimeClearance(helper, canvas, lunarGate);
        // Return the lunar switch to blue before the time partition closes the shrine.
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, lunar, level.getBlockState(lunar));
        assertTimeExitGate(helper, canvas, true);
        verifyTimeGateChimes(helper, canvas, solar);
        playSongAt(player, canvas, new BlockPos(lunarX, 14, 15), time);
        assertTimeClearance(helper, canvas, new BlockPos(lunarX, 14, 18));
        assertTimeExitGate(helper, canvas, true);
        BlockPos door = mirror ? TimeCorridorBuilder.V1_B2_DOOR : TimeCorridorBuilder.V0_B2_DOOR;
        BlockPos gallery = mirror ? door.west() : door.east();
        BlockPos landing = mirror ? door.east() : door.west();
        BlockPos stairs = new BlockPos(mirror ? 24 : 6, 14, 5);
        helper.assertTrue(canWalk(level, canvas, new BlockPos(lunarX, 14, 19), gallery)
                        && !canWalk(level, canvas, gallery, stairs),
                "B2 key door must be reachable through the portcullis and block every route to the stairs");
        for (int z = 2; z <= 6; z++) {
            for (int y = 14; y <= 20; y++) {
                if (z == 4 && y <= 15) continue;
                BlockPos wall = canvas.toWorld(door.getX(), y, z);
                helper.assertTrue(level.getBlockState(wall).isCollisionShapeFullBlock(level, wall),
                        "Gap in the B2 key door wall at " + wall);
            }
        }
        BlockPos from = toWorld(canvas, gallery);
        BlockPos to = toWorld(canvas, landing);
        Vec3 throughDoor = Vec3.atLowerCornerOf(to.subtract(from));
        player.setPos(Vec3.atBottomCenterOf(from));
        player.move(MoverType.SELF, throughDoor);
        helper.assertTrue(!player.blockPosition().equals(to), "B2 landing can be entered without the key");
        assertKeyChestAndUnlockDoor(helper, level, player, b2Chest, toWorld(canvas, door), "TimeCorridor B2");
        player.setPos(Vec3.atBottomCenterOf(from));
        player.move(MoverType.SELF, throughDoor);
        helper.assertTrue(player.blockPosition().equals(to) && level.noCollision(player)
                        && canWalk(level, canvas, landing, stairs), "B2 stairs blocked after unlocking");
        helper.assertTrue(canWalk(level, canvas, new BlockPos(mirror ? 26 : 4, 3, 5), new BlockPos(15, 3, 11)),
                "B3 stair exit must lead directly to the cistern without another door");

        new CisternRun(helper, canvas, player, mirror).solve();
    }

    /** Exercise both rotated plans with actual songs, projectile hits and locked-door collision. */
    private record CisternRun(GameTestHelper h, PuzzleChamberCanvas c, FakePlayer player, boolean mirror) {
        private BlockPos pos(int x, int y, int z) { return new BlockPos(mirror ? 30 - x : x, y, z); }
        private BlockPos at(int x, int y, int z) { return toWorld(c, pos(x, y, z)); }
        private ServerLevel level() { return h.getLevel(); }

        // Chained controllers can be visited in either chunk order. Allow each dependent
        // controller to see the previous pass, just as on the following five-tick checks.
        private void settle() {
            for (int i = 0; i < 4; i++) PuzzleControllerBlockEntity.notifyNearby(level(), at(15, 3, 15));
        }

        private boolean route(BlockPos a, BlockPos b) {
            BoundingBox wing = BoundingBox.fromCorners(pos(-10, 0, 19), pos(1, 11, 29));
            return canTraverse(level(), c, a, b, false, wing);
        }

        private void walk(int y, int x, int z, int destX, int destZ) {
            BlockPos a = pos(x, y, z), b = pos(destX, y, destZ);
            h.assertTrue(route(a, b), "B3 blocked walk " + a + " -> " + b);
        }

        private void blocked(int y, int x, int z, int destX, int destZ) {
            BlockPos a = pos(x, y, z), b = pos(destX, y, destZ);
            h.assertTrue(!route(a, b), "B3 bypass " + a + " -> " + b);
        }

        private void passable(int x, int y, int z, boolean open) {
            BlockPos p = at(x, y, z);
            h.assertTrue(level().getBlockState(p).getCollisionShape(level(), p).isEmpty() == open,
                    "Unexpected B3 collision at " + pos(x, y, z));
        }

        private void song(int x, int y, int z, ResourceLocation id) {
            performOcarinaSong(player, at(x, y, z), SongCatalog.get(id).orElseThrow());
            settle();
        }

        private void shoot(int x, int y, int z, int targetX, int targetZ) {
            assertTimeClearance(h, c, pos(x, y, z));
            player.setPos(Vec3.atBottomCenterOf(at(x, y, z)));
            shootSwitch(h, c, player, pos(x, y, z), pos(targetX, y + 1, targetZ));
            settle();
        }

        private void checkBanksAndDeck() {
            var hooks = new java.util.HashSet<BlockPos>();
            for (BlockPos p : BlockPos.betweenClosed(2, 3, 2, 28, 10, 28)) {
                if (level().getBlockState(toWorld(c, p)).is(ZSSRegistries.HOOK_TARGET_ALL.get())) hooks.add(p.immutable());
            }
            h.assertTrue(hooks.equals(java.util.Set.of(pos(5, 10, 19), pos(15, 9, 11), pos(26, 10, 19))),
                    "B3 must have one hook target per well: " + hooks);
            for (int x = 2; x <= 28; x++) {
                for (int z = 2; z <= 28; z++) {
                    if (x <= 6 && z <= 6) continue; // Spiral stairs.
                    if (x == 22 && z >= 13 && z <= 16) continue; // Gold well stair.
                    boolean well = x >= 3 && x <= 6 || x >= 13 && x <= 17 || x >= 24 && x <= 27;
                    if (well && z >= 13 && z <= 17) continue;
                    boolean bank = well && (z == 12 || z == 18)
                            || z >= 13 && z <= 17 && (x == 2 || x == 7 || x == 12 || x == 18 || x == 23 || x == 28);
                    for (int y = bank ? 3 : 6; y <= 6; y++) {
                        BlockPos p = at(x, y, z);
                        BlockState state = level().getBlockState(p);
                        if (state.getBlock() instanceof PuzzleMechanismBlocks.AncientCrest) continue;
                        h.assertTrue(state.isCollisionShapeFullBlock(level(), p) && state.getDestroyProgress(player, level(), p) == 0,
                                "B3 unprotected bank or deck at " + pos(x, y, z));
                    }
                }
            }
        }

        private void well(int col, boolean wet, boolean released) {
            int start = col == 4 ? 3 : 24;
            var lining = col == 4 ? ZSSRegistries.BLUE_CISTERN_WALL.get() : ZSSRegistries.GOLD_CISTERN_WALL.get();
            for (int x = start; x < start + 4; x++) {
                for (int z = 13; z <= 17; z++) {
                    for (int y = 3; y <= 6; y++) {
                        BlockPos p = at(x, y, z);
                        BlockState state = level().getBlockState(p);
                        h.assertTrue(wet ? state.is(Blocks.WATER) && state.getFluidState().isSource() : state.isAir(),
                                "B3 incorrect reservoir at " + pos(x, y, z));
                    }
                }
            }
            int accents = 0, stone = 0;
            for (int x = start - 1; x <= start + 4; x++) {
                for (int z = 12; z <= 18; z++) {
                    if (x != start - 1 && x != start + 4 && z != 12 && z != 18) continue;
                    for (int y = 3; y <= 10; y++) {
                        BlockPos p = at(x, y, z);
                        BlockState state = level().getBlockState(p);
                        if (state.is(ZSSRegistries.PUZZLE_GATE.get())) continue;
                        h.assertTrue(state.isCollisionShapeFullBlock(level(), p) && state.getDestroyProgress(player, level(), p) == 0,
                                "B3 unprotected bank at " + pos(x, y, z));
                        if (state.is(lining)) accents++;
                        else stone++;
                    }
                }
            }
            h.assertTrue(accents > 0 && stone > accents, "B3 pool colour should be inlaid in stone");
            for (int z : new int[]{12, 18}) {
                for (int x = start; x <= start + 3; x++) {
                    boolean inDoor = x == start + 1 || x == start + 2;
                    for (int y = 3; y <= 5; y++) {
                        h.assertTrue(level().getBlockState(at(x, y, z)).is(ZSSRegistries.PUZZLE_GATE.get()) == inDoor,
                                "B3 expected a centred 2x3 sluice at " + pos(x, y, z));
                        passable(x, y, z, released && inDoor);
                        if (inDoor) passable(x, y, z == 12 ? 11 : 19, true);
                    }
                }
            }
        }

        private void upperLandings(int col, boolean open) {
            int start = col == 4 ? 3 : 24;
            for (int z : new int[]{12, 18}) {
                int sill = z == 12 ? 7 : 8;
                for (int x = start; x < start + 4; x++) {
                    for (int y = 7; y <= 10; y++) {
                        boolean opening = (col == 26 || x == 4 || x == 5) && y >= sill && y < sill + 3;
                        h.assertTrue(level().getBlockState(at(x, y, z)).is(ZSSRegistries.PUZZLE_GATE.get()) == opening,
                                "B3 misaligned upper landing at " + pos(x, y, z));
                        passable(x, y, z, opening && open);
                    }
                }
            }
        }

        // Fire the base hookshot at the opposing landing. Simulate the movement packets
        // a real client would send and check the actual floor under the released player.
        private void hook(int x, int y, int z, int targetY, int targetZ) {
            BlockPos target = at(x, targetY, targetZ);
            player.setPos(Vec3.atBottomCenterOf(at(x, y, z)));
            player.setOnGround(level().getFluidState(at(x, y, z)).isEmpty());
            player.setNoGravity(false);
            player.setDeltaMovement(Vec3.ZERO);
            Vec3 normal = Vec3.atLowerCornerOf(at(x, y, z).subtract(at(x, y, targetZ))).normalize();
            Vec3 aim = Vec3.atCenterOf(target).add(normal.scale(0.5));
            Vec3 direction = aim.subtract(player.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
            var shot = new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level(), player,
                    ToolProjectile.Mode.HOOKSHOT).configureHook(12, false, false);
            shot.shootFromRotation(player, pitch, yaw, 0, 1.6F, 0);
            for (int tick = 0; tick < 10 && !shot.isAnchored() && !shot.isReturning(); tick++) shot.tick();
            String route = pos(x, y, z) + " -> " + pos(x, targetY, targetZ);
            h.assertTrue(shot.isAnchored() && shot.position().distanceTo(aim) < 0.6,
                    "B3 hook missed " + route + " anchored at " + shot.position() + " expected " + aim);
            for (int tick = 0; tick < 24 && shot.isAnchored(); tick++) {
                shot.tick();
                player.move(MoverType.SELF, player.getDeltaMovement());
            }
            player.move(MoverType.SELF, new Vec3(0, -3, 0));
            BlockPos lip = at(x, targetZ == 19 ? 8 : 7, targetZ + Integer.signum(z - targetZ));
            h.assertTrue(!shot.isAnchored() && !player.isNoGravity() && level().noCollision(player)
                            && player.getY() >= lip.getY() && player.blockPosition().closerThan(lip, 2),
                    "B3 hook missed landing " + route + " at " + player.position() + " near " + lip);
            shot.discard();
        }

        private void unlock(BlockPos chest, int doorX, int doorZ, int dz) {
            h.assertTrue(level().isEmptyBlock(chest.above()), "B3 inaccessible key chest lid at " + chest);
            BlockPos from = at(doorX, 3, doorZ - dz), to = at(doorX, 3, doorZ + dz);
            Vec3 through = Vec3.atLowerCornerOf(to.subtract(from));
            player.setPos(Vec3.atBottomCenterOf(from));
            player.move(MoverType.SELF, through);
            h.assertTrue(!player.blockPosition().equals(to), "B3 walked through locked door");
            assertKeyChestAndUnlockDoor(h, level(), player, chest, at(doorX, 3, doorZ), "B3 door " + doorX);
            player.setPos(Vec3.atBottomCenterOf(from));
            player.move(MoverType.SELF, through);
            h.assertTrue(player.blockPosition().equals(to) && level().noCollision(player), "B3 opened door blocks route");
            settle();
        }

        // The full pool is flush with the return landing, even with both sluices shut.
        private void swimBack(int x) {
            h.assertTrue(level().getFluidState(at(x, 6, 13)).isSource(), "B3 return waterline at " + x);
            BlockPos from = at(x, 7, 13), to = at(x, 7, 11);
            player.setPos(Vec3.atBottomCenterOf(from));
            player.move(MoverType.SELF, Vec3.atLowerCornerOf(to.subtract(from)));
            h.assertTrue(player.blockPosition().equals(to), "B3 return blocked at " + x);
        }

        // Walk up both new staircases with real half-block collision and step height.
        private void ascend(int x, int z, int dx, int dz) {
            BlockPos start = at(x, 3, z);
            Vec3 step = Vec3.atLowerCornerOf(at(x + dx, 3, z + dz).subtract(start)).scale(0.2);
            player.setPos(Vec3.atBottomCenterOf(start));
            for (int i = 0; i < 25; i++) {
                player.setOnGround(true);
                player.move(MoverType.SELF, step);
            }
            BlockPos end = at(x + 5 * dx, 7, z + 5 * dz);
            h.assertTrue(player.blockPosition().equals(end) && level().noCollision(player),
                    "B3 stair blocked from " + start + " to " + end + " at " + player.position());
        }

        private void pump(int x, int z, int standX, int standZ) {
            BlockPos pump = at(x, 4, z);
            player.setPos(Vec3.atBottomCenterOf(at(standX, 3, standZ)));
            assertRawSightline(h, level(), player, player.blockPosition(), pump, "B3 pump");
            useBlock(level(), pump, player);
            settle();
            h.assertTrue(level().getBlockState(pump).is(Blocks.SEA_LANTERN), "Missing sluice indicator");
        }

        private void solve() {
            settle();
            assertCistern(h, c, mirror, false, false);
            checkBanksAndDeck();
            walk(3, 4, 7, 10, 9);
            blocked(3, 10, 9, 15, 15);
            blocked(3, 10, 9, 15, 4);
            blocked(3, 10, 9, 15, 24);
            passable(20, 3, 12, false);
            passable(10, 4, 7, false);
            song(10, 3, 9, ZSSContentIds.TIME);
            shoot(10, 3, 9, 10, 2);
            walk(3, 10, 9, 15, 15);
            // A performance outside or in the doorway must never lock the player out.
            for (int z : new int[]{10, 12}) {
                song(15, 3, z, ZSSContentIds.STORMS);
                assertCistern(h, c, mirror, false, false);
                walk(3, 15, 10, 15, 15);
            }
            FakePlayer atDoor = new FakePlayer(level(), new GameProfile(UUID.randomUUID(), "CisternEntry"));
            atDoor.setPos(Vec3.atBottomCenterOf(at(14, 3, 12)));
            level().players().add(atDoor);
            try {
                song(15, 3, 15, ZSSContentIds.STORMS);
                assertCistern(h, c, mirror, false, false);
                walk(3, 15, 10, 15, 15);
            } finally {
                level().players().remove(atDoor);
            }
            // Natural rain cannot fill even an unlocked intake.
            level().setWeatherParameters(0, 2000, true, true);
            settle();
            assertCistern(h, c, mirror, false, false);
            well(4, false, false);
            well(26, false, false);
            for (boolean raining : new boolean[]{false, true}) {
                song(15, 3, 15, ZSSContentIds.STORMS);
                h.assertTrue(level().getLevelData().isRaining() == raining, "Outdoor storm effect lost");
                assertCistern(h, c, mirror, true, true);
                well(4, true, false);
                well(26, true, false);
            }
            passable(15, 8, 18, false);
            upperLandings(4, false);
            upperLandings(26, false);
            walk(7, 15, 12, 17, 4);
            blocked(7, 17, 4, 25, 4);
            song(17, 7, 4, ZSSContentIds.TIME);
            walk(7, 17, 4, 25, 4);
            blocked(7, 25, 4, 24, 11);
            // The entire old sightline must stay straight, including its far end.
            // No part of the relay or the landing may eat into the gallery.
            for (int x = 19; x <= 28; x++) {
                for (int z = 2; z <= 5; z++) {
                    if (x == 27 && z == 5) continue; // Original corner jar.
                    passable(x, 7, z, true);
                    passable(x, 8, z, true);
                }
                for (int z = 6; z <= 7; z++) {
                    passable(x, 7, z, false);
                    passable(x, 8, z, false);
                }
            }
            for (int x = 24; x <= 26; x++) passable(x, 8, 1, false);
            passable(25, 8, 0, false);
            // At the outer edge the song clears only the time block. The grille
            // must still be the first thing a shot from the marked spot hits.
            song(27, 7, 4, ZSSContentIds.TIME);
            passable(25, 8, 0, true);
            assertRawSightline(h, level(), player, at(25, 7, 4), at(25, 8, 1), "B3 closed grille");
            song(27, 7, 4, ZSSContentIds.TIME);
            song(25, 7, 4, ZSSContentIds.TIME);
            passable(18, 7, 4, false);
            for (int x = 24; x <= 26; x++) passable(x, 8, 1, true);
            passable(25, 8, 0, true);
            // Check the physical sill and the new outer shell, including negative
            // local Z where the main-deck pathfinder does not search.
            for (int x = 21; x <= 29; x++) {
                for (int y = 6; y <= 11; y++) {
                    for (int z = -7; z <= 0; z++) {
                        if (x == 25 && y == 8 && z == 0) continue;
                        if (x == 21 || x == 29 || y == 6 || y == 11 || z == -7 || z == 0) {
                            BlockPos p = at(x, y, z);
                            BlockState state = level().getBlockState(p);
                            h.assertTrue(state.isCollisionShapeFullBlock(level(), p) && state.getDestroyProgress(player, level(), p) == 0,
                                    "Unsealed B3 relay room at " + pos(x, y, z));
                        } else if (z >= -4) passable(x, y, z, true);
                    }
                }
            }
            // Conversely the open grille cannot bypass a solid time block.
            song(27, 7, 4, ZSSContentIds.TIME);
            assertRawSightline(h, level(), player, at(25, 7, 4), at(25, 8, 0), "B3 solid shutter");
            song(27, 7, 4, ZSSContentIds.TIME);

            var hydro = (PuzzleControllerBlockEntity) level().getBlockEntity(at(15, 2, 12));
            var saved = hydro.saveWithoutMetadata();
            level().setWeatherParameters(2000, 0, false, false);
            hydro.load(saved);
            settle();
            assertCistern(h, c, mirror, true, true);
            List<Component> hints = new ArrayList<>();
            var witness = new FakePlayer(level(), new GameProfile(UUID.randomUUID(), "CisternWitness")) {
                @Override public void displayClientMessage(Component message, boolean overlay) {
                    if (overlay) hints.add(message);
                }
            };
            witness.setPos(Vec3.atBottomCenterOf(at(25, 7, 4)));
            level().players().add(witness);
            try {
                shoot(25, 7, 4, 25, -5);
                settle();
                h.assertTrue(hints.equals(List.of(Component.translatable("message.zeldaswordskills_remastered.chamber.hint.cistern"))),
                        "B3 expected exactly one receding-water hint: " + hints);
            } finally {
                level().players().remove(witness);
            }
            assertCistern(h, c, mirror, false, true);
            well(4, true, false);
            well(26, true, false);
            walk(7, 25, 4, 5, 11);
            blocked(7, 15, 11, 24, 11);
            upperLandings(4, true);
            upperLandings(26, false);
            hook(5, mirror ? 5 : 6, 15, 10, 19);
            walk(7, 5, 19, 4, 21);
            blocked(7, 4, 21, 10, 26);
            song(4, 7, 21, ZSSContentIds.TIME);
            walk(7, 4, 21, 10, 26);
            passable(10, 8, 23, false);
            song(10, 7, 26, ZSSContentIds.TIME);
            shoot(10, 7, 26, 10, 18);
            BlockPos first = at(6, 8, 25), second = at(10, 4, 14);
            walk(7, 10, 26, 6, 24);
            walk(7, 6, 24, 5, 19);
            walk(7, 10, 26, 2, 27);
            passable(1, 7, 27, false);
            blocked(7, 10, 26, 20, 26);
            swimBack(5);
            walk(7, 5, 11, 15, 12);
            walk(3, 15, 15, 17, 8);
            blocked(3, 17, 8, 17, 6);
            unlock(first, 17, 7, -1);
            if (!level().getBlockState(at(17, 4, 5)).getValue(MechanismBlocks.TimeBlock.ETHEREAL)) {
                blocked(3, 17, 6, 14, 4);
                song(17, 3, 6, ZSSContentIds.TIME);
            }
            walk(3, 17, 6, 14, 4);
            h.assertTrue(level().isEmptyBlock(second), "B3 key two available before blue drainage");
            blocked(3, 15, 10, 10, 15);
            pump(14, 3, 14, 4);
            well(4, false, true);
            well(26, true, false);
            upperLandings(4, true);
            upperLandings(26, false);
            passable(20, 3, 12, false);
            walk(3, 14, 4, 5, 19);
            walk(3, 5, 19, 10, 19);
            for (int x = 4; x <= 10; x++) passable(x, 3, 19, true);
            blocked(3, 5, 19, 5, 23);
            blocked(3, 5, 19, 15, 24);
            hook(5, 3, 15, 10, 19);
            walk(7, 5, 19, 4, 21);
            if (!level().getBlockState(at(10, 4, 17)).getValue(MechanismBlocks.TimeBlock.ETHEREAL)) {
                song(10, 3, 19, ZSSContentIds.TIME);
            }
            walk(3, 10, 19, 10, 15);
            passable(10, 3, 12, false);
            player.setPos(Vec3.atBottomCenterOf(at(10, 3, 15)));
            assertRawSightline(h, level(), player, player.blockPosition(), second, "B3 second key");
            useBlock(level(), at(9, 4, 14), player);
            settle();
            walk(3, 10, 15, 20, 14);
            blocked(3, 20, 14, 20, 19);
            unlock(second, 20, 15, 1);
            walk(3, 20, 16, 20, 19);
            if (!level().getBlockState(at(17, 4, 19)).getValue(MechanismBlocks.TimeBlock.ETHEREAL)) {
                song(20, 3, 19, ZSSContentIds.TIME);
            }
            passable(22, 3, 17, false);
            passable(24, 8, 12, false);
            shoot(20, 3, 19, 13, 19);
            walk(3, 20, 19, 22, 17);
            ascend(22, 17, 0, -1);
            walk(7, 22, 12, 24, 11);
            for (int x = 19; x <= 28; x++) {
                for (int z = 8; z <= 11; z++) {
                    passable(x, 7, z, true);
                    passable(x, 8, z, true);
                }
            }
            walk(7, 19, 4, 28, 4);
            passable(23, 8, 15, false);
            upperLandings(26, true);
            passable(25, 3, 12, false);
            swimBack(26);
            walk(7, 26, 11, 15, 12);
            hook(15, 3, 16, 9, 11);
            walk(7, 15, 11, 26, 11);
            assertRawSightline(h, level(), player, at(26, 7, 11), at(26, 10, 19), "B3 gold target from entry");
            hook(26, mirror ? 6 : 5, 15, 10, 19);
            walk(7, 26, 19, 26, 21);
            blocked(7, 20, 26, 10, 26);
            song(26, 7, 21, ZSSContentIds.TIME);
            walk(7, 26, 21, 20, 26);
            song(20, 7, 26, ZSSContentIds.TIME);
            shoot(20, 7, 26, 20, 18);
            walk(7, 20, 26, 10, 26);
            for (int x = 2; x <= 12; x++) {
                for (int z = 26; z <= 28; z++) {
                    passable(x, 7, z, true);
                    passable(x, 8, z, true);
                }
            }
            passable(1, 7, 27, false);
            passable(15, 8, 22, false);
            shoot(10, 7, 26, 10, 18);
            song(10, 7, 26, ZSSContentIds.TIME);
            passable(15, 8, 22, false);
            song(20, 7, 26, ZSSContentIds.TIME);
            shoot(15, 7, 26, 15, 19);
            walk(7, 15, 26, 1, 27);
            passable(19, 3, 22, false);
            passable(-6, 4, 24, true);
            passable(-3, 3, 24, false);
            h.assertTrue(level().getBlockState(at(1, 10, 27)).is(Blocks.SEA_LANTERN), "B3 gold pump lamp off");
            assertVisible(h, level(), player, at(15, 7, 26), at(1, 10, 27), "B3 gold stair lintel");
            // The crest is within earshot of both the gallery and the crystal room.
            song(2, 7, 26, ZSSContentIds.STORMS);
            song(-4, 3, 23, ZSSContentIds.STORMS);
            passable(-3, 3, 24, false);
            h.assertTrue(level().isEmptyBlock(at(-6, 2, 26)), "B3 pump triggered through a wall");
            ascend(-4, 26, 1, 0);
            ascend(-4, 27, 1, 0);
            walk(3, -4, 27, -4, 26);
            walk(2, -7, 26, -5, 25);
            blocked(3, -3, 25, -3, 23);
            assertRawSightline(h, level(), player, at(-6, 2, 26), at(-6, 5, 24), "B3 priming crest");
            // Play from the gold rim in one layout and the far dry corner in the other.
            if (mirror) song(-9, 3, 28, ZSSContentIds.STORMS);
            else song(-4, 3, 25, ZSSContentIds.STORMS);
            passable(-3, 3, 24, true);
            h.assertTrue(level().isEmptyBlock(at(-4, 3, 25)), "B3 water spilled onto the gold rim");
            for (int x = -7; x <= -5; x++) {
                for (int z = 25; z <= 26; z++) {
                    h.assertTrue(level().getFluidState(at(x, 2, z)).isSource(), "Dry B3 priming basin");
                }
            }
            walk(3, -3, 25, -8, 22);
            well(26, true, false);
            passable(6, 3, 21, false);
            pump(-8, 21, -8, 22);
            well(26, false, true);
            upperLandings(26, true);
            hook(26, 3, 15, 10, 19);
            walk(7, 26, 19, 26, 21);
            walk(3, -8, 22, 5, 19);
            walk(3, 5, 19, 26, 11);
            walk(3, 26, 11, 15, 24);
            walk(3, 15, 24, mirror ? 19 : 11, 24);
            walk(3, 15, 24, 21, 25);
            blocked(3, 21, 25, 25, 25);
            song(21, 3, 25, ZSSContentIds.LULLABY);
            walk(3, 21, 25, 25, 25);
            loot(15, 27, PuzzleChamberTheme.TIME_CORRIDOR.lootTable());
            loot(26, 25, DungeonLootTables.PUZZLE_BONUS_CACHE);
            song(15, 3, 15, ZSSContentIds.STORMS);
            song(-6, 2, 26, ZSSContentIds.STORMS);
            h.assertTrue(level().isEmptyBlock(at(-6, 2, 26)), "Solved B3 priming basin refilled");
            assertCistern(h, c, mirror, false, true);
            well(4, false, true);
            well(26, false, true);
            walk(3, 26, 11, 15, 24);
            for (BlockPos key : List.of(first, second)) {
                h.assertTrue(((ChestBlockEntity) level().getBlockEntity(key)).isEmpty(), "B3 duplicated a key");
            }
        }

        private void loot(int x, int z, ResourceLocation table) {
            BlockPos chest = at(x, 4, z);
            h.assertTrue(level().getBlockEntity(chest) instanceof ChestBlockEntity box
                            && table.toString().equals(box.saveWithoutMetadata().getString("LootTable"))
                            && level().isEmptyBlock(chest.above()), "Wrong or blocked B3 reward at " + chest);
        }
    }

    private static void performOcarinaSong(FakePlayer player, BlockPos stand, SongDefinition song) {
        player.setPos(Vec3.atBottomCenterOf(stand));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.OCARINA_OF_TIME.get()));
        var data = ZSSCapabilities.get(player).orElseThrow(IllegalStateException::new);
        data.learnSong(song.id());
        SongService.begin(player, data, false);
        song.notes().forEach(note -> SongService.note(player, data, note, 0));
    }

    private static void assertCistern(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirror, boolean wet, boolean upperOpen) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getBlockState(canvas.toWorld(15, 6, 12)).getValue(PuzzleMechanismBlocks.AncientCrest.ACTIVE) == wet,
                "B3 crest disagrees with the local intake");
        if (upperOpen) {
            for (BlockPos local : BlockPos.betweenClosed(14, 3, 12, 16, 5, 12)) {
                BlockPos p = toWorld(canvas, local);
                var state = level.getBlockState(p);
                helper.assertTrue(state.is(ZSSRegistries.PUZZLE_GATE.get())
                                && state.getCollisionShape(level, p).isEmpty() == !wet,
                        "B3 bottom entrance must close only while full at " + local);
            }
        }
        for (int y = 7; y <= 9; y++) {
            BlockPos gate = canvas.toWorld(15, y, 12);
            helper.assertTrue(level.getBlockState(gate).getCollisionShape(level, gate).isEmpty() == upperOpen,
                    "B3 upper landing must stay open after activation");
        }
        for (BlockPos local : BlockPos.betweenClosed(13, 3, 13, 17, 6, 17)) {
            BlockPos pos = toWorld(canvas, local);
            var state = level.getBlockState(pos);
            if (local.getY() == 3 && local.getX() == (mirror ? 17 : 13) && local.getZ() >= 14 && local.getZ() <= 16) {
                helper.assertTrue(state.isCollisionShapeFullBlock(level, pos), "Missing B3 landing shelf at " + local);
            } else {
                helper.assertTrue(wet ? state.is(Blocks.WATER) && state.getFluidState().isSource() : state.isAir(),
                        "B3 central well has incorrect water at " + local);
            }
        }
    }

    private static void assertSundial(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirror, boolean day) {
        ServerLevel level = helper.getLevel();
        BlockPos crest = mirror ? TimeCorridorBuilder.V1_B2_SOLAR_CREST : TimeCorridorBuilder.V0_B2_SOLAR_CREST;
        helper.assertTrue(level.getBlockState(toWorld(canvas, crest)).getValue(PuzzleMechanismBlocks.AncientCrest.ACTIVE) == day,
                "B2 crest disagrees with the clock at " + level.getDayTime());
        int solarX = mirror ? 9 : 21;
        for (int x : new int[]{9, 21}) {
            boolean open = (x == solarX) == day;
            for (int y = 14; y <= 16; y++) {
                for (int z = 14; z <= 16; z++) {
                    BlockPos pos = canvas.toWorld(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    helper.assertTrue(state.is(ZSSRegistries.PUZZLE_GATE.get())
                                    && state.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == open
                                    && state.getCollisionShape(level, pos).isEmpty() == open,
                            "B2 wing gate at " + pos + " disagrees with the clock at " + level.getDayTime());
                }
            }
        }
    }

    private static void verifyTimeGateChimes(GameTestHelper helper, PuzzleChamberCanvas canvas, BlockPos crystal) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = canvas.toWorld(15, 13, 7);
        var controller = (PuzzleControllerBlockEntity) level.getBlockEntity(pos);
        List<BlockPos> chimes = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> capture = event -> {
            if (event.getLevel() == level && event.getSound() != null
                    && event.getSound().value() == ZSSRegistries.SECRET_MEDLEY.get()) {
                chimes.add(BlockPos.containing(event.getPosition()));
            }
        };
        MinecraftForge.EVENT_BUS.addListener(capture);
        try {
            for (int cycle = 0; cycle < 2; cycle++) {
                controller.evaluate(level);
                PuzzleMechanismBlocks.CrystalSwitch.toggle(level, crystal, level.getBlockState(crystal));
                assertTimeExitGate(helper, canvas, false);
                helper.assertTrue(chimes.isEmpty(), "B2 initial state or closing played a success sound");
                PuzzleMechanismBlocks.CrystalSwitch.toggle(level, crystal, level.getBlockState(crystal));
                assertTimeExitGate(helper, canvas, true);
                helper.assertTrue(chimes.equals(List.of(canvas.toWorld(15, 16, 7))),
                        "B2 opening must play once at the gate center, heard " + chimes);
                chimes.clear();
                controller.load(controller.saveWithoutMetadata());
                controller.evaluate(level);
                assertTimeExitGate(helper, canvas, true);
                helper.assertTrue(chimes.isEmpty(), "B2 gate replayed its chime after reload");
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(capture);
        }
    }

    private static void assertTimeExitGate(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean open) {
        var level = helper.getLevel();
        for (int x = 13; x <= 17; x++) {
            for (int y = 14; y <= 18; y++) {
                BlockPos pos = canvas.toWorld(x, y, 7);
                BlockState state = level.getBlockState(pos);
                helper.assertTrue(state.is(ZSSRegistries.PUZZLE_GATE.get())
                                && state.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == open
                                && state.getCollisionShape(level, pos).isEmpty() == open,
                        "B2 exit gate at " + pos + " should be " + (open ? "open" : "closed"));
            }
        }
    }

    private static void assertTimeClearance(GameTestHelper helper, PuzzleChamberCanvas canvas, BlockPos local) {
        var level = helper.getLevel();
        BlockPos feet = toWorld(canvas, local);
        helper.assertTrue(!level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
                        && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty(),
                "Time Corridor has no walkable passage at " + local);
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 160)
    public static void strengthTrialPegHeightsStoneCrossingAndTitanVault(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        int surfaceRelY = PuzzleChamberTheme.STRENGTH_TRIAL.height() + PuzzleChamberTheme.STRENGTH_TRIAL.surfaceDepth();
        PuzzleChamberCanvas canvas = buildOverworld(level, origin, PuzzleChamberTheme.STRENGTH_TRIAL, 0, 0, Rotation.COUNTERCLOCKWISE_90, surfaceRelY);

        assertCleanEventDungeon(helper, level, canvas, 31, 31, 31, "StrengthTrial v0");
        assertSinglePostGameHeavySeal(helper, level, canvas, StrengthTrialBuilder.V0_B3_TITAN_HEAVY_LOWER, "StrengthTrial v0");

        FakePlayer player = fakePlayer(level, "strength_solver");
        player.getAbilities().instabuild = false;
        ItemStack woodHammer = new ItemStack(ZSSRegistries.getItem("wooden_hammer"));
        ItemStack skullHammer = new ItemStack(ZSSRegistries.getItem("skull_hammer"));
        ItemStack megatonHammer = new ItemStack(ZSSRegistries.getItem("megaton_hammer"));

        solveStrengthTrial(helper, canvas, player, false);

        // The optional B2 alcove requires a final Megaton Hammer strike on the recessed peg.
        BlockPos shatterPeg = toWorld(canvas, StrengthTrialBuilder.V0_B2_SHATTER_PEG);
        BlockPos b2BonusGate = toWorld(canvas, StrengthTrialBuilder.V0_B2_BONUS_GATE);
        drivePeg(player, woodHammer, shatterPeg, 3);
        helper.assertTrue(!level.getBlockState(b2BonusGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "B2 Bonus Gate opened prematurely before shattering peg");
        useForgeTool(player, skullHammer, shatterPeg);
        helper.assertTrue(level.getBlockState(shatterPeg).is(ZSSRegistries.PEG_WOODEN.get())
                        && !level.getBlockState(b2BonusGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "Skull Hammer bypassed the B2 bonus requirement");
        useForgeTool(player, megatonHammer, shatterPeg);
        helper.assertTrue(level.getBlockState(b2BonusGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && level.getBlockState(toWorld(canvas, StrengthTrialBuilder.V0_B2_BONUS_CHEST)).is(Blocks.CHEST),
                "Shattering B2 Peg did not open Bonus Gate");

        BlockPos heavyLower = toWorld(canvas, StrengthTrialBuilder.V0_B3_TITAN_HEAVY_LOWER);
        helper.assertTrue(!ZSSBlockInteractions.smash(level, heavyLower, player, skullHammer,
                        ZSSBlockInteractions.Weight.MEDIUM, Direction.WEST).consumesAction(),
                "Skull Hammer must NOT smash post-game HEAVY_BLOCK");
        helper.assertTrue(ZSSBlockInteractions.smash(level, heavyLower, player, megatonHammer,
                        ZSSBlockInteractions.Weight.VERY_HEAVY, Direction.WEST).consumesAction()
                        && level.getBlockState(toWorld(canvas, StrengthTrialBuilder.V0_B3_TITAN_CHEST)).is(Blocks.CHEST),
                "Megaton Hammer must smash post-game HEAVY_BLOCK revealing Titan Vault chest");
        helper.succeed();
    }

    private static void solveStrengthTrial(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player,
                                           boolean mirrored) {
        ServerLevel level = helper.getLevel();
        ItemStack hammer = new ItemStack(ZSSRegistries.getItem("wooden_hammer"));
        BlockPos descent = toWorld(canvas, StrengthTrialBuilder.B1_DESCENT_GATE);
        BlockPos socket = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B1_SOCKET : StrengthTrialBuilder.V0_B1_SOCKET);
        helper.assertTrue(socket.getY() == descent.getY() && level.getBlockState(descent).is(ZSSRegistries.PUZZLE_GATE.get()),
                "B1 needs a raised socket and a keyless descent");
        level.setBlockAndUpdate(socket.above(), Blocks.COBBLESTONE.defaultBlockState());
        helper.assertTrue(!level.getBlockState(socket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                "B1 socket accepted cobblestone");
        level.removeBlock(socket.above(), false);
        BlockPos stone = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B1_LIGHT_BLOCK : StrengthTrialBuilder.V0_B1_LIGHT_BLOCK);
        if (mirrored) {
            moveForgeStone(helper, player, stone, socket);
            helper.assertTrue(!gateOpen(level, descent), "B1 opened for a weight alone");
            useForgeTool(player, new ItemStack(ZSSRegistries.getItem("silver_gauntlets")), socket.above());
            helper.assertTrue(!level.getBlockState(socket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                    "B1 still detected the removed stone");
        }

        List<BlockPos> pegs = mirrored ? StrengthTrialBuilder.V1_B1_PEGS : StrengthTrialBuilder.V0_B1_PEGS;
        Direction front = canvas.rotation().rotate(Direction.SOUTH);
        int heights = 0;
        for (BlockPos peg : pegs) {
            BlockPos mark = canvas.toWorld(peg.getX(), 23, 7);
            int height = readPegGauge(helper, mark, front);
            heights |= 1 << height;
            drivePeg(player, hammer, toWorld(canvas, peg), 4 - height);
            helper.assertTrue(!gateOpen(level, descent), "B1 opened without a stone on the socket");
        }
        helper.assertTrue(heights == 0b11110, "B1 must teach all four heights, including an untouched peg");
        BlockPos first = toWorld(canvas, pegs.get(0));
        if (mirrored) {
            // Let a peg rise before replacing the stone. Neither half may latch in isolation.
            level.getBlockState(first).tick(level, first, level.random);
            ItemStack held = player.getInventory().items.stream()
                    .filter(s -> s.is(ZSSRegistries.getItem("held_block"))).findFirst().orElseThrow().split(1);
            useForgeTool(player, held, socket);
            helper.assertTrue(level.getBlockState(socket).getValue(MechanismBlocks.WeightSocket.ACTIVE)
                            && !gateOpen(level, descent), "B1 retained a stale peg solution");
            drivePeg(player, hammer, first, 1);
        } else {
            moveForgeStone(helper, player, stone, socket);
        }
        helper.assertTrue(gateOpen(level, descent), "B1 failed to open with matching pegs and a stone");
        level.getBlockState(first).tick(level, first, level.random);
        level.removeBlock(socket.above(), false);
        for (BlockPos peg : pegs) readPegGauge(helper, canvas.toWorld(peg.getX(), 23, 7), front);
        int wallStart = mirrored ? 18 : 2;
        for (BlockPos local : BlockPos.betweenClosed(wallStart, 22, 2, wallStart + 10, 22, 8)) {
            BlockPos floor = toWorld(canvas, local);
            helper.assertTrue(level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP),
                    "Hole in the floor beneath the B1 clue wall at " + local);
        }
        for (BlockPos local : BlockPos.betweenClosed(2, 23, 2, 28, 28, 28)) {
            BlockPos pos = toWorld(canvas, local);
            BlockState state = level.getBlockState(pos);
            boolean mainGate = local.getZ() == 21 && local.getY() <= 25 && Math.abs(local.getX() - 15) <= 1;
            helper.assertTrue(mainGate ? gateOpen(level, pos) : !state.is(ZSSRegistries.PUZZLE_GATE.get()),
                    "B1 has an extra gate or the descent reclosed at " + local);
            helper.assertTrue(!state.is(ZSSRegistries.DUNGEON_IRON_DOOR.get()) && !state.is(Blocks.CHEST),
                    "B1 should have no lock or side chest at " + local);
            if (local.getX() < wallStart || local.getX() > wallStart + 10) continue;
            boolean flank = mirrored ? local.getX() >= 27 : local.getX() <= 3;
            if (local.getZ() < 7 || (local.getZ() == 7 && flank)) {
                helper.assertTrue((state.is(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get())
                                || state.is(ZSSRegistries.SECRET_STONE_COBBLESTONE.get()))
                                && state.getValue(MechanismBlocks.SecretStone.UNBREAKABLE),
                        "Missing B1 masonry behind or beside the slots at " + local);
            } else if (local.getZ() == 8 && flank) {
                helper.assertTrue(state.isAir(), "Protruding wall beside B1 clues at " + local);
            }
        }

        // Follow the actual firing line instead of calling CrystalSwitch.toggle directly.
        BlockPos hall = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B2_SOCKET_EAST : StrengthTrialBuilder.V0_B2_SOCKET_WEST);
        BlockPos wing = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B2_SOCKET_WEST : StrengthTrialBuilder.V0_B2_SOCKET_EAST);
        helper.assertTrue(hall.getY() == canvas.toWorld(15, 13, 23).getY() && wing.getY() == hall.getY(),
                "Both B2 sockets must stand on the floor");
        BlockPos shutter = canvas.toWorld(mirrored ? 9 : 21, 14, 12);
        BlockPos gate = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B2_ALCOVE_GATE : StrengthTrialBuilder.V0_B2_ALCOVE_GATE);
        BlockPos key = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B2_KEY_CHEST : StrengthTrialBuilder.V0_B2_KEY_CHEST);
        BlockPos target = toWorld(canvas, mirrored ? StrengthTrialBuilder.V1_B2_CRYSTAL : StrengthTrialBuilder.V0_B2_CRYSTAL);
        BlockPos stand = canvas.toWorld(mirrored ? 13 : 17, 13, 12);
        Vec3 eye = Vec3.atBottomCenterOf(stand).add(0, 1.62, 0);
        ClipContext aim = new ClipContext(eye, Vec3.atCenterOf(target), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        helper.assertTrue(level.clip(aim).getBlockPos().equals(shutter), "B2 aims through a closed shutter before the lift");
        drivePeg(player, hammer, canvas.toWorld(15, 13, 18), 3);
        moveForgeStone(helper, player, canvas.toWorld(15, 13, 23), hall);
        BlockHitResult hit = level.clip(aim);
        helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target)
                        && eye.distanceTo(hit.getLocation()) > 5 && eye.distanceTo(hit.getLocation()) < 12
                        && !level.getBlockState(gate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "B2 front weight should expose a distant crystal but keep the wing shut");
        level.getBlockState(target).onProjectileHit(level, level.getBlockState(target), hit,
                new net.minecraft.world.entity.projectile.Arrow(level, player));
        helper.assertTrue(level.getBlockState(gate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && !level.getBlockState(key).is(Blocks.CHEST),
                "B2 shot must open the wing without granting the key");
        moveForgeStone(helper, player, canvas.toWorld(mirrored ? 5 : 25, 13, 14), wing);
        helper.assertTrue(level.getBlockState(canvas.toWorld(mirrored ? 19 : 11, 13, 24))
                        .getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) && level.isEmptyBlock(key.above()),
                "Both weights must unlock the recess by the arrival stairs and leave its chest clear");
        assertKeyChestAndUnlockDoor(helper, level, player, key, toWorld(canvas, StrengthTrialBuilder.V0_B2_DOOR), "StrengthTrial B2");

        solveFoundryCrossing(helper, canvas, player, hammer, mirrored);
    }

    private static boolean gateOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ZSSRegistries.PUZZLE_GATE.get()) && state.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN);
    }

    private static int readPegGauge(GameTestHelper helper, BlockPos base, Direction front) {
        ServerLevel level = helper.getLevel();
        int height = 0;
        for (int dy = 0; dy < 6; dy++) {
            BlockPos mark = base.above(dy);
            BlockState state = level.getBlockState(mark);
            if (dy < 4 && dy == height && state.is(Blocks.CHISELED_DEEPSLATE)) height++;
            else helper.assertTrue(state.isAir() && !level.isEmptyBlock(mark.relative(front.getOpposite())),
                    "Expected a one-block recess above the B1 pillar at " + mark);
            helper.assertTrue(level.isEmptyBlock(mark.relative(front)), "Protruding peg gauge at " + mark);
            for (Direction side : List.of(front.getClockWise(), front.getCounterClockWise())) {
                BlockPos divider = mark.relative(side);
                helper.assertTrue(level.getBlockState(divider).is(dy == 0 || dy == 5
                                ? ZSSRegistries.SECRET_STONE_COBBLESTONE.get() : ZSSRegistries.SECRET_STONE_STONE_BRICKS.get())
                                && level.isEmptyBlock(divider.relative(front)), "Missing or protruding divider at " + divider);
            }
        }
        helper.assertTrue(height > 0, "No visible target at " + base);
        return height;
    }

    private static void assertMagmaGauges(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirrored) {
        ServerLevel level = helper.getLevel();
        Direction front = canvas.rotation().rotate(mirrored ? Direction.EAST : Direction.WEST);
        int shrineX = mirrored ? 8 : 22;
        for (BlockPos base : List.of(canvas.toWorld(shrineX, 3, 12), canvas.toWorld(shrineX, 3, 16))) {
            helper.assertTrue(level.getBlockState(base).is(Blocks.SHROOMLIGHT),
                    "Missing one-block shroomlight mark for the rusty peg at " + base);
            for (int dy = 0; dy <= 4; dy++) {
                BlockPos pos = base.above(dy);
                helper.assertTrue(level.isEmptyBlock(pos.relative(front)), "Protruding peg marker at " + pos);
                if (dy == 0) continue;
                BlockState wall = level.getBlockState(pos);
                helper.assertTrue(wall.getBlock() instanceof MechanismBlocks.SecretStone,
                        "Expected a plain secret stone above the peg marker at " + pos);
            }
        }
    }

    private static void solveFoundryCrossing(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player,
                                              ItemStack hammer, boolean mirrored) {
        new FoundryRun(helper, canvas, player, mirrored).solve(hammer);
    }

    /** Positions on the route denote the supporting block, including fractional peg tops. */
    private record FoundryRun(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player, boolean mirrored) {
        private BlockPos at(int x, int y, int z) {
            return canvas.toWorld(mirrored ? 30 - x : x, y, z);
        }

        private void solve(ItemStack hammer) {
            ServerLevel level = helper.getLevel();
            ItemStack glove = new ItemStack(ZSSRegistries.getItem("silver_gauntlets"));
            BlockPos door = at(7, 3, 24);
            player.getInventory().clearContent();
            BlockPos chest = at(25, 5, 5);
            BlockPos bridge = at(13, 5, 10);
            BlockPos bolt = at(13, 7, 7);
            BlockPos back = at(10, 5, 14);
            BlockPos out = at(19, 5, 14);
            BlockPos ram = at(20, 8, 8);
            BlockPos hub = at(20, 5, 10);
            BlockPos channel = at(13, 2, 10);
            BlockPos exit = at(4, 5, 15);
            BlockPos takeoff = at(7, 5, 10);
            BlockPos start = at(5, 5, 11);
            assertLockedDungeonDoor(helper, level, door, "Foundry");
            BlockPos local = new BlockPos(mirrored ? 28 : 2, 3, 11);
            for (BlockPos pit : List.of(new BlockPos(12, 3, 10), new BlockPos(13, 3, 11), new BlockPos(22, 3, 11),
                    new BlockPos(15, 3, 12), new BlockPos(13, 3, 14), new BlockPos(4, 3, 15),
                    new BlockPos(4, 3, 20), new BlockPos(21, 3, 14))) {
                BlockPos fall = mirrored ? new BlockPos(30 - pit.getX(), 3, pit.getZ()) : pit;
                helper.assertTrue(canWalk(level, canvas, local, fall), "Isolated fall at " + pit);
            }
            helper.assertTrue(!canWalk(level, canvas, local, new BlockPos(mirrored ? 24 : 6, 3, 24)),
                    "The trench floor bypasses the crossing into the door hall");
            int stones = 0;
            for (BlockPos pos : BlockPos.betweenClosed(2, 2, 2, 28, 9, 28)) {
                BlockState state = level.getBlockState(toWorld(canvas, pos));
                if (state.is(ZSSRegistries.LIGHT_BLOCK.get())) stones++;
                helper.assertTrue(!state.is(ZSSRegistries.PUZZLE_GATE.get()) && !state.is(Blocks.CUT_COPPER),
                        "Extra gate or copper on the foundry course at " + pos);
                if (pos.getZ() < 19) {
                    helper.assertTrue(!state.is(Blocks.GILDED_BLACKSTONE), "Gilded trail marker on the course at " + pos);
                }
            }
            helper.assertTrue(stones == 2, "Expected only the two working stones, found " + stones);
            ChestBlockEntity box = (ChestBlockEntity) level.getBlockEntity(chest);
            helper.assertTrue(box != null && box.getItem(13).is(ZSSRegistries.getItem("small_key"))
                            && box.getItem(13).getCount() == 1 && level.isEmptyBlock(chest.above()),
                    "The key must already be in a real chest before any interaction");

            walk(at(5, 2, 7), start);
            BlockPos first = at(6, 6, 11);
            useForgeTool(player, new ItemStack(ZSSRegistries.getItem("megaton_hammer")), first);
            use(glove, start, first, null);
            walk(start, at(5, 5, 10), takeoff);
            BlockPos stone = place(takeoff, at(10, 5, 9), Direction.SOUTH);
            checkTread(bridge, true);
            checkTread(back, false);
            checkTread(out, false);
            jump(takeoff, stone, bridge, at(16, 5, 10));

            walk(at(16, 5, 10), hub);
            for (int hit = 0; hit < 3; hit++) use(hammer, hub, ram, Direction.DOWN);
            checkTread(bolt, true);

            // The window shows the back of the very chest we will open later.
            BlockPos window = at(23, 3, 5);
            walk(hub, at(20, 5, 5), window);
            helper.assertTrue(ray(window, Vec3.atCenterOf(chest)).getBlockPos().equals(at(24, 5, 5))
                            && level.getBlockState(at(24, 5, 5)).is(ZSSRegistries.SEALED_GLASS.get())
                            && level.getBlockState(chest).getValue(net.minecraft.world.level.block.ChestBlock.FACING)
                                    == canvas.rotation().rotate(mirrored ? Direction.WEST : Direction.EAST),
                    "The glass must block access from the upper gallery");
            BlockPos fork = at(13, 3, 4);
            BlockPos pedestal = at(11, 3, 4);
            BlockPos stairs = at(13, 5, 6);
            walk(window, at(23, 3, 3), at(13, 3, 3), fork, stairs);
            moveToward(at(13, 5, 7), 4);
            helper.assertTrue(!player.blockPosition().equals(at(13, 6, 7)), "Walked through the loaded bolt");
            walk(stairs, fork, pedestal);
            use(glove, pedestal, at(10, 5, 4), null);
            checkTread(bolt, false);
            level.getBlockState(ram).tick(level, ram, level.random);
            walk(pedestal, fork, at(13, 5, 9), bridge);
            use(glove, bridge, stone, null);
            checkTread(bridge, false);
            player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -3, 0));
            helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(channel.above())) < 0.01
                            && level.noCollision(player), "The collapsing tread did not drop the player into the channel");

            // Set the first weight from below. The socket is too high to
            // climb directly, so go back under the platform and cross the peg.
            BlockPos below = at(13, 2, 12);
            walk(channel, below);
            BlockPos homeStone = place(below, at(13, 4, 15), Direction.NORTH);
            checkTread(back, true);
            checkTread(out, false);
            checkTread(exit, false);
            walk(below, at(8, 2, 12));
            returnToStart();
            walk(at(4, 5, 12), at(7, 5, 12), at(7, 5, 14));
            jump(at(7, 5, 14), back, homeStone);
            BlockPos wingStone = place(homeStone, at(16, 4, 13), Direction.SOUTH);
            checkTread(out, true);
            BlockPos turn = at(22, 5, 14);
            jump(homeStone, wingStone, out, turn);
            BlockPos lockSide = at(26, 4, 5);
            walk(turn, at(22, 5, 16), at(26, 5, 16), lockSide);
            helper.assertTrue(level.getBlockEntity(chest) == box
                            && ray(lockSide, Vec3.atCenterOf(chest)).getBlockPos().equals(chest),
                    "The key wing must lead to the original chest from the latch side");
            ItemStack key = box.removeItem(13, 1);
            walk(lockSide, at(26, 5, 16), at(22, 5, 16), turn);
            jump(turn, out, wingStone, homeStone);
            use(glove, homeStone, wingStone, null);
            checkTread(out, false);
            checkTread(back, true);
            checkTread(exit, false);
            BlockPos last = at(7, 2, 16);
            if (mirrored) {
                jump(homeStone, back);
                use(glove, back, homeStone, null);
                player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -3, 0));
                helper.assertTrue(player.blockPosition().equals(at(10, 3, 14)), "Retrieving the stone left the tread raised");
                walk(at(10, 2, 14), at(8, 2, 14));
            } else {
                walk(homeStone, at(11, 2, 14));
                use(glove, at(11, 2, 14), homeStone, null);
                walk(at(11, 2, 14), at(8, 2, 14));
            }
            checkTread(back, false);
            walk(at(8, 2, 14), at(8, 2, 16), last);
            BlockPos lowSocket = at(6, 4, 14);
            BlockPos finalWeight = place(last, lowSocket, Direction.SOUTH);
            helper.assertTrue(level.isEmptyBlock(finalWeight.below())
                            && level.getBlockState(finalWeight.below(2)).isFaceSturdy(level, finalWeight.below(2), Direction.UP),
                    "The exit counterweight must hang one clear block above the floor");
            checkTread(exit, true);
            use(glove, last, finalWeight, null);
            checkTread(exit, false);
            player.getAbilities().instabuild = mirrored;
            place(last, lowSocket, Direction.SOUTH);
            player.getAbilities().instabuild = false;
            checkTread(exit, true);
            walk(last, at(8, 2, 16), at(8, 2, 12));
            returnToStart();
            jump(at(4, 5, 12), exit);
            BlockPos step = place(exit, at(5, 5, 18), mirrored ? Direction.EAST : Direction.WEST);
            helper.assertTrue(player.getInventory().items.stream().noneMatch(s -> s.is(ZSSRegistries.getItem("held_block"))),
                    "The stone was duplicated on placement");
            jump(exit, step, at(4, 5, 21));
            walk(at(4, 5, 21), at(4, 2, 25), at(6, 2, 25), at(6, 2, 24));
            assertLockedDungeonDoor(helper, level, door, "Foundry");
            player.setItemInHand(InteractionHand.MAIN_HAND, key);
            useBlock(level, door, player);
            helper.assertTrue(level.getBlockState(door).getValue(DungeonIronDoorBlock.OPEN)
                            && player.getMainHandItem().isEmpty() && level.getBlockState(at(15, 4, 25)).is(Blocks.CHEST)
                            && ((ChestBlockEntity) level.getBlockEntity(chest)).getItem(13).isEmpty(),
                    "The door must consume the only key");
        }

        private void returnToStart() {
            walk(at(8, 2, 12), at(2, 2, 12), at(2, 2, 8), at(3, 2, 8));
            jump(at(3, 2, 8), at(4, 3, 8));
            walk(at(4, 3, 8), at(4, 5, 12));
        }

        private void moveToward(BlockPos target, int steps) {
            Vec3 delta = Vec3.atBottomCenterOf(target).subtract(player.position()).multiply(1, 0, 1).scale(1.0 / steps);
            for (int step = 0; step < steps; step++) {
                player.move(net.minecraft.world.entity.MoverType.SELF, delta.add(0, -0.5, 0));
            }
            // A wooden peg sits 3/16 below a full tread. Allow the fall to finish
            // after the trailing edge clears the high stone on the return trip.
            player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -1.25, 0));
        }

        /** Walk the actual stair and corridor collisions instead of teleporting between rooms. */
        private void walk(BlockPos... supports) {
            stand(supports[0]);
            player.setOnGround(true);
            for (int i = 1; i < supports.length; i++) {
                BlockPos target = supports[i];
                int steps = 4 * (Math.abs(target.getX() - supports[i - 1].getX())
                        + Math.abs(target.getZ() - supports[i - 1].getZ()));
                moveToward(target, steps);
                Vec3 foot = Vec3.atBottomCenterOf(target)
                        .add(0, helper.getLevel().getBlockState(target).getCollisionShape(helper.getLevel(), target).max(Direction.Axis.Y), 0);
                helper.assertTrue(player.position().distanceTo(foot) < 0.01,
                        "Walk from " + supports[i - 1] + " to " + target + " stopped at " + player.position());
            }
        }

        private void checkTread(BlockPos peg, boolean extended) {
            ServerLevel level = helper.getLevel();
            BlockState state = level.getBlockState(peg);
            helper.assertTrue(state.is(ZSSRegistries.PEG_WOODEN.get())
                            && state.getCollisionShape(level, peg).isEmpty() != extended,
                    "Wrong peg extension at " + peg + ", expected extended=" + extended);
        }

        private BlockPos place(BlockPos from, BlockPos socket, Direction face) {
            ItemStack stone = player.getInventory().items.stream()
                    .filter(s -> s.is(ZSSRegistries.getItem("held_block"))).findFirst().orElseThrow().split(1);
            use(stone, from, socket, face);
            BlockPos step = socket.relative(canvas.rotation().rotate(face));
            helper.assertTrue(MechanismBlocks.Heavy.isPuzzleStone(helper.getLevel().getBlockState(step))
                            && helper.getLevel().getBlockState(socket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                    "Missing active stepping stone at " + socket);
            return step;
        }

        private Vec3 stand(BlockPos support) {
            ServerLevel level = helper.getLevel();
            var shape = level.getBlockState(support).getCollisionShape(level, support);
            helper.assertTrue(!shape.isEmpty(), "No foothold at " + support);
            Vec3 pos = Vec3.atBottomCenterOf(support).add(0, shape.max(Direction.Axis.Y), 0);
            player.setPos(pos);
            helper.assertTrue(level.noCollision(player) && !level.noCollision(player.getBoundingBox().move(0, -0.01, 0)),
                    "Invalid landing at " + support);
            return pos;
        }

        private BlockHitResult ray(BlockPos from, Vec3 aim) {
            stand(from);
            return helper.getLevel().clip(new ClipContext(player.getEyePosition(), aim, ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE, player));
        }

        private void use(ItemStack item, BlockPos from, BlockPos target, Direction face) {
            ServerLevel level = helper.getLevel();
            AABB shape = level.getBlockState(target).getShape(level, target).bounds().move(target);
            Vec3 aim = shape.getCenter();
            Direction side = face == null ? null : canvas.rotation().rotate(face);
            if (side != null) {
                Direction.Axis axis = side.getAxis();
                aim = aim.relative(side, (shape.max(axis) - shape.min(axis)) / 2 - 0.001);
            }
            BlockHitResult hit = ray(from, aim);
            helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target)
                            && (side == null || hit.getDirection() == side) && player.getEyePosition().distanceTo(hit.getLocation()) <= 4.5,
                    "Cannot reach " + target + " from " + from + ", hit " + hit.getBlockPos() + " on " + hit.getDirection());
            player.setItemInHand(InteractionHand.MAIN_HAND, item);
            helper.assertTrue(item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    "Interaction failed at " + target);
        }

        private void jump(BlockPos... supports) {
            Vec3 start = stand(supports[0]);
            for (int i = 1; i < supports.length; i++) {
                Vec3 end = stand(supports[i]);
                double rise = end.y - start.y;
                double height = 0, dy = 0.42;
                int ticks = 0;
                do {
                    height += dy;
                    dy = (dy - 0.08) * 0.98;
                    ticks++;
                } while (dy > 0 || height > rise);
                Vec3 flat = end.add(0, -rise, 0);
                helper.assertTrue(rise <= 1.25 && start.distanceTo(flat) <= 3.2, "Unreachable jump to " + end);
                // The side of a full block arrests horizontal motion until the player's feet
                // clear the lip. Use actual movement for the high jump off a wooden peg.
                if (rise > 1 && start.distanceTo(flat) < 1.5) {
                    player.setPos(start);
                    Vec3 forward = flat.subtract(start).normalize().scale(0.14);
                    dy = 0.42;
                    for (int t = 0; t < ticks; t++) {
                        player.move(net.minecraft.world.entity.MoverType.SELF, forward.add(0, dy, 0));
                        dy = (dy - 0.08) * 0.98;
                    }
                    helper.assertTrue(Math.abs(player.getY() - end.y) < 0.01 && player.position().distanceTo(end) < 0.5,
                            "Failed to clear the lip from " + start + " to " + end + ", landed at " + player.position());
                    start = end;
                    continue;
                }
                // Jump up before moving onto an adjacent high step.
                int delay = start.distanceTo(flat) < 1.5 ? 3 : 0;
                height = 0;
                dy = 0.42;
                for (int t = 1; t <= ticks; t++) {
                    height += dy;
                    dy = (dy - 0.08) * 0.98;
                    Vec3 p = start.lerp(flat, Math.max(0, t - delay) / (double) (ticks - delay))
                            .add(0, t == ticks ? rise : height, 0);
                    helper.assertTrue(helper.getLevel().noCollision(new AABB(p.x - 0.3, p.y, p.z - 0.3,
                                    p.x + 0.3, p.y + 1.8, p.z + 0.3)),
                            "Blocked jump from " + start + " to " + end + " at tick " + t);
                }
                start = end;
            }
        }
    }

    static void drivePeg(FakePlayer player, ItemStack hammer, BlockPos pos, int taps) {
        for (int i = 0; i < taps; i++) {
            useForgeTool(player, hammer, pos);
        }
    }

    private static void useForgeTool(FakePlayer player, ItemStack tool, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        tool.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }

    private static void moveForgeStone(GameTestHelper helper, FakePlayer player, BlockPos source, BlockPos socket) {
        ServerLevel level = helper.getLevel();
        BlockState weight = level.getBlockState(source);
        String glove = weight.is(ZSSRegistries.HEAVY_BLOCK.get()) ? "golden_gauntlets" : "silver_gauntlets";
        useForgeTool(player, new ItemStack(ZSSRegistries.getItem(glove)), source);
        ItemStack stone = player.getInventory().items.stream()
                .filter(s -> s.is(ZSSRegistries.getItem("held_block"))).findFirst().orElseThrow();
        useForgeTool(player, stone.split(1), socket);
        helper.assertTrue(level.isEmptyBlock(source) && level.getBlockState(socket.above()).equals(weight)
                        && level.getBlockState(socket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                glove + " failed to transfer " + source + " to " + socket);
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 160)
    public static void magmaVaultSealedRedGlassHeavySocketAndEventFlow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        PuzzleChamberCanvas canvas = buildNether(level, origin, PuzzleChamberTheme.MAGMA_VAULT, 0, 1, Rotation.NONE);

        assertCleanEventDungeon(helper, level, canvas, 31, 33, 31, "MagmaVault v0");
        assertMagmaGauges(helper, canvas, false);

        // Enforce 100% SEALED_RED_GLASS (zero mineable RED_STAINED_GLASS / PANE!) & <= 14 TIME_BLOCKs
        int sealedRedGlass = 0;
        int timeBlocks = 0;
        for (int x = 0; x < 31; x++) {
            for (int y = 0; y < 33; y++) {
                for (int z = 0; z < 31; z++) {
                    BlockState st = level.getBlockState(canvas.toWorld(x, y, z));
                    helper.assertTrue(!st.is(ZSSRegistries.BOMB_FLOWER.get())
                                    && !st.getOptionalValue(PuzzleMechanismBlocks.CrystalSwitch.BOMB_ONLY).orElse(false),
                            "Bomb mechanism in the strength dungeon at " + canvas.toWorld(x, y, z));
                    helper.assertTrue(!st.is(Blocks.RED_STAINED_GLASS) && !st.is(Blocks.RED_STAINED_GLASS_PANE),
                            "MagmaVault must use SEALED_RED_GLASS, found mineable glass at (" + x + "," + y + "," + z + ")");
                    if (st.is(ZSSRegistries.SEALED_RED_GLASS.get())) sealedRedGlass++;
                    if (st.is(ZSSRegistries.TIME_BLOCK.get())) timeBlocks++;
                }
            }
        }
        helper.assertTrue(sealedRedGlass >= 8, "Expected >= 8 SEALED_RED_GLASS blocks in MagmaVault, found " + sealedRedGlass);
        helper.assertTrue(timeBlocks <= 14, "MagmaVault exceeded safe TIME_BLOCK budget (<= 14): " + timeBlocks);

        solveMagmaFirstFloor(helper, canvas, false);
        solveMagmaSecondFloor(helper, canvas, false);
        solveMagmaThirdFloor(helper, canvas, false);
        helper.succeed();
    }

    private static void solveMagmaThirdFloor(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirrored) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fakePlayer(level, "ash_solver");
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        var r = new FoundryRun(helper, canvas, player, mirrored);
        ItemStack hammer = new ItemStack(ZSSRegistries.getItem(mirrored ? "megaton_hammer" : "skull_hammer"));
        ItemStack glove = new ItemStack(ZSSRegistries.getItem("golden_gauntlets"));
        ItemStack flute = new ItemStack(ZSSRegistries.OCARINA_OF_TIME.get());
        var time = SongCatalog.get(ZSSContentIds.TIME).orElseThrow();
        BlockPos clock = r.at(15, 22, 13), vault = r.at(15, 23, 10), door = r.at(15, 23, 21);
        BlockPos foot = r.at(7, 22, 14), top = r.at(7, 26, 18), plinth = r.at(7, 26, 24);
        BlockPos load = r.at(23, 22, 24), socket = r.at(23, 24, 27), aperture = r.at(23, 24, 25);
        BlockPos crystal = r.at(12, 27, 25), edge = r.at(15, 26, 25), landing = r.at(15, 22, 25);
        BlockPos pin = r.at(7, 25, 25), key = r.at(7, 23, 27), lock = r.at(17, 23, 19);
        helper.assertTrue(BlockPos.betweenClosedStream(r.at(1, 23, 1), r.at(29, 30, 29))
                        .filter(pos -> MechanismBlocks.Heavy.isPuzzleStone(level.getBlockState(pos))).count() == 1
                        && !gateOpen(level, vault) && !gateOpen(level, pin.below()) && !gateOpen(level, edge),
                "Wrong initial ash vault layout");
        assertLockedDungeonDoor(helper, level, door, "Ash vault");
        int stair = mirrored ? 4 : 6;
        r.walk(r.at(stair, 22, 7), r.at(stair, 22, 13), r.at(7, 22, 13), foot);
        r.jump(foot, r.at(7, 23, 15), r.at(7, 24, 16), r.at(7, 25, 17), top);
        r.walk(top, plinth);
        r.use(glove, plinth, r.at(7, 27, 25), null);
        helper.assertTrue(level.getBlockState(pin.above()).is(ZSSRegistries.SEALED_GLASS.get()),
                "The empty plinth should show the underside peg");
        r.walk(plinth, top, foot, r.at(7, 22, 13), r.at(23, 22, 13), r.at(23, 22, 19));
        int[] lights = readAshMural(helper, r, 23);
        r.walk(r.at(23, 22, 19), r.at(21, 22, 19), r.at(21, 22, 24), load);
        helper.assertTrue(r.ray(load, Vec3.atCenterOf(socket)).getBlockPos().equals(r.at(23, 24, 26))
                        && level.getBlockState(r.at(23, 24, 26)).getValue(MechanismBlocks.QuakeStone.MEDALLION_ONLY),
                "No medallion target visible through the loading aperture");
        r.checkTread(r.at(19, 26, 25), false);
        useQuakeMedallion(helper, player, load.above());
        BlockPos weight = r.place(load, socket, Direction.NORTH);
        r.checkTread(r.at(19, 26, 25), true);
        r.checkTread(r.at(17, 26, 25), true);
        helper.assertTrue(!gateOpen(level, r.at(13, 27, 25)), "Weight alone exposed the crystal");
        r.walk(load, r.at(21, 22, 24), r.at(21, 22, 13), clock);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.GODDESS_HARP.get()));
        SongService.notifyListeners(player, time, 5, 8);
        helper.assertTrue(!gateOpen(level, top), "A harp moved the ash");
        player.setItemInHand(InteractionHand.MAIN_HAND, flute);
        SongService.notifyListeners(player, time, 5, 8);
        PuzzleControllerBlockEntity.notifyNearby(level, aperture);
        helper.assertTrue(gateOpen(level, top) && !gateOpen(level, aperture)
                        && r.ray(load, Vec3.atCenterOf(weight)).getBlockPos().equals(aperture),
                "The bank did not transfer, or the supporting stone can be pulled through the ash");
        // A missed bridge jump must leave a way back to the clock.
        Vec3 crystalCenter = Vec3.atCenterOf(crystal);
        for (int x = 11; x <= 16; x++) {
            for (int z = 22; z <= 28; z++) {
                Vec3 jumpingEye = Vec3.atBottomCenterOf(r.at(x, 23, z)).add(0, 2.87, 0);
                BlockHitResult hit = level.clip(new ClipContext(jumpingEye, crystalCenter, ClipContext.Block.OUTLINE,
                        ClipContext.Fluid.NONE, player));
                helper.assertTrue(!hit.getBlockPos().equals(crystal), "The crystal can be hit from below at " + jumpingEye);
            }
        }
        r.walk(landing, r.at(15, 22, 24), r.at(9, 22, 24), r.at(9, 22, 13), clock);
        r.walk(clock, r.at(23, 22, 13), r.at(23, 22, 14));
        r.jump(r.at(23, 22, 14), r.at(23, 23, 15), r.at(23, 24, 16), r.at(23, 25, 17), r.at(23, 26, 18));
        r.walk(r.at(23, 26, 18), r.at(23, 26, 25), r.at(20, 26, 25));
        r.jump(r.at(20, 26, 25), r.at(19, 26, 25), r.at(17, 26, 25), edge);
        ZSSBlockInteractions.quake(level, crystal, player);
        helper.assertTrue(!gateOpen(level, edge) && !gateOpen(level, pin.below()), "Indirect hit dropped the platform");
        hitCounterweightCrystal(helper, r, edge, crystal);
        player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -5, 0));
        helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(landing.above())) < 0.01
                        && level.getBlockState(landing).getValue(PuzzleMechanismBlocks.PuzzleGate.ASH)
                        && gateOpen(level, pin.below()), "Crystal did not drop the player onto the ash bed and release the pin");
        r.walk(landing, r.at(7, 22, 25));
        player.setShiftKeyDown(true);
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(!level.getBlockState(key).is(Blocks.CHEST), "Short stroke awarded a key");
            r.use(hammer, r.at(7, 22, 25), pin, Direction.DOWN);
        }
        player.setShiftKeyDown(false);
        helper.assertTrue(r.ray(r.at(7, 22, 25), Vec3.atCenterOf(key)).getBlockPos().equals(key),
                "Cannot reach the key from below the hanging peg");
        r.walk(r.at(7, 22, 25), landing, r.at(15, 22, 22));
        assertKeyChestAndUnlockDoor(helper, level, player, key, door, "Ash vault");
        r.walk(r.at(15, 22, 22), r.at(15, 22, 20), r.at(15, 22, 24), r.at(9, 22, 24),
                r.at(9, 22, 19), r.at(7, 22, 19));
        int[] second = readAshMural(helper, r, 7);
        r.walk(r.at(7, 22, 19), r.at(7, 22, 13), clock);
        player.setItemInHand(InteractionHand.MAIN_HAND, flute);
        SongService.notifyListeners(player, time, 5, 8);
        r.walk(clock, r.at(21, 22, 13), r.at(21, 22, 24), load);
        r.use(glove, load, weight, null);
        r.checkTread(r.at(17, 26, 25), false);
        helper.assertTrue(gateOpen(level, edge) && gateOpen(level, pin.below()), "Taking the weight undid the release");
        r.walk(load, r.at(15, 22, 24), r.at(15, 22, 20), r.at(17, 22, 20));
        r.place(r.at(17, 22, 20), lock, Direction.UP);
        helper.assertTrue(!gateOpen(level, vault), "Weight bypassed the ash inscription");
        for (int i = 0; i < 3; i++) {
            int col = 12 + i * 3;
            BlockPos dial = r.at(col, 24, 17), from = r.at(col, 22, 20);
            int target = lights[i] + second[i];
            helper.assertTrue(target >= 1 && target <= 3, "Unreadable ash mark");
            if (i == 0) {
                for (int n = 0; n < 4; n++) r.use(hammer, from, dial, Direction.SOUTH);
                helper.assertTrue(level.getBlockState(dial).getValue(MechanismBlocks.Peg.HITS) == 0,
                        "An overshot dial must return to full extension");
            }
            for (int n = 4; n > target; n--) {
                helper.assertTrue(!gateOpen(level, vault), "Incorrect ash reading released the vault");
                r.use(hammer, from, dial, Direction.SOUTH);
                for (int row = 1; row <= 3; row++) {
                    helper.assertTrue(gateOpen(level, r.at(col + 1, 23 + row, 17)) == (row < n - 1),
                            "Dial did not cover one lamp per hit");
                }
            }
            helper.assertTrue(!level.getBlockTicks().hasScheduledTick(dial, ZSSRegistries.PEG_RUSTY.get()),
                    "A dial would reset while the player rechecks a mural");
            // Trace the view beyond the protective glass to the last visible lamp.
            r.stand(r.at(col + 1, 22, 20));
            BlockPos lamp = r.at(col + 1, 22 + target, 16);
            Vec3 face = Vec3.atCenterOf(lamp).relative(canvas.rotation().rotate(Direction.SOUTH), 0.49);
            Vec3 beyondGlass = player.getEyePosition().lerp(face, 2.51 / 3.51);
            helper.assertTrue(level.clip(new ClipContext(beyondGlass, face, ClipContext.Block.OUTLINE,
                            ClipContext.Fluid.NONE, player)).getBlockPos().equals(lamp), "Lamp hidden by ash at " + lamp);
        }
        helper.assertTrue(gateOpen(level, vault) && gateOpen(level, r.at(15, 24, 11)), "Final vault still buried");
        r.walk(r.at(18, 22, 20), r.at(15, 22, 20), r.at(15, 22, 24), r.at(21, 22, 24),
                r.at(21, 22, 13), clock, r.at(15, 22, 5));
        BlockPos prize = r.at(15, 24, 3), hidden = r.at(25, 23, 5);
        helper.assertTrue(level.getBlockState(prize).is(Blocks.CHEST) && level.isEmptyBlock(prize.above())
                        && r.ray(r.at(15, 22, 5), Vec3.atCenterOf(prize)).getBlockPos().equals(prize)
                        && level.getBlockState(hidden).is(ZSSRegistries.CHEST_INVISIBLE.get())
                        && !level.getBlockState(hidden).getValue(LockedChestBlock.VISIBLE),
                "Blocked prize or already revealed side cache");
        r.walk(r.at(15, 22, 5), r.at(19, 22, 5));
        player.setItemInHand(InteractionHand.MAIN_HAND, flute);
        SongService.notifyListeners(player, SongCatalog.get(ZSSContentIds.LULLABY).orElseThrow(), 5, 8);
        r.walk(r.at(19, 22, 5), r.at(24, 22, 5));
        BlockState revealed = level.getBlockState(hidden);
        helper.assertTrue(revealed.getValue(LockedChestBlock.VISIBLE) && revealed.getValue(LockedChestBlock.UNLOCKED),
                "The royal passage did not reveal the cache");
    }

    private static int[] readAshMural(GameTestHelper helper, FoundryRun r, int center) {
        var colors = List.of(Blocks.VERDANT_FROGLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT);
        int[] lights = new int[3];
        for (int i = 0; i < 3; i++) {
            int col = center - 1 + i;
            for (int row = 0; row < 3; row++) {
                BlockPos mark = r.at(col, 23 + row, 22);
                if (!helper.getLevel().getBlockState(mark).is(colors.get(i))) continue;
                BlockPos hit = r.ray(r.at(col, 22, 19), Vec3.atCenterOf(mark)).getBlockPos();
                helper.assertTrue(helper.getLevel().getBlockState(hit).is(ZSSRegistries.SEALED_GLASS.get()),
                        "The exposed inscription is obstructed at " + mark);
                lights[i]++;
            }
        }
        return lights;
    }

    private static void solveMagmaSecondFloor(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirrored) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fakePlayer(level, "counterweight");
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        var r = new FoundryRun(helper, canvas, player, mirrored);
        BlockPos seal = r.at(11, 14, 17), gate = r.at(15, 13, 18), approach = r.at(11, 12, 21);
        BlockPos press = r.at(5, 14, 19), anvil = r.at(5, 15, 16), key = r.at(5, 15, 15);
        BlockPos door = r.at(22, 13, 20), deckDoor = r.at(22, 16, 5), cast = r.at(23, 16, 3);
        BlockPos hot = r.at(24, 13, 17), cold = r.at(26, 13, 8), lift = r.at(24, 14, 6);
        BlockPos crystal = r.at(25, 14, 12), clock = r.at(25, 14, 13), bolt = r.at(27, 13, 6);
        BlockPos front = r.at(25, 12, 16), back = r.at(25, 12, 9);
        BlockPos wall = r.at(4, 14, 23), latch = r.at(3, 14, 23), slot = r.at(23, 16, 4);
        BlockPos mill = r.at(6, 12, 23), landing = r.at(23, 15, 5);
        var time = SongCatalog.get(ZSSContentIds.TIME).orElseThrow();
        ItemStack glove = new ItemStack(ZSSRegistries.getItem("golden_gauntlets"));
        ItemStack flute = new ItemStack(ZSSRegistries.OCARINA_OF_TIME.get());
        ItemStack hammer = new ItemStack(ZSSRegistries.getItem(mirrored ? "megaton_hammer" : "skull_hammer"));

        helper.assertTrue(BlockPos.betweenClosedStream(r.at(1, 13, 1), r.at(29, 19, 29))
                        .filter(pos -> MechanismBlocks.Heavy.isPuzzleStone(level.getBlockState(pos))).count() == 2
                        && !gateOpen(level, gate) && !gateOpen(level, r.at(8, 13, 23))
                        && !gateOpen(level, anvil.above()), "Wrong initial furnace layout");
        assertLockedDungeonDoor(helper, level, door, "Furnace inlet");
        assertLockedDungeonDoor(helper, level, deckDoor, "Furnace gallery");
        r.walk(r.at(23, 12, mirrored ? 24 : 26), r.at(22, 12, mirrored ? 24 : 26),
                r.at(22, 12, 25), r.at(11, 12, 25), approach);
        helper.assertTrue(r.ray(approach, Vec3.atCenterOf(seal)).getBlockPos().equals(r.at(11, 14, 18)),
                "The medallion target must be visible through the front window");
        if (!mirrored) {
            blast(helper, canvas, player, new BlockPos(11, 14, 19));
            ItemStack charged = new ItemStack(ZSSRegistries.getItem("megaton_hammer"));
            player.setItemInHand(InteractionHand.MAIN_HAND, charged);
            charged.releaseUsing(level, player, charged.getUseDuration() - 20);
            helper.assertTrue(level.getBlockState(seal).is(ZSSRegistries.QUAKE_STONE.get()),
                    "Bomb or charged hammer broke the furnace seal");
        }
        useQuakeMedallion(helper, player, approach.above());
        helper.assertTrue(level.getBlockState(seal).is(Blocks.LAVA) && gateOpen(level, r.at(8, 13, 23))
                        && level.getBlockState(r.at(7, 11, 23)).is(Blocks.LAVA), "No ignition at the western mill");
        BlockPos base = r.at(5, 12, 22);
        r.walk(approach, r.at(11, 12, 23), mill);
        player.getCooldowns().removeCooldown(ZSSRegistries.getItem("quake_medallion"));
        useQuakeMedallion(helper, player, mill.above());
        helper.assertTrue(level.getBlockState(wall).is(ZSSRegistries.SEALED_GLASS.get())
                        && level.getBlockState(latch).is(Blocks.LAVA) && !gateOpen(level, slot),
                "The hot wall must have no hidden target for an early quake");
        r.walk(mill, r.at(5, 12, 23), r.at(5, 12, 26));
        r.use(glove, r.at(5, 12, 26), r.at(4, 13, 26), null);
        BlockPos stone = r.place(base, press, Direction.SOUTH);
        r.jump(base, r.at(5, 13, 21), stone);
        r.walk(stone, r.at(5, 14, 17));
        player.setShiftKeyDown(true);
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(!level.getBlockState(key).is(Blocks.CHEST), "Partial stroke cast the first key");
            r.use(hammer, r.at(5, 14, 17), anvil, Direction.UP);
        }
        player.setShiftKeyDown(false);
        helper.assertTrue(r.ray(r.at(5, 14, 17), Vec3.atCenterOf(key)).getBlockPos().equals(key),
                "Cannot take the key over the sunken peg");
        r.walk(r.at(5, 14, 17), press, stone);
        r.use(glove, base, stone, null);
        r.walk(base, r.at(9, 12, 22), r.at(9, 12, 20), r.at(21, 12, 20));
        assertKeyChestAndUnlockDoor(helper, level, player, key, door, "Furnace inlet");
        r.walk(r.at(21, 12, 20), r.at(25, 12, 20), front);
        player.setItemInHand(InteractionHand.MAIN_HAND, flute);
        SongService.notifyListeners(player, time, 5, 8);
        helper.assertTrue(r.ray(front, Vec3.atCenterOf(crystal)).getBlockPos().equals(clock),
                "Unpowered time plug was already open");
        r.place(r.at(24, 12, 19), hot, Direction.UP);
        r.stand(front);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.GODDESS_HARP.get()));
        SongService.notifyListeners(player, time, 5, 8);
        helper.assertTrue(!level.getBlockState(clock).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                "The harp released an ocarina-only plug");
        player.setItemInHand(InteractionHand.MAIN_HAND, flute);
        SongService.notifyListeners(player, time, 5, 8);
        hitCounterweightCrystal(helper, r, front, crystal);
        helper.assertTrue(gateOpen(level, r.at(27, 13, 12)) && !gateOpen(level, bolt.above())
                        && r.ray(front, Vec3.atCenterOf(crystal)).getBlockPos().equals(r.at(25, 14, 14)),
                "Gold must shift access to the opposite port");
        r.use(glove, front, hot.above(), null);
        helper.assertTrue(gateOpen(level, r.at(27, 13, 12)), "Retrieving a weight trapped the player");
        r.place(r.at(24, 12, 19), hot, Direction.UP);
        r.walk(front, r.at(28, 12, 16), r.at(28, 12, 4), r.at(27, 12, 4));
        r.use(glove, r.at(27, 12, 4), r.at(26, 13, 4), null);
        r.place(r.at(26, 12, 6), cold, Direction.UP);
        r.use(hammer, r.at(27, 12, 5), bolt, Direction.UP);
        if (!gateOpen(level, r.at(25, 14, 11))) drivePeg(player, hammer, bolt, 2);
        ZSSBlockInteractions.quake(level, crystal, player);
        ZSSBlockInteractions.explode(level, crystal, ZSSBlockInteractions.ExplosionKind.FIRE_BOMB, player);
        helper.assertTrue(!level.getBlockState(cast).is(Blocks.CHEST) && gateOpen(level, r.at(25, 14, 11)),
                "Area attack bypassed the rear window");
        r.walk(r.at(27, 12, 5), r.at(25, 12, 5), back);
        hitCounterweightCrystal(helper, r, back, crystal);
        helper.assertTrue(level.getBlockState(cast).is(Blocks.CHEST) && !gateOpen(level, gate)
                        && !gateOpen(level, r.at(24, 16, 6)),
                "Cooling the mold must cast a key without opening the main door");
        Vec3 jumpEye = Vec3.atBottomCenterOf(r.at(26, 13, 3)).add(0, 2.87, 0);
        BlockHitResult side = level.clip(new ClipContext(jumpEye, Vec3.atCenterOf(cast).add(0, 0.3, 0),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        helper.assertTrue(level.getBlockState(side.getBlockPos()).is(ZSSRegistries.SEALED_GLASS.get()),
                "The key can be taken mid-jump from the lower workshop");
        r.use(glove, back, cold.above(), null);
        BlockPos lower = r.at(24, 12, 9);
        BlockPos tread = r.place(lower, lift, Direction.SOUTH);
        r.jump(lower, r.at(24, 13, 8), tread, r.at(24, 15, 6));
        r.walk(r.at(24, 15, 6), r.at(23, 15, 6), landing);
        helper.assertTrue(!gateOpen(level, slot) && r.ray(landing, Vec3.atCenterOf(cast)).getBlockPos().equals(slot.above()),
                "Raising the lift must not expose the chest past the independent shutter");
        r.walk(landing, r.at(23, 15, 6), r.at(24, 15, 6), tread, r.at(24, 13, 8), lower);
        r.walk(lower, r.at(24, 12, 10), r.at(28, 12, 10), r.at(28, 12, 20), r.at(9, 12, 20),
                r.at(9, 12, 23), mill);
        Direction face = mirrored ? Direction.WEST : Direction.EAST;
        helper.assertTrue(level.getBlockState(wall).getValue(MechanismBlocks.QuakeStone.NETHER_BRICKS)
                        && level.getBlockState(latch).is(ZSSRegistries.PEG_RUSTY.get())
                        && r.ray(mill, Vec3.atCenterOf(latch)).getBlockPos().equals(wall),
                "Cooling must hide the horizontal iron peg behind cracked Nether brick");
        ZSSBlockInteractions.quake(level, wall, player);
        ZSSBlockInteractions.explode(level, wall, ZSSBlockInteractions.ExplosionKind.FIRE_BOMB, player);
        useForgeTool(player, glove, wall);
        helper.assertTrue(level.getBlockState(wall).is(ZSSRegistries.QUAKE_STONE.get()),
                "Ordinary shocks, bombs and gloves must leave the concealed seam intact");
        player.getCooldowns().removeCooldown(ZSSRegistries.getItem("quake_medallion"));
        useQuakeMedallion(helper, player, mill.above());
        for (int z = 22; z <= 24; z++) {
            helper.assertTrue(level.isEmptyBlock(r.at(4, 14, z)) && level.isEmptyBlock(r.at(3, 15, z)),
                    "The cracked seam did not fully open, or lava remained in the wall");
        }
        for (int i = 0; i < (mirrored ? 1 : 3); i++) {
            helper.assertTrue(!gateOpen(level, slot), "A partial stroke released the key");
            r.use(hammer, mill, latch, face);
        }
        level.getBlockState(latch).tick(level, latch, level.random);
        helper.assertTrue(gateOpen(level, slot), "The chest shutter must stay open after the peg rebounds");
        r.walk(mill, r.at(9, 12, 23), r.at(9, 12, 20), r.at(28, 12, 20),
                r.at(28, 12, 10), r.at(24, 12, 10), lower);
        r.jump(lower, r.at(24, 13, 8), tread, r.at(24, 15, 6));
        r.walk(r.at(24, 15, 6), r.at(23, 15, 6), landing);
        helper.assertTrue(r.ray(landing, Vec3.atCenterOf(cast)).getBlockPos().equals(cast),
                "The second key is still inaccessible from the upper landing");
        assertKeyChestAndUnlockDoor(helper, level, player, cast, deckDoor, "Furnace gallery");
        PuzzleControllerBlockEntity.notifyNearby(level, deckDoor);
        r.walk(r.at(23, 15, 5), r.at(20, 15, 5));
        r.walk(r.at(21, 15, 5), r.at(21, 12, 20), r.at(21, 15, 5));
        r.walk(r.at(23, 15, 6), r.at(23, 12, 10));
        r.use(glove, lower, tread, null);
        r.walk(r.at(23, 12, 10), r.at(23, 15, 6), r.at(23, 15, 5), r.at(19, 15, 5));
        for (int col : new int[]{11, 15, 19}) {
            helper.assertTrue(level.getFluidState(r.at(col, 17, 10)).isSource()
                            && level.getBlockState(r.at(col, 13, 10)).is(Blocks.LAVA)
                            && !level.getFluidState(r.at(col, 13, 10)).isSource(), "Missing free-falling lava");
        }
        int[] order = mirrored ? new int[]{15, 19, 11} : new int[]{19, 11, 15};
        for (int i = 0; i < order.length; i++) {
            int col = order[i];
            BlockPos socket = r.at(col, 18, 10), ledge = r.at(col, 15, 7);
            if (i == 1) r.use(glove, front, hot.above(), null);
            if (i == 2) {
                // A duplicate from the workshop must not substitute for the missing weight.
                level.setBlockAndUpdate(socket.below(), level.getBlockState(r.at(order[0], 17, 10)));
                PuzzleControllerBlockEntity.notifyNearby(level, socket);
                helper.assertTrue(!gateOpen(level, gate), "A duplicate bypassed the three distinct weights");
                level.removeBlock(socket.below(), false);
                r.use(glove, r.at(12, 2, 18), r.at(12, 4, 19), null);
                helper.assertTrue(level.getBlockState(r.at(15, 3, 21)).getValue(DungeonIronDoorBlock.UNLOCKED),
                        "Recovering the original stone relocked the return path");
            }
            r.walk(r.at(20, 15, 5), r.at(col, 15, 5), ledge);
            if (i == 0) {
                ItemStack carried = player.getInventory().items.stream()
                        .filter(s -> s.is(ZSSRegistries.getItem("held_block"))).findFirst().orElseThrow().split(1);
                r.use(carried, ledge, socket, Direction.NORTH);
                helper.assertTrue(level.isEmptyBlock(r.at(col, 13, 10)), "The first fall did not drain");
                r.use(glove, ledge, socket.below(), null);
                helper.assertTrue(level.getFluidState(socket.below()).isSource()
                                && level.getBlockState(r.at(col, 13, 10)).is(Blocks.LAVA),
                        "Retrieving the plug did not restore the source and its flow");
            }
            r.place(ledge, socket, Direction.DOWN);
            PuzzleControllerBlockEntity.notifyNearby(level, socket);
            helper.assertTrue(level.isEmptyBlock(r.at(col, 13, 10)) && gateOpen(level, r.at(col, 18, 19))
                            && gateOpen(level, gate) == (i == 2),
                    "Each plug must drain its own shaft. Only all three may open the furnace");
        }
        r.walk(r.at(15, 12, 21), r.at(15, 12, 12), r.at(8, 12, 12), r.at(8, 12, 8));
        if (mirrored) r.walk(r.at(8, 12, 8), r.at(8, 12, 4), r.at(7, 12, 4));
        else r.walk(r.at(8, 12, 8), r.at(4, 12, 8), r.at(4, 12, 7));
    }

    private static void hitCounterweightCrystal(GameTestHelper helper, FoundryRun run, BlockPos from, BlockPos target) {
        BlockHitResult hit = run.ray(from, Vec3.atCenterOf(target));
        helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target)
                        && run.player().getEyePosition().distanceTo(hit.getLocation()) <= 4.5,
                "Cannot strike the crystal from " + from + ", hit " + hit.getBlockPos());
        run.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.getLevel().getBlockState(target).attack(helper.getLevel(), target, run.player());
    }

    private static void assertWarpedForest(GameTestHelper helper, PuzzleChamberCanvas canvas, int pegX) {
        ServerLevel level = helper.getLevel();
        Set<Block> plants = new HashSet<>();
        int markers = 0, canopyLights = 0;
        for (BlockPos local : BlockPos.betweenClosed(0, 0, 0, 30, 10, 30)) {
            int x = local.getX(), y = local.getY(), z = local.getZ();
            BlockPos pos = toWorld(canvas, local);
            BlockState state = level.getBlockState(pos);
            boolean portal = x >= 11 && x <= 19 && y <= 8 && (z < 2 || (z == 2 && (y <= 2 || y >= 7)));
            boolean opening = portal && x >= 13 && x <= 17 && y >= 3 && y <= 6;
            boolean shell = y == 0 || x == 0 || x == 30 || z == 0 || z == 30;
            if ((shell || portal) && !opening) {
                helper.assertTrue(state.is(ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get()),
                        "The exterior and entrance frame must match the upper floors at " + local);
            }
            if (state.getBlock() instanceof MechanismBlocks.SecretStone) {
                helper.assertTrue(state.getValue(MechanismBlocks.SecretStone.UNBREAKABLE),
                        "Unprotected secret stone at " + local);
                if (!shell && !portal) helper.assertTrue(state.is(ZSSRegistries.SECRET_STONE_WARPED_PLANKS.get())
                                || state.is(ZSSRegistries.SECRET_STONE_WARPED_WART_BLOCK.get())
                                || state.is(ZSSRegistries.SECRET_STONE_WARPED_STEM.get())
                                || state.is(ZSSRegistries.SECRET_STONE_WARPED_NYLIUM.get()),
                        "Unexpected material inside the forest at " + local);
            }
            if (state.is(Blocks.WARPED_FUNGUS) || state.is(Blocks.NETHER_SPROUTS) || state.is(Blocks.WARPED_ROOTS)) {
                plants.add(state.getBlock());
                helper.assertTrue(state.canSurvive(level, pos) && state.getCollisionShape(level, pos).isEmpty()
                                && level.getBlockState(pos.below()).is(ZSSRegistries.SECRET_STONE_WARPED_NYLIUM.get()),
                        "Unstable or obstructive plant at " + local);
            }
            if (state.is(Blocks.SHROOMLIGHT)) {
                if (x == pegX && y == 3 && Math.abs(z - 14) == 2) markers++;
                else {
                    canopyLights++;
                    helper.assertTrue(y >= 7 && (z < 11 || z > 17), "False peg marker at " + local);
                }
            }
            if ((y == 3 || y == 4) && ((z == 14 && x >= 9 && x <= 21) || (x == 15 && z <= 20))) {
                helper.assertTrue(state.isAir(), "Obstructed entrance or crystal shot at " + local);
            }
        }
        helper.assertTrue(plants.size() == 3 && markers == 2 && canopyLights > 0, "Incomplete forest or peg markers");
    }

    private static void solveMagmaFirstFloor(GameTestHelper helper, PuzzleChamberCanvas canvas, boolean mirrored) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fakePlayer(level, "magma_f1");
        player.getAbilities().instabuild = false;
        ItemStack hammer = new ItemStack(ZSSRegistries.getItem("megaton_hammer"));
        BlockPos peg = canvas.toWorld(mirrored ? 8 : 22, 3, 14);
        BlockPos crystal = mirrored ? MagmaVaultBuilder.V1_F1_CRYSTAL : MagmaVaultBuilder.V0_F1_CRYSTAL;
        int glassX = mirrored ? 22 : 8;
        BlockPos slit = canvas.toWorld(glassX, 4, 14);
        BlockPos socket = canvas.toWorld(mirrored ? 18 : 12, 3, 19);
        BlockPos target = toWorld(canvas, crystal);
        BlockPos stone = canvas.toWorld(mirrored ? 12 : 18, 3, 19);
        BlockPos key = canvas.toWorld(15, 3, 14);
        BlockPos oldKey = canvas.toWorld(mirrored ? 25 : 5, 3, 16);
        assertWarpedForest(helper, canvas, mirrored ? 8 : 22);
        long weights = BlockPos.betweenClosedStream(canvas.toWorld(1, 3, 1), canvas.toWorld(29, 9, 29))
                .filter(p -> level.getBlockState(p).is(ZSSRegistries.HEAVY_BLOCK.get())).count();
        helper.assertTrue(weights == 1 && MechanismBlocks.Heavy.isPuzzleStone(level.getBlockState(stone)),
                "F1 must have exactly one reusable heavy stone");
        helper.assertTrue(level.getBlockState(socket).is(ZSSRegistries.WEIGHT_SOCKET.get())
                        && level.getBlockState(socket.above()).is(ZSSRegistries.PUZZLE_GATE.get())
                        && !gateOpen(level, socket.above())
                        && level.isEmptyBlock(canvas.toWorld(mirrored ? 18 : 12, 3, 20)),
                "The covered socket must start level with the heavy stone, one block away from the wall");
        helper.assertTrue(level.getBlockState(target).is(ZSSRegistries.CRYSTAL_SWITCH.get())
                        && !level.getBlockState(target).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                "The crystal must already be installed behind the shutter");
        for (int y = 3; y <= 5; y++) {
            BlockPos wall = canvas.toWorld(glassX, y, 16);
            helper.assertTrue(!level.getBlockState(wall).is(ZSSRegistries.PUZZLE_GATE.get())
                    && level.getBlockState(wall).isSolidRender(level, wall), "F1 side shutter must be solid masonry");
        }
        helper.assertTrue(level.getBlockState(peg.above()).is(ZSSRegistries.PUZZLE_GATE.get())
                && !gateOpen(level, peg.above()), "F1 peg must start covered");
        useForgeTool(player, hammer, peg);
        helper.assertTrue(level.getBlockState(peg).getValue(MechanismBlocks.Peg.HITS) == 0,
                "Hammer reached the peg under its shutter");
        useQuakeMedallion(helper, player, canvas.toWorld(mirrored ? 21 : 9, 3, 14));
        helper.assertTrue(gateOpen(level, peg.above()), "Quake failed to uncover the F1 peg");
        // The medallion reaches six blocks through the glass, all the way to the switch.
        ZSSBlockInteractions.quake(level, target, player);
        helper.assertTrue(!level.getBlockState(target).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE)
                        && level.getBlockState(socket.above()).is(ZSSRegistries.PUZZLE_GATE.get()),
                "Quake activated the crystal before the firing slit opened");
        player.setShiftKeyDown(true);
        drivePeg(player, hammer, peg, 2);
        helper.assertTrue(level.getBlockState(peg).getValue(MechanismBlocks.Peg.HITS) == 2
                        && !gateOpen(level, slit) && level.getBlockState(target).is(ZSSRegistries.CRYSTAL_SWITCH.get()),
                "Partial peg strokes exposed the crystal");
        useForgeTool(player, hammer, peg);
        player.setShiftKeyDown(false);
        level.getBlockState(peg).tick(level, peg, level.random);
        helper.assertTrue(gateOpen(level, slit) && level.getBlockState(target).is(ZSSRegistries.CRYSTAL_SWITCH.get())
                        && level.getBlockState(socket.above()).is(ZSSRegistries.PUZZLE_GATE.get())
                        && !gateOpen(level, socket.above()) && level.isEmptyBlock(key),
                "F1 peg must permanently reveal the crystal without releasing the socket");
        shootSwitch(helper, canvas, player, new BlockPos(mirrored ? 17 : 13, 3, 14), crystal);
        helper.assertTrue(level.getBlockState(target).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE)
                        && level.getBlockState(socket).is(ZSSRegistries.WEIGHT_SOCKET.get())
                        && level.isEmptyBlock(socket.above()) && level.isEmptyBlock(key) && level.isEmptyBlock(oldKey),
                "The crystal should clear only the shutter above the socket");
        level.setBlockAndUpdate(socket.above(), ZSSRegistries.LIGHT_BLOCK.get().defaultBlockState());
        helper.assertTrue(level.isEmptyBlock(key), "A light stone earned the F1 key");
        level.removeBlock(socket.above(), false);
        useForgeTool(player, hammer, stone);
        moveForgeStone(helper, player, stone, socket);
        assertKeyChestAndUnlockDoor(helper, level, player, key, canvas.toWorld(15, 3, 21), "MagmaVault F1");

        BlockPos stairs = mirrored ? new BlockPos(4, 3, 23) : new BlockPos(23, 3, 24);
        helper.assertTrue(canWalk(level, canvas, new BlockPos(15, 3, 22), stairs),
                "The unlocked gallery must lead to the F2 stairs");
        for (int x : new int[]{4, 8, 10}) {
            BlockPos formerRoom = canvas.toWorld(mirrored ? 30 - x : x, 3, 25);
            helper.assertTrue(level.getBlockState(formerRoom).getBlock() instanceof MechanismBlocks.SecretStone,
                    "F1 side chamber, entrance and second socket should be filled in");
        }
        useForgeTool(player, new ItemStack(ZSSRegistries.getItem("golden_gauntlets")), socket.above());
        ItemStack held = player.getInventory().items.stream()
                .filter(s -> s.is(ZSSRegistries.getItem("held_block"))).findFirst().orElseThrow().split(1);
        useForgeTool(player, held, socket);
        helper.assertTrue(level.isEmptyBlock(oldKey) && level.getBlockEntity(key) instanceof ChestBlockEntity chest
                && chest.isEmpty(), "Moving the stone duplicated the key");
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 160)
    public static void royalCrestCryptFourToolEventPlaythrough(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos cryptOrigin = helper.absolutePos(new BlockPos(2, 2, 2));
        RoyalCastleSite site = new RoyalCastleSite(
                cryptOrigin.getX() - RoyalCrestCrypt.ORIGIN_OFFSET_X,
                cryptOrigin.getY() - RoyalCrestCrypt.ORIGIN_OFFSET_Y,
                cryptOrigin.getZ() - RoyalCrestCrypt.ORIGIN_OFFSET_Z);
        RoyalCrestCrypt.carve(level, RoyalCrestCrypt.bounds(site), site);

        // Zero Gossip Stones, Inscriptions, vanilla IRON_DOOR, redstone, carpets, overhead SEALED_GLASS, or bomb walls!
        BoundingBox cryptBox = RoyalCrestCrypt.bounds(site);
        for (BlockPos pos : BlockPos.betweenClosed(cryptBox.minX(), cryptBox.minY(), cryptBox.minZ(),
                cryptBox.maxX(), cryptBox.maxY(), cryptBox.maxZ())) {
            BlockState st = level.getBlockState(pos);
            helper.assertTrue(!st.is(ZSSRegistries.GOSSIP_STONE.get()), "Royal Crypt must have ZERO Gossip Stones: " + pos);
            helper.assertTrue(!st.is(ZSSRegistries.INSCRIPTION.get()), "Royal Crypt must have ZERO Inscriptions: " + pos);
            helper.assertTrue(!st.is(Blocks.IRON_DOOR), "Royal Crypt must have ZERO vanilla IRON_DOOR: " + pos);
            helper.assertTrue(!st.is(ZSSRegistries.SEALED_GLASS.get()) || pos.getY() < site.origin().getY() - 8,
                    "Royal Crypt must have ZERO overhead glass sky-walkways: " + pos);
            helper.assertTrue(!(st.getBlock() instanceof CarpetBlock) || st.is(ZSSRegistries.RETURN_CIRCLE.get()),
                    "Unexpected carpet in the Royal Crypt at " + pos);
            helper.assertTrue(!st.is(Blocks.REDSTONE_WIRE) && !st.is(Blocks.REDSTONE_LAMP),
                    "Royal Crypt must have ZERO legacy redstone/lamps: " + pos);
            helper.assertTrue(!(st.getBlock() instanceof MechanismBlocks.SecretStone && !st.getValue(MechanismBlocks.SecretStone.UNBREAKABLE)),
                    "Royal Crypt must have ZERO bombable SecretStone walls: " + pos);
        }
        helper.assertTrue(MechanismBlocks.Peg.RECOVERY_TICKS == 600, "Peg recovery ticks must be 600 (30s)");

        BlockPos circle = cryptOrigin.offset(12, 8, 6);
        BlockPos landing = assertReturnCircle(helper, circle);
        helper.assertTrue(RoyalCrestCrypt.contains(site, circle) && !RoyalCrestCrypt.contains(site, landing)
                        && landing.equals(cryptOrigin.offset(14, 31, 22)),
                "The royal circle must lead out of the crypt onto the hall floor");
        FakePlayer player = fakePlayer(level, "royal_hero");
        player.getAbilities().instabuild = false;
        ItemStack woodHammer = new ItemStack(ZSSRegistries.getItem("wooden_hammer"));
        var lullaby = SongCatalog.get(ZSSContentIds.LULLABY).orElseThrow();
        var songOfTime = SongCatalog.get(ZSSContentIds.TIME).orElseThrow();

        // 1. Hall 2x2 TIME_BLOCK hatch opens with ZERO crosstalk to downstairs 12 TIME_BLOCKs
        BlockPos gateA = site.origin().offset(RoyalCrestCrypt.CRYPT_TIME_PHASE_A);
        BlockPos gateB = site.origin().offset(RoyalCrestCrypt.CRYPT_TIME_PHASE_B);
        helper.assertTrue(!level.getBlockState(gateA).getValue(MechanismBlocks.TimeBlock.ETHEREAL)
                        && level.getBlockState(gateB).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                "Royal Crypt downstairs Phase A/B initial state mismatch");

        BlockPos hallStand = site.origin().offset(RoyalCrestCrypt.CASTLE_HATCH_CENTER).above();
        player.setPos(hallStand.getX() + 0.5, hallStand.getY(), hallStand.getZ() + 0.5);
        SongService.notifyListeners(player, songOfTime, 5, SongService.NOTIFY_RADIUS);
        for (BlockPos rel : BlockPos.betweenClosed(RoyalCrestCrypt.HATCH_MIN, RoyalCrestCrypt.HATCH_MAX)) {
            helper.assertTrue(level.getBlockState(site.origin().offset(rel)).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                    "Song of Time did not open Castle Hall 2x2 TIME_BLOCK hatch at " + rel);
        }
        helper.assertTrue(!level.getBlockState(gateA).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                "Hall Song of Time leaked vertically into downstairs Royal Crypt");

        // 2. Downstairs Song of Time inverts all dynamic phase gates with ZERO crosstalk back to hall hatch
        BlockPos atriumStand = site.origin().offset(RoyalCrestCrypt.ATRIUM_SONG_STAND);
        player.setPos(atriumStand.getX() + 0.5, atriumStand.getY(), atriumStand.getZ() + 0.5);
        SongService.notifyListeners(player, songOfTime, 5, SongService.NOTIFY_RADIUS);
        helper.assertTrue(level.getBlockState(gateA).getValue(MechanismBlocks.TimeBlock.ETHEREAL)
                        && !level.getBlockState(gateB).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                "Downstairs Song of Time did not invert Royal Crypt phase gates");

        // 3. West Wing: Whip LEVER_GIANT -> retracts WEST_GATE exposing 2-high HOOK_TARGET_ALL -> LIGHT_BLOCK -> CENTRAL_SOCKET
        for (RoyalCrestCrypt.Sightline s : RoyalCrestCrypt.initialSightlines()) {
            assertRawSightline(helper, level, player, site.origin().offset(s.fromStand()),
                    site.origin().offset(s.toTarget()), "RoyalCrypt initial " + s.name());
        }
        helper.assertTrue(ZSSBlockInteractions.activateWhip(level, site.origin().offset(RoyalCrestCrypt.WEST_LEVER), player, 1),
                "West Royal Wing LEVER_GIANT whip failed");
        PuzzleControllerBlockEntity.evaluateNow(level, site.origin().offset(RoyalCrestCrypt.WEST_CTRL));
        helper.assertTrue(level.getBlockState(site.origin().offset(RoyalCrestCrypt.WEST_GATE))
                        .getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "West Wing LEVER_GIANT did not retract WEST_GATE");
        for (RoyalCrestCrypt.Sightline s : RoyalCrestCrypt.postTriggerSightlines()) {
            assertRawSightline(helper, level, player, site.origin().offset(s.fromStand()),
                    site.origin().offset(s.toTarget()), "RoyalCrypt post-trigger " + s.name());
            Vec3 launch = Vec3.atBottomCenterOf(site.origin().offset(s.fromStand())).add(0, 1.62 - .25, 0);
            BlockPos hook = site.origin().offset(s.toTarget());
            var hit = level.clip(new ClipContext(launch, Vec3.atCenterOf(hook), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(hook),
                    "Lowered hookshot origin hits the royal balcony at " + hit.getBlockPos());
        }

        BlockPos centralSocket = site.origin().offset(RoyalCrestCrypt.CENTRAL_SOCKET);
        level.setBlockAndUpdate(centralSocket.above(), Blocks.COBBLESTONE.defaultBlockState());
        helper.assertTrue(!level.getBlockState(centralSocket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                "CENTRAL_SOCKET must reject cobblestone");
        level.setBlockAndUpdate(centralSocket.above(), ZSSRegistries.LIGHT_BLOCK.get().defaultBlockState());
        helper.assertTrue(level.getBlockState(centralSocket).getValue(MechanismBlocks.WeightSocket.ACTIVE),
                "CENTRAL_SOCKET did not activate with LIGHT_BLOCK");

        // The weight opens the lower vault and the first shutter but cannot solve the hammer wing.
        BlockPos eastGate = site.origin().offset(RoyalCrestCrypt.OBSERVATORY_GATE);
        BlockPos vaultGate = site.origin().offset(RoyalCrestCrypt.VAULT_GATE);
        BlockPos shutter = site.origin().offset(RoyalCrestCrypt.OBSERVATORY_SHUTTER);
        helper.assertTrue(level.getBlockState(vaultGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && level.getBlockState(shutter).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && !level.getBlockState(eastGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "Royal weight socket must open only its two gates");
        SongService.notifyListeners(player, songOfTime, 5, SongService.NOTIFY_RADIUS);
        helper.assertTrue(level.getBlockState(gateB).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                "Royal east route did not reopen");
        for (BlockPos peg : RoyalCrestCrypt.EAST_PEGS) {
            BlockPos pegPos = site.origin().offset(peg);
            BlockPos base = pegPos.north(6);
            int height = 0;
            for (int dy = 0; dy < 4; dy++) {
                BlockPos mark = base.above(dy);
                if (dy == height && level.getBlockState(mark).is(ZSSRegistries.SECRET_STONE_PURPUR_BLOCK.get())) {
                    height++;
                } else {
                    helper.assertTrue(level.isEmptyBlock(mark)
                                    && level.getBlockState(mark.north()).is(ZSSRegistries.SECRET_STONE_STONE_BRICKS.get()),
                            "Ambiguous royal peg height at " + mark);
                }
            }
            helper.assertTrue(height > 0, "Missing royal peg height at " + base);
            helper.assertTrue(!gateOpen(level, eastGate), "Incomplete royal peg pattern opened the gallery");
            drivePeg(player, woodHammer, pegPos, 4 - height);
        }
        helper.assertTrue(level.getBlockState(eastGate).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && level.getBlockState(site.origin().offset(RoyalCrestCrypt.KEY_CHEST)).isAir(),
                "Hammer pattern must admit the archer before the key appears");
        BlockPos stand = site.origin().offset(RoyalCrestCrypt.OBSERVATORY_STAND);
        BlockPos crystal = site.origin().offset(RoyalCrestCrypt.OBSERVATORY_CRYSTAL);
        player.setPos(stand.getX() + .5, stand.getY(), stand.getZ() + .5);
        SongService.notifyListeners(player, songOfTime, 5, SongService.NOTIFY_RADIUS);
        assertRawSightline(helper, level, player, stand, crystal, "Royal observatory double shutter");
        PuzzleMechanismBlocks.CrystalSwitch.toggle(level, crystal, level.getBlockState(crystal));
        helper.assertTrue(level.getBlockState(site.origin().offset(RoyalCrestCrypt.OBSERVATORY_RETURN))
                .getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN), "Royal gallery has no return route");
        BlockPos reward = site.origin().offset(RoyalCrestCrypt.ROYAL_REWARD_CHEST);
        helper.assertTrue(level.getBlockState(reward).is(Blocks.CHEST)
                        && level.getBlockState(reward.above()).isAir()
                        && level.getBlockEntity(reward) instanceof ChestBlockEntity chest && !chest.isEmpty(),
                "Royal sanctuary needs an accessible, non-empty reward even without the lullaby");
        assertKeyChestAndUnlockDoor(helper, level, player,
                site.origin().offset(RoyalCrestCrypt.KEY_CHEST),
                site.origin().offset(RoyalCrestCrypt.SANCTUM_DOOR), "RoyalCrestCrypt");

        // 5. Grand Royal Sanctum: Zelda's Lullaby dissolves 2x2 ROYAL_BLOCK and reveals ROYAL_INVISIBLE_CHEST!
        BlockPos sanctumStand = site.origin().offset(RoyalCrestCrypt.SANCTUM_LULLABY_STAND);
        player.setPos(sanctumStand.getX() + 0.5, sanctumStand.getY(), sanctumStand.getZ() + 0.5);
        SongService.notifyListeners(player, lullaby, 5, SongService.NOTIFY_RADIUS);
        for (BlockPos rel : BlockPos.betweenClosed(RoyalCrestCrypt.INNER_SEAL_MIN, RoyalCrestCrypt.INNER_SEAL_MAX)) {
            helper.assertTrue(level.getBlockState(site.origin().offset(rel)).getValue(MechanismBlocks.TimeBlock.ETHEREAL),
                    "Zelda's Lullaby did not dissolve 2x2 ROYAL_BLOCK seal at " + rel);
        }
        BlockState invChest = level.getBlockState(site.origin().offset(RoyalCrestCrypt.ROYAL_INVISIBLE_CHEST));
        helper.assertTrue(invChest.is(ZSSRegistries.CHEST_INVISIBLE.get())
                        && invChest.getValue(LockedChestBlock.VISIBLE)
                        && invChest.getValue(LockedChestBlock.UNLOCKED)
                        && level.getBlockState(site.origin().offset(RoyalCrestCrypt.ROYAL_BONUS_CHEST)).is(Blocks.CHEST),
                "Zelda's Lullaby did not reveal invisible chest or bonus chest missing");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers", timeoutTicks = 200)
    public static void allSecondaryVariantsBuildAuditAndSolveCleanly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        FakePlayer player = fakePlayer(level, "variant_solver");
        player.getAbilities().instabuild = false;

        // 1. Bomb Chamber v1 & v2
        PuzzleChamberCanvas bomb1 = buildOverworld(level, origin, PuzzleChamberTheme.BOMB_CHAMBER, 1, 1, Rotation.NONE, 41);
        assertCleanEventDungeon(helper, level, bomb1, 31, 31, 31, "BombChamber v1");
        helper.assertTrue(level.getBlockState(toWorld(bomb1, BombChamberBuilder.b1TrueBlastForVariant(1))).is(ZSSRegistries.SECRET_STONE_SANDSTONE.get()),
                "BombChamber v1 true B1 blast bay missing");
        solveBombChamber(helper, bomb1, player, 1);

        PuzzleChamberCanvas bomb2 = buildOverworld(level, origin, PuzzleChamberTheme.BOMB_CHAMBER, 2, 2, Rotation.CLOCKWISE_90, 41);
        assertCleanEventDungeon(helper, level, bomb2, 31, 31, 31, "BombChamber v2");
        helper.assertTrue(level.getBlockState(toWorld(bomb2, BombChamberBuilder.b1TrueBlastForVariant(2))).is(ZSSRegistries.SECRET_STONE_ICE.get()),
                "BombChamber v2 true B1 blast bay missing");
        solveBombChamber(helper, bomb2, player, 2);

        // 2. Time Corridor v1 (zero glass sky-walkways, mirrored Solar & Hydro!)
        BlockPos timeOrigin = origin.offset(0, 0, 7);
        PuzzleChamberCanvas time1 = buildOverworld(level, timeOrigin, PuzzleChamberTheme.TIME_CORRIDOR, 1, 0, Rotation.NONE, 43);
        // The bomb trials reused this volume in the same tick. Their floating drops
        // are valid hookshot targets and can intercept shots from the drained wells.
        level.getEntitiesOfClass(ItemEntity.class, new AABB(origin, timeOrigin.offset(31, 33, 31)))
                .forEach(ItemEntity::discard);
        assertCleanEventDungeon(helper, level, time1, 31, 33, 31, "TimeCorridor v1");
        assertTimeCorridorNoGlassWalkwaysAndTimeBudget(helper, level, time1, "TimeCorridor v1");
        verifyTimeRoute(helper, time1, player, true);

        // 3. Strength Trial v1 (single HEAVY_BLOCK Titan Vault!)
        PuzzleChamberCanvas strength1 = buildOverworld(level, origin, PuzzleChamberTheme.STRENGTH_TRIAL, 1, 0, Rotation.CLOCKWISE_90, 41);
        assertCleanEventDungeon(helper, level, strength1, 31, 31, 31, "StrengthTrial v1");
        assertSinglePostGameHeavySeal(helper, level, strength1, StrengthTrialBuilder.V1_B3_TITAN_HEAVY_LOWER, "StrengthTrial v1");
        solveStrengthTrial(helper, strength1, player, true);
        helper.assertTrue(level.getBlockState(toWorld(strength1, StrengthTrialBuilder.V1_B3_REWARD_CHEST)).is(Blocks.CHEST)
                        && level.getBlockState(toWorld(strength1, StrengthTrialBuilder.V1_B3_TITAN_CHEST)).is(Blocks.CHEST),
                "StrengthTrial v1 missing reward or Titan vault chests");

        // 4. Magma Vault v1, including the rotated counterweight and both sight lines.
        PuzzleChamberCanvas magma1 = buildNether(level, origin, PuzzleChamberTheme.MAGMA_VAULT, 1, 1, Rotation.CLOCKWISE_180);
        assertCleanEventDungeon(helper, level, magma1, 31, 33, 31, "MagmaVault v1");
        assertMagmaGauges(helper, magma1, true);
        solveMagmaFirstFloor(helper, magma1, true);
        solveMagmaSecondFloor(helper, magma1, true);
        solveMagmaThirdFloor(helper, magma1, true);
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Shared Structural & Gameplay Verification Helpers
    // -------------------------------------------------------------------------

    static void assertCleanEventDungeon(GameTestHelper helper, ServerLevel level,
                                                PuzzleChamberCanvas canvas, int w, int h, int d, String label) {
        int gossipStones = 0;
        int circles = 0;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    BlockState st = level.getBlockState(canvas.toWorld(x, y, z));
                    if (st.is(ZSSRegistries.GOSSIP_STONE.get())) gossipStones++;
                    helper.assertTrue(!st.is(ZSSRegistries.INSCRIPTION.get()),
                            label + " must contain ZERO song INSCRIPTION blocks at (" + x + "," + y + "," + z + ")");
                    helper.assertTrue(!st.is(Blocks.IRON_DOOR),
                            label + " must contain ZERO vanilla IRON_DOOR at (" + x + "," + y + "," + z + ")");
                    if (st.is(ZSSRegistries.RETURN_CIRCLE.get())) {
                        circles++;
                        assertReturnCircle(helper, canvas.toWorld(x, y, z));
                    } else {
                        helper.assertTrue(!(st.getBlock() instanceof CarpetBlock), label + " unexpected carpet");
                    }
                    helper.assertTrue(!st.is(Blocks.REDSTONE_WIRE) && !st.is(Blocks.REDSTONE_LAMP)
                                    && !st.is(Blocks.REPEATER) && !st.is(Blocks.COMPARATOR) && !st.is(Blocks.OBSERVER),
                            label + " must contain ZERO legacy redstone circuitry/lamps at (" + x + "," + y + "," + z + "): " + st);
                }
            }
        }
        helper.assertTrue(gossipStones == 1, label + " must retain the single entrance Gossip Stone");
        helper.assertTrue(circles == 1, label + " needs exactly one return circle");
    }

    private static BlockPos assertReturnCircle(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getBlockEntity(pos) instanceof ReturnCircleBlock.Destination,
                "No return circle at " + pos);
        var circle = (ReturnCircleBlock.Destination) level.getBlockEntity(pos);
        var restored = new ReturnCircleBlock.Destination(pos, circle.getBlockState());
        restored.load(circle.saveWithoutMetadata());
        BlockPos target = restored.entrance();
        for (BlockPos tile : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            helper.assertTrue(level.getBlockState(tile.below()).isFaceSturdy(level, tile.below(), Direction.UP)
                            && (tile.equals(pos) || level.isEmptyBlock(tile)),
                    "The 3x3 return circle at " + pos + " overlaps an obstacle or hole at " + tile);
        }
        helper.assertTrue(target != null && target.equals(circle.entrance())
                        && level.noCollision(new AABB(pos).move(0, 0.0625, 0).expandTowards(0, 0.8, 0))
                        && level.getBlockState(target.below()).isFaceSturdy(level, target.below(), Direction.UP)
                        && level.noCollision(new AABB(target).expandTowards(0, 1, 0)),
                "Missing floor or blocked return path from " + pos + " to " + target);
        return target;
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void secretRoomLimitsFollowStructureInterior(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos feet = origin.offset(15, 23, 8);
        BlockPos floor = feet.east(2).below();
        var theme = PuzzleChamberTheme.BOMB_CHAMBER;
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(theme.structureId());
        var chunk = level.getChunkAt(feet);
        var starts = new java.util.HashMap<>(chunk.getAllStarts());
        var references = new java.util.HashMap<>(chunk.getAllReferences());
        var piece = new PuzzleChamberPiece(theme, 0, 0, origin, Rotation.NONE, 41, 0);
        List<Component> messages = new ArrayList<>();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[ZSS_Room]")) {
            @Override public void displayClientMessage(Component message, boolean overlay) { messages.add(message); }
        };
        try {
            chunk.setStartForStructure(structure, new StructureStart(structure, chunk.getPos(), 0, new PiecesContainer(List.of(piece))));
            chunk.addReferenceForStructure(structure, chunk.getPos().toLong());
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            player.setPos(Vec3.atBottomCenterOf(feet));
            player.getAbilities().instabuild = false;
            helper.assertTrue(SecretRoomBounds.contains(player) && piece.containsInterior(origin.offset(15, 34, 3))
                    && !piece.containsInterior(origin.offset(15, 34, 12)), "Room boundary missed the shaft or included terrain");
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false);
            InteractionHand hand = InteractionHand.MAIN_HAND;
            var stone = new ItemStack(Items.STONE);
            player.setItemInHand(hand, stone);
            helper.assertTrue(stone.useOn(new UseOnContext(player, hand, hit)) == InteractionResult.FAIL
                            && stone.getCount() == 1 && level.isEmptyBlock(floor.above())
                            && messages.size() == 1 && messages.get(0).getStyle().getColor().getValue() == 0xFF5555,
                    "Room allowed construction or missed the red warning");
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            helper.assertTrue(player.gameMode.useItemOn(player, level, stone, hand, hit).consumesAction()
                            && level.getBlockState(floor.above()).is(Blocks.STONE) && stone.getCount() == 1,
                    "Creative room construction failed or consumed a normal block");
            level.removeBlock(floor.above(), false);
            player.setShiftKeyDown(true);
            var creativeJar = new ItemStack(ZSSRegistries.CERAMIC_JAR_ITEM.get());
            player.setItemInHand(InteractionHand.OFF_HAND, creativeJar);
            helper.assertTrue(player.gameMode.useItemOn(player, level, creativeJar, InteractionHand.OFF_HAND, hit).consumesAction()
                            && level.getBlockState(floor.above()).is(ZSSRegistries.CERAMIC_JAR.get()),
                    "Creative room rejected a sneaking offhand placement");
            level.removeBlock(floor.above(), false);
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var item : List.of(Items.WATER_BUCKET, Items.LAVA_BUCKET, Items.LILY_PAD)) {
                player.setItemInHand(hand, new ItemStack(item));
                helper.assertTrue(ForgeHooks.onItemRightClick(player, hand) == null, "Creative room blocked " + item);
            }
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var jar = new ItemStack(ZSSRegistries.CERAMIC_JAR_ITEM.get());
            player.setItemInHand(hand, jar);
            helper.assertTrue(jar.useOn(new UseOnContext(player, hand, hit)) == InteractionResult.PASS,
                    "Room blocked throwing a jar while aiming at a block");
            player.setShiftKeyDown(true);
            helper.assertTrue(jar.useOn(new UseOnContext(player, hand, hit)) == InteractionResult.FAIL
                    && level.isEmptyBlock(floor.above()), "Sneaking bypassed the placement limit with a jar");
            player.setShiftKeyDown(false);
            var held = new ItemStack(ZSSRegistries.getItem("held_block"));
            held.getOrCreateTag().put("block_state", NbtUtils.writeBlockState(Blocks.STONE.defaultBlockState()));
            for (ItemStack allowed : List.of(held, new ItemStack(Items.TORCH), new ItemStack(Items.SOUL_LANTERN),
                    new ItemStack(ZSSRegistries.PEG_WOODEN_ITEM.get()), new ItemStack(ZSSRegistries.PEG_RUSTY_ITEM.get()))) {
                player.setItemInHand(hand, allowed);
                helper.assertTrue(allowed.useOn(new UseOnContext(player, hand, hit)).consumesAction()
                        && !level.isEmptyBlock(floor.above()), "Allowed placement failed for " + allowed);
                level.removeBlock(floor.above(), false);
            }
            var riptide = new ItemStack(Items.TRIDENT);
            riptide.enchant(Enchantments.RIPTIDE, 1);
            for (var denied : List.of(riptide, new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.WATER_BUCKET))) {
                player.setItemInHand(hand, denied);
                helper.assertTrue(ForgeHooks.onItemRightClick(player, hand) == InteractionResult.FAIL, "Room allowed " + denied);
            }
            for (var allowed : List.of(new ItemStack(Items.TRIDENT), new ItemStack(ZSSRegistries.getItem("standard_bomb")))) {
                player.setItemInHand(hand, allowed);
                helper.assertTrue(ForgeHooks.onItemRightClick(player, hand) == null, "Room blocked " + allowed);
            }
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            player.setOnGround(false);
            helper.assertTrue(!player.tryToStartFallFlying(), "Gliding began inside a room");
            player.setPos(Vec3.atBottomCenterOf(origin.offset(15, 42, 8)));
            player.setItemInHand(hand, new ItemStack(Items.ENDER_PEARL));
            helper.assertTrue(!SecretRoomBounds.contains(player) && ForgeHooks.onItemRightClick(player, hand) == null
                            && player.tryToStartFallFlying(), "Restrictions persisted above the room");
        } finally {
            chunk.setAllStarts(starts);
            chunk.setAllReferences(references);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void returnCircleRequiresThreeContinuousSeconds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var canvas = buildOverworld(level, helper.absolutePos(new BlockPos(2, 2, 2)), PuzzleChamberTheme.BOMB_CHAMBER,
                0, 0, Rotation.COUNTERCLOCKWISE_90, 43);
        BlockPos circle = canvas.toWorld(11, 3, 25);
        Vec3 center = Vec3.atBottomCenterOf(circle).add(0, 0.0625, 0);
        var player = MagicMirrorGameTests.testPlayer(helper);
        try {
            player.setPos(center);
            player.setOnGround(true);
            var tick = new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player);
            for (int i = 0; i <= 100; i++) {
                player.tickCount++;
                if (i == 40) player.setPos(center.add(0.45, 0, 0));
                if (i == 41) player.setPos(center);
                ReturnCircleBlock.tick(tick);
                helper.assertTrue(player.blockPosition().equals(circle), "The outer rim failed to cancel the countdown");
            }
            player.tickCount++;
            ReturnCircleBlock.tick(tick);
            helper.assertTrue(player.blockPosition().equals(canvas.toWorld(15, 44, 6))
                            && player.getDeltaMovement().equals(Vec3.ZERO) && player.fallDistance == 0,
                    "The circle did not return the player to this chamber's surface entrance after 60 ticks");
        } finally {
            player.getAdvancements().stopListening();
            player.discard();
        }
        helper.succeed();
    }

    private static void assertTimeCorridorNoGlassWalkwaysAndTimeBudget(GameTestHelper helper, ServerLevel level,
                                                                       PuzzleChamberCanvas canvas, String label) {
        int[] timeByBand = new int[3];
        for (int x = 0; x < 31; x++) {
            for (int y = 0; y < 33; y++) {
                for (int z = 0; z < 31; z++) {
                    BlockState st = level.getBlockState(canvas.toWorld(x, y, z));
                    helper.assertTrue(!st.is(ZSSRegistries.SEALED_GLASS.get()),
                            label + " must contain ZERO overhead SEALED_GLASS viewing walkways at (" + x + "," + y + "," + z + ")");
                    if (st.is(ZSSRegistries.TIME_BLOCK.get())) {
                        int band = y <= 11 ? 0 : (y <= 21 ? 1 : 2);
                        timeByBand[band]++;
                    }
                }
            }
        }
        for (int band = 0; band < 3; band++) {
            helper.assertTrue(timeByBand[band] <= 14,
                    label + " floor band " + band + " exceeded safe TIME_BLOCK budget (<= 14): " + timeByBand[band]);
        }
    }

    private static void assertSinglePostGameHeavySeal(GameTestHelper helper, ServerLevel level,
                                                      PuzzleChamberCanvas canvas, BlockPos expectedBottomLocal,
                                                      String label) {
        BlockPos expectedTopLocal = expectedBottomLocal.above();
        int heavyCount = 0;
        for (int x = 0; x < 31; x++) {
            for (int y = 0; y < 31; y++) {
                for (int z = 0; z < 31; z++) {
                    if (level.getBlockState(canvas.toWorld(x, y, z)).is(ZSSRegistries.HEAVY_BLOCK.get())) {
                        BlockPos local = new BlockPos(x, y, z);
                        helper.assertTrue(local.equals(expectedBottomLocal) || local.equals(expectedTopLocal),
                                label + " placed forbidden mid-dungeon HEAVY_BLOCK at " + local);
                        heavyCount++;
                    }
                }
            }
        }
        helper.assertTrue(heavyCount == 2,
                label + " must have exactly 2 HEAVY_BLOCK tiles forming 1 post-game seal, found " + heavyCount);
    }

    private static void assertRawSightline(GameTestHelper helper, ServerLevel level, FakePlayer player,
                                           BlockPos worldFrom, BlockPos worldTo, String label) {
        double dist = Vec3.atBottomCenterOf(worldFrom).add(0, 1.62, 0).distanceTo(Vec3.atCenterOf(worldTo));
        helper.assertTrue(dist <= 11.95D, label + " exceeds base 12-block tool range: " + String.format("%.2f", dist));
        assertVisible(helper, level, player, worldFrom, worldTo, label);
    }

    private static void assertVisible(GameTestHelper helper, ServerLevel level, FakePlayer player,
                                      BlockPos worldFrom, BlockPos worldTo, String label) {
        Vec3 eye = Vec3.atBottomCenterOf(worldFrom).add(0, 1.62, 0);
        Vec3 target = Vec3.atCenterOf(worldTo);
        BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(worldTo),
                label + " obstructed by " + hit.getBlockPos() + " (" + level.getBlockState(hit.getBlockPos()) + ")");
    }

    private static void assertLockedDungeonDoor(GameTestHelper helper, ServerLevel level, BlockPos doorPos, String label) {
        BlockState st = level.getBlockState(doorPos);
        helper.assertTrue(st.is(ZSSRegistries.DUNGEON_IRON_DOOR.get())
                        && !st.getValue(DungeonIronDoorBlock.UNLOCKED)
                        && !st.getValue(DungeonIronDoorBlock.OPEN),
                label + " must have locked DUNGEON_IRON_DOOR at " + doorPos + ", found " + st);
    }

    private static void assertKeyChestAndUnlockDoor(GameTestHelper helper, ServerLevel level, FakePlayer player,
                                                    BlockPos chestPos, BlockPos doorPos, String label) {
        helper.assertTrue(level.getBlockState(chestPos).is(Blocks.CHEST)
                        && level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest
                        && chest.getItem(13).is(ZSSRegistries.getItem("small_key"))
                        && chest.getItem(13).getCount() == 1,
                label + " did not spawn Small Key Chest at " + chestPos);
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        ItemStack key = chest.removeItem(13, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        assertLockedDungeonDoor(helper, level, doorPos, label);
        useBlock(level, doorPos, player);
        helper.assertTrue(level.getBlockState(doorPos).getValue(DungeonIronDoorBlock.UNLOCKED)
                        && level.getBlockState(doorPos).getValue(DungeonIronDoorBlock.OPEN)
                        && player.getMainHandItem().isEmpty(),
                label + " earned Small Key did not unlock DUNGEON_IRON_DOOR at " + doorPos);
    }

    private static void smashPegsToTargets(ServerLevel level, PuzzleChamberCanvas canvas, FakePlayer player,
                                           ItemStack hammer, List<BlockPos> localPegs, int[] targets) {
        for (int i = 0; i < localPegs.size(); i++) {
            BlockPos pegPos = toWorld(canvas, localPegs.get(i));
            player.setShiftKeyDown(true);
            for (int h = 0; h < targets[i]; h++) {
                ZSSBlockInteractions.smash(level, pegPos, player, hammer, ZSSBlockInteractions.Weight.MEDIUM, Direction.UP);
            }
            player.setShiftKeyDown(false);
        }
    }

    private static void useBlock(ServerLevel level, BlockPos pos, FakePlayer player) {
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    @GameTest(template = "zssgametests.puzzle_empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void onlySolvedPuzzlesPlayDiscoverySound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PuzzleChamberCanvas c = buildOverworld(level, helper.absolutePos(new BlockPos(2, 2, 2)),
                PuzzleChamberTheme.BOMB_CHAMBER, 0, 0, Rotation.NONE, 41);
        FakePlayer player = fakePlayer(level, "[ZSS_Chimes]");
        player.getAbilities().instabuild = false;
        SoundEvent success = ZSSRegistries.SECRET_MEDLEY.get();
        List<SoundEvent> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> capture = event -> {
            if (event.getLevel() != level || event.getSound() == null) return;
            SoundEvent sound = event.getSound().value();
            if (sound == success || sound == SoundEvents.AMETHYST_BLOCK_CHIME) heard.add(sound);
        };
        MinecraftForge.EVENT_BUS.addListener(capture);
        try {
            useBlock(level, c.toWorld(28, 17, 17), player);
            helper.assertTrue(level.getBlockState(c.toWorld(5, 14, 15)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                            && heard.isEmpty(), "Exposing the dams must not announce a solution");
            for (boolean open : new boolean[]{true, false, true}) {
                useBlock(level, toWorld(c, BombChamberBuilder.V0_B3_WEST_CRYSTAL), player);
                helper.assertTrue(level.getBlockState(c.toWorld(8, 4, 14)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == open
                                && heard.isEmpty(), "A reversible shutter played a puzzle chime");
            }

            // Prepare the two breaches, then solve the actual two-gate controller.
            level.removeBlock(toWorld(c, BombChamberBuilder.V0_B1_TRUE_BLAST), false);
            level.removeBlock(c.toWorld(11, 27, 25), false);
            BlockPos crystal = toWorld(c, BombChamberBuilder.V0_B1_CRYSTAL);
            useBlock(level, crystal, player);
            helper.assertTrue(level.getBlockState(toWorld(c, BombChamberBuilder.B1_CACHE_SHUTTER))
                            .getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) && heard.equals(List.of(success)),
                    "Opening two permanent gates must play exactly one discovery sound");
            heard.clear();
            useBlock(level, crystal, player);
            useBlock(level, crystal, player);
            helper.assertTrue(heard.isEmpty(), "A solved crystal replayed its chime");
            blast(helper, c, player, new BlockPos(5, 23, 7));
            helper.assertTrue(heard.equals(List.of(success)), "The key chest and its gate must share a single sound");
            heard.clear();
            assertKeyChestAndUnlockDoor(helper, level, player, toWorld(c, BombChamberBuilder.V0_B1_KEY_CHEST),
                    toWorld(c, BombChamberBuilder.V0_B1_DOOR), "B1 sound");
            helper.assertTrue(heard.isEmpty(), "Using a small key replayed the puzzle chime");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(capture);
        }
        helper.succeed();
    }

    private static void assertBombLightClue(GameTestHelper helper, PuzzleChamberCanvas c, int variant) {
        Block light = variant == 1 ? Blocks.GLOWSTONE : Blocks.SEA_LANTERN;
        int gate = countLightDots(helper, c, 5, 7, light);
        int correctX = BombChamberBuilder.b1TrueBlastForVariant(variant).getX();
        List<Integer> counts = new ArrayList<>();
        for (int x : new int[]{5, 15, 24}) {
            int count = countLightDots(helper, c, x, 14, light);
            counts.add(count);
            helper.assertTrue((count == gate) == (x == correctX), "B1 lights point to the wrong wall at " + x);
        }
        helper.assertTrue(counts.containsAll(List.of(1, 2, 3)), "B1 must offer three distinct light counts");
    }

    private static int countLightDots(GameTestHelper helper, PuzzleChamberCanvas c, int x, int z, Block light) {
        int count = 0;
        for (int dx = -2; dx <= 3; dx++) {
            for (int y = 26; y <= 28; y++) {
                BlockPos pos = c.toWorld(x + dx, y, z);
                if (!helper.getLevel().getBlockState(pos).is(light)) continue;
                count++;
                for (Direction direction : Direction.values()) {
                    helper.assertTrue(!helper.getLevel().getBlockState(pos.relative(direction)).is(light),
                            "B1 light dots touch at " + pos);
                }
            }
        }
        return count;
    }

    private static void solveBombChamber(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, int v) {
        assertBombLightClue(helper, c, v);
        breachBombDam(helper, c, player, v);
        finishBombChamber(helper, c, player, v);
    }

    private static void breachBombDam(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, int v) {
        ServerLevel level = helper.getLevel();
        BlockPos entrance = new BlockPos(15, 23, 6);
        boolean mirror = v == 2;
        BlockPos inlet = new BlockPos(15, 23, 17);
        BlockPos seal = BombChamberBuilder.b1TrueBlastForVariant(v);
        blast(helper, c, player, new BlockPos(5, 23, 8));
        helper.assertTrue(level.getBlockState(c.toWorld(5, 24, 6)).getBlock() instanceof MechanismBlocks.SecretStone
                && !canWalk(level, c, entrance, inlet), "B1 cache or inlet accessible too early");
        blast(helper, c, player, seal.north().below());
        helper.assertTrue(canWalk(level, c, entrance, inlet), "B1 main breach is not walkable");
        for (int z = 18; z <= 23; z++) {
            for (int y = 21; y <= (z < 22 ? 22 : 25); y++) {
                helper.assertTrue(level.getBlockState(c.toWorld(15, y, z)).is(Blocks.WATER),
                        "B1 submerged passage obstructed at " + y + ", " + z);
            }
        }
        int fromBank = mirror ? 13 : 18;
        int firingX = mirror ? 18 : 13;
        BlockPos throwing = new BlockPos(fromBank, 26, 25);
        BlockPos firing = new BlockPos(firingX, 26, 25);
        BlockPos cover = new BlockPos(mirror ? 19 : 11, 27, 25);
        BlockPos exit = new BlockPos(mirror ? 11 : 19, 26, 21);
        helper.assertTrue(canWalk(level, c, new BlockPos(fromBank, 26, 23), throwing)
                && canWalk(level, c, new BlockPos(firingX, 26, 23), firing)
                && !canWalk(level, c, throwing, exit), "B1 balcony or shortcut in wrong state");
        assertRawSightline(helper, level, player, toWorld(c, throwing), toWorld(c, cover), "B1 cross-pool throw");
        player.setPos(Vec3.atBottomCenterOf(toWorld(c, throwing)));
        var bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
        bomb.shootFromRotation(player, 0, c.rotation().rotate(mirror ? Direction.EAST : Direction.WEST).toYRot(), 0, 0.9F, 0);
        for (int tick = 0; tick < 70 && !bomb.isRemoved(); tick++) bomb.tick();
        helper.assertTrue(level.getBlockState(toWorld(c, cover)).isAir()
                && !canWalk(level, c, throwing, exit), "B1 bomb must uncover the slit without opening the shortcut");
        shootSwitch(helper, c, player, firing, new BlockPos(mirror ? 27 : 3, 27, 25));
        BlockPos key = toWorld(c, BombChamberBuilder.V0_B1_KEY_CHEST);
        helper.assertTrue(level.getBlockState(c.toWorld(5, 24, 7)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                && level.getBlockState(key).isAir(), "B1 crystal must expose the second wall, not hand out the key");
        blast(helper, c, player, new BlockPos(5, 23, 7));
        int stairX = v == 2 ? 8 : 27;
        helper.assertTrue(canWalk(level, c, throwing, exit)
                        && canWalk(level, c, new BlockPos(exit.getX(), 23, 20), new BlockPos(4, 23, 3))
                && canWalk(level, c, entrance, new BlockPos(stairX, 23, 23)), "B1 key or stairs cut off");
        assertKeyChestAndUnlockDoor(helper, level, player, key, c.toWorld(stairX, 23, 24), "B1");

        BlockPos dam = BombChamberBuilder.b2DamBlastForVariant(v);
        BlockPos b2Entry = new BlockPos(v == 2 ? 4 : 23, 13, 25);
        BlockPos pool = new BlockPos(15, 13, 11);
        boolean east = v == 1;
        helper.assertTrue(canWalk(level, c, b2Entry, new BlockPos(14, 13, 25))
                && !canWalk(level, c, b2Entry, pool), "B2 must start with the low entrance shut");
        for (int i = 0; i < 3; i++) {
            assertTimeClearance(helper, c, new BlockPos(14, 14 + i, 24 - i));
            helper.assertTrue(level.getBlockState(c.toWorld(14, 15, 20 - i)).is(Blocks.WATER),
                    "B2 swim to the island missing");
        }
        blast(helper, c, player, dam.south(2).below());
        helper.assertTrue(level.getBlockState(toWorld(c, dam)).getBlock() instanceof MechanismBlocks.SecretStone
                && level.getBlockState(c.toWorld(12, 14, 15)).is(Blocks.WATER), "B2 blast bypassed the high shot");
        BlockPos bank = new BlockPos(east ? 13 : 17, 16, 17);
        helper.assertTrue(canWalk(level, c, new BlockPos(14, 16, 17), bank), "B2 high firing ledge missing");
        shootSwitch(helper, c, player, bank, new BlockPos(east ? 2 : 28, 17, 17));
        helper.assertTrue(canWalk(level, c, b2Entry, dam.south().below())
                && level.getBlockState(c.toWorld(12, 14, 15)).is(Blocks.WATER), "B2 shot must only expose the dams");
        BlockState cisternWall = level.getBlockState(c.toWorld(east ? 21 : 9, 14, 11));
        helper.assertTrue(cisternWall.getBlock() instanceof MechanismBlocks.SecretStone
                        && cisternWall.getValue(MechanismBlocks.SecretStone.UNBREAKABLE),
                "B2 must conceal the flooded conduit behind the original wall");
        assertBombConduit(helper, c, east, false, true);
        for (int x = 10; x <= 20; x++) {
            for (int z = 10; z <= 12; z++) {
                helper.assertTrue(level.getBlockState(c.toWorld(x, 15, z)).is(Blocks.WATER),
                        "B2 raised masonry in the full pool at " + x + ", " + z);
            }
        }
        blast(helper, c, player, dam.south().below());
        BlockPos drain = c.toWorld(east ? 28 : 2, 14, 13);
        BlockPos stand = new BlockPos(east ? 25 : 5, 13, 13);
        BlockState blue = level.getBlockState(drain);
        helper.assertTrue(blue.is(ZSSRegistries.CRYSTAL_SWITCH.get())
                        && !blue.getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE)
                        && level.getBlockState(c.toWorld(12, 15, 15)).is(Blocks.WATER)
                        && level.getBlockState(c.toWorld(11, 15, 20)).is(Blocks.WATER)
                        && !level.getBlockState(c.toWorld(11, 15, 21)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && level.getBlockState(c.toWorld(east ? 7 : 23, 14, 5)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "B2 breach must expose a blue switch without draining or closing the cache");
        helper.assertTrue(canWalk(level, c, b2Entry, stand), "B2 drain crystal alcove is unreachable");
        assertRawSightline(helper, level, player, toWorld(c, stand), drain, "B2 drain crystal");
        player.setPos(Vec3.atBottomCenterOf(toWorld(c, stand)));
        useBlock(level, drain, player);
        assertCisternLevel(helper, c, east, true);
        // Cycling the water before the blast must not unlock the exit.
        assertIronPassage(helper, c, false);
        useBlock(level, drain, player);
        assertCisternLevel(helper, c, east, false);
        useBlock(level, drain, player);
        assertIronPassage(helper, c, false);
    }

    private static void assertBombConduit(GameTestHelper helper, PuzzleChamberCanvas c,
                                               boolean east, boolean low, boolean concealed) {
        ServerLevel level = helper.getLevel();
        int crystal = east ? 28 : 2;
        int dx = east ? -1 : 1;
        for (int i = 1; i <= (concealed ? 6 : 7); i++) {
            BlockPos pos = c.toWorld(crystal + i * dx, 14, 11);
            BlockState state = level.getBlockState(pos);
            if (i == 1 && state.is(ZSSRegistries.SECRET_STONE_MOSSY_COBBLESTONE.get())) continue;
            helper.assertTrue(low ? state.isAir() : state.is(Blocks.WATER) && state.getFluidState().isSource(),
                    "B2 bomb conduit at " + pos + " expected " + (low ? "air" : "source water") + ", got " + state);
        }
    }

    private static void assertCisternLevel(GameTestHelper helper, PuzzleChamberCanvas c, boolean east, boolean low) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getBlockState(c.toWorld(east ? 28 : 2, 14, 13)).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE) == low
                        && level.getBlockState(c.toWorld(east ? 2 : 28, 18, 10)).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE) == low
                        && level.getBlockState(c.toWorld(east ? 2 : 28, 13, 3)).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE) == low
                        && level.getBlockState(c.toWorld(east ? 7 : 23, 14, 5)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) != low,
                "B2 water switches and cache shutter disagree");
        assertBombConduit(helper, c, east, low, false);
        for (int x = 11; x <= 12; x++) {
            for (int y = 14; y <= 15; y++) {
                BlockState gate = level.getBlockState(c.toWorld(x, y, 21));
                helper.assertTrue(gate.is(ZSSRegistries.PUZZLE_GATE.get())
                                && gate.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == low
                                && level.getBlockState(c.toWorld(x + 7, y, 21)).is(ZSSRegistries.SEALED_GLASS.get())
                                && level.getBlockState(c.toWorld(x, y, 20)).is(low ? Blocks.AIR : Blocks.WATER),
                        "B2 2x2 sluice, glass or waterline incorrect");
            }
            helper.assertTrue(level.getBlockState(c.toWorld(x, 13, 20)).is(Blocks.WATER)
                            && level.getFluidState(c.toWorld(x, 13, 22)).isEmpty(),
                    "B2 bottom layer missing or entrance flooded");
        }
        helper.assertTrue(level.getBlockState(c.toWorld(east ? 20 : 10, 14, 11)).is(low ? Blocks.AIR : Blocks.WATER),
                "B2 conduit leaked into the drained pool");
    }

    private static void assertCisternSteps(GameTestHelper helper, PuzzleChamberCanvas c) {
        assertCisternStair(helper, c, 12, 13, 22, Direction.NORTH);
        assertTimeClearance(helper, c, new BlockPos(12, 14, 21));
        for (int x = 15; x <= 16; x++) {
            assertCisternStair(helper, c, x, 13, 5, Direction.SOUTH);
            helper.assertTrue(canWalk(helper.getLevel(), c, new BlockPos(x, 14, 10), new BlockPos(x, 14, 6)),
                    "B2 blast must leave the north landing passable");
        }
    }

    private static void assertCisternStair(GameTestHelper helper, PuzzleChamberCanvas c,
                                           int x, int y, int z, Direction up) {
        BlockState step = helper.getLevel().getBlockState(c.toWorld(x, y, z));
        helper.assertTrue(step.getBlock() instanceof StairBlock && step.getValue(StairBlock.HALF) == Half.BOTTOM
                        && step.getValue(StairBlock.FACING) == c.rotation().rotate(up),
                "B2 missing or reversed stair at " + x + ", " + y + ", " + z);
        assertTimeClearance(helper, c, new BlockPos(x, y + 1, z));
    }

    private static void assertIronPassage(GameTestHelper helper, PuzzleChamberCanvas c, boolean open) {
        for (int x = 15; x <= 16; x++) {
            assertDryPassage(helper, c, x, 14, 9, x, 8, 2, open);
        }
    }

    private static void assertDryPassage(GameTestHelper helper, PuzzleChamberCanvas c, int x, int baseY, int z,
                                         int outX, int outZ, int height, boolean open) {
        ServerLevel level = helper.getLevel();
        for (int y = baseY; y < baseY + height; y++) {
            BlockPos pos = c.toWorld(x, y, z);
            BlockState gate = level.getBlockState(pos);
            helper.assertTrue(gate.is(ZSSRegistries.PUZZLE_GATE.get())
                            && gate.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == open
                            && gate.getCollisionShape(level, pos).isEmpty() == open
                            && level.getFluidState(c.toWorld(outX, y, outZ)).isEmpty(),
                    "Expected a dry passage with open=" + open + " at " + pos);
        }
    }

    private static void finishBombChamber(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, int v) {
        ServerLevel level = helper.getLevel();
        boolean east = v == 1;
        BlockPos b2Entry = new BlockPos(v == 2 ? 4 : 23, 13, 25);
        BlockPos pool = new BlockPos(15, 13, 11);
        assertConduitBlast(helper, c, player, v, b2Entry, pool);
        assertKeyRoomWaterSwitch(helper, c, player, east);
        // Throw from the one-block-deep pool onto the low sill.
        player.setPos(Vec3.atBottomCenterOf(toWorld(c, pool)));
        player.setDeltaMovement(Vec3.ZERO);
        var bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
        bomb.shootFromRotation(player, -10, c.rotation().rotate(Direction.NORTH).toYRot(), 0, 0.9F, 0);
        for (int i = 0; i < 70 && !bomb.isRemoved(); i++) bomb.tick();
        assertCisternSteps(helper, c);
        helper.assertTrue(canTraverse(level, c, pool, new BlockPos(16, 13, 11), true)
                        && canWalk(level, c, new BlockPos(15, 13, 3), east ? new BlockPos(26, 13, 7) : new BlockPos(7, 13, 4)),
                "B2 key alcove or north passage is blocked");
        assertKeyChestAndUnlockDoor(helper, level, player, c.toWorld(east ? 2 : 28, 18, 11),
                east ? c.toWorld(26, 13, 6) : c.toWorld(6, 13, 4), "B2");
        assertBombBonusVault(helper, c, player, east);

        BlockPos b3Entry = east ? new BlockPos(23, 3, 4) : new BlockPos(4, 3, 7);
        BlockPos vault = new BlockPos(15, 3, 24);
        int wz = v == 0 ? 11 : 10;
        int ez = v == 1 ? 10 : 11;
        BlockPos west = new BlockPos(11, 3, wz);
        BlockPos right = new BlockPos(19, 3, ez);
        BlockPos westCrystal = new BlockPos(3, 4, wz);
        BlockPos eastCrystal = new BlockPos(27, 4, ez);
        BlockPos westBlast = new BlockPos(8, 3, 14);
        BlockPos eastBlast = new BlockPos(22, 3, 14);
        BlockPos gallery = new BlockPos(15, 3, 18);
        helper.assertTrue(canWalk(level, c, b3Entry, west) && canWalk(level, c, west, right)
                && canWalk(level, c, right, gallery), "B3 initial firing positions or center closed");
        blast(helper, c, player, westBlast.east());
        blast(helper, c, player, eastBlast.west());
        helper.assertTrue(level.getBlockState(toWorld(c, BombChamberBuilder.V0_B3_WEST_BLAST)).getBlock() instanceof MechanismBlocks.SecretStone
                && level.getBlockState(toWorld(c, BombChamberBuilder.V0_B3_EAST_BLAST)).getBlock() instanceof MechanismBlocks.SecretStone,
                "Blue/blue bypassed a side shutter");
        // Try double gold before either breach, then solve the wings in both orders.
        shootSwitch(helper, c, player, west, westCrystal);
        helper.assertTrue(level.getBlockState(toWorld(c, westBlast.above())).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && !level.getBlockState(toWorld(c, eastBlast.above())).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "Gold/blue must reveal only the west breach");
        shootSwitch(helper, c, player, right, eastCrystal);
        helper.assertTrue(!canWalk(level, c, b3Entry, gallery)
                        && !level.getBlockState(toWorld(c, westBlast.above())).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && !level.getBlockState(toWorld(c, eastBlast.above())).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && !level.getBlockState(c.toWorld(15, 4, 20)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                "Early double gold must close the center without revealing the final plug");
        for (boolean left : new boolean[]{!east, east}) {
            shootSwitch(helper, c, player, left ? right : west, left ? eastCrystal : westCrystal);
            BlockPos lane = left ? westBlast : eastBlast;
            helper.assertTrue(canWalk(level, c, b3Entry, lane)
                            && level.getBlockState(toWorld(c, lane.above())).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                    "B3 wrong color shutter opened");
            blast(helper, c, player, lane);
            shootSwitch(helper, c, player, left ? right : west, left ? eastCrystal : westCrystal);
            helper.assertTrue(canWalk(level, c, b3Entry, gallery)
                            && !level.getBlockState(c.toWorld(15, 4, 16)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                    "B3 side gallery must provide a return route on double gold");
            if (left != east) helper.assertTrue(!level.getBlockState(c.toWorld(15, 4, 20)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN),
                    "B3 final plug exposed after one breach");
        }
        helper.assertTrue(level.getBlockState(c.toWorld(15, 4, 20)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                && !canWalk(level, c, b3Entry, vault), "B3 must reveal the final blast panel");
        blast(helper, c, player, new BlockPos(15, 3, 20));
        helper.assertTrue(!canWalk(level, c, gallery, vault), "Double gold must not open the blue exit");
        shootSwitch(helper, c, player, right, eastCrystal);
        helper.assertTrue(!canWalk(level, c, gallery, vault), "The last seal requires both crystals blue");
        shootSwitch(helper, c, player, west, westCrystal);
        shootSwitch(helper, c, player, west, westCrystal); // extra shot cannot trap anyone in the treasury
        helper.assertTrue(canWalk(level, c, b3Entry, vault)
                && level.getBlockState(c.toWorld(15, 4, 26)).is(Blocks.CHEST)
                && level.getBlockState(c.toWorld(15, 5, 26)).isAir(), "B3 main chest blocked or damaged");
    }

    private static void assertKeyRoomWaterSwitch(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, boolean east) {
        ServerLevel level = helper.getLevel();
        int gate = east ? 9 : 21;
        int x = east ? 2 : 28;
        int front = east ? 3 : 27;
        BlockPos drain = c.toWorld(east ? 28 : 2, 14, 13);
        BlockPos second = c.toWorld(x, 18, 10);
        int foot = east ? 6 : 24;
        // The blast opens both gates without requiring another color change.
        for (int i = 0; i < 2; i++) {
            assertDryPassage(helper, c, gate, 16, 10 + i, foot, 10 + i, 3, true);
        }
        // Try both edges of the sill, a flat pool throw and a steeper lob into the opening.
        for (BlockPos from : List.of(new BlockPos(15, 13, 11), new BlockPos(15, 14, 10),
                new BlockPos(16, 14, 10), new BlockPos(east ? 13 : 17, 13, 10))) {
            player.setPos(Vec3.atBottomCenterOf(toWorld(c, from)));
            player.setDeltaMovement(Vec3.ZERO);
            var bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
            float pitch = from.getY() == 14 ? -14 : from.getZ() == 11 ? -24 : -32;
            bomb.shootFromRotation(player, pitch,
                    c.rotation().rotate(east ? Direction.WEST : Direction.EAST).toYRot(), 0, 0.9F, 0);
            for (int i = 0; i < 70 && !bomb.isRemoved(); i++) bomb.tick();
            helper.assertTrue(bomb.isRemoved() && level.getBlockState(second).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                    "B2 throw from " + from + " triggered the key switch, blast at " + bomb.position());
            assertCisternLevel(helper, c, east, true);
            assertIronPassage(helper, c, true);
        }
        useBlock(level, drain, player);
        assertCisternLevel(helper, c, east, false);
        assertIronPassage(helper, c, false);
        for (int z = 10; z <= 11; z++) {
            helper.assertTrue(level.getBlockState(c.toWorld(east ? 10 : 20, 15, z)).is(Blocks.WATER)
                            && canWalk(level, c, new BlockPos(gate, 16, z), new BlockPos(foot, 16, z))
                            && level.getBlockState(c.toWorld(x, 19, z)).isAir()
                            && !level.getBlockState(c.toWorld(east ? 1 : 29, 18, z)).isAir(),
                    "B2 high passage or 2x2 key room obstructed");
            for (int i = 1; i <= 6; i++) {
                int passageX = gate + (east ? -i : i);
                int feetY = i <= 3 ? 16 : i == 4 ? 17 : 18;
                for (int y = feetY; y < feetY + 3; y++) {
                    helper.assertTrue(level.isEmptyBlock(c.toWorld(passageX, y, z)),
                            "B2 key passage needs three clear blocks at " + passageX + ", " + y + ", " + z);
                }
            }
            // Walk the actual stair collision shapes with a standing player's bounding box.
            player.setPos(Vec3.atBottomCenterOf(c.toWorld(foot, 16, z)));
            player.setOnGround(true);
            Vec3 uphill = Vec3.atLowerCornerOf(c.rotation().rotate(east ? Direction.WEST : Direction.EAST).getNormal());
            for (int i = 0; i < 15; i++) {
                player.move(MoverType.SELF, uphill.scale(0.2).add(0, -0.08, 0));
            }
            helper.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(c.toWorld(front, 18, z))) < 0.01,
                    "B2 key stairs obstruct a standing player at " + player.position());
        }
        assertKeyStairs(helper, c, east);
        BlockPos feet = c.toWorld(front, 18, 10);
        assertRawSightline(helper, level, player, c.toWorld(front, 18, 11), c.toWorld(x, 18, 11), "B2 key chest");
        player.setPos(Vec3.atBottomCenterOf(feet));
        assertRawSightline(helper, level, player, feet, second, "B2 key room switch");
        useBlock(level, second, player);
        assertCisternLevel(helper, c, east, true);
        assertIronPassage(helper, c, true);
        helper.assertTrue(canWalk(level, c, new BlockPos(foot, 16, 10), new BlockPos(gate, 16, 10)),
                "B2 lowering the water trapped the player inside the key room");
    }

    private static void assertKeyStairs(GameTestHelper helper, PuzzleChamberCanvas c, boolean east) {
        Direction up = east ? Direction.WEST : Direction.EAST;
        for (int z = 10; z <= 11; z++) {
            assertCisternStair(helper, c, east ? 5 : 25, 16, z, up);
            assertCisternStair(helper, c, east ? 4 : 26, 17, z, up);
        }
    }

    private static void assertBombBonusVault(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, boolean east) {
        ServerLevel level = helper.getLevel();
        int wall = east ? 6 : 24;
        BlockPos gate = new BlockPos(east ? 7 : 23, 13, 5);
        BlockPos approach = new BlockPos(east ? 8 : 22, 13, 5);
        BlockPos inside = new BlockPos(east ? 4 : 26, 13, 5);
        BlockPos chest = c.toWorld(east ? 3 : 27, 14, 5);
        helper.assertTrue(canWalk(level, c, approach, new BlockPos(15, 13, 4)) && !canWalk(level, c, approach, inside),
                "B2 yellow shutter must block only the cache");
        blast(helper, c, player, approach);
        for (int y = 13; y <= 15; y++) {
            for (int z = 4; z <= 6; z++) {
                helper.assertTrue(level.getBlockState(c.toWorld(wall, y, z)).getBlock() instanceof MechanismBlocks.SecretStone,
                        "Yellow shutter failed to shield the cache wall");
            }
        }
        // Throw from inside the high passage. The low gate must stay open until detonation.
        player.setPos(Vec3.atBottomCenterOf(c.toWorld(east ? 8 : 22, 16, 10)));
        player.setDeltaMovement(Vec3.ZERO);
        var bomb = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
        bomb.shootFromRotation(player, -14, c.rotation().rotate(east ? Direction.WEST : Direction.EAST).toYRot(), 0, 0.9F, 0);
        for (int i = 0; i < 39; i++) bomb.tick();
        helper.assertTrue(!bomb.isRemoved(), "B2 timed throw exploded early");
        assertIronPassage(helper, c, true);
        player.setPos(Vec3.atBottomCenterOf(c.toWorld(15, 14, 8)));
        bomb.tick();
        helper.assertTrue(bomb.isRemoved(), "B2 timed throw did not explode");
        assertCisternLevel(helper, c, east, false);
        assertIronPassage(helper, c, false);
        assertKeyStairs(helper, c, east);
        helper.assertTrue(canWalk(level, c, approach, gate) && !canWalk(level, c, approach, inside),
                "Blue must expose the cache wall");
        blast(helper, c, player, gate);
        BlockState reward = level.getBlockState(chest);
        helper.assertTrue(canWalk(level, c, approach, inside)
                        && reward.is(ZSSRegistries.CHEST_INVISIBLE.get()) && reward.getValue(LockedChestBlock.VISIBLE)
                        && reward.getValue(LockedChestBlock.UNLOCKED) && level.getBlockState(chest.above()).isAir()
                        && level.getBlockEntity(chest).saveWithoutMetadata().getString("LootTable")
                                .equals(DungeonLootTables.PUZZLE_BONUS_CACHE.toString()),
                "B2 hidden chest must survive the breach and contain bonus loot without a second key");
        BlockPos cacheSwitch = c.toWorld(east ? 2 : 28, 13, 3);
        BlockPos stand = new BlockPos(inside.getX(), 13, 3);
        helper.assertTrue(canWalk(level, c, inside, stand), "B2 cache water switch is unreachable");
        player.setPos(Vec3.atBottomCenterOf(toWorld(c, stand)));
        assertRawSightline(helper, level, player, toWorld(c, stand), cacheSwitch, "B2 cache water switch");
        useBlock(level, cacheSwitch, player);
        assertCisternLevel(helper, c, east, true);
        assertIronPassage(helper, c, true);
        useBlock(level, cacheSwitch, player);
        assertCisternLevel(helper, c, east, false);
        assertIronPassage(helper, c, false);
        helper.assertTrue(canWalk(level, c, stand, approach), "B2 cache switch must let the player leave");
        assertRawSightline(helper, level, player, toWorld(c, approach), cacheSwitch, "B2 return shot");
        helper.assertTrue(level.getBlockEntity(c.toWorld(east ? 2 : 28, 18, 11)) instanceof ChestBlockEntity key
                        && key.getItem(13).isEmpty(), "Water cycles duplicated the small key");
    }

    private static void assertConduitBlast(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player,
                                           int variant, BlockPos entry, BlockPos pool) {
        ServerLevel level = helper.getLevel();
        boolean east = variant == 1;
        int dx = east ? -1 : 1;
        int x = east ? 28 : 2;
        Direction shot = c.rotation().rotate(east ? Direction.EAST : Direction.WEST);
        BlockPos crystal = c.toWorld(x, 14, 11);
        // Fire from the same distance on both sides.
        BlockPos muzzle = c.toWorld(x + 10 * dx, 13, 11);
        helper.assertTrue(level.getBlockState(c.toWorld(12, 15, 15)).isAir()
                        && level.getBlockState(c.toWorld(12, 14, 15)).isAir()
                        && level.getBlockState(c.toWorld(12, 13, 15)).is(Blocks.WATER)
                        && canWalk(level, c, entry, new BlockPos(12, 13, 24))
                        && canTraverse(level, c, new BlockPos(12, 13, 20), pool, true),
                "B2 low water must be one block deep");
        // Climb from the submerged ledge onto the lowered front stone and around the lava cap.
        assertTimeClearance(helper, c, new BlockPos(14, 15, 14));
        assertTimeClearance(helper, c, new BlockPos(15, 16, 14));
        assertTimeClearance(helper, c, new BlockPos(15, 17, 15));
        BlockPos flower = toWorld(c, BombChamberBuilder.V0_B2_CISTERN_FLOWER);
        helper.assertTrue(level.getBlockState(flower).is(ZSSRegistries.BOMB_FLOWER.get())
                        && level.getBlockState(flower).canSurvive(level, flower)
                        && canWalk(level, c, new BlockPos(14, 16, 15), new BlockPos(east ? 13 : 17, 16, 17)),
                "B2 island must keep the bomb flower alive and leave a path to the high shot");
        for (int px = 10; px <= 20; px++) {
            for (int pz = 10; pz <= 12; pz++) {
                BlockState base = level.getBlockState(c.toWorld(px, 13, pz));
                boolean landing = pz == 10 && (px == 15 || px == 16);
                helper.assertTrue(level.getBlockState(c.toWorld(px, 15, pz)).isAir()
                                && level.getBlockState(c.toWorld(px, 14, pz)).isAir()
                                && (landing ? base.getBlock() instanceof MechanismBlocks.SecretStone
                                && base.getValue(MechanismBlocks.SecretStone.UNBREAKABLE) : base.is(Blocks.WATER)),
                        "B2 incorrect low-water landing at " + px + ", " + pz);
            }
        }
        assertBombConduit(helper, c, east, true, false);
        player.setPos(Vec3.atBottomCenterOf(muzzle));
        player.setDeltaMovement(Vec3.ZERO);
        BlockPos plugPos = c.toWorld(x + dx, 14, 11);
        helper.assertTrue(level.getBlockState(plugPos).is(ZSSRegistries.SECRET_STONE_MOSSY_COBBLESTONE.get()),
                "The dam blast damaged the plug before the player reached the conduit");
        var ordinary = new net.minecraft.world.entity.projectile.Arrow(level, player);
        ordinary.shootFromRotation(player, 0, shot.toYRot(), 0, 3, 0);
        for (int i = 0; i < 12 && !ordinary.isRemoved(); i++) ordinary.tick();
        ordinary.discard();
        helper.assertTrue(!level.getBlockState(crystal).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE)
                        && !level.getBlockState(c.toWorld(east ? 9 : 21, 16, 11)).getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)
                        && level.getBlockState(toWorld(c, BombChamberBuilder.B2_OUTLET)).getBlock() instanceof MechanismBlocks.SecretStone,
                "An ordinary arrow bypassed the sealed conduit");

        for (int z = 10; z <= 11; z++) {
            assertDryPassage(helper, c, east ? 9 : 21, 16, z, east ? 8 : 22, z, 3, false);
        }
        if (variant == 2) {
            var ammo = new ItemStack(ZSSRegistries.getItem("bomb_arrow"));
            var bombArrow = (net.minecraft.world.item.ArrowItem) ammo.getItem();
            var shortShot = bombArrow.createArrow(level, ammo, player);
            shortShot.shootFromRotation(player, 0, shot.toYRot(), 0, 1.25F, 0);
            for (int i = 0; i < 16 && !shortShot.isRemoved(); i++) shortShot.tick();
            helper.assertTrue(shortShot.isRemoved()
                            && level.getBlockState(plugPos).is(ZSSRegistries.SECRET_STONE_MOSSY_COBBLESTONE.get())
                            && !level.getBlockState(crystal).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                    "A short shot must not spoil the next attempt");
            var arrow = bombArrow.createArrow(level, ammo, player);
            arrow.shootFromRotation(player, 0, shot.toYRot(), 0, 3, 0);
            for (int i = 0; i < 16 && !arrow.isRemoved(); i++) arrow.tick();
            helper.assertTrue(arrow.isRemoved(), "Bomb arrow never exploded in B2");
        } else {
            // The two mirrored layouts must be solvable with a single ordinary bomb.
            var thrown = new ThrownBomb(level, player, ThrownBomb.BombKind.STANDARD);
            thrown.shootFromRotation(player, -6, shot.toYRot(), 0, 0.9F, 0);
            for (int i = 0; i < 70 && !thrown.isRemoved(); i++) thrown.tick();
            helper.assertTrue(thrown.isRemoved(), "Standard bomb never exploded in B2");
        }
        helper.assertTrue(level.getBlockState(plugPos).isAir()
                        && level.getBlockState(crystal).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                "B2 variant " + variant + " must clear the plug and activate the crystal in one blast");
    }

    private static void blast(GameTestHelper helper, PuzzleChamberCanvas canvas, FakePlayer player, BlockPos local) {
        BlockPos p = toWorld(canvas, local);
        ZSSBombExplosion.explode(helper.getLevel(), null, player, p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5,
                4, ZSSBlockInteractions.ExplosionKind.BOMB, false, true, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
    }

    private static void shootSwitch(GameTestHelper helper, PuzzleChamberCanvas c, FakePlayer player, BlockPos from, BlockPos to) {
        ServerLevel level = helper.getLevel();
        BlockPos target = toWorld(c, to);
        helper.assertTrue(from.distSqr(to) > 25, "Switch within melee range");
        assertRawSightline(helper, level, player, toWorld(c, from), target, "Firing slit " + from);
        level.getBlockState(target).onProjectileHit(level, level.getBlockState(target),
                new BlockHitResult(Vec3.atCenterOf(target), Direction.NORTH, target, false),
                new net.minecraft.world.entity.projectile.Arrow(level, player));
    }

    // An open iron door still has a collision shape along the jamb.
    private static boolean clearLane(ServerLevel level, BlockPos at) {
        if (level.getBlockState(at).is(ZSSRegistries.DUNGEON_IRON_DOOR.get())) {
            return level.getBlockState(at).getValue(DungeonIronDoorBlock.OPEN)
                    && level.noCollision(new AABB(0.2, 0, 0.2, 0.8, 1.8, 0.8).move(at));
        }
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty();
    }

    // Search only dry, level, two-block-high walking lanes, with no mining, building or flight.
    private static boolean canWalk(ServerLevel level, PuzzleChamberCanvas c, BlockPos start, BlockPos end) {
        return canTraverse(level, c, start, end, false);
    }

    private static boolean canTraverse(ServerLevel level, PuzzleChamberCanvas c, BlockPos start, BlockPos end, boolean swim) {
        return canTraverse(level, c, start, end, swim, null);
    }

    private static boolean canTraverse(ServerLevel level, PuzzleChamberCanvas c, BlockPos start, BlockPos end,
                                       boolean swim, BoundingBox wing) {
        var queue = new java.util.ArrayDeque<BlockPos>();
        var seen = new java.util.HashSet<BlockPos>();
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (!seen.add(pos) || pos.getZ() < 1 || pos.getZ() >= c.depth()) continue;
            if ((pos.getX() < 1 || pos.getX() >= c.width()) && (wing == null || !wing.isInside(pos))) continue;
            BlockPos at = toWorld(c, pos);
            if (level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()
                    || !clearLane(level, at)
                    || (!level.getFluidState(at).isEmpty() && !(swim && level.getBlockState(at).is(Blocks.WATER)))) continue;
            if (pos.equals(end)) return true;
            for (Direction dir : Direction.Plane.HORIZONTAL) queue.add(pos.relative(dir));
        }
        return false;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void woodenPegsDropOnceAndShuttersNeverDrop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = fakePlayer(level, "peg_miner");
        player.getAbilities().instabuild = false;
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockState wood = ZSSRegistries.PEG_WOODEN.get().defaultBlockState();
        helper.assertTrue(level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
                        .stream().noneMatch(recipe -> recipe.getResultItem(level.registryAccess()).is(ZSSRegistries.PEG_WOODEN_ITEM.get())),
                "Wooden pegs must not be craftable");
        level.setBlockAndUpdate(pos, wood);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND_AXE));
        helper.assertTrue(wood.getDestroyProgress(player, level, pos) == 0 && !wood.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE),
                "An axe must not mine a wooden peg");
        ZSSBombExplosion.explode(level, null, player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() - 0.5,
                4, ZSSBlockInteractions.ExplosionKind.BOMB, false, true, Level.ExplosionInteraction.TNT);
        helper.assertTrue(level.getBlockState(pos) == wood, "A bomb destroyed the wooden peg");
        drivePeg(player, new ItemStack(ZSSRegistries.getItem("wooden_hammer")), pos, 4);
        helper.assertTrue(level.getBlockState(pos) == wood.setValue(MechanismBlocks.Peg.HITS, 3),
                "Wooden hammer must stop at the third notch");
        useForgeTool(player, new ItemStack(ZSSRegistries.getItem("megaton_hammer")), pos);
        var items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                item -> item.getItem().is(ZSSRegistries.PEG_WOODEN_ITEM.get()));
        helper.assertTrue(level.isEmptyBlock(pos) && items.size() == 1 && items.get(0).getItem().getCount() == 1,
                "Megaton Hammer must recover exactly one peg");
        items.forEach(ItemEntity::discard);
        for (boolean open : new boolean[]{false, true}) {
            BlockState gate = ZSSRegistries.PUZZLE_GATE.get().defaultBlockState().setValue(PuzzleMechanismBlocks.PuzzleGate.OPEN, open);
            level.setBlockAndUpdate(pos, gate);
            helper.assertTrue(gate.getDestroySpeed(level, pos) < 0 && Block.getDrops(gate, level, pos, null, player,
                    new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE)).isEmpty(), "Harvestable puzzle gate");
            ZSSBombExplosion.explode(level, null, player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() - 0.5,
                    4, ZSSBlockInteractions.ExplosionKind.BOMB, false, true, Level.ExplosionInteraction.TNT);
            helper.assertTrue(level.getBlockState(pos) == gate, "A blast destroyed the shutter");
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssPuzzleChambers")
    public static void netherPortalsRequireOpenWalkableTerrain(GameTestHelper helper) {
        BlockState rock = Blocks.NETHERRACK.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        NoiseColumn flat = new NoiseColumn(40, new BlockState[]{rock, rock, air, air, air, air});
        for (NoiseColumn obstruction : List.of(
                new NoiseColumn(40, new BlockState[]{rock, rock, rock, rock, rock, rock}),
                new NoiseColumn(40, new BlockState[]{rock, rock, air, air, Blocks.LAVA.defaultBlockState(), air}),
                new NoiseColumn(40, new BlockState[]{air, air, air, air, air, air}))) {
            helper.assertTrue(!PuzzleChamberStructure.hasOpenApproach(41,
                    (side, depth) -> side == -1 && depth == 5 ? obstruction : flat),
                    "Portal accepted a blocked, flooded or unsupported side lane");
        }
        var level = helper.getLevel().getServer().getLevel(Level.NETHER);
        var regs = level.registryAccess();
        var generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var random = RandomState.create(generator.generatorSettings().value(), regs.registryOrThrow(Registries.NOISE).asLookup(), 42L);
        ZSSConfig.SERVER.generateStructures.set(true);
        ZSSConfig.SERVER.generateNetherPuzzleChambers.set(true);
        for (var theme : List.of(PuzzleChamberTheme.GRAPPLE_SANCTUM, PuzzleChamberTheme.MAGMA_VAULT)) {
            var structure = regs.registryOrThrow(Registries.STRUCTURE).get(theme.structureId());
            boolean found = false;
            for (int i = 0; i < 128 && !found; i++) {
                var chunk = new net.minecraft.world.level.ChunkPos(i * 17, -i * 11);
                var start = structure.generate(regs, generator, generator.getBiomeSource(), random,
                        level.getStructureManager(), 42L, chunk, 0, level, structure.biomes()::contains);
                if (!start.isValid()) continue;
                var piece = (PuzzleChamberPiece) start.getPieces().get(0);
                var c = new PuzzleChamberCanvas(level, piece.getBoundingBox(), piece.origin(),
                        theme.width(), theme.depth(), piece.rotation(), 0L);
                for (int side = -2; side <= 2; side++) {
                    for (int d = 1; d <= 6; d++) {
                        var p = c.toWorld(theme.width() / 2 + side, 3, -d);
                        var col = generator.getBaseColumn(p.getX(), p.getZ(), level, random);
                        helper.assertTrue(piece.getBoundingBox().isInside(p), "Approach crosses the piece bounds");
                        for (int dy = 0; dy < 4; dy++) {
                            helper.assertTrue(col.getBlock(p.getY() + dy).isAir(), "Solid terrain at " + p.above(dy));
                        }
                    }
                }
                found = true;
            }
            helper.assertTrue(found, "No reachable portal for " + theme);
        }
        helper.succeed();
    }

    private static void playSongAt(FakePlayer player, PuzzleChamberCanvas canvas, BlockPos localStand,
                                   zeldaswordskills_remastered.song.SongDefinition song) {
        BlockPos stand = toWorld(canvas, localStand);
        player.setPos(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        SongService.notifyListeners(player, song, 5, SongService.NOTIFY_RADIUS);
    }

    private static void useQuakeMedallion(GameTestHelper helper, FakePlayer player, BlockPos feet) {
        var data = ZSSCapabilities.get(player).orElseThrow(IllegalStateException::new);
        data.setMagic(50, 50);
        player.setPos(Vec3.atBottomCenterOf(feet));
        var medallion = new ItemStack(ZSSRegistries.getItem("quake_medallion"));
        player.setItemInHand(InteractionHand.MAIN_HAND, medallion);
        helper.assertTrue(medallion.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                        && data.currentMagic() == 25, "The real Quake Medallion must spend 25 magic");
    }

    private static PuzzleChamberCanvas buildOverworld(ServerLevel level, BlockPos origin, PuzzleChamberTheme theme,
                                                      int variant, int paletteStyle, Rotation rotation, int surfaceRelY) {
        BoundingBox clip = new PuzzleChamberPiece(theme, variant, paletteStyle, origin, rotation, surfaceRelY,
                99123L + variant).getBoundingBox();
        PuzzleChamberCanvas canvas = new PuzzleChamberCanvas(level, clip, origin, theme.width(), theme.depth(), rotation, 99123L + variant);
        OverworldPuzzleChambers.build(canvas, theme, variant, paletteStyle, surfaceRelY);
        return canvas;
    }

    private static PuzzleChamberCanvas buildNether(ServerLevel level, BlockPos origin, PuzzleChamberTheme theme,
                                                   int variant, int paletteStyle, Rotation rotation) {
        BoundingBox clip = PuzzleChamberCanvas.rotatedBounds(origin, theme.width(), theme.height(), theme.depth(), rotation);
        PuzzleChamberCanvas canvas = new PuzzleChamberCanvas(level, clip, origin, theme.width(), theme.depth(), rotation, 77321L + variant);
        NetherPuzzleChambers.build(canvas, theme, variant, paletteStyle);
        return canvas;
    }

    private static BlockPos toWorld(PuzzleChamberCanvas canvas, BlockPos local) {
        return canvas.toWorld(local.getX(), local.getY(), local.getZ());
    }

    private static FakePlayer fakePlayer(ServerLevel level, String name) {
        return new FakePlayer(level, new GameProfile(UUID.randomUUID(), name));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, path);
    }
}
