package zeldaswordskills_remastered.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import zeldaswordskills_remastered.worldgen.StructureRates;

import java.util.List;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class StructureRatesMixin {
    // Both generation and /locate build their indexes from this per-dimension list.
    @ModifyArg(method = {"createForNormal", "createForFlat"}, index = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;<init>(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/biome/BiomeSource;JJLjava/util/List;)V"))
    private static List<Holder<StructureSet>> zss$applyRates(List<Holder<StructureSet>> sets) {
        return StructureRates.apply(sets);
    }
}
