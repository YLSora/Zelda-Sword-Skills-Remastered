package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.config.StructureRate;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.mixin.StructurePlacementAccessor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

public final class StructureRates {
    private StructureRates() {}

    public static List<Holder<StructureSet>> apply(List<Holder<StructureSet>> sets) {
        if (!ZSSConfig.SERVER_SPEC.isLoaded()
                || ZSSConfig.SERVER.structureMultipliers.values().stream().allMatch(v -> v.get().doubleValue() == 1.0)) return sets;
        var result = new ArrayList<Holder<StructureSet>>();
        for (var holder : sets) {
            if (!(holder.value().placement() instanceof RandomSpreadStructurePlacement spread)
                    || !holder.is(key -> key.location().getNamespace().equals(ZeldaSwordSkills_Remastered.MOD_ID))) {
                result.add(holder);
                continue;
            }
            var entries = holder.value().structures();
            int[] rates = new int[entries.size()];
            var limits = new TreeSet<Integer>();
            for (int i = 0; i < entries.size(); i++) {
                var rate = entries.get(i).structure().unwrapKey().map(key -> StructureRate.find(key.location()));
                rates[i] = (int) Math.round(10 * rate.map(StructureRate::multiplier).orElse(1.0));
                if (rates[i] > 0) limits.add(rates[i]);
            }
            if (Arrays.stream(rates).allMatch(n -> n == 10)) {
                result.add(holder);
                continue;
            }
            // A single-entry set ignores vanilla weights. Scale the number of candidate positions
            // per entry instead. Where several entries share a position, keep vanilla weighted retries.
            int start = 0;
            for (int limit : limits) {
                var eligible = new ArrayList<StructureSelectionEntry>();
                for (int i = 0; i < rates.length; i++) if (rates[i] >= limit) eligible.add(entries.get(i));
                while (start < limit) {
                    int layer = start / 10;
                    int end = Math.min(limit, (layer + 1) * 10);
                    var placement = start == 0 && end == 10 ? spread
                            : new Candidate(spread, (StructurePlacementAccessor) spread, layer, start % 10, end - layer * 10);
                    result.add(Holder.direct(new StructureSet(List.copyOf(eligible), placement)));
                    start = end;
                }
            }
        }
        return List.copyOf(result);
    }

    private static final class Candidate extends RandomSpreadStructurePlacement {
        private final int layer, from, to;

        Candidate(RandomSpreadStructurePlacement original, StructurePlacementAccessor rules, int layer, int from, int to) {
            super(rules.getLocateOffset(), rules.getFrequencyReductionMethod(), rules.getFrequency(), rules.getSalt(),
                    rules.getExclusionZone(), original.spacing(), original.separation(), original.spreadType());
            this.layer = layer;
            this.from = from;
            this.to = to;
        }

        @Override
        public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
            ChunkPos base = super.getPotentialStructureChunk(seed, x, z);
            if (layer == 0) return base;
            // Shift within the original cell, keeping the separation from neighbouring cells.
            return layer == 1 ? new ChunkPos(shift(base.x), base.z) : new ChunkPos(base.x, shift(base.z));
        }

        private int shift(int coordinate) {
            int span = spacing() - separation();
            int offset = Math.floorMod(coordinate, spacing());
            return coordinate - offset + (offset + span / 2) % span;
        }

        @Override
        protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
            if (!super.isPlacementChunk(state, x, z)) return false;
            long seed = state.getLevelSeed();
            int roll = Math.floorMod(RandomSupport.mixStafford13(seed ^ ChunkPos.asLong(x, z)), 10);
            return roll >= from && roll < to;
        }
    }
}
