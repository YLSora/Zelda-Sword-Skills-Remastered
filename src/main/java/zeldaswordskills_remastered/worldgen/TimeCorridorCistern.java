package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks.CrestKind;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks.CrystalSwitch;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.OverworldPuzzleChambers.BiomeDecor;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalAction;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.LocalCondition;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

import java.util.List;

/**
 * B3. Follow the blue water from the gallery to the first pump and the second key.
 * The gold stair leads to the bridge, then along the gold inlay to the outer pump wing.
 * All coordinates below describe the west-first plan, before mirroring and rotation.
 */
record TimeCorridorCistern(PuzzleChamberCanvas c, Palette p, BiomeDecor decor, boolean mirrored) {
    private int x(int col) { return mirrored ? 30 - col : col; }
    private int left(int a, int b) { return mirrored ? x(b) : a; }
    private int right(int a, int b) { return mirrored ? x(a) : b; }

    void build(PuzzleChamberTheme theme) {
        // A continuous deck at y=6 separates the two plans except at the three shafts.
        c.fillUnbreakable(2, 3, 2, 28, 10, 28, p);
        arrival();
        northGallery();
        firingRanges();
        lowerPassages();
        sideWells();
        pumpRooms();
        vault(theme);
        wireIntake();
        wirePumps();
        wireBridge();
    }

    private void arrival() {
        // The stairs open south at (4, 3, 6). From here all three well mouths are visible.
        low(2, 8, 28, 11);
        low(2, 7, 6, 7);
        for (int col : new int[]{7, 12, 18, 23}) {
            c.pillar(x(col), 3, 5, 8, p);
            c.pillar(x(col), 3, 5, 11, p);
            set(col, 5, 9, Blocks.CHISELED_QUARTZ_BLOCK);
            set(col, 5, 10, Blocks.CHISELED_QUARTZ_BLOCK);
        }
        for (int col : new int[]{4, 10, 15, 20, 26}) {
            mark(col, 2, 9, col == 10 ? Blocks.AMETHYST_BLOCK : Blocks.CHISELED_QUARTZ_BLOCK);
        }
        // A shot past the stairwell opens the rain well. The wall blocks melee and explosions.
        low(8, 2, 11, 6);
        slit(10, 4, 7, false);
        target(10, 4, 2);
        set(10, 5, 2, decor.poolLight());

        // A shelf breaks the return drop once the north relay empties the well.
        c.fillAir(13, 3, 13, 17, 10, 17);
        c.fill(x(13), 3, 14, x(13), 3, 16, p.unbreakableTrim());
        for (int col : new int[]{13, 17}) {
            set(col, 2, 15, decor.poolLight());
            set(col, 10, 15, decor.poolLight());
        }
        c.placeAncientCrest(15, 6, 12, CrestKind.HYDRO, false);
        for (int col : new int[]{13, 17}) {
            set(col, 5, 11, decor.poolLight());
            c.unbreakablePillar(x(col), 6, 10, 12, p);
        }
    }

    // Both wings extend beyond the main hall without moving the rotation centre.
    static BoundingBox relayRoom(boolean mirrored) {
        return new BoundingBox(mirrored ? 1 : 21, 6, -7, mirrored ? 9 : 29, 11, 0);
    }

    static BoundingBox pumpWing(boolean mirrored) {
        return new BoundingBox(mirrored ? 29 : -10, 0, 19, mirrored ? 40 : 1, 11, 29);
    }

    private void northGallery() {
        high(2, 8, 17, 11);
        high(8, 2, 12, 9);
        high(13, 2, 17, 5);
        high(19, 2, 28, 5);
        timeDoor(18, 7, 4);
        c.placeHookTargetAll(15, 9, 11);

        // Shoot north across the gallery wall. The grille is flush with the
        // corridor and the time block sits directly behind it in the outer wall.
        BoundingBox room = relayRoom(mirrored);
        c.buildUnbreakableRoom(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ(), p);
        slit(25, 8, 0, true);
        target(25, 8, -5);
        set(25, 9, -6, decor.poolLight());
        for (int col : new int[]{23, 27}) {
            c.unbreakablePillar(x(col), 7, 10, -6, p);
            set(col, 7, -5, Blocks.AMETHYST_BLOCK);
        }

        // Both rows of masonry between this landing and the gallery stay intact.
        high(19, 8, 28, 11);
        for (int col : new int[]{20, 27}) set(col, 10, 9, decor.poolLight());
        c.fill(left(22, 26), 6, 11, right(22, 26), 6, 11, poolWall(false));
        mark(15, 6, 10, Blocks.PRISMARINE_BRICKS);
        mark(10, 6, 4, Blocks.CHISELED_QUARTZ_BLOCK);
        mark(17, 6, 4, Blocks.AMETHYST_BLOCK);
        mark(25, 6, 4, Blocks.AMETHYST_BLOCK);
        for (int col : new int[]{6, 12}) c.archRibZ(x(col), 10, 8, 11, p);
        for (int col : new int[]{10, 15, 21, 26}) c.hangingLantern(x(col), 11, 1, 3, p.lanternBlock());
        c.hangingLantern(x(4), 11, 1, 10, p.lanternBlock());
        c.placeJar(x(9), 7, 2);
        c.placeJar(x(27), 7, 5);
    }

