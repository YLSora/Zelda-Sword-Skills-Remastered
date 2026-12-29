package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.OverworldPuzzleChambers.BiomeDecor;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.List;

/**
 * The first breach changes the entrance gallery, the second floor folds around a
 * flooded cistern, and the lowest floor cross-links the two demolition galleries.
 * The cistern changes depth, while the cache and treasury shutters follow their crystal colors.
 */
public final class BombChamberBuilder {
    // Shared vertical floor anchors (31x31x31 outer shell: y = 0..30, inter-floor delta = 10)
    public static final int B3_FLOOR_Y = 2;
    public static final int B3_STAND_Y = 3;
    public static final int B3_CEIL_Y = 9;

    public static final int B2_FLOOR_Y = 12;
    public static final int B2_STAND_Y = 13;
    public static final int B2_CEIL_Y = 19;

    public static final int B1_FLOOR_Y = 22;
    public static final int B1_STAND_Y = 23;
    public static final int B1_CEIL_Y = 29;

    /** Top unbreakable armor layer of the 31x31x31 underground structure. */
    public static final int ROOF_Y = 30;

    // -------------------------------------------------------------------------
    // Variant 0 ("Echo Vault") public anchor constants for GameTests
    // -------------------------------------------------------------------------
    public static final BlockPos V0_B1_FLOWER = new BlockPos(23, 24, 6);
    public static final BlockPos V0_B1_TRUE_BLAST = new BlockPos(5, 24, 14);
    public static final BlockPos V0_B1_DECOY_BLAST = new BlockPos(15, 24, 14);
    public static final BlockPos V0_B1_DECOY_CTRL = new BlockPos(15, 24, 16);
    public static final BlockPos V0_B1_CRYSTAL = new BlockPos(3, 27, 25);
    public static final BlockPos V0_B1_KEY_CTRL = new BlockPos(5, 22, 6);
    public static final BlockPos V0_B1_KEY_CHEST = new BlockPos(3, 24, 3);
    public static final BlockPos B1_CACHE_BLAST = new BlockPos(5, 24, 6);
    public static final BlockPos B1_CACHE_SHUTTER = new BlockPos(5, 24, 7);
    public static final BlockPos V0_B1_GATE = new BlockPos(26, 24, 21);
    public static final BlockPos V0_B1_DOOR = new BlockPos(27, 23, 24);

    public static final BlockPos V0_B2_FLOWER = new BlockPos(15, 14, 26);
    public static final BlockPos V0_B2_CISTERN_FLOWER = new BlockPos(15, 16, 16);
    public static final BlockPos V0_B2_DAM_BLAST = new BlockPos(5, 14, 14);
    public static final BlockPos V0_B2_DECOY_BLAST = new BlockPos(24, 14, 14);
    public static final BlockPos V0_B2_DECOY_CTRL = new BlockPos(24, 14, 12);
    public static final BlockPos V0_B2_WATER_SAMPLE = new BlockPos(12, 14, 15);
    public static final BlockPos V0_B2_DRAIN_CTRL = new BlockPos(11, 12, 14);
    public static final BlockPos V0_B2_CRYSTAL = new BlockPos(2, 14, 11);
    public static final BlockPos V0_B2_KEY_CTRL = new BlockPos(17, 12, 9);
    public static final BlockPos V0_B2_KEY_CHEST = new BlockPos(28, 18, 11);
    public static final BlockPos B2_OUTLET = new BlockPos(15, 15, 8);
    public static final BlockPos V0_B2_DOOR = new BlockPos(6, 13, 4);

    public static final BlockPos V0_B3_FLOWER = new BlockPos(15, 4, 7);
    public static final BlockPos V0_B3_WEST_BLAST = new BlockPos(7, 4, 14);
    public static final BlockPos V0_B3_EAST_BLAST = new BlockPos(23, 4, 14);
    public static final BlockPos B3_FINAL_BLAST = new BlockPos(15, 4, 21);
    public static final BlockPos V0_B3_WEST_CRYSTAL = new BlockPos(3, 4, 11);
    public static final BlockPos V0_B3_EAST_CRYSTAL = new BlockPos(27, 4, 11);
    public static final BlockPos V0_B3_VAULT_CTRL = new BlockPos(15, 2, 18);
    public static final BlockPos V0_B3_VAULT_GATE = new BlockPos(15, 4, 20);
    public static final BlockPos V0_B3_REWARD_CHEST = new BlockPos(15, 4, 26);
    public static final BlockPos V0_B3_BONUS_BLAST = new BlockPos(23, 4, 4);
    public static final BlockPos V0_B3_BONUS_CHEST = new BlockPos(26, 3, 5);

    private BombChamberBuilder() {}

    /**
     * Returns one representative center {@link BlockPos} for every distinct blastable {@code SecretStone}
     * bay across all three floors of the requested variant. Every pair on the same floor maintains
     * horizontal separation {@code >= 8} blocks (exceeding the mandatory {@code >= 7}-block threshold).
     */
    public static List<BlockPos> blastBaysForVariant(int variant) {
        int v = Math.floorMod(variant, 3);
        BlockPos b3Bonus = b3BonusBlastForVariant(v);
        return List.of(
                // Floor B1: West (x=5..6), Center (x=15..16), East (x=24..25) along z=14 -> gaps 9, 8, 18
                new BlockPos(5, 24, 14),
                new BlockPos(15, 24, 14),
                new BlockPos(24, 24, 14),
                // Floor B2: West Dam (x=5..6) & East Dam (x=24..25) along z=14 -> gap 18
                new BlockPos(5, 14, 14),
                new BlockPos(24, 14, 14),
                new BlockPos(v == 1 ? 6 : 24, 14, 5),
                // Floor B3: West Wing (x=7, z=14..15), East Wing (x=23, z=14..15),
                // Return alcove, cistern outlet and final treasury seal.
                V0_B3_WEST_BLAST,
                V0_B3_EAST_BLAST,
                B1_CACHE_BLAST,
                new BlockPos(v == 2 ? 19 : 11, 27, 25),
                B2_OUTLET,
                B3_FINAL_BLAST,
                b3Bonus
        );
    }

    public static BlockPos b1TrueBlastForVariant(int variant) {
        return switch (Math.floorMod(variant, 3)) {
            case 1 -> new BlockPos(15, 24, 14);
            case 2 -> new BlockPos(24, 24, 14);
            default -> V0_B1_TRUE_BLAST;
        };
    }

    public static BlockPos b2DamBlastForVariant(int variant) {
        return Math.floorMod(variant, 3) == 1
                ? new BlockPos(24, 14, 14)
                : V0_B2_DAM_BLAST;
    }

