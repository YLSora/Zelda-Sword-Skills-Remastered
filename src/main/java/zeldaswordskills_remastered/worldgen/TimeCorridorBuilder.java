package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.worldgen.OverworldPuzzleChambers.BiomeDecor;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.List;

/**
 * The upper chamber has a time shutter between its central firing line and the side shrine.
 * The key appears back on the entry side, while the stairs are on the far side of the nave.
 * Below, the lunar shrine unlocks the solar sightline and the solar shrine sends players back
 * through the opposite lunar partition. Three wells connect the cistern's two interlocking decks.
 * Both variants mirror these routes around x = 15.
 */
public final class TimeCorridorBuilder {
    public static final int WIDTH = 31;
    public static final int HEIGHT = 33;
    public static final int DEPTH = 31;

    // -------------------------------------------------------------------------
    // Vertical floor bands across the 31x33x31 volume (y = 0..32)
    // A song in the cistern may reach both decks of B3.
    // -------------------------------------------------------------------------
    public static final int OUTER_FLOOR_Y = 0;
    public static final int B3_SUBFLOOR_Y = 1;
    public static final int B3_FLOOR_Y = 2;
    public static final int B3_STAND_Y = 3;
    public static final int B3_GALLERY_FLOOR_Y = 6;
    public static final int B3_GALLERY_STAND_Y = 7;
    public static final int B3_CEIL_Y = 11;

    public static final int B2_SUBFLOOR_Y = 12;
    public static final int B2_FLOOR_Y = 13;
    public static final int B2_STAND_Y = 14;
    public static final int B2_CEIL_Y = 21;

    public static final int B1_SUBFLOOR_Y = 22;
    public static final int B1_FLOOR_Y = 23;
    public static final int B1_STAND_Y = 24;
    public static final int ROOF_Y = 31;
    public static final int OUTER_ROOF_Y = 32;

    // -------------------------------------------------------------------------
    // Variant 0 ("Chronos Sundial Catacomb") public anchor constants for GameTests
    // -------------------------------------------------------------------------
    public static final BlockPos V0_B1_GOSSIP_STONE = new BlockPos(15, 24, 8);
    public static final BlockPos V0_B1_TIME_PHASE_A = new BlockPos(8, 24, 12);
    public static final BlockPos V0_B1_TIME_PHASE_B = new BlockPos(11, 24, 17);
    public static final BlockPos V0_B1_CRYSTAL = new BlockPos(25, 25, 17);
    public static final BlockPos V0_B1_KEY_CTRL = new BlockPos(15, 23, 17);
    public static final BlockPos V0_B1_KEY_GATE = new BlockPos(8, 24, 22);
    public static final BlockPos V0_B1_KEY_CHEST = new BlockPos(5, 25, 26);
    public static final BlockPos V0_B1_DOOR = new BlockPos(22, 24, 26);

    // Floor B2 (Solar/Lunar Sundial + 8 TIME_BLOCKs in West Lunar Wing)
    public static final BlockPos V0_B2_SOLAR_CREST = new BlockPos(15, 15, 15);
    public static final BlockPos V0_B2_SOLAR_CTRL = new BlockPos(15, 13, 15);
    public static final BlockPos V0_B2_LUNAR_GATE = new BlockPos(9, 14, 15);
    public static final BlockPos V0_B2_SOLAR_GATE = new BlockPos(21, 14, 15);
    public static final BlockPos V0_B2_TIME_PARTITION = new BlockPos(4, 14, 12);
    public static final BlockPos V0_B2_WEST_CRYSTAL = new BlockPos(5, 15, 9);
    public static final BlockPos V0_B2_EAST_CRYSTAL = new BlockPos(25, 15, 8);
    public static final BlockPos V0_B2_SHUTTER = new BlockPos(25, 15, 13);
    public static final BlockPos V0_B2_KEY_CTRL = new BlockPos(15, 13, 12);
    public static final BlockPos V0_B2_KEY_CHEST = new BlockPos(5, 15, 20);
    public static final BlockPos V0_B2_DOOR = new BlockPos(10, B2_STAND_Y, 4);

    // Cistern, two intermediate keys and the bridge above the vault.
    public static final BlockPos V0_B3_HYDRO_CREST = new BlockPos(15, 6, 12);
    public static final BlockPos V0_B3_HYDRO_CTRL = new BlockPos(15, 2, 12);
    public static final BlockPos V0_B3_WELL_WATER_SAMPLE = new BlockPos(15, 5, 15);
    public static final BlockPos V0_B3_KEY_ONE = new BlockPos(6, 8, 25);
    public static final BlockPos V0_B3_BLUE_DOOR = new BlockPos(17, 3, 7);
    public static final BlockPos V0_B3_KEY_TWO = new BlockPos(10, 4, 14);
    public static final BlockPos V0_B3_GOLD_DOOR = new BlockPos(20, 3, 15);
    public static final BlockPos V0_B3_GOLD_PUMP_GATE = new BlockPos(-3, 3, 24);
    public static final BlockPos V0_B3_SANCTUM_GATE = new BlockPos(19, 3, 22);
    public static final BlockPos V0_B3_REWARD_CHEST = new BlockPos(15, 4, 27);
    public static final BlockPos V0_B3_ROYAL_SEAL = new BlockPos(22, 3, 25);
    public static final BlockPos V0_B3_BONUS_CHEST = new BlockPos(26, 4, 25);