    private void sideWells() {
        for (boolean blue : new boolean[]{true, false}) {
            int a = blue ? 3 : 24, b = a + 3;
            int lane = a + 2;
            int inset = blue ? 1 : 0;
            Block lining = poolWall(blue);
            // Leave the original masonry between the waterline band, jambs and diamonds.
            c.fillAir(left(a, b), 3, 13, right(a, b), 10, 17);
            for (int z : new int[]{12, 18}) {
                c.fill(left(a, b), 6, z, right(a, b), 6, z, lining);
                for (int col : new int[]{a, b}) {
                    c.fill(x(col), 4, z, x(col), 5, z, lining);
                }
                for (int post : new int[]{a + inset - 1, b - inset + 1}) {
                    c.fill(x(post), 8, z, x(post), 9, z, lining);
                }
            }
            for (int col : new int[]{a - 1, b + 1}) {
                c.fill(x(col), 6, 13, x(col), 6, 17, lining);
                for (int y : new int[]{4, 8}) {
                    set(col, y - 1, 15, lining);
                    set(col, y, 14, lining);
                    set(col, y, 16, lining);
                    set(col, y + 1, 15, lining);
                }
            }
            // Pull up to the far ledge. The near landing is flush with the full pool.
            c.fill(left(a + inset, b - inset), 7, 18, right(a + inset, b - inset), 7, 18, lining);
            c.placeHookTargetAll(x(lane), 10, 19);
            set(lane, 2, 19, lining);
            for (int col : new int[]{a, b}) {
                set(col, 2, 15, decor.poolLight());
                set(col, 10, 15, decor.poolLight());
            }
        }
    }

    private Block poolWall(boolean blue) {
        return blue ? ZSSRegistries.BLUE_CISTERN_WALL.get() : ZSSRegistries.GOLD_CISTERN_WALL.get();
    }

    private void pumpRooms() {
        // From the lower lobby, enter through the blue arch, then turn left
        // behind a time door. The solid partition extends all the way to the deck.
        Block blue = poolWall(true), gold = poolWall(false);
        low(13, 2, 18, 4);
        c.fillAir(x(17), 3, 6, x(17), 5, 6);
        timeDoor(17, 3, 5);
        c.placeDungeonIronDoor(x(17), 3, 7, Direction.NORTH, p);
        for (int col : new int[]{16, 18}) c.fill(x(col), 3, 7, x(col), 5, 7, blue);
        set(17, 5, 7, blue);
        set(17, 2, 6, decor.poolLight());
        set(17, 5, 6, Blocks.AMETHYST_BLOCK);
        c.fill(left(14, 17), 2, 4, right(14, 17), 2, 4, blue);
        for (int col : new int[]{13, 15}) {
            c.fill(x(col), 3, 2, x(col), 5, 2, blue);
            set(col, 5, 4, decor.poolLight());
        }
        set(14, 3, 3, blue);
        set(14, 5, 2, blue);
        c.set(x(14), 4, 3, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(CrystalSwitch.DIRECT_ONLY, true).setValue(CrystalSwitch.ACTIVE, true));

        goldPumpRoom(gold);
    }

