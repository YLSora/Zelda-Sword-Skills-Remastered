package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.List;

/**
 * Royal Hall crypt. The time gates lead to two independent branches. A weight
 * raises the observatory shutter and opens the lower vault, while the hammer
 * pattern admits the player to its raised firing gallery. Their paths rejoin
 * at the key pedestal. The north sanctuary has a visible main prize and an
 * optional hidden reliquary behind the royal seal.
 */
public final class RoyalCrestCrypt {
    public static final int ORIGIN_OFFSET_X = 93;
    public static final int ORIGIN_OFFSET_Y = -21;
    public static final int ORIGIN_OFFSET_Z = 93;
    public static final int WIDTH = 43;
    public static final int HEIGHT = 32;
    public static final int DEPTH = 37;

    // Vertical band anchors in canvas-local coordinates (ly = 4..20 subterranean; ly = 21..31 castle template)
    private static final int SHELL_MIN_Y = 4;
    private static final int SUBFLOOR_Y = 5;
    private static final int CHANNEL_BED_Y = 6;
    private static final int FLOOR_Y = 7;
    private static final int STAND_Y = 8;
    private static final int BALCONY_FLOOR_Y = 10;
    private static final int BALCONY_STAND_Y = 11;
    private static final int MID_LANDING_Y = 15;
    private static final int CEILING_Y = 18;
    private static final int SHELL_MAX_Y = 20;
    private static final int HALL_FLOOR_Y = 30;
    private static final int HALL_STAND_Y = 31;

    /**
     * Standing launch tile to target block 3D sightline (castle-relative coordinates) for
     * {@code level.clip(ClipContext)} verification in automated GameTests.
     */
    public record Sightline(String name, BlockPos fromStand, BlockPos toTarget) {}

    // =========================================================================
    // Castle-relative public BlockPos anchor constants (offset from castleOrigin)
    // =========================================================================

    // Castle Throne Room 2x2 TIME_BLOCK[ETHEREAL=false] entrance hatch (ty = 9)
    public static final BlockPos HATCH_MIN = castlePos(14, HALL_FLOOR_Y, 20);           // (107, 9, 113)
    public static final BlockPos HATCH_MAX = castlePos(15, HALL_FLOOR_Y, 21);           // (108, 9, 114)
    public static final BlockPos CASTLE_HATCH_CENTER = HATCH_MIN;                       // (107, 9, 113)
    public static final BlockPos HATCH_TIME_BLOCK = HATCH_MIN;                          // (107, 9, 113)

    // Dynamic 2-Phase Song of Time Royal Labyrinth (6 x 1x2 vertical TIME_BLOCK portals = 12 interior blocks)
    public static final BlockPos TIME_GATE_SOUTH_ENTRY = castlePos(14, STAND_Y, 21);    // (107, -13, 114) Phase B (ETHEREAL=true)
    public static final BlockPos TIME_GATE_HUB_WEST = castlePos(11, STAND_Y, 19);       // (104, -13, 112) Phase B (ETHEREAL=true)
    public static final BlockPos TIME_GATE_ATRIUM_EAST = castlePos(17, STAND_Y, 14);    // (110, -13, 107) Phase B (ETHEREAL=true)
    public static final BlockPos TIME_GATE_WEST_WING = castlePos(9, STAND_Y, 18);       // (102, -13, 111) Phase A (ETHEREAL=false)
    public static final BlockPos TIME_GATE_HUB_ATRIUM = castlePos(14, STAND_Y, 18);     // (107, -13, 111) Phase A (ETHEREAL=false)
    public static final BlockPos TIME_GATE_WEST_ATRIUM = castlePos(11, STAND_Y, 14);    // (104, -13, 107) Phase A (ETHEREAL=false)
    public static final BlockPos CRYPT_TIME_PHASE_A = TIME_GATE_HUB_ATRIUM;             // (107, -13, 111) ETHEREAL=false
    public static final BlockPos CRYPT_TIME_PHASE_B = TIME_GATE_ATRIUM_EAST;            // (110, -13, 107) ETHEREAL=true
    public static final BlockPos ATRIUM_SONG_STAND = castlePos(14, STAND_Y, 17);        // (107, -13, 110) reaches all 12 TIME_BLOCKs

    // West Relic Wing: Sunken Water Channel + Whip Lever -> PuzzleGate -> 2-High Hookshot Balcony -> LIGHT_BLOCK
    public static final BlockPos WEST_WHIP_STAND = castlePos(9, STAND_Y, 12);           // (102, -13, 105)
    public static final BlockPos WEST_LEVER = castlePos(5, STAND_Y + 1, 12);            // (98, -12, 105) LEVER_GIANT[EAST]
    public static final BlockPos WEST_CTRL = castlePos(4, STAND_Y + 1, 13);             // (97, -12, 106) PUZZLE_CONTROLLER
    public static final BlockPos WEST_GATE_MIN = castlePos(3, BALCONY_STAND_Y, 15);     // (96, -10, 108)
    public static final BlockPos WEST_GATE_MAX = castlePos(3, BALCONY_STAND_Y + 2, 15); // (96, -8, 108)
    public static final BlockPos WEST_GATE = castlePos(3, BALCONY_STAND_Y + 1, 15);     // (96, -9, 108) center of 1x3 PUZZLE_GATE
    public static final BlockPos WEST_HOOK_STAND = castlePos(9, STAND_Y, 15);           // (102, -13, 108)
    public static final BlockPos WEST_HOOK_TARGET = castlePos(2, BALCONY_FLOOR_Y + 2, 15); // (95, -9, 108) 2-high HOOK_TARGET_ALL
    public static final BlockPos WEST_LIGHT_BLOCK = castlePos(3, BALCONY_STAND_Y, 11);  // (96, -10, 104) LIGHT_BLOCK
    public static final BlockPos SPARE_LIGHT_BLOCK = castlePos(2, BALCONY_STAND_Y, 17); // (95, -10, 110) anti-softlock LIGHT_BLOCK
    public static final BlockPos CENTRAL_SOCKET = castlePos(14, FLOOR_Y, 14);           // (107, -14, 107) WEIGHT_SOCKET

    // East Hammer Cloister: three vertical inlays, one directly opposite each peg.
    public static final BlockPos EAST_PEG_0 = castlePos(20, STAND_Y, 16);               // (113, -13, 109) target depth 3
    public static final BlockPos EAST_PEG_1 = castlePos(22, STAND_Y, 16);               // (115, -13, 109) target depth 1
    public static final BlockPos EAST_PEG_2 = castlePos(24, STAND_Y, 16);
    public static final List<BlockPos> EAST_PEGS = List.of(EAST_PEG_0, EAST_PEG_1, EAST_PEG_2);
    public static final int[] EAST_PEG_TARGETS = {3, 1, 2};

    public static final BlockPos OBSERVATORY_GATE = castlePos(27, STAND_Y, 14);
    public static final BlockPos VAULT_GATE = castlePos(20, STAND_Y, 27);
    public static final BlockPos OBSERVATORY_SHUTTER = castlePos(38, BALCONY_STAND_Y + 1, 20);
    public static final BlockPos OBSERVATORY_STAND = castlePos(38, BALCONY_STAND_Y, 16);
    public static final BlockPos OBSERVATORY_CRYSTAL = castlePos(38, BALCONY_STAND_Y + 1, 26);
    public static final BlockPos OBSERVATORY_RETURN = castlePos(31, STAND_Y, 20);
    public static final BlockPos MAIN_KEY_CTRL = castlePos(28, CHANNEL_BED_Y, 23);
    public static final BlockPos KEY_CHEST = castlePos(16, STAND_Y + 1, 32);
    public static final BlockPos ROYAL_REWARD_CHEST = castlePos(14, STAND_Y + 1, 3);
    public static final BlockPos SANCTUM_DOOR = castlePos(14, STAND_Y, 9);              // (107, -13, 102) DUNGEON_IRON_DOOR[NORTH]

    // North Grand Royal Sanctum -> Zelda's Lullaby 2x2 ROYAL_BLOCK Seal & Hidden Royal Reliquary
    public static final BlockPos SANCTUM_LULLABY_STAND = castlePos(9, STAND_Y, 4);      // (102, -13, 97)
    public static final BlockPos INNER_SEAL_MIN = castlePos(8, STAND_Y, 4);             // (101, -13, 97)
    public static final BlockPos INNER_SEAL_MAX = castlePos(8, STAND_Y + 1, 5);         // (101, -12, 98)
    public static final BlockPos ROYAL_SEAL = INNER_SEAL_MIN;                           // (101, -13, 97)
    public static final BlockPos ROYAL_INVISIBLE_CHEST = castlePos(4, STAND_Y, 5);      // (97, -13, 98) CHEST_INVISIBLE (ROYAL_CRYPT)
    public static final BlockPos ROYAL_BONUS_CHEST = castlePos(4, STAND_Y, 3);          // (97, -13, 96) unlocked CHEST (PUZZLE_BONUS_CACHE)

