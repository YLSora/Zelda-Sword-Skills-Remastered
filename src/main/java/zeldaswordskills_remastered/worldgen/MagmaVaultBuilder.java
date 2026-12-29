package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.List;

/**
 * Three ascending mirrored forges. The first teaches the shuttered anvil and the
 * second routes its casting floor around a three-outlet furnace.
 * The last floor shifts ash between two galleries above a buried vault.
 */
public final class MagmaVaultBuilder {
    private static final int RUSTY_PEG_TARGET = 3;

    // -------------------------------------------------------------------------
    // Shared 3-floor vertical coordinates (31 x 33 x 31, floor delta = 10)
    // -------------------------------------------------------------------------
    public static final int OUTER_FLOOR_Y = 0;
    public static final int F1_SUB_Y = 1;
    public static final int F1_FLOOR_Y = 2;
    public static final int F1_STAND_Y = 3;
    public static final int F1_CEIL_Y = 10;

    public static final int F2_SUB_Y = 11;
    public static final int F2_FLOOR_Y = 12;
    public static final int F2_STAND_Y = 13;
    public static final int F2_CEIL_Y = 20;

    public static final int F3_SUB_Y = 21;
    public static final int F3_FLOOR_Y = 22;
    public static final int F3_STAND_Y = 23;
    public static final int ROOF_Y = 31;
    public static final int OUTER_ROOF_Y = 32;

    // -------------------------------------------------------------------------
    // Variant 0 ("Basalt Crucible Forge") Public Anchor Constants
    // -------------------------------------------------------------------------
    public static final BlockPos V0_F1_QUAKE_CORE = new BlockPos(6, F1_STAND_Y, 14);
    public static final BlockPos V0_F1_PEG_CAP = new BlockPos(22, F1_STAND_Y + 1, 14);
    public static final BlockPos V0_F1_RUSTY_PEG = new BlockPos(22, F1_STAND_Y, 14);
    public static final BlockPos V0_F1_KEY_CTRL = new BlockPos(15, F1_FLOOR_Y, 14);
    public static final BlockPos V0_F1_KEY_CHEST = V0_F1_KEY_CTRL.above();
    public static final BlockPos V0_F1_KEY_SOCKET = new BlockPos(12, F1_STAND_Y, 19);
    public static final BlockPos V0_F1_CRYSTAL = new BlockPos(3, F1_STAND_Y + 1, 14);
    public static final BlockPos V0_F1_DOOR = new BlockPos(15, F1_STAND_Y, 21);

    // -------------------------------------------------------------------------
    // Variant 1 ("Caldera Keep Foundry") Public Anchor Constants
    // -------------------------------------------------------------------------
    public static final BlockPos V1_F1_QUAKE_CORE = new BlockPos(24, F1_STAND_Y, 14);
    public static final BlockPos V1_F1_PEG_CAP = new BlockPos(8, F1_STAND_Y + 1, 14);
    public static final BlockPos V1_F1_RUSTY_PEG = new BlockPos(8, F1_STAND_Y, 14);
    public static final BlockPos V1_F1_KEY_CTRL = new BlockPos(15, F1_FLOOR_Y, 14);
    public static final BlockPos V1_F1_KEY_CHEST = V1_F1_KEY_CTRL.above();
    public static final BlockPos V1_F1_KEY_SOCKET = new BlockPos(18, F1_STAND_Y, 19);
    public static final BlockPos V1_F1_CRYSTAL = new BlockPos(27, F1_STAND_Y + 1, 14);
    public static final BlockPos V1_F1_DOOR = new BlockPos(15, F1_STAND_Y, 21);

    private MagmaVaultBuilder() {}

