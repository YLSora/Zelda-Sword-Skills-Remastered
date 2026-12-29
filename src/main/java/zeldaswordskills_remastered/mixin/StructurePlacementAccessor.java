package zeldaswordskills_remastered.mixin;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

/** Preserve vanilla placement rules when adding candidates for a higher generation rate. */
@Mixin(StructurePlacement.class)
public interface StructurePlacementAccessor {
    @Accessor Vec3i getLocateOffset();
    @Accessor StructurePlacement.FrequencyReductionMethod getFrequencyReductionMethod();
    @Accessor float getFrequency();
    @Accessor int getSalt();
    @Accessor Optional<StructurePlacement.ExclusionZone> getExclusionZone();
}
