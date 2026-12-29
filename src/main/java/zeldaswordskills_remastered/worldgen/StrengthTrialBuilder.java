package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.ArrayList;
import java.util.List;

/**
 * Two mirrored forges. Match peg heights, open a firing slit with a weight,
 * then dismantle the bridge to reach the other side of the forge.
 */
public final class StrengthTrialBuilder {
    // -------------------------------------------------------------------------
    // Vertical floor bands across the 31x31x31 volume (y = 0..30, delta = 10)
    // -------------------------------------------------------------------------
    public static final int B3_FLOOR_Y = 2;
    public static final int B3_STAND_Y = 3;
    public static final int B3_CEIL_Y = 9;

    public static final int B2_FLOOR_Y = 12;
    public static final int B2_STAND_Y = 13;
    public static final int B2_CEIL_Y = 19;

    public static final int B1_FLOOR_Y = 22;
    public static final int B1_STAND_Y = 23;
    public static final int B1_CEIL_Y = 29;
    public static final int ROOF_Y = 30;

    // -------------------------------------------------------------------------
    // Variant 0 ("Sanctum of the Resonant Anvil") Public Anchor Constants
    // -------------------------------------------------------------------------
    public static final List<BlockPos> V0_B1_PEGS = List.of(
            new BlockPos(5, B1_STAND_Y, 16),
            new BlockPos(7, B1_STAND_Y, 16),
            new BlockPos(9, B1_STAND_Y, 16),
            new BlockPos(11, B1_STAND_Y, 16)
    );
    public static final int[] V0_B1_PEG_TARGETS = {2, 0, 3, 1};
    public static final BlockPos V0_B1_LIGHT_BLOCK = new BlockPos(23, B1_STAND_Y, 11);
    public static final BlockPos V0_B1_SOCKET = new BlockPos(21, B1_STAND_Y, 16);
    public static final BlockPos B1_DESCENT_GATE = new BlockPos(15, B1_STAND_Y, 21);

    public static final BlockPos V0_B2_CRYSTAL = new BlockPos(27, B2_STAND_Y + 1, 12);
    public static final BlockPos V0_B2_ALCOVE_CTRL = new BlockPos(21, B2_FLOOR_Y, 13);
    public static final BlockPos V0_B2_ALCOVE_GATE = new BlockPos(21, B2_STAND_Y, 14);
    public static final BlockPos V0_B2_SOCKET_WEST = new BlockPos(12, B2_STAND_Y, 13);
    public static final BlockPos V0_B2_SOCKET_EAST = new BlockPos(24, B2_STAND_Y, 17);
    public static final BlockPos V0_B2_KEY_CTRL = new BlockPos(15, B2_FLOOR_Y, 13);
    public static final BlockPos V0_B2_KEY_CHEST = new BlockPos(11, B2_STAND_Y, 27);
    public static final BlockPos V0_B2_SHATTER_PEG = new BlockPos(10, B2_STAND_Y, 11);
    public static final BlockPos V0_B2_BONUS_CTRL = new BlockPos(9, B2_FLOOR_Y, 13);
    public static final BlockPos V0_B2_BONUS_GATE = new BlockPos(9, B2_STAND_Y, 14);
    public static final BlockPos V0_B2_BONUS_CHEST = new BlockPos(4, B2_STAND_Y, 15);
    public static final BlockPos V0_B2_DOOR = new BlockPos(15, B2_STAND_Y, 9);

    public static final BlockPos V0_B3_VAULT_DOOR = new BlockPos(7, 3, 24);
    public static final BlockPos V1_B3_VAULT_DOOR = new BlockPos(23, 3, 24);
    public static final BlockPos V0_B3_REWARD_CHEST = new BlockPos(15, B3_STAND_Y + 1, 25);
    public static final BlockPos V0_B3_TITAN_HEAVY_LOWER = new BlockPos(22, B3_STAND_Y, 24);
    public static final BlockPos V0_B3_TITAN_CHEST = new BlockPos(26, B3_STAND_Y, 24);

    // -------------------------------------------------------------------------
    // Variant 1 ("Citadel of the Twin Monoliths") Public Anchor Constants
    // -------------------------------------------------------------------------
    public static final List<BlockPos> V1_B1_PEGS = List.of(
            new BlockPos(19, B1_STAND_Y, 16),
            new BlockPos(21, B1_STAND_Y, 16),
            new BlockPos(23, B1_STAND_Y, 16),
            new BlockPos(25, B1_STAND_Y, 16)
    );
    public static final int[] V1_B1_PEG_TARGETS = {1, 3, 0, 2};
    public static final BlockPos V1_B1_LIGHT_BLOCK = new BlockPos(7, B1_STAND_Y, 11);
    public static final BlockPos V1_B1_SOCKET = new BlockPos(9, B1_STAND_Y, 16);

    public static final BlockPos V1_B2_CRYSTAL = new BlockPos(3, B2_STAND_Y + 1, 12);
    public static final BlockPos V1_B2_ALCOVE_CTRL = new BlockPos(9, B2_FLOOR_Y, 13);
    public static final BlockPos V1_B2_ALCOVE_GATE = new BlockPos(9, B2_STAND_Y, 14);
    public static final BlockPos V1_B2_SOCKET_WEST = new BlockPos(6, B2_STAND_Y, 17);
    public static final BlockPos V1_B2_SOCKET_EAST = new BlockPos(18, B2_STAND_Y, 13);
    public static final BlockPos V1_B2_KEY_CTRL = new BlockPos(15, B2_FLOOR_Y, 13);
    public static final BlockPos V1_B2_KEY_CHEST = new BlockPos(19, B2_STAND_Y, 27);
    public static final BlockPos V1_B2_SHATTER_PEG = new BlockPos(20, B2_STAND_Y, 11);
    public static final BlockPos V1_B2_BONUS_CTRL = new BlockPos(21, B2_FLOOR_Y, 13);
    public static final BlockPos V1_B2_BONUS_GATE = new BlockPos(21, B2_STAND_Y, 14);
    public static final BlockPos V1_B2_BONUS_CHEST = new BlockPos(26, B2_STAND_Y, 15);
    public static final BlockPos V1_B2_DOOR = new BlockPos(15, B2_STAND_Y, 9);

    public static final BlockPos V1_B3_REWARD_CHEST = new BlockPos(15, B3_STAND_Y + 1, 25);
    public static final BlockPos V1_B3_TITAN_HEAVY_LOWER = new BlockPos(8, B3_STAND_Y, 24);
    public static final BlockPos V1_B3_TITAN_CHEST = new BlockPos(4, B3_STAND_Y, 24);

    private StrengthTrialBuilder() {}