    private RoyalCrestCrypt() {}

    private static BlockPos castlePos(int lx, int ly, int lz) {
        return new BlockPos(ORIGIN_OFFSET_X + lx, ORIGIN_OFFSET_Y + ly, ORIGIN_OFFSET_Z + lz);
    }

    public static BlockPos origin(RoyalCastleSite site) {
        return site.origin().offset(ORIGIN_OFFSET_X, ORIGIN_OFFSET_Y, ORIGIN_OFFSET_Z);
    }

    public static BoundingBox bounds(RoyalCastleSite site) {
        return PuzzleChamberCanvas.rotatedBounds(origin(site), WIDTH, HEIGHT, DEPTH, Rotation.NONE);
    }

    public static boolean contains(RoyalCastleSite site, BlockPos pos) {
        int x = pos.getX() - site.x() - ORIGIN_OFFSET_X;
        int y = pos.getY() - site.y() - ORIGIN_OFFSET_Y;
        int z = pos.getZ() - site.z() - ORIGIN_OFFSET_Z;
        if (x < 0 || x >= WIDTH || z < 0 || z >= DEPTH || y < SHELL_MIN_Y || y > HALL_FLOOR_Y) return false;
        if (y > SHELL_MAX_Y) {
            return isTemplateOverride(x + ORIGIN_OFFSET_X, y + ORIGIN_OFFSET_Y, z + ORIGIN_OFFSET_Z);
        }
        return (x <= 28 && z <= 28) || (y >= FLOOR_Y && y <= CEILING_Y
                && ((x >= 28 && z >= 9) || (x >= 14 && x <= 28 && z >= 28)));
    }

    /** Primary Whip sightline guaranteed unobstructed at initial worldgen (distance = 4.0 <= 8.5). */
    public static List<Sightline> initialSightlines() {
        return List.of(
                new Sightline("west_whip_lever", WEST_WHIP_STAND, WEST_LEVER)
        );
    }

    /** Hookshot sightline once {@link #WEST_GATE} retracts. */
    public static List<Sightline> postTriggerSightlines() {
        return List.of(
                new Sightline("west_hook_balcony", WEST_HOOK_STAND, WEST_HOOK_TARGET)
        );
    }

    /**
     * Exact surgical override mask inside the castle template volume ({@code 0 <= ty < 96}).
     * Every block written at {@code ty >= 0} lies strictly inside this predicate.
     * At {@code ty == 10}, strictly the 4 corner soul-lanterns override template air ({@code skippedAir == 4}).
     */
    public static boolean isTemplateOverride(int tx, int ty, int tz) {
        if (ty == 10) {
            return (tx == 105 || tx == 110) && (tz == 112 || tz == 115);
        }
        if (ty == 9) {
            return tx >= 106 && tx <= 109 && tz >= 112 && tz <= 115;
        }
        if (ty >= 0 && ty <= 8) {
            boolean upperShaft = tx >= 106 && tx <= 109 && ty >= 2 && tz >= 112 && tz <= 116;
            boolean flightOneCorridor = tx >= 98 && tx <= 108 && ty <= 7 && tz >= 116 && tz <= 118;
            return upperShaft || flightOneCorridor;
        }
        return false;
    }

    /**
     * Deterministically carves and furnishes the Royal Crest Crypt beneath {@code site}, clipped to {@code clip}.
     * Safe under any chunk-loading order.
     */
    public static void carve(WorldGenLevel level, BoundingBox clip, RoyalCastleSite site) {
        long seed = (long) site.x() * 31L ^ (long) site.z() * 131L;
        build(level, clip, site.origin(), Rotation.NONE, seed);
    }

    /**
     * Rotation-safe public builder entry point for the single-floor Royal Crest Crypt.
     */
    public static void build(WorldGenLevel level, BoundingBox clip, BlockPos castleOrigin,
                             Rotation rotation, long seed) {
        BlockPos cryptOrigin = castleOrigin.offset(ORIGIN_OFFSET_X, ORIGIN_OFFSET_Y, ORIGIN_OFFSET_Z);
        BoundingBox box = PuzzleChamberCanvas.rotatedBounds(cryptOrigin, WIDTH, HEIGHT, DEPTH, rotation);
        if (!clip.intersects(box)) return;

        PuzzleChamberCanvas canvas = new PuzzleChamberCanvas(
                level, clip, cryptOrigin, WIDTH, DEPTH, rotation, seed);
        Palette palette = Palette.royalCrypt();

        // 1. Structural unbreakable shell, vaulted ceiling, and all single-floor royal chambers
        buildOuterShellAndVault(canvas, palette);
        buildNorthGrandSanctum(canvas, palette);
        buildDynamicPhaseLabyrinthAndVestibule(canvas, palette);
        buildWestRelicWing(canvas, palette);
        buildEastHammerCloister(canvas, palette);
        buildCentralRoyalAtrium(canvas, palette);
        buildObservatory(canvas, palette);
        // 2. Unbreakable 2-flight ceremonial quartz staircase & ty=9 2x2 TIME_BLOCK Castle Hatch
        buildCeremonialStaircaseAndHatch(canvas, palette);
        canvas.placeReturnCircle(12, STAND_Y, 6, canvas.toWorld(14, HALL_STAND_Y, 22));

        // 3. Event-driven PuzzleControllers (placed LAST so no structural pass can overwrite block entities!)
        wireEventControllers(canvas);
    }

    // =========================================================================
    // 1. UNBREAKABLE OUTER SHELL, SOLID FOUNDATION & VAULTED CEILING (ly = 4..20)
    // =========================================================================

    private static void buildOuterShellAndVault(PuzzleChamberCanvas canvas, Palette palette) {
        // Outer 100% unbreakable protective shell (lx = 0,28; lz = 0,28; ly = 4,20)
        canvas.buildProtectedBox(0, SHELL_MIN_Y, 0, 28, SHELL_MAX_Y, 28, palette);

        // Solid unbreakable subfloor foundation (ly = 5..6) & thick unbreakable roof slab (ly = 18..20)
        canvas.fillUnbreakable(1, SUBFLOOR_Y, 1, 27, CHANNEL_BED_Y, 27, palette);
        canvas.fillUnbreakable(1, CEILING_Y, 1, 27, SHELL_MAX_Y, 27, palette);

        // Sealed 100% unbreakable single-floor crypt volume (floor ly=7, vaulted interior ly=8..17, ceiling ly=18)
        canvas.buildUnbreakableRoom(1, FLOOR_Y, 1, 27, CEILING_Y, 27, palette);

        // Regal unbreakable perimeter wall banding (lx = 1, 27; lz = 1, 27; ly = 8..17)
        for (int y = STAND_Y; y <= CEILING_Y - 1; y++) {
            BlockState wallState = (y == STAND_Y || y == STAND_Y + 5 || y == CEILING_Y - 1)
                    ? palette.unbreakableTrim()
                    : palette.unbreakableWall();
            for (int x = 1; x <= 27; x++) {
                canvas.set(x, y, 1, wallState);
                canvas.set(x, y, 27, wallState);
            }
            for (int z = 2; z <= 26; z++) {
                canvas.set(1, y, z, wallState);
                canvas.set(27, y, z, wallState);
            }
        }

        // Ornate unbreakable royal floor stone tiling across lx = 2..26, lz = 2..26 (ly = 7, ZERO carpets!)
        for (int x = 2; x <= 26; x++) {
            for (int z = 2; z <= 26; z++) {
                boolean border = x == 2 || x == 26 || z == 2 || z == 26;
                BlockState floor = border ? palette.unbreakableTrim()
                        : ((x + z) & 1) == 0 ? palette.unbreakableFloor() : palette.unbreakableWall();
                canvas.set(x, FLOOR_Y, z, floor);
            }
        }

        // Coffered 100% unbreakable vaulted ceiling at ly = 18 (backed by solid unbreakable ly = 19..20)
        for (int x = 1; x <= 27; x++) {
            for (int z = 1; z <= 27; z++) {
                boolean majorRib = x == 8 || x == 11 || x == 17 || z == 9 || z == 18 || z == 21;
                BlockState ceil = majorRib ? palette.unbreakableTrim()
                        : ((x + z) & 1) == 0 ? palette.unbreakableFloor() : palette.unbreakableWall();
                canvas.set(x, CEILING_Y, z, ceil);
            }
        }

        // Backlit East wall stained-glass cathedral lancets (backed by solid unbreakable outer shell lx = 28!)
        buildEastWallLancet(canvas, 5, Blocks.PURPLE_STAINED_GLASS);
        buildEastWallLancet(canvas, 14, Blocks.PURPLE_STAINED_GLASS);
        buildEastWallLancet(canvas, 23, Blocks.CYAN_STAINED_GLASS);
    }

