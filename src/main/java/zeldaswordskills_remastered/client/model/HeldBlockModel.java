package zeldaswordskills_remastered.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import zeldaswordskills_remastered.item.LiftItems;

import javax.annotation.Nullable;

public final class HeldBlockModel extends BakedModelWrapper<BakedModel> {
    private static final ItemOverrides OVERRIDES = new ItemOverrides() {
        @Override
        public BakedModel resolve(BakedModel fallback, ItemStack stack, @Nullable ClientLevel level,
                                  @Nullable LivingEntity entity, int seed) {
            BlockState state = LiftItems.HeldBlock.carriedState(stack);
            return state.isAir() ? fallback : Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        }
    };

    public HeldBlockModel(BakedModel original) {
        super(original);
    }

    @Override
    public ItemOverrides getOverrides() {
        return OVERRIDES;
    }
}
