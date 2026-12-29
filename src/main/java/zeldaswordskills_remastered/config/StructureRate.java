package zeldaswordskills_remastered.config;

import net.minecraft.resources.ResourceLocation;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;

import java.util.List;
import java.util.Locale;

public enum StructureRate {
    DESERT_DUNGEON, EARTH_DUNGEON, FOREST_DUNGEON, ICE_DUNGEON, WATER_DUNGEON, FIRE_DUNGEON, END_DUNGEON,
    BOMB_CHAMBER, TIME_CORRIDOR, STRENGTH_TRIAL, GRAPPLE_SANCTUM, MAGMA_VAULT, FAIRY_POOL, FAIRY_ROOT;

    public static final List<Double> STEPS = List.of(
            0.0, 0.2, 0.4, 0.6, 0.8, 1.0, 1.2, 1.4, 1.6, 1.8, 2.0, 2.5, 3.0);
    private final String id = name().toLowerCase(Locale.ROOT);

    public String id() { return id; }

    public double multiplier() {
        return ZSSConfig.SERVER.structureMultipliers.get(this).get().doubleValue();
    }

    public boolean enabled() {
        return ZSSConfig.SERVER.generateStructures.get() && multiplier() > 0;
    }

    public static boolean isValid(Object value) {
        return value instanceof Number n && STEPS.contains(n.doubleValue());
    }

    public static StructureRate find(ResourceLocation name) {
        if (name == null || !name.getNamespace().equals(ZeldaSwordSkills_Remastered.MOD_ID)) return null;
        for (var rate : values()) if (rate.id.equals(name.getPath())) return rate;
        return null;
    }
}
