package zeldaswordskills_remastered.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.data.DungeonLootTables;

import java.util.Locale;

/**
 * The five biome-classified 3-floor puzzle chamber themes (three Overworld, two Nether),
 * each locatable via /locate structure and supporting multiple architectural variants.
 */
public enum PuzzleChamberTheme implements StringRepresentable {
    BOMB_CHAMBER("bomb_chamber", false, 3, 31, 31, 31, 10),
    TIME_CORRIDOR("time_corridor", false, 2, 31, 33, 31, 10),
    STRENGTH_TRIAL("strength_trial", false, 2, 31, 31, 31, 10),
    GRAPPLE_SANCTUM("grapple_sanctum", true, 2, GrappleSanctumBuilder.WIDTH,
            GrappleSanctumBuilder.HEIGHT, GrappleSanctumBuilder.DEPTH, 2),
    MAGMA_VAULT("magma_vault", true, 2, 31, 33, 31, 2);

    public static final Codec<PuzzleChamberTheme> CODEC = StringRepresentable.fromEnum(PuzzleChamberTheme::values);

    private final String id;
    private final boolean nether;
    private final int variantCount;
    private final int width;
    private final int height;
    private final int depth;
    private final int surfaceDepth;

    PuzzleChamberTheme(String id, boolean nether, int variantCount, int width, int height, int depth, int surfaceDepth) {
        this.id = id;
        this.nether = nether;
        this.variantCount = variantCount;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.surfaceDepth = surfaceDepth;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public ResourceLocation structureId() {
        return ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, id);
    }

    public ResourceLocation biomeTagId() {
        return ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, "has_structure/" + id);
    }

    public ResourceLocation lootTable() {
        return DungeonLootTables.puzzleChamber(id);
    }

    public boolean isNether() {
        return nether;
    }

    public int variantCount() {
        return variantCount;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int depth() {
        return depth;
    }

    /** Minimum natural terrain cover (in blocks) above the underground dungeon roof for Overworld themes. */
    public int surfaceDepth() {
        return surfaceDepth;
    }

    public static PuzzleChamberTheme byName(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        for (PuzzleChamberTheme theme : values()) {
            if (theme.id.equals(lower)) return theme;
        }
        return BOMB_CHAMBER;
    }
}