    // -------------------------------------------------------------------------
    // Variant 1 ("Mirrored Eclipse Cloister") public anchor constants for GameTests
    // -------------------------------------------------------------------------
    // Floor B1 (mirrored corridor phases & SW descent stairwell)
    public static final BlockPos V1_B1_GOSSIP_STONE = new BlockPos(15, 24, 8);
    public static final BlockPos V1_B1_TIME_PHASE_A = new BlockPos(22, 24, 12);
    public static final BlockPos V1_B1_TIME_PHASE_B = new BlockPos(19, 24, 17);
    public static final BlockPos V1_B1_CRYSTAL = new BlockPos(5, 25, 17);
    public static final BlockPos V1_B1_KEY_CTRL = new BlockPos(15, 23, 17);
    public static final BlockPos V1_B1_KEY_GATE = new BlockPos(22, 24, 22);
    public static final BlockPos V1_B1_KEY_CHEST = new BlockPos(25, 25, 26);
    public static final BlockPos V1_B1_DOOR = new BlockPos(8, 24, 26);

    // Floor B2 (East Lunar Wing + shifted Sundial altar + NE descent stairwell)
    public static final BlockPos V1_B2_SOLAR_CREST = new BlockPos(15, 15, 16);
    public static final BlockPos V1_B2_SOLAR_CTRL = new BlockPos(15, 13, 16);
    public static final BlockPos V1_B2_LUNAR_GATE = new BlockPos(21, 14, 15);
    public static final BlockPos V1_B2_SOLAR_GATE = new BlockPos(9, 14, 15);
    public static final BlockPos V1_B2_TIME_PARTITION = new BlockPos(25, 14, 12);
    public static final BlockPos V1_B2_WEST_CRYSTAL = new BlockPos(5, 15, 8);
    public static final BlockPos V1_B2_EAST_CRYSTAL = new BlockPos(25, 15, 9);
    public static final BlockPos V1_B2_SHUTTER = new BlockPos(5, 15, 13);
    public static final BlockPos V1_B2_KEY_CTRL = new BlockPos(15, 13, 13);
    public static final BlockPos V1_B2_KEY_CHEST = new BlockPos(25, 15, 20);
    public static final BlockPos V1_B2_DOOR = new BlockPos(20, B2_STAND_Y, 4);

    // Cistern, two intermediate keys and the bridge above the vault.
    public static final BlockPos V1_B3_HYDRO_CREST = new BlockPos(15, 6, 12);
    public static final BlockPos V1_B3_HYDRO_CTRL = new BlockPos(15, 2, 12);
    public static final BlockPos V1_B3_WELL_WATER_SAMPLE = new BlockPos(15, 5, 15);
    public static final BlockPos V1_B3_KEY_ONE = new BlockPos(24, 8, 25);
    public static final BlockPos V1_B3_BLUE_DOOR = new BlockPos(13, 3, 7);
    public static final BlockPos V1_B3_KEY_TWO = new BlockPos(20, 4, 14);
    public static final BlockPos V1_B3_GOLD_DOOR = new BlockPos(10, 3, 15);
    public static final BlockPos V1_B3_GOLD_PUMP_GATE = new BlockPos(33, 3, 24);
    public static final BlockPos V1_B3_SANCTUM_GATE = new BlockPos(11, 3, 22);
    public static final BlockPos V1_B3_REWARD_CHEST = new BlockPos(15, 4, 27);
    public static final BlockPos V1_B3_ROYAL_SEAL = new BlockPos(8, 3, 25);
    public static final BlockPos V1_B3_BONUS_CHEST = new BlockPos(4, 4, 25);

    private TimeCorridorBuilder() {}