    private static void buildEastWallLancet(PuzzleChamberCanvas canvas, int centerZ, Block glassBlock) {
        for (int dz = -1; dz <= 1; dz++) {
            int z = centerZ + dz;
            if (dz == 0) {
                for (int y = STAND_Y + 2; y <= STAND_Y + 5; y++) {
                    canvas.set(27, y, z, Blocks.SEA_LANTERN);
                    canvas.set(26, y, z, glassBlock);
                }
                canvas.set(26, STAND_Y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK);
                canvas.set(26, STAND_Y + 6, z, Blocks.GOLD_BLOCK);
            } else {
                canvas.set(26, STAND_Y + 1, z, Blocks.DEEPSLATE_BRICKS);
                for (int y = STAND_Y + 2; y <= STAND_Y + 5; y++) {
                    canvas.set(26, y, z, Blocks.QUARTZ_PILLAR);
                }
                canvas.stair(26, STAND_Y + 6, z, Blocks.QUARTZ_STAIRS,
                        dz < 0 ? Direction.NORTH : Direction.SOUTH, Half.TOP);
            }
        }
    }

    // =========================================================================
    // 2. NORTH GRAND ROYAL SANCTUM & ZELDA'S LULLABY CREST VAULT (lz = 2..9)
    // =========================================================================

