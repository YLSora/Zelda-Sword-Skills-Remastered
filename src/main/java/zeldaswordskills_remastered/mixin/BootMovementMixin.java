package zeldaswordskills_remastered.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import zeldaswordskills_remastered.item.HoverBoots;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@Mixin(LivingEntity.class)
public abstract class BootMovementMixin implements HoverBoots {
    @Unique private static final int ZSS_HOVER_DURATION = 60;
    @Unique private int zss$hoverRemaining;
    @Unique private double zss$floorY;

    @Override public boolean zss$isHovering() {
        return zss$hoverRemaining > 0 && zss$hoverRemaining <= ZSS_HOVER_DURATION;
    }

    @ModifyVariable(method = "setSprinting", at = @At("HEAD"), argsOnly = true)
    private boolean zss$disableSprint(boolean sprinting) {
        return sprinting && !HoverBoots.wornBy((LivingEntity) (Object) this);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void zss$maintainHeight(Vec3 input, CallbackInfo ci) {
        if (!((Object) this instanceof Player player)) return;
        if (!HoverBoots.wornBy(player)) {
            zss$hoverRemaining = 0;
            return;
        }
        if (player.isSprinting()) player.setSprinting(false);
        if (!player.isAlive() || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()
                || player.isInWaterOrBubble() || player.isInLava() || player.onClimbable() || player.isSpectator()) {
            zss$hoverRemaining = 0;
            return;
        }

        // A level step onto a platform has no downward collision, so onGround alone misses it.
        Vec3 motion = player.getDeltaMovement();
        if (!player.level().noCollision(player, player.getBoundingBox().move(0, -1.0E-5D, 0))) {
            zss$floorY = player.getY();
            zss$hoverRemaining = motion.y > 0 ? 0 : ZSS_HOVER_DURATION + 1;
            return;
        }
        if (Math.abs(player.getY() - zss$floorY) > 1.0E-5D) zss$hoverRemaining = 0;
        if (zss$hoverRemaining > 0 && --zss$hoverRemaining > 0) {
            player.setDeltaMovement(motion.x, 0, motion.z);
            player.resetFallDistance();
            if (zss$hoverRemaining % 2 == 0) zss$footprint(player, (zss$hoverRemaining & 2) == 0 ? 1 : -1);
        }
    }

    @Unique
    private static void zss$footprint(Player player, int side) {
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        float leftX = Mth.cos(yaw), leftZ = Mth.sin(yaw);
        double x = player.getX() + leftX * side * 0.17;
        double y = player.getY() - 0.025;
        double z = player.getZ() + leftZ * side * 0.17;
        var type = ZSSRegistries.HOVER_FOOTPRINT.get();
        // Render immediately for the wearer and send the same step only to other viewers.
        if (player.isLocalPlayer()) {
            player.level().addParticle(type, x, y, z, leftX, side, leftZ);
        } else if (player.level() instanceof ServerLevel server) {
            for (ServerPlayer viewer : server.players()) {
                if (viewer != player) {
                    // Count zero preserves the foot orientation in the velocity fields.
                    server.sendParticles(viewer, type, false, x, y, z, 0, leftX, side, leftZ, 1.0);
                }
            }
        }
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float zss$iceFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
        return HoverBoots.wornBy((LivingEntity) (Object) this) ? HoverBoots.ICE_FRICTION : state.getFriction(level, pos, entity);
    }

    // Apply ice acceleration and drag over a gap without marking the player as grounded for jumping.
    @Redirect(method = {"travel", "getFrictionInfluencedSpeed"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;onGround()Z"))
    private boolean zss$slideOverGaps(LivingEntity entity) {
        return entity.onGround() || zss$isHovering();
    }
}