    public static BlockPos b3BonusBlastForVariant(int variant) {
        return switch (Math.floorMod(variant, 3)) {
            case 1 -> new BlockPos(8, 4, 26);
            case 2 -> new BlockPos(22, 4, 26);
            default -> V0_B3_BONUS_BLAST;
        };
    }

    public static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant,
                             Palette palette, BiomeDecor decor, int surfaceRelY) {
        int v = Math.floorMod(variant, 3);

        // 1. Sealed 31x31x31 unbreakable armor shell (y = 0..30), solid foundation & inter-floor decks
        canvas.buildProtectedBox(0, 0, 0, 30, 30, 30, palette);
        canvas.fillUnbreakable(1, 1, 1, 29, 1, 29, palette);
        canvas.fillUnbreakable(1, 10, 1, 29, 11, 29, palette);
        canvas.fillUnbreakable(1, 20, 1, 29, 21, 29, palette);

        // Three 6-block-interior-tall unbreakable floor volumes (B3: 2..9, B2: 12..19, B1: 22..29)
        canvas.buildUnbreakableRoom(1, B3_FLOOR_Y, 1, 29, B3_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B2_FLOOR_Y, 1, 29, B2_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B1_FLOOR_Y, 1, 29, B1_CEIL_Y, 29, palette);

        // 2. Construct the three underground floors with variant-distinct layouts & puzzle orientations
        buildFloorB1(canvas, v, palette, decor);
        buildFloorB2(canvas, v, palette, decor);
        buildFloorB3(canvas, theme, v, palette, decor);

        // 3. Sealed 10-block unbreakable inter-floor spiral stairwells with key-locked dungeon_iron_doors
        if (v == 2) {
            // B1 -> B2 at SW (7, 26): upper locked door NORTH at (8, 23, 24); lower exit WEST into x = 2..4
            placeInterFloorSpiralStairwell(canvas, 7, 26, B2_FLOOR_Y, B1_FLOOR_Y, B1_CEIL_Y,
                    Direction.NORTH, Direction.WEST, palette);
        } else {
            // B1 -> B2 at SE (26, 26): upper locked door NORTH at (27, 23, 24); lower exit WEST into x = 21..23
            placeInterFloorSpiralStairwell(canvas, 26, 26, B2_FLOOR_Y, B1_FLOOR_Y, B1_CEIL_Y,
                    Direction.NORTH, Direction.WEST, palette);
        }

        if (v == 1) {
            // B2 -> B3 at NE (26, 4): upper locked door SOUTH at (26, 13, 6); lower exit WEST into x = 21..23
            placeInterFloorSpiralStairwell(canvas, 26, 4, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.SOUTH, Direction.WEST, palette);
        } else {
            // B2 -> B3 at NW (4, 4): upper locked door EAST at (6, 13, 4); lower exit SOUTH into z = 7..8
            placeInterFloorSpiralStairwell(canvas, 4, 4, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.EAST, Direction.SOUTH, palette);
        }

        // 4. Sealed 5x5 Overworld spiral entrance (x = 13..17, z = 1..5) opening South into B1 at z = 5
        OverworldPuzzleChambers.buildSealedSurfaceEntrance(canvas, B1_FLOOR_Y, ROOF_Y, surfaceRelY, palette, decor);
    }

    // =========================================================================
    // FLOOR B1 (y = 22..29): Echo Gallery & Crystal Cistern
    // =========================================================================

    private static void buildFloorB1(PuzzleChamberCanvas canvas, int v, Palette palette, BiomeDecor decor) {
        // --- 1. Entry Vestibule (z = 2..13) ---
        canvas.archRibX(2, 28, B1_CEIL_Y - 1, 7, palette);
        canvas.archRibX(2, 28, B1_CEIL_Y - 1, 11, palette);
        canvas.pillar(10, B1_STAND_Y, B1_CEIL_Y - 1, 9, palette);
        canvas.pillar(20, B1_STAND_Y, B1_CEIL_Y - 1, 9, palette);
        canvas.hangingLantern(15, B1_CEIL_Y, 1, 8, palette.lanternBlock());
        canvas.hangingLantern(6, B1_CEIL_Y, 1, 10, palette.lanternBlock());
        canvas.hangingLantern(24, B1_CEIL_Y, 1, 10, palette.lanternBlock());

        // Gossip Stone & Renewable B1 Bomb Flower Hearth (x = 23, z = 6; lava concealed North at z = 5)
        canvas.placeGossipStone(12, B1_STAND_Y, 7, OverworldPuzzleChambers.HINT_BOMB);
        canvas.placeBombFlowerPlinth(23, B1_FLOOR_Y, 6, Direction.NORTH, palette);
        canvas.standingLantern(21, B1_STAND_Y, 6, palette.lanternBlock());
        canvas.standingLantern(25, B1_STAND_Y, 6, palette.lanternBlock());
        canvas.placeJar(27, B1_STAND_Y, 3);
        canvas.placeJar(28, B1_STAND_Y, 4);

        // Only the genuine seal has as many lights as the entrance gate.
        canvas.buildUnbreakableDividerZ(2, B1_FLOOR_Y, 7, 9, B1_CEIL_Y, palette);
        canvas.buildUnbreakableDividerX(9, B1_FLOOR_Y, 2, B1_CEIL_Y, 7, palette);
        canvas.buildUnbreakableDividerZ(2, B1_FLOOR_Y, 6, 8, B1_CEIL_Y, palette);
        placeTwoWideBlastBayZ(canvas, 5, B1_FLOOR_Y, 6, palette);
        canvas.placePuzzleGate(5, 23, 7, 6, 25, 7, false);
        placeLightDots(canvas, 5, 7, v + 1, decor.poolLight());
        canvas.placeSealedGlass(9, 24, 3);
        canvas.placeSealedGlass(9, 25, 3);
        canvas.set(3, 23, 3, palette.unbreakableTrim());
        canvas.hangingLantern(3, B1_CEIL_Y, 1, 3, palette.lanternBlock());

        canvas.fillUnbreakable(2, 23, 14, 28, 28, 16, palette);
        int[] bays = {5, 15, 24};
        for (int i = 0; i < bays.length; i++) {
            int x = bays[i];
            placeTwoWideBlastBayZ(canvas, x, B1_FLOOR_Y, 14, palette);
            placeLightDots(canvas, x, 14, i + 1, decor.poolLight());
            canvas.fillAir(x, 23, 15, x + 1, 25, i == v ? 16 : 15);
            if (i != v) {
                canvas.placePuzzleController(x, 24, 16, List.of(LocalCondition.blockAir(x, 24, 14)),
                        List.of(LocalAction.triggerTrap(x, 24, 15, Direction.NORTH,
                                i == (v + 1) % 3 ? "ARROW_VOLLEY" : "CHU_AMBUSH")), false, true);
            }
        }

        // The entrance pool continues beneath the window. The water behind it
        // is five blocks deep, reaching the two dry balconies three blocks above the hall.
        boolean mirrored = v == 2;
        int stairX = mirrored ? 7 : 26;
        int screen = mirrored ? 20 : 10;
        int panel = mirrored ? 19 : 11;
        int crystal = mirrored ? 27 : 3;
        int exit = mirrored ? 11 : 19;
        canvas.buildUnbreakableDividerZ(2, 22, 21, 28, 29, palette);
        canvas.buildUnbreakableDividerX(mirrored ? 9 : 24, 22, 21, 29, 28, palette);
        canvas.buildUnbreakableDividerX(screen, 22, 22, 29, 28, palette);
        canvas.fillUnbreakable(mirrored ? 10 : 11, 23, 22, mirrored ? 19 : 23, 25, 28, palette);
        canvas.fill(14, 21, 22, 17, 25, 28, Blocks.WATER);
        canvas.fill(15, 21, 18, 16, 22, 21, Blocks.WATER);
        for (int z = 18; z <= 26; z++) {
            for (int x = 15; x <= 16; x++) canvas.set(x, 20, z, decor.poolLight());
        }
        for (int x = 14; x <= 17; x++) {
            for (int y = 23; y <= 26; y++) canvas.placeSealedGlass(x, y, 21);
        }

        // Swim up, take a bomb on the far bank and throw it across the water.
        // The cracked cover hides a high firing slit. The wall behind it stays intact.
        canvas.placeBombFlowerPlinth(mirrored ? 11 : 21, 25, 26, Direction.SOUTH, palette);
        canvas.fillAir(screen, 27, 25, screen, 27, 26);
        placeTwoWideBlastBayX(canvas, panel, 25, 25, palette);
        canvas.set(crystal, 26, 25, palette.unbreakableTrim());
        canvas.placeCrystalSwitch(crystal, 27, 25, false);
        canvas.set(crystal, 28, 25, decor.poolLight());
        canvas.set(panel, 28, 23, decor.poolLight());
        canvas.set(panel, 28, 28, decor.poolLight());
        canvas.placePuzzleGate(exit, 26, 21, exit + 1, 28, 21, false);
        canvas.placePuzzleGate(stairX, 23, 21, stairX + 1, 25, 21, false);
        canvas.placePuzzleController(13, 22, 21,
                List.of(LocalCondition.blockAir(bays[v], 24, 14),
                        LocalCondition.blockAir(panel, 27, 25), LocalCondition.crystal(crystal, 27, 25, true)),
                List.of(LocalAction.openGate(exit, 26, 21, exit + 1, 28, 21),
                        LocalAction.openGate(5, 23, 7, 6, 25, 7)), false, false);
        canvas.placePuzzleController(5, 22, 6,
                List.of(LocalCondition.blockAir(5, 24, 6), LocalCondition.gateOpen(5, 24, 7)),
                List.of(LocalAction.spawnKeyChest(3, 24, 3, Direction.EAST),
                        LocalAction.openGate(stairX, 23, 21, stairX + 1, 25, 21)), false, false);
    }

    private static void placeLightDots(PuzzleChamberCanvas canvas, int x, int z, int count, Block light) {
        int first = x - (count - 1);
        for (int i = 0; i < count; i++) {
            canvas.set(first + 2 * i, 27, z, light);
        }
    }


    private static void buildFloorB2(PuzzleChamberCanvas canvas, int v, Palette palette, BiomeDecor decor) {
        boolean eastDamTrue = (v == 1);

        // --- 1. Full-width Unbreakable North Gallery Divider (z = 9) & Central Cistern Shell ---
        canvas.buildUnbreakableDividerZ(1, B2_FLOOR_Y, 9, 29, B2_CEIL_Y, palette);
        canvas.buildUnbreakableDividerZ(9, B2_FLOOR_Y, 21, 21, B2_CEIL_Y, palette);
        canvas.buildUnbreakableDividerX(9, B2_FLOOR_Y, 9, B2_CEIL_Y, 21, palette);
        canvas.buildUnbreakableDividerX(21, B2_FLOOR_Y, 9, B2_CEIL_Y, 21, palette);

        // The central steps lead over the rim while the cistern is full.
        for (int step = 1; step <= 3; step++) {
            canvas.fillUnbreakable(14, 13, 25 - step, 16, 12 + step, 25 - step, palette);
        }
        canvas.fillAir(14, 16, 21, 16, 18, 21);
        // The two rows above the low sill are precisely the two layers that drain.
        canvas.placePuzzleGate(11, 14, 21, 12, 15, 21, false);
        canvas.stair(12, 13, 22, palette.stairBlock(), Direction.NORTH, Half.BOTTOM);

        // The north sill stands at the drained waterline. Recess the crack behind
        // the gate and leave a solid landing between the explosion and the stairs.
        canvas.fill(15, 13, 6, 16, 13, 9, palette.unbreakableWall());
        canvas.placePuzzleGate(15, 14, 9, 16, 15, 9, false);
        canvas.placeBlastWall(15, 14, 8, 16, 15, 8, palette);
        for (int x = 15; x <= 16; x++) {
            canvas.stair(x, 13, 5, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
        }

        // Panoramic SEALED_GLASS viewing windows on South & North cistern faces
        for (int y = 14; y <= 15; y++) {
            canvas.placeSealedGlass(18, y, 21);
            canvas.placeSealedGlass(19, y, 21);
            canvas.placeSealedGlass(11, y, 9);
            canvas.placeSealedGlass(12, y, 9);
            canvas.placeSealedGlass(18, y, 9);
            canvas.placeSealedGlass(19, y, 9);
        }

        // --- 2. Flooded Central Cistern (x = 10..20, z = 10..20, water y = 13..15) ---
        canvas.fill(10, B2_STAND_Y, 10, 20, B2_FLOOR_Y + 3, 20, Blocks.WATER);
        // Extend the sill into the pool after filling the bottom water layer.
        canvas.fill(15, B2_STAND_Y, 10, 16, B2_STAND_Y, 10, palette.unbreakableWall());
        // Glowing sunken aqueduct floor strips beneath SEALED_GLASS for dramatic underwater atmosphere
        for (int z = 11; z <= 19; z += 4) {
            canvas.set(12, B2_FLOOR_Y - 1, z, decor.poolLight());
            canvas.placeSealedGlass(12, B2_FLOOR_Y, z);
            canvas.set(18, B2_FLOOR_Y - 1, z, decor.poolLight());
            canvas.placeSealedGlass(18, B2_FLOOR_Y, z);
        }
        canvas.hangingLantern(12, B2_CEIL_Y, 1, 15, palette.lanternBlock());
        canvas.hangingLantern(18, B2_CEIL_Y, 1, 15, palette.lanternBlock());

        // Stepped Dry Central Island rising above water (y = 13..15) with Elevated Bomb Flower Plinth
        // Solid unbreakable steps (zero waterlogging!) climbing South from z = 13 -> 14 -> 15..17
        canvas.fillUnbreakable(14, B2_STAND_Y, 13, 16, B2_STAND_Y, 13, palette);
        canvas.fillUnbreakable(14, B2_STAND_Y, 14, 16, B2_STAND_Y + 1, 14, palette);
        canvas.fillUnbreakable(14, B2_STAND_Y, 15, 16, B2_STAND_Y + 2, 17, palette);
        // Sink the lava pocket into the island so its north casing is a step, not an overhang.
        canvas.placeBombFlowerPlinth(15, B2_FLOOR_Y + 2, 16, Direction.NORTH, palette);

        // The low shot travels against the current, away from the key chamber.
        int damX = eastDamTrue ? 24 : 5;
        int decoyX = eastDamTrue ? 5 : 24;
        int slit = eastDamTrue ? 21 : 9;
        int vault = 30 - slit;
        int crystalX = eastDamTrue ? 28 : 2;
        int outward = eastDamTrue ? -1 : 1;
        int keyX = vault + 7 * outward;
        int bonusX = eastDamTrue ? 3 : 27;
        int drainX = eastDamTrue ? 19 : 11;
        for (int x : new int[]{2, 22}) {
            canvas.buildUnbreakableDividerZ(x, 12, 14, x + 6, 19, palette);
            canvas.buildUnbreakableDividerZ(x, 12, 12, x + 6, 19, palette);
        }
        placeTwoWideBlastBayZ(canvas, damX, 12, 14, palette);
        placeTwoWideBlastBayZ(canvas, decoyX, 12, 14, palette);

        // Swim to the island. An upper shot over the future key room exposes
        // both spillways. The lamp strip below the glass marks the wet one.
        int highCrystal = eastDamTrue ? 2 : 28;
        int bank = eastDamTrue ? 13 : 17;
        canvas.fillUnbreakable(bank, 13, 16, bank, 15, 17, palette);
        canvas.set(bank, 15, 17, decor.poolLight());
        canvas.fillUnbreakable(Math.min(vault, highCrystal), 16, 16,
                Math.max(vault, highCrystal), 18, 18, palette);
        canvas.fillAir(Math.min(vault, highCrystal), 17, 17, Math.max(vault, highCrystal), 17, 17);
        canvas.placeCrystalSwitch(highCrystal, 17, 17, false);
        canvas.set(highCrystal, 18, 17, decor.poolLight());
        canvas.set(vault, 18, 17, decor.poolLight());
        for (int x : new int[]{5, 24}) canvas.placePuzzleGate(x, 13, 15, x + 1, 15, 15, false);
        canvas.placePuzzleController(15, 12, 17,
                List.of(LocalCondition.waterPresent(12, 14, 15), LocalCondition.crystal(highCrystal, 17, 17, true)),
                List.of(LocalAction.openGate(5, 13, 15, 6, 15, 15),
                        LocalAction.openGate(24, 13, 15, 25, 15, 15)), false, true);

        // Only the true dam has a water-filled inspection window and a lit channel.
        for (int z = 15; z <= 20; z++) {
            canvas.set(damX, 11, z, decor.poolLight());
            canvas.placeSealedGlass(damX, 12, z);
            canvas.placeSealedGlass(slit, 14, z);
        }
        buildBombConduit(canvas, crystalX, slit, outward, palette, decor);
        canvas.placeSealedGlass(damX, 14, 12);
        // The side passage looks through glass at the second crystal in the submerged conduit.
        canvas.placeSealedGlass(crystalX, 14, 12);
        canvas.set(crystalX, 13, 13, palette.unbreakableFloor());
        canvas.set(crystalX, 15, 13, decor.poolLight());
        canvas.fill(crystalX, 16, 13, crystalX, 18, 13, palette.unbreakableTrim());
        // Keep three blocks of clearance across both lanes, including above the two stair rows.
        int foot = vault + 3 * outward;
        canvas.fillUnbreakable(Math.min(vault, keyX), 13, 10, Math.max(vault, keyX), 18, 11, palette);
        canvas.fillAir(Math.min(vault, foot), 16, 10, Math.max(vault, foot), 18, 11);
        canvas.placePuzzleGate(vault, 16, 10, vault, 18, 11, false);
        Direction up = outward > 0 ? Direction.EAST : Direction.WEST;
        for (int i = 0; i < 2; i++) {
            int step = foot + (i + 1) * outward;
            int y = 16 + i;
            canvas.fillAir(step, y + 1, 10, step, y + 3, 11);
            for (int z = 10; z <= 11; z++) {
                canvas.stair(step, y, z, palette.stairBlock(), up, Half.BOTTOM);
            }
        }
        int front = keyX - outward;
        canvas.fillAir(Math.min(front, keyX), 18, 10, Math.max(front, keyX), 20, 11);
        canvas.set(keyX, 18, 10, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.CrystalSwitch.RAISED, true));
        canvas.set(front, 21, 11, decor.poolLight());
        canvas.placePuzzleController(decoyX, 14, 12,
                List.of(LocalCondition.blockAir(decoyX, 14, 14)),
                List.of(LocalAction.triggerTrap(decoyX, 14, 13, Direction.SOUTH, "ARROW_VOLLEY")), false, true);
        // Spawn the blue switch after the explosion. The breach itself must never drain the pool.
        canvas.placePuzzleController(crystalX, 12, 13,
                List.of(LocalCondition.gateOpen(damX, 14, 15), LocalCondition.blockAir(damX, 14, 14)),
                List.of(LocalAction.placeBlock(crystalX, 14, 13, ZSSRegistries.CRYSTAL_SWITCH.getId().toString(),
                        Direction.UP)), false, true);
        canvas.placePuzzleController(drainX, 12, 14,
                List.of(LocalCondition.linkedCrystal(crystalX, 14, 13),
                        LocalCondition.linkedCrystal(keyX, 18, 10),
                        LocalCondition.linkedCrystal(bonusX + outward, 13, 3)),
                List.of(LocalAction.drainWater(10, 14, 10, 20, 15, 20),
                        LocalAction.openGate(11, 14, 21, 12, 15, 21),
                        LocalAction.clearVolume(slit, 14, 11, slit, 14, 11),
                        // Refill the entire opening, including the plug once it has been blasted away.
                        LocalAction.drainWater(crystalX + outward, 14, 11, slit, 14, 11)), true, false);

        // The key room stays open after the first blast reaches the crystal.
        canvas.placePuzzleController(17, 12, 9,
                List.of(LocalCondition.gateOpen(11, 14, 21),
                        LocalCondition.crystal(crystalX, 14, 11, true)),
                List.of(LocalAction.openGate(vault, 16, 10, vault, 18, 11),
                        LocalAction.openGate(15, 14, 9, 16, 15, 9),
                        LocalAction.revealInvisibleChest(bonusX, 14, 5),
                        LocalAction.spawnKeyChest(keyX, 18, 11, eastDamTrue ? Direction.EAST : Direction.WEST)),
                false, false);

        // Only after that unlock can lowering the water reopen the iron-door passage.
        canvas.placePuzzleController(15, 12, 9,
                List.of(LocalCondition.gateOpen(vault, 16, 10),
                        LocalCondition.crystal(keyX, 18, 10, false)),
                List.of(LocalAction.closeGate(15, 14, 9, 16, 15, 9)), true, true);

        // --- 4. South Arrival Hall (z = 22..28) & Dry Renewable Bomb Flower ---
        canvas.archRibX(2, 23, B2_CEIL_Y - 1, 23, palette);
        canvas.hangingLantern(13, B2_CEIL_Y, 1, 23, palette.lanternBlock());
        canvas.hangingLantern(v == 2 ? 3 : 8, B2_CEIL_Y, 1, 24, palette.lanternBlock());
        canvas.hangingLantern(21, B2_CEIL_Y, 1, 25, palette.lanternBlock());

        int b2FlowerX = (v == 2) ? 18 : 15;
        canvas.placeBombFlowerPlinth(b2FlowerX, B2_FLOOR_Y, 26, Direction.SOUTH, palette);
        canvas.standingLantern(b2FlowerX - 2, B2_STAND_Y, 26, palette.lanternBlock());
        canvas.standingLantern(b2FlowerX + 2, B2_STAND_Y, 26, palette.lanternBlock());
        canvas.placeJar(10, B2_STAND_Y, 27);
        canvas.placeJar(11, B2_STAND_Y, 27);

        // The stair gallery is behind the north outlet.
        canvas.archRibX(7, 23, B2_CEIL_Y - 1, 6, palette);
        canvas.hangingLantern(15, B2_CEIL_Y, 1, 5, palette.lanternBlock());
        canvas.hangingLantern(10, B2_CEIL_Y, 1, 4, palette.lanternBlock());
        canvas.hangingLantern(20, B2_CEIL_Y, 1, 4, palette.lanternBlock());
        canvas.placeJar(12, B2_STAND_Y, 3);
        canvas.placeJar(18, B2_STAND_Y, 3);
        buildB2BonusVault(canvas, crystalX, bonusX, outward, palette, decor);
    }

    private static void buildB2BonusVault(PuzzleChamberCanvas canvas, int crystalX, int chestX, int outward,
                                           Palette palette, BiomeDecor decor) {
        // Mirror the vault across the gallery from the locked stairs. Only the center of the arch can break.
        int wall = chestX - 3 * outward;
        int gate = wall - outward;
        canvas.fillUnbreakable(Math.min(gate, wall), 13, 2, Math.max(gate, wall), 18, 8, palette);
        canvas.fill(gate, 13, 3, gate, 16, 7, palette.unbreakableTrim());
        canvas.placeBlastWall(wall, 13, 4, wall, 15, 6, palette);
        canvas.placePuzzleGate(gate, 13, 4, gate, 15, 6, true);
        canvas.set(wall, 16, 5, Blocks.BLUE_CONCRETE);
        canvas.placeSealedGlass(gate, 16, 5);
        canvas.placePuzzleController(gate, 12, 5,
                List.of(LocalCondition.crystal(crystalX, 14, 13, true)),
                List.of(LocalAction.closeGate(gate, 13, 4, gate, 15, 6)), true, false);

        // A blast-resistant chest, unlocked by the underwater shot, survives a bomb against the wall.
        canvas.set(chestX, 13, 5, palette.unbreakableWall());
        canvas.placeInvisibleChest(chestX, 14, 5, outward > 0 ? Direction.WEST : Direction.EAST,
                DungeonLootTables.PUZZLE_BONUS_CACHE);
        canvas.placeCrystalSwitch(chestX + outward, 13, 3, false);
        canvas.set(chestX, 18, 5, decor.poolLight());
    }

    private static void buildBombConduit(PuzzleChamberCanvas canvas, int crystal, int slit, int outward,
                                         Palette palette, BiomeDecor decor) {
        // Keep the original pool wall until the water is first lowered.
        int end = slit - outward;
        canvas.fillUnbreakable(Math.min(crystal, end), 13, 10, Math.max(crystal, end), 15, 12, palette);
        canvas.set(crystal, 14, 11, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.CrystalSwitch.BOMB_ONLY, true));
        canvas.set(crystal, 15, 11, decor.poolLight());
        canvas.set(crystal + outward, 14, 11, ZSSRegistries.SECRET_STONE_MOSSY_COBBLESTONE.get());
        int start = crystal + 2 * outward;
        canvas.fill(Math.min(start, end), 14, 11, Math.max(start, end), 14, 11, Blocks.WATER);
        canvas.set(end - outward, 15, 11, decor.poolLight());
    }

    // =========================================================================
    // FLOOR B3 (y = 2..9): Twin Blast Sanctum & Grand Demolition Treasury
    // =========================================================================

    private static void buildFloorB3(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int v,
                                     Palette palette, BiomeDecor decor) {
        // --- 1. Central Crucible Sanctum (x = 8..22, z = 2..20) ---
        canvas.archRibX(8, 22, B3_CEIL_Y - 1, 8, palette);
        canvas.archRibX(8, 22, B3_CEIL_Y - 1, 14, palette);
        canvas.archRibX(8, 22, B3_CEIL_Y - 1, 19, palette);
        canvas.hangingLantern(15, B3_CEIL_Y, 1, 10, palette.lanternBlock());
        canvas.hangingLantern(15, B3_CEIL_Y, 1, 16, palette.lanternBlock());
        canvas.hangingLantern(11, B3_CEIL_Y, 1, 19, palette.lanternBlock());
        canvas.hangingLantern(19, B3_CEIL_Y, 1, 19, palette.lanternBlock());

        // Central B3 Bomb Flower Hearth at (15, 2, 7) -> flower at (15, 4, 7), lava North at (15, 3, 6)
        canvas.placeBombFlowerPlinth(15, B3_FLOOR_Y, 7, Direction.NORTH, palette);
        canvas.standingLantern(13, B3_STAND_Y, 7, palette.lanternBlock());
        canvas.standingLantern(17, B3_STAND_Y, 7, palette.lanternBlock());
        canvas.placeJar(11, B3_STAND_Y, 2);
        canvas.placeJar(19, B3_STAND_Y, 2);

        canvas.placeBombFlowerPlinth(10, 2, 8, Direction.NORTH, palette);
        canvas.placeBombFlowerPlinth(20, 2, 8, Direction.NORTH, palette);
        int westZ = v == 0 ? 11 : 10;
        int eastZ = v == 1 ? 10 : 11;
        canvas.buildUnbreakableDividerZ(8, 2, 16, 22, 9, palette);
        canvas.placePuzzleGate(14, 3, 16, 16, 5, 16, true);
        buildB3Wing(canvas, true, westZ, eastZ, palette, decor);
        buildB3Wing(canvas, false, westZ, eastZ, palette, decor);

        // The center closes on double gold. Both broken galleries remain passable
        // in either direction, including when another player changes the colors.
        canvas.placePuzzleController(15, 2, 16, colors(westZ, eastZ, true, true),
                List.of(LocalAction.closeGate(14, 3, 16, 16, 5, 16)), true, false);
        for (int x : new int[]{11, 12, 18, 19}) {
            canvas.placeSealedGlass(x, 4, 16);
            canvas.placeSealedGlass(x, 5, 16);
        }
        canvas.buildUnbreakableDividerX(8, 2, 21, 9, 29, palette);
        canvas.buildUnbreakableDividerX(22, 2, 21, 9, 29, palette);
        canvas.buildUnbreakableDividerZ(8, 2, 22, 22, 9, palette);
        for (int x : new int[]{11, 12, 18, 19}) {
            canvas.placeSealedGlass(x, 4, 22);
            canvas.placeSealedGlass(x, 5, 22);
        }
        canvas.fillUnbreakable(14, 3, 20, 17, 8, 21, palette);
        canvas.placePuzzleGate(15, 3, 20, 16, 5, 20, false);
        placeTwoWideBlastBayZ(canvas, 15, 2, 21, palette);
        canvas.placePuzzleGate(15, 3, 22, 16, 5, 22, false);
        colorInlay(canvas, 15, 20, true, true);
        colorInlay(canvas, 15, 22, false, false);
        canvas.placePuzzleController(15, 2, 18, List.of(
                        LocalCondition.blockAir(7, 4, 14), LocalCondition.blockAir(23, 4, 14),
                        LocalCondition.crystal(3, 4, westZ, true), LocalCondition.crystal(27, 4, eastZ, true)),
                List.of(LocalAction.openGate(15, 3, 20, 16, 5, 20)), true, false);
        // Once a charge reaches the central plug its cover is gone for good.
        // The exit uses the original blue/blue combination and stays unlocked.
        canvas.placePuzzleController(15, 2, 20, List.of(LocalCondition.blockAir(15, 4, 21)),
                List.of(LocalAction.clearVolume(15, 3, 20, 16, 5, 20),
                        LocalAction.clearVolume(15, 6, 19, 16, 6, 20)), false, true);
        canvas.placePuzzleController(15, 2, 22, List.of(
                        LocalCondition.blockAir(7, 4, 14), LocalCondition.blockAir(23, 4, 14),
                        LocalCondition.blockAir(15, 4, 21), LocalCondition.crystal(3, 4, westZ, false),
                        LocalCondition.crystal(27, 4, eastZ, false)),
                List.of(LocalAction.openGate(15, 3, 22, 16, 5, 22)), false, false);

        // Grand Treasury Interior (x = 9..21, z = 23..28, clear of bastion x = 14..16, z = 23)
        canvas.pillar(9, B3_STAND_Y, B3_CEIL_Y - 1, 24, palette);
        canvas.pillar(21, B3_STAND_Y, B3_CEIL_Y - 1, 24, palette);
        canvas.pillar(9, B3_STAND_Y, B3_CEIL_Y - 1, 28, palette);
        canvas.pillar(21, B3_STAND_Y, B3_CEIL_Y - 1, 28, palette);
        canvas.archRibX(9, 21, B3_CEIL_Y - 1, 25, palette);
        canvas.hangingLantern(15, B3_CEIL_Y, 1, 25, palette.lanternBlock());
        canvas.hangingLantern(11, B3_CEIL_Y, 1, 26, palette.lanternBlock());
        canvas.hangingLantern(19, B3_CEIL_Y, 1, 26, palette.lanternBlock());

        // Ceremonial Golden Dais & Grand BOMB_CHAMBER Reward Chest at (15, 4, 26)
        canvas.fill(14, B3_STAND_Y, 26, 16, B3_STAND_Y, 27, palette.unbreakableTrim());
        canvas.set(15, B3_STAND_Y, 26, Blocks.GOLD_BLOCK);
        for (int x = 14; x <= 16; x++) {
            canvas.stair(x, B3_STAND_Y, 25, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
        }
        canvas.placeChest(15, B3_STAND_Y + 1, 26, Direction.NORTH, theme.lootTable());
        canvas.set(13, B3_STAND_Y, 26, palette.unbreakableTrim());
        canvas.set(17, B3_STAND_Y, 26, palette.unbreakableTrim());
        canvas.standingLantern(13, B3_STAND_Y + 1, 26, palette.lanternBlock());
        canvas.standingLantern(17, B3_STAND_Y + 1, 26, palette.lanternBlock());
        canvas.set(13, B3_STAND_Y, 27, palette.unbreakableTrim());
        canvas.set(17, B3_STAND_Y, 27, palette.unbreakableTrim());
        canvas.placeCandleCluster(13, B3_STAND_Y + 1, 27, Blocks.WHITE_CANDLE, 3, true);
        canvas.placeCandleCluster(17, B3_STAND_Y + 1, 27, Blocks.WHITE_CANDLE, 3, true);
        canvas.set(15, B3_STAND_Y, 28, decor.accentBlock());
        canvas.set(15, B3_STAND_Y + 1, 28, decor.poolLight());
        canvas.placeJar(10, B3_STAND_Y, 28);
        canvas.placeJar(20, B3_STAND_Y, 28);

        // --- 4. Hidden Perimeter Bonus Vault (>= 8.6 blocks from every other B3 blast seal!) ---
        buildB3BonusVaultAndSolidCorners(canvas, v, palette, decor);
    }

    private static List<LocalCondition> colors(int westZ, int eastZ, boolean west, boolean east) {
        return List.of(LocalCondition.crystal(3, 4, westZ, west), LocalCondition.crystal(27, 4, eastZ, east));
    }

    // Always read the tiles along the same axis as the crystals, even after structure rotation.
    private static void colorInlay(PuzzleChamberCanvas canvas, int x, int z, boolean west, boolean east) {
        for (int i = 0; i < 2; i++) {
            canvas.set(x + i, 6, z, (i == 0 ? west : east) ? Blocks.YELLOW_CONCRETE : Blocks.BLUE_CONCRETE);
            canvas.placeSealedGlass(x + i, 6, z - 1);
        }
    }

    private static void buildB3Wing(PuzzleChamberCanvas canvas, boolean west, int westZ, int eastZ,
                                    Palette palette, BiomeDecor decor) {
        int wall = west ? 7 : 23;
        int shutter = west ? 8 : 22;
        int x = west ? 3 : 27;
        int z = west ? westZ : eastZ;
        int min = west ? 2 : 23;
        int max = west ? 7 : 28;
        canvas.buildUnbreakableDividerX(wall, 2, 9, 9, 21, palette);
        canvas.buildUnbreakableDividerZ(min, 2, 9, max, 9, palette);
        canvas.buildUnbreakableDividerZ(min, 2, 12, max, 9, palette);
        canvas.buildUnbreakableDividerZ(min, 2, 21, max, 9, palette);
        // Both switches can always be hit from the entrance hall.
        canvas.air(wall, 4, z);
        canvas.placeSealedGlass(wall, 5, z);
        canvas.set(x, 3, z, palette.unbreakableTrim());
        canvas.placeCrystalSwitch(x, 4, z, false);
        canvas.set(x, 5, z, decor.poolLight());
        canvas.set(west ? 11 : 19, 2, z, decor.poolLight());

        placeTwoWideBlastBayX(canvas, wall, 2, 14, palette);
        canvas.fillUnbreakable(shutter, 3, 13, shutter, 8, 15, palette);
        canvas.placePuzzleGate(shutter, 3, 14, shutter, 5, 15, false);
        canvas.placePuzzleGate(wall, 3, 18, wall, 5, 19, false);
        colorInlay(canvas, west ? 8 : 21, 13, west, !west);
        canvas.placePuzzleController(shutter, 2, 14, colors(westZ, eastZ, west, !west),
                List.of(LocalAction.openGate(shutter, 3, 14, shutter, 5, 15)), true, false);
        // A breached wall removes its own shutter and opens the return arch.
        // No moving gate can subsequently trap a player in this passage.
        canvas.placePuzzleController(wall, 2, 17, List.of(LocalCondition.blockAir(wall, 4, 14)),
                List.of(LocalAction.clearVolume(shutter, 3, 14, shutter, 5, 15),
                        LocalAction.openGate(wall, 3, 18, wall, 5, 19)), false, false);
        canvas.hangingLantern(x, 9, 1, 17, palette.lanternBlock());
        canvas.set(wall, 6, 18, decor.poolLight());
        canvas.placeJar(x, 3, 20);
    }

    /**
     * Builds the variant-distinct hidden Bonus Cache crypt behind a concealed cracked wall ({@code >= 8.6}
     * blocks from every other B3 blast bay) and solidifies all unused B3 corners in unbreakable masonry.
     */
    private static void buildB3BonusVaultAndSolidCorners(PuzzleChamberCanvas canvas, int v,
                                                         Palette palette, BiomeDecor decor) {
        if (v == 0) {
            // v0: NW is B2->B3 stairwell; NE (x = 24..28, z = 2..8) is Hidden Bonus Vault (seal at x = 23, z = 4..5)
            canvas.buildUnbreakableDividerX(23, B3_FLOOR_Y, 1, B3_CEIL_Y, 9, palette);
            canvas.buildUnbreakableDividerZ(23, B3_FLOOR_Y, 9, 29, B3_CEIL_Y, palette);
            placeTwoWideBlastBayX(canvas, 23, B3_FLOOR_Y, 4, palette);
            // Subtle architectural tell on Hall side (x = 22, backed 100% by unbreakable x = 23):
            canvas.set(22, B3_FLOOR_Y + 4, 4, palette.wallCracked());
            canvas.placeJar(22, B3_STAND_Y, 6);
            canvas.set(22, B3_STAND_Y, 3, palette.unbreakableTrim());
            canvas.placeCandleCluster(22, B3_STAND_Y + 1, 3, Blocks.WHITE_CANDLE, 1, false);

            // NE Bonus Vault interior holding V0_B3_BONUS_CHEST = (26, 3, 5)
            canvas.placeChest(26, B3_STAND_Y, 5, Direction.WEST, DungeonLootTables.PUZZLE_BONUS_CACHE);
            canvas.hangingLantern(26, B3_CEIL_Y, 1, 5, palette.lanternBlock());
            canvas.standingLantern(26, B3_STAND_Y, 3, palette.lanternBlock());
            canvas.standingLantern(26, B3_STAND_Y, 7, palette.lanternBlock());
            canvas.placeJar(28, B3_STAND_Y, 3);
            canvas.placeJar(28, B3_STAND_Y, 7);

            // Solidify unused SW & SE corners completely
            canvas.fillUnbreakable(2, B3_STAND_Y, 22, 7, B3_CEIL_Y - 1, 28, palette);
            canvas.fillUnbreakable(23, B3_STAND_Y, 22, 28, B3_CEIL_Y - 1, 28, palette);
        } else if (v == 1) {
            // v1: NE is B2->B3 stairwell; SW (x = 2..7, z = 23..28) is Hidden Bonus Vault behind Treasury West wall (x = 8, z = 26..27)
            canvas.fillUnbreakable(2, B3_STAND_Y, 2, 6, B3_CEIL_Y - 1, 8, palette);
            canvas.buildUnbreakableDividerZ(1, B3_FLOOR_Y, 22, 8, B3_CEIL_Y, palette);
            placeTwoWideBlastBayX(canvas, 8, B3_FLOOR_Y, 26, palette);
            canvas.set(9, B3_FLOOR_Y + 4, 26, palette.wallCracked());
            canvas.placeJar(9, B3_STAND_Y, 25);

            canvas.placeChest(4, B3_STAND_Y, 26, Direction.EAST, DungeonLootTables.PUZZLE_BONUS_CACHE);
            canvas.hangingLantern(5, B3_CEIL_Y, 1, 26, palette.lanternBlock());
            canvas.standingLantern(4, B3_STAND_Y, 24, palette.lanternBlock());
            canvas.standingLantern(4, B3_STAND_Y, 28, palette.lanternBlock());
            canvas.placeJar(2, B3_STAND_Y, 24);
            canvas.placeJar(2, B3_STAND_Y, 28);

            // Solidify unused SE corner
            canvas.fillUnbreakable(23, B3_STAND_Y, 22, 28, B3_CEIL_Y - 1, 28, palette);
        } else {
            // v2: NW is B2->B3 stairwell; SE (x = 23..28, z = 23..28) is Hidden Bonus Vault behind Treasury East wall (x = 22, z = 26..27)
            canvas.fillUnbreakable(24, B3_STAND_Y, 2, 28, B3_CEIL_Y - 1, 8, palette);
            canvas.buildUnbreakableDividerZ(22, B3_FLOOR_Y, 22, 29, B3_CEIL_Y, palette);
            placeTwoWideBlastBayX(canvas, 22, B3_FLOOR_Y, 26, palette);
            canvas.set(21, B3_FLOOR_Y + 4, 26, palette.wallCracked());
            canvas.placeJar(21, B3_STAND_Y, 25);

            canvas.placeChest(26, B3_STAND_Y, 26, Direction.WEST, DungeonLootTables.PUZZLE_BONUS_CACHE);
            canvas.hangingLantern(25, B3_CEIL_Y, 1, 26, palette.lanternBlock());
            canvas.standingLantern(26, B3_STAND_Y, 24, palette.lanternBlock());
            canvas.standingLantern(26, B3_STAND_Y, 28, palette.lanternBlock());
            canvas.placeJar(28, B3_STAND_Y, 24);
            canvas.placeJar(28, B3_STAND_Y, 28);

            // Solidify unused SW corner
            canvas.fillUnbreakable(2, B3_STAND_Y, 22, 7, B3_CEIL_Y - 1, 28, palette);
        }
        // Subtle biome foliage touch tucked neatly against North wall (clear of both NW and NE stairwell exits)
        canvas.set(9, B3_STAND_Y, 2, decor.foliageBlock());
        canvas.set(21, B3_STAND_Y, 2, decor.foliageBlock());
    }

    // =========================================================================
    // 10-BLOCK UNBREAKABLE SPIRAL STAIRWELL & FRAMED BLAST BAY HELPERS
    // =========================================================================

    /**
     * Builds a 5x5 100% unbreakable spiral stairwell spanning two dungeon floors separated by 10 blocks
     * ({@code topFloorY == bottomFloorY + 10}), with flush zero-jump upper landings, {@code >= 4} blocks
     * of vertical headroom everywhere inside the shaft, an unbreakable redstone-immune {@code dungeon_iron_door}
     * mounted tightly in the upper tower wall, and an unobstructed bottom archway on {@code bottomFloorY}.
     */
    private static void placeInterFloorSpiralStairwell(PuzzleChamberCanvas canvas, int cx, int cz,
                                                       int bottomFloorY, int topFloorY, int topCeilY,
                                                       Direction topExitDir, Direction bottomExitDir,
                                                       Palette palette) {
        // 1. Core clockwise unbreakable spiral from bottomFloorY to topFloorY (delta = 10 -> top step at (+1, -1))
        canvas.buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, palette);

        // 2. Extend the 5x5 unbreakable stairwell tower & central column up to topCeilY
        for (int y = topFloorY + 1; y <= topCeilY; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (outer) {
                        boolean band = y == topFloorY + 1 || y == topCeilY;
                        canvas.set(cx + dx, y, cz + dz, band ? palette.unbreakableTrim() : palette.unbreakableWall());
                    } else if (dx == 0 && dz == 0) {
                        canvas.set(cx, y, cz, palette.unbreakableTrim());
                    } else if (y == topCeilY) {
                        canvas.set(cx + dx, y, cz + dz, palette.unbreakableWall());
                    } else {
                        canvas.air(cx + dx, y, cz + dz);
                    }
                }
            }
        }

        // 3. Flush upper landings at topFloorY & tightly framed Small-Key dungeon_iron_door
        if (topExitDir == Direction.NORTH) {
            // Top step (+1, -1) is already flush at topFloorY (7 blocks headroom below); door at (cx + 1, topFloorY + 1, cz - 2)
            canvas.placeDungeonIronDoor(cx + 1, topFloorY + 1, cz - 2, Direction.NORTH, palette);
        } else if (topExitDir == Direction.EAST) {
            // Landing (+1, 0) has 6 blocks headroom below; door at (cx + 2, topFloorY + 1, cz)
            canvas.set(cx + 1, topFloorY, cz, palette.unbreakableTrim());
            canvas.placeDungeonIronDoor(cx + 2, topFloorY + 1, cz, Direction.EAST, palette);
        } else if (topExitDir == Direction.SOUTH) {
            // Landings (+1, 0), (+1, +1), (0, +1) have 6, 5, 4 blocks headroom below; door at (cx, topFloorY + 1, cz + 2)
            canvas.set(cx + 1, topFloorY, cz, palette.unbreakableTrim());
            canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableTrim());
            canvas.set(cx, topFloorY, cz + 1, palette.unbreakableTrim());
            canvas.placeDungeonIronDoor(cx, topFloorY + 1, cz + 2, Direction.SOUTH, palette);
        } else {
            throw new IllegalArgumentException("Unsupported topExitDir for 10-block spiral: " + topExitDir);
        }

        // Warm interior stairwell torches on the upper central column
        Block torchBlock = palette.lanternBlock() == Blocks.SOUL_LANTERN
                ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH;
        canvas.wallTorch(cx, topFloorY + 3, cz + 1, torchBlock, Direction.SOUTH);
        canvas.wallTorch(cx - 1, topFloorY + 3, cz, torchBlock, Direction.WEST);

        // 4. Unobstructed bottom exit archway on bottomFloorY (WEST: 5..7 headroom; SOUTH: 3..5 headroom)
        if (bottomExitDir == Direction.WEST) {
            canvas.carveArchwayX(cx - 2, bottomFloorY, cz, 1, 4, palette);
        } else if (bottomExitDir == Direction.SOUTH) {
            canvas.carveArchwayZ(cx, bottomFloorY, cz + 2, 1, 3, palette);
        } else {
            throw new IllegalArgumentException("Unsupported bottomExitDir for 10-block spiral: " + bottomExitDir);
        }
    }

    /** Places a 2-wide x 3-tall blastable {@code SecretStone} doorway along constant Z, framed in unbreakable trim. */
    private static void placeTwoWideBlastBayZ(PuzzleChamberCanvas canvas, int x0, int floorY, int z, Palette palette) {
        canvas.fill(x0 - 1, floorY, z, x0 + 2, floorY + 4, z, palette.unbreakableTrim());
        canvas.placeBlastWall(x0, floorY + 1, z, x0 + 1, floorY + 3, z, palette);
    }

    /** Places a 2-wide x 3-tall blastable {@code SecretStone} doorway along constant X, framed in unbreakable trim. */
    private static void placeTwoWideBlastBayX(PuzzleChamberCanvas canvas, int x, int floorY, int z0, Palette palette) {
        canvas.fill(x, floorY, z0 - 1, x, floorY + 4, z0 + 2, palette.unbreakableTrim());
        canvas.placeBlastWall(x, floorY + 1, z0, x, floorY + 3, z0 + 1, palette);
    }

}