    static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant, Palette palette) {
        boolean mirrored = Math.floorMod(variant, 2) == 1;
        Palette forest = Palette.warpedForest();
        buildBaseEnvelope(canvas, forest, palette);
        buildFloor1(canvas, mirrored, forest);
        buildFloor2(canvas, mirrored, palette);
        new MagmaVaultAshfall(canvas, Palette.fortressHammer(), mirrored).build(theme);
        buildStairwells(canvas, mirrored, forest, palette);
        // Monumental sealed Nether cavern entrance portal on z = 0..2 opening into F1 North Vestibule
        NetherPuzzleChambers.buildSealedNetherPortal(canvas, F1_FLOOR_Y, palette, palette.unbreakableWall());
    }

    /**
     * Constructs the 100% unbreakable 31x33x31 outer shell, solid unbreakable subfloor decks
     * ({@code y = 1, 11, 21}), and three cathedral floor shells (F1: 2..10, F2: 12..20, F3: 22..31).
     */
    private static void buildBaseEnvelope(PuzzleChamberCanvas canvas, Palette forest, Palette palette) {
        canvas.buildProtectedBox(0, OUTER_FLOOR_Y, 0, 30, OUTER_ROOF_Y, 30, palette);

        canvas.fillUnbreakable(1, F1_SUB_Y, 1, 29, F1_SUB_Y, 29, forest);
        canvas.buildUnbreakableRoom(1, F1_FLOOR_Y, 1, 29, F1_CEIL_Y, 29, forest);

        canvas.fillUnbreakable(1, F2_SUB_Y, 1, 29, F2_SUB_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, F2_FLOOR_Y, 1, 29, F2_CEIL_Y, 29, palette);

        canvas.fillUnbreakable(1, F3_SUB_Y, 1, 29, F3_SUB_Y, 29, palette);
        canvas.buildUnbreakableRoom(1, F3_FLOOR_Y, 1, 29, ROOF_Y, 29, Palette.fortressHammer());
    }

    // =========================================================================
    // FLOOR F1: WARPED FOREST, RUSTY PEG, CRYSTAL AND HEAVY STONE
    // =========================================================================

    private static void buildFloor1(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette) {
        // Full-height unbreakable divider at z = 21 separating F1 Arena (z=2..20) from South Gallery (z=22..28)
        canvas.buildUnbreakableDividerZ(2, F1_SUB_Y, 21, 28, F1_CEIL_Y, palette);

        // Floor stone inlays first (zero carpets, never overwriting sockets or keystones!)
        placeStonePathZ(canvas, 15, F1_FLOOR_Y, 3, 20, palette);
        placeStonePathX(canvas, 9, 21, F1_FLOOR_Y, 14, palette);

        // --- North Portal Vestibule (z = 2..8) with flanking recessed lava troughs ---
        carveRecessedLavaTrough(canvas, 2, 4, 3, 7, F1_SUB_Y, F1_FLOOR_Y);
        carveRecessedLavaTrough(canvas, 26, 28, 3, 7, F1_SUB_Y, F1_FLOOR_Y);
        for (int z = 3; z <= 7; z++) {
            canvas.set(5, F1_FLOOR_Y, z, palette.unbreakableTrim());
            canvas.set(25, F1_FLOOR_Y, z, palette.unbreakableTrim());
            canvas.set(5, F1_STAND_Y, z, palette.wallFenceBlock());
            canvas.set(25, F1_STAND_Y, z, palette.wallFenceBlock());
        }
        canvas.standingLantern(5, F1_STAND_Y + 1, 3, palette.lanternBlock());
        canvas.standingLantern(5, F1_STAND_Y + 1, 7, palette.lanternBlock());
        canvas.standingLantern(25, F1_STAND_Y + 1, 3, palette.lanternBlock());
        canvas.standingLantern(25, F1_STAND_Y + 1, 7, palette.lanternBlock());

        int gossipX = mirrored ? 18 : 12;
        canvas.set(gossipX, F1_FLOOR_Y, 5, palette.unbreakableTrim());
        canvas.placeGossipStone(gossipX, F1_STAND_Y, 5, NetherPuzzleChambers.HINT_MAGMA);
        canvas.placeJar(mirrored ? 12 : 18, F1_STAND_Y, 5);
        canvas.placeJar(7, F1_STAND_Y, 3);
        canvas.placeJar(23, F1_STAND_Y, 3);

        // --- Flank A: 6-Face Unbreakable Crimson Quake Chamber (West in v0, East in v1) ---
        BlockPos quakeCore = mirrored ? V1_F1_QUAKE_CORE : V0_F1_QUAKE_CORE;
        if (!mirrored) {
            buildCrimsonQuakeChamberX(canvas, 2, 8, 10, 18, 8, 13, 15,
                    F1_FLOOR_Y, F1_CEIL_Y, quakeCore, palette);
        } else {
            buildCrimsonQuakeChamberX(canvas, 22, 28, 10, 18, 22, 13, 15,
                    F1_FLOOR_Y, F1_CEIL_Y, quakeCore, palette);
        }

        // --- Flank B: Gated rusty peg (East in v0, West in v1) ---
        BlockPos rustyPeg = mirrored ? V1_F1_RUSTY_PEG : V0_F1_RUSTY_PEG;
        BlockPos pegCap = mirrored ? V1_F1_PEG_CAP : V0_F1_PEG_CAP;
        if (!mirrored) {
            buildRustyPegShrineX(canvas, 22, 28, 10, 18, 14, Direction.WEST,
                    F1_FLOOR_Y, F1_CEIL_Y, rustyPeg, pegCap, palette);
        } else {
            buildRustyPegShrineX(canvas, 2, 8, 10, 18, 14, Direction.EAST,
                    F1_FLOOR_Y, F1_CEIL_Y, rustyPeg, pegCap, palette);
        }

        // Breaking the quake pillar through the red glass uncovers the opposite anvil.
        canvas.placePuzzleController(quakeCore.getX(), F1_SUB_Y, quakeCore.getZ(),
                List.of(LocalCondition.blockAir(quakeCore.getX(), quakeCore.getY(), quakeCore.getZ())),
                List.of(LocalAction.openGate(pegCap.getX(), pegCap.getY(), pegCap.getZ(),
                        pegCap.getX(), pegCap.getY(), pegCap.getZ())), false, true);

        // The controller under the crystal keeps it dormant until the first full stroke opens the slit.
        BlockPos crystal = mirrored ? V1_F1_CRYSTAL : V0_F1_CRYSTAL;
        int glassX = mirrored ? 22 : 8;
        canvas.placePuzzleGate(glassX, 4, 14, glassX, 4, 14, false);
        canvas.placeCrystalSwitch(crystal.getX(), crystal.getY(), crystal.getZ(), false);
        canvas.set(glassX, 6, 14, Blocks.GILDED_BLACKSTONE);
        canvas.placePuzzleController(crystal.getX(), crystal.getY() - 1, crystal.getZ(),
                List.of(LocalCondition.gateOpen(pegCap.getX(), pegCap.getY(), pegCap.getZ()),
                        LocalCondition.pegExact(rustyPeg.getX(), rustyPeg.getY(), 14, RUSTY_PEG_TARGET)),
                List.of(LocalAction.openGate(glassX, 4, 14, glassX, 4, 14)), false, true);

        // Clear the shutter completely so the carried stone can occupy the cell above the socket.
        BlockPos socket = mirrored ? V1_F1_KEY_SOCKET : V0_F1_KEY_SOCKET;
        int sx = socket.getX(), sy = socket.getY(), sz = socket.getZ();
        canvas.placeWeightSocket(sx, sy, sz, false);
        canvas.placePuzzleGate(sx, sy + 1, sz, sx, sy + 1, sz, false);
        canvas.placePuzzleController(sx, F1_FLOOR_Y, sz,
                List.of(LocalCondition.gateOpen(glassX, 4, 14),
                        LocalCondition.crystal(crystal.getX(), crystal.getY(), crystal.getZ(), true)),
                List.of(LocalAction.clearVolume(sx, sy + 1, sz, sx, sy + 1, sz)), false, true);

        int stoneX = 30 - sx;
        canvas.set(stoneX, F1_FLOOR_Y, sz, Blocks.GILDED_BLACKSTONE);
        canvas.set(stoneX, F1_STAND_Y, sz, ZSSRegistries.HEAVY_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.Heavy.PUZZLE_STONE, true).setValue(MechanismBlocks.Heavy.FORGE_WEIGHT, 1));

        BlockPos keyCtrl = mirrored ? V1_F1_KEY_CTRL : V0_F1_KEY_CTRL;
        BlockPos keyChest = mirrored ? V1_F1_KEY_CHEST : V0_F1_KEY_CHEST;
        frameFloorSocket(canvas, keyCtrl.getX(), F1_FLOOR_Y, keyCtrl.getZ(), palette);
        canvas.placePuzzleController(keyCtrl.getX(), keyCtrl.getY(), keyCtrl.getZ(),
                List.of(LocalCondition.controllerTriggered(sx, F1_FLOOR_Y, sz),
                        LocalCondition.weightSocket(sx, sy, sz, true)),
                List.of(LocalAction.spawnKeyChest(keyChest.getX(), keyChest.getY(), keyChest.getZ(), Direction.NORTH)),
                false, false);

        // --- Small-Key-only F1 -> F2 dungeon_iron_door at (15, 3, 21) ---
        BlockPos door = mirrored ? V1_F1_DOOR : V0_F1_DOOR;
        canvas.placeDungeonIronDoor(door.getX(), door.getY(), door.getZ(), Direction.NORTH, palette);

        // --- Warped stems, canopy ribs and soul lanterns ---
        canvas.archRibX(6, 24, F1_CEIL_Y - 1, 6, palette);
        canvas.archRibX(9, 21, F1_CEIL_Y - 1, 11, palette);
        canvas.archRibX(9, 21, F1_CEIL_Y - 1, 17, palette);
        var stem = ZSSRegistries.SECRET_STONE_WARPED_STEM.get().defaultBlockState()
                .setValue(MechanismBlocks.SecretStone.UNBREAKABLE, true);
        for (int x : new int[]{11, 19}) {
            canvas.set(x, F1_STAND_Y, 8, palette.unbreakableTrim());
            canvas.fill(x, F1_STAND_Y + 1, 8, x, F1_CEIL_Y - 2, 8, stem);
            canvas.set(x, F1_CEIL_Y - 1, 8, palette.unbreakableTrim());
        }
        for (int x : new int[]{8, 22}) {
            for (int z : new int[]{10, 18}) {
                canvas.fill(x, F1_STAND_Y + 1, z, x, F1_CEIL_Y - 2, z, stem);
            }
        }
        for (int x : new int[]{13, 17}) {
            canvas.fill(x, F1_STAND_Y + 1, 21, x, F1_CEIL_Y - 2, 21, stem);
        }
        canvas.hangingLantern(15, F1_CEIL_Y - 1, 1, 6, palette.lanternBlock());
        canvas.hangingLantern(15, F1_CEIL_Y - 1, 1, 14, palette.lanternBlock());
        canvas.hangingLantern(11, F1_CEIL_Y - 1, 1, 18, palette.lanternBlock());
        canvas.hangingLantern(19, F1_CEIL_Y - 1, 1, 18, palette.lanternBlock());
        canvas.standingLantern(13, F1_STAND_Y, 20, palette.lanternBlock());
        canvas.standingLantern(17, F1_STAND_Y, 20, palette.lanternBlock());

        // Lead straight from the key door to the lower entrance of the spiral stairs.
        if (mirrored) {
            canvas.fillUnbreakable(19, F1_STAND_Y, 22, 28, F1_CEIL_Y - 1, 28, palette);
            placeStonePathX(canvas, 4, 15, F1_FLOOR_Y, 22, palette);
            canvas.archRibX(8, 18, F1_CEIL_Y - 1, 25, palette);
        } else {
            canvas.fillUnbreakable(2, F1_STAND_Y, 22, 11, F1_CEIL_Y - 1, 28, palette);
            placeStonePathZ(canvas, 15, F1_FLOOR_Y, 22, 24, palette);
            placeStonePathX(canvas, 15, 22, F1_FLOOR_Y, 24, palette);
            canvas.archRibX(12, 22, F1_CEIL_Y - 1, 25, palette);
        }
        canvas.hangingLantern(15, F1_CEIL_Y - 1, 1, 25, palette.lanternBlock());
        growWarpedForest(canvas, mirrored, palette);
    }

    private static void growWarpedForest(PuzzleChamberCanvas c, boolean mirrored, Palette forest) {
        // Beds run from the lava rails to the two stems. Leave the jars, gossip
        // stone and the straight approach down the middle on their original tiles.
        plantBed(c, 6, 4,
                "r.",
                ".fs",
                " s.  .",
                "   .rf.",
                "  rf. s",
                "  .s.r.",
                "   .s");
        plantBed(c, 18, 4,
                "     .f",
                "    .rs",
                "  . s.",
                " .r..",
                "s f.r",
                ".sr. ..",
                "   .");
        plantBed(c, 2, 8, ".rs", "fr..s");
        plantBed(c, 24, 8, "  .fr", ".sr.s");
        // The whole cross aisle between the two shrines stays clear, including
        // the peg gauges. Stop short of both possible positions of the weight.
        plantBed(c, 2, 19, "sr..  .", "rf.s.rfs");
        plantBed(c, 21, 19, "  .fr.s.", ".rs.. rf");
        plantBed(c, mirrored ? 9 : 13, 26, " .s     .", " rf.  sr.", "..rfs. fr");

        // Irregular caps around the original pillars. Keep the decorative
        // shroomlights overhead, well apart from the eye-level peg markers.
        var cap = forest.unbreakableTrim();
        for (int x : new int[]{11, 19}) {
            int outward = x < 15 ? -1 : 1;
            c.fill(x - 2, 9, 7, x + 2, 9, 9, cap);
            c.fill(x - 1, 8, 7, x + 1, 8, 7, cap);
            c.fill(x - 2, 8, 8, x - 1, 8, 9, cap);
            c.fill(x + 1, 8, 8, x + 2, 8, 9, cap);
            c.set(x + 3 * outward, 9, 8, cap);
            c.set(x + 2 * outward, 7, 9, cap);
            c.set(x - outward, 8, 7, Blocks.SHROOMLIGHT);
            c.set(x + outward, 7, 9, Blocks.SHROOMLIGHT);
            c.set(x + outward, 7, 8, cap);
        }
        // Fungi spilling over the lintels at the back of the hall and gallery.
        for (int x : new int[]{6, 24}) {
            c.fill(x - 2, 8, 19, x + 2, 9, 20, cap);
            c.set(x, 7, 19, Blocks.SHROOMLIGHT);
            c.set(x - 1, 7, 19, cap);
            c.set(x + 1, 7, 20, cap);
        }
        c.fill(9, 9, 20, 14, 9, 20, cap);
        c.fill(10, 8, 19, 13, 8, 20, cap);
        c.set(12, 7, 20, Blocks.SHROOMLIGHT);
        c.set(11, 7, 20, cap);
        c.fill(16, 9, 19, 20, 9, 20, cap);
        c.fill(17, 8, 20, 19, 8, 20, cap);
        c.set(18, 8, 19, Blocks.SHROOMLIGHT);
        c.set(19, 7, 20, cap);
        int grove = mirrored ? 12 : 18;
        c.fill(grove - 2, 8, 27, grove + 2, 9, 28, cap);
        c.set(grove, 7, 27, Blocks.SHROOMLIGHT);
        c.set(grove + 1, 7, 27, cap);
    }

    // Each row advances one block south. Spaces keep the floor, dots expose
    // bare nylium, and the other cells carry roots, fungi or sprouts.
    private static void plantBed(PuzzleChamberCanvas c, int x, int z, String... rows) {
        var soil = ZSSRegistries.SECRET_STONE_WARPED_NYLIUM.get().defaultBlockState()
                .setValue(MechanismBlocks.SecretStone.UNBREAKABLE, true);
        for (int dz = 0; dz < rows.length; dz++) {
            for (int dx = 0; dx < rows[dz].length(); dx++) {
                char tile = rows[dz].charAt(dx);
                if (tile == ' ') continue;
                c.set(x + dx, F1_FLOOR_Y, z + dz, soil);
                if (tile == '.') continue;
                c.set(x + dx, F1_STAND_Y, z + dz, switch (tile) {
                    case 'r' -> Blocks.WARPED_ROOTS;
                    case 'f' -> Blocks.WARPED_FUNGUS;
                    case 's' -> Blocks.NETHER_SPROUTS;
                    default -> throw new IllegalArgumentException("Unknown plant " + tile);
                });
            }
        }
    }

    private static void buildFloor2(PuzzleChamberCanvas canvas, boolean mirrored, Palette palette) {
        new MagmaVaultCounterweight(canvas, palette, mirrored).build();
    }

    /**
     * Builds a 6-face unbreakable crimson viewing vault using 100% indestructible
     * {@link ZSSRegistries#SEALED_RED_GLASS} (zero mineable stained glass!) housing a monumental
     * 3-tall {@code QUAKE_STONE} pillar. Only the Quake Medallion resonates through this casing.
     */
    private static void buildCrimsonQuakeChamberX(PuzzleChamberCanvas canvas,
                                                  int minX, int maxX, int minZ, int maxZ,
                                                  int glassX, int glassMinZ, int glassMaxZ,
                                                  int floorY, int ceilY,
                                                  BlockPos quakeCore, Palette palette) {
        int standY = floorY + 1;
        int roomMinX = (glassX == minX) ? minX : Math.max(1, minX - 1);
        int roomMaxX = (glassX == maxX) ? maxX : Math.min(29, maxX + 1);
        canvas.buildUnbreakableRoom(roomMinX, floorY, minZ, roomMaxX, ceilY, maxZ, palette);

        frameGateX(canvas, glassX, standY, standY + 2, glassMinZ, glassMaxZ, palette);
        for (int y = standY; y <= standY + 2; y++) {
            for (int z = glassMinZ; z <= glassMaxZ; z++) {
                canvas.placeSealedRedGlass(glassX, y, z);
            }
        }

        // 3-tall QUAKE_STONE pillar rooted at quakeCore
        canvas.set(quakeCore.getX(), floorY, quakeCore.getZ(), Blocks.GILDED_BLACKSTONE);
        for (int dy = 0; dy <= 2; dy++) {
            canvas.set(quakeCore.getX(), quakeCore.getY() + dy, quakeCore.getZ(),
                    ZSSRegistries.QUAKE_STONE.get().defaultBlockState().setValue(MechanismBlocks.QuakeStone.MEDALLION_ONLY, true));
        }
        int lanternX = (roomMinX + roomMaxX) / 2;
        canvas.hangingLantern(lanternX, ceilY - 1, 1, quakeCore.getZ(), palette.lanternBlock());
    }

    /**
     * Builds the F1 gated rusty peg shrine with matching height markers on each side.
     */
    private static void buildRustyPegShrineX(PuzzleChamberCanvas canvas,
                                             int minX, int maxX, int minZ, int maxZ, int centerZ,
                                             Direction faceDir, int floorY, int ceilY,
                                             BlockPos rustyPeg, BlockPos pegCap, Palette palette) {
        int standY = floorY + 1;
        int faceX = (faceDir == Direction.WEST) ? minX : maxX;

        canvas.fillUnbreakable(minX, floorY, minZ, maxX, ceilY, maxZ, palette);

        // Recessed central forge shrine with a single shutter above the striking face.
        frameGateX(canvas, faceX, standY, standY + 2, centerZ, centerZ, palette);
        canvas.fillAir(faceX, standY, centerZ, faceX, standY + 3, centerZ);
        canvas.set(faceX, standY + 4, centerZ, Blocks.GILDED_BLACKSTONE);

        canvas.set(rustyPeg.getX(), floorY, rustyPeg.getZ(), Blocks.GILDED_BLACKSTONE);
        canvas.placePeg(rustyPeg.getX(), rustyPeg.getY(), rustyPeg.getZ(), ZSSRegistries.PEG_RUSTY.get(), 0);
        canvas.placePuzzleGate(pegCap.getX(), pegCap.getY(), pegCap.getZ(),
                pegCap.getX(), pegCap.getY(), pegCap.getZ(), false);
        canvas.air(pegCap.getX(), pegCap.getY() + 1, pegCap.getZ());

        // Flanking ornamental lava-glow niches.
        for (int z : new int[]{minZ + 1, maxZ - 1}) {
            int backX = faceX - faceDir.getStepX();
            canvas.set(backX, standY, z, Blocks.LAVA);
            canvas.set(backX, standY + 1, z, Blocks.LAVA);
            canvas.placeSealedRedGlass(faceX, standY, z);
            canvas.placeSealedRedGlass(faceX, standY + 1, z);
            canvas.set(faceX, standY + 2, z, Blocks.CRYING_OBSIDIAN);
        }
        canvas.inlayPegHeight(faceX, standY, centerZ - 2, RUSTY_PEG_TARGET, Blocks.SHROOMLIGHT);
        canvas.inlayPegHeight(faceX, standY, centerZ + 2, RUSTY_PEG_TARGET, Blocks.SHROOMLIGHT);
    }

    private static void buildStairwells(PuzzleChamberCanvas canvas, boolean mirrored, Palette forest, Palette palette) {
        if (!mirrored) {
            // F1 -> F2 Sealed Spiral Stairwell at SE (25, 25; delta = 10)
            buildAscendingStairwell(canvas, 25, 25, F1_FLOOR_Y, F2_FLOOR_Y,
                    Direction.WEST, Direction.WEST, forest, palette);
            canvas.fillUnbreakable(28, F1_FLOOR_Y, 22, 28, F1_CEIL_Y - 1, 28, forest);
            canvas.fillUnbreakable(23, F1_FLOOR_Y, 28, 28, F1_CEIL_Y - 1, 28, forest);
            canvas.fillUnbreakable(28, F2_FLOOR_Y, 23, 28, F2_CEIL_Y - 1, 28, palette);
            canvas.fillUnbreakable(23, F2_FLOOR_Y, 28, 28, F2_CEIL_Y - 1, 28, palette);

            // F2 -> F3 Sealed Spiral Stairwell at NW (5, 5; delta = 10)
            buildAscendingStairwell(canvas, 5, 5, F2_FLOOR_Y, F3_FLOOR_Y,
                    Direction.SOUTH, Direction.SOUTH, palette, palette);
            canvas.fillUnbreakable(2, F2_FLOOR_Y, 2, 2, F2_CEIL_Y - 1, 7, palette);
            canvas.fillUnbreakable(2, F2_FLOOR_Y, 2, 7, F2_CEIL_Y - 1, 2, palette);
            canvas.fillUnbreakable(2, F3_FLOOR_Y, 2, 2, ROOF_Y - 1, 7, palette);
            canvas.fillUnbreakable(2, F3_FLOOR_Y, 2, 8, ROOF_Y - 1, 2, palette);
            canvas.fillUnbreakable(8, F3_FLOOR_Y, 2, 8, ROOF_Y - 1, 7, palette);
        } else {
            // F1 -> F2 Sealed Spiral Stairwell at SW (5, 25; delta = 10)
            buildAscendingStairwell(canvas, 5, 25, F1_FLOOR_Y, F2_FLOOR_Y,
                    Direction.NORTH, Direction.EAST, forest, palette);
            canvas.fillUnbreakable(2, F1_FLOOR_Y, 22, 2, F1_CEIL_Y - 1, 28, forest);
            canvas.fillUnbreakable(2, F1_FLOOR_Y, 28, 7, F1_CEIL_Y - 1, 28, forest);
            canvas.fillUnbreakable(2, F2_FLOOR_Y, 23, 2, F2_CEIL_Y - 1, 28, palette);
            canvas.fillUnbreakable(2, F2_FLOOR_Y, 28, 7, F2_CEIL_Y - 1, 28, palette);

            // F2 -> F3 Sealed Spiral Stairwell at NE (25, 5; delta = 10)
            buildAscendingStairwell(canvas, 25, 5, F2_FLOOR_Y, F3_FLOOR_Y,
                    Direction.WEST, Direction.SOUTH, palette, palette);
            canvas.fillUnbreakable(28, F2_FLOOR_Y, 2, 28, F2_CEIL_Y - 1, 7, palette);
            canvas.fillUnbreakable(23, F2_FLOOR_Y, 2, 28, F2_CEIL_Y - 1, 2, palette);
            canvas.fillUnbreakable(28, F3_FLOOR_Y, 2, 28, ROOF_Y - 1, 7, palette);
            canvas.fillUnbreakable(22, F3_FLOOR_Y, 2, 28, ROOF_Y - 1, 2, palette);
            canvas.fillUnbreakable(22, F3_FLOOR_Y, 2, 22, ROOF_Y - 1, 7, palette);
        }
    }

    /**
     * Builds a 5x5 100% unbreakable ascending spiral stairwell ({@code delta = 10}, step 9 landing at
     * {@code (+1, -1)} at {@code topFloorY}) with guaranteed {@code >= 3} blocks headroom everywhere,
     * flush top walk-off landing tiles, and protective upper wall parapets on all non-exit sides.
     */
    private static void buildAscendingStairwell(PuzzleChamberCanvas canvas, int cx, int cz,
                                                int bottomFloorY, int topFloorY,
                                                Direction bottomEntryDir, Direction topExitDir,
                                                Palette entry, Palette palette) {
        canvas.buildUnbreakableSpiralStairwell(cx, cz, bottomFloorY, topFloorY, entry, palette);
        var torch = entry.lanternBlock() == Blocks.SOUL_LANTERN ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH;

        switch (bottomEntryDir) {
            case WEST -> {
                canvas.fillAir(cx - 2, bottomFloorY + 1, cz - 1, cx - 2, bottomFloorY + 4, cz - 1);
                canvas.set(cx - 2, bottomFloorY + 5, cz - 1, entry.unbreakableTrim());
                canvas.wallTorch(cx - 3, bottomFloorY + 3, cz - 2, torch, Direction.WEST);
                canvas.wallTorch(cx - 3, bottomFloorY + 3, cz, torch, Direction.WEST);
            }
            case NORTH -> {
                canvas.fillAir(cx - 1, bottomFloorY + 1, cz - 2, cx - 1, bottomFloorY + 4, cz - 2);
                canvas.set(cx - 1, bottomFloorY + 5, cz - 2, entry.unbreakableTrim());
                canvas.wallTorch(cx - 2, bottomFloorY + 3, cz - 3, torch, Direction.NORTH);
                canvas.wallTorch(cx, bottomFloorY + 3, cz - 3, torch, Direction.NORTH);
            }
            case SOUTH -> {
                canvas.fillAir(cx - 1, bottomFloorY + 1, cz + 2, cx - 1, bottomFloorY + 4, cz + 2);
                canvas.set(cx - 1, bottomFloorY + 5, cz + 2, entry.unbreakableTrim());
                canvas.wallTorch(cx - 2, bottomFloorY + 3, cz + 3, torch, Direction.SOUTH);
                canvas.wallTorch(cx, bottomFloorY + 3, cz + 3, torch, Direction.SOUTH);
            }
            default -> {
                canvas.fillAir(cx + 2, bottomFloorY + 1, cz - 1, cx + 2, bottomFloorY + 4, cz - 1);
                canvas.set(cx + 2, bottomFloorY + 5, cz - 1, entry.unbreakableTrim());
            }
        }

        // Flush top walk-off landing tiles from step 9 (+1, -1) clockwise toward topExitDir (never capping (0, -1)!)
        switch (topExitDir) {
            case EAST -> canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
            case SOUTH -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
            }
            case WEST -> {
                canvas.set(cx + 1, topFloorY, cz, palette.unbreakableFloor());
                canvas.set(cx + 1, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx, topFloorY, cz + 1, palette.unbreakableFloor());
                canvas.set(cx - 1, topFloorY, cz + 1, palette.unbreakableFloor());
            }
            default -> {
                // NORTH exits directly from (+1, -1)
            }
        }

        canvas.set(cx, topFloorY + 1, cz, palette.unbreakableTrim());
        canvas.standingLantern(cx, topFloorY + 2, cz, palette.lanternBlock());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                boolean exitOpening = switch (topExitDir) {
                    case WEST -> dx == -2 && dz == 1;
                    case EAST -> dx == 2 && (dz == -1 || dz == 0);
                    case SOUTH -> dz == 2 && dx == 1;
                    case NORTH -> dz == -2 && dx == 1;
                    default -> false;
                };
                if (!exitOpening) {
                    canvas.set(cx + dx, topFloorY + 1, cz + dz, palette.wallFenceBlock());
                } else {
                    canvas.air(cx + dx, topFloorY + 1, cz + dz);
                }
            }
        }
    }

    private static void carveRecessedLavaTrough(PuzzleChamberCanvas canvas, int x0, int x1, int z0, int z1,
                                                int lavaY, int floorY) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                canvas.set(x, lavaY, z, Blocks.LAVA);
                canvas.air(x, floorY, z);
            }
        }
    }

    private static void frameFloorSocket(PuzzleChamberCanvas canvas, int x, int floorY, int z, Palette palette) {
        canvas.set(x - 1, floorY, z, palette.unbreakableTrim());
        canvas.set(x + 1, floorY, z, palette.unbreakableTrim());
        canvas.set(x, floorY, z - 1, palette.unbreakableTrim());
        canvas.set(x, floorY, z + 1, palette.unbreakableTrim());
    }

    private static void frameGateX(PuzzleChamberCanvas canvas, int x, int y0, int y1, int z0, int z1, Palette palette) {
        canvas.fill(x, y0 - 1, z0 - 1, x, y1 + 1, z1 + 1, palette.unbreakableTrim());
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
}
