package zeldaswordskills_remastered.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.interaction.ZSSBlockInteractions;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.progression.ZSSAdvancementService;

public final class LiftItems {
    private LiftItems() {}

    public static final class Gauntlet extends Item {
        private final ZSSBlockInteractions.Weight strength;
        public Gauntlet(ZSSBlockInteractions.Weight strength, Properties properties) { super(properties.durability(256)); this.strength = strength; }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (!(context.getPlayer() instanceof ServerPlayer player) || !(context.getLevel() instanceof ServerLevel level))
                return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
            BlockPos pos = context.getClickedPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof ZSSBlockInteractions.Liftable liftable) || !strength.allows(liftable.liftWeight(state))) return InteractionResult.PASS;
            // A full creative inventory silently discards an unstackable item on insertion.
            if (MechanismBlocks.Heavy.isPuzzleStone(state) && player.getInventory().getFreeSlot() < 0) return InteractionResult.FAIL;
            boolean jar = state.is(ZSSRegistries.CERAMIC_JAR.get());
            ItemStack carried = new ItemStack(jar ? ZSSRegistries.CERAMIC_JAR_ITEM.get() : ZSSRegistries.getItem("held_block"));
            if (!jar) {
                CompoundTag tag = carried.getOrCreateTag();
                tag.put("block_state", NbtUtils.writeBlockState(state));
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity != null) tag.put("block_entity", blockEntity.saveWithFullMetadata());
            }
            liftable.onLifted(level, pos, state, player, carried);
            level.removeBlock(pos, false);
            if (!player.getInventory().add(carried)) player.drop(carried, false);
            context.getItemInHand().hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(context.getHand()));
            if (state.getBlock() instanceof MechanismBlocks.Heavy)
                ZSSAdvancementService.hammerProgress(player, false, true, false,
                        liftable.liftWeight(state) == ZSSBlockInteractions.Weight.VERY_HEAVY);
            return InteractionResult.CONSUME;
        }
    }

    public static final class HeldBlock extends Item {
        public HeldBlock(Properties properties) { super(properties); }

        public static BlockState carriedState(ItemStack stack) {
            CompoundTag tag = stack.getTagElement("block_state");
            return tag == null ? Blocks.AIR.defaultBlockState() : NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            BlockState support = context.getLevel().getBlockState(context.getClickedPos());
            // A hanging socket over a live pour can also be used from its visible front.
            boolean pour = MechanismBlocks.WeightSocket.isLavaOutlet(context.getLevel(), context.getClickedPos().below());
            if (support.getBlock() instanceof MechanismBlocks.WeightSocket && !pour
                    && support.getValue(MechanismBlocks.WeightSocket.FACING) != context.getClickedFace()) {
                return InteractionResult.FAIL;
            }
            if (!(context.getPlayer() instanceof ServerPlayer player) || !(context.getLevel() instanceof ServerLevel level))
                return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
            ItemStack stack = context.getItemInHand();
            BlockPos target = context.getClickedPos().relative(pour ? Direction.DOWN : context.getClickedFace());
            if (!restore(level, target, stack)) return InteractionResult.FAIL;
            stack.shrink(1);
            // Creative useItemOn restores the count on the original stack after returning.
            if (player.getAbilities().instabuild) player.setItemInHand(context.getHand(), stack.copy());
            return InteractionResult.CONSUME;
        }

        public static boolean restore(ServerLevel level, BlockPos target, ItemStack stack) {
            if (!level.getBlockState(target).canBeReplaced()) return false;
            BlockState state = carriedState(stack);
            if (MechanismBlocks.WeightSocket.isLavaOutlet(level, target)
                    && (!MechanismBlocks.Heavy.isPuzzleStone(state) || state.getValue(MechanismBlocks.Heavy.FORGE_WEIGHT) == 0))
                return false;
            if (state.isAir() || !level.setBlock(target, state, 3)) return false;
            BlockEntity blockEntity = level.getBlockEntity(target);
            CompoundTag savedEntity = stack.getTagElement("block_entity");
            if (savedEntity != null && blockEntity != null) {
                CompoundTag entityTag = savedEntity.copy();
                entityTag.putInt("x", target.getX()); entityTag.putInt("y", target.getY()); entityTag.putInt("z", target.getZ());
                blockEntity.load(entityTag);
                blockEntity.setChanged();
            }
            return true;
        }

        public static void settleInventory(ServerPlayer player) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!(stack.getItem() instanceof HeldBlock)) continue;
                BlockPos base = player.blockPosition();
                for (BlockPos candidate : new BlockPos[]{base, base.above(), base.north(), base.south(), base.east(), base.west()}) {
                    if (restore(player.serverLevel(), candidate, stack)) { stack.shrink(1); break; }
                }
            }
        }
    }
}
