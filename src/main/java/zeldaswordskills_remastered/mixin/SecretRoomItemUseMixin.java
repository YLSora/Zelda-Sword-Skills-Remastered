package zeldaswordskills_remastered.mixin;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zeldaswordskills_remastered.event.SecretRoomRestrictions;

@Mixin(ItemStack.class)
public abstract class SecretRoomItemUseMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void zss$checkPlacement(UseOnContext context, CallbackInfoReturnable<InteractionResult> result) {
        if (context.getPlayer() != null && SecretRoomRestrictions.denyUseOn(context.getPlayer(), context.getItemInHand())) {
            result.setReturnValue(InteractionResult.FAIL);
        }
    }
}