    private void goldPumpRoom(Block gold) {
        // The stair starts beyond the gallery wall. Only the gate and its
        // illuminated lintel are visible from the bridge.
        BoundingBox room = pumpWing(mirrored);
        c.fillUnbreakable(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ(), p);
        c.buildUnbreakableRoom(room.minX(), 2, 19, room.maxX(), 7, 24, p);
        c.buildUnbreakableRoom(room.minX(), 2, 24, room.maxX(), 9, 29, p);
        c.fill(left(1, 14), 6, 27, right(1, 14), 6, 27, gold);
        set(1, 6, 26, gold);
        for (int z : new int[]{26, 27}) {
            set(1, 10, z, gold);
            for (int col = -3; col <= 0; col++) {
                int y = col + 6;
                if (y > 3) c.fill(x(col), 3, z, x(col), y - 1, z, p.unbreakableTrim());
                c.stair(x(col), y, z, p.stairBlock(), mirrored ? Direction.WEST : Direction.EAST, Half.BOTTOM);
                c.fillAir(x(col), y + 1, z, x(col), 9, z);
            }
        }
        set(4, 10, 27, Blocks.AIR);

        // The lit opening, water crest and intake controller share a column.
        c.fillAir(left(-7, -5), 2, 25, right(-7, -5), 2, 26);
        c.fill(left(-7, -5), 1, 25, right(-7, -5), 1, 26, Blocks.PRISMARINE_BRICKS);
        for (int col : new int[]{-8, -4}) c.fill(x(col), 2, 25, x(col), 2, 26, gold);
        c.fill(left(-7, -5), 2, 24, right(-7, -5), 2, 24, gold);
        c.fill(left(-7, -5), 2, 27, right(-7, -5), 2, 27, gold);
        c.fill(left(-7, -2), 6, 24, right(-7, -2), 6, 24, gold);
        c.placeAncientCrest(x(-6), 5, 24, CrestKind.HYDRO, false);
        set(-6, 3, 24, gold);
        set(-6, 4, 23, Blocks.SEA_LANTERN);
        set(-6, 3, 23, gold);
        for (int col : new int[]{-8, -2}) {
            set(col, 8, 28, decor.poolLight());
            set(col, 6, 21, decor.poolLight());
        }
        target(-8, 4, 21);
        set(-8, 3, 21, gold);
        set(-8, 5, 21, gold);
        // The lower shortcut rejoins the drained blue outlet below the intact deck.
        low(1, 22, 7, 23);
        set(3, 5, 22, decor.poolLight());
    }

    private void firingRanges() {
        // Two independent approaches from the side wells. The centre span initially
        // has no access from either end. Each time door is opposite its firing slit.
        for (int col : new int[]{4, 26}) {
            int dial = col == 4 ? 10 : 20;
            high(col - 2, 19, col + 2, 22);
            high(dial - 1, 19, dial + 1, 22);
            timeDoor(col, 7, 23);
            slit(dial, 8, 23, true);
            target(dial, 8, 18);
            set(dial, 9, 18, decor.poolLight());
            mark(col, 6, 21, Blocks.AMETHYST_BLOCK);
            c.hangingLantern(x(col - 1), 11, 1, 20, p.lanternBlock());
        }
        high(2, 24, 12, 28);
        high(18, 24, 28, 28);
        high(14, 24, 16, 28);
        high(14, 19, 16, 22);
        slit(15, 8, 23, true);
        // Leave a solid back wall at z=18. Swimmers in the rain well must not
        // be able to hit the final crystal from behind.
        target(15, 8, 19);
        set(15, 9, 19, decor.poolLight());
        c.set(15, 7, 24, p.unbreakableTrim());
        for (int col : new int[]{4, 10, 15, 20, 26}) {
            c.archRibZ(x(col), 10, 24, 28, p);
            mark(col, 6, 26, Blocks.AMETHYST_BLOCK);
        }
        // Paired lamps read the two side solutions. Inlaid squares are the target
        // colours, and the central slit must be clear while both outer ones are solid.
        for (int col : new int[]{13, 17}) {
            set(col, 8, 22, decor.poolLight());
            set(col == 13 ? 14 : 16, 9, 24, col == 13 ? Blocks.BLUE_CONCRETE : Blocks.GOLD_BLOCK);
            c.set(x(col), 7, 23, p.unbreakableFloor());
        }
        set(15, 10, 24, Blocks.GOLD_BLOCK);
        c.set(x(6), 7, 25, p.unbreakableTrim());
        c.placeCandleCluster(x(5), 7, 25, Blocks.BLUE_CANDLE, 2, true);
        c.placeJar(x(27), 7, 27);
    }

