package zeldaswordskills_remastered.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.block.CeramicJarBlock;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Shared server-side explosion helper for ZSS bombs, bomb arrows, bomb flowers, and Blast Mask.
 * Converts blastable SecretStones cleanly and applies tuned blast resistance so a single bomb
 * opens a crisp passage through cracked secret stone while leaving unbreakable dungeon masonry intact.
 */
public final class ZSSBombExplosion {
    private static final float CONVERTED_SECRET_RESISTANCE = 1.2F;

    private ZSSBombExplosion() {}

    static boolean inWater(Level level, Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        FluidState fluid = level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) && point.y < pos.getY() + fluid.getHeight(level, pos);
    }

    public static class BombCalculator extends ExplosionDamageCalculator {
        private final float damageScale;

        private BombCalculator(float radius, boolean projectile, boolean weakWaterBomb) {
            // Vanilla already accounts for distance and exposure. Its maximum is 7 * diameter + 1.
            float peak = weakWaterBomb ? 3.0F : 15.0F;
            damageScale = projectile ? peak / (14.0F * radius + 1.0F) : 1.0F;
        }

        public float scaleDamage(float vanillaDamage) {
            return vanillaDamage * damageScale;
        }
    }

    public static void explode(ServerLevel level, @Nullable Entity source, @Nullable ServerPlayer owner,
                               double x, double y, double z, float baseRadius,
                               ZSSBlockInteractions.ExplosionKind kind, boolean fire,
                               boolean griefsBlocks, Level.ExplosionInteraction interaction) {
        boolean projectile = source instanceof ThrownBomb || source instanceof AbstractArrow;
        boolean weakWaterBomb = projectile && level.dimension() == Level.NETHER
                && kind == ZSSBlockInteractions.ExplosionKind.WATER_BOMB;
        float radius = weakWaterBomb ? 1.0F : baseRadius;
        BlockPos center = BlockPos.containing(x, y, z);
        Vec3 blast = new Vec3(x, y, z);
        Map<BlockPos, BlockState> convertedSecrets = new HashMap<>();
        if (griefsBlocks) {
            int scan = (int) Math.ceil(radius);
            BlockPos.betweenClosed(center.offset(-scan, -scan, -scan), center.offset(scan, scan, scan)).forEach(pos -> {
                if (weakWaterBomb && !pos.closerToCenterThan(blast, radius + 0.5)) return;
                BlockState before = level.getBlockState(pos);
                // Break jars in the block phase, after this blast has damaged nearby item entities.
                if (before.getBlock() instanceof CeramicJarBlock) return;
                // A closed shutter must protect the crack or switch behind it. Cast only for
                // potential targets, not for every stone in the surrounding dungeon shell.
                if (before.getBlock() instanceof MechanismBlocks.SecretStone) {
                    if (before.getValue(MechanismBlocks.SecretStone.UNBREAKABLE)) return;
                    if (!exposed(level, source, blast, pos, convertedSecrets)) return;
                    // Leave the plug intact when the explosion falls short of its crystal.
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockPos behind = pos.relative(side);
                        if (level.getBlockState(behind).getOptionalValue(PuzzleMechanismBlocks.CrystalSwitch.BOMB_ONLY).orElse(false)
                                && !bombReaches(source, blast, radius, behind)) return;
                    }
                } else if (before.getBlock() instanceof PuzzleMechanismBlocks.CrystalSwitch) {
                    if (!exposed(level, source, blast, pos, convertedSecrets)) return;
                    // The key switch is two steps above the high passage. Check where the throw began.
                    if (before.getValue(PuzzleMechanismBlocks.CrystalSwitch.RAISED)
                            && source instanceof ThrownBomb bomb && bomb.launchFloor() < pos.getY() - 2) return;
                    if (before.getValue(PuzzleMechanismBlocks.CrystalSwitch.BOMB_ONLY)) {
                        // An impact on the plug or the rear of the conduit also counts.
                        if (bombReaches(source, blast, radius, pos)) {
                            PuzzleMechanismBlocks.CrystalSwitch.onBombBlast(level, pos, before);
                        }
                        return;
                    }
                }
                // A switch responding to a blast must keep its own explosion resistance.
                if (before.getBlock() instanceof ZSSBlockInteractions.Explodable reactive
                        && reactive.onZssExplosion(level, pos, before, kind, owner)
                        && before.getBlock() instanceof MechanismBlocks.SecretStone) {
                    convertedSecrets.put(pos.immutable(), level.getBlockState(pos));
                }
                if (kind == ZSSBlockInteractions.ExplosionKind.WATER_BOMB && level.getBlockState(pos).is(Blocks.FIRE)) {
                    level.removeBlock(pos, false);
                }
            });
        }

        ExplosionDamageCalculator calculator = new BombCalculator(radius, projectile, weakWaterBomb) {
            private final Map<BlockPos, Boolean> keyRoomFixtures = new HashMap<>();

            @Override
            public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter reader, BlockPos pos,
                                                               BlockState state, FluidState fluid) {
                // Jars resist ordinary explosions but can be shattered by Zelda bombs.
                if (state.getBlock() instanceof CeramicJarBlock) return Optional.of(0F);
                if (convertedSecrets.containsKey(pos)) {
                    return Optional.of(CONVERTED_SECRET_RESISTANCE);
                }
                // Protect the two stair rows, key chest and ceiling light during repeated timed throws.
                if (state.getBlock() instanceof StairBlock || state.is(Blocks.CHEST)
                        || state.is(Blocks.SEA_LANTERN) || state.is(Blocks.GLOWSTONE)) {
                    if (keyRoomFixtures.computeIfAbsent(pos.immutable(), p -> BlockPos.findClosestMatch(p, 3, 3,
                            at -> reader.getBlockState(at).getOptionalValue(PuzzleMechanismBlocks.CrystalSwitch.RAISED)
                                    .orElse(false)).isPresent())) {
                        return Optional.of(3600000.0F);
                    }
                }
                if (kind == ZSSBlockInteractions.ExplosionKind.WATER_BOMB
                        && (fluid.is(FluidTags.WATER) || state.is(Blocks.WATER))) {
                    return Optional.of(0.0F);
                }
                if (kind == ZSSBlockInteractions.ExplosionKind.FIRE_BOMB
                        && (fluid.is(FluidTags.LAVA) || state.is(Blocks.LAVA))) {
                    return Optional.of(0.0F);
                }
                return super.getBlockExplosionResistance(explosion, reader, pos, state, fluid);
            }
        };

        level.explode(source, null, calculator, x, y, z, radius, fire,
                griefsBlocks ? interaction : Level.ExplosionInteraction.NONE);
        // Vanilla explosion rays can randomly leave one of the two doorway blocks intact.
        // Finish only the exposed, converted inner panel, before notifying the puzzle.
        if (!convertedSecrets.isEmpty()) {
            convertedSecrets.forEach((pos, replacement) -> {
                if (pos.closerToCenterThan(blast, radius * 0.8) && level.getBlockState(pos) == replacement) {
                    level.removeBlock(pos, false);
                }
            });
            PuzzleControllerBlockEntity.notifyNearby(level, center);
        }
    }

    private static boolean bombReaches(@Nullable Entity source, Vec3 blast, float radius, BlockPos crystal) {
        return (source instanceof ThrownBomb || source instanceof AbstractArrow)
                && crystal.closerToCenterThan(blast, radius);
    }

    private static boolean exposed(ServerLevel level, @Nullable Entity source, Vec3 blast, BlockPos target,
                                   Map<BlockPos, BlockState> converted) {
        var hit = level.clip(new ClipContext(blast, Vec3.atCenterOf(target),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter reader, BlockPos pos) {
                // Adjacent cells in the same cracked panel must not shield one another.
                if (converted.containsKey(pos) || state.getBlock() instanceof MechanismBlocks.SecretStone
                        && !state.getValue(MechanismBlocks.SecretStone.UNBREAKABLE)) return Shapes.empty();
                return super.getBlockShape(state, reader, pos);
            }
        });
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
    }
}
