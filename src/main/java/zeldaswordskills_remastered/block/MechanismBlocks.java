package zeldaswordskills_remastered.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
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
import zeldaswordskills_remastered.song.SongService;

import java.util.Locale;
import zeldaswordskills_remastered.progression.ZSSAdvancementService;

@SuppressWarnings("deprecation")
public final class MechanismBlocks {
    private MechanismBlocks() {}

    public static final class Beam extends RotatedPillarBlock implements ZSSBlockInteractions.Hookable {
        private static final VoxelShape X = box(0, 4, 4, 16, 12, 12);
        private static final VoxelShape Y = box(4, 0, 4, 12, 16, 12);
        private static final VoxelShape Z = box(4, 4, 0, 12, 12, 16);

        public Beam(Properties properties) { super(properties); }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(AXIS)) { case X -> X; case Y -> Y; case Z -> Z; };
        }

        @Override public boolean canHook(BlockState state, Direction face) { return face.getAxis() != state.getValue(AXIS); }
    }

    public static final class Heavy extends Block implements ZSSBlockInteractions.Liftable, ZSSBlockInteractions.Smashable {
        public static final BooleanProperty PUZZLE_STONE = BooleanProperty.create("puzzle_stone");
        // Carried with the block state by the gauntlets. Zero is an ordinary weight.
        public static final IntegerProperty FORGE_WEIGHT = IntegerProperty.create("forge_weight", 0, 3);
        private final ZSSBlockInteractions.Weight weight;
        public Heavy(Properties properties, ZSSBlockInteractions.Weight weight) {
            super(properties);
            this.weight = weight;
            registerDefaultState(stateDefinition.any().setValue(PUZZLE_STONE, false).setValue(FORGE_WEIGHT, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PUZZLE_STONE, FORGE_WEIGHT);
        }
        public static boolean isPuzzleStone(BlockState state) {
            return state.getBlock() instanceof Heavy && state.getValue(PUZZLE_STONE);
        }
        @Override public ZSSBlockInteractions.Weight liftWeight(BlockState state) { return weight; }
        @Override public ZSSBlockInteractions.Weight smashWeight(BlockState state) {
            return isPuzzleStone(state) ? ZSSBlockInteractions.Weight.IMPOSSIBLE : weight;
        }
        @Override public InteractionResult smash(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                                  ItemStack tool, ZSSBlockInteractions.Weight strength, Direction face) {
            if (!strength.allows(smashWeight(state))) return InteractionResult.FAIL;
            level.destroyBlock(pos, false, player);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            ZSSAdvancementService.hammerProgress(player, false, true, false, weight == ZSSBlockInteractions.Weight.VERY_HEAVY);
            return InteractionResult.SUCCESS;
        }
    }

    public static final class HookTarget extends DirectionalBlock implements ZSSBlockInteractions.Hookable {
        private final boolean allFaces;
        public HookTarget(Properties properties, boolean allFaces) {
            super(properties); this.allFaces = allFaces; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getClickedFace());
        }
        @Override public boolean canHook(BlockState state, Direction hitFace) {
            return allFaces || hitFace == state.getValue(FACING);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
        @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
        @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    }

    /** FACING points out of the support, towards the striking face or the carried stone. */
    private abstract static class MountedMechanism extends DirectionalBlock {
        protected MountedMechanism(Properties properties) { super(properties); }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getClickedFace());
        }
        @Override public BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }
        @Override public BlockState mirror(BlockState state, Mirror mirror) {
            return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
        }
    }

    public static final class Peg extends MountedMechanism implements ZSSBlockInteractions.Hookable, ZSSBlockInteractions.Smashable {
        public static final int RECOVERY_TICKS = 600;
        public static final IntegerProperty HITS = IntegerProperty.create("hits", 0, 3);
        private final ZSSBlockInteractions.Weight weight;
        private static final VoxelShape[][] SHAPES = new VoxelShape[Direction.values().length][4];

        static {
            for (Direction face : Direction.values()) {
                for (int hits = 0; hits <= 3; hits++) {
                    int length = 13 - 3 * hits;
                    SHAPES[face.ordinal()][hits] = switch (face) {
                        case UP -> box(4, 0, 4, 12, length, 12);
                        case DOWN -> box(4, 16 - length, 4, 12, 16, 12);
                        case SOUTH -> box(4, 4, 0, 12, 12, length);
                        case NORTH -> box(4, 4, 16 - length, 12, 12, 16);
                        case EAST -> box(0, 4, 4, length, 12, 12);
                        case WEST -> box(16 - length, 4, 4, 16, 12, 12);
                    };
                }
            }
        }

        public Peg(Properties properties, ZSSBlockInteractions.Weight weight) {
            super(properties);
            this.weight = weight;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(HITS, 0));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, HITS); }
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[state.getValue(FACING).ordinal()][state.getValue(HITS)];
        }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(HITS) == 3 ? Shapes.empty() : getShape(state, level, pos, context);
        }
        @Override public boolean canHook(BlockState state, Direction face) {
            return face.getAxis() != state.getValue(FACING).getAxis() && state.getValue(HITS) < 3;
        }
        @Override public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return !state.is(ZSSRegistries.PEG_WOODEN.get()) && super.canEntityDestroy(state, level, pos, entity);
        }
        @Override public ZSSBlockInteractions.Weight smashWeight(BlockState state) { return weight; }
        // The three iron pins in the ash vault are indexed dials. Their ash backing
        // distinguishes them from ordinary spring-loaded pegs and the bridge pistons.
        private static boolean isDial(BlockState state, Level level, BlockPos pos) {
            Direction face = state.getValue(FACING);
            return face.getAxis().isHorizontal() && state.is(ZSSRegistries.PEG_RUSTY.get())
                    && level.getBlockState(pos.relative(face.getOpposite()))
                    .getOptionalValue(PuzzleMechanismBlocks.PuzzleGate.ASH).orElse(false);
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                                InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || !isDial(state, level, pos))
                return InteractionResult.PASS;
            if (!level.isClientSide) player.displayClientMessage(
                    Component.translatable("message.zeldaswordskills_remastered.chamber.hint.magma_dial"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override public InteractionResult smash(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                                  ItemStack tool, ZSSBlockInteractions.Weight strength, Direction face) {
            if (face != state.getValue(FACING) || !strength.allows(weight)) return InteractionResult.FAIL;
            // A peg is shorter than a block, so its striking face can be targeted under a closed shutter.
            BlockState cover = level.getBlockState(pos.relative(face));
            if (cover.is(ZSSRegistries.PUZZLE_GATE.get()) && !cover.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN)) {
                return InteractionResult.FAIL;
            }
            if (level.getBlockEntity(pos.relative(face.getOpposite())) instanceof PuzzleControllerBlockEntity drive
                    && drive.drivesPeg(pos)) return InteractionResult.FAIL;
            int impact = player.isShiftKeyDown() ? 1 : Math.max(1, strength.ordinal() - weight.ordinal() + 1);
            int hits = state.getValue(HITS);
            boolean wooden = state.is(ZSSRegistries.PEG_WOODEN.get());
            if (isDial(state, level, pos)) {
                level.setBlock(pos, state.cycle(HITS), Block.UPDATE_ALL);
                level.updateNeighbourForOutputSignal(pos, this);
            } else if (hits == 3 && impact > 1 && (!wooden || tool.is(ZSSRegistries.getItem("megaton_hammer")))) {
                level.destroyBlock(pos, wooden, player);
            } else {
                level.setBlock(pos, state.setValue(HITS, Math.min(3, hits + impact)), Block.UPDATE_ALL);
                level.scheduleTick(pos, this, RECOVERY_TICKS);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, weight.ordinal() < 2 ? 1.3F : 0.8F);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            ZSSAdvancementService.hammerProgress(player, true, false, state.is(ZSSRegistries.PEG_RUSTY.get()), false);
            return InteractionResult.SUCCESS;
        }
        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int hits = state.getValue(HITS);
            if (hits > 0) {
                level.setBlock(pos, state.setValue(HITS, hits - 1), Block.UPDATE_ALL);
                level.updateNeighbourForOutputSignal(pos, this);
                PuzzleControllerBlockEntity.notifyNearby(level, pos);
                if (hits > 1) level.scheduleTick(pos, this, RECOVERY_TICKS);
            }
        }
        @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
        @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return state.getValue(HITS) * 5;
        }
    }

    public static final class SealedGlass extends net.minecraft.world.level.block.AbstractGlassBlock {
        public SealedGlass(Properties properties) { super(properties); }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                                InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            BlockState behind = level.getBlockState(pos.relative(hit.getDirection().getOpposite()));
            if (!behind.is(ZSSRegistries.QUAKE_STONE.get()) || !behind.getValue(QuakeStone.MEDALLION_ONLY))
                return InteractionResult.PASS;
            if (!level.isClientSide) player.displayClientMessage(
                    Component.translatable("message.zeldaswordskills_remastered.chamber.hint.magma_quake"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final class WeightSocket extends MountedMechanism {
        public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

        public static boolean isLavaOutlet(BlockGetter level, BlockPos source) {
            BlockState socket = level.getBlockState(source.above());
            return socket.getBlock() instanceof WeightSocket && socket.getValue(FACING) == Direction.DOWN
                    && level.getBlockState(source).is(net.minecraft.world.level.block.Blocks.LAVA);
        }

        public WeightSocket(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(ACTIVE, false));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, ACTIVE);
        }

        @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
            if (!level.isClientSide && (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING))) {
                syncActive(level, pos, state, false);
            }
        }

        @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                              BlockPos neighborPos, boolean movedByPiston) {
            if (!level.isClientSide) syncActive(level, pos, state, true);
        }

        @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                                LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
            if (direction == state.getValue(FACING)) {
                boolean active = neighborState.getBlock() instanceof Heavy;
                if (active != state.getValue(ACTIVE)) {
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.scheduleTick(pos, this, 1);
                    }
                    return state.setValue(ACTIVE, active);
                }
            }
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }

        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
        }

        private void syncActive(Level level, BlockPos pos, BlockState state, boolean playFeedback) {
            Direction facing = state.getValue(FACING);
            boolean active = level.getBlockState(pos.relative(facing)).getBlock() instanceof Heavy;
            if (active == state.getValue(ACTIVE)) return;
            level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
            level.updateNeighborsAt(pos, this);
            level.updateNeighborsAt(pos.relative(facing.getOpposite()), this);
            if (level instanceof ServerLevel serverLevel) {
                PuzzleControllerBlockEntity.notifyNearby(serverLevel, pos);
            }
            if (playFeedback) {
                level.playSound(null, pos, active ? SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON : SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF,
                        SoundSource.BLOCKS, 0.8F, active ? 0.9F : 0.7F);
            }
        }

        @Override public boolean isSignalSource(BlockState state) { return true; }

        @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
            return state.getValue(ACTIVE) ? 15 : 0;
        }

        @Override public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
            return state.getValue(ACTIVE) && direction == state.getValue(FACING) ? 15 : 0;
        }
    }

    public static final class QuakeStone extends Block implements ZSSBlockInteractions.QuakeReactive, ZSSBlockInteractions.Smashable {
        public static final BooleanProperty MEDALLION_ONLY = BooleanProperty.create("medallion_only");
        public static final BooleanProperty NETHER_BRICKS = BooleanProperty.create("nether_bricks");

        public QuakeStone(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(MEDALLION_ONLY, false).setValue(NETHER_BRICKS, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(MEDALLION_ONLY, NETHER_BRICKS);
        }
        @Override public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
            return !state.getValue(MEDALLION_ONLY) && super.canEntityDestroy(state, level, pos, entity);
        }
        @Override public boolean onQuake(ServerLevel level, BlockPos pos, BlockState state, @Nullable ServerPlayer source) {
            return !state.getValue(MEDALLION_ONLY) && shatter(level, pos, state, source);
        }
        @Override public boolean onMedallionQuake(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer source) {
            return shatter(level, pos, state, source);
        }
        private boolean shatter(ServerLevel level, BlockPos pos, BlockState state, @Nullable ServerPlayer source) {
            if (!level.destroyBlock(pos, !state.getValue(MEDALLION_ONLY), source)) return false;
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            return true;
        }
        @Override public ZSSBlockInteractions.Weight smashWeight(BlockState state) { return ZSSBlockInteractions.Weight.IMPOSSIBLE; }
        @Override public InteractionResult smash(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                                  ItemStack tool, ZSSBlockInteractions.Weight strength, Direction face) { return InteractionResult.FAIL; }
    }

    public static final class SecretStone extends Block implements ZSSBlockInteractions.Explodable, ZSSBlockInteractions.Liftable,
            ZSSBlockInteractions.Smashable {
        public static final BooleanProperty UNBREAKABLE = BooleanProperty.create("unbreakable");
        private final SecretVariant variant;
        public SecretStone(Properties properties, SecretVariant variant) {
            super(properties); this.variant = variant;
            registerDefaultState(stateDefinition.any().setValue(UNBREAKABLE, false));
        }
        public SecretVariant variant() { return variant; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(UNBREAKABLE); }
        @Override public boolean onZssExplosion(ServerLevel level, BlockPos pos, BlockState state,
                                                ZSSBlockInteractions.ExplosionKind kind, @Nullable ServerPlayer source) {
            if (state.getValue(UNBREAKABLE) || kind == ZSSBlockInteractions.ExplosionKind.NORMAL) return false;
            level.setBlock(pos, variant.replacement().defaultBlockState(), Block.UPDATE_ALL);
            return true;
        }
        @Override public ZSSBlockInteractions.Weight liftWeight(BlockState state) {
            return state.getValue(UNBREAKABLE) ? ZSSBlockInteractions.Weight.IMPOSSIBLE : ZSSBlockInteractions.Weight.VERY_HEAVY;
        }
        @Override public ZSSBlockInteractions.Weight smashWeight(BlockState state) { return liftWeight(state); }
        @Override public InteractionResult smash(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                                  ItemStack tool, ZSSBlockInteractions.Weight strength, Direction face) {
            if (!strength.allows(smashWeight(state))) return InteractionResult.FAIL;
            level.setBlock(pos, variant.replacement().defaultBlockState(), Block.UPDATE_ALL);
            return InteractionResult.SUCCESS;
        }
    }

    public enum SecretVariant implements StringRepresentable {
        STONE(net.minecraft.world.level.block.Blocks.STONE), SANDSTONE(net.minecraft.world.level.block.Blocks.SANDSTONE),
        NETHER_BRICKS(net.minecraft.world.level.block.Blocks.NETHER_BRICKS), STONE_BRICKS(net.minecraft.world.level.block.Blocks.STONE_BRICKS),
        MOSSY_COBBLESTONE(net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE), ICE(net.minecraft.world.level.block.Blocks.ICE),
        COBBLESTONE(net.minecraft.world.level.block.Blocks.COBBLESTONE), END_STONE(net.minecraft.world.level.block.Blocks.END_STONE),
        NETHER_WART_BLOCK(net.minecraft.world.level.block.Blocks.NETHER_WART_BLOCK),
        WARPED_PLANKS(net.minecraft.world.level.block.Blocks.WARPED_PLANKS),
        WARPED_STEM(net.minecraft.world.level.block.Blocks.WARPED_STEM),
        WARPED_WART_BLOCK(net.minecraft.world.level.block.Blocks.WARPED_WART_BLOCK),
        WARPED_NYLIUM(net.minecraft.world.level.block.Blocks.WARPED_NYLIUM),
        PURPUR_BLOCK(net.minecraft.world.level.block.Blocks.PURPUR_BLOCK),
        END_STONE_BRICKS(net.minecraft.world.level.block.Blocks.END_STONE_BRICKS);
        private final Block replacement;
        SecretVariant(Block replacement) { this.replacement = replacement; }
        public Block replacement() { return replacement; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final class TimeBlock extends Block implements SongBlockListener {
        public static final BooleanProperty ETHEREAL = BooleanProperty.create("ethereal");
        public static final BooleanProperty OCARINA_ONLY = BooleanProperty.create("ocarina_only");
        private final ResourceLocation requiredSong;
        public TimeBlock(Properties properties, ResourceLocation requiredSong) {
            super(properties);
            this.requiredSong = requiredSong;
            registerDefaultState(defaultBlockState().setValue(ETHEREAL, false).setValue(OCARINA_ONLY, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(ETHEREAL, OCARINA_ONLY);
        }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(ETHEREAL) ? Shapes.empty() : Shapes.block();
        }
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(ETHEREAL) ? Shapes.empty() : Shapes.block();
        }
        @Override public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(ETHEREAL) ? Shapes.empty() : super.getVisualShape(state, level, pos, context);
        }
        @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getValue(ETHEREAL) ? 1.0F : super.getShadeBrightness(state, level, pos);
        }
        @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getValue(ETHEREAL) || super.propagatesSkylightDown(state, level, pos);
        }
        @Override public boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
            return state.getValue(ETHEREAL) && adjacentState.is(this) && adjacentState.getValue(ETHEREAL)
                    ? true : super.skipRendering(state, adjacentState, side);
        }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                                InteractionHand hand, BlockHitResult hit) {
            if (!state.getValue(OCARINA_ONLY) || hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty())
                return InteractionResult.PASS;
            if (!level.isClientSide) player.displayClientMessage(Component.translatable(
                    "message.zeldaswordskills_remastered.chamber.hint." + (isAshClock(level, pos) ? "magma_ash" : "magma_core")), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        private static boolean isAshClock(Level level, BlockPos pos) {
            return level.getBlockState(pos.above()).getOptionalValue(PuzzleMechanismBlocks.PuzzleGate.ASH).orElse(false);
        }
        @Override public boolean onSongPlayed(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                              SongDefinition song, int strength, int affected) {
            if (strength < 5 || !song.id().equals(requiredSong)) return false;
            if (state.getValue(OCARINA_ONLY)) {
                if (!SongService.isPlayingOcarinaOfTime(player)) return false;
                if (isAshClock(level, pos) && !player.blockPosition().closerThan(pos, 4)) return false;
                // A clock on a closed drive cannot hear the song through its shutter.
                if (level.getBlockEntity(pos.below()) instanceof PuzzleControllerBlockEntity drive && !drive.isActive()) return false;
            }
            level.setBlock(pos, state.cycle(ETHEREAL), Block.UPDATE_ALL);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            return true;
        }
    }

    public static final class GiantLever extends DirectionalBlock implements ZSSBlockInteractions.WhipActivatable {
        public static final BooleanProperty POWERED = BooleanProperty.create("powered");
        public GiantLever(Properties properties) {
            super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, POWERED); }
        @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
        @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getClickedFace());
        }
        @Override public boolean activateByWhip(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, int whipLevel) {
            level.setBlock(pos, state.cycle(POWERED), Block.UPDATE_ALL);
            level.updateNeighborsAt(pos, this);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.8F, state.getValue(POWERED) ? 0.5F : 0.6F);
            PuzzleControllerBlockEntity.notifyNearby(level, pos);
            return true;
        }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            return InteractionResult.PASS;
        }
        @Override public boolean isSignalSource(BlockState state) { return true; }
        @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return state.getValue(POWERED) ? 15 : 0; }
        @Override public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
            return state.getValue(POWERED) ? super.getDestroyProgress(state, player, level, pos) : 0;
        }
    }

    public static final class AncientTablet extends HorizontalDirectionalBlock implements ZSSBlockInteractions.Hookable {
        public enum Type { BOMBOS("bombos_medallion"), ETHER("ether_medallion"), QUAKE("quake_medallion");
            private final String reward; Type(String reward) { this.reward = reward; } }
        private static final VoxelShape NS = box(2, 0, 6, 14, 15, 10);
        private static final VoxelShape EW = box(6, 0, 2, 10, 15, 14);
        private final Type type;
        public AncientTablet(Properties properties, Type type) {
            super(properties); this.type = type; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
        @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
        @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.X ? EW : NS;
        }
        @Override public boolean canHook(BlockState state, Direction face) { return face.getAxis().isHorizontal(); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            ServerPlayer serverPlayer = (ServerPlayer) player;
            if (level.getMaxLocalRawBrightness(pos.above()) < 8) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.zeldaswordskills_remastered.tablet.dark"));
                return InteractionResult.CONSUME;
            }
            if (!player.getItemInHand(hand).is(ZSSRegistries.getItem("book_of_mudora"))) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.zeldaswordskills_remastered.tablet.unknown"));
                return InteractionResult.CONSUME;
            }
            boolean masterSword = player.getInventory().contains(new ItemStack(ZSSRegistries.MASTER_SWORD.get()))
                    || player.getInventory().contains(new ItemStack(ZSSRegistries.TRUE_MASTER_SWORD.get()));
            if (!masterSword) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.zeldaswordskills_remastered.tablet.master_sword"));
                return InteractionResult.CONSUME;
            }
            for (int dy = 1; dy <= 5; dy++) if (!level.getBlockState(pos.above(dy)).isAir()) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.zeldaswordskills_remastered.tablet.confined"));
                return InteractionResult.CONSUME;
            }
            popResource(level, pos.above(5), new ItemStack(ZSSRegistries.getItem(type.reward)));
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1, 1);
            return InteractionResult.CONSUME;
        }
    }
}
