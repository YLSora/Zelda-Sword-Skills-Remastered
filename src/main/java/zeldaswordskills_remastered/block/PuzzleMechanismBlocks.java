package zeldaswordskills_remastered.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.song.SongBlockListener;
import zeldaswordskills_remastered.song.SongDefinition;

import java.util.Locale;

/**
 * Event-driven Zelda dungeon puzzle blocks:
 * <ul>
 *   <li>{@link PuzzleGate}: unbreakable portcullis / seal barrier retracted cleanly by room puzzle events.</li>
 *   <li>{@link CrystalSwitch}: classic Zelda blue/gold crystal switch toggled by arrows, boomerangs, whips,
 *       hookshots, sword beams, bombs, quake shocks, or melee strikes.</li>
 *   <li>{@link AncientCrest}: tracks daylight or the local Song of Storms intake.</li>
 *   <li>{@link PuzzleController}: hidden unbreakable room keystone hosting {@link PuzzleControllerBlockEntity}.</li>
 * </ul>
 */
@SuppressWarnings("deprecation")
public final class PuzzleMechanismBlocks {
    private PuzzleMechanismBlocks() {}

    /** Unbreakable ancient portcullis barrier controlled purely by {@link PuzzleControllerBlockEntity} events. */
    public static final class PuzzleGate extends Block implements LiquidBlockContainer {
        public static final BooleanProperty OPEN = BooleanProperty.create("open");
        public static final BooleanProperty ASH = BooleanProperty.create("ash");

        public PuzzleGate(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(ASH, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(OPEN, ASH);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            if (!state.getValue(ASH)) super.fallOn(level, state, pos, entity, distance);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(ASH) && !state.getValue(OPEN) && random.nextInt(4) == 0 && level.isEmptyBlock(pos.above())) {
                level.addParticle(random.nextBoolean() ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH,
                        pos.getX() + random.nextDouble(), pos.getY() + 1.4, pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }

        @Override
        public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return state.getValue(OPEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
        }

        // An open gate still separates fluids. Replacing it with flowing water
        // would also erase the OPEN state watched by downstream controllers.
        @Override public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) { return false; }
        @Override public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) { return false; }

