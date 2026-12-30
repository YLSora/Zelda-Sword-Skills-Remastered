package zeldaswordskills_remastered.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.registry.ZSSRegistries;

/** Repeat before vanilla rarity and position rolls so each attempt gets its own location. */
public final class FeatureRatePlacement extends RepeatingPlacement {
    public static final Codec<FeatureRatePlacement> CODEC = Codec.STRING.<FeatureRatePlacement>comapFlatMap(
            key -> ZSSConfig.SERVER.featureMultipliers.containsKey(key)
                    ? DataResult.success(new FeatureRatePlacement(key))
                    : DataResult.error(() -> "Unknown feature multiplier: " + key),
            placement -> placement.key).fieldOf("feature").codec();

    private final String key;

    private FeatureRatePlacement(String key) {
        this.key = key;
    }

    @Override
    protected int count(RandomSource random, BlockPos pos) {
        double rate = ZSSConfig.SERVER.featureMultipliers.get(key).get().doubleValue();
        int attempts = (int) rate;
        // Keep the original random sequence at 1x.
        return rate > attempts && random.nextDouble() < rate - attempts ? attempts + 1 : attempts;
    }

    @Override
    public PlacementModifierType<?> type() {
        return ZSSRegistries.FEATURE_RATE.get();
    }
}
