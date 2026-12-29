package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

/**
 * Dispatcher and shared Overworld surface-entrance + biome-decor utilities for the three
 * 3-floor Overworld Zelda puzzle chambers:
 * <ul>
 *   <li>{@link BombChamberBuilder} (3 variants, 31x31x31)</li>
 *   <li>{@link TimeCorridorBuilder} (2 variants, 31x33x31)</li>
 *   <li>{@link StrengthTrialBuilder} (2 variants, 31x31x31)</li>
 * </ul>
 */
public final class OverworldPuzzleChambers {
    public static final String HINT_BOMB = "message.zeldaswordskills_remastered.chamber.hint.bomb";
    public static final String HINT_TIME = "message.zeldaswordskills_remastered.chamber.hint.time";
    public static final String HINT_STRENGTH = "message.zeldaswordskills_remastered.chamber.hint.strength";

    /** Shared horizontal center of the Overworld spiral entrance shaft across all 31x31 chambers. */
    public static final int ENTRANCE_CX = 15;
    public static final int ENTRANCE_CZ = 3;

    record BiomeDecor(
            Block accentBlock,
            Block poolLight,
            Block foliageBlock,
            Block crateBlock,
            Block secondaryWall
    ) {
        static BiomeDecor stoneRuin() {
            return new BiomeDecor(Blocks.MOSSY_STONE_BRICKS, Blocks.SEA_LANTERN, Blocks.MOSS_BLOCK,
                    Blocks.BARREL, Blocks.CRACKED_STONE_BRICKS);
        }

        static BiomeDecor desertTomb() {
            return new BiomeDecor(Blocks.ORANGE_TERRACOTTA, Blocks.GLOWSTONE, Blocks.SANDSTONE,
                    Blocks.BARREL, Blocks.RED_SANDSTONE);
        }

        static BiomeDecor frostCrypt() {
            return new BiomeDecor(Blocks.PACKED_ICE, Blocks.SEA_LANTERN, Blocks.SNOW_BLOCK,
                    Blocks.BARREL, Blocks.BLUE_ICE);
        }

        static BiomeDecor timeSanctuary() {
            return new BiomeDecor(Blocks.AMETHYST_BLOCK, Blocks.SEA_LANTERN, Blocks.QUARTZ_PILLAR,
                    Blocks.BOOKSHELF, Blocks.SMOOTH_QUARTZ);
        }

        static BiomeDecor fortressHammer() {
            return new BiomeDecor(Blocks.GILDED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.POLISHED_BASALT,
                    Blocks.BARREL, Blocks.DEEPSLATE_TILES);
        }
    }

    private OverworldPuzzleChambers() {}

