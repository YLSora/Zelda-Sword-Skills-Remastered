package zeldaswordskills_remastered.mixin;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zeldaswordskills_remastered.worldgen.PuzzleChamberStructure;
import zeldaswordskills_remastered.worldgen.RoyalCastleStructure;

@Mixin(GeodeFeature.class)
public abstract class GeodeFeatureMixin {
    // Geodes can write into a previously decorated neighbor, including the air inside a room.
    // Consult the region's structure references before the first write, regardless of chunk order.
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void zss$avoidChambers(FeaturePlaceContext<GeodeConfiguration> context,
                                  CallbackInfoReturnable<Boolean> result) {
        if (!(context.level() instanceof WorldGenRegion region)) return;
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        int min = context.config().minGenOffset;
        int max = context.config().maxGenOffset;
        var from = context.origin().offset(min, min, min);
        var to = context.origin().offset(max, max, max);
        BoundingBox area = BoundingBox.fromCorners(from, to);
        for (ChunkPos chunk : ChunkPos.rangeClosed(new ChunkPos(from), new ChunkPos(to)).toList()) {
            for (var start : structures.startsForStructure(chunk,
                    s -> s instanceof PuzzleChamberStructure || s instanceof RoyalCastleStructure)) {
                if (start.getBoundingBox().intersects(area)) {
                    result.setReturnValue(false);
                    return;
                }
            }
        }
    }
}
