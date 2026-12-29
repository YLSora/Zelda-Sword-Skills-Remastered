package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.ArrayList;
import java.util.List;

/** The furnace separates the public casting floor from its elevated feed gallery.
 * Coordinates here are before the variant mirror and the canvas rotation. */
record MagmaVaultCounterweight(PuzzleChamberCanvas c, Palette p, boolean mirrored) {
    private int x(int col) {
        return mirrored ? 30 - col : col;
    }

    private int left(int a, int b) { return Math.min(x(a), x(b)); }
    private int right(int a, int b) { return Math.max(x(a), x(b)); }

    private void masonry(int a, int y, int z, int b, int top, int end) {
        c.fillUnbreakable(left(a, b), y, z, right(a, b), top, end, p);
    }

    private void grille(int a, int y, int z, int b, int top, int end) {
        c.placePuzzleGate(left(a, b), y, z, right(a, b), top, end, false);
    }

    private void weight(int col, int z, int id) {
        c.set(x(col), 12, z, Blocks.GILDED_BLACKSTONE);
        c.set(x(col), 13, z, ZSSRegistries.HEAVY_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.Heavy.PUZZLE_STONE, true).setValue(MechanismBlocks.Heavy.FORGE_WEIGHT, id));
        c.hangingLantern(x(col), 20, 3, z, Blocks.LANTERN);
    }

    // Buried in the solid inter-floor slab. Separate circuits never share an open cell.
    private LocalAction channel(int a, int z, int b, int end) {
        for (int col = a; col <= b; col++) {
            for (int row = z; row <= end; row++) {
                c.air(x(col), 11, row);
                c.placeSealedGlass(x(col), 12, row);
            }
        }
        return LocalAction.lava(x(a), 11, z, x(b), 11, end, true);
    }

    void build() {
        // Neither stairwell shares a wall opening with the gallery or either workshop.
        masonry(9, 13, 9, 21, 19, 18);
        masonry(9, 13, 2, 9, 19, 8);
        masonry(2, 13, 14, 8, 19, 14);
        masonry(8, 13, 15, 8, 19, 28);
        masonry(22, 13, 2, 22, 19, 22);
        masonry(23, 13, 22, 28, 19, 22);
        c.fillAir(14, 13, 12, 16, 16, 17);
        c.fillAir(left(9, 13), 13, 12, right(9, 13), 15, 13);
        grille(14, 13, 18, 16, 16, 18);
        grille(8, 13, 22, 8, 16, 24);
        c.placeDungeonIronDoor(x(22), 13, 20, mirrored ? Direction.EAST : Direction.WEST, p);
        c.placeDungeonIronDoor(x(22), 16, 5, mirrored ? Direction.WEST : Direction.EAST, p);
        hearth();
        stampingMill();
        distributor();
        upperPress();
        feedGallery();
        returnPassage();
    }

    private void hearth() {
        // Black ribs, a stepped lintel and three separate pilot windows above the portcullis.
        for (int col : new int[]{9, 13, 17, 21}) {
            c.fill(col, 13, 19, col, 19, 19, Blocks.POLISHED_BASALT);
            for (int y : new int[]{13, 16, 19}) c.set(col, y, 19, Blocks.CHISELED_POLISHED_BLACKSTONE);
            c.set(col, 17, 19, Blocks.GILDED_BLACKSTONE);
            c.stair(col, 18, 20, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.TOP);
        }
        c.fill(10, 19, 18, 20, 19, 18, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int col : new int[]{11, 15, 19}) {
            c.fill(col - 1, 19, 19, col + 1, 19, 19, Blocks.WAXED_CUT_COPPER);
            c.set(col, 19, 19, Blocks.GILDED_BLACKSTONE);
            c.set(col, 17, 18, p.unbreakableWall());
            c.placePuzzleGate(col, 18, 19, col, 18, 19, false);
            c.set(col, 18, 18, p.unbreakableWall());
            c.placeSealedGlass(col, 18, 17);
            c.set(col, 18, 16, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(col, 19, 18, p.unbreakableWall());
            for (int side : new int[]{-1, 1}) c.set(col + side, 18, 18, p.unbreakableTrim());
        }
        for (int col : new int[]{10, 20}) {
            c.hangingLantern(col, 20, 3, 24, Blocks.LANTERN);
            c.hangingLantern(col, 20, 2, 27, Blocks.SOUL_LANTERN);
        }
        for (int col : new int[]{13, 17}) {
            c.fill(col, 12, 20, col, 12, 28, Blocks.POLISHED_BLACKSTONE_BRICKS);
            for (int z : new int[]{21, 25, 28}) c.set(col, 12, z, Blocks.GILDED_BLACKSTONE);
        }
        for (int z : new int[]{22, 27}) {
            c.fill(9, 19, z, 21, 19, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            for (int col : new int[]{12, 18}) c.hangingLantern(col, 19, 1, z, Blocks.LANTERN);
        }
        for (int z : new int[]{12, 16}) {
            c.set(15, 16, z, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(15, 12, z, Blocks.GILDED_BLACKSTONE);
        }
        c.hangingLantern(x(5), 20, 3, 11, Blocks.SOUL_LANTERN);
        c.hangingLantern(x(8), 20, 2, 8, Blocks.SOUL_LANTERN);
        for (int col = 4; col <= 14; col++) c.set(x(col), 12, 12, p.unbreakableTrim());

        // The same crimson frame as F1, now at eye level with a clear line of sight.
        List<LocalCondition> seal = new ArrayList<>();
        for (int col = 10; col <= 12; col++) {
            for (int y = 13; y <= 15; y++) {
                int west = x(col), east = x(30 - col);
                c.set(west, y, 16, Blocks.SHROOMLIGHT);
                c.placeSealedGlass(east, y, 18);
                c.air(east, y, 17);
                if (col == 11 || y == 14) {
                    c.placeSealedGlass(west, y, 18);
                    c.set(west, y, 17, ZSSRegistries.QUAKE_STONE.get().defaultBlockState()
                            .setValue(MechanismBlocks.QuakeStone.MEDALLION_ONLY, true));
                    seal.add(LocalCondition.blockAir(west, y, 17));
                } else {
                    c.placeSealedRedGlass(west, y, 18);
                    c.set(west, y, 17, Blocks.SHROOMLIGHT);
                }
            }
            c.set(x(col), 16, 18, Blocks.WAXED_CUT_COPPER);
            c.set(x(30 - col), 16, 18, Blocks.WAXED_CUT_COPPER);
        }
        c.placePuzzleController(x(11), 16, 17, seal,
                List.of(LocalAction.lava(x(10), 13, 17, x(12), 15, 17, true),
                        LocalAction.lava(x(3), 13, 22, x(3), 15, 24, true),
                        channel(11, 19, 11, 23), channel(5, 23, 10, 23),
                        LocalAction.openGateWithChime(x(8), 13, 22, x(8), 16, 24)), false, false);
    }

    private void stampingMill() {
        // The first hot channel ends at a wall furnace directly opposite the entry.
        // Its backing and both ends are sealed even if the player mines the trim.
        masonry(2, 13, 21, 4, 19, 25);
        c.fillAir(x(3), 13, 22, x(3), 15, 24);
        c.set(x(2), 14, 23, Blocks.SHROOMLIGHT);
        for (int z = 22; z <= 24; z++) {
            for (int y = 13; y <= 15; y++) c.placeSealedGlass(x(4), y, z);
            c.set(x(4), 16, z, z == 23 ? Blocks.GILDED_BLACKSTONE : Blocks.WAXED_CUT_COPPER);
        }
        weight(4, 26, 2);
        masonry(2, 13, 15, 7, 14, 19);
        for (int col : new int[]{3, 7}) {
            c.fill(x(col), 15, 15, x(col), 19, 15, Blocks.POLISHED_BASALT);
            c.set(x(col), 16, 15, Blocks.GILDED_BLACKSTONE);
            c.hangingLantern(x(col), 20, 2, 20, Blocks.LANTERN);
        }
        for (int col : new int[]{4, 6}) {
            c.inlayPegHeight(x(col), 15, 15, 3, Blocks.SHROOMLIGHT);
            c.set(x(col), 14, 19, Blocks.WAXED_CUT_COPPER);
        }
        int ram = x(5);
        c.set(ram, 13, 19, Blocks.GILDED_BLACKSTONE);
        c.placeWeightSocket(ram, 14, 19, Direction.SOUTH, false);
        c.placePeg(ram, 13, 21, ZSSRegistries.PEG_WOODEN.get(), 3);
        c.placePeg(ram, 15, 16, ZSSRegistries.PEG_RUSTY.get(), 0);
        grille(5, 16, 16, 5, 16, 16);
        c.placePuzzleGate(ram, 15, 15, ram, 15, 15, true);
        c.set(ram, 14, 15, Blocks.GILDED_BLACKSTONE);
        c.placePuzzleController(ram, 12, 21, List.of(LocalCondition.weightSocket(ram, 14, 19, true)),
                List.of(LocalAction.extendPeg(ram, 13, 21),
                        LocalAction.openGate(ram, 16, 16, ram, 16, 16)), true, true);
        c.placePuzzleController(ram, 14, 16,
                List.of(LocalCondition.controllerTriggered(x(11), 16, 17),
                        LocalCondition.weightSocket(ram, 14, 19, true), LocalCondition.pegCleared(ram, 15, 16)),
                List.of(LocalAction.spawnKeyChest(ram, 15, 15, Direction.SOUTH),
                        channel(7, 20, 9, 20), channel(13, 20, 21, 20),
                        LocalAction.lava(x(18), 13, 17, x(20), 15, 17, true)), false, false);
    }

    private void distributor() {
        // Two opposing inspection ports look into ONE crystal. The hot side shuts
        // behind the gold stroke. The bypass stays open even if a weight is removed.
        masonry(23, 13, 12, 28, 19, 12);
        masonry(24, 13, 11, 26, 17, 13);
        masonry(24, 13, 14, 26, 16, 14);
        grille(27, 13, 12, 28, 16, 12);
        int valve = x(25), hot = x(24), cold = x(26);
        for (int col : new int[]{hot, cold}) {
            c.set(col, 14, 14, Blocks.GILDED_BLACKSTONE);
            c.set(col, 14, 11, Blocks.WAXED_OXIDIZED_CUT_COPPER);
            c.set(col, 15, 14, Blocks.SHROOMLIGHT);
            c.set(col, 15, 11, Blocks.PEARLESCENT_FROGLIGHT);
            c.placeSealedGlass(col, 15, 12);
        }
        c.hangingLantern(x(27), 20, 3, 19, Blocks.LANTERN);
        c.hangingLantern(x(28), 20, 3, 10, Blocks.SOUL_LANTERN);
        c.placeWeightSocket(hot, 13, 17, false);
        c.set(hot, 12, 17, Blocks.GILDED_BLACKSTONE);
        c.placeWeightSocket(cold, 13, 8, false);
        c.set(cold, 12, 8, Blocks.GILDED_BLACKSTONE);
        c.set(valve, 14, 13, ZSSRegistries.TIME_BLOCK.get().defaultBlockState()
                .setValue(MechanismBlocks.TimeBlock.OCARINA_ONLY, true));
        c.set(valve, 14, 12, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(PuzzleMechanismBlocks.CrystalSwitch.DIRECT_ONLY, true));
        c.placePuzzleGate(valve, 14, 14, valve, 14, 14, true);
        grille(25, 14, 11, 25, 14, 11);
        // Side windows show the blue crystal even while the solid time stone hides its face.
        c.placeSealedGlass(hot, 14, 12);
        c.placeSealedGlass(cold, 14, 12);
        c.placeSealedGlass(x(23), 14, 12);
        c.placeSealedGlass(x(23), 14, 13);
        c.placeSealedGlass(hot, 14, 13);
        c.placeSealedGlass(cold, 14, 13);
        c.placePuzzleController(valve, 13, 13,
                List.of(LocalCondition.controllerTriggered(x(5), 14, 16), LocalCondition.doorUnlocked(x(22), 13, 20),
                        LocalCondition.weightSocket(hot, 13, 17, true)),
                List.of(channel(24, 15, 24, 16), LocalAction.lava(hot, 15, 13, hot, 16, 13, true)), true, true);
        c.fillAir(hot, 15, 13, hot, 16, 13);
        c.placeSealedGlass(hot, 15, 14);
        c.placeSealedGlass(hot, 16, 14);
        c.placeSealedGlass(x(23), 15, 13);
        c.placeSealedGlass(x(23), 16, 13);
        // Melting the time plug releases the casting channel up to the gold shutter.
        c.placePuzzleController(valve, 13, 12,
                List.of(LocalCondition.weightSocket(hot, 13, 17, true), LocalCondition.timeBlock(valve, 14, 13, true)),
                List.of(channel(25, 14, 28, 14)), false, true);
        c.placePuzzleController(valve, 12, 12,
                List.of(LocalCondition.weightSocket(hot, 13, 17, true), LocalCondition.timeBlock(valve, 14, 13, true),
                        LocalCondition.crystal(valve, 14, 12, true)),
                List.of(LocalAction.closeGate(valve, 14, 14, valve, 14, 14),
                        LocalAction.openGateWithChime(x(27), 13, 12, x(28), 16, 12),
                        channel(28, 4, 28, 12), channel(27, 4, 27, 4)), false, false);

        weight(26, 4, 3);
        // The opposite counterweight exposes a wooden release. Driving it pins the
        // rear shutter open. Both feed lines must still be live to cast the second key.
        int release = x(27);
        c.set(release, 12, 6, Blocks.GILDED_BLACKSTONE);
        c.placePeg(release, 13, 6, ZSSRegistries.PEG_WOODEN.get(), 0);
        grille(27, 14, 6, 27, 14, 6);
        c.placePuzzleController(cold, 11, 8,
                List.of(LocalCondition.controllerTriggered(valve, 12, 12),
                        LocalCondition.weightSocket(cold, 13, 8, true), LocalCondition.weightSocket(hot, 13, 17, true)),
                List.of(channel(26, 6, 26, 7), LocalAction.openGate(release, 14, 6, release, 14, 6)), true, true);
        c.placePuzzleController(release, 12, 6,
                List.of(LocalCondition.controllerTriggered(valve, 12, 12), LocalCondition.pegCleared(release, 13, 6),
                        LocalCondition.weightSocket(cold, 13, 8, true), LocalCondition.weightSocket(hot, 13, 17, true)),
                List.of(channel(26, 9, 26, 11), LocalAction.openGateWithChime(valve, 14, 11, valve, 14, 11)), false, false);
    }

    private void upperPress() {
        // The same ram/weight step as the first mill, but the casting is above it.
        masonry(23, 13, 2, 24, 15, 6);
        int lift = x(24), stairs = x(23), valve = x(25);
        // Glazed side wall: the casting is visible from the workshop but cannot
        // be looted or used to unlock the door in mid-jump from the lower floor.
        for (int z = 2; z <= 5; z++) {
            for (int y = 16; y <= 19; y++) c.placeSealedGlass(lift, y, z);
        }
        c.placeWeightSocket(lift, 14, 6, Direction.SOUTH, false);
        c.set(lift, 13, 6, Blocks.GILDED_BLACKSTONE);
        c.set(lift, 15, 6, Blocks.WAXED_CUT_COPPER);
        c.placePeg(lift, 13, 8, ZSSRegistries.PEG_WOODEN.get(), 3);
        grille(24, 14, 7, 24, 14, 7);
        grille(23, 16, 6, 24, 18, 6);
        c.placePuzzleController(lift, 12, 8, List.of(LocalCondition.weightSocket(lift, 14, 6, true)),
                List.of(LocalAction.extendPeg(lift, 13, 8)), true, true);
        c.placePuzzleController(lift, 13, 4, List.of(LocalCondition.controllerTriggered(lift, 13, 5),
                        LocalCondition.weightSocket(lift, 14, 6, true)),
                List.of(LocalAction.openGate(stairs, 16, 6, lift, 18, 6)), false, true);
        c.placePuzzleGate(stairs, 16, 3, stairs, 16, 3, true);
        // A separate lock immediately in front of the chest. Once driven home,
        // the horizontal bolt may spring back without shutting the player out.
        grille(23, 16, 4, 23, 19, 4);
        c.placePuzzleController(stairs, 13, 4,
                List.of(LocalCondition.controllerTriggered(lift, 13, 5), LocalCondition.pegExact(x(3), 14, 23, 3)),
                List.of(LocalAction.openGateWithChime(stairs, 16, 4, stairs, 19, 4)), false, false);
        c.set(stairs, 15, 3, Blocks.GILDED_BLACKSTONE);
        c.set(stairs, 16, 2, Blocks.PEARLESCENT_FROGLIGHT);
        for (int i = 0; i < 3; i++) {
            if (i > 0) masonry(23, 13, 9 - i, 23, 12 + i, 9 - i);
            c.stair(stairs, 13 + i, 9 - i, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
            grille(23, 14 + i, 9 - i, 23, 18, 9 - i);
        }
        // Leave the hot and cold weights free for reuse once the mold has cooled.
        List<LocalAction> cast = new ArrayList<>();
        cast.add(LocalAction.spawnKeyChest(stairs, 16, 3, Direction.SOUTH));
        cast.add(LocalAction.lava(x(3), 13, 22, x(3), 15, 24, false));
        cast.add(LocalAction.quenchWall(x(4), 13, 22, x(4), 15, 24));
        cast.add(LocalAction.placeBlock(x(3), 14, 23, ZSSRegistries.PEG_RUSTY.getId().toString(),
                mirrored ? Direction.WEST : Direction.EAST));
        cast.add(LocalAction.clearVolume(lift, 14, 7, lift, 14, 7));
        cast.add(channel(23, 10, 24, 10));
        for (int col : new int[]{11, 15, 19}) {
            cast.add(LocalAction.lava(col, 13, 10, col, 17, 10, true));
            cast.add(LocalAction.clearVolume(col, 18, 18, col, 18, 18));
            cast.add(LocalAction.lava(col, 18, 18, col, 18, 18, true));
        }
        c.placePuzzleController(lift, 13, 5,
                List.of(LocalCondition.controllerTriggered(x(27), 12, 6), LocalCondition.crystal(valve, 14, 12, false),
                        LocalCondition.weightSocket(x(26), 13, 8, true), LocalCondition.weightSocket(lift, 13, 17, true)),
                cast, false, false);
        c.placePuzzleController(stairs, 13, 5,
                List.of(LocalCondition.controllerTriggered(lift, 13, 5), LocalCondition.gateOpen(stairs, 16, 4),
                        LocalCondition.doorUnlocked(x(22), 16, 5)),
                List.of(LocalAction.openGateWithChime(stairs, 14, 7, stairs, 18, 9),
                        LocalAction.openGate(x(21), 13, 9, x(21), 16, 9),
                        LocalAction.openGate(x(21), 13, 19, x(21), 16, 19),
                        LocalAction.openGate(11, 17, 9, 19, 17, 9)), false, false);
    }

    private void feedGallery() {
        // The approach faces the back of the furnace. Stepped viewing platforms
        // provide eye-level access to each nozzle and a view down to the catch basins.
        masonry(10, 13, 2, 21, 15, 5);
        masonry(10, 13, 6, 21, 14, 6);
        masonry(10, 13, 7, 21, 13, 7);
        for (int col = 10; col <= 21; col++) {
            c.stair(x(col), 15, 6, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
            c.stair(x(col), 14, 7, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
            c.stair(x(col), 13, 8, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
        }
        for (int col : new int[]{9, 13, 17, 21}) {
            if (col == x(9)) continue; // The stairwell divider is only one block thick.
            c.fill(col, 13, 8, col, 19, 8, Blocks.POLISHED_BASALT);
            c.set(col, 17, 8, Blocks.GILDED_BLACKSTONE);
            c.set(col, 13, 8, Blocks.CHISELED_POLISHED_BLACKSTONE);
            c.stair(col, 18, 7, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH, Half.TOP);
        }
        List<LocalCondition> sealed = new ArrayList<>();
        sealed.add(LocalCondition.controllerTriggered(x(23), 13, 5));
        sealed.add(LocalCondition.forgeSet(15, 17, 10, 4));
        for (int col : new int[]{11, 15, 19}) {
            c.fill(col - 1, 19, 9, col + 1, 19, 9, Blocks.WAXED_CUT_COPPER);
            c.set(col, 19, 9, Blocks.GILDED_BLACKSTONE);
            c.fill(col, 15, 3, col, 15, 5, Blocks.WAXED_CUT_COPPER);
            c.hangingLantern(col, 20, 1, 3, Blocks.SOUL_LANTERN);
            c.fillUnbreakable(col, 13, 6, col, 15, 7, p);
            c.set(col, 15, 7, Blocks.GILDED_BLACKSTONE);
            for (int side : new int[]{-1, 1}) {
                c.fill(col + side, 13, 9, col + side, 18, 9, Blocks.POLISHED_BLACKSTONE_BRICKS);
                c.set(col + side, 18, 9, Blocks.OCHRE_FROGLIGHT);
                c.set(col + side, 17, 9, Blocks.GILDED_BLACKSTONE);
            }
            c.fillAir(col, 13, 10, col, 17, 10);
            c.placeWeightSocket(col, 18, 10, Direction.DOWN, false);
            c.air(col, 18, 9);
            c.placePuzzleGate(col, 17, 9, col, 17, 9, false);
            for (int y = 13; y < 17; y++) c.placeSealedGlass(col, y, 9);
            c.set(col, 12, 10, Blocks.GILDED_BLACKSTONE);
            c.set(col, 12, 8, Blocks.PEARLESCENT_FROGLIGHT);
            // The lamp at the front and the actual lava column share a reversible controller.
            c.placePuzzleController(col, 19, 10,
                    List.of(LocalCondition.controllerTriggered(x(23), 13, 5), LocalCondition.weightSocket(col, 18, 10, true)),
                    List.of(LocalAction.lava(col, 13, 10, col, 17, 10, false),
                            LocalAction.lava(col, 18, 18, col, 18, 18, false),
                            LocalAction.openGate(col, 18, 19, col, 18, 19)),
                    true, true);
            sealed.add(LocalCondition.weightSocket(col, 18, 10, true));
            sealed.add(LocalCondition.blockAir(col, 13, 10));
        }
        c.placePuzzleController(15, 17, 17, sealed,
                List.of(LocalAction.closeGate(11, 17, 9, 19, 17, 9),
                        LocalAction.openGateWithChime(14, 13, 18, 16, 16, 18)), false, false);
    }

    // Opening the gallery makes a short two-way route through the side of the
    // furnace. The exit passage remains walled off until all three pours stop.
    private void returnPassage() {
        int lane = x(21);
        c.fillAir(lane, 13, 8, lane, 16, 18);
        c.stair(lane, 13, 8, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH, Half.BOTTOM);
        grille(21, 13, 9, 21, 16, 9);
        grille(21, 13, 19, 21, 16, 19);
        for (int y = 13; y <= 15; y++) c.placeSealedGlass(x(20), y, 17);
        for (int z : new int[]{10, 14, 18}) {
            c.set(lane, 16, z, Blocks.PEARLESCENT_FROGLIGHT);
            c.set(lane, 12, z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
        }
    }
}
