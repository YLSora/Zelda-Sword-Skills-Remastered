package zeldaswordskills_remastered.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import zeldaswordskills_remastered.entity.projectile.ThrownJar;

public final class CeramicJarItem extends BlockItem {
    public CeramicJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Passing lets the normal right-click continue to use() even when aiming at a wall.
        return context.getPlayer() == null || context.isSecondaryUseActive()
                ? super.useOn(context) : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            ThrownJar jar = new ThrownJar(level, player, stack);
            jar.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 0.65F, 1F);
            if (!level.addFreshEntity(jar)) return InteractionResultHolder.fail(stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                SoundSource.PLAYERS, 0.5F, 0.8F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