    private static void buildNorthGrandSanctum(PuzzleChamberCanvas canvas, Palette palette) {
        // Full-height 100% unbreakable North Sanctum Divider Wall at lz = 9 (lx = 1..27, ly = 6..18)
        canvas.buildUnbreakableDividerZ(1, CHANNEL_BED_Y, 9, 27, CEILING_Y, palette);
        for (int x = 1; x <= 27; x++) {
            canvas.set(x, FLOOR_Y, 9, palette.unbreakableTrim());
            canvas.set(x, STAND_Y, 9, palette.unbreakableTrim());
            canvas.set(x, CEILING_Y - 1, 9, palette.unbreakableTrim());
        }

        // Unbreakable, redstone-immune Small-Key-only DUNGEON_IRON_DOOR at (14, 8..9, 9) [NORTH]
        canvas.placeDungeonIronDoor(14, STAND_Y, 9, Direction.NORTH, palette);
        canvas.fillAir(13, STAND_Y, 8, 15, STAND_Y + 2, 8);

        // Vaulted cathedral ribs across the Grand Sanctum Nave (lx = 9..26, lz = 2..8, ly = 17)
        canvas.archRibZ(11, CEILING_Y - 1, 2, 8, palette);
        canvas.archRibZ(17, CEILING_Y - 1, 2, 8, palette);
        canvas.archRibZ(20, CEILING_Y - 1, 2, 8, palette);
        canvas.archRibX(9, 26, CEILING_Y - 1, 5, palette);
        canvas.set(14, CEILING_Y - 1, 5, Blocks.GOLD_BLOCK);
        canvas.set(14, CEILING_Y - 1, 3, Blocks.SEA_LANTERN);

        // Inlaid unbreakable Triforce stone medallion floor in the Sanctum Nave (lx = 11..17, lz = 3..8)
        for (int x = 12; x <= 16; x++) {
            canvas.set(x, FLOOR_Y, 8, x == 14 ? palette.unbreakableFloor() : palette.unbreakableTrim());
            canvas.set(x, FLOOR_Y, 6, (x == 13 || x == 15) ? palette.unbreakableTrim() : palette.unbreakableFloor());
        }
        canvas.set(14, FLOOR_Y, 4, palette.unbreakableTrim());
        canvas.set(13, FLOOR_Y, 5, palette.unbreakableTrim());
        canvas.set(14, FLOOR_Y, 5, palette.unbreakableFloor());
        canvas.set(15, FLOOR_Y, 5, palette.unbreakableTrim());

        // Towering Glowing Amethyst & Gold Triforce Cathedral Apse (lx = 12..16, lz = 1..2; backed by unbreakable lz = 0)
        for (int x = 12; x <= 16; x++) {
            for (int y = STAND_Y + 1; y <= CEILING_Y - 2; y++) {
                boolean triforce = (y == STAND_Y + 5 && x == 14)
                        || (y == STAND_Y + 4 && (x == 13 || x == 15))
                        || (y == STAND_Y + 3 && x >= 13 && x <= 15);
                boolean coreGlow = y >= STAND_Y + 2 && y <= STAND_Y + 6 && x >= 13 && x <= 15;
                canvas.set(x, y, 1, coreGlow ? Blocks.SEA_LANTERN : Blocks.AMETHYST_BLOCK);
                if (coreGlow) {
                    canvas.set(x, y, 2, triforce ? Blocks.YELLOW_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS);
                } else {
                    canvas.set(x, y, 2, (x == 12 || x == 16) ? Blocks.QUARTZ_PILLAR : Blocks.CHISELED_QUARTZ_BLOCK);
                }
            }
        }
        canvas.archRibX(12, 16, CEILING_Y - 2, 2, palette);

        // Ceremonial Royal Apse Dais (lx = 12..16, lz = 3..4) — subtle gilded sanctuary altar
        for (int x = 12; x <= 16; x++) {
            canvas.set(x, STAND_Y, 3, x == 14 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK);
        }
        canvas.set(12, STAND_Y, 4, Blocks.GOLD_BLOCK);
        canvas.set(16, STAND_Y, 4, Blocks.GOLD_BLOCK);
        for (int x = 13; x <= 15; x++) {
            canvas.stair(x, STAND_Y, 4, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
        }
        canvas.standingLantern(12, STAND_Y + 1, 3, Blocks.SOUL_LANTERN);
        canvas.standingLantern(16, STAND_Y + 1, 3, Blocks.SOUL_LANTERN);
        canvas.placeCandleCluster(12, STAND_Y + 1, 4, Blocks.PURPLE_CANDLE, 3, true);
        canvas.placeCandleCluster(16, STAND_Y + 1, 4, Blocks.PURPLE_CANDLE, 3, true);
        // The main reward is visible through the unlocked door. The lullaby
        // remains optional and cannot hide the only reward inside a side room.
        canvas.placeChest(14, STAND_Y + 1, 3, Direction.SOUTH, DungeonLootTables.ROYAL_CRYPT);

        canvas.hangingLantern(11, CEILING_Y - 1, 2, 5, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(17, CEILING_Y - 1, 2, 5, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(23, CEILING_Y - 1, 2, 5, Blocks.SOUL_LANTERN);

        // East Royal Archive Alcove (lx = 20..25, lz = 2..8)
        canvas.pillar(20, STAND_Y, CEILING_Y - 2, 2, palette);
        canvas.pillar(20, STAND_Y, CEILING_Y - 2, 8, palette);
        canvas.archRibZ(20, STAND_Y + 6, 3, 7, palette);
        for (int x = 22; x <= 24; x++) {
            for (int y = STAND_Y; y <= STAND_Y + 2; y++) {
                canvas.set(x, y, 2, Blocks.BOOKSHELF);
            }
            canvas.slab(x, STAND_Y + 3, 2, Blocks.QUARTZ_SLAB, SlabType.BOTTOM);
        }
        for (int x = 22; x <= 24; x++) {
            canvas.set(x, STAND_Y, 8, Blocks.BOOKSHELF);
            canvas.placeCandleCluster(x, STAND_Y + 1, 8, Blocks.PURPLE_CANDLE, 2, true);
        }
        canvas.set(23, STAND_Y, 5, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST));
        canvas.placeJar(21, STAND_Y, 2);
        canvas.placeJar(21, STAND_Y, 8);
        canvas.placeJar(25, STAND_Y, 8);
        canvas.standingLantern(25, STAND_Y, 2, Blocks.SOUL_LANTERN);

        // Inner West Zelda's Lullaby Royal Crest Vault (lx = 2..7, lz = 2..8), 6-face sealed behind lx = 8
        canvas.buildUnbreakableDividerX(8, CHANNEL_BED_Y, 2, CEILING_Y, 8, palette);
        for (int z = 2; z <= 8; z++) {
            canvas.set(8, FLOOR_Y, z, palette.unbreakableTrim());
            canvas.set(8, STAND_Y + 2, z, palette.unbreakableTrim());
        }
        // Gilded Royal Crest relief pediment on the East face (lx = 9) framing the 2x2 ROYAL_BLOCK seal
        canvas.set(9, STAND_Y + 3, 4, Blocks.GOLD_BLOCK);
        canvas.set(9, STAND_Y + 3, 5, Blocks.GOLD_BLOCK);
        canvas.set(9, STAND_Y + 4, 4, Blocks.AMETHYST_BLOCK);
        canvas.set(9, STAND_Y + 4, 5, Blocks.AMETHYST_BLOCK);
        canvas.set(9, STAND_Y, 3, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.set(9, STAND_Y, 6, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.standingLantern(9, STAND_Y + 1, 3, Blocks.SOUL_LANTERN);
        canvas.standingLantern(9, STAND_Y + 1, 6, Blocks.SOUL_LANTERN);

        // 2x2 ROYAL_BLOCK[ETHEREAL=false] Crest Seal at lx = 8, ly = 8..9, lz = 4..5
        canvas.set(8, STAND_Y, 3, palette.unbreakableTrim());
        canvas.set(8, STAND_Y + 1, 3, palette.unbreakableTrim());
        canvas.set(8, STAND_Y, 6, palette.unbreakableTrim());
        canvas.set(8, STAND_Y + 1, 6, palette.unbreakableTrim());
        for (int y = STAND_Y; y <= STAND_Y + 1; y++) {
            for (int z = 4; z <= 5; z++) {
                canvas.placeRoyalBlock(8, y, z, false);
            }
        }

        // Hidden Royal Reliquary Vault interior (lx = 2..7, lz = 2..8)
        for (int x = 3; x <= 6; x++) {
            for (int z = 3; z <= 7; z++) {
                boolean medallion = (x == 4 && (z == 3 || z == 5));
                canvas.set(x, FLOOR_Y, z, medallion ? palette.unbreakableTrim() : palette.unbreakableFloor());
            }
        }
        canvas.archRibX(2, 7, CEILING_Y - 1, 5, palette);
        canvas.set(4, CEILING_Y - 1, 5, Blocks.GOLD_BLOCK);

        // ROYAL_INVISIBLE_CHEST at (4, 8, 5): revealed & unlocked by Zelda's Lullaby within +-8 XZ from ROYAL_SEAL!
        canvas.placeInvisibleChest(4, STAND_Y, 5, Direction.EAST, DungeonLootTables.PUZZLE_BONUS_CACHE);
        canvas.air(4, STAND_Y + 1, 5);

        // Unlocked flanking ROYAL_BONUS_CHEST at (4, 8, 3) (safely sealed behind the 2x2 ROYAL_BLOCK wall!)
        canvas.placeChest(4, STAND_Y, 3, Direction.EAST, DungeonLootTables.PUZZLE_BONUS_CACHE);
        canvas.air(4, STAND_Y + 1, 3);

        // Ceremonial vault furnishings
        canvas.set(2, STAND_Y, 2, Blocks.GOLD_BLOCK);
        canvas.set(2, STAND_Y, 8, Blocks.GOLD_BLOCK);
        canvas.standingLantern(2, STAND_Y + 1, 2, Blocks.SOUL_LANTERN);
        canvas.standingLantern(2, STAND_Y + 1, 8, Blocks.SOUL_LANTERN);
        canvas.set(2, STAND_Y, 4, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.set(2, STAND_Y, 6, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.placeCandleCluster(2, STAND_Y + 1, 4, Blocks.PURPLE_CANDLE, 3, true);
        canvas.placeCandleCluster(2, STAND_Y + 1, 6, Blocks.PURPLE_CANDLE, 3, true);
        canvas.placeJar(2, STAND_Y, 3);
        canvas.placeJar(2, STAND_Y, 7);
        canvas.hangingLantern(5, CEILING_Y - 1, 2, 5, Blocks.SOUL_LANTERN);
    }

    // =========================================================================
    // 3. SOUTH ENTRY VESTIBULE & 2-PHASE SONG-OF-TIME DYNAMIC LABYRINTH
    // =========================================================================

    private static void buildDynamicPhaseLabyrinthAndVestibule(PuzzleChamberCanvas canvas, Palette palette) {
        // --- A. Solidify unused South-West flank behind staircase & west of West Phase Gallery ---
        canvas.fillUnbreakable(2, STAND_Y, 18, 4, CEILING_Y - 1, 21, palette);
        canvas.fillUnbreakable(2, STAND_Y, 22, 3, SHELL_MAX_Y, 26, palette);
        canvas.fillUnbreakable(4, STAND_Y, 25, 13, SHELL_MAX_Y, 26, palette);

        // --- B. Full-height vaulted unbreakable Labyrinth Divider Walls (ZERO low glass ceiling!) ---
        // North Labyrinth Wall at lz = 18 (lx = 1..27, ly = 6..18)
        canvas.buildUnbreakableDividerZ(1, CHANNEL_BED_Y, 18, 27, CEILING_Y, palette);
        // South Labyrinth Wall at lz = 21 (lx = 1..17, ly = 6..18)
        canvas.buildUnbreakableDividerZ(1, CHANNEL_BED_Y, 21, 17, CEILING_Y, palette);
        // Stair Enclosure North Wall at lz = 22 (lx = 1..13, ly = 6..20)
        canvas.buildUnbreakableDividerZ(1, CHANNEL_BED_Y, 22, 13, SHELL_MAX_Y, palette);
        // West Wing / Atrium & West Gallery / Hub Divider at lx = 11 (lz = 10..21, ly = 6..18)
        canvas.buildUnbreakableDividerX(11, CHANNEL_BED_Y, 10, CEILING_Y, 21, palette);
        // Atrium / East Cloister & Hub / Vestibule Divider at lx = 17 (lz = 10..21, ly = 6..18)
        canvas.buildUnbreakableDividerX(17, CHANNEL_BED_Y, 10, CEILING_Y, 21, palette);

        // --- C. Six 1x2 Vertical TIME_BLOCK Dynamic Phase Portals (= 12 interior TIME_BLOCKs total!) ---
        // Phase B (ETHEREAL=true, initially OPEN — 3 doors = 6 blocks)
        placeTimeDoorZ(canvas, 14, STAND_Y, 21, true, palette);  // TIME_GATE_SOUTH_ENTRY
        placeTimeDoorX(canvas, 11, STAND_Y, 19, true, palette);  // TIME_GATE_HUB_WEST
        placeTimeDoorX(canvas, 17, STAND_Y, 14, true, palette);  // TIME_GATE_ATRIUM_EAST
        // Phase A (ETHEREAL=false, initially SOLID — 3 doors = 6 blocks)
        placeTimeDoorZ(canvas, 9, STAND_Y, 18, false, palette);  // TIME_GATE_WEST_WING
        placeTimeDoorZ(canvas, 14, STAND_Y, 18, false, palette); // TIME_GATE_HUB_ATRIUM
        placeTimeDoorX(canvas, 11, STAND_Y, 14, false, palette); // TIME_GATE_WEST_ATRIUM

        // --- D. Central Phase Hub (lx = 12..16, lz = 19..20) ---
        for (int x = 12; x <= 16; x++) {
            canvas.set(x, FLOOR_Y, 19, x == 14 ? palette.unbreakableTrim() : palette.unbreakableFloor());
            canvas.set(x, FLOOR_Y, 20, (x == 14 || x == 12 || x == 16) ? palette.unbreakableTrim() : palette.unbreakableFloor());
        }
        canvas.archRibX(12, 16, CEILING_Y - 1, 19, palette);
        canvas.set(14, CEILING_Y - 1, 19, Blocks.GOLD_BLOCK);
        canvas.standingLantern(12, STAND_Y, 20, Blocks.SOUL_LANTERN);
        canvas.standingLantern(16, STAND_Y, 20, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(14, CEILING_Y - 1, 3, 20, Blocks.SOUL_LANTERN);

        // --- E. West Phase Gallery (lx = 5..10, lz = 19..20) ---
        for (int x = 5; x <= 10; x++) {
            canvas.set(x, FLOOR_Y, 19, x == 9 ? palette.unbreakableTrim() : palette.unbreakableFloor());
            canvas.set(x, FLOOR_Y, 20, palette.unbreakableWall());
        }
        // Carved vault baffle pillar framing the corridor without obstructing the 2-wide turn to TIME_GATE_WEST_WING
        canvas.pillar(7, STAND_Y, CEILING_Y - 2, 20, palette);
        canvas.archRibX(5, 10, CEILING_Y - 1, 19, palette);
        canvas.standingLantern(5, STAND_Y, 19, Blocks.SOUL_LANTERN);
        canvas.standingLantern(5, STAND_Y, 20, Blocks.SOUL_LANTERN);
        canvas.placeJar(6, STAND_Y, 20);
        canvas.hangingLantern(9, CEILING_Y - 1, 3, 20, Blocks.SOUL_LANTERN);

        // --- F. Grand South Entry Vestibule (lx = 14..26, lz = 22..26 & lx = 18..26, lz = 19..21) ---
        for (int z = 22; z <= 25; z++) {
            canvas.set(14, FLOOR_Y, z, palette.unbreakableTrim());
        }
        for (int x = 15; x <= 25; x++) {
            canvas.set(x, FLOOR_Y, 23, (x & 1) == 0 ? palette.unbreakableTrim() : palette.unbreakableFloor());
        }
        canvas.archRibZ(18, CEILING_Y - 1, 19, 26, palette);
        canvas.archRibX(14, 26, CEILING_Y - 1, 23, palette);
        canvas.set(18, CEILING_Y - 1, 23, Blocks.GOLD_BLOCK);
        canvas.pillar(18, STAND_Y, CEILING_Y - 2, 22, palette);
        canvas.pillar(18, STAND_Y, CEILING_Y - 2, 26, palette);

        // Ceremonial East Vestibule Shrine (ZERO Gossip Stones, ZERO Inscriptions!)
        canvas.set(25, STAND_Y, 23, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.WEST));
        canvas.set(25, STAND_Y, 22, Blocks.GOLD_BLOCK);
        canvas.set(25, STAND_Y, 24, Blocks.GOLD_BLOCK);
        canvas.standingLantern(25, STAND_Y + 1, 22, Blocks.SOUL_LANTERN);
        canvas.standingLantern(25, STAND_Y + 1, 24, Blocks.SOUL_LANTERN);

        // Blind-arcade masonry frieze along North wall of SE alcove (lz = 19, lx = 19..25)
        for (int x : new int[]{19, 22, 25}) {
            canvas.pillar(x, STAND_Y, STAND_Y + 5, 19, palette);
        }
        canvas.set(20, STAND_Y, 19, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.set(24, STAND_Y, 19, Blocks.CHISELED_QUARTZ_BLOCK);
        canvas.placeCandleCluster(20, STAND_Y + 1, 19, Blocks.PURPLE_CANDLE, 2, true);
        canvas.placeCandleCluster(24, STAND_Y + 1, 19, Blocks.PURPLE_CANDLE, 2, true);
        canvas.placeJar(21, STAND_Y, 19);
        canvas.placeJar(23, STAND_Y, 19);
        canvas.placeJar(22, STAND_Y, 26);
        canvas.placeJar(23, STAND_Y, 26);
        canvas.placeJar(24, STAND_Y, 26);
        canvas.placeJar(16, STAND_Y, 26);

        canvas.hangingLantern(16, CEILING_Y - 1, 2, 24, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(22, CEILING_Y - 1, 2, 23, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(22, CEILING_Y - 1, 2, 20, Blocks.SOUL_LANTERN);
    }

    // =========================================================================
    // 4. WEST RELIC WING — WHIP + 2-HIGH HOOKSHOT + SILVER GAUNTLETS (lx = 2..10, lz = 10..17)
    // =========================================================================

    private static void buildWestRelicWing(PuzzleChamberCanvas canvas, Palette palette) {
        // Subtle tall cathedral viewing lancets in the lx = 11 Atrium divider (strictly above player height,
        // NOT a sky-walkway!) so players glimpse the Central Atrium across the arches
        for (int z : new int[]{11, 12, 16}) {
            for (int y = STAND_Y + 2; y <= STAND_Y + 4; y++) {
                canvas.placeSealedGlass(11, y, z);
            }
        }

        // --- A. Elevated West Relic Balcony (spacious 4x8 deck: lx = 2..5, lz = 10..17, stand ly = 11) ---
        canvas.fillUnbreakable(2, CHANNEL_BED_Y, 10, 5, BALCONY_FLOOR_Y, 17, palette);
        for (int x = 2; x <= 5; x++) {
            for (int z = 10; z <= 17; z++) {
                boolean rim = x == 5 || z == 10 || z == 17;
                canvas.set(x, BALCONY_FLOOR_Y, z, rim ? palette.unbreakableTrim()
                        : ((x + z) & 1) == 0 ? palette.unbreakableFloor() : palette.unbreakableWall());
            }
        }
        // Full vaulted air above the West Balcony & Water Channel (ly = 11..16)
        canvas.fillAir(2, BALCONY_STAND_Y, 10, 10, CEILING_Y - 2, 17);

        // --- B. Sunken Reflective Royal Water Channel (lx = 6..8, lz = 10..17, water at ly = 7) ---
        for (int x = 6; x <= 8; x++) {
            for (int z = 10; z <= 17; z++) {
                canvas.set(x, CHANNEL_BED_Y, z,
                        ((x + z) & 1) == 0 ? palette.unbreakableTrim() : palette.unbreakableFloor());
                canvas.set(x, FLOOR_Y, z, Blocks.WATER);
                canvas.fillAir(x, STAND_Y, z, x, CEILING_Y - 2, z);
            }
        }
        // Subtle glowing under-glass sea lanterns embedded in the unbreakable canal bed (backed by unbreakable ly = 4)
        for (int z : new int[]{11, 14, 16}) {
            canvas.set(7, SUBFLOOR_Y, z, Blocks.SEA_LANTERN);
            canvas.placeSealedGlass(7, CHANNEL_BED_Y, z);
        }

        // --- C. West Walkway (lx = 9..10, lz = 10..17, stand ly = 8, ZERO carpets!) ---
        for (int z = 10; z <= 17; z++) {
            canvas.set(9, FLOOR_Y, z, palette.unbreakableTrim());
            canvas.set(10, FLOOR_Y, z, ((10 + z) & 1) == 0 ? palette.unbreakableFloor() : palette.unbreakableWall());
            canvas.fillAir(9, STAND_Y, z, 10, CEILING_Y - 2, z);
        }
        // Subtle unbreakable aiming medallions flush in the walkway floor at lz = 12 (Whip) & lz = 15 (Hookshot)
        canvas.set(9, FLOOR_Y, 12, palette.unbreakableFloor());
        canvas.set(9, FLOOR_Y, 15, palette.unbreakableFloor());
        canvas.standingLantern(10, STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(10, STAND_Y, 17, Blocks.SOUL_LANTERN);
        canvas.placeJar(10, STAND_Y, 11);
        canvas.placeJar(10, STAND_Y, 16);

        // --- D. WEST_LEVER at (5, 9, 12) framed tightly in a 1x1 unbreakable bulkhead window (dist = 4.0 <= 8.5) ---
        canvas.set(4, STAND_Y + 1, 12, palette.unbreakableWall()); // Solid unbreakable backing (zero pearl gap!)
        canvas.set(5, STAND_Y, 12, palette.unbreakableTrim());
        canvas.set(5, STAND_Y + 2, 12, palette.unbreakableTrim());
        canvas.set(5, STAND_Y + 1, 11, palette.unbreakableTrim());
        canvas.set(5, STAND_Y + 1, 13, palette.unbreakableTrim());
        canvas.set(5, STAND_Y + 1, 12, ZSSRegistries.LEVER_GIANT.get().defaultBlockState()
                .setValue(MechanismBlocks.GiantLever.FACING, Direction.EAST)
                .setValue(MechanismBlocks.GiantLever.POWERED, false));
        // Guarantee 100% clear Whip ray across lz = 12 (lx = 6..9, ly = 8..10)
        canvas.fillAir(6, STAND_Y, 12, 9, STAND_Y + 2, 12);

        // --- E. Sealed 1x3 WEST_GATE Shrine Hood protecting 2-high WEST_HOOK_TARGET at (2, 12, 15) ---
        // Unbreakable shrine cheeks (lz = 14, 16) and top lintel (ly = 14) seal (2, 12, 15) from all angles
        // while leaving 3 full blocks of headroom (ly = 11..13) when WEST_GATE retracts!
        for (int x = 2; x <= 3; x++) {
            for (int y = BALCONY_STAND_Y; y <= BALCONY_STAND_Y + 3; y++) {
                canvas.set(x, y, 14, y == BALCONY_STAND_Y + 3 ? palette.unbreakableTrim() : palette.unbreakableWall());
                canvas.set(x, y, 16, y == BALCONY_STAND_Y + 3 ? palette.unbreakableTrim() : palette.unbreakableWall());
            }
            canvas.set(x, BALCONY_STAND_Y + 3, 15, palette.unbreakableTrim());
        }
        // Subtle gilded keystone crowning the Hookshot shrine
        canvas.set(3, BALCONY_STAND_Y + 4, 15, Blocks.GOLD_BLOCK);
        // 2-high (BALCONY_FLOOR_Y + 2 = 12) HOOK_TARGET_ALL atop unbreakable plinth at (2, 11, 15)
        canvas.set(2, BALCONY_STAND_Y, 15, palette.unbreakableTrim());
        canvas.placeHookTargetAll(2, BALCONY_FLOOR_Y + 2, 15);
        canvas.air(2, BALCONY_FLOOR_Y + 3, 15);
        // 1x3 Event-Controlled PuzzleGate sealing the East mouth of the Hookshot shrine (lx = 3, ly = 11..13, lz = 15)
        canvas.placePuzzleGate(3, BALCONY_STAND_Y, 15, 3, BALCONY_STAND_Y + 2, 15, false);
        // Hookshots launch a quarter block below the crosshair. Recess the lip
        // by one block to clear the actual projectile as well as the eye ray.
        canvas.air(5, BALCONY_FLOOR_Y, 15);
        canvas.fillAir(4, BALCONY_STAND_Y, 15, 9, BALCONY_STAND_Y + 3, 15);

        // --- F. WEST_LIGHT_BLOCK on carved balcony plinth + anti-softlock SPARE_LIGHT_BLOCK ---
        // Spacious 4x4 open relic terrace across lx = 2..5, lz = 10..13 (+ full lx = 4..5, lz = 10..17 promenade!)
        canvas.set(3, BALCONY_FLOOR_Y, 11, palette.unbreakableTrim());
        canvas.set(3, BALCONY_STAND_Y, 11, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(3, BALCONY_STAND_Y + 1, 11);

        canvas.set(2, BALCONY_FLOOR_Y, 17, palette.unbreakableTrim());
        canvas.set(2, BALCONY_STAND_Y, 17, ZSSRegistries.LIGHT_BLOCK.get());
        canvas.air(2, BALCONY_STAND_Y + 1, 17);

        // Vaulted ribs & perimeter lanterns strictly at North/South ends (100% clear of Whip & Hookshot rays!)
        canvas.archRibX(2, 10, CEILING_Y - 1, 10, palette);
        canvas.archRibX(2, 10, CEILING_Y - 1, 17, palette);
        canvas.standingLantern(2, BALCONY_STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(5, BALCONY_STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(5, BALCONY_STAND_Y, 17, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(7, CEILING_Y - 1, 1, 10, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(7, CEILING_Y - 1, 1, 17, Blocks.SOUL_LANTERN);
    }

    // =========================================================================
    // 5. EAST HAMMER CLOISTER
    // =========================================================================

    private static void buildEastHammerCloister(PuzzleChamberCanvas canvas, Palette palette) {
        // Subtle tall cathedral viewing lancets in the lx = 17 Atrium divider
        for (int z : new int[]{11, 12, 16}) {
            for (int y = STAND_Y + 2; y <= STAND_Y + 4; y++) {
                canvas.placeSealedGlass(17, y, z);
            }
        }

        // Vaulted transverse arch rib & high lanterns (clear of peg swing space!)
        canvas.archRibX(18, 26, CEILING_Y - 1, 13, palette);
        canvas.set(22, CEILING_Y - 1, 13, Blocks.GOLD_BLOCK);
        canvas.hangingLantern(19, CEILING_Y - 1, 2, 13, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(25, CEILING_Y - 1, 2, 13, Blocks.SOUL_LANTERN);

        // Only the target heights use purple inside the four-block reading area.
        for (int x : new int[]{19, 21, 23, 25}) {
            canvas.pillar(x, STAND_Y, STAND_Y + 5, 10, palette);
            canvas.set(x, STAND_Y, 10, Blocks.CHISELED_QUARTZ_BLOCK);
        }
        int[] clueColumns = {20, 22, 24};
        for (int i = 0; i < clueColumns.length; i++) {
            int x = clueColumns[i];
            // Carved stone arch soffit and gold frieze above each colonnade bay
            canvas.slab(x, STAND_Y + 5, 10, Blocks.QUARTZ_SLAB, SlabType.TOP);
            canvas.set(x, STAND_Y + 6, 10, Blocks.GOLD_BLOCK);
            // Keep random purple flecks in the back wall from extending the visible gauge.
            canvas.fill(x, STAND_Y + 1, 9, x, STAND_Y + 4, 9, palette.unbreakableWall());
            canvas.inlayPegHeight(x, STAND_Y, 10, EAST_PEG_TARGETS[i], palette.unbreakableTrim());
            // Flush unbreakable floor walkway stone linking each plinth toward its paired peg
            for (int z = 11; z <= 15; z++) {
                canvas.set(x, FLOOR_Y, z, (z == 11 || z == 15) ? palette.unbreakableTrim() : palette.unbreakableFloor());
            }
        }

        // --- B. South Hammer Dais: 3 Wooden Pegs at (20, 8, 16), (22, 8, 16), (24, 8, 16) ---
        for (int x : clueColumns) {
            canvas.set(x, FLOOR_Y, 16, palette.unbreakableTrim());
            canvas.placePeg(x, STAND_Y, 16, ZSSRegistries.PEG_WOODEN.get(), 0);
            canvas.fillAir(x, STAND_Y + 1, 16, x, CEILING_Y - 2, 16);
        }

        // Matching sculpted blind-arcade wainscot along South wall (lz = 17) mirroring the North colonnade
        for (int x : new int[]{19, 21, 23, 25}) {
            canvas.pillar(x, STAND_Y, STAND_Y + 5, 17, palette);
        }
        for (int x : clueColumns) {
            canvas.set(x, STAND_Y, 17, Blocks.CHISELED_QUARTZ_BLOCK);
            canvas.slab(x, STAND_Y + 5, 17, Blocks.QUARTZ_SLAB, SlabType.TOP);
        }

        // Keep the three inlays legible from the hammer dais.
        canvas.standingLantern(18, STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(18, STAND_Y, 17, Blocks.SOUL_LANTERN);
        canvas.placeJar(26, STAND_Y, 10);
        canvas.placeJar(26, STAND_Y, 17);
    }

    // =========================================================================
    // 6. CENTRAL ROYAL ATRIUM — WEIGHT_SOCKET & CONVERGENCE DAIS (lx = 12..16, lz = 10..17)
    // =========================================================================

    private static void buildCentralRoyalAtrium(PuzzleChamberCanvas canvas, Palette palette) {
        // Vaulted crossing ribs & corner quartz pilasters
        canvas.archRibX(12, 16, CEILING_Y - 1, 12, palette);
        canvas.archRibX(12, 16, CEILING_Y - 1, 16, palette);
        canvas.set(14, CEILING_Y - 1, 12, Blocks.GOLD_BLOCK);
        canvas.set(14, CEILING_Y - 1, 16, Blocks.GOLD_BLOCK);
        canvas.pillar(12, STAND_Y, CEILING_Y - 2, 10, palette);
        canvas.pillar(16, STAND_Y, CEILING_Y - 2, 10, palette);
        canvas.pillar(12, STAND_Y, CEILING_Y - 2, 17, palette);
        canvas.pillar(16, STAND_Y, CEILING_Y - 2, 17, palette);

        // Ornate unbreakable cross-axis stone inlay floor (ZERO carpets!)
        for (int x = 12; x <= 16; x++) {
            for (int z = 10; z <= 17; z++) {
                boolean axis = x == 14 || z == 14 || z == 10;
                canvas.set(x, FLOOR_Y, z, axis ? palette.unbreakableTrim() : palette.unbreakableFloor());
            }
        }

        // CENTRAL_SOCKET (WEIGHT_SOCKET) flush at the dead center of the royal crossing (14, 7, 14)
        canvas.placeWeightSocket(14, FLOOR_Y, 14, false);
        canvas.fillAir(14, STAND_Y, 14, 14, STAND_Y + 2, 14);

        // A path in the floor links the socket to the sanctuary door.
        canvas.set(14, FLOOR_Y, 12, palette.unbreakableFloor());
        canvas.set(13, FLOOR_Y, 12, palette.unbreakableTrim());
        canvas.set(15, FLOOR_Y, 12, palette.unbreakableTrim());
        canvas.fillAir(14, STAND_Y, 12, 14, STAND_Y + 2, 12);

        // Gilded Sanctum Door Pediment strictly on South face (lz = 10, ly = 11..14) backed by unbreakable lz = 9
        canvas.set(13, STAND_Y + 3, 10, Blocks.GOLD_BLOCK);
        canvas.set(14, STAND_Y + 3, 10, Blocks.GOLD_BLOCK);
        canvas.set(15, STAND_Y + 3, 10, Blocks.GOLD_BLOCK);
        canvas.set(14, STAND_Y + 4, 10, Blocks.AMETHYST_BLOCK);

        // Warm royal lighting
        canvas.standingLantern(13, STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(15, STAND_Y, 10, Blocks.SOUL_LANTERN);
        canvas.standingLantern(13, STAND_Y, 17, Blocks.SOUL_LANTERN);
        canvas.standingLantern(15, STAND_Y, 17, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(14, CEILING_Y - 1, 2, 14, Blocks.SOUL_LANTERN);
    }

    // =========================================================================
    // 7. CEREMONIAL 2-FLIGHT STAIRCASE & CASTLE 2x2 TIME_BLOCK HATCH (ty = 0..10)
    // =========================================================================

    private static void buildCeremonialStaircaseAndHatch(PuzzleChamberCanvas canvas, Palette palette) {
        // 1. Royal Hall Floor Mosaic & 2x2 TIME_BLOCK[ETHEREAL=false] Hatch at ty = 9 (ly = 30)
        //    Strictly inside isTemplateOverride: lx = 13..16, lz = 19..22 (tx = 106..109, tz = 112..115).
        for (int x = 13; x <= 16; x++) {
            for (int z = 19; z <= 22; z++) {
                boolean isHatch = (x == 14 || x == 15) && (z == 20 || z == 21);
                boolean isCorner = (x == 13 || x == 16) && (z == 19 || z == 22);
                if (isHatch) {
                    canvas.placeTimeBlock(x, HALL_FLOOR_Y, z, false);
                } else {
                    canvas.set(x, HALL_FLOOR_Y, z, isCorner ? palette.unbreakableTrim() : palette.unbreakableWall());
                }
            }
        }

        // 2. Royal Hall Standing-Level Props at ty = 10 (ly = 31) — exact 4 air overrides (skippedAir == 4!)
        canvas.standingLantern(12, HALL_STAND_Y, 19, Blocks.SOUL_LANTERN);
        canvas.standingLantern(17, HALL_STAND_Y, 19, Blocks.SOUL_LANTERN);
        canvas.standingLantern(12, HALL_STAND_Y, 22, Blocks.SOUL_LANTERN);
        canvas.standingLantern(17, HALL_STAND_Y, 22, Blocks.SOUL_LANTERN);

        // 3. Upper 2x2 Spiral Shaft & Entry Ramp 100% Unbreakable Casing (strictly inside ty = 2..8 override mask)
        canvas.fillUnbreakable(13, 25, 19, 16, 29, 22, palette);
        for (int x = 13; x <= 16; x++) {
            for (int z = 19; z <= 22; z++) {
                boolean boundary = x == 13 || x == 16 || z == 19 || z == 22;
                if (boundary) {
                    canvas.set(x, 29, z, palette.unbreakableTrim());
                }
            }
        }
        canvas.fillUnbreakable(13, 23, 22, 15, 29, 23, palette);

        // Carve 4-step 2x2 top spiral directly beneath the open 2x2 TIME_BLOCK hatch (zero head-bonk)
        canvas.stair(15, 29, 21, Blocks.QUARTZ_STAIRS, Direction.SOUTH, Half.BOTTOM);
        canvas.stair(15, 28, 20, Blocks.QUARTZ_STAIRS, Direction.SOUTH, Half.BOTTOM);
        canvas.air(15, 29, 20);
        canvas.stair(14, 27, 20, Blocks.QUARTZ_STAIRS, Direction.EAST, Half.BOTTOM);
        canvas.fillAir(14, 28, 20, 14, 29, 20);
        canvas.stair(14, 26, 21, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
        canvas.fillAir(14, 27, 21, 14, 29, 21);

        // Entry ramp continuing South with 4 full blocks of headroom under the unbreakable hall rim
        canvas.stair(14, 25, 22, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
        canvas.fillAir(14, 26, 22, 14, 29, 22);

        canvas.wallTorch(14, 28, 21, Blocks.SOUL_WALL_TORCH, Direction.EAST);
        canvas.wallTorch(14, 27, 22, Blocks.SOUL_WALL_TORCH, Direction.WEST);

        // 4. Flight 1 100% Unbreakable Casing (strictly inside ty = 0..7 override mask for ly >= 21)
        canvas.fillUnbreakable(15, 21, 23, 15, 28, 25, palette);
        canvas.fillUnbreakable(5, 21, 23, 5, 21, 25, palette);
        for (int lx = 6; lx <= 14; lx++) {
            int stepY = Math.min(23, 10 + lx);
            int maxY = stepY + 5;
            canvas.set(lx, maxY, 24, palette.unbreakableWall());
            for (int y = SHELL_MAX_Y; y <= maxY; y++) {
                canvas.set(lx, y, 25, y == maxY ? palette.unbreakableTrim() : palette.unbreakableWall());
            }
            for (int y = SHELL_MAX_Y; y <= maxY; y++) {
                canvas.set(lx, y, 23, y == maxY ? palette.unbreakableTrim() : palette.unbreakableWall());
            }
        }

        // Protective unbreakable side partition between lower Flight 1 (lz = 24) and Flight 2 (lz = 23)
        canvas.set(9, 19, 23, palette.unbreakableWall());
        canvas.set(8, 18, 23, palette.unbreakableWall());
        canvas.set(8, 19, 23, palette.unbreakableWall());
        canvas.slab(7, 18, 23, Blocks.QUARTZ_SLAB, SlabType.TOP);
        canvas.set(7, 19, 23, palette.unbreakableWall());

        // Carve Entry Ramp step 2 at (14, 24, 23) -> Upper Landing at (14, 23, 24)
        canvas.set(14, 23, 23, palette.unbreakableWall());
        canvas.stair(14, 24, 23, Blocks.QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM);
        canvas.fillAir(14, 25, 23, 14, 28, 23);

        canvas.fillUnbreakable(14, 21, 24, 14, 22, 24, palette);
        canvas.set(14, 23, 24, palette.unbreakableTrim());
        canvas.fillAir(14, 24, 24, 14, 27, 24);

        // Carve Flight 1: 8 steps descending West along lz = 24 (lx = 13..6, ly = 23..16), 4 blocks air above each step
        for (int k = 0; k < 8; k++) {
            int lx = 13 - k;
            int stepY = 23 - k;
            canvas.fillUnbreakable(lx, STAND_Y, 24, lx, stepY - 1, 24, palette);
            canvas.set(lx, STAND_Y, 24, palette.unbreakableTrim());
            canvas.stair(lx, stepY, 24, Blocks.QUARTZ_STAIRS, Direction.EAST, Half.BOTTOM);
            canvas.fillAir(lx, stepY + 1, 24, lx, stepY + 4, 24);
        }
        canvas.wallTorch(13, 25, 24, Blocks.SOUL_WALL_TORCH, Direction.NORTH);
        canvas.wallTorch(10, 22, 24, Blocks.SOUL_WALL_TORCH, Direction.NORTH);
        canvas.wallTorch(7, 19, 24, Blocks.SOUL_WALL_TORCH, Direction.NORTH);

        // 5. Mid-Landing Turn (lx = 4..5, ly = 15, lz = 23..24 — 100% solid enclosed, ZERO overhead glass walkway!)
        canvas.fillUnbreakable(4, STAND_Y, 23, 5, MID_LANDING_Y, 24, palette);
        canvas.set(4, MID_LANDING_Y, 23, palette.unbreakableTrim());
        canvas.set(5, MID_LANDING_Y, 23, palette.unbreakableTrim());
        canvas.fillAir(4, MID_LANDING_Y + 1, 23, 5, SHELL_MAX_Y - 1, 24);
        canvas.wallTorch(4, MID_LANDING_Y + 2, 24, Blocks.SOUL_WALL_TORCH, Direction.EAST);

        // 6. Flight 2: 8 grand steps descending East along lz = 23 (lx = 6..13, ly = 15..8) to FLOOR_Y = 7 at (14, 7, 23)
        for (int j = 0; j < 8; j++) {
            int lx = 6 + j;
            int stepY = 15 - j;
            if (stepY - 1 >= STAND_Y) {
                canvas.fillUnbreakable(lx, STAND_Y, 23, lx, stepY - 1, 23, palette);
                canvas.set(lx, STAND_Y, 23, palette.unbreakableTrim());
            }
            canvas.stair(lx, stepY, 23, Blocks.QUARTZ_STAIRS, Direction.WEST, Half.BOTTOM);
            int airTop = (lx == 6) ? 19 : 17;
            canvas.fillAir(lx, stepY + 1, 23, lx, airTop, 23);
        }
        // Welcoming arrival soul wall torch beside the foot of Flight 2 (mounted on solid lz = 22 stair enclosure!)
        canvas.wallTorch(14, STAND_Y + 2, 22, Blocks.SOUL_WALL_TORCH, Direction.EAST);
    }

    // The two arms meet below the shooting gallery. All new rooms stay beneath
    // the castle foundation and leave the throne-room hatch and stairs in place.
    private static void buildObservatory(PuzzleChamberCanvas canvas, Palette palette) {
        canvas.buildUnbreakableRoom(28, FLOOR_Y, 9, WIDTH - 1, CEILING_Y, DEPTH - 1, palette);
        canvas.buildUnbreakableRoom(14, FLOOR_Y, 28, 28, CEILING_Y, DEPTH - 1, palette);
        canvas.carveArchwayX(28, FLOOR_Y, 32, 1, 4, palette);

        // West bearing: the southern vault is visible from the bottom of the main stair.
        canvas.carveArchwayZ(20, FLOOR_Y, 28, 1, 3, palette);
        canvas.placePuzzleGate(19, STAND_Y, 27, 21, STAND_Y + 2, 27, false);
        canvas.fill(16, FLOOR_Y, 32, 40, FLOOR_Y, 32, palette.unbreakableTrim());
        canvas.set(16, STAND_Y, 32, palette.unbreakableTrim());
        canvas.set(16, STAND_Y + 3, 32, Blocks.SEA_LANTERN);
        for (int x : new int[]{18, 24, 31, 38}) {
            canvas.archRibZ(x, CEILING_Y - 1, 30, 35, palette);
            canvas.hangingLantern(x, CEILING_Y - 1, 3, 32, Blocks.SOUL_LANTERN);
            canvas.pillar(x, STAND_Y, CEILING_Y - 2, 35, palette);
        }

        // East bearing: climb from the hammer cloister to the high window.
        canvas.fillAir(26, STAND_Y, 14, 28, STAND_Y + 2, 14);
        canvas.placePuzzleGate(27, STAND_Y, 14, 27, STAND_Y + 2, 14, false);
        canvas.fillUnbreakable(35, STAND_Y, 10, 41, BALCONY_FLOOR_Y, 17, palette);
        for (int step = 0; step < 3; step++) {
            if (step > 0) {
                canvas.fill(32 + step, STAND_Y, 13, 32 + step, STAND_Y + step - 1, 15, palette.unbreakableTrim());
            }
            for (int z = 13; z <= 15; z++) {
                canvas.stair(32 + step, STAND_Y + step, z, Blocks.QUARTZ_STAIRS, Direction.EAST, Half.BOTTOM);
            }
        }
        canvas.archRibX(29, 41, CEILING_Y - 1, 14, palette);
        canvas.hangingLantern(31, CEILING_Y - 1, 2, 14, Blocks.SOUL_LANTERN);
        canvas.hangingLantern(38, CEILING_Y - 1, 2, 14, Blocks.SOUL_LANTERN);
        canvas.set(38, BALCONY_FLOOR_Y, 16, palette.unbreakableTrim());

        // Both shutters cover the same firing line. The time block is out of
        // range from the vault and the hammer room, even through their walls.
        canvas.buildUnbreakableDividerX(34, STAND_Y, 18, CEILING_Y, 29, palette);
        canvas.buildUnbreakableDividerZ(35, STAND_Y, 18, 41, CEILING_Y, palette);
        canvas.buildUnbreakableDividerZ(29, STAND_Y, 20, 41, CEILING_Y, palette);
        canvas.buildUnbreakableDividerZ(35, STAND_Y, 29, 41, CEILING_Y, palette);
        canvas.placeTimeBlock(38, BALCONY_STAND_Y + 1, 18, false);
        canvas.placePuzzleGate(38, BALCONY_STAND_Y + 1, 20, 38, BALCONY_STAND_Y + 1, 20, false);
        canvas.fill(38, STAND_Y, 26, 38, BALCONY_STAND_Y, 26, palette.unbreakableTrim());
        canvas.placeCrystalSwitch(38, BALCONY_STAND_Y + 1, 26, false);
        canvas.set(38, BALCONY_STAND_Y + 2, 26, Blocks.SEA_LANTERN);
        for (int x = 37; x <= 39; x++) {
            for (int y = STAND_Y + 2; y <= STAND_Y + 4; y++) {
                canvas.placeSealedGlass(x, y, 29);
            }
        }
        canvas.placePuzzleGate(30, STAND_Y, 20, 32, STAND_Y + 2, 20, false);
        canvas.fill(31, FLOOR_Y, 17, 31, FLOOR_Y, 32, palette.unbreakableTrim());
        canvas.archRibX(29, 33, CEILING_Y - 1, 24, palette);
        canvas.hangingLantern(31, CEILING_Y - 1, 3, 24, Blocks.SOUL_LANTERN);
        canvas.placeJar(29, STAND_Y, 27);
        canvas.placeJar(33, STAND_Y, 27);
    }


    private static void wireEventControllers(PuzzleChamberCanvas canvas) {
        // A powered lever is mineable. Keep the hook usable after the first pull.
        canvas.placePuzzleController(
                4, STAND_Y + 1, 13,
                List.of(LocalCondition.leverOn(5, STAND_Y + 1, 12)),
                List.of(LocalAction.openGate(3, BALCONY_STAND_Y, 15, 3, BALCONY_STAND_Y + 2, 15)),
                false,
                true
        );

        // These releases are independent and permanent. The pegs can recover
        // naturally while the player solves the other wing or returns upstairs.
        canvas.placePuzzleController(17, CHANNEL_BED_Y, 15,
                List.of(LocalCondition.weightSocket(14, FLOOR_Y, 14, false)),
                List.of(LocalAction.openGate(19, STAND_Y, 27, 21, STAND_Y + 2, 27)),
                false, true);
        canvas.placePuzzleController(24, CHANNEL_BED_Y, 15,
                List.of(LocalCondition.pegExact(20, STAND_Y, 16, EAST_PEG_TARGETS[0]),
                        LocalCondition.pegExact(22, STAND_Y, 16, EAST_PEG_TARGETS[1]),
                        LocalCondition.pegExact(24, STAND_Y, 16, EAST_PEG_TARGETS[2])),
                List.of(LocalAction.openGate(27, STAND_Y, 14, 27, STAND_Y + 2, 14)),
                false, false);
        // Only a projectile passes the reversible shutter, never the player.
        canvas.placePuzzleController(26, CHANNEL_BED_Y, 17,
                List.of(LocalCondition.weightSocket(14, FLOOR_Y, 14, false)),
                List.of(LocalAction.openGate(38, BALCONY_STAND_Y + 1, 20, 38, BALCONY_STAND_Y + 1, 20)),
                true, false);
        canvas.placePuzzleController(28, CHANNEL_BED_Y, 23,
                List.of(LocalCondition.timeBlock(38, BALCONY_STAND_Y + 1, 18, true),
                        LocalCondition.weightSocket(14, FLOOR_Y, 14, false),
                        LocalCondition.crystal(38, BALCONY_STAND_Y + 1, 26, true)),
                List.of(LocalAction.openGate(30, STAND_Y, 20, 32, STAND_Y + 2, 20),
                        LocalAction.spawnKeyChest(16, STAND_Y + 1, 32, Direction.EAST)),
                false, false);
    }

    // =========================================================================
    // SHARED ROTATION-SAFE HELPERS
    // =========================================================================

    /** Places a 1x2 vertical TIME_BLOCK portal embedded in a Z-running wall, framed in unbreakable trim. */
    private static void placeTimeDoorZ(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                       boolean ethereal, Palette palette) {
        canvas.set(x, standY - 1, z, palette.unbreakableTrim());
        canvas.set(x, standY + 2, z, palette.unbreakableTrim());
        canvas.set(x - 1, standY, z, palette.unbreakableTrim());
        canvas.set(x - 1, standY + 1, z, palette.unbreakableTrim());
        canvas.set(x + 1, standY, z, palette.unbreakableTrim());
        canvas.set(x + 1, standY + 1, z, palette.unbreakableTrim());
        canvas.placeTimeBlock(x, standY, z, ethereal);
        canvas.placeTimeBlock(x, standY + 1, z, ethereal);
    }

    /** Places a 1x2 vertical TIME_BLOCK portal embedded in an X-running wall, framed in unbreakable trim. */
    private static void placeTimeDoorX(PuzzleChamberCanvas canvas, int x, int standY, int z,
                                       boolean ethereal, Palette palette) {
        canvas.set(x, standY - 1, z, palette.unbreakableTrim());
        canvas.set(x, standY + 2, z, palette.unbreakableTrim());
        canvas.set(x, standY, z - 1, palette.unbreakableTrim());
        canvas.set(x, standY + 1, z - 1, palette.unbreakableTrim());
        canvas.set(x, standY, z + 1, palette.unbreakableTrim());
        canvas.set(x, standY + 1, z + 1, palette.unbreakableTrim());
        canvas.placeTimeBlock(x, standY, z, ethereal);
        canvas.placeTimeBlock(x, standY + 1, z, ethereal);
    }
}
