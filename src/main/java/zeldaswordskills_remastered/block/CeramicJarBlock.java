package zeldaswordskills_remastered.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@SuppressWarnings("deprecation")
public final class CeramicJarBlock extends BaseEntityBlock implements ZSSBlockInteractions.Hookable,
        ZSSBlockInteractions.Liftable, ZSSBlockInteractions.QuakeReactive, ZSSBlockInteractions.Smashable,
        ZSSBlockInteractions.Explodable {
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 12, 12);

    public CeramicJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.WATERLOGGED);
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                             LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StageNineBlockEntities.Storage(pos, state); }
    @Override public boolean canHook(BlockState state, Direction face) { return true; }
    @Override public boolean hookBreaks(BlockState state, Direction face) { return true; }
    @Override public ZSSBlockInteractions.Weight liftWeight(BlockState state) { return ZSSBlockInteractions.Weight.VERY_LIGHT; }
    @Override public ZSSBlockInteractions.Weight smashWeight(BlockState state) { return ZSSBlockInteractions.Weight.VERY_LIGHT; }

    @Override public void onLifted(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack carrier) {
        if (!(level.getBlockEntity(pos) instanceof StageNineBlockEntities.Storage storage)) return;
        carrier.getOrCreateTag().put("BlockEntityTag", storage.saveWithoutMetadata());
        storage.clearContent();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StageNineBlockEntities.Storage storage) {
            ItemStack jar = new ItemStack(ZSSRegistries.CERAMIC_JAR_ITEM.get());
            CompoundTag blockEntityTag = storage.saveWithoutMetadata();
            jar.getOrCreateTag().put("BlockEntityTag", blockEntityTag);
            storage.clearContent();
            level.removeBlock(pos, false);
            if (player.getItemInHand(hand).isEmpty()) player.setItemInHand(hand, jar);
            else if (!player.getInventory().add(jar)) player.drop(jar, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        if (tag != null && level.getBlockEntity(pos) instanceof StageNineBlockEntities.Storage storage) storage.load(tag);
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        prepareLoot(level, pos, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        prepareLoot(level, pos, explosion.getIndirectSourceEntity());
        // Forge's default explosion hook always replaces the block with air.
        level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        wasExploded(level, pos, explosion);
    }

    @Override public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel server) breakJar(server, hit.getBlockPos(), projectile.getOwner());
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof StageNineBlockEntities.Storage storage) storage.dropContents();
        super.onRemove(state, level, pos, replacement, moved);
    }

    @Override public boolean onQuake(ServerLevel level, BlockPos pos, BlockState state, @Nullable ServerPlayer source) { return breakJar(level, pos, source); }
    @Override public boolean onZssExplosion(ServerLevel level, BlockPos pos, BlockState state,
                                            ZSSBlockInteractions.ExplosionKind kind, @Nullable ServerPlayer source) { return breakJar(level, pos, source); }
    @Override public InteractionResult smash(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player,
                                              ItemStack tool, ZSSBlockInteractions.Weight strength, Direction face) {
        return strength.allows(smashWeight(state)) && breakJar(level, pos, player) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static void prepareLoot(Level level, BlockPos pos, @Nullable Entity breaker) {
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof StageNineBlockEntities.Storage storage)
            storage.prepareJarLoot(breaker);
    }

    private boolean breakJar(ServerLevel level, BlockPos pos, @Nullable Entity breaker) {
        if (!level.getBlockState(pos).is(this)) return false;
        prepareLoot(level, pos, breaker);
        level.playSound(null, pos, SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, .8F, 1F);
        level.destroyBlock(pos, false);
        return true;
    }
}
