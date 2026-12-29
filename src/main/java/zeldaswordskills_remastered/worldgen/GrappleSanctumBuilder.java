package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks.CrystalSwitch;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.block.entity.SanctumTrap;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.ArrayList;
import java.util.List;

import static zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction.*;
import static zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition.*;

/** Three open rings over one lake. Each ring provides all the keys for its own doors. */
public final class GrappleSanctumBuilder {
    public static final int WIDTH = 53, HEIGHT = 41, DEPTH = 53;
    public static final int CX = WIDTH / 2;
    private static final int OUTER_FLOOR_Y = 0, LAVA_Y = 1, CEIL_Y = HEIGHT - 1;
    private static final int F1_FLOOR_Y = 2, F2_FLOOR_Y = 14, F3_FLOOR_Y = 26;
    private static final String HOOK_TARGET_ALL_ID = "zeldaswordskills_remastered:hook_target_all";
    private static final String BEAM = "zeldaswordskills_remastered:beam_wooden";

    private GrappleSanctumBuilder() {}

    public static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant, Palette p) {
        boolean mirror = variant == 1;
        MirroredView v = new MirroredView(canvas, mirror, p);
        buildCathedralShell(canvas, p, mirror);
        buildLake(v, p);
        buildLift(v, p, 34, F1_FLOOR_Y);
        buildSpire(v, p);
        buildNorthBalcony(v, p);
        buildLift(v, p, 3, F2_FLOOR_Y);
        buildFloatingCitadel(v, p, mirror);
        buildCrown(v, p);
        canvas.placeReturnCircle(v.mx(24), 27, 27, canvas.toWorld(CX, 3, 1));
        NetherPuzzleChambers.buildSealedNetherPortal(canvas, F1_FLOOR_Y, p, p.unbreakableTrim());
        canvas.set(CX, 8, 0, Blocks.GILDED_BLACKSTONE);
    }

    private static LocalAction beam(int x, int y, int z) {
        return placeBlock(x, y, z, BEAM, Direction.EAST);
    }

    private static LocalAction anchor(int x, int y, int z) {
        return placeBlock(x, y, z, HOOK_TARGET_ALL_ID, Direction.UP);
    }

    // The first shot opens the vault on the island just passed. Its key buys
    // the lever window on the central island, not the exit from this floor.
    private static void buildLake(MirroredView v, Palette p) {
        v.island(22, 2, 30, 10, 2);
        v.placeGossipStone(26, 3, 5, NetherPuzzleChambers.HINT_GRAPPLE);
        v.placeJar(29, 3, 8);
        v.placeRaisedTargetAll(24, 2, 7, p);
        v.island(5, 5, 14, 14, 2);
        v.placeRaisedTargetAll(11, 2, 9, p);
        v.fillUnbreakable(5, 3, 9, 8, 6, 12, p);
        v.fillAir(6, 3, 10, 7, 5, 11);
        v.placePuzzleGate(8, 3, 10, 8, 5, 10, false);
        v.mark(8, 6, 10);
        v.placeSealedGlass(7, 4, 12);

        v.island(6, 20, 16, 31, 2);
        v.placeRaisedTargetAll(11, 2, 24, p);
        v.mark(16, 2, 23);
        v.mark(16, 2, 26);
        v.placeFramedWhipLever(24, 4, 23, Direction.WEST, p);
        v.island(22, 18, 31, 32, 2);
        v.placeRaisedTargetAll(24, 2, 30, p);
        v.fillUnbreakable(23, 3, 25, 27, 6, 27, p);
        v.placeBlastWall(23, 4, 26, 23, 4, 26, p);
        v.fillAir(24, 4, 26, 25, 4, 26);
        v.placePuzzleGate(26, 4, 26, 26, 4, 26, false);
        v.placeCrystalSwitch(27, 4, 26, false);
        v.placeSealedGlass(27, 4, 27);
        v.once(15, 2, 23, List.of(leverOn(24, 4, 23)), v.flower(22, 4, 26));
        v.once(26, 2, 26, List.of(controllerTriggered(15, 2, 23), blockAir(23, 4, 26)),
                openGate(26, 4, 26, 26, 4, 26));
        v.once(22, 2, 28, List.of(controllerTriggered(26, 2, 26), crystal(27, 4, 26, true)),
                openGate(8, 3, 10, 8, 5, 10), spawnKeyChest(7, 3, 10, Direction.EAST));

        v.fillUnbreakable(28, 3, 23, 31, 6, 28, p);
        v.fillAir(29, 3, 24, 30, 5, 27);
        v.placeDungeonIronDoor(29, 3, 28, Direction.SOUTH, p);
        v.placePuzzleGate(31, 4, 25, 31, 4, 25, false);
        v.placeSealedGlass(30, 4, 23);
        v.placePuzzleGate(28, 3, 24, 28, 5, 24, false);
        v.placeFramedWhipLever(38, 4, 25, Direction.WEST, p);
        v.mark(26, 2, 24);

        // A short gallery overlooks the entrance. Blast a walkable breach,
        // pull the lever inside and fire back towards the entrance.
        shelf(v, p, 23, 12, 29, 16, 6);
        shelf(v, p, 36, 12, 45, 17, 6);
        v.fillUnbreakable(40, 7, 12, 45, 10, 17, p);
        v.fillAir(41, 7, 13, 44, 9, 16);
        v.placeBlastWall(40, 7, 14, 40, 9, 15, p);
        v.air(42, 8, 12);
        v.placeSealedGlass(42, 8, 17);
        v.placeFramedWhipLever(42, 8, 7, Direction.SOUTH, p);
        v.once(29, 2, 26, List.of(controllerTriggered(22, 2, 28), doorUnlocked(29, 3, 28), leverOn(38, 4, 25)),
                openGate(28, 3, 24, 28, 5, 24), beam(25, 10, 15), beam(26, 10, 15), beam(27, 10, 15),
                v.flower(39, 8, 14));
        v.once(38, 6, 14, List.of(controllerTriggered(29, 2, 26), blockAir(40, 8, 14)),
                v.target(38, 8, 15));
        v.fillUnbreakable(25, 7, 6, 27, 9, 7, p);
        v.placeCrystalSwitch(26, 8, 7, false);
        v.placePuzzleGate(26, 8, 8, 26, 8, 8, false);
        // Both the shot and the whip use the same sight line. Leave the lip
        // below the key flush with the crystal so the lash clears it.
        v.mark(26, 9, 7);
        v.placeSealedGlass(25, 10, 7);
        v.placeSealedGlass(27, 10, 7);
        v.placeSealedGlass(26, 10, 6);
        v.set(26, 11, 7, Blocks.SHROOMLIGHT);
        v.once(42, 6, 13, List.of(controllerTriggered(38, 6, 14), leverOn(42, 8, 7)),
                openGate(26, 8, 8, 26, 8, 8));
        v.placePuzzleController(26, 6, 14, List.of(linkedCrystal(27, 4, 26), linkedCrystal(26, 8, 7)),
                List.of(openGate(31, 4, 25, 31, 4, 25)), true, true);

        // The lake crossings are visible at arrival. The locked well still
        // needs both the entrance puzzle and the key above its crystal.
        v.mark(26, 6, 16);
        v.mark(26, 4, 17);
        v.island(19, 39, 30, 47, 2);
        v.placeRaisedTargetAll(26, 2, 42, p);
        v.island(37, 41, 41, 50, 2);
        v.placeRaisedTargetAll(39, 2, 44, p);
        v.placePuzzleGate(41, 3, 48, 41, 5, 49, false);
        v.once(25, 7, 7, List.of(controllerTriggered(42, 6, 13), crystal(26, 8, 7, false)),
                dropKey(26, 10, 7), openGate(41, 3, 48, 41, 5, 49));
    }

    // The only mandatory changes of floor. Both flight lines stay inside the
    // well until the iron door releases its hatch and the next ring's targets.
    private static void buildLift(MirroredView v, Palette p, int z, int y) {
        boolean first = y == F1_FLOOR_Y;
        v.island(42, z, 50, z + 16, y);
        v.fillUnbreakable(42, y + 1, z, 50, y + 12, z + 16, p);
        v.fillAir(43, y + 1, z + 1, 49, y + 11, z + 15);
        for (int dy = 3; dy <= 10; dy++) {
            for (int dz = 3; dz <= 13; dz += 5) {
                placeGlass(v, 42, y + dy, z + dz, v.mirror);
                placeGlass(v, 50, y + dy, z + dz, v.mirror);
            }
        }
        int doorX = first ? 42 : 44, doorZ = first ? z + 15 : z + 16;
        v.placeDungeonIronDoor(doorX, y + 1, doorZ, first ? Direction.WEST : Direction.SOUTH, p);
        v.fillUnbreakable(45, y + 1, z + 14, 47, y + 1, z + 15, p);
        v.stair(44, y + 1, z + 14, p.stairBlock(), Direction.EAST, Half.BOTTOM);
        v.fillUnbreakable(44, y + 6, z + 3, 48, y + 6, z + 8, p);
        v.fillUnbreakable(45, y + 7, z + 3, 47, y + 7, z + 3, p);
        v.placeRaisedTargetAll(46, y + 6, z + 7, p);
        v.standingLantern(48, y + 7, z + 3, p.lanternBlock());
        v.placePuzzleGate(43, y + 12, z + 1, 49, y + 12, z + 8, false);
        v.once(46, y, z + 8, List.of(doorUnlocked(doorX, y + 1, doorZ)),
                openGate(43, y + 12, z + 1, 49, y + 12, z + 8), v.target(46, y + 14, z + 10));
        for (int dz = 1; dz <= 8; dz++) {
            for (int dy = 13; dy <= 15; dy++) {
                placeGlass(v, 42, y + dy, z + dz, v.mirror);
                placeGlass(v, 50, y + dy, z + dz, v.mirror);
            }
        }
        for (int i = 1; i <= 3; i++) {
            v.mark(43, y + 12 - 3 * i, z + ((i & 1) == 1 ? 8 : 7));
        }
    }

    private static void buildSpire(MirroredView v, Palette p) {
        v.island(22, 40, 34, 48, 14);
        v.island(6, 38, 16, 48, 14);
        keyCage(v, p, 8, 15, 42, Direction.EAST);
        v.placePuzzleGate(9, 15, 42, 9, 15, 42, false);
        v.mark(16, 14, 42);
        v.mark(9, 14, 38);
        v.island(6, 22, 16, 31, 14);
        v.fillUnbreakable(7, 15, 29, 10, 22, 30, p);
        v.towerCrystal(9, 21, 30);
        v.placeSealedGlass(8, 21, 30);
        v.island(22, 22, 30, 30, 14);
        v.placeFramedWhipLever(38, 16, 26, Direction.WEST, p);
        v.mark(30, 14, 26);
        v.placePuzzleGate(22, 15, 24, 22, 17, 28, false);
        v.once(42, 14, 44, List.of(controllerTriggered(46, 2, 42)),
                v.target(31, 16, 44), v.target(13, 16, 41), v.target(12, 16, 27));

        // The tower opens the middle island once. The lever releases the key
        // immediately. The crystal on the north balcony is independent.
        v.once(16, 14, 25, List.of(controllerTriggered(42, 14, 44), crystal(9, 21, 30, true)),
                openGate(22, 15, 24, 22, 17, 28), v.peg(26, 16, 26, 16, 14, 25));
        // Keep the relay on the cage island but inside the lever's immediate notification range.
        v.once(15, 14, 40, List.of(controllerTriggered(16, 14, 25), leverOn(38, 16, 26)),
                openGate(9, 15, 42, 9, 15, 42), dropKey(8, 15, 42),
                beam(11, 18, 11), beam(12, 18, 11), beam(13, 18, 11),
                v.target(23, 16, 11), openGate(24, 15, 10, 24, 17, 12));

        v.island(36, 20, 48, 31, 14);
        v.placePuzzleGate(43, 15, 20, 45, 17, 20, false);
        v.once(39, 14, 27, List.of(controllerTriggered(29, 14, 14), crystal(23, 16, 14, true)),
                v.target(39, 16, 28), openGate(43, 15, 20, 45, 17, 20));
    }

    private static void buildNorthBalcony(MirroredView v, Palette p) {
        v.island(8, 7, 16, 16, 14);
        v.island(21, 7, 32, 15, 14);
        v.fillUnbreakable(25, 15, 8, 32, 18, 13, p);
        v.fillAir(26, 15, 9, 31, 17, 12);
        v.placeDungeonIronDoor(25, 15, 11, Direction.WEST, p);
        v.placePuzzleGate(24, 15, 10, 24, 17, 12, false);
        v.placePuzzleGate(32, 16, 11, 32, 16, 11, false);
        v.placePuzzleGate(27, 15, 13, 27, 17, 13, false);
        v.mark(30, 14, 11);
        v.fillUnbreakable(22, 15, 13, 24, 17, 14, p);
        v.placeCrystalSwitch(23, 16, 14, false);
        v.set(23, 17, 14, Blocks.SHROOMLIGHT);
        v.placePuzzleGate(23, 16, 15, 23, 16, 15, false);

        // The shot reveals a key on the OUTSIDE of this very room. The
        // matching gold marks on the centre island face its two windows.
        v.fillUnbreakable(39, 15, 10, 40, 18, 12, p);
        v.placeBlastWall(39, 16, 11, 39, 16, 11, p);
        v.set(40, 16, 11, Blocks.SHROOMLIGHT);
        v.once(30, 14, 10, List.of(controllerTriggered(15, 14, 40), doorUnlocked(25, 15, 11)),
                openGate(32, 16, 11, 32, 16, 11), v.flower(38, 16, 11));
        keyCage(v, p, 29, 15, 14, Direction.SOUTH);
        v.placePuzzleGate(29, 15, 15, 29, 15, 15, false);
        v.mark(23, 14, 22);
        v.mark(29, 14, 22);
        v.once(29, 14, 14, List.of(controllerTriggered(30, 14, 10), blockAir(39, 16, 11)),
                openGate(27, 15, 13, 27, 17, 13), openGate(23, 16, 15, 23, 16, 15),
                openGate(29, 15, 15, 29, 15, 15), dropKey(29, 15, 14));
    }

    private static void buildCrown(MirroredView v, Palette p) {
        v.island(41, 24, 49, 31, 26);
        buildBellTowerBelfry(v, 49, 25, 29, false, p, v.mirror);
        v.island(41, 38, 50, 46, 26);
        v.placeFramedWhipLever(34, 28, 39, Direction.EAST, p);
        v.mark(42, 26, 39);
        v.once(46, 26, 12, List.of(controllerTriggered(46, 14, 11)),
                v.target(46, 28, 28), v.peg(46, 28, 41, 46, 26, 12));

        // Cross the south island once to reach the west lever. The key
        // appears in its lantern, one return flight away at the same height.
        v.island(23, 39, 33, 47, 26);
        v.island(7, 38, 15, 47, 26);
        // Short launch lips let both sides use the same south target.
        shelf(v, p, 39, 42, 40, 44, 26);
        shelf(v, p, 16, 42, 17, 44, 26);
        v.mark(14, 26, 37);
        v.once(42, 26, 40, List.of(controllerTriggered(46, 26, 12), leverOn(34, 28, 39)),
                v.target(28, 28, 43), v.target(12, 28, 42));
        v.placeFramedWhipLever(12, 28, 31, Direction.SOUTH, p);
        v.mark(12, 26, 39);
        keyCage(v, p, 30, 27, 34, Direction.SOUTH);
        v.mark(30, 26, 42);
        v.once(30, 26, 35, List.of(controllerTriggered(42, 26, 40), leverOn(12, 28, 31)),
                dropKey(30, 27, 34), v.target(14, 28, 26), v.target(22, 28, 14), openGate(23, 27, 12, 23, 29, 14),
                v.target(10, 30, 12), openGate(7, 29, 12, 7, 31, 12));

        v.island(6, 21, 15, 31, 26);
        buildBellTowerBelfry(v, 6, 23, 27, true, p, v.mirror);
        v.island(5, 8, 14, 15, 28);
        v.fillUnbreakable(5, 29, 10, 7, 32, 14, p);
        v.fillAir(6, 29, 11, 6, 31, 13);
        v.placePuzzleGate(7, 29, 12, 7, 31, 12, false);
        v.placeChest(6, 29, 12, Direction.EAST, DungeonLootTables.PUZZLE_BONUS_CACHE);

        // The shot through the north door opens both the return path and the vault.
        v.island(20, 9, 35, 16, 26);
        v.mark(35, 26, 13);
        v.fillUnbreakable(24, 27, 11, 28, 30, 15, p);
        v.fillAir(25, 27, 12, 27, 29, 14);
        v.placeDungeonIronDoor(24, 27, 13, Direction.WEST, p);
        v.placePuzzleGate(23, 27, 12, 23, 29, 14, false);
        v.air(26, 28, 15);
        v.placePuzzleGate(28, 27, 13, 28, 29, 13, false);
        v.once(26, 26, 25, List.of(controllerTriggered(30, 26, 35), doorUnlocked(24, 27, 13)),
                openGate(26, 28, 22, 26, 28, 22),
                placeBlock(26, 28, 23, ZSSRegistries.CRYSTAL_SWITCH.getId().toString(), Direction.NORTH));
        v.once(26, 26, 13, List.of(controllerTriggered(26, 26, 25), crystal(26, 28, 23, true)),
                openGate(28, 27, 13, 28, 29, 13), openGate(25, 27, 30, 27, 30, 30),
                anchor(26, 28, 28));

        // Cross each flight at mid-span. The opposite bank follows half a cycle later.
        trap(v, 50, 22, Direction.WEST, SanctumTrap.ARROWS, false);
        trap(v, 50, 35, Direction.WEST, SanctumTrap.WIND, false);
        trap(v, 36, 50, Direction.NORTH, SanctumTrap.FIRE, false);
        trap(v, 20, 50, Direction.NORTH, SanctumTrap.ARROWS, true);
        trap(v, 2, 34, Direction.EAST, SanctumTrap.WIND, true);
        trap(v, 18, 2, Direction.SOUTH, SanctumTrap.FIRE, true);
    }

    private static void trap(MirroredView v, int x, int z, Direction facing, SanctumTrap type, boolean delayed) {
        Block light = switch (type) {
            case ARROWS -> Blocks.SHROOMLIGHT;
            case WIND -> Blocks.SEA_LANTERN;
            case FIRE -> Blocks.MAGMA_BLOCK;
        };
        v.set(x, 27, z, light);
        v.set(x, 29, z, light);
        Direction side = facing.getClockWise();
        for (int i : new int[]{-1, 1}) {
            v.set(x + i * side.getStepX(), 28, z + i * side.getStepZ(), v.palette.unbreakableTrim());
        }
        v.placePuzzleController(x, 28, z, List.of(doorUnlocked(44, 15, 19)), List.of(
                new LocalAction(PuzzleControllerBlockEntity.ActionKind.PERIODIC_TRAP,
                        x, 28, z, x, 28, z, delayed, type.name(), facing)), false, true);
    }

    private static void buildFloatingCitadel(MirroredView v, Palette palette, boolean variantOne) {
        Block candle = variantOne ? Blocks.ORANGE_CANDLE : Blocks.CYAN_CANDLE;

        v.fillUnbreakable(24, 24, 24, 28, 24, 28, palette);
        v.fillUnbreakable(23, 25, 23, 29, 25, 29, palette);
        v.set(26, 24, 26, Blocks.SHROOMLIGHT);

        v.fillUnbreakable(22, F3_FLOOR_Y, 22, 30, 33, 30, palette);

        v.fillUnbreakable(23, 34, 23, 29, 34, 29, palette);
        v.fillUnbreakable(24, 35, 24, 28, 35, 28, palette);
        v.set(26, 35, 26, Blocks.GILDED_BLACKSTONE);
        for (int cy = 34; cy < CEIL_Y; cy++) {
            v.set(22, cy, 22, Blocks.CHAIN);
            v.set(30, cy, 22, Blocks.CHAIN);
            v.set(22, cy, 30, Blocks.CHAIN);
            v.set(30, cy, 30, Blocks.CHAIN);
        }

        v.fillAir(23, 27, 23, 29, 32, 29);
        for (int x = 23; x <= 29; x++) {
            for (int z = 23; z <= 29; z++) {
                boolean checker = ((x + z) & 1) == 0;
                v.set(x, F3_FLOOR_Y, z, checker ? palette.unbreakableFloor() : palette.unbreakableWall());
            }
        }

        for (int y = 29; y <= 31; y++) {
            for (int i = 25; i <= 27; i++) {
                placeGlass(v, 22, y, i, variantOne);
                placeGlass(v, 30, y, i, variantOne);
                placeGlass(v, i, y, 22, variantOne);
            }
        }

        v.placePuzzleGate(25, 27, 30, 27, 30, 30, false);
        v.fill(25, F3_FLOOR_Y, 30, 27, F3_FLOOR_Y, 30, palette.unbreakableTrim());

        // One suspended rack across the flight from the south island (z=39) to the gate (z=30).
        // Its single controller keeps all three outlets on the same roll and warning.
        v.fill(24, 33, 35, 28, 33, 35, palette.unbreakableTrim());
        for (int x : new int[]{24, 28}) {
            v.fill(x, 34, 35, x, 38, 35, Blocks.CHAIN.defaultBlockState());
            v.set(x, 32, 35, Blocks.SHROOMLIGHT);
        }
        v.set(25, 32, 35, Blocks.GILDED_BLACKSTONE);
        v.set(27, 32, 35, Blocks.GILDED_BLACKSTONE);
        v.placePuzzleController(26, 32, 35, List.of(gateOpen(26, 28, 30)), List.of(
                new LocalAction(PuzzleControllerBlockEntity.ActionKind.PERIODIC_TRAP,
                        25, 32, 35, 27, 32, 35, false, SanctumTrap.RANDOM, Direction.DOWN)), false, true);

        v.set(26, 27, 28, palette.unbreakableTrim());
        v.air(26, 28, 28);

        v.set(28, F3_FLOOR_Y, 24, Blocks.GILDED_BLACKSTONE);
        v.placeChest(28, 27, 24, Direction.SOUTH, DungeonLootTables.puzzleChamber("grapple_sanctum"));
        v.standingLantern(29, 27, 23, palette.lanternBlock());
        v.placeCandleCluster(27, 27, 23, candle, 3, true);
        v.placeJar(23, 27, 25);
        v.placeJar(29, 27, 25);

        v.fillUnbreakable(25, 27, 23, 27, 29, 24, palette);
        v.air(26, 28, 23);
        v.placePuzzleGate(26, 28, 22, 26, 28, 22, false);
        v.set(26, 30, 22, Blocks.GILDED_BLACKSTONE);
    }

    private static void buildCathedralShell(PuzzleChamberCanvas canvas, Palette palette, boolean variantOne) {
        canvas.buildProtectedBox(0, OUTER_FLOOR_Y, 0, WIDTH - 1, CEIL_Y, DEPTH - 1, palette);

        canvas.fillAir(1, F1_FLOOR_Y, 1, WIDTH - 2, CEIL_Y - 1, DEPTH - 2);

        canvas.fill(1, LAVA_Y, 1, WIDTH - 2, LAVA_Y, DEPTH - 2, Blocks.LAVA);
        for (int i = 1; i <= WIDTH - 2; i++) {
            Block seaTrim = ((i & 3) == 0) ? Blocks.MAGMA_BLOCK
                    : (variantOne ? Blocks.GILDED_BLACKSTONE : Blocks.SHROOMLIGHT);
            canvas.set(i, LAVA_Y, 1, seaTrim);
            canvas.set(i, LAVA_Y, DEPTH - 2, seaTrim);
            canvas.set(1, LAVA_Y, i, seaTrim);
            canvas.set(WIDTH - 2, LAVA_Y, i, seaTrim);
        }

        int[] ribs = {1, 9, 17, 26, 35, 43, 51};
        for (int c : ribs) {
            for (int y = F1_FLOOR_Y; y <= CEIL_Y - 1; y++) {
                canvas.set(1, y, c, palette.unbreakableTrim());
                canvas.set(WIDTH - 2, y, c, palette.unbreakableTrim());
                canvas.set(c, y, DEPTH - 2, palette.unbreakableTrim());
                if (!(Math.abs(c - CX) <= 5 && y <= F1_FLOOR_Y + 7)) {
                    canvas.set(c, y, 1, palette.unbreakableTrim());
                }
            }
            for (int i = 2; i <= WIDTH - 3; i++) {
                canvas.set(i, CEIL_Y - 1, c, palette.unbreakableTrim());
                canvas.set(c, CEIL_Y - 1, i, palette.unbreakableTrim());
            }
        }

        int[] bandYs = {F1_FLOOR_Y, F2_FLOOR_Y, F3_FLOOR_Y, CEIL_Y - 2};
        for (int by : bandYs) {
            for (int i = 1; i <= WIDTH - 2; i++) {
                canvas.set(1, by, i, palette.unbreakableTrim());
                canvas.set(WIDTH - 2, by, i, palette.unbreakableTrim());
                canvas.set(i, by, DEPTH - 2, palette.unbreakableTrim());
                if (!(by == F1_FLOOR_Y && Math.abs(i - CX) <= 5)) {
                    canvas.set(i, by, 1, palette.unbreakableTrim());
                }
            }
        }

        int[] bayCenters = {5, 13, 21, 31, 39, 47};
        int[] lancetBaseYs = {6, 18, 30};
        Block glowFrame = variantOne ? Blocks.GILDED_BLACKSTONE : Blocks.MAGMA_BLOCK;
        for (int bc : bayCenters) {
            for (int ly : lancetBaseYs) {
                for (int dy = 0; dy <= 3; dy++) {
                    Block accent = (dy == 1 || dy == 2) ? Blocks.SHROOMLIGHT : glowFrame;
                    canvas.set(1, ly + dy, bc, accent);
                    canvas.set(WIDTH - 2, ly + dy, bc, accent);
                    canvas.set(bc, ly + dy, DEPTH - 2, accent);
                    if (!(ly == 6 && Math.abs(bc - CX) <= 5)) {
                        canvas.set(bc, ly + dy, 1, accent);
                    }
                }
            }
        }

        for (int x = 22; x <= 30; x++) {
            for (int z = 22; z <= 30; z++) {
                boolean rim = x == 22 || x == 30 || z == 22 || z == 30;
                if (rim) {
                    canvas.set(x, CEIL_Y - 1, z, palette.unbreakableTrim());
                } else if (((x + z) & 1) == 0) {
                    canvas.set(x, CEIL_Y - 1, z, Blocks.SHROOMLIGHT);
                } else if (variantOne) {
                    canvas.placeSealedRedGlass(x, CEIL_Y - 1, z);
                } else {
                    canvas.placeSealedGlass(x, CEIL_Y - 1, z);
                }
            }
        }
    }

    // Thin landings keep the sight lines below them clear. The gold lip marks a launch or drop.
    private static void shelf(MirroredView v, Palette p, int x0, int z0, int x1, int z1, int y) {
        v.fillUnbreakable(x0, y, z0, x1, y, z1, p);
        v.set(x0, y, z0, Blocks.GILDED_BLACKSTONE);
        v.set(x1, y, z1, Blocks.GILDED_BLACKSTONE);
        v.set((x0 + x1) / 2, y, (z0 + z1) / 2, Blocks.SHROOMLIGHT);
    }

    // A small hanging lantern with a one-block mouth. Keys remain out of walking reach.
    private static void keyCage(MirroredView v, Palette p, int x, int y, int z, Direction mouth) {
        v.fillUnbreakable(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, p);
        v.set(x, y - 1, z, Blocks.GILDED_BLACKSTONE);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int sx = x + side.getStepX(), sz = z + side.getStepZ();
            if (side != mouth) v.placeSealedGlass(sx, y, sz);
            v.placeSealedGlass(sx, y + 1, sz);
        }
        v.set(x, y + 2, z, Blocks.SHROOMLIGHT);
        v.set(x, y + 3, z, Blocks.CHAIN);
    }

    private static void placeGlass(MirroredView v, int x, int y, int z, boolean variantOne) {
        if (variantOne) {
            v.placeSealedRedGlass(x, y, z);
        } else {
            v.placeSealedGlass(x, y, z);
        }
    }

    /**
     * Builds a grounded F1 island rising from the {@code y = 1} lava sea to {@code deckY}
     * with a 100% unbreakable volcanic plinth and spacious checkerboard top deck.
     */
    private static void buildGroundedIsland(MirroredView v, int x0, int z0, int x1, int z1,
                                            int deckY, Palette palette, boolean variantOne) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean border = x == x0 || x == x1 || z == z0 || z == z1;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                for (int y = LAVA_Y; y < deckY; y++) {
                    v.set(x, y, z, corner ? palette.unbreakableTrim() : palette.unbreakableWall());
                }
                boolean checker = ((x + z) & 1) == 0;
                v.set(x, deckY, z, border ? palette.unbreakableTrim()
                        : (checker ? palette.unbreakableFloor() : palette.unbreakableWall()));
            }
        }
        Block accent = variantOne ? Blocks.MAGMA_BLOCK : Blocks.GILDED_BLACKSTONE;
        v.set(x0, LAVA_Y, z0, accent);
        v.set(x1, LAVA_Y, z0, accent);
        v.set(x0, LAVA_Y, z1, accent);
        v.set(x1, LAVA_Y, z1, accent);
    }

    /**
     * Builds a suspended *City in the Sky* floating island at {@code deckY} with a tapered
     * 100% unbreakable inverted-pyramid underside corbel ({@code deckY - 1..deckY - 2}).
     */
    private static void buildFloatingIsland(MirroredView v, int x0, int z0, int x1, int z1,
                                            int deckY, Palette palette, boolean variantOne) {
        if (x1 - x0 >= 2 && z1 - z0 >= 2) {
            v.fillUnbreakable(x0 + 1, deckY - 1, z0 + 1, x1 - 1, deckY - 1, z1 - 1, palette);
        }
        if (x1 - x0 >= 4 && z1 - z0 >= 4) {
            v.fillUnbreakable(x0 + 2, deckY - 2, z0 + 2, x1 - 2, deckY - 2, z1 - 2, palette);
            v.set((x0 + x1) / 2, deckY - 2, (z0 + z1) / 2,
                    variantOne ? Blocks.SHROOMLIGHT : Blocks.GILDED_BLACKSTONE);
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean border = x == x0 || x == x1 || z == z0 || z == z1;
                boolean checker = ((x + z) & 1) == 0;
                v.set(x, deckY, z, border ? palette.unbreakableTrim()
                        : (checker ? palette.unbreakableFloor() : palette.unbreakableWall()));
            }
        }
    }

    private static void buildBellTowerBelfry(MirroredView v, int outerX, int z0, int z1,
                                             boolean westSide, Palette palette, boolean variantOne) {
        int innerX = westSide ? outerX + 1 : outerX - 1;
        v.fillUnbreakable(outerX, 27, z0, outerX, 34, z0, palette);
        v.fillUnbreakable(outerX, 27, z1, outerX, 34, z1, palette);
        v.fillUnbreakable(outerX, 33, z0, outerX, 34, z1, palette);
        int cz = (z0 + z1) / 2;
        v.set(outerX, 32, cz, Blocks.CHAIN);
        v.set(outerX, 31, cz, variantOne ? Blocks.GILDED_BLACKSTONE : Blocks.SHROOMLIGHT);
        for (int y = 28; y <= 31; y++) {
            placeGlass(v, outerX, y, z0 + 1, variantOne);
            placeGlass(v, outerX, y, z1 - 1, variantOne);
        }
        v.stair(innerX, 33, z0, palette.stairBlock(), westSide ? Direction.WEST : Direction.EAST, Half.TOP);
        v.stair(innerX, 33, z1, palette.stairBlock(), westSide ? Direction.WEST : Direction.EAST, Half.TOP);
        for (int cy = 31; cy < CEIL_Y; cy++) {
            v.set(outerX, cy, z0 - 1, Blocks.CHAIN);
            v.set(outerX, cy, z1 + 1, Blocks.CHAIN);
        }
    }

    private static final class MirroredView {
        private final PuzzleChamberCanvas canvas;
        private final boolean mirror;
        private final Palette palette;

        private MirroredView(PuzzleChamberCanvas canvas, boolean mirror, Palette palette) {
            this.palette = palette;
            this.canvas = canvas;
            this.mirror = mirror;
        }

        private int mx(int x) {
            return mirror ? (WIDTH - 1 - x) : x;
        }

        private Direction md(Direction d) {
            if (!mirror || d == null) return d;
            return switch (d) {
                case EAST -> Direction.WEST;
                case WEST -> Direction.EAST;
                default -> d;
            };
        }

        void set(int x, int y, int z, BlockState state) {
            canvas.set(mx(x), y, z, state);
        }

        void set(int x, int y, int z, Block block) {
            canvas.set(mx(x), y, z, block);
        }

        void air(int x, int y, int z) {
            canvas.air(mx(x), y, z);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            int ax = Math.min(mx(x0), mx(x1));
            int bx = Math.max(mx(x0), mx(x1));
            canvas.fill(ax, y0, z0, bx, y1, z1, state);
        }

        void fillAir(int x0, int y0, int z0, int x1, int y1, int z1) {
            int ax = Math.min(mx(x0), mx(x1));
            int bx = Math.max(mx(x0), mx(x1));
            canvas.fillAir(ax, y0, z0, bx, y1, z1);
        }

        void fillUnbreakable(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
            int ax = Math.min(mx(x0), mx(x1));
            int bx = Math.max(mx(x0), mx(x1));
            canvas.fillUnbreakable(ax, y0, z0, bx, y1, z1, palette);
        }

        void placeBlastWall(int x0, int y0, int z0, int x1, int y1, int z1, Palette palette) {
            int ax = Math.min(mx(x0), mx(x1));
            int bx = Math.max(mx(x0), mx(x1));
            canvas.placeBlastWall(ax, y0, z0, bx, y1, z1, palette);
        }

        void stair(int x, int y, int z, Block block, Direction facing, Half half) {
            canvas.stair(mx(x), y, z, block, md(facing), half);
        }

        void standingLantern(int x, int y, int z, Block lantern) {
            canvas.standingLantern(mx(x), y, z, lantern);
        }

        void placeSealedGlass(int x, int y, int z) {
            canvas.placeSealedGlass(mx(x), y, z);
        }

        void placeSealedRedGlass(int x, int y, int z) {
            canvas.placeSealedRedGlass(mx(x), y, z);
        }

        void placeGossipStone(int x, int y, int z, String key) {
            canvas.placeGossipStone(mx(x), y, z, key);
        }

        void placeJar(int x, int y, int z) {
            canvas.placeJar(mx(x), y, z);
        }

        void placeChest(int x, int y, int z, Direction facing, ResourceLocation loot) {
            canvas.placeChest(mx(x), y, z, md(facing), loot);
        }

        void placeCandleCluster(int x, int y, int z, Block candleBlock, int count, boolean lit) {
            canvas.placeCandleCluster(mx(x), y, z, candleBlock, count, lit);
        }

        /** Places a 2-high {@code HOOK_TARGET_ALL} at {@code floorY + 2} atop an unbreakable pedestal at {@code floorY + 1}. */
        void placeRaisedTargetAll(int x, int floorY, int z, Palette palette) {
            canvas.set(mx(x), floorY + 1, z, palette.unbreakableTrim());
            canvas.placeHookTargetAll(mx(x), floorY + 2, z);
        }

        void island(int x0, int z0, int x1, int z1, int y) {
            if (y == F1_FLOOR_Y) buildGroundedIsland(this, x0, z0, x1, z1, y, palette, mirror);
            else buildFloatingIsland(this, x0, z0, x1, z1, y, palette, mirror);
            set(x0, y, z0, Blocks.SHROOMLIGHT);
            set(x1, y, z1, Blocks.SHROOMLIGHT);
            if (x1 - x0 >= 7 && z1 - z0 >= 6) {
                standingLantern(x0, y + 1, z0, palette.lanternBlock());
                standingLantern(x1, y + 1, z1, palette.lanternBlock());
            }
        }

        void mark(int x, int y, int z) {
            set(x, y, z, Blocks.GILDED_BLACKSTONE);
        }

        void once(int x, int y, int z, List<LocalCondition> conditions, LocalAction... actions) {
            placePuzzleController(x, y, z, conditions, List.of(actions), false, false);
        }

        LocalAction target(int x, int y, int z) {
            set(x, y - 1, z, palette.unbreakableTrim());
            return anchor(x, y, z);
        }

        LocalAction peg(int x, int y, int z, int sourceX, int sourceY, int sourceZ) {
            set(x, y - 1, z, palette.unbreakableTrim());
            // Air is also the initial state. Wait for deployment before enabling recovery.
            once(x, y - 2, z, List.of(controllerTriggered(sourceX, sourceY, sourceZ),
                    blockAir(x, y, z)), anchor(x, y, z));
            return placeBlock(x, y, z, ZSSRegistries.PEG_WOODEN.getId().toString(), Direction.UP);
        }

        // Mature flowers can themselves be hooked. Cover the mouth and roof until
        // the linked lever opens the shot. The cracked panel seals the east side.
        LocalAction flower(int x, int y, int z) {
            placePuzzleGate(x - 1, y, z - 1, x, y + 1, z + 1, false);
            canvas.placeBombFlowerPlinth(mx(x), y - 2, z, Direction.NORTH, palette);
            return openGate(x - 1, y, z - 1, x, y + 1, z + 1);
        }

        void placeDungeonIronDoor(int x, int y, int z, Direction facing, Palette palette) {
            canvas.placeDungeonIronDoor(mx(x), y, z, md(facing), palette);
        }

        void placePuzzleGate(int x0, int y0, int z0, int x1, int y1, int z1, boolean open) {
            int ax = Math.min(mx(x0), mx(x1));
            int bx = Math.max(mx(x0), mx(x1));
            canvas.placePuzzleGate(ax, y0, z0, bx, y1, z1, open);
        }

        void towerCrystal(int x, int y, int z) {
            set(x, y, z, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                    .setValue(CrystalSwitch.ANY_PROJECTILE, true));
        }

        void placeCrystalSwitch(int x, int y, int z, boolean active) {
            canvas.placeCrystalSwitch(mx(x), y, z, active);
        }

        /**
         * Places a GiantLever inside a clean 1x1 unbreakable stone window (open only in front for Whip reach,
         * sealed on all 5 other sides against Ender Pearls, with ZERO vanilla redstone behind it).
         */
        void placeFramedWhipLever(int x, int y, int z, Direction facingPlayer, Palette palette) {
            Direction back = facingPlayer.getOpposite();
            Direction left = facingPlayer.getCounterClockWise();
            Direction right = facingPlayer.getClockWise();
            set(x, y - 1, z, palette.unbreakableTrim());
            set(x, y + 1, z, palette.unbreakableTrim());
            set(x + back.getStepX(), y, z + back.getStepZ(), palette.unbreakableTrim());
            set(x + left.getStepX(), y, z + left.getStepZ(), palette.unbreakableTrim());
            set(x + right.getStepX(), y, z + right.getStepZ(), palette.unbreakableTrim());
            air(x + facingPlayer.getStepX(), y, z + facingPlayer.getStepZ());
            canvas.set(mx(x), y, z, ZSSRegistries.LEVER_GIANT.get().defaultBlockState()
                    .setValue(MechanismBlocks.GiantLever.FACING, md(facingPlayer))
                    .setValue(MechanismBlocks.GiantLever.POWERED, false));
        }

        /** Mirrors every controller coordinate, condition coordinate, action box, and direction into Variant 1 cleanly. */
        void placePuzzleController(int cx, int cy, int cz, List<LocalCondition> conds,
                                   List<LocalAction> acts, boolean reversible, boolean silent) {
            List<LocalCondition> mappedConds = new ArrayList<>(conds.size());
            for (LocalCondition c : conds) {
                mappedConds.add(new LocalCondition(c.kind(), mx(c.x()), c.y(), c.z(), c.param(), c.flag()));
            }
            List<LocalAction> mappedActs = new ArrayList<>(acts.size());
            for (LocalAction a : acts) {
                int ax = Math.min(mx(a.x0()), mx(a.x1()));
                int bx = Math.max(mx(a.x0()), mx(a.x1()));
                mappedActs.add(new LocalAction(a.kind(), ax, a.y0(), a.z0(), bx, a.y1(), a.z1(),
                        a.flag(), a.strParam(), md(a.facing())));
            }
            canvas.placePuzzleController(mx(cx), cy, cz, mappedConds, mappedActs, reversible, silent);
        }
    }
}