    private void lowerPassages() {
        // A single turn connects the drained blue outlet to the old key room.
        // Only the return passage from the outer pump opens into this hall.
        low(2, 19, 11, 20);
        low(9, 18, 11, 18);
        c.fill(left(4, 9), 2, 19, right(4, 9), 2, 19, poolWall(true));
        low(9, 13, 11, 16);
        timeDoor(10, 3, 17);
        c.set(x(10), 3, 14, p.unbreakableTrim());
        target(9, 4, 14);
        set(9, 3, 14, poolWall(false));
        c.placeCandleCluster(x(9), 3, 16, Blocks.YELLOW_CANDLE, 2, true);
        mark(10, 2, 19, Blocks.AMETHYST_BLOCK);
        set(10, 5, 15, decor.poolLight());
        set(5, 5, 20, decor.poolLight());

        // The second key admits the player to the foot of the gold stair.
        // Its shutter is in the same room as the firing mark.
        low(19, 13, 21, 14);
        low(19, 16, 22, 19);
        c.placeDungeonIronDoor(x(20), 3, 15, Direction.SOUTH, p);
        set(20, 5, 14, Blocks.CHISELED_QUARTZ_BLOCK);
        for (int col : new int[]{19, 21}) set(col, 5, 14, poolWall(false));
        set(20, 5, 13, decor.poolLight());
        mark(20, 2, 19, Blocks.AMETHYST_BLOCK);
        c.fillAir(left(13, 18), 4, 19, right(13, 18), 4, 19);
        c.placeTimeBlock(x(17), 4, 19, false);
        set(19, 5, 19, Blocks.AMETHYST_BLOCK);
        target(13, 4, 19);
        set(13, 5, 19, decor.poolLight());
        c.fill(x(21), 3, 16, x(21), 5, 16, poolWall(false));
        c.fillAir(x(22), 7, 12, x(22), 9, 15);
        for (int z = 13; z <= 16; z++) {
            int y = 19 - z;
            if (y > 3) c.fill(x(22), 3, z, x(22), y - 1, z, p.unbreakableTrim());
            c.fillAir(x(22), y + 1, z, x(22), 9, z);
            c.stair(x(22), y, z, p.stairBlock(), Direction.NORTH, Half.BOTTOM);
        }
        set(22, 10, 14, decor.poolLight());
        set(22, 6, 17, poolWall(false));
        // A separate east channel runs around the control booth to the vault.
        low(24, 19, 28, 21);
        low(17, 21, 23, 21);
        set(26, 5, 20, decor.poolLight());
        set(20, 5, 21, decor.poolLight());
    }

    private void vault(PuzzleChamberTheme theme) {
        // The return circle is always at world-local (11, 3, 25), even in the mirror.
        low(9, 23, 21, 28);
        for (int col : new int[]{10, 12, 18, 20}) {
            set(col, 5, 24, decor.poolLight());
            set(col, 5, 27, Blocks.CHISELED_QUARTZ_BLOCK);
        }
        for (int col = 13; col <= 17; col++) {
            c.stair(x(col), 3, 25, p.stairBlock(), Direction.SOUTH, Half.BOTTOM);
            c.fill(x(col), 3, 26, x(col), 3, 27, p.unbreakableTrim());
        }
        set(14, 3, 27, Blocks.AMETHYST_BLOCK);
        set(16, 3, 27, Blocks.AMETHYST_BLOCK);
        set(15, 5, 28, decor.poolLight());
        c.placeChest(15, 4, 27, Direction.NORTH, theme.lootTable());
        for (int col : new int[]{13, 17}) c.placeCandleCluster(x(col), 4, 27, Blocks.CYAN_CANDLE, 3, true);
        for (int col : new int[]{10, 20}) c.placeJar(x(col), 3, 27);

        // The royal cache still has its own optional two-wide seal under the east gallery.
        low(23, 23, 28, 28);
        for (int z : new int[]{25, 26}) {
            set(21, 5, z, Blocks.GOLD_BLOCK);
            for (int y = 3; y <= 4; y++) c.placeRoyalBlock(x(22), y, z, false);
        }
        mark(26, 2, 25, Blocks.GOLD_BLOCK);
        c.set(x(26), 3, 25, p.unbreakableTrim());
        c.placeChest(x(26), 4, 25, mirrored ? Direction.EAST : Direction.WEST, DungeonLootTables.PUZZLE_BONUS_CACHE);
        for (int z : new int[]{23, 27}) c.placeCandleCluster(x(26), 3, z, Blocks.YELLOW_CANDLE, 3, true);
    }

