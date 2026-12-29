package zeldaswordskills_remastered.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import zeldaswordskills_remastered.block.InscriptionBlock;
import zeldaswordskills_remastered.block.WarpStoneBlock;

public final class InstrumentItem extends Item {
    private final int songStrength;

    public InstrumentItem(int songStrength, Properties properties) {
        super(properties.stacksTo(1));
        this.songStrength = Math.max(0, Math.min(5, songStrength));
    }

    public int songStrength() { return songStrength; }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        var block = level.getBlockState(pos).getBlock();
        return block instanceof InscriptionBlock || block instanceof WarpStoneBlock;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
}