    public static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant,
                             Palette palette, BiomeDecor decor, int surfaceRelY) {
        boolean mirrorV1 = Math.floorMod(variant, 2) == 1;
        buildBaseEnvelope(canvas, palette);
        new TimeCorridorCistern(canvas, palette, decor, mirrorV1).build(theme);
        buildFloorB2(canvas, palette, decor, mirrorV1);
        buildFloorB1(canvas, palette, decor, mirrorV1);

        // Inter-floor unbreakable 5x5 spiral stairwells punched cleanly after floor builds
        if (!mirrorV1) {
            // V0 B2 -> B3 (NW at cx=4, cz=4, y=2..13): top entry EAST (x=6), bottom exit SOUTH (z=6)
            buildSpiralStairwell11(canvas, 4, 4, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.EAST, palette);
            // V0 B1 -> B2 (SE at cx=26, cz=26, y=13..23): top entry WEST (x=24), bottom exit WEST (x=24)
            buildSpiralStairwell10(canvas, 26, 26, B2_FLOOR_Y, B1_FLOOR_Y, ROOF_Y,
                    Direction.WEST, Direction.WEST, palette);
        } else {
            // V1 B2 -> B3 (NE at cx=26, cz=4, y=2..13): top entry WEST (x=24), bottom exit SOUTH (z=6)
            buildSpiralStairwell11(canvas, 26, 4, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.WEST, palette);
            // V1 B1 -> B2 (SW at cx=4, cz=26, y=13..23): top entry EAST (x=6), bottom exit EAST (x=6)
            buildSpiralStairwell10(canvas, 4, 26, B2_FLOOR_Y, B1_FLOOR_Y, ROOF_Y,
                    Direction.EAST, Direction.EAST, palette);
        }

        // Sealed Overworld surface entrance shaft rising from B1 (cx=15, cz=3, opening South at z=5)
        OverworldPuzzleChambers.buildSealedSurfaceEntrance(canvas, B1_FLOOR_Y, OUTER_ROOF_Y, surfaceRelY, palette, decor);
    }

    /**
     * Constructs the 100% unbreakable {@code 31 x 33 x 31} outer armor shell, solid inter-floor
     * decks ({@code y = 1}, {@code y = 12}, {@code y = 22}), and three vaulted floor shells
     * (B3: {@code y = 2..11}, B2: {@code y = 13..21}, B1: {@code y = 23..31}).
     */
    private static void buildBaseEnvelope(PuzzleChamberCanvas canvas, Palette palette) {
        canvas.buildProtectedBox(0, OUTER_FLOOR_Y, 0, WIDTH - 1, OUTER_ROOF_Y, DEPTH - 1, palette);

        canvas.fill(1, B3_SUBFLOOR_Y, 1, WIDTH - 2, B3_SUBFLOOR_Y, DEPTH - 2, palette.unbreakableTrim());
        canvas.fill(1, B2_SUBFLOOR_Y, 1, WIDTH - 2, B2_SUBFLOOR_Y, DEPTH - 2, palette.unbreakableTrim());
        canvas.fill(1, B1_SUBFLOOR_Y, 1, WIDTH - 2, B1_SUBFLOOR_Y, DEPTH - 2, palette.unbreakableTrim());

        canvas.buildUnbreakableRoom(1, B3_FLOOR_Y, 1, 29, B3_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B2_FLOOR_Y, 1, 29, B2_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B1_FLOOR_Y, 1, 29, ROOF_Y, 29, palette);
    }

    // =========================================================================
    // FLOOR B1: CATACOMB OF SHIFTING CORRIDORS
    // =========================================================================

    private static void buildFloorB1(PuzzleChamberCanvas canvas, Palette palette, BiomeDecor decor, boolean mirrorV1) {
        // --- 1. Full-height unbreakable catacomb dividers (y = 23..30, vaulted stone ceilings) ---
        canvas.buildUnbreakableDividerZ(2, B1_FLOOR_Y, 12, 28, ROOF_Y - 1, palette);
        canvas.buildUnbreakableDividerZ(2, B1_FLOOR_Y, 22, 28, ROOF_Y - 1, palette);
        canvas.buildUnbreakableDividerX(11, B1_FLOOR_Y, 12, ROOF_Y - 1, 22, palette);
        canvas.buildUnbreakableDividerX(19, B1_FLOOR_Y, 12, ROOF_Y - 1, 22, palette);

        int foyerWallX = mirrorV1 ? 8 : 22;
        canvas.buildUnbreakableDividerX(foyerWallX, B1_FLOOR_Y, 22, ROOF_Y - 1, 28, palette);

        int entryX = mirrorV1 ? 22 : 8;
        int entryWall = mirrorV1 ? 19 : 11;
        int shutterX = 30 - entryWall;
        int crystalX = mirrorV1 ? 5 : 25;
        int keyX = 30 - crystalX;

        // Enter the central nave through the side wall. The south exit closes when the
        // firing slit opens. The key vault can only be reached by retracing the entry wing.
        canvas.buildUnbreakableDividerX(entryWall, B1_FLOOR_Y, 23, ROOF_Y - 1, 28, palette);
        placeTimeDoorZ(canvas, entryX, B1_STAND_Y, 12, false, palette);
        placeTimeDoorX(canvas, entryWall, B1_STAND_Y, 17, false, palette);
        placeTimeDoorZ(canvas, 15, B1_STAND_Y, 22, true, palette);
        canvas.placeTimeBlock(shutterX, B1_STAND_Y + 1, 17, false);
        canvas.placePuzzleGate(entryX, B1_STAND_Y, 22, entryX, B1_STAND_Y + 2, 22, false);

        // --- 3. North Entry Hall (x = 2..28, z = 6..11) ---
        placeChronosInlay(canvas, 15, B1_FLOOR_Y, 8, decor, Blocks.AMETHYST_BLOCK);
        canvas.placeGossipStone(15, B1_STAND_Y, 8, OverworldPuzzleChambers.HINT_TIME);
        canvas.archRibX(2, 28, ROOF_Y - 1, 7, palette);
        canvas.archRibX(2, 28, ROOF_Y - 1, 10, palette);
        canvas.pillar(6, B1_STAND_Y, ROOF_Y - 1, 7, palette);
        canvas.pillar(24, B1_STAND_Y, ROOF_Y - 1, 7, palette);
        canvas.hangingLantern(10, ROOF_Y, 2, 8, palette.lanternBlock());
        canvas.hangingLantern(20, ROOF_Y, 2, 8, palette.lanternBlock());
        canvas.hangingLantern(15, ROOF_Y, 2, 10, palette.lanternBlock());

        canvas.standingLantern(entryX - 2, B1_STAND_Y, 11, palette.lanternBlock());
        canvas.standingLantern(entryX + 2, B1_STAND_Y, 11, palette.lanternBlock());
        // Decorative archive shelving & jars on Entry Hall flanks
        for (int z = 6; z <= 9; z++) {
            canvas.set(2, B1_STAND_Y, z, decor.crateBlock());
            canvas.set(2, B1_STAND_Y + 1, z, decor.crateBlock());
            canvas.set(28, B1_STAND_Y, z, decor.crateBlock());
            canvas.set(28, B1_STAND_Y + 1, z, decor.crateBlock());
        }
        canvas.placeJar(4, B1_STAND_Y, 6);
        canvas.placeJar(26, B1_STAND_Y, 6);
        canvas.placeJar(4, B1_STAND_Y, 11);
        canvas.placeJar(26, B1_STAND_Y, 11);

        // --- 4. West & East Catacomb Corridors (x = 2..10 and x = 20..28, z = 13..21) ---
        furnishB1SideCorridor(canvas, 2, 10, palette, decor);
        furnishB1SideCorridor(canvas, 20, 28, palette, decor);

        // --- 5. Central firing line (x = 12..18, z = 13..21) ---
        placeChronosInlay(canvas, 15, B1_FLOOR_Y, 17, decor, Blocks.AMETHYST_BLOCK);
        canvas.archRibX(12, 18, ROOF_Y - 1, 14, palette);
        canvas.archRibX(12, 18, ROOF_Y - 1, 20, palette);
        canvas.pillar(12, B1_STAND_Y, ROOF_Y - 1, 13, palette);
        canvas.pillar(18, B1_STAND_Y, ROOF_Y - 1, 13, palette);
        canvas.pillar(12, B1_STAND_Y, ROOF_Y - 1, 21, palette);
        canvas.pillar(18, B1_STAND_Y, ROOF_Y - 1, 21, palette);
        canvas.hangingLantern(15, ROOF_Y, 2, 17, palette.lanternBlock());

        // A single eye-level opening frames the blue crystal across the empty east/west
        // shrine. The matching inlay is visible from the entry wing before the first song.
        canvas.set(crystalX, B1_STAND_Y, 17, palette.unbreakableTrim());
        canvas.placeCrystalSwitch(crystalX, B1_STAND_Y + 1, 17, false);
        canvas.set(crystalX, B1_STAND_Y + 2, 17, decor.poolLight());
        canvas.set(shutterX, B1_STAND_Y, 17, palette.unbreakableTrim());
        canvas.set(shutterX, B1_STAND_Y + 2, 17, palette.unbreakableTrim());
        canvas.placeJar(13, B1_STAND_Y, 14);
        canvas.placeJar(17, B1_STAND_Y, 14);

        // Once aligned, the vault remains open even if a second projectile hits the crystal.
        canvas.placePuzzleController(15, B1_FLOOR_Y, 17,
                List.of(LocalCondition.timeBlock(shutterX, B1_STAND_Y + 1, 17, true),
                        LocalCondition.crystal(crystalX, B1_STAND_Y + 1, 17, true)),
                List.of(LocalAction.openGate(entryX, B1_STAND_Y, 22, entryX, B1_STAND_Y + 2, 22),
                        LocalAction.spawnKeyChest(keyX, B1_STAND_Y + 1, 26, Direction.NORTH)),
                false, false);
        placeChronosInlay(canvas, keyX, B1_FLOOR_Y, 26, decor, Blocks.AMETHYST_BLOCK);
        canvas.set(keyX, B1_STAND_Y, 26, palette.unbreakableTrim());
        canvas.hangingLantern(keyX, ROOF_Y, 2, 26, palette.lanternBlock());
        canvas.placeJar(keyX - 2, B1_STAND_Y, 27);
        canvas.placeJar(keyX + 2, B1_STAND_Y, 27);

        canvas.archRibX(mirrorV1 ? 9 : 12, mirrorV1 ? 18 : 21, ROOF_Y - 1, 24, palette);
        canvas.hangingLantern(15, ROOF_Y, 2, 24, palette.lanternBlock());
        placeChronosInlay(canvas, 15, B1_FLOOR_Y, 26, decor, Blocks.AMETHYST_BLOCK);

        // --- 7. Key-Locked B1 -> B2 Dungeon Iron Door & Descent Foyer ---
        Direction doorFacing = mirrorV1 ? Direction.EAST : Direction.WEST;
        canvas.placeDungeonIronDoor(foyerWallX, B1_STAND_Y, 26, doorFacing, palette);
        int doorApproachX = mirrorV1 ? 9 : 21;
        canvas.standingLantern(doorApproachX, B1_STAND_Y, 24, palette.lanternBlock());
        canvas.standingLantern(doorApproachX, B1_STAND_Y, 28, palette.lanternBlock());
        int foyerVestibuleX = mirrorV1 ? 7 : 23;
        canvas.standingLantern(foyerVestibuleX, B1_STAND_Y, 24, palette.lanternBlock());
        canvas.placeJar(foyerVestibuleX, B1_STAND_Y, 28);
    }

    private static void furnishB1SideCorridor(PuzzleChamberCanvas canvas, int x0, int x1,
                                              Palette palette, BiomeDecor decor) {
        int midX = (x0 + x1) / 2;
        placeChronosInlay(canvas, midX, B1_FLOOR_Y, 17, decor, Blocks.AMETHYST_BLOCK);
        canvas.archRibX(x0, x1, ROOF_Y - 1, 15, palette);
        canvas.archRibX(x0, x1, ROOF_Y - 1, 19, palette);
        canvas.hangingLantern(midX, ROOF_Y, 2, 15, palette.lanternBlock());
        canvas.hangingLantern(midX, ROOF_Y, 2, 19, palette.lanternBlock());
        int outerX = x0 == 2 ? 2 : 28;
        for (int z = 14; z <= 20; z += 3) {
            canvas.pillar(outerX, B1_STAND_Y, ROOF_Y - 1, z, palette);
        }
        canvas.placeJar(outerX + (x0 == 2 ? 1 : -1), B1_STAND_Y, 13);
        canvas.placeJar(outerX + (x0 == 2 ? 1 : -1), B1_STAND_Y, 21);
    }

    // =========================================================================
    // FLOOR B2: SUNDIAL SANCTUM (y = 13..21, Solar/Lunar + Song of Time)
    // =========================================================================

    private static void buildFloorB2(PuzzleChamberCanvas canvas, Palette palette, BiomeDecor decor, boolean mirrorV1) {
        // --- 1. Full-height unbreakable walls bounding Nave, Wings, Arrival & Descent Galleries ---
        canvas.buildUnbreakableDividerZ(2, B2_FLOOR_Y, 7, 28, B2_CEIL_Y - 1, palette);
        canvas.buildUnbreakableDividerZ(2, B2_FLOOR_Y, 23, 28, B2_CEIL_Y - 1, palette);
        canvas.buildUnbreakableDividerX(9, B2_FLOOR_Y, 7, B2_CEIL_Y - 1, 23, palette);
        canvas.buildUnbreakableDividerX(21, B2_FLOOR_Y, 7, B2_CEIL_Y - 1, 23, palette);

        // Solidify unused far corner of North Descent Gallery opposite B2->B3 stairwell
        if (!mirrorV1) {
            canvas.fillUnbreakable(21, B2_STAND_Y, 2, 28, B2_CEIL_Y - 1, 6, palette);
        } else {
            canvas.fillUnbreakable(2, B2_STAND_Y, 2, 9, B2_CEIL_Y - 1, 6, palette);
        }

        // Open central archway from South Arrival Vestibule (z = 24..28) into Central Sundial Nave
        canvas.carveArchwayZ(15, B2_FLOOR_Y, 23, 2, 5, palette);

        // --- 2. South Arrival Vestibule (z = 24..28) ---
        canvas.archRibX(2, 28, B2_CEIL_Y - 1, 26, palette);
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 26, palette.lanternBlock());
        canvas.hangingLantern(mirrorV1 ? 21 : 9, B2_CEIL_Y, 1, 26, palette.lanternBlock());
        placeChronosInlay(canvas, 15, B2_FLOOR_Y, 26, decor, Blocks.CHISELED_QUARTZ_BLOCK);
        int arrivalFarX = mirrorV1 ? 27 : 3;
        canvas.standingLantern(arrivalFarX, B2_STAND_Y, 25, palette.lanternBlock());
        canvas.placeJar(arrivalFarX, B2_STAND_Y, 27);
        canvas.placeJar(12, B2_STAND_Y, 24);
        canvas.placeJar(18, B2_STAND_Y, 24);

        // --- 3. Lunar & Solar Portcullis Gates (x = 9 and x = 21, y = 14..16, z = 14..16) ---
        int lunarGateX = mirrorV1 ? 21 : 9;
        int solarGateX = mirrorV1 ? 9 : 21;
        boolean day = canvas.isCrestActive(PuzzleMechanismBlocks.CrestKind.SOLAR);
        framePuzzleGateX(canvas, lunarGateX, B2_FLOOR_Y, 14, 16, 16, !day, palette);
        framePuzzleGateX(canvas, solarGateX, B2_FLOOR_Y, 14, 16, 16, day, palette);

        // The two T-shaped reliefs show the crystal colors required at the exit.
        int lunarFaceX = lunarGateX == 9 ? 10 : 20;
        int solarFaceX = solarGateX == 21 ? 20 : 10;
        // Lunar portal frieze
        canvas.set(lunarFaceX, 17, 15, Blocks.BLUE_CONCRETE);
        canvas.set(lunarFaceX, 18, 14, Blocks.CHISELED_DEEPSLATE);
        canvas.set(lunarFaceX, 18, 15, Blocks.BLUE_CONCRETE);
        canvas.set(lunarFaceX, 18, 16, Blocks.CHISELED_DEEPSLATE);
        placeCandlePlinth(canvas, lunarFaceX, B2_STAND_Y, 13, Blocks.BLUE_CANDLE, 2, true, palette);
        placeCandlePlinth(canvas, lunarFaceX, B2_STAND_Y, 17, Blocks.BLUE_CANDLE, 2, true, palette);
        // Solar portal frieze
        canvas.set(solarFaceX, 17, 15, Blocks.GOLD_BLOCK);
        canvas.set(solarFaceX, 18, 14, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.set(solarFaceX, 18, 15, Blocks.GOLD_BLOCK);
        canvas.set(solarFaceX, 18, 16, Blocks.CHISELED_QUARTZ_BLOCK);
        placeCandlePlinth(canvas, solarFaceX, B2_STAND_Y, 13, Blocks.YELLOW_CANDLE, 3, true, palette);
        placeCandlePlinth(canvas, solarFaceX, B2_STAND_Y, 17, Blocks.YELLOW_CANDLE, 3, true, palette);

        // --- 4. Central Sundial Nave (x = 10..20, z = 8..22) ---
        int sundialZ = mirrorV1 ? 16 : 15;
        int keyDaisZ = mirrorV1 ? 13 : 12;

        // Astronomical dial floor mosaic (subtle sun/moon half-rings around central plinth)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int dist2 = dx * dx + dz * dz;
                if (dist2 == 0) {
                    canvas.set(15, B2_FLOOR_Y, sundialZ, palette.unbreakableTrim());
                } else if (dist2 <= 2) {
                    boolean lunarSide = mirrorV1 ? dx > 0 : dx < 0;
                    boolean solarSide = mirrorV1 ? dx < 0 : dx > 0;
                    canvas.set(15 + dx, B2_FLOOR_Y, sundialZ + dz,
                            lunarSide ? Blocks.AMETHYST_BLOCK
                                    : solarSide ? Blocks.GOLD_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK);
                } else if (dist2 <= 5) {
                    canvas.set(15 + dx, B2_FLOOR_Y, sundialZ + dz, Blocks.DEEPSLATE_TILES);
                }
            }
        }
        canvas.set(13, B2_FLOOR_Y, sundialZ, decor.poolLight());
        canvas.set(17, B2_FLOOR_Y, sundialZ, decor.poolLight());
        canvas.set(15, B2_FLOOR_Y, sundialZ + 2, decor.poolLight());

        // Vaulted nave ribs & columns
        canvas.archRibX(10, 20, B2_CEIL_Y - 1, 10, palette);
        canvas.archRibX(10, 20, B2_CEIL_Y - 1, 15, palette);
        canvas.archRibX(10, 20, B2_CEIL_Y - 1, 20, palette);
        canvas.pillar(11, B2_STAND_Y, B2_CEIL_Y - 1, 9, palette);
        canvas.pillar(19, B2_STAND_Y, B2_CEIL_Y - 1, 9, palette);
        canvas.pillar(11, B2_STAND_Y, B2_CEIL_Y - 1, 21, palette);
        canvas.pillar(19, B2_STAND_Y, B2_CEIL_Y - 1, 21, palette);
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 10, palette.lanternBlock());
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 15, palette.lanternBlock());
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 20, palette.lanternBlock());

        // Start the crest, controller and both wings on the same phase of the overworld clock.
        canvas.set(15, B2_STAND_Y, sundialZ, palette.unbreakableTrim());
        canvas.placeAncientCrest(15, B2_STAND_Y + 1, sundialZ, PuzzleMechanismBlocks.CrestKind.SOLAR, day);

        canvas.placePuzzleController(
                15, B2_FLOOR_Y, sundialZ,
                List.of(LocalCondition.crest(15, B2_STAND_Y + 1, sundialZ, true)),
                List.of(
                        LocalAction.closeGate(lunarGateX, B2_STAND_Y, 14, lunarGateX, B2_STAND_Y + 2, 16),
                        LocalAction.openGate(solarGateX, B2_STAND_Y, 14, solarGateX, B2_STAND_Y + 2, 16)
                ),
                true, false, day);

        // Yellow on the lunar side exposes the solar switch. Turning that switch blue
        // releases the shortcut and the key, independently of the exit gate.
        int lunarX = mirrorV1 ? 25 : 5;
        int solarX = 30 - lunarX;
        int shortcutX = mirrorV1 ? 7 : 23;
        canvas.placePuzzleController(15, B2_FLOOR_Y, 10,
                List.of(LocalCondition.timeBlock(lunarX, B2_STAND_Y, 12, true),
                        LocalCondition.crystal(lunarX, B2_STAND_Y + 1, 9, true)),
                List.of(LocalAction.openGate(solarX, B2_STAND_Y + 1, 13, solarX, B2_STAND_Y + 1, 13)),
                false, true);
        canvas.placePuzzleGate(shortcutX, B2_STAND_Y, 23, shortcutX, B2_STAND_Y + 2, 23, false);
        canvas.set(lunarX, B2_STAND_Y, 20, palette.unbreakableTrim());
        canvas.placePuzzleController(15, B2_FLOOR_Y, keyDaisZ,
                List.of(LocalCondition.crest(15, B2_STAND_Y + 1, sundialZ, true),
                        LocalCondition.gateOpen(solarX, B2_STAND_Y + 1, 13),
                        LocalCondition.crystal(lunarX, B2_STAND_Y + 1, 9, true),
                        LocalCondition.crystal(solarX, B2_STAND_Y + 1, 8, false)),
                List.of(LocalAction.openGate(shortcutX, B2_STAND_Y, 23, shortcutX, B2_STAND_Y + 2, 23),
                        LocalAction.spawnKeyChest(lunarX, B2_STAND_Y + 1, 20, Direction.NORTH)),
                false, false);

        // --- 5. West & East Astronomical Wings ---
        buildB2Wing(canvas, 2, 8, 5, !mirrorV1, palette, decor);
        buildB2Wing(canvas, 22, 28, 25, mirrorV1, palette, decor);

        // Both crystals start on their matching colors. Keep generation silent.
        boolean initiallyOpen = true;
        canvas.carveArchwayZ(15, B2_FLOOR_Y, 7, 2, 5, palette);
        canvas.placePuzzleGate(13, B2_STAND_Y, 7, 17, B2_STAND_Y + 4, 7, initiallyOpen);
        canvas.placePuzzleController(15, B2_FLOOR_Y, 7,
                List.of(LocalCondition.crystal(lunarX, B2_STAND_Y + 1, 9, false),
                        LocalCondition.crystal(solarX, B2_STAND_Y + 1, 8, true)),
                List.of(LocalAction.openGateWithChime(13, B2_STAND_Y, 7, 17, B2_STAND_Y + 4, 7)),
                true, false, initiallyOpen);
        canvas.standingLantern(12, B2_STAND_Y, 8, palette.lanternBlock());
        canvas.standingLantern(18, B2_STAND_Y, 8, palette.lanternBlock());
        int galleryMinX = mirrorV1 ? 10 : 7;
        int galleryMaxX = mirrorV1 ? 23 : 20;
        canvas.archRibX(galleryMinX, galleryMaxX, B2_CEIL_Y - 1, 4, palette);
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 4, palette.lanternBlock());
        canvas.hangingLantern(mirrorV1 ? 21 : 9, B2_CEIL_Y, 1, 4, palette.lanternBlock());
        canvas.placeJar(mirrorV1 ? 11 : 19, B2_STAND_Y, 2);
        canvas.placeJar(mirrorV1 ? 11 : 19, B2_STAND_Y, 6);

        // A separate wall across the B2 gallery leaves a three-block landing before the stairs.
        BlockPos door = mirrorV1 ? V1_B2_DOOR : V0_B2_DOOR;
        Direction facing = mirrorV1 ? Direction.WEST : Direction.EAST;
        int doorX = door.getX();
        canvas.buildUnbreakableDividerX(doorX, B2_FLOOR_Y, 2, B2_CEIL_Y - 1, 6, palette);
        canvas.placeDungeonIronDoor(doorX, door.getY(), door.getZ(), facing, palette);
        canvas.standingLantern(doorX + facing.getStepX(), B2_STAND_Y, 2, palette.lanternBlock());
        canvas.standingLantern(doorX + facing.getStepX(), B2_STAND_Y, 6, palette.lanternBlock());
    }

    /**
     * The lunar wing alternates the switch and key niches. The solar wing is a shooting
     * gallery with an outward return passage under the south arch.
     */
    private static void buildB2Wing(PuzzleChamberCanvas canvas, int x0, int x1, int crystalX,
                                    boolean lunarWithTimePartition, Palette palette, BiomeDecor decor) {
        Block accent = lunarWithTimePartition ? Blocks.AMETHYST_BLOCK : Blocks.GOLD_BLOCK;
        Block candle = lunarWithTimePartition ? Blocks.BLUE_CANDLE : Blocks.YELLOW_CANDLE;

        // North Shrine divider at z = 12 and South Alcove divider at z = 18
        canvas.buildUnbreakableDividerZ(x0, B2_FLOOR_Y, 12, x1, B2_CEIL_Y - 1, palette);
        canvas.buildUnbreakableDividerZ(x0, B2_FLOOR_Y, 18, x1, B2_CEIL_Y - 1, palette);

        if (lunarWithTimePartition) {
            // 2x2 solid TIME_BLOCK (ETHEREAL=false) sealing North Crystal Shrine (4 blocks)
            int portalMinX = x0 == 2 ? 4 : 25;
            placeTimeWall2x2Z(canvas, portalMinX, B2_STAND_Y, 12, false, palette);
            // 2x2 ethereal TIME_BLOCK (ETHEREAL=true) opening South Relic Alcove (4 blocks; total = 8 <= 10)
            placeTimeWall2x2Z(canvas, portalMinX, B2_STAND_Y, 18, true, palette);
            placeCandlePlinth(canvas, portalMinX - 1, B2_STAND_Y, 13, Blocks.CYAN_CANDLE, 2, false, palette);
            placeCandlePlinth(canvas, portalMinX + 2, B2_STAND_Y, 13, Blocks.CYAN_CANDLE, 2, false, palette);
        } else {
            canvas.buildUnbreakableDividerZ(x0, B2_FLOOR_Y, 13, x1, B2_CEIL_Y - 1, palette);
            canvas.air(crystalX, B2_STAND_Y + 1, 12);
            canvas.placePuzzleGate(crystalX, B2_STAND_Y + 1, 13, crystalX, B2_STAND_Y + 1, 13, false);
            canvas.carveArchwayZ(crystalX, B2_FLOOR_Y, 18, 1, 3, palette);
        }

        // Wing ante-chamber (z = 13..17)
        placeChronosInlay(canvas, crystalX, B2_FLOOR_Y, 15, decor, accent);
        canvas.archRibX(x0, x1, B2_CEIL_Y - 1, 15, palette);
        canvas.hangingLantern(crystalX, B2_CEIL_Y, 1, 15, palette.lanternBlock());

        int shrineZ = lunarWithTimePartition ? 9 : 8;
        placeChronosInlay(canvas, crystalX, B2_FLOOR_Y, 9, decor, accent);
        canvas.set(crystalX, B2_STAND_Y, shrineZ, palette.unbreakableTrim());
        canvas.placeCrystalSwitch(crystalX, B2_STAND_Y + 1, shrineZ, !lunarWithTimePartition);
        canvas.set(crystalX, B2_STAND_Y + 2, shrineZ, decor.poolLight());
        canvas.standingLantern(x0, B2_STAND_Y, 8, palette.lanternBlock());
        canvas.standingLantern(x1, B2_STAND_Y, 8, palette.lanternBlock());
        canvas.hangingLantern(crystalX, B2_CEIL_Y, 1, 10, palette.lanternBlock());
        canvas.placeCandleCluster(x0 + 1, B2_STAND_Y, 8, candle, 3, true);
        canvas.placeCandleCluster(x1 - 1, B2_STAND_Y, 8, candle, 3, true);

        // South Relic Alcove (z = 19..22)
        placeChronosInlay(canvas, crystalX, B2_FLOOR_Y, 20, decor, accent);
        canvas.hangingLantern(crystalX, B2_CEIL_Y, 1, 20, palette.lanternBlock());
        canvas.placeJar(x0, B2_STAND_Y, 22);
        canvas.placeJar(x1, B2_STAND_Y, 22);
        canvas.set(crystalX, B2_STAND_Y, 22, accent);
        canvas.standingLantern(crystalX, B2_STAND_Y + 1, 22, palette.lanternBlock());
    }

    // =========================================================================
    // ARCHITECTURAL & PUZZLE HELPERS
    // =========================================================================

    /** Places a 1x2 TIME_BLOCK doorway through a Z-divider wall, framed tightly in unbreakable trim. */
    private static void placeTimeDoorZ(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                       boolean ethereal, Palette palette) {
        canvas.fill(x - 1, standY - 1, z, x + 1, standY + 2, z, palette.unbreakableTrim());
        canvas.set(x, standY - 1, z, palette.unbreakableFloor());
        canvas.placeTimeBlock(x, standY, z, ethereal);
        canvas.placeTimeBlock(x, standY + 1, z, ethereal);
    }

    /** Places a 1x2 TIME_BLOCK doorway through an X-divider wall, framed tightly in unbreakable trim. */
    private static void placeTimeDoorX(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                       boolean ethereal, Palette palette) {
        canvas.fill(x, standY - 1, z - 1, x, standY + 2, z + 1, palette.unbreakableTrim());
        canvas.set(x, standY - 1, z, palette.unbreakableFloor());
        canvas.placeTimeBlock(x, standY, z, ethereal);
        canvas.placeTimeBlock(x, standY + 1, z, ethereal);
    }

    /** Places a 2x2 TIME_BLOCK partition through a Z-divider wall, framed tightly in unbreakable trim. */
    private static void placeTimeWall2x2Z(PuzzleChamberCanvas canvas, int minX, int standY, int z,
                                          boolean ethereal, Palette palette) {
        canvas.fill(minX - 1, standY - 1, z, minX + 2, standY + 2, z, palette.unbreakableTrim());
        canvas.fill(minX, standY - 1, z, minX + 1, standY - 1, z, palette.unbreakableFloor());
        for (int x = minX; x <= minX + 1; x++) {
            for (int y = standY; y <= standY + 1; y++) {
                canvas.placeTimeBlock(x, y, z, ethereal);
            }
        }
    }

    /** Places an unbreakable-framed PuzzleGate across an X-divider wall. */
    private static void framePuzzleGateX(PuzzleChamberCanvas canvas, int x, int floorY,
                                         int z0, int z1, int topY, boolean open, Palette palette) {
        canvas.fill(x, floorY, z0 - 1, x, topY + 1, z1 + 1, palette.unbreakableTrim());
        canvas.fill(x, floorY, z0, x, floorY, z1, palette.unbreakableFloor());
        canvas.placePuzzleGate(x, floorY + 1, z0, x, topY, z1, open);
    }

    /** Places a flush 3x3 quartz/deepslate/accent floor mosaic (zero carpets!). */
    private static void placeChronosInlay(PuzzleChamberCanvas canvas, int cx, int floorY, int cz,
                                          BiomeDecor decor, Block cornerAccent) {
        canvas.set(cx, floorY, cz, decor.poolLight());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            canvas.set(cx + d.getStepX(), floorY, cz + d.getStepZ(), Blocks.DEEPSLATE_TILES);
        }
        canvas.set(cx - 1, floorY, cz - 1, cornerAccent);
        canvas.set(cx + 1, floorY, cz - 1, cornerAccent);
        canvas.set(cx - 1, floorY, cz + 1, cornerAccent);
        canvas.set(cx + 1, floorY, cz + 1, cornerAccent);
    }

    /** Places a subtle carved stone sconce topped with a candle cluster for abstract temple atmosphere. */
    private static void placeCandlePlinth(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                          Block candleBlock, int count, boolean lit, Palette palette) {
        canvas.set(x, standY, z, palette.unbreakableTrim());
        canvas.placeCandleCluster(x, standY + 1, z, candleBlock, count, lit);
    }

    /**
     * Builds a 5x5 100% unbreakable-cased spiral stairwell spanning a 10-block rise
     * ({@code topFloorY - bottomFloorY == 10}, e.g. B2 {@code y = 13} -> B1 {@code y = 23})
     * with flush top landing caps and >= 3 blocks of headroom on every turn.
     */
    private static void buildSpiralStairwell10(PuzzleChamberCanvas canvas, int cx, int cz,
                                               int bottomFloorY, int topFloorY, int upperCeilY,
                                               Direction topOpenSide, Direction bottomOpenSide,
                                               Palette palette) {
        canvas.buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, palette);
        buildUpperStairwellTurret(canvas, cx, cz, topFloorY, upperCeilY, palette);

        // Top step idx=1 sits at (+1, -1) at topFloorY
        switch (topOpenSide) {
            case WEST -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx - 1, topFloorY, cz + 1, palette.unbreakableFloor());
                // The step below this tile climbs onto a full corner block.
                // Leave headroom for the jump and enter from the adjacent landing.
                canvas.air(cx - 1, topFloorY, cz);
                canvas.fill(cx - 2, topFloorY, cz - 1, cx - 2, topFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx - 2, topFloorY + 1, cz + 1, cx - 2, topFloorY + 4, cz + 1);
            }
            case EAST -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.carveArchwayX(cx + 2, topFloorY, cz, 1, 4, palette);
            }
            default -> throw new IllegalArgumentException("Unsupported topOpenSide: " + topOpenSide);
        }

        switch (bottomOpenSide) {
            case WEST -> canvas.carveArchwayX(cx - 2, bottomFloorY, cz, 1, 4, palette);
            case EAST -> {
                // Keep (cx+1, cz-1) walled where step y=bottomFloorY+2 sits; open spacious z=cz..cz+1
                canvas.fill(cx + 2, bottomFloorY, cz - 1, cx + 2, bottomFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx + 2, bottomFloorY + 1, cz, cx + 2, bottomFloorY + 3, cz + 1);
            }
            case SOUTH -> canvas.carveArchwayZ(cx, bottomFloorY, cz + 2, 1, 4, palette);
            default -> throw new IllegalArgumentException("Unsupported bottomOpenSide: " + bottomOpenSide);
        }
    }

    /**
     * Builds a 5x5 100% unbreakable-cased spiral stairwell spanning an 11-block rise
     * ({@code topFloorY - bottomFloorY == 11}, e.g. B3 {@code y = 2} -> B2 {@code y = 13})
     * with flush top landing caps and >= 3 blocks of headroom on every turn.
     */
    private static void buildSpiralStairwell11(PuzzleChamberCanvas canvas, int cx, int cz,
                                               int bottomFloorY, int topFloorY, int upperCeilY,
                                               Direction topOpenSide, Palette palette) {
        canvas.buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, palette);
        buildUpperStairwellTurret(canvas, cx, cz, topFloorY, upperCeilY, palette);

        // Top step idx=2 sits at (+1, 0) at topFloorY (stair climbing SOUTH onto (+1, +1))
        canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
        canvas.set(cx, topFloorY, cz + 1, palette.unbreakableFloor());
        canvas.set(cx - 1, topFloorY, cz + 1, palette.unbreakableFloor());
        canvas.set(cx - 1, topFloorY, cz, palette.unbreakableFloor());

        switch (topOpenSide) {
            case EAST -> {
                canvas.fill(cx + 2, topFloorY, cz - 1, cx + 2, topFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx + 2, topFloorY + 1, cz, cx + 2, topFloorY + 4, cz + 1);
            }
            case WEST -> {
                canvas.fill(cx - 2, topFloorY, cz - 1, cx - 2, topFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx - 2, topFloorY + 1, cz, cx - 2, topFloorY + 4, cz + 1);
            }
            default -> throw new IllegalArgumentException("Unsupported topOpenSide: " + topOpenSide);
        }

        canvas.carveArchwayZ(cx, bottomFloorY, cz + 2, 1, 4, palette);
    }

    private static void buildUpperStairwellTurret(PuzzleChamberCanvas canvas, int cx, int cz,
                                                  int topFloorY, int upperCeilY, Palette palette) {
        for (int y = topFloorY + 1; y < upperCeilY; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (outer) {
                        canvas.set(cx + dx, y, cz + dz,
                                (y == topFloorY + 1 || y == upperCeilY - 1)
                                        ? palette.unbreakableTrim()
                                        : palette.unbreakableWall());
                    } else if (dx == 0 && dz == 0) {
                        canvas.set(cx, y, cz, palette.unbreakableTrim());
                    } else {
                        canvas.air(cx + dx, y, cz + dz);
                    }
                }
            }
        }
        canvas.set(cx, topFloorY + 1, cz, palette.unbreakableTrim());
        canvas.set(cx, topFloorY + 2, cz, palette.pillarBlock());
        canvas.standingLantern(cx, topFloorY + 3, cz, palette.lanternBlock());
    }
}
