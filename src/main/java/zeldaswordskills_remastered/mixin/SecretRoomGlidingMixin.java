package zeldaswordskills_remastered.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zeldaswordskills_remastered.event.SecretRoomRestrictions;

@Mixin(Player.class)
public abstract class SecretRoomGlidingMixin {
    @Inject(method = "tryToStartFallFlying", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;startFallFlying()V"))
    private void zss$checkGliding(CallbackInfoReturnable<Boolean> result) {
        if (SecretRoomRestrictions.denyGliding((Player) (Object) this)) result.setReturnValue(false);
    }
}