    public static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant,
                             int paletteStyle, int surfaceRelY) {
        Palette palette = paletteFor(theme, paletteStyle);
        BiomeDecor decor = decorFor(theme, paletteStyle);
        int clampedVariant = Math.floorMod(variant, theme.variantCount());
        switch (theme) {
            case BOMB_CHAMBER -> BombChamberBuilder.build(canvas, theme, clampedVariant, palette, decor, surfaceRelY);
            case TIME_CORRIDOR -> TimeCorridorBuilder.build(canvas, theme, clampedVariant, palette, decor, surfaceRelY);
            case STRENGTH_TRIAL -> StrengthTrialBuilder.build(canvas, theme, clampedVariant, palette, decor, surfaceRelY);
            default -> throw new IllegalArgumentException("Not an Overworld chamber theme: " + theme);
        }
        int entryY = Math.max(theme.height() + 3, surfaceRelY) + 1;
        int circleZ = theme == PuzzleChamberTheme.STRENGTH_TRIAL ? 24 : 25;
        canvas.placeReturnCircle(11, 3, circleZ, canvas.toWorld(ENTRANCE_CX, entryY, ENTRANCE_CZ + 3));
    }

    static Palette paletteFor(PuzzleChamberTheme theme, int style) {
        return switch (theme) {
            case TIME_CORRIDOR -> Palette.timeSanctuary();
            case STRENGTH_TRIAL -> Palette.fortressHammer();
            default -> switch (Math.floorMod(style, 3)) {
                case 1 -> Palette.desertTomb();
                case 2 -> Palette.frostCrypt();
                default -> Palette.stoneRuin();
            };
        };
    }

    static BiomeDecor decorFor(PuzzleChamberTheme theme, int style) {
        return switch (theme) {
            case TIME_CORRIDOR -> BiomeDecor.timeSanctuary();
            case STRENGTH_TRIAL -> BiomeDecor.fortressHammer();
            default -> switch (Math.floorMod(style, 3)) {
                case 1 -> BiomeDecor.desertTomb();
                case 2 -> BiomeDecor.frostCrypt();
                default -> BiomeDecor.stoneRuin();
            };
        };
    }

    /**
     * Builds a deeply buried 100% unbreakable-cased 5x5 spiral crypt stairwell ascending from Floor B1
     * ({@code b1FloorY}) up through >= 10 blocks of undisturbed terrain to a compact ancient surface ruin
     * pavilion at {@code surfaceRelY}.
     *
     * <p>The stairwell occupies {@code x = 13..17, z = 1..5}, exiting South into Floor B1 through a
     * framed archway at {@code x = 14..16, y = b1FloorY + 1 .. b1FloorY + 4, z = 5}. It never breaches
     * any other part of the underground roof.
     */
    static void buildSealedSurfaceEntrance(PuzzleChamberCanvas canvas, int b1FloorY, int undergroundRoofY,
                                           int surfaceRelY, Palette palette, BiomeDecor decor) {
        int topY = Math.max(undergroundRoofY + 4, surfaceRelY);
        int cx = ENTRANCE_CX;
        int cz = ENTRANCE_CZ;

        // 1. Sealed 5x5 unbreakable spiral stairwell from B1 floor all the way up to surface ground
        canvas.buildUnbreakableSpiralStairwell(cx, cz, b1FloorY, topY, palette);

        // 2. Clean archway at the bottom of the stairwell opening South into Floor B1's entry hall
        canvas.carveArchwayZ(cx, b1FloorY, cz + 2, 1, 4, palette);
        // Ensure unobstructed headroom right inside the south exit of the spiral shaft
        canvas.fillAir(cx - 1, b1FloorY + 1, cz + 1, cx + 1, b1FloorY + 4, cz + 1);
        // Make sure the bottom-most step transitions cleanly at b1FloorY + 1 on the east/west side
        canvas.set(cx + 1, b1FloorY + 1, cz + 1, palette.unbreakableTrim());

        // 3. Compact surface ruin pavilion anchored at topY (x = 11..19, z = 0..7)
        if (!canvas.clipIntersects(cx - 4, topY - 4, 0, cx + 4, topY + 7, cz + 4)) return;

        // Grounded foundation skirt extending 4 blocks down beneath uneven slopes (outside the shaft tube)
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = 0; z <= cz + 4; z++) {
                boolean insideShaft = Math.abs(x - cx) <= 2 && Math.abs(z - cz) <= 2;
                if (!insideShaft) {
                    for (int y = topY - 4; y <= topY; y++) {
                        canvas.set(x, y, z, y == topY ? palette.floorPrimary() : palette.wallPrimary());
                    }
                }
            }
        }

        // Clear air inside the surface pavilion (preserving the spiral throat opening at x=cx-1..cx+1, z=cz-1..cz+1)
        canvas.fillAir(cx - 3, topY + 1, 1, cx + 3, topY + 5, cz + 3);
        // Clear the top cap of the stairwell throat so the player can step down cleanly from the South/North side
        canvas.fillAir(cx - 1, topY + 1, cz - 1, cx + 1, topY + 5, cz + 1);
        canvas.set(cx, topY, cz, palette.unbreakableTrim());
        canvas.set(cx, topY + 1, cz, palette.pillarBlock());
        canvas.standingLantern(cx, topY + 2, cz, palette.lanternBlock());

        // Open entry doorway on the South side of the pavilion rim so player walks straight onto the spiral top
        canvas.fillAir(cx - 1, topY + 1, cz + 2, cx + 1, topY + 4, cz + 4);
        canvas.fill(cx - 1, topY, cz + 2, cx + 1, topY, cz + 4, palette.floorPrimary());

        // Four weathered corner columns & ruined stone pavilion roof
        int[][] corners = {
                {cx - 4, 0}, {cx + 4, 0}, {cx - 4, cz + 4}, {cx + 4, cz + 4}
        };
        for (int[] c : corners) {
            canvas.pillar(c[0], topY, topY + 5, c[1], palette);
            canvas.slab(c[0], topY + 6, c[1], palette.slabBlock(), SlabType.BOTTOM);
        }
        // Low ruined perimeter parapet walls & mossy/biome accents
        for (int x = cx - 3; x <= cx + 3; x++) {
            if (Math.abs(x - cx) >= 2) {
                canvas.set(x, topY + 1, 0, palette.wallFenceBlock());
                canvas.set(x, topY + 1, cz + 4, palette.wallFenceBlock());
            }
            canvas.set(x, topY + 5, 0, palette.trimBlock());
            canvas.set(x, topY + 5, cz + 4, palette.trimBlock());
        }
        for (int z = 1; z <= cz + 3; z++) {
            if (z != cz) {
                canvas.set(cx - 4, topY + 1, z, palette.wallFenceBlock());
                canvas.set(cx + 4, topY + 1, z, palette.wallFenceBlock());
            }
            canvas.set(cx - 4, topY + 5, z, palette.trimBlock());
            canvas.set(cx + 4, topY + 5, z, palette.trimBlock());
        }
        // Decorative pitched ruin canopy (open skylight center over the central lantern)
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = 1; z <= cz + 3; z++) {
                boolean rim = x == cx - 3 || x == cx + 3 || z == 1 || z == cz + 3;
                if (rim) {
                    canvas.slab(x, topY + 6, z, palette.slabBlock(), SlabType.BOTTOM);
                }
            }
        }
        // North and South entry arch crests + standing lanterns
        canvas.stair(cx - 2, topY + 4, cz + 4, palette.stairBlock(), Direction.WEST, Half.TOP);
        canvas.stair(cx + 2, topY + 4, cz + 4, palette.stairBlock(), Direction.EAST, Half.TOP);
        canvas.standingLantern(cx - 2, topY + 2, cz + 4, palette.lanternBlock());
        canvas.standingLantern(cx + 2, topY + 2, cz + 4, palette.lanternBlock());
        // Biome accent scatter on corners
        canvas.set(cx - 3, topY, 1, decor.foliageBlock());
        canvas.set(cx + 3, topY, 1, decor.foliageBlock());
        canvas.placeJar(cx - 3, topY + 1, 1);
        canvas.placeJar(cx + 3, topY + 1, 1);
    }
}