    private void wireIntake() {
        once(10, 7, List.of(phase(10, 4, 7, true), lit(10, 4, 2, true)), gate(14, 3, 12, 16, 5, 12));
        // Only a local performance can charge the crest. A completed intake never
        // replays its fill actions, including on a chunk reload or a later storm.
        c.placePuzzleController(15, 2, 12, List.of(LocalCondition.crest(15, 6, 12, true), open(15, 3, 12)), List.of(
                LocalAction.closeGate(14, 3, 12, 16, 5, 12), gate(14, 7, 12, 16, 9, 12),
                LocalAction.floodWater(13, 3, 13, 17, 6, 17),
                LocalAction.floodWater(left(3, 6), 3, 13, right(3, 6), 6, 17),
                LocalAction.floodWater(left(24, 27), 3, 13, right(24, 27), 6, 17)), false, false);

        // Both marks reach both time blocks. The first song opens the door
        // and blocks the shot. The second closes the door and clears both shutters.
        follow(25, 8, List.of(phase(18, 8, 4, false)), gate(24, 8, 1, 26, 8, 1));
        once(25, 10, List.of(open(15, 7, 12), open(25, 8, 1), lit(25, 8, -5, true),
                        phase(25, 8, 0, true), phase(18, 8, 4, false)),
                gate(18, 7, 5, 18, 9, 5), gate(4, 7, 12, 5, 9, 12), gate(4, 8, 18, 5, 10, 18),
                LocalAction.drainWater(13, 3, 13, 17, 6, 17), LocalAction.openGate(14, 3, 12, 16, 5, 12),
                LocalAction.dischargeCrest(15, 6, 12, "message.zeldaswordskills_remastered.chamber.hint.cistern"));
        once(10, 18, List.of(open(4, 8, 18), lit(10, 8, 18, true), phase(10, 8, 23, true)),
                LocalAction.spawnKeyChest(x(6), 8, 25, Direction.NORTH), gate(5, 7, 23, 5, 9, 23));
    }

    private void wirePumps() {
        // The first key runs the blue pump. Its lower outlet is the only way
        // to key two. The switch beside that chest opens the shortcut and lobby grille.
        once(14, 3, List.of(open(5, 7, 23), LocalCondition.doorUnlocked(x(17), 3, 7), lit(14, 4, 3, false)),
                drain(true), gate(4, 3, 12, 5, 5, 12), gate(4, 3, 18, 5, 5, 18),
                LocalAction.spawnKeyChest(x(10), 4, 14, Direction.SOUTH), lamp(14, 4, 3));
        once(9, 14, List.of(open(4, 3, 18), lit(9, 4, 14, true)),
                gate(10, 3, 12, 10, 5, 12), gate(19, 3, 12, 21, 5, 12));

        // The illuminated inlet arms the whole outer room. Only the basin fills.
        once(-6, 24, List.of(open(-6, 4, 24), LocalCondition.crest(x(-6), 5, 24, true)),
                LocalAction.floodWater(left(-7, -5), 2, 25, right(-7, -5), 2, 26),
                gate(-3, 3, 24, -2, 5, 24));
        once(-8, 22, List.of(open(-3, 3, 24), lit(-8, 4, 21, true)),
                drain(false), gate(25, 3, 12, 26, 5, 12), gate(25, 3, 18, 26, 5, 18),
                LocalAction.drainWater(left(-7, -5), 2, 25, right(-7, -5), 2, 26),
                gate(6, 3, 21, 7, 5, 21), gate(17, 3, 22, 21, 5, 22), lamp(-8, 4, 21));
    }

    private LocalAction drain(boolean blue) {
        int a = blue ? 3 : 24;
        return LocalAction.drainWater(left(a, a + 3), 3, 13, right(a, a + 3), 6, 17);
    }

    private LocalAction lamp(int col, int y, int z) {
        return LocalAction.placeBlock(x(col), y, z, "minecraft:sea_lantern", Direction.UP);
    }