        @Override
        public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
            return state.getValue(OPEN);
        }
    }

    /**
     * Classic Zelda Crystal Switch (Sapphire Blue {@code ACTIVE=false} &lt;-&gt; Radiant Amber {@code ACTIVE=true}).
     * Toggles on projectiles (Arrow, Boomerang, Whip, Hookshot, Sword Beam, Seed, Rock, Bomb), melee strikes,
     * right-click, bomb blasts, and Quake shockwaves.
     */
    public static final class CrystalSwitch extends Block implements
            ZSSBlockInteractions.QuakeReactive, ZSSBlockInteractions.Explodable, ZSSBlockInteractions.WhipActivatable {
        public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
        // Keep the serialized name so existing chambers accept thrown bombs too.
        public static final BooleanProperty BOMB_ONLY = BooleanProperty.create("bomb_arrow_only");
        public static final BooleanProperty DIRECT_ONLY = BooleanProperty.create("direct_only");
        public static final BooleanProperty RAISED = BooleanProperty.create("raised");
        public static final BooleanProperty ANY_PROJECTILE = BooleanProperty.create("any_projectile");
        private static final VoxelShape SHAPE = box(2, 0, 2, 14, 14, 14);

        public CrystalSwitch(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(ACTIVE, false).setValue(BOMB_ONLY, false)
                    .setValue(RAISED, false).setValue(DIRECT_ONLY, false).setValue(ANY_PROJECTILE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(ACTIVE, BOMB_ONLY, RAISED, DIRECT_ONLY, ANY_PROJECTILE);
        }

        @Override
        public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        public static void toggle(ServerLevel level, BlockPos pos, BlockState state) {
            if (state.getValue(BOMB_ONLY)) return;
            flip(level, pos, state);
        }

        public static void onBombBlast(ServerLevel level, BlockPos pos, BlockState state) {
            if (state.getValue(DIRECT_ONLY)) return;
            flip(level, pos, state);
        }

        private static void flip(ServerLevel level, BlockPos pos, BlockState state) {
            // A switch mounted on a controller must wait for its shutter, even during a through-wall quake.
            if (level.getBlockEntity(pos.below()) instanceof PuzzleControllerBlockEntity base && !base.isActive()) return;
            boolean next = !state.getValue(ACTIVE);
            level.setBlock(pos, state.setValue(ACTIVE, next), Block.UPDATE_ALL);
            level.sendParticles(next ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                    pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                    10, 0.25D, 0.25D, 0.25D, 0.02D);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                     InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide) {
                toggle((ServerLevel) level, pos, state);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void attack(BlockState state, Level level, BlockPos pos, Player player) {
            if (!level.isClientSide) {
                toggle((ServerLevel) level, pos, state);
            }
        }

        @Override
        public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
            if (!level.isClientSide) {
                toggle((ServerLevel) level, hit.getBlockPos(), state);
            }
        }

        @Override
        public boolean activateByWhip(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, int whipLevel) {
            toggle(level, pos, state);
            return true;
        }

        @Override
        public boolean onQuake(ServerLevel level, BlockPos pos, BlockState state, @Nullable ServerPlayer source) {
            if (state.getValue(DIRECT_ONLY)) return false;
            toggle(level, pos, state);
            return true;
        }

        @Override
        public boolean onZssExplosion(ServerLevel level, BlockPos pos, BlockState state,
                                      ZSSBlockInteractions.ExplosionKind kind, @Nullable ServerPlayer source) {
            if (state.getValue(DIRECT_ONLY)) return false;
            toggle(level, pos, state);
            return true;
        }
    }

    public enum CrestKind implements StringRepresentable {
        SOLAR, HYDRO;

        public boolean isActive(ServerLevel level) {
            ServerLevel overworld = level.getServer().overworld();
            return switch (this) {
                case SOLAR -> Math.floorMod(overworld.getDayTime(), 24000L) < 12000L;
                case HYDRO -> false;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class AncientCrest extends Block implements SongBlockListener {
        public static final EnumProperty<CrestKind> KIND = EnumProperty.create("kind", CrestKind.class);
        public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

        public AncientCrest(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any()
                    .setValue(KIND, CrestKind.SOLAR)
                    .setValue(ACTIVE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(KIND, ACTIVE);
        }

        @Override
        public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public boolean onSongPlayed(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                    SongDefinition song, int strength, int affected) {
            if (state.getValue(KIND) != CrestKind.HYDRO || state.getValue(ACTIVE)
                    || strength < 5 || !song.id().equals(ZSSContentIds.STORMS)) return false;
            // The intake sits between the entry gate and the upper landing. Once the
            // landing is released, a later song cannot reseal or refill a drained route.
            if (!level.getBlockState(pos.below()).getOptionalValue(PuzzleGate.OPEN).orElse(false)
                    || level.getBlockState(pos.above()).getOptionalValue(PuzzleGate.OPEN).orElse(false)) return false;
            if (!(level.getBlockEntity(pos.below(4)) instanceof PuzzleControllerBlockEntity intake)
                    || !intake.canStartIntake(player)) return false;
            level.setBlock(pos, state.setValue(ACTIVE, true), Block.UPDATE_ALL);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            return true;
        }

        public static boolean syncActive(ServerLevel level, BlockPos pos, BlockState state) {
            CrestKind kind = state.getValue(KIND);
            if (kind == CrestKind.HYDRO) return state.getValue(ACTIVE);
            boolean next = kind.isActive(level);
            if (next == state.getValue(ACTIVE)) return next;
            level.setBlock(pos, state.setValue(ACTIVE, next), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.85F, next ? 1.2F : 0.75F);
            level.sendParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                    16, 0.35D, 0.25D, 0.35D, 0.04D);
            return next;
        }
    }

    /** Unbreakable hidden/ornamental room keystone hosting {@link PuzzleControllerBlockEntity}. */
    public static final class PuzzleController extends BaseEntityBlock {
        public PuzzleController(Properties properties) {
            super(properties);
        }

        @Override
        public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new PuzzleControllerBlockEntity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                      BlockEntityType<T> type) {
            return level.isClientSide ? null : createTickerHelper(type,
                    ZSSRegistries.PUZZLE_CONTROLLER_BLOCK_ENTITY.get(),
                    PuzzleControllerBlockEntity::serverTick);
        }
    }
}
