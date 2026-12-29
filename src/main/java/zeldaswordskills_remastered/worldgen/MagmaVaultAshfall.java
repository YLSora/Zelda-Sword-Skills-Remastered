package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.ArrayList;
import java.util.List;

/** The two ash banks share a clock. Each bank is either a staircase to the
 * upper gallery or a passage to half of the inscription under that gallery. */
record MagmaVaultAshfall(PuzzleChamberCanvas c, Palette p, boolean mirrored) {
    private static final List<Block> LIGHTS = List.of(
            Blocks.VERDANT_FROGLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT);
    private static final List<Block> INLAYS = List.of(
            Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.GILDED_BLACKSTONE, Blocks.AMETHYST_BLOCK);

    private int x(int col) { return mirrored ? 30 - col : col; }
    private int left(int a, int b) { return Math.min(x(a), x(b)); }
    private int right(int a, int b) { return Math.max(x(a), x(b)); }

    private void masonry(int a, int y, int z, int b, int top, int end) {
        c.fillUnbreakable(left(a, b), y, z, right(a, b), top, end, p);
    }

    private void ash(int a, int y, int z, int b, int top, int end, boolean empty) {
        c.fill(left(a, b), y, z, right(a, b), top, end, ZSSRegistries.PUZZLE_GATE.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.PuzzleGate.ASH, true)
                .setValue(PuzzleMechanismBlocks.PuzzleGate.OPEN, empty));
    }

    void build(PuzzleChamberTheme theme) {
        masonry(9, 23, 2, 9, 30, 10);
        masonry(21, 23, 2, 21, 30, 10);
        masonry(9, 23, 10, 28, 30, 10);
        masonry(2, 23, 15, 4, 30, 28);
        masonry(26, 23, 15, 28, 30, 28);
        masonry(10, 23, 15, 20, 30, 21);
        c.fillAir(11, 23, 16, 19, 27, 20);
        for (int col : new int[]{10, 20}) {
            masonry(col, 23, 22, col, 30, 28);
            // Escape from a missed jump is possible in either phase, before touching the crystal.
            c.fillAir(x(col), 23, 23, x(col), 24, 24);
            c.set(x(col), 25, 24, Blocks.PEARLESCENT_FROGLIGHT);
        }
        buildVault(theme);
        buildClock();
        buildGallery(7);
        buildGallery(23);
        buildCounterweight();
        buildBridge();
        buildDials();
    }

    private void buildVault(PuzzleChamberTheme theme) {
        // The buried arch and the three colours are visible from the stairs.
        c.placePuzzleGate(14, 23, 10, 16, 26, 10, false);
        ash(13, 23, 11, 17, 23, 11, false);
        ash(14, 24, 11, 16, 24, 11, false);
        ash(15, 25, 11, 15, 25, 11, false);
        for (int col : new int[]{12, 18}) {
            c.fill(col, 23, 11, col, 28, 11, Blocks.POLISHED_BASALT);
            c.set(col, 23, 11, Blocks.CHISELED_POLISHED_BLACKSTONE);
            c.set(col, 27, 11, Blocks.GILDED_BLACKSTONE);
            c.hangingLantern(col, 31, 3, 12, Blocks.SOUL_LANTERN);
            c.hangingLantern(col, 31, 4, 5, Blocks.SOUL_LANTERN);
        }
        c.fill(12, 28, 11, 18, 28, 11, Blocks.POLISHED_DEEPSLATE);
        for (int col : new int[]{10, 13, 17, 20}) {
            c.fill(col, 30, 2, col, 30, 9, Blocks.POLISHED_BASALT);
            c.stair(col, 29, 2, Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH, Half.TOP);
            c.stair(col, 29, 9, Blocks.DEEPSLATE_BRICK_STAIRS, Direction.SOUTH, Half.TOP);
        }
        for (int z : new int[]{4, 8}) {
            c.fill(10, 30, z, 20, 30, z, Blocks.DEEPSLATE_TILES);
            c.set(15, 30, z, Blocks.PEARLESCENT_FROGLIGHT);
        }
        for (int z = 5; z < 10; z++) {
            c.set(14, 22, z, Blocks.POLISHED_BASALT);
            c.set(16, 22, z, Blocks.POLISHED_BASALT);
            c.set(15, 22, z, z % 2 == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.CHISELED_DEEPSLATE);
        }
        for (int i = 0; i < 3; i++) {
            c.set(x(14 + i), 27, 10, LIGHTS.get(i));
            c.placeSealedGlass(x(14 + i), 27, 11);
            c.set(14 + i, 23, 3, Blocks.GILDED_BLACKSTONE);
            c.stair(14 + i, 23, 4, p.stairBlock(), Direction.NORTH, Half.BOTTOM);
        }
        c.placeChest(15, 24, 3, Direction.SOUTH, theme.lootTable());
        for (int col : new int[]{13, 17}) c.placeCandleCluster(col, 23, 3, Blocks.WHITE_CANDLE, 3, true);
        for (int z = 5; z <= 6; z++) {
            for (int y = 23; y <= 24; y++) c.placeRoyalBlock(x(21), y, z, false);
            c.set(x(21), 25, z, Blocks.GILDED_BLACKSTONE);
        }
        c.fill(left(24, 26), 22, 4, right(24, 26), 22, 6, Blocks.GILDED_BLACKSTONE);
        c.placeInvisibleChest(x(25), 23, 5, mirrored ? Direction.EAST : Direction.WEST, DungeonLootTables.PUZZLE_BONUS_CACHE);
        c.hangingLantern(x(25), 31, 4, 5, Blocks.SOUL_LANTERN);
    }

    private void buildClock() {
        List<LocalAction> transfer = new ArrayList<>();
        for (int side : new int[]{7, 23}) {
            boolean empty = side == 23;
            // A soft landing at the foot of either ramp also catches a retreating bank.
            ash(side - 2, 22, 15, side + 2, 22, 20, false);
            for (int step = 0; step < 4; step++) {
                int z = 15 + step, end = step == 3 ? 20 : z;
                int a = x(side - 2), b = x(side + 2);
                ash(side - 2, 23, z, side + 2, 23 + step, end, empty);
                transfer.add(empty ? LocalAction.closeGate(a, 23, z, b, 23 + step, end)
                        : LocalAction.openGate(a, 23, z, b, 23 + step, end));
            }
            c.fill(left(side, 15), 22, 13, right(side, 15), 22, 13, Blocks.POLISHED_DEEPSLATE);
            c.set(x(side), 22, 13, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(x(side), 22, 14, Blocks.CHISELED_DEEPSLATE);
        }
        // The section through the hourglass mirrors the two full-size ash beds.
        c.fill(12, 30, 15, 18, 30, 15, Blocks.POLISHED_BASALT);
        for (int col : new int[]{12, 18}) {
            c.fill(col, 25, 15, col, 29, 15, Blocks.POLISHED_BASALT);
            c.set(col, 25, 15, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(col, 29, 15, Blocks.GILDED_BLACKSTONE);
        }
        for (int y = 26; y <= 29; y++) {
            int span = (y == 26 || y == 29) ? 2 : 1;
            c.fill(13, y, 15, 17, y, 15, Blocks.POLISHED_BLACKSTONE);
            ash(15 - span, y, 14, 15 + span, y, 14, y < 28);
            transfer.add(y < 28 ? LocalAction.closeGate(15 - span, y, 14, 15 + span, y, 14)
                    : LocalAction.openGate(15 - span, y, 14, 15 + span, y, 14));
        }
        c.fill(13, 25, 15, 17, 25, 15, Blocks.POLISHED_DEEPSLATE);
        ash(15, 25, 15, 15, 25, 15, false);
        c.set(15, 23, 15, Blocks.GILDED_BLACKSTONE);
        c.set(15, 24, 15, ZSSRegistries.TIME_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.TimeBlock.OCARINA_ONLY, true));
        // Bury the loading aperture, keeping the weight captive while it supports the bridge.
        ash(23, 24, 25, 23, 24, 25, true);
        transfer.add(LocalAction.closeGate(x(23), 24, 25, x(23), 24, 25));
        c.placePuzzleController(15, 22, 15, List.of(LocalCondition.timeBlock(15, 24, 15, true)),
                transfer, true, true);
    }

    // The two fragments never overlap. Their union gives the visible height to leave beside each pin.
    private int height(int i) {
        return mirrored ? i + 1 : (i + 1) % 3 + 1;
    }

    private void buildGallery(int center) {
        masonry(center - 2, 26, 21, center + 2, 26, 28);
        masonry(center - 1, 23, 22, center + 1, 25, 23);
        for (int i = 0; i < 3; i++) {
            int col = x(center - 1 + i);
            c.set(col, 22, 19, INLAYS.get(i));
            for (int row = 0; row < 3; row++) {
                boolean firstPart = i == 0 || (i == 1 && row == 0);
                c.placeSealedGlass(col, 23 + row, 21);
                if (row < height(i) && firstPart == (center == 7)) c.set(col, 23 + row, 22, LIGHTS.get(i));
            }
        }
        for (int edge : new int[]{center - 3, center + 3}) {
            c.fill(x(edge), 23, 15, x(edge), 30, 15, Blocks.POLISHED_BASALT);
            for (int y : new int[]{23, 26, 29}) c.set(x(edge), y, 15, Blocks.CHISELED_DEEPSLATE);
            for (int z = 16; z <= 20; z++) {
                int y = Math.min(27, z + 9);
                c.set(x(edge), y, z, z % 2 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.SMOOTH_BASALT);
            }
        }
        for (int col : new int[]{center - 2, center + 2}) {
            c.hangingLantern(x(col), 31, 2, 22, Blocks.SOUL_LANTERN);
            c.hangingLantern(x(col), 31, 2, 27, Blocks.SOUL_LANTERN);
            c.set(x(col), 26, 21, Blocks.CHISELED_DEEPSLATE);
            c.set(x(col), 26, 24, Blocks.PEARLESCENT_FROGLIGHT);
        }
        c.hangingLantern(x(center), 31, 2, 13, Blocks.SOUL_LANTERN);
        c.set(x(center), 26, 24, Blocks.GILDED_BLACKSTONE);
        c.set(x(center), 26, 26, Blocks.GILDED_BLACKSTONE);
    }

    private void buildCounterweight() {
        // The player can see the underside of the plinth through its glass top.
        c.set(x(7), 27, 25, ZSSRegistries.HEAVY_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.Heavy.PUZZLE_STONE, true));
        c.placeSealedGlass(x(7), 26, 25);
        c.placePeg(x(7), 25, 25, ZSSRegistries.PEG_RUSTY.get(), Direction.DOWN, 0);
        c.placePuzzleGate(x(7), 24, 25, x(7), 24, 25, false);
        c.set(x(7), 22, 25, Blocks.GILDED_BLACKSTONE);
        c.placePuzzleGate(x(7), 23, 27, x(7), 23, 27, true);
        c.placePuzzleController(x(7), 22, 27, List.of(LocalCondition.controllerTriggered(15, 21, 25),
                        LocalCondition.pegExact(x(7), 25, 25, 3)),
                List.of(LocalAction.spawnKeyChest(x(7), 23, 27, Direction.NORTH)), false, false);
        for (int col : new int[]{6, 8}) {
            c.set(x(col), 26, 25, Blocks.GILDED_BLACKSTONE);
            c.set(x(col), 24, 28, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(x(col), 23, 28, Blocks.CHISELED_DEEPSLATE);
        }

        // Only the central aperture looks into the sealed counterweight shaft.
        masonry(21, 23, 26, 25, 25, 28);
        for (int col : new int[]{22, 24}) {
            for (int y = 23; y <= 25; y++) c.placeSealedGlass(x(col), y, 25);
            c.set(x(col), 24, 26, Blocks.SHROOMLIGHT);
            c.set(x(col), 23, 26, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        c.set(x(23), 23, 25, p.unbreakableTrim());
        c.set(x(23), 25, 25, p.unbreakableTrim());
        c.set(x(23), 24, 26, ZSSRegistries.QUAKE_STONE.get().defaultBlockState()
                .setValue(MechanismBlocks.QuakeStone.MEDALLION_ONLY, true));
        c.placeWeightSocket(x(23), 24, 27, Direction.NORTH, false);
        c.set(x(23), 22, 24, Blocks.GILDED_BLACKSTONE);
    }

    private void buildBridge() {
        LocalCondition loaded = LocalCondition.weightSocket(x(23), 24, 27, true);
        c.placePuzzleGate(x(20), 27, 24, x(20), 30, 26, false);
        c.placePuzzleController(x(20), 26, 25, List.of(loaded),
                List.of(LocalAction.openGate(x(20), 27, 24, x(20), 30, 26)), true, true);
        for (int peg : new int[]{19, 17}) {
            c.placePeg(x(peg), 26, 25, ZSSRegistries.PEG_WOODEN.get(), 3);
            c.placePuzzleController(x(peg), 25, 25, List.of(loaded),
                    List.of(LocalAction.extendPeg(x(peg), 26, 25)), true, true);
        }

        // The upper switch empties the ash platform onto a soft floor beside the locked door.
        ash(11, 22, 22, 19, 22, 28, false);
        ash(13, 26, 23, 15, 26, 27, false);
        // The only open face is over the ash platform. A jump from the court
        // cannot reach around the back or under the crystal's support.
        masonry(11, 26, 24, 12, 28, 26);
        c.fill(x(12), 29, 24, x(12), 29, 26, Blocks.POLISHED_BASALT);
        c.set(x(12), 28, 25, Blocks.PEARLESCENT_FROGLIGHT);
        c.set(x(12), 27, 25, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.CrystalSwitch.DIRECT_ONLY, true));
        c.placePuzzleGate(x(13), 27, 25, x(13), 27, 25, false);
        c.placePuzzleController(x(12), 26, 25, List.of(loaded, LocalCondition.gateOpen(x(7), 23, 15)),
                List.of(LocalAction.openGate(x(13), 27, 25, x(13), 27, 25)), true, true);
        c.placePuzzleController(15, 21, 25, List.of(loaded, LocalCondition.gateOpen(x(7), 23, 15),
                        LocalCondition.crystal(x(12), 27, 25, true)),
                List.of(LocalAction.openGateWithChime(x(7), 24, 25, x(7), 24, 25),
                        LocalAction.openGate(x(13), 26, 23, x(15), 26, 27),
                        LocalAction.openGate(x(10), 23, 25, x(10), 24, 25)), false, false);
        // Sight line from the landing straight to the now exposed hanging pin.
        c.placePuzzleGate(x(10), 23, 25, x(10), 24, 25, false);
        c.set(x(10), 25, 25, Blocks.GILDED_BLACKSTONE);
        for (int col : new int[]{12, 18}) {
            c.hangingLantern(col, 31, 2, 22, Blocks.SOUL_LANTERN);
            c.hangingLantern(col, 31, 2, 28, Blocks.SOUL_LANTERN);
            c.set(col, 24, 21, Blocks.PEARLESCENT_FROGLIGHT);
        }
        c.placeDungeonIronDoor(15, 23, 21, Direction.SOUTH, p);
    }

    private void buildDials() {
        masonry(11, 23, 16, 19, 27, 16);
        List<LocalCondition> aligned = new ArrayList<>();
        aligned.add(LocalCondition.controllerTriggered(x(7), 22, 27));
        aligned.add(LocalCondition.doorUnlocked(15, 23, 21));
        aligned.add(LocalCondition.blockAir(x(23), 24, 26));
        aligned.add(LocalCondition.weightSocket(x(17), 23, 19, true));
        c.set(x(17), 22, 19, Blocks.GILDED_BLACKSTONE);
        c.placeWeightSocket(x(17), 23, 19, false);
        for (int i = 0; i < 3; i++) {
            int pin = 12 + 3 * i, lamp = pin + 1;
            ash(pin, 24, 16, pin, 24, 16, false);
            c.placePeg(x(pin), 24, 17, ZSSRegistries.PEG_RUSTY.get(), Direction.SOUTH, 0);
            c.set(x(pin), 23, 16, INLAYS.get(i));
            c.set(x(lamp), 22, 20, INLAYS.get(i));
            c.fill(x(lamp), 23, 16, x(lamp), 26, 16, LIGHTS.get(i));
            // Keep the ash flush against the lights so that even the last
            // illuminated cell is legible from eye height in the doorway.
            for (int y = 23; y <= 26; y++) c.placeSealedGlass(x(lamp), y, 18);
            ash(lamp, 24, 17, lamp, 26, 17, true);
            for (int stroke = 1; stroke <= 3; stroke++) {
                int y = 27 - stroke;
                c.placePuzzleController(x(lamp), 22, 16 + stroke, List.of(LocalCondition.pegMin(x(pin), 24, 17, stroke)),
                        List.of(LocalAction.closeGate(x(lamp), y, 17, x(lamp), y, 17)), true, true);
            }
            aligned.add(LocalCondition.pegExact(x(pin), 24, 17, 4 - height(i)));
        }
        c.placePuzzleController(15, 22, 10, aligned, List.of(
                LocalAction.openGateWithChime(14, 23, 10, 16, 26, 10),
                LocalAction.openGate(13, 23, 11, 17, 25, 11)), false, false);
    }
}
