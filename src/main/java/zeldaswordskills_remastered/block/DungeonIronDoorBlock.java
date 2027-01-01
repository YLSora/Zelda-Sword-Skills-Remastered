package zeldaswordskills_remastered.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.registry.ZSSRegistries;

/**
 * Unbreakable, redstone-immune dungeon iron door for Zelda puzzle chambers.
 *
 * <p>Cannot be broken in Survival, cannot be blown up, and ignores all redstone signals.
 * While locked ({@code UNLOCKED == false}), only right-clicking with a {@code dungeon_key}
 * (main hand or off-hand) consumes one key and unlocks the door; any other interaction
 * plays a locked rattle and prompts the player that a Dungeon Key is required.
 */
@SuppressWarnings("deprecation")
public final class DungeonIronDoorBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = EnumProperty.create("half", DoubleBlockHalf.class);
    public static final BooleanProperty UNLOCKED = BooleanProperty.create("unlocked");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    private static final VoxelShape NORTH = box(0, 0, 13, 16, 16, 16);
    private static final VoxelShape SOUTH = box(0, 0, 0, 16, 16, 3);
    private static final VoxelShape WEST = box(13, 0, 0, 16, 16, 16);
    private static final VoxelShape EAST = box(0, 0, 0, 3, 16, 16);

    public DungeonIronDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(UNLOCKED, false)
                .setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, UNLOCKED, OPEN);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (above.getY() >= context.getLevel().getMaxBuildHeight()
                || !context.getLevel().getBlockState(above).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(OPEN)) {
            facing = facing.getClockWise();
        }
        return switch (facing) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> EAST;
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lowerState = level.getBlockState(lower);
        if (!lowerState.is(this)) return InteractionResult.CONSUME;

        if (!lowerState.getValue(UNLOCKED)) {
            if (!consumeDungeonKey(player, hand) && !consumeDungeonKey(player,
                    hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND)) {
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.75F, 0.85F);
                player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.dungeon_door.locked"), true);
                return InteractionResult.CONSUME;
            }
            setPair(level, lower, lowerState, true, true);
            if (level instanceof ServerLevel server) PuzzleControllerBlockEntity.notifyNearby(server, lower);
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.9F, 1.0F);
            player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.dungeon_door.unlocked"), true);
            return InteractionResult.CONSUME;
        }

        boolean nextOpen = !lowerState.getValue(OPEN);
        setPair(level, lower, lowerState, true, nextOpen);
        level.playSound(null, pos, nextOpen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, 0.85F, 1.0F);
        return InteractionResult.CONSUME;
    }

    private boolean consumeDungeonKey(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ZSSRegistries.getItem("dungeon_key"))) {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }

    private void setPair(Level level, BlockPos lower, BlockState state, boolean unlocked, boolean open) {
        BlockState updated = state.setValue(UNLOCKED, unlocked)
                .setValue(OPEN, open)
                .setValue(HALF, DoubleBlockHalf.LOWER);
        level.setBlock(lower, updated, Block.UPDATE_ALL);
        if (level.getBlockState(lower.above()).is(this)) {
            level.setBlock(lower.above(), updated.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        }
    }

    /** Explicitly ignores all redstone signals — cannot be opened by levers, torches, or redstone blocks. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                BlockPos fromPos, boolean moved) {
        // Intentionally no-op: strictly key-operated.
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock())) {
            BlockPos other = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            BlockState otherState = level.getBlockState(other);
            if (otherState.is(this) && otherState.getValue(HALF) != state.getValue(HALF)) {
                level.removeBlock(other, false);
            }
        }
        super.onRemove(state, level, pos, replacement, moved);
    }
}
