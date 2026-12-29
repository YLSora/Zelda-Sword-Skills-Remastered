package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas.Palette;

/**
 * Dispatcher and shared Nether portal utilities for the two 3-floor ascending Nether Zelda puzzle chambers:
 * <ul>
  *   <li>{@link GrappleSanctumBuilder} (2 variants, 53x41x53)</li>
 *   <li>{@link MagmaVaultBuilder} (2 variants, 31x33x31)</li>
 * </ul>
 */
public final class NetherPuzzleChambers {
    public static final String HINT_GRAPPLE = "message.zeldaswordskills_remastered.chamber.hint.grapple";
    public static final String HINT_MAGMA = "message.zeldaswordskills_remastered.chamber.hint.magma";

    /** Shared Nether portal centerline on the North face (z = 0..2). */
    public static final int PORTAL_CX = 15;
    public static final int PORTAL_FLOOR_Y = 2;

    private NetherPuzzleChambers() {}

    public static void build(PuzzleChamberCanvas canvas, PuzzleChamberTheme theme, int variant, int paletteStyle) {
        Palette palette = theme == PuzzleChamberTheme.MAGMA_VAULT
                ? Palette.netherMagma()
                : Palette.netherBlackstone();
        int clampedVariant = Math.floorMod(variant, theme.variantCount());
        switch (theme) {
            case GRAPPLE_SANCTUM -> GrappleSanctumBuilder.build(canvas, theme, clampedVariant, palette);
            case MAGMA_VAULT -> MagmaVaultBuilder.build(canvas, theme, clampedVariant, palette);
            default -> throw new IllegalArgumentException("Not a Nether chamber theme: " + theme);
        }
        if (theme == PuzzleChamberTheme.MAGMA_VAULT) {
            var entrance = canvas.toWorld(canvas.width() / 2, PORTAL_FLOOR_Y + 1, 1);
            canvas.placeReturnCircle(12, MagmaVaultBuilder.F3_STAND_Y, 6, entrance);
        }
    }

    /**
     * Carves a grand 5-wide x 4-tall Nether cavern entrance portal on the z = 0..2 face centered at
     * {@code PORTAL_CX = 15}, framed completely in unbreakable dungeon masonry (preserving the solid
     * {@code y = 0} unbreakable outer floor shell beneath it).
     */
    static void buildSealedNetherPortal(PuzzleChamberCanvas canvas, int floorY, Palette palette, BlockState frame) {
        int cx = canvas.width() / 2;
        // Solid unbreakable apron & foundation beneath the portal threshold (y = 0..floorY)
        canvas.fill(cx - 4, 0, 0, cx + 4, floorY, 2, palette.unbreakableWall());
        canvas.fill(cx - 3, floorY, 0, cx + 3, floorY, 2, palette.unbreakableFloor());

        // Monumental unbreakable portal surround with overhead canopy protecting entry from falling lava/fungi
        canvas.fill(cx - 4, floorY + 1, 0, cx + 4, floorY + 6, 1, frame);
        canvas.fill(cx - 4, floorY + 5, 0, cx + 4, floorY + 6, 2, frame);

        // Clear 5-wide x 4-tall entrance opening (x = cx-2..cx+2, y = floorY+1..floorY+4, z = 0..2)
        canvas.fillAir(cx - 2, floorY + 1, 0, cx + 2, floorY + 4, 2);

        // Decorative inner arch corbels and soul/nether lanterns seated cleanly inside the unbreakable frame
        canvas.stair(cx - 2, floorY + 4, 0, palette.stairBlock(), Direction.WEST, Half.TOP);
        canvas.stair(cx + 2, floorY + 4, 0, palette.stairBlock(), Direction.EAST, Half.TOP);
        canvas.stair(cx - 2, floorY + 4, 1, palette.stairBlock(), Direction.WEST, Half.TOP);
        canvas.stair(cx + 2, floorY + 4, 1, palette.stairBlock(), Direction.EAST, Half.TOP);
        canvas.standingLantern(cx - 3, floorY + 1, 2, palette.lanternBlock());
        canvas.standingLantern(cx + 3, floorY + 1, 2, palette.lanternBlock());
        canvas.hangingLantern(cx, floorY + 5, 0, 1, palette.lanternBlock());

        // Clean carved stone threshold leading from portal into F1 vestibule (no floor carpets)
        for (int z = 0; z <= 2; z++) {
            canvas.set(cx, floorY, z, frame);
        }
    }
}
