package zeldaswordskills_remastered.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zeldaswordskills_remastered.config.ZSSConfig;

@Mixin(Item.class)
public abstract class EmeraldNameMixin {
    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void zss$rupeeName(ItemStack stack, CallbackInfoReturnable<Component> result) {
        if ((Object) this == Items.EMERALD && ZSSConfig.CLIENT_SPEC.isLoaded() && ZSSConfig.CLIENT.renameEmeralds.get()) {
            result.setReturnValue(Component.translatable("item.zeldaswordskills_remastered.rupee"));
        }
    }
}