    static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant,
                      Palette palette, OverworldPuzzleChambers.BiomeDecor decor, int surfaceRelY) {
        boolean mirrored = Math.floorMod(variant, 2) == 1;
        buildBaseEnvelope(canvas, palette);
        buildFloorB1(canvas, mirrored, palette, decor, surfaceRelY);
        buildFloorB2(canvas, mirrored, palette, decor);
        buildFloorB3(canvas, theme, mirrored, palette, decor);
        buildInterFloorStairwells(canvas, mirrored, palette);
    }

    /**
     * Builds the 100% unbreakable 31x31x31 outer shell, solid inter-floor unbreakable slabs
     * ({@code y = 1}, {@code y = 10..11}, {@code y = 20..21}), and three 6-block-tall unbreakable
     * floor shells (B3: 2..9, B2: 12..19, B1: 22..29).
     */
    private static void buildBaseEnvelope(PuzzleChamberCanvas canvas, Palette palette) {
        canvas.buildProtectedBox(0, 0, 0, 30, ROOF_Y, 30, palette);

        canvas.fillUnbreakable(1, 1, 1, 29, 1, 29, palette);
        canvas.fillUnbreakable(1, B3_CEIL_Y + 1, 1, 29, B2_FLOOR_Y - 1, 29, palette);
        canvas.fillUnbreakable(1, B2_CEIL_Y + 1, 1, 29, B1_FLOOR_Y - 1, 29, palette);

        canvas.buildUnbreakableRoom(1, B3_FLOOR_Y, 1, 29, B3_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B2_FLOOR_Y, 1, 29, B2_CEIL_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, B1_FLOOR_Y, 1, 29, B1_CEIL_Y, 29, palette);
    }

    // =========================================================================
    // FLOOR B1: HALL OF RESONANT PILLARS (4-PEG EXACT DEPTH + WEIGHT SOCKET)
    // =========================================================================

    private static void buildFloorB1(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette,
                                     OverworldPuzzleChambers.BiomeDecor decor, int surfaceRelY) {
        OverworldPuzzleChambers.buildSealedSurfaceEntrance(canvas, B1_FLOOR_Y, ROOF_Y, surfaceRelY, palette, decor);

        // Full-height unbreakable divider at z = 21 separating Hall of Resonant Pillars from South Landing
        canvas.buildUnbreakableDividerZ(2, B1_FLOOR_Y, 21, 28, B1_CEIL_Y, palette);

        frameGateZ(canvas, 14, 16, B1_STAND_Y, B1_STAND_Y + 2, B1_DESCENT_GATE.getZ(), palette);
        canvas.placePuzzleGate(14, B1_STAND_Y, 21, 16, B1_STAND_Y + 2, 21, false);

        // Entry vestibule (z = 6..10) with flanking stone columns
        canvas.unbreakablePillar(13, B1_STAND_Y, B1_CEIL_Y - 1, 8, palette);
        canvas.unbreakablePillar(17, B1_STAND_Y, B1_CEIL_Y - 1, 8, palette);
        canvas.standingLantern(13, B1_STAND_Y, 6, palette.lanternBlock());
        canvas.standingLantern(17, B1_STAND_Y, 6, palette.lanternBlock());

        // 1. Hall stone floor inlays first (zero carpets, never overwriting sockets or keystones!)
        placeStonePathZ(canvas, 15, B1_FLOOR_Y, 6, 20, palette);
        List<BlockPos> pegs = mirrored ? V1_B1_PEGS : V0_B1_PEGS;
        int[] targets = mirrored ? V1_B1_PEG_TARGETS : V0_B1_PEG_TARGETS;
        BlockPos lightPos = mirrored ? V1_B1_LIGHT_BLOCK : V0_B1_LIGHT_BLOCK;
        BlockPos socketPos = mirrored ? V1_B1_SOCKET : V0_B1_SOCKET;
        int inlayMinX = Math.min(pegs.get(0).getX(), socketPos.getX());
        int inlayMaxX = Math.max(pegs.get(3).getX(), socketPos.getX());
        placeStonePathX(canvas, inlayMinX, inlayMaxX, B1_FLOOR_Y, 16, palette);

        // 2. Recess the four slots by one block, keeping a full backing wall behind them.
        int wallStart = mirrored ? 18 : 2;
        canvas.fillUnbreakable(wallStart, B1_STAND_Y, 2, wallStart + 10, B1_CEIL_Y - 1, 5, palette);
        canvas.buildUnbreakableDividerZ(wallStart, B1_FLOOR_Y, 6, wallStart + 10, B1_CEIL_Y, palette);
        canvas.buildUnbreakableDividerZ(wallStart, B1_FLOOR_Y, 7, wallStart + 10, B1_CEIL_Y, palette);
        for (int x = pegs.get(0).getX() - 1; x <= pegs.get(3).getX() + 1; x += 2) {
            canvas.unbreakablePillar(x, B1_STAND_Y, B1_CEIL_Y - 1, 7, palette);
        }
        List<LocalCondition> pattern = new ArrayList<>();
        for (int i = 0; i < pegs.size(); i++) {
            BlockPos peg = pegs.get(i);
            int x = peg.getX();
            canvas.fillAir(x, B1_STAND_Y, 7, x, B1_CEIL_Y - 1, 7);
            canvas.inlayPegHeight(x, B1_STAND_Y, 7, targets[i], palette.pillarBlock());
            canvas.set(x, B1_FLOOR_Y, peg.getZ(), palette.unbreakableTrim());
            canvas.placePeg(x, peg.getY(), peg.getZ(), ZSSRegistries.PEG_WOODEN.get(), 0);
            canvas.fillAir(x, peg.getY() + 1, peg.getZ(), x, peg.getY() + 3, peg.getZ());
            pattern.add(LocalCondition.pegExact(x, peg.getY(), peg.getZ(), targets[i]));
        }

        int gossipX = mirrored ? 18 : 12;
        canvas.set(gossipX, B1_FLOOR_Y, 10, palette.unbreakableTrim());
        canvas.placeGossipStone(gossipX, B1_STAND_Y, 10, OverworldPuzzleChambers.HINT_STRENGTH);

        // 3. LIGHT_BLOCK monolith + spare anti-softlock LIGHT_BLOCK + floor WEIGHT_SOCKET
        int spareLightX = mirrored ? 5 : 25;

        canvas.set(lightPos.getX(), B1_FLOOR_Y, lightPos.getZ(), Blocks.GILDED_BLACKSTONE);
        canvas.set(lightPos.getX(), lightPos.getY(), lightPos.getZ(), ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(lightPos.getX(), lightPos.getY() + 1, lightPos.getZ());

        canvas.set(spareLightX, B1_FLOOR_Y, 7, palette.unbreakableTrim());
        canvas.set(spareLightX, B1_STAND_Y, 7, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(spareLightX, B1_STAND_Y + 1, 7);

        placeRaisedSocket(canvas, socketPos, palette);

        // 4. Both wings must be solved at once. Only the descent itself stays open.
        pattern.add(weighted(socketPos));
        canvas.placePuzzleController(15, B1_FLOOR_Y, 16, pattern,
                List.of(LocalAction.openGate(14, B1_STAND_Y, 21, 16, B1_STAND_Y + 2, 21)), false, false);

        // 5. Vaulted ceiling ribs, forge hearths & warm lighting
        for (int z : new int[]{9, 13, 18}) {
            canvas.archRibX(2, 28, B1_CEIL_Y - 1, z, palette);
        }
        canvas.hangingLantern(15, B1_CEIL_Y - 1, 1, 9, palette.lanternBlock());
        canvas.hangingLantern(15, B1_CEIL_Y - 1, 1, 13, palette.lanternBlock());
        canvas.hangingLantern(15, B1_CEIL_Y - 1, 1, 18, palette.lanternBlock());
        canvas.hangingLantern(mirrored ? 22 : 8, B1_CEIL_Y - 1, 1, 13, palette.lanternBlock());
        canvas.hangingLantern(mirrored ? 8 : 22, B1_CEIL_Y - 1, 1, 13, palette.lanternBlock());
        canvas.standingLantern(13, B1_STAND_Y, 20, palette.lanternBlock());
        canvas.standingLantern(17, B1_STAND_Y, 20, palette.lanternBlock());

        // Atmospheric forge hearth on monolith wing wall + supply jars
        int hearthX = mirrored ? 2 : 28;
        Direction hearthIn = mirrored ? Direction.EAST : Direction.WEST;
        placeWallForgeHearthX(canvas, hearthX, B1_STAND_Y, 14, hearthIn, palette, decor);
        placeSupplyCorner(canvas, mirrored ? 3 : 26, B1_STAND_Y, 3, decor, palette);

        // 6. B1 South Descent Landing (z = 22..28) guiding cleanly to SE (v0) or SW (v1) Spiral Stairwell
        if (!mirrored) {
            canvas.archRibX(2, 22, B1_CEIL_Y - 1, 25, palette);
            placeStonePathX(canvas, 15, 26, B1_FLOOR_Y, 22, palette);
            canvas.hangingLantern(15, B1_CEIL_Y - 1, 0, 25, palette.lanternBlock());
            canvas.hangingLantern(8, B1_CEIL_Y - 1, 0, 25, palette.lanternBlock());
            canvas.hangingLantern(20, B1_CEIL_Y - 1, 0, 22, palette.lanternBlock());
            canvas.set(4, B1_STAND_Y, 27, Blocks.ANVIL);
            canvas.set(5, B1_STAND_Y, 27, decor.crateBlock());
            canvas.placeJar(3, B1_STAND_Y, 27);
            canvas.placeJar(3, B1_STAND_Y, 26);
            canvas.standingLantern(6, B1_STAND_Y, 27, palette.lanternBlock());
        } else {
            canvas.archRibX(8, 28, B1_CEIL_Y - 1, 25, palette);
            placeStonePathX(canvas, 6, 15, B1_FLOOR_Y, 22, palette);
            canvas.hangingLantern(15, B1_CEIL_Y - 1, 0, 25, palette.lanternBlock());
            canvas.hangingLantern(22, B1_CEIL_Y - 1, 0, 25, palette.lanternBlock());
            canvas.hangingLantern(10, B1_CEIL_Y - 1, 0, 22, palette.lanternBlock());
            canvas.set(26, B1_STAND_Y, 27, Blocks.ANVIL);
            canvas.set(25, B1_STAND_Y, 27, decor.crateBlock());
            canvas.placeJar(27, B1_STAND_Y, 27);
            canvas.placeJar(27, B1_STAND_Y, 26);
            canvas.standingLantern(24, B1_STAND_Y, 27, palette.lanternBlock());
        }
    }

    // =========================================================================
    // FLOOR B2: TWIN-MONOLITH SOKOBAN + CRYSTAL ALCOVE + SHATTER-PEG VAULT
    // =========================================================================

    private static void buildFloorB2(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette,
                                     OverworldPuzzleChambers.BiomeDecor decor) {
        // Full-height unbreakable North divider at z = 9 separating Main Hall from North Descent Gallery
        canvas.buildUnbreakableDividerZ(2, B2_FLOOR_Y, 9, 28, B2_CEIL_Y, palette);

        // Small-Key-only B2 -> B3 dungeon_iron_door at (15, 13, 9)
        BlockPos door = mirrored ? V1_B2_DOOR : V0_B2_DOOR;
        canvas.placeDungeonIronDoor(door.getX(), door.getY(), door.getZ(), Direction.SOUTH, palette);

        // 1. Mid-Hall Hammer-Peg Barrier Row at z = 18 (x = 10..20) under tight 2-high ceiling hood
        canvas.buildUnbreakableDividerZ(10, B2_FLOOR_Y, 18, 13, B2_CEIL_Y, palette);
        canvas.buildUnbreakableDividerZ(17, B2_FLOOR_Y, 18, 20, B2_CEIL_Y, palette);
        canvas.fillUnbreakable(14, B2_STAND_Y + 2, 18, 16, B2_CEIL_Y - 1, 18, palette);
        for (int x = 14; x <= 16; x++) {
            canvas.set(x, B2_FLOOR_Y, 18, palette.unbreakableTrim());
            canvas.placePeg(x, B2_STAND_Y, 18, ZSSRegistries.PEG_WOODEN.get(), 0);
            canvas.air(x, B2_STAND_Y + 1, 18);
        }

        // The first stone opens the shutter. One spare is available upstairs if this stone breaks.
        canvas.set(15, B2_FLOOR_Y, 23, Blocks.GILDED_BLACKSTONE);
        canvas.set(15, B2_STAND_Y, 23, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(15, B2_STAND_Y + 1, 23);

        // 2. Sealed Monolith Alcove (East wing in v0, West wing in v1) opened by CrystalSwitch
        int alcoveWallX = mirrored ? 9 : 21;
        int alcoveMinX = mirrored ? 2 : 22;
        int alcoveMaxX = mirrored ? 8 : 28;
        int monolith2X = mirrored ? 5 : 25;
        int spare2X = mirrored ? 4 : 26;

        canvas.buildUnbreakableDividerX(alcoveWallX, B2_FLOOR_Y, 10, B2_CEIL_Y, 20, palette);
        canvas.buildUnbreakableDividerZ(Math.min(alcoveWallX, alcoveMinX), B2_FLOOR_Y, 20,
                Math.max(alcoveWallX, alcoveMaxX), B2_CEIL_Y, palette);
        canvas.fillAir(alcoveMinX, B2_STAND_Y, 10, alcoveMaxX, B2_CEIL_Y - 1, 19);

        // Indestructible SEALED_GLASS viewing window showing the locked second LIGHT_BLOCK
        for (int z = 11; z <= 12; z++) {
            canvas.placeSealedGlass(alcoveWallX, B2_STAND_Y + 1, z);
            canvas.placeSealedGlass(alcoveWallX, B2_STAND_Y + 2, z);
        }

        // Unbreakable 2x3 PuzzleGate into the Monolith Alcove
        BlockPos alcoveGate = mirrored ? V1_B2_ALCOVE_GATE : V0_B2_ALCOVE_GATE;
        frameGateX(canvas, alcoveGate.getX(), alcoveGate.getY(), alcoveGate.getY() + 2,
                alcoveGate.getZ(), alcoveGate.getZ() + 1, palette);
        canvas.placePuzzleGate(alcoveGate.getX(), alcoveGate.getY(), alcoveGate.getZ(),
                alcoveGate.getX(), alcoveGate.getY() + 2, alcoveGate.getZ() + 1, false);

        // This single-block shutter looks across the sealed wing. Aim along z=12 from the
        // north dais. The socket next to the shooter opens it and the far crystal opens the gate.
        BlockPos crystal = mirrored ? V1_B2_CRYSTAL : V0_B2_CRYSTAL;
        BlockPos hallSocket = mirrored ? V1_B2_SOCKET_EAST : V0_B2_SOCKET_WEST;
        LocalCondition hallWeighted = weighted(hallSocket);
        LocalCondition lit = LocalCondition.crystal(crystal.getX(), crystal.getY(), crystal.getZ(), true);
        canvas.set(crystal.getX(), B2_STAND_Y, crystal.getZ(), palette.unbreakableTrim());
        canvas.placeCrystalSwitch(crystal.getX(), crystal.getY(), crystal.getZ(), false);
        canvas.placePuzzleGate(alcoveWallX, crystal.getY(), 12, alcoveWallX, crystal.getY(), 12, false);
        canvas.placePuzzleController(alcoveWallX, B2_FLOOR_Y, 12, List.of(hallWeighted),
                List.of(LocalAction.openGate(alcoveWallX, crystal.getY(), 12, alcoveWallX, crystal.getY(), 12)),
                false, true);
        placeStonePathX(canvas, mirrored ? 10 : 17, mirrored ? 13 : 20, B2_FLOOR_Y, 12, palette);
        BlockPos alcoveCtrl = mirrored ? V1_B2_ALCOVE_CTRL : V0_B2_ALCOVE_CTRL;
        canvas.placePuzzleController(alcoveCtrl.getX(), alcoveCtrl.getY(), alcoveCtrl.getZ(),
                List.of(hallWeighted, lit),
                List.of(LocalAction.openGate(alcoveGate.getX(), alcoveGate.getY(), alcoveGate.getZ(),
                        alcoveGate.getX(), alcoveGate.getY() + 2, alcoveGate.getZ() + 1)),
                false, false);

        // Second LIGHT_BLOCK + spare LIGHT_BLOCK inside alcove
        canvas.set(monolith2X, B2_FLOOR_Y, 14, Blocks.GILDED_BLACKSTONE);
        canvas.set(monolith2X, B2_STAND_Y, 14, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(monolith2X, B2_STAND_Y + 1, 14);
        canvas.set(spare2X, B2_FLOOR_Y, 17, palette.unbreakableTrim());
        canvas.set(spare2X, B2_STAND_Y, 17, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(spare2X, B2_STAND_Y + 1, 17);
        canvas.hangingLantern(monolith2X, B2_CEIL_Y - 1, 0, 14, palette.lanternBlock());
        canvas.standingLantern(monolith2X, B2_STAND_Y, 11, palette.lanternBlock());
        canvas.standingLantern(monolith2X, B2_STAND_Y, 18, palette.lanternBlock());
        canvas.placeJar(mirrored ? 3 : 27, B2_STAND_Y, 11);
        canvas.placeJar(mirrored ? 3 : 27, B2_STAND_Y, 18);

        // 3. Hall stone floor inlays first (zero carpets, never overwriting sockets or keystones!)
        placeStonePathZ(canvas, 15, B2_FLOOR_Y, 10, 17, palette);
        placeStonePathZ(canvas, 15, B2_FLOOR_Y, 19, 25, palette);

        // The second socket is inside the locked wing. Carrying an extra stone from B1
        // cannot bypass the shot, even if the player has several stones in their inventory.
        BlockPos sockWest = mirrored ? V1_B2_SOCKET_WEST : V0_B2_SOCKET_WEST;
        BlockPos sockEast = mirrored ? V1_B2_SOCKET_EAST : V0_B2_SOCKET_EAST;
        BlockPos keyCtrl = mirrored ? V1_B2_KEY_CTRL : V0_B2_KEY_CTRL;
        BlockPos keyChest = mirrored ? V1_B2_KEY_CHEST : V0_B2_KEY_CHEST;

        placeRaisedSocket(canvas, sockWest, palette);
        placeRaisedSocket(canvas, sockEast, palette);

        // A barred window by the arrival stair foreshadows the return journey.
        int vaultX = keyChest.getX();
        canvas.buildUnbreakableDividerX(vaultX - 2, B2_FLOOR_Y, 24, B2_CEIL_Y, 28, palette);
        canvas.buildUnbreakableDividerX(vaultX + 2, B2_FLOOR_Y, 24, B2_CEIL_Y, 28, palette);
        canvas.buildUnbreakableDividerZ(vaultX - 2, B2_FLOOR_Y, 24, vaultX + 2, B2_CEIL_Y, palette);
        canvas.placeSealedGlass(vaultX + (mirrored ? -2 : 2), B2_STAND_Y + 1, 26);
        canvas.placePuzzleGate(vaultX - 1, B2_STAND_Y, 24, vaultX + 1, B2_STAND_Y + 2, 24, false);
        canvas.hangingLantern(vaultX, B2_CEIL_Y, 1, 26, palette.lanternBlock());
        placeStonePathZ(canvas, vaultX, B2_FLOOR_Y, 19, 27, palette);
        canvas.placePuzzleController(keyCtrl.getX(), keyCtrl.getY(), keyCtrl.getZ(),
                List.of(lit, weighted(sockWest), weighted(sockEast)),
                List.of(LocalAction.openGate(vaultX - 1, B2_STAND_Y, 24, vaultX + 1, B2_STAND_Y + 2, 24),
                        LocalAction.spawnKeyChest(vaultX, keyChest.getY(), keyChest.getZ(), Direction.NORTH)),
                false, false);

        // 5. Side Shatter-Peg Bonus Alcove (West wing in v0, East wing in v1)
        buildB2ShatterPegBonusVault(canvas, mirrored, palette, decor);

        // 6. Vaulted ribs & warm lighting
        for (int z : new int[]{11, 15, 22, 26}) {
            canvas.archRibX(10, 20, B2_CEIL_Y - 1, z, palette);
        }
        canvas.hangingLantern(15, B2_CEIL_Y - 1, 0, 11, palette.lanternBlock());
        canvas.hangingLantern(15, B2_CEIL_Y - 1, 0, 15, palette.lanternBlock());
        canvas.hangingLantern(15, B2_CEIL_Y - 1, 0, 22, palette.lanternBlock());
        canvas.standingLantern(13, B2_STAND_Y, 10, palette.lanternBlock());
        canvas.standingLantern(17, B2_STAND_Y, 10, palette.lanternBlock());
        canvas.standingLantern(13, B2_STAND_Y, 19, palette.lanternBlock());
        canvas.standingLantern(17, B2_STAND_Y, 19, palette.lanternBlock());
        placeWallForgeHearthZ(canvas, 15, B2_STAND_Y, 28, Direction.NORTH, palette, decor);

        // Atmospheric smithy bay in opposite South corner + North Descent Gallery (z = 2..8)
        if (!mirrored) {
            placeStonePathX(canvas, 15, 22, B2_FLOOR_Y, 24, palette);
            placeStonePathX(canvas, 8, 15, B2_FLOOR_Y, 5, palette);
            placeStonePathZ(canvas, 15, B2_FLOOR_Y, 5, 8, palette);
            canvas.archRibZ(12, B2_CEIL_Y - 1, 2, 8, palette);
            canvas.archRibZ(22, B2_CEIL_Y - 1, 2, 8, palette);
            canvas.hangingLantern(12, B2_CEIL_Y - 1, 0, 5, palette.lanternBlock());
            canvas.hangingLantern(22, B2_CEIL_Y - 1, 0, 5, palette.lanternBlock());
            canvas.set(4, B2_STAND_Y, 26, Blocks.ANVIL);
            canvas.set(5, B2_STAND_Y, 26, Blocks.SMITHING_TABLE);
            canvas.standingLantern(4, B2_STAND_Y, 22, palette.lanternBlock());
            canvas.placeJar(3, B2_STAND_Y, 27);
            canvas.placeJar(27, B2_STAND_Y, 3);
            canvas.set(27, B2_STAND_Y, 7, decor.crateBlock());
        } else {
            placeStonePathX(canvas, 4, 15, B2_FLOOR_Y, 22, palette);
            placeStonePathX(canvas, 15, 22, B2_FLOOR_Y, 6, palette);
            placeStonePathZ(canvas, 15, B2_FLOOR_Y, 6, 8, palette);
            canvas.archRibZ(8, B2_CEIL_Y - 1, 2, 8, palette);
            canvas.archRibZ(18, B2_CEIL_Y - 1, 2, 8, palette);
            canvas.hangingLantern(8, B2_CEIL_Y - 1, 0, 5, palette.lanternBlock());
            canvas.hangingLantern(18, B2_CEIL_Y - 1, 0, 5, palette.lanternBlock());
            canvas.set(26, B2_STAND_Y, 26, Blocks.ANVIL);
            canvas.set(25, B2_STAND_Y, 26, Blocks.SMITHING_TABLE);
            canvas.standingLantern(26, B2_STAND_Y, 22, palette.lanternBlock());
            canvas.placeJar(27, B2_STAND_Y, 27);
            canvas.placeJar(3, B2_STAND_Y, 3);
            canvas.set(3, B2_STAND_Y, 7, decor.crateBlock());
        }
    }

    /** A deliberately broken anvil marks the optional peg that must be removed altogether. */
    private static void buildB2ShatterPegBonusVault(PuzzleChamberCanvas canvas, boolean mirrored,
                                                    Palette palette, OverworldPuzzleChambers.BiomeDecor decor) {
        int wallX = mirrored ? 21 : 9;
        int vaultMinX = mirrored ? 22 : 2;
        int vaultMaxX = mirrored ? 28 : 8;
        Direction chestFacing = mirrored ? Direction.WEST : Direction.EAST;

        canvas.buildUnbreakableDividerX(wallX, B2_FLOOR_Y, 10, B2_CEIL_Y, 20, palette);
        canvas.buildUnbreakableDividerZ(Math.min(wallX, vaultMinX), B2_FLOOR_Y, 20,
                Math.max(wallX, vaultMaxX), B2_CEIL_Y, palette);
        canvas.fillAir(vaultMinX, B2_STAND_Y, 10, vaultMaxX, B2_CEIL_Y - 1, 19);

        // SEALED_GLASS window letting players glimpse the hidden cache inside
        canvas.placeSealedGlass(wallX, B2_STAND_Y + 1, 12);
        canvas.placeSealedGlass(wallX, B2_STAND_Y + 2, 12);

        // 2x3 unbreakable PuzzleGate into Bonus Vault
        BlockPos gate = mirrored ? V1_B2_BONUS_GATE : V0_B2_BONUS_GATE;
        frameGateX(canvas, gate.getX(), gate.getY(), gate.getY() + 2, gate.getZ(), gate.getZ() + 1, palette);
        canvas.placePuzzleGate(gate.getX(), gate.getY(), gate.getZ(),
                gate.getX(), gate.getY() + 2, gate.getZ() + 1, false);

        BlockPos shatterPeg = mirrored ? V1_B2_SHATTER_PEG : V0_B2_SHATTER_PEG;
        int px = shatterPeg.getX();
        int anvilX = mirrored ? px - 1 : px + 1;
        canvas.set(px, B2_FLOOR_Y, shatterPeg.getZ(), palette.unbreakableTrim());
        canvas.placePeg(px, shatterPeg.getY(), shatterPeg.getZ(), ZSSRegistries.PEG_WOODEN.get(), 0);
        canvas.fillAir(px, shatterPeg.getY() + 1, shatterPeg.getZ(), px, shatterPeg.getY() + 3, shatterPeg.getZ());

        canvas.set(px, B2_STAND_Y, 10, Blocks.CRACKED_DEEPSLATE_BRICKS);
        canvas.set(px, B2_STAND_Y + 1, 10, Blocks.CRACKED_DEEPSLATE_BRICKS);
        canvas.set(anvilX, B2_STAND_Y, 10, Blocks.DAMAGED_ANVIL);

        // B2_BONUS_CTRL: PEG_SHATTERED -> retract B2_BONUS_GATE
        BlockPos ctrl = mirrored ? V1_B2_BONUS_CTRL : V0_B2_BONUS_CTRL;
        canvas.placePuzzleController(ctrl.getX(), ctrl.getY(), ctrl.getZ(),
                List.of(LocalCondition.pegShattered(shatterPeg.getX(), shatterPeg.getY(), shatterPeg.getZ())),
                List.of(LocalAction.openGate(gate.getX(), gate.getY(), gate.getZ(),
                        gate.getX(), gate.getY() + 2, gate.getZ() + 1)),
                false, false);

        // Furnish Bonus Vault interior with unlocked PUZZLE_BONUS_CACHE chest
        BlockPos chestPos = mirrored ? V1_B2_BONUS_CHEST : V0_B2_BONUS_CHEST;
        canvas.archRibX(vaultMinX, vaultMaxX, B2_CEIL_Y - 1, 15, palette);
        canvas.set(chestPos.getX(), B2_FLOOR_Y, chestPos.getZ(), Blocks.GILDED_BLACKSTONE);
        canvas.placeChest(chestPos.getX(), chestPos.getY(), chestPos.getZ(), chestFacing,
                DungeonLootTables.PUZZLE_BONUS_CACHE);
        canvas.standingLantern(chestPos.getX(), B2_STAND_Y, chestPos.getZ() - 2, palette.lanternBlock());
        canvas.standingLantern(chestPos.getX(), B2_STAND_Y, chestPos.getZ() + 2, palette.lanternBlock());
        canvas.hangingLantern((vaultMinX + vaultMaxX) / 2, B2_CEIL_Y - 1, 0, 15, palette.lanternBlock());

        int backX = mirrored ? vaultMaxX : vaultMinX;
        canvas.set(backX, B2_STAND_Y, 11, Blocks.ANVIL);
        canvas.set(backX, B2_STAND_Y, 18, Blocks.SMITHING_TABLE);
        canvas.placeJar(backX, B2_STAND_Y, 13);
        canvas.placeJar(backX, B2_STAND_Y, 17);
        canvas.set(mirrored ? vaultMinX + 1 : vaultMaxX - 1, B2_STAND_Y, 18, decor.crateBlock());
    }

    // =========================================================================
    // FLOOR B3: GRAND FORGE SANCTUM + SINGLE POST-GAME TITAN RETURN VAULT
    // =========================================================================

    private static void buildFloorB3(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, boolean mirrored,
                                     Palette palette, OverworldPuzzleChambers.BiomeDecor decor) {
        // Full-height unbreakable Vault Wall at z = 19 (zero windows, zero pearl gaps!)
        canvas.buildUnbreakableDividerZ(2, B3_FLOOR_Y, 19, 28, B3_CEIL_Y, palette);

        // Partition behind z = 19 into Grand Forge Treasury + Single Post-Game Titan Return Vault
        if (!mirrored) {
            canvas.fillUnbreakable(2, B3_FLOOR_Y, 20, 7, B3_CEIL_Y, 28, palette);
            canvas.buildUnbreakableDividerX(22, B3_FLOOR_Y, 20, B3_CEIL_Y, 28, palette);
        } else {
            canvas.fillUnbreakable(23, B3_FLOOR_Y, 20, 28, B3_CEIL_Y, 28, palette);
            canvas.buildUnbreakableDividerX(8, B3_FLOOR_Y, 20, B3_CEIL_Y, 28, palette);
        }

        new FoundryCrossing(canvas, mirrored, palette).build();

        BlockPos rewardChest = mirrored ? V1_B3_REWARD_CHEST : V0_B3_REWARD_CHEST;
        if (!mirrored) {
            furnishGrandTreasury(canvas, 8, 21, 28, B3_STAND_Y, B3_CEIL_Y, rewardChest, theme, palette, decor);
        } else {
            furnishGrandTreasury(canvas, 9, 22, 28, B3_STAND_Y, B3_CEIL_Y, rewardChest, theme, palette, decor);
        }

        // 6. STRICT SINGLE POST-GAME 1x2 HEAVY_BLOCK SEAL & TITAN RETURN VAULT (2 HEAVY_BLOCKs total in builder!)
        BlockPos heavyLower = mirrored ? V1_B3_TITAN_HEAVY_LOWER : V0_B3_TITAN_HEAVY_LOWER;
        BlockPos titanChest = mirrored ? V1_B3_TITAN_CHEST : V0_B3_TITAN_CHEST;
        placePostGameHeavySealX(canvas, heavyLower.getX(), heavyLower.getY(), heavyLower.getZ(), palette);
        if (!mirrored) {
            furnishPostGameTitanVault(canvas, 23, 28, 20, 28, B3_STAND_Y, B3_CEIL_Y,
                    titanChest, Direction.WEST, palette, decor);
        } else {
            furnishPostGameTitanVault(canvas, 2, 7, 20, 28, B3_STAND_Y, B3_CEIL_Y,
                    titanChest, Direction.EAST, palette, decor);
        }
    }

    /** Two movable stones travel from the high crossing to the two arms of the low crossing. */
    private record FoundryCrossing(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette) {
        private int x(int localX) {
            return mirrored ? 30 - localX : localX;
        }

        private void wall(int x0, int z0, int x1, int z1) {
            canvas.fillUnbreakable(Math.min(x(x0), x(x1)), 2, z0, Math.max(x(x0), x(x1)), 9, z1, palette);
        }

        private void landing(int x0, int z0, int x1, int z1, int top) {
            int left = Math.min(x(x0), x(x1));
            int right = Math.max(x(x0), x(x1));
            canvas.fill(left, 2, z0, right, top - 1, z1, palette.unbreakableWall());
            canvas.fill(left, top, z0, right, top, z1, palette.unbreakableTrim());
        }

        private LocalCondition socket(int sx, int y, int z, Direction face) {
            canvas.placeWeightSocket(x(sx), y, z, face, false);
            return LocalCondition.weightSocket(x(sx), y, z, false);
        }

        private void stone(int sx, int y, int z) {
            canvas.set(x(sx), y, z, ZSSRegistries.LIGHT_BLOCK.get().defaultBlockState()
                    .setValue(MechanismBlocks.Heavy.PUZZLE_STONE, true));
        }

        private void tread(int sx, int z, Direction face, LocalCondition weight) {
            BlockPos driver = new BlockPos(x(sx), 5, z).relative(face.getOpposite());
            canvas.placePeg(x(sx), 5, z, ZSSRegistries.PEG_WOODEN.get(), face, 3);
            canvas.placePuzzleController(driver.getX(), driver.getY(), driver.getZ(), List.of(weight),
                    List.of(LocalAction.extendPeg(x(sx), 5, z)), true, true);
        }

        private void build() {
            canvas.fillAir(2, 9, 2, 28, 9, 18);
            // Keep the room floor level throughout. The bridge drops the player
            // 2.75 blocks, and neither raised socket can be climbed from below.
            buildLanding();
            buildPier();
            buildHammerLanding();
            buildGallery();
            buildKeyWing();
            buildDoorHall();
            finishForge();

            tread(13, 10, Direction.SOUTH, socket(10, 5, 9, Direction.SOUTH));
            tread(10, 14, Direction.NORTH, socket(13, 4, 15, Direction.NORTH));
            tread(19, 14, Direction.SOUTH, socket(16, 4, 13, Direction.SOUTH));

            // One stone holds the peg out. From it, set the other stone on
            // the same wall to complete the crossing to the door hall.
            Direction across = mirrored ? Direction.EAST : Direction.WEST;
            tread(4, 15, across, socket(6, B3_FLOOR_Y + 2, 14, Direction.SOUTH));
            canvas.placeWeightSocket(x(5), 5, 18, across, false);
        }

        private void buildLanding() {
            // The unfinished crossing to the vault is visible from the stairs.
            landing(3, 10, 7, 12, 5);
            landing(6, 13, 7, 14, 5);
            for (int sx = 4; sx <= 5; sx++) {
                for (int z = 8; z <= 10; z++) {
                    int y = z - 5;
                    if (y > 3) canvas.fill(x(sx), 3, z, x(sx), y - 1, z, palette.unbreakableWall());
                    canvas.stair(x(sx), y, z, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
                }
            }
            stone(6, 6, 11);
            // The divider stops a diagonal leap straight from the return ledge.
            wall(5, 13, 5, 18);
            for (int z = 14; z <= 16; z++) {
                for (int y = 5; y <= 7; y++) canvas.placeSealedGlass(x(5), y, z);
            }
            canvas.set(x(5), 8, 15, Blocks.SHROOMLIGHT);

            // The floor-level passage leads back to the foot of the stairs.
            canvas.fillAir(Math.min(x(3), x(7)), 3, 12, Math.max(x(3), x(7)), 4, 12);
            canvas.set(x(5), 4, 11, Blocks.SHROOMLIGHT);
        }

        private void buildPier() {
            wall(8, 2, 8, 7);
            wall(8, 8, 15, 9);
            wall(16, 8, 23, 8);

            // Keep a full-height divider between the two crossings. The floor
            // below the first bridge has no steps up to the key wing.
            wall(14, 11, 14, 12);
            for (int y = 4; y <= 7; y++) canvas.placeSealedGlass(x(14), y, 11);

            wall(9, 15, 13, 15);
            wall(14, 13, 23, 13);
            for (int sx : new int[]{15, 17, 18, 20, 21, 22}) {
                for (int y = 5; y <= 7; y++) canvas.placeSealedGlass(x(sx), y, 13);
            }
            for (int sx : new int[]{9, 11, 14, 23}) {
                canvas.set(x(sx), 7, sx < 14 ? 15 : 13, Blocks.SHROOMLIGHT);
            }
        }

        private void buildHammerLanding() {
            landing(16, 9, 23, 10, 5);

            // The hammer clears only the arch that the player is looking at.
            canvas.stair(x(20), 6, 9, palette.stairBlock(), Direction.NORTH, Half.BOTTOM);
            canvas.air(x(20), 7, 8);
            canvas.placePeg(x(20), 8, 8, ZSSRegistries.PEG_WOODEN.get(), Direction.DOWN, 0);
            for (int sx : new int[]{19, 21}) {
                canvas.unbreakablePillar(x(sx), 3, 9, 8, palette);
                canvas.set(x(sx), 8, 8, Blocks.SHROOMLIGHT);
            }
        }

        private void buildGallery() {
            landing(9, 2, 23, 7, 3);
            // Turn the descent towards the glass. Looking ahead on the last
            // step shows the chest, then the gallery bends around its back.
            wall(19, 4, 22, 4);
            wall(19, 5, 19, 7);
            wall(21, 7, 23, 7);
            landing(20, 5, 20, 7, 5);
            canvas.stair(x(20), 6, 7, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
            Direction up = mirrored ? Direction.EAST : Direction.WEST;
            for (int z = 5; z <= 6; z++) {
                canvas.set(x(21), 4, z, palette.unbreakableWall());
                canvas.stair(x(21), 5, z, palette.stairBlock(), up, Half.BOTTOM);
                canvas.stair(x(22), 4, z, palette.stairBlock(), up, Half.BOTTOM);
            }
            // Walk round the glowing furnace from the window to the other weight.
            wall(15, 5, 18, 7);
            for (int sx : new int[]{16, 17}) {
                for (int y = 4; y <= 6; y++) {
                    canvas.placeSealedRedGlass(x(sx), y, 5);
                    canvas.set(x(sx), y, 6, y == 5 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK);
                }
            }
            for (int sx : new int[]{12, 14}) {
                wall(sx, 6, sx, 7);
                for (int y = 5; y <= 7; y++) canvas.placeSealedGlass(x(sx), y, 6);
            }
            for (int z = 5; z <= 6; z++) {
                canvas.fill(x(13), 3, z, x(13), z - 2, z, palette.unbreakableWall());
                canvas.stair(x(13), z - 1, z, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
            }
            landing(13, 7, 13, 7, 5);
            canvas.fillAir(x(13), 6, 8, x(13), 7, 9);
            canvas.set(x(13), 8, 7, palette.unbreakableTrim());
            canvas.set(x(13), 8, 8, Blocks.SHROOMLIGHT);

            // The second stone starts loaded. Taking it out pulls the bolt
            // beside the pedestal and gives a direct way onto the live bridge.
            stone(10, 5, 4);
            canvas.placeWeightSocket(x(10), 4, 4, Direction.UP, true);
            canvas.placePeg(x(13), 7, 7, ZSSRegistries.PEG_WOODEN.get(),
                    mirrored ? Direction.WEST : Direction.EAST, 0);
            canvas.placePuzzleController(x(12), 7, 7, List.of(LocalCondition.blockAir(x(10), 5, 4)),
                    List.of(LocalAction.extendPeg(x(13), 7, 7, false)), true, true);
        }

        private void buildKeyWing() {
            // Both branches look into the SAME corridor. Its only entrance
            // is beyond the two low sockets, around the end of the window wall.
            wall(24, 2, 24, 13);
            landing(25, 2, 28, 13, 4);
            for (int z : new int[]{4, 5, 6, 9, 10, 11, 12}) {
                for (int y = 5; y <= 7; y++) canvas.placeSealedGlass(x(24), y, z);
            }
            for (int z : new int[]{3, 7, 13}) {
                canvas.unbreakablePillar(x(24), 3, 9, z, palette);
                canvas.set(x(24), 7, z, Blocks.SHROOMLIGHT);
            }
            // A real key is visible behind glass even before the first strike.
            for (int z : new int[]{4, 6}) {
                canvas.set(x(25), 5, z, palette.unbreakableTrim());
                canvas.standingLantern(x(25), 6, z, palette.lanternBlock());
            }
            canvas.placeKeyChest(x(25), 5, 5, mirrored ? Direction.WEST : Direction.EAST);
            landing(22, 14, 28, 17, 5);
            wall(24, 14, 25, 15);
            for (int sx = 26; sx <= 28; sx++) {
                canvas.stair(x(sx), 5, 13, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
            }
        }

        private void buildDoorHall() {
            // Extend the trench through the old threshold, leaving the wall
            // beside the vault intact. Clear the jump arc up to the ceiling.
            for (int sx = 2; sx <= 4; sx++) {
                canvas.fillAir(x(sx), 3, 19, x(sx), B3_CEIL_Y, 21);
            }
            landing(2, 21, 4, 21, 5);
            for (int sx = 3; sx <= 6; sx++) {
                canvas.fillAir(x(sx), 3, 22, x(sx), 7, 27);
                if (sx == 6) continue;
                canvas.air(x(sx), 8, 22);
                for (int z = 22; z <= 24; z++) {
                    if (z < 24) canvas.fill(x(sx), 3, z, x(sx), 26 - z, z, palette.unbreakableWall());
                    canvas.stair(x(sx), 27 - z, z, palette.stairBlock(), Direction.NORTH, Half.BOTTOM);
                }
            }
            canvas.hangingLantern(x(4), 8, 0, 24, palette.lanternBlock());
            canvas.set(x(4), 3, 27, Blocks.ANVIL);
            BlockPos door = mirrored ? V1_B3_VAULT_DOOR : V0_B3_VAULT_DOOR;
            canvas.placeDungeonIronDoor(door.getX(), door.getY(), door.getZ(),
                    mirrored ? Direction.EAST : Direction.WEST, palette);
        }

        private void finishForge() {
            for (int sx : new int[]{9, 15, 18, 23, 28}) {
                canvas.unbreakablePillar(x(sx), 4, 9, 2, palette);
                canvas.hangingLantern(x(sx), 10, 1, 3, palette.lanternBlock());
            }
            canvas.set(x(10), 8, 9, Blocks.SHROOMLIGHT);
            for (int sx : new int[]{16, 22}) canvas.hangingLantern(x(sx), 10, 0, 9, palette.lanternBlock());
            for (int z : new int[]{8, 12, 16}) {
                canvas.hangingLantern(x(27), 10, 1, z, palette.lanternBlock());
            }
            for (int sx : new int[]{5, 10, 13, 17, 21}) {
                canvas.set(x(sx), 10, 12, Blocks.SHROOMLIGHT);
            }
            // The stokeholes light the recovery path below and continue at
            // shoulder height around the far turn of the key wing.
            landing(22, 18, 28, 18, 5);
            for (int sx = 6; sx <= 27; sx += 3) {
                canvas.unbreakablePillar(x(sx), 2, 9, 18, palette);
                int y = sx < 21 ? 3 : 7;
                for (int i = sx + 1; i <= Math.min(sx + 2, 28); i++) {
                    canvas.set(x(i), y, 19, Blocks.SHROOMLIGHT);
                    canvas.set(x(i), y - 1, 18, palette.unbreakableTrim());
                    canvas.placeSealedRedGlass(x(i), y, 18);
                    canvas.set(x(i), y + 1, 18, palette.unbreakableTrim());
                }
            }
        }
    }

    /**
     * Places the SINGLE 1-wide x 2-tall {@code HEAVY_BLOCK} post-game return doorway seal
     * directly beside the B3 Grand Forge Treasury (100% unbreakable surround, zero pearl gaps).
     */
    private static void placePostGameHeavySealX(PuzzleChamberCanvas canvas, int wallX, int standY, int z,
                                                Palette palette) {
        canvas.fill(wallX, standY - 1, z - 1, wallX, standY + 2, z + 1, palette.unbreakableTrim());
        canvas.set(wallX, standY, z, ZSSRegistries.HEAVY_BLOCK.get());
        canvas.set(wallX, standY + 1, z, ZSSRegistries.HEAVY_BLOCK.get());
    }

    // =========================================================================
    // SEALED INTER-FLOOR SPIRAL STAIRWELLS (DELTA = 10, >= 3 BLOCKS HEADROOM)
    // =========================================================================

    private static void buildInterFloorStairwells(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette) {
        if (!mirrored) {
            // B1 -> B2 at SE (25, 25): upper entry NORTH, lower exit WEST
            buildDescendingStairwell(canvas, 25, 25, B2_FLOOR_Y, B1_FLOOR_Y, B1_CEIL_Y,
                    Direction.NORTH, Direction.WEST, palette);
            // B2 -> B3 at NW (5, 5): upper entry EAST, lower exit SOUTH
            buildDescendingStairwell(canvas, 5, 5, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.EAST, Direction.SOUTH, palette);
        } else {
            // B1 -> B2 at SW (5, 25): upper entry NORTH, lower exit NORTH
            buildDescendingStairwell(canvas, 5, 25, B2_FLOOR_Y, B1_FLOOR_Y, B1_CEIL_Y,
                    Direction.NORTH, Direction.NORTH, palette);
            // B2 -> B3 at NE (25, 5): upper entry WEST, lower exit SOUTH
            buildDescendingStairwell(canvas, 25, 5, B3_FLOOR_Y, B2_FLOOR_Y, B2_CEIL_Y,
                    Direction.WEST, Direction.SOUTH, palette);
        }
    }

    /**
     * Builds a 5x5 100% unbreakable spiral stairwell ({@code delta = 10}, step 9 landing at
     * {@code (+1, -1)} at {@code topFloorY}) with full upper housing, clean entry/exit doorways,
     * and guaranteed {@code >= 3} blocks headroom at every tile.
     */
    private static void buildDescendingStairwell(PuzzleChamberCanvas canvas, int cx, int cz,
                                                 int bottomFloorY, int topFloorY, int upperCeilY,
                                                 Direction topOpenSide, Direction bottomOpenSide,
                                                 Palette palette) {
        canvas.buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, palette);

        // Full-height unbreakable housing on the upper floor around the stairwell throat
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
        canvas.hangingLantern(cx, upperCeilY, 0, cz + 1, palette.lanternBlock());

        // Upper entry doorway aligned with step 9 landing (+1, -1) at topFloorY
        switch (topOpenSide) {
            case NORTH -> {
                canvas.fill(cx, topFloorY, cz - 2, cx + 2, topFloorY + 5, cz - 2, palette.unbreakableTrim());
                canvas.fillAir(cx + 1, topFloorY + 1, cz - 2, cx + 1, topFloorY + 4, cz - 2);
            }
            case EAST -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.fill(cx + 2, topFloorY, cz - 2, cx + 2, topFloorY + 5, cz + 1, palette.unbreakableTrim());
                canvas.fillAir(cx + 2, topFloorY + 1, cz - 1, cx + 2, topFloorY + 4, cz);
            }
            case WEST -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx - 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.fill(cx - 2, topFloorY, cz, cx - 2, topFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx - 2, topFloorY + 1, cz + 1, cx - 2, topFloorY + 4, cz + 1);
            }
            default -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.fill(cx, topFloorY, cz + 2, cx + 2, topFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx + 1, topFloorY + 1, cz + 2, cx + 1, topFloorY + 4, cz + 2);
            }
        }

        // Lower exit doorway aligned with full-headroom bottom cells (-1,-1), (-1,0), (-1,+1), (0,+1)
        switch (bottomOpenSide) {
            case WEST -> {
                canvas.fill(cx - 2, bottomFloorY, cz - 2, cx - 2, bottomFloorY + 5, cz + 1, palette.unbreakableTrim());
                canvas.fillAir(cx - 2, bottomFloorY + 1, cz - 1, cx - 2, bottomFloorY + 4, cz);
            }
            case NORTH -> {
                canvas.fill(cx - 2, bottomFloorY, cz - 2, cx, bottomFloorY + 5, cz - 2, palette.unbreakableTrim());
                canvas.fillAir(cx - 1, bottomFloorY + 1, cz - 2, cx - 1, bottomFloorY + 4, cz - 2);
            }
            case SOUTH -> {
                canvas.fill(cx - 2, bottomFloorY, cz + 2, cx + 1, bottomFloorY + 5, cz + 2, palette.unbreakableTrim());
                canvas.fillAir(cx - 1, bottomFloorY + 1, cz + 2, cx, bottomFloorY + 4, cz + 2);
            }
            default -> canvas.carveArchwayX(cx + 2, bottomFloorY, cz, 1, 4, palette);
        }
    }

    // =========================================================================
    // TREASURIES, TITAN VAULT & TEMPLE ARCHITECTURE HELPERS (ZERO CARPETS!)
    // =========================================================================

    private static void furnishGrandTreasury(PuzzleChamberCanvas canvas, int minX, int maxX,
                                             int maxZ, int standY, int ceilY,
                                             BlockPos chestPos, PuzzleChamberTheme theme,
                                             Palette palette, OverworldPuzzleChambers.BiomeDecor decor) {
        int cx = chestPos.getX();
        int cz = chestPos.getZ();

        canvas.archRibX(minX, maxX, ceilY - 1, 22, palette);
        canvas.archRibX(minX, maxX, ceilY - 1, 26, palette);
        canvas.hangingLantern(cx - 3, ceilY - 1, 0, 22, palette.lanternBlock());
        canvas.hangingLantern(cx + 3, ceilY - 1, 0, 22, palette.lanternBlock());
        canvas.hangingLantern(cx, ceilY, 1, cz, palette.lanternBlock());

        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                boolean centerGold = (x == cx && z == cz) || (Math.abs(x - cx) == 2 && Math.abs(z - cz) == 1);
                canvas.set(x, standY, z, centerGold ? Blocks.GOLD_BLOCK.defaultBlockState() : palette.unbreakableTrim());
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            canvas.stair(x, standY, cz - 2, palette.stairBlock(), Direction.SOUTH, Half.BOTTOM);
        }

        canvas.placeChest(cx, standY + 1, cz, Direction.NORTH, theme.lootTable());

        canvas.standingLantern(cx - 2, standY + 1, cz - 1, palette.lanternBlock());
        canvas.standingLantern(cx + 2, standY + 1, cz - 1, palette.lanternBlock());
        canvas.placeCandleCluster(cx - 2, standY + 1, cz + 1, Blocks.RED_CANDLE, 3, true);
        canvas.placeCandleCluster(cx + 2, standY + 1, cz + 1, Blocks.RED_CANDLE, 3, true);

        for (int x = cx - 2; x <= cx + 2; x++) {
            canvas.set(x, standY, maxZ, (x == cx) ? decor.accentBlock().defaultBlockState() : palette.unbreakableTrim());
            canvas.set(x, standY + 1, maxZ, (x == cx) ? decor.poolLight() : palette.pillarBlock());
            canvas.set(x, standY + 2, maxZ, (x == cx) ? Blocks.GOLD_BLOCK.defaultBlockState() : palette.unbreakableTrim());
        }

        if (cx - 5 >= minX + 1) {
            canvas.pillar(cx - 5, standY, ceilY - 1, 22, palette);
            canvas.pillar(cx - 5, standY, ceilY - 1, 26, palette);
            canvas.placeJar(cx - 5, standY, 27);
            canvas.set(cx - 4, standY, 27, Blocks.ANVIL);
        }
        if (cx + 5 <= maxX - 1) {
            canvas.pillar(cx + 5, standY, ceilY - 1, 22, palette);
            canvas.pillar(cx + 5, standY, ceilY - 1, 26, palette);
            canvas.placeJar(cx + 5, standY, 27);
            canvas.set(cx + 4, standY, 27, decor.crateBlock());
        }
    }

    /**
     * Furnishes the gilded Post-Game Titan Return Vault behind the single 1x2 {@code HEAVY_BLOCK} seal,
     * housing the guaranteed {@link DungeonLootTables#STRENGTH_TITAN_VAULT} chest (Master Ore + Heart Piece).
     */
    private static void furnishPostGameTitanVault(PuzzleChamberCanvas canvas, int minX, int maxX,
                                                  int minZ, int maxZ, int standY, int ceilY,
                                                  BlockPos titanChestPos, Direction chestFacing,
                                                  Palette palette, OverworldPuzzleChambers.BiomeDecor decor) {
        int floorY = standY - 1;
        int midX = (minX + maxX) / 2;
        int cx = titanChestPos.getX();
        int cz = titanChestPos.getZ();

        canvas.archRibX(minX, maxX, ceilY - 1, cz, palette);
        canvas.hangingLantern(midX, ceilY - 1, 0, cz, palette.lanternBlock());

        for (int x = minX; x <= maxX; x++) {
            canvas.set(x, floorY, cz, palette.unbreakableTrim());
        }
        canvas.set(cx, floorY, cz, Blocks.GOLD_BLOCK);
        canvas.placeChest(cx, standY, cz, chestFacing, DungeonLootTables.STRENGTH_TITAN_VAULT);

        canvas.standingLantern(cx, standY, cz - 2, palette.lanternBlock());
        canvas.standingLantern(cx, standY, cz + 2, palette.lanternBlock());
        canvas.set(cx, standY, cz + 3, Blocks.GOLD_BLOCK);
        canvas.placeCandleCluster(cx, standY + 1, cz + 3, Blocks.YELLOW_CANDLE, 3, true);
        canvas.set(cx, standY, cz - 3, decor.accentBlock());
        canvas.set(cx, standY + 1, cz - 3, decor.poolLight());
        canvas.set(minX, standY, maxZ, Blocks.ANVIL);
        canvas.placeJar(maxX, standY, maxZ);
        canvas.placeJar(minX, standY, minZ);
    }

    private static LocalCondition weighted(BlockPos socket) {
        return LocalCondition.weightSocket(socket.getX(), socket.getY(), socket.getZ(), false);
    }

    private static void placeRaisedSocket(PuzzleChamberCanvas canvas, BlockPos socket, Palette palette) {
        int x = socket.getX(), floorY = socket.getY() - 1, z = socket.getZ();
        canvas.placeWeightSocket(x, socket.getY(), z, false);
        canvas.air(x, socket.getY() + 1, z);
        canvas.set(x - 1, floorY, z, palette.unbreakableTrim());
        canvas.set(x + 1, floorY, z, palette.unbreakableTrim());
        canvas.set(x, floorY, z - 1, palette.unbreakableTrim());
        canvas.set(x, floorY, z + 1, palette.unbreakableTrim());
    }

    private static void frameGateX(PuzzleChamberCanvas canvas, int x, int y0, int y1, int z0, int z1, Palette palette) {
        canvas.fill(x, y0 - 1, z0 - 1, x, y1 + 1, z1 + 1, palette.unbreakableTrim());
    }

    private static void frameGateZ(PuzzleChamberCanvas canvas, int x0, int x1, int y0, int y1, int z, Palette palette) {
        canvas.fill(x0 - 1, y0 - 1, z, x1 + 1, y1 + 1, z, palette.unbreakableTrim());
    }

    private static void placeStonePathZ(PuzzleChamberCanvas canvas, int cx, int floorY, int z0, int z1, Palette palette) {
        for (int z = z0; z <= z1; z++) {
            canvas.set(cx, floorY, z, palette.unbreakableTrim());
        }
    }

    private static void placeStonePathX(PuzzleChamberCanvas canvas, int x0, int x1, int floorY, int z, Palette palette) {
        for (int x = x0; x <= x1; x++) {
            canvas.set(x, floorY, z, palette.unbreakableTrim());
        }
    }

    private static void placeWallForgeHearthX(PuzzleChamberCanvas canvas, int x, int standY, int cz,
                                              Direction facingIn, Palette palette,
                                              OverworldPuzzleChambers.BiomeDecor decor) {
        canvas.set(x, standY, cz - 1, palette.unbreakableTrim());
        canvas.set(x, standY, cz + 1, palette.unbreakableTrim());
        canvas.set(x, standY, cz, decor.poolLight());
        canvas.set(x, standY + 1, cz - 1, palette.pillarBlock());
        canvas.set(x, standY + 1, cz + 1, palette.pillarBlock());
        canvas.set(x, standY + 1, cz, palette.wallFenceBlock());
        canvas.stair(x, standY + 2, cz - 1, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.stair(x, standY + 2, cz, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.stair(x, standY + 2, cz + 1, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.standingLantern(x, standY + 3, cz, palette.lanternBlock());
    }

    private static void placeWallForgeHearthZ(PuzzleChamberCanvas canvas, int cx, int standY, int z,
                                              Direction facingIn, Palette palette,
                                              OverworldPuzzleChambers.BiomeDecor decor) {
        canvas.set(cx - 1, standY, z, palette.unbreakableTrim());
        canvas.set(cx + 1, standY, z, palette.unbreakableTrim());
        canvas.set(cx, standY, z, decor.poolLight());
        canvas.set(cx - 1, standY + 1, z, palette.pillarBlock());
        canvas.set(cx + 1, standY + 1, z, palette.pillarBlock());
        canvas.set(cx, standY + 1, z, palette.wallFenceBlock());
        canvas.stair(cx - 1, standY + 2, z, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.stair(cx, standY + 2, z, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.stair(cx + 1, standY + 2, z, palette.stairBlock(), facingIn.getOpposite(), Half.TOP);
        canvas.standingLantern(cx, standY + 3, z, palette.lanternBlock());
    }

    private static void placeSupplyCorner(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                          OverworldPuzzleChambers.BiomeDecor decor, Palette palette) {
        canvas.set(x, standY, z, decor.crateBlock());
        canvas.placeJar(x + 1, standY, z);
        canvas.placeJar(x, standY, z + 1);
        canvas.standingLantern(x, standY + 1, z, palette.lanternBlock());
    }
}
