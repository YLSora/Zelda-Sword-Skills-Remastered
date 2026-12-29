package zeldaswordskills_remastered.entity.projectile;

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Duck interface and targeting/steering helpers for Hawkeye-guided arrows. */
public interface HomingArrow {
    void zss$setHomingTarget(LivingEntity target);

    void zss$clearHoming();

    boolean zss$isHoming();

    static LivingEntity acquireLookTarget(LivingEntity shooter, int maxDistance, double radius) {
        if (shooter == null || maxDistance <= 0 || radius < 0.0D) return null;
        Vec3 origin = shooter.getEyePosition().add(0.0D, -0.1D, 0.0D);
        Vec3 look = shooter.getLookAngle().normalize();
        Vec3 end = origin.add(look.scale(maxDistance));
        HitResult clipResult = shooter.level().clip(new ClipContext(
                origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        double effectiveMax = clipResult.getType() == HitResult.Type.BLOCK
                ? origin.distanceTo(clipResult.getLocation())
                : maxDistance;
        if (effectiveMax <= 0.0D) return null;

        int steps = (int) Math.ceil(effectiveMax);
        for (int step = 1; step <= steps; step++) {
            double distance = Math.min(step, effectiveMax);
            double px = origin.x + look.x * distance;
            double py = origin.y + look.y * distance;
            double pz = origin.z + look.z * distance;
            AABB box = new AABB(px - radius, py - radius, pz - radius,
                    px + radius, py + radius, pz + radius);
            List<LivingEntity> candidates = shooter.level().getEntitiesOfClass(
                    LivingEntity.class,
                    box,
                    target -> target != shooter
                            && target.isAlive()
                            && !target.isSpectator()
                            && target.isPickable()
                            && shooter.hasLineOfSight(target));
            if (!candidates.isEmpty()) {
                LivingEntity closest = null;
                double minDistSqr = Double.POSITIVE_INFINITY;
                for (LivingEntity candidate : candidates) {
                    double distSqr = candidate.distanceToSqr(px, py, pz);
                    if (closest == null || distSqr < minDistSqr) {
                        minDistSqr = distSqr;
                        closest = candidate;
                    }
                }
                return closest;
            }
        }
        return null;
    }

    static void steerTowardTarget(AbstractArrow arrow, LivingEntity target, double speed) {
        if (arrow == null || target == null || speed <= 0.0D) return;
        Vec3 aim = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ());
        Vec3 delta = aim.subtract(arrow.position());
        if (delta.lengthSqr() < 1.0E-8D) return;
        Vec3 vel = delta.normalize().scale(speed);
        arrow.setDeltaMovement(vel);
        arrow.setYRot((float) (Mth.atan2(vel.x, vel.z) * Mth.RAD_TO_DEG));
        arrow.setXRot((float) (Mth.atan2(vel.y, vel.horizontalDistance()) * Mth.RAD_TO_DEG));
        arrow.hurtMarked = true;
    }
}
