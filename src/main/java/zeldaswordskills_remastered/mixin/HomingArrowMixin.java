package zeldaswordskills_remastered.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeldaswordskills_remastered.entity.projectile.HomingArrow;

@Mixin(AbstractArrow.class)
public abstract class HomingArrowMixin implements HomingArrow {
    @Shadow protected boolean inGround;
    @Unique private int zss$homingTargetId = -1;
    @Unique private int zss$homingOwnerId = -1;
    @Unique private double zss$homingSpeed = 0.0D;
    @Unique private Vec3 zss$lastHomingVelocity;

    @Override
    public void zss$setHomingTarget(LivingEntity target) {
        if (target == null) {
            zss$clearHoming();
            return;
        }
        AbstractArrow self = (AbstractArrow) (Object) this;
        zss$homingTargetId = target.getId();
        zss$homingSpeed = 0.0D;
        zss$lastHomingVelocity = null;
        Entity owner = self.getOwner();
        zss$homingOwnerId = owner != null ? owner.getId() : -1;
        self.setNoGravity(true);
    }

    @Override
    public void zss$clearHoming() {
        if (zss$homingTargetId >= 0) {
            zss$homingTargetId = -1;
            zss$homingOwnerId = -1;
            zss$homingSpeed = 0.0D;
            zss$lastHomingVelocity = null;
            ((AbstractArrow) (Object) this).setNoGravity(false);
        }
    }

    @Override
    public boolean zss$isHoming() {
        return zss$homingTargetId >= 0;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void zss$steerHomingArrow(CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (self.level().isClientSide || zss$homingTargetId < 0) return;
        if (inGround) {
            zss$clearHoming();
            return;
        }
        Entity owner = self.getOwner();
        if (zss$homingOwnerId >= 0 && (owner == null || owner.getId() != zss$homingOwnerId)) {
            zss$clearHoming();
            return;
        }
        if (zss$lastHomingVelocity != null && self.getDeltaMovement().dot(zss$lastHomingVelocity) < 0.0D) {
            zss$clearHoming();
            return;
        }
        Entity candidate = self.level().getEntity(zss$homingTargetId);
        if (!(candidate instanceof LivingEntity target) || !target.isAlive() || target == owner) {
            zss$clearHoming();
            return;
        }
        if (zss$homingSpeed <= 0.0D) {
            zss$homingSpeed = Math.max(self.getDeltaMovement().length(), 1.5D);
        }
        HomingArrow.steerTowardTarget(self, target, zss$homingSpeed);
        zss$lastHomingVelocity = self.getDeltaMovement();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void zss$saveHomingData(CompoundTag tag, CallbackInfo ci) {
        if (zss$homingTargetId >= 0) {
            tag.putInt("zss_homing_target", zss$homingTargetId);
            tag.putDouble("zss_homing_speed", zss$homingSpeed);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void zss$loadHomingData(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("zss_homing_target")) {
            zss$homingTargetId = tag.getInt("zss_homing_target");
            zss$homingSpeed = tag.getDouble("zss_homing_speed");
            zss$lastHomingVelocity = null;
            if (zss$homingTargetId >= 0) {
                AbstractArrow self = (AbstractArrow) (Object) this;
                Entity owner = self.getOwner();
                zss$homingOwnerId = owner != null ? owner.getId() : -1;
                self.setNoGravity(true);
            } else {
                zss$homingOwnerId = -1;
                zss$homingSpeed = 0.0D;
            }
        } else {
            zss$homingTargetId = -1;
            zss$homingOwnerId = -1;
            zss$homingSpeed = 0.0D;
            zss$lastHomingVelocity = null;
        }
    }
}