    private void wireBridge() {
        once(17, 19, List.of(open(20, 3, 12), LocalCondition.doorUnlocked(x(20), 3, 15),
                        phase(17, 4, 19, true), lit(13, 4, 19, true)),
                gate(22, 3, 17, 22, 5, 17), gate(18, 7, 10, 18, 9, 10),
                gate(24, 7, 12, 27, 9, 12), gate(24, 8, 18, 27, 10, 18));
        // Keep the two wings separate until the gold shot. The bridge now opens
        // right in front of the player, without a third trip to the lower hall.
        once(20, 18, List.of(open(26, 8, 18), lit(10, 8, 18, true), lit(20, 8, 18, true), phase(20, 8, 23, true)),
                gate(25, 7, 23, 25, 9, 23), gate(13, 7, 24, 13, 10, 28), gate(17, 7, 24, 17, 10, 28));

        // Each lamp needs both its crystal colour AND a solid outer shutter.
        follow(13, 23, List.of(lit(10, 8, 18, false), phase(10, 8, 23, false)), gate(13, 8, 23, 13, 8, 23));
        follow(17, 23, List.of(lit(20, 8, 18, true), phase(20, 8, 23, false)), gate(17, 8, 23, 17, 8, 23));
        follow(15, 22, List.of(open(13, 7, 25), open(13, 8, 23), open(17, 8, 23)),
                gate(15, 8, 22, 15, 8, 22));
        once(15, 19, List.of(open(15, 8, 22), phase(15, 8, 23, true), lit(15, 8, 19, true)),
                gate(1, 7, 26, 1, 9, 27), gate(-6, 4, 24, -6, 4, 24), lamp(1, 10, 26), lamp(1, 10, 27));
    }

    // The intake and the releases are one-shot. Reversible controllers only move shutters.
    private void follow(int col, int z, List<LocalCondition> checks, LocalAction... actions) {
        c.placePuzzleController(x(col), 1, z, checks, List.of(actions), true, true);
    }

    private void once(int col, int z, List<LocalCondition> checks, LocalAction... actions) {
        c.placePuzzleController(x(col), 1, z, checks, List.of(actions), false, false);
    }

    private LocalCondition lit(int col, int y, int z, boolean yellow) {
        return LocalCondition.crystal(x(col), y, z, yellow);
    }

    private LocalCondition open(int col, int y, int z) {
        return LocalCondition.gateOpen(x(col), y, z);
    }

    private LocalCondition phase(int col, int y, int z, boolean clear) {
        return LocalCondition.timeBlock(x(col), y, z, clear);
    }

    private LocalAction gate(int a, int y, int z, int b, int top, int end) {
        c.placePuzzleGate(left(a, b), y, z, right(a, b), top, end, false);
        return LocalAction.openGate(left(a, b), y, z, right(a, b), top, end);
    }

    private void target(int col, int y, int z) {
        c.set(x(col), y - 1, z, p.unbreakableTrim());
        c.set(x(col), y, z, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(CrystalSwitch.DIRECT_ONLY, true));
    }

    // One responding block per door. A song on the other deck must never
    // separate the two halves by reaching only one of them.
    private void timeDoor(int col, int y, int z) {
        c.placeTimeBlock(x(col), y + 1, z, false);
        follow(col, z, List.of(phase(col, y+1, z, true)), gate(col, y, z, col, y, z));
        c.set(x(col), y + 2, z, p.unbreakableTrim());
    }

    private void slit(int col, int y, int z, boolean clear) {
        c.placeTimeBlock(x(col), y, z, clear);
        c.set(x(col), y + 1, z, p.unbreakableTrim());
        for (int dx : new int[]{-1, 1}) c.set(x(col + dx), y, z, p.unbreakableFloor());
    }

    private void mark(int col, int y, int z, Block accent) {
        if (y == 6) {
            // The upper firing marks double as the ceiling of the vault and pump room.
            c.set(x(col), y, z, p.unbreakableTrim());
            set(col, 10, z, decor.poolLight());
            for (int d : new int[]{-1, 1}) {
                c.set(x(col + d), y, z, p.unbreakableWall());
                set(col + d, 10, z, accent);
            }
            return;
        }
        set(col, y, z, decor.poolLight());
        for (int d : new int[]{-1, 1}) {
            set(col + d, y, z, accent);
            set(col, y, z + d, Blocks.DEEPSLATE_TILES);
        }
    }

    private void set(int col, int y, int z, Block block) {
        c.set(x(col), y, z, block);
    }

    private void low(int a, int z, int b, int end) {
        c.fillAir(left(a, b), 3, z, right(a, b), 5, end);
    }

    private void high(int a, int z, int b, int end) {
        c.fillAir(left(a, b), 7, z, right(a, b), 10, end);
        c.fill(left(a, b), 6, z, right(a, b), 6, end, p.unbreakableFloor());
    }

}
