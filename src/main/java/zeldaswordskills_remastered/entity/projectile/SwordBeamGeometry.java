package zeldaswordskills_remastered.entity.projectile;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared dimensions, flight-aligned basis, and swept OBB intersection math for Sword Beam. */
public final class SwordBeamGeometry {
    public static final float HITBOX_WIDTH = 1.4F;
    public static final float HITBOX_HEIGHT = 0.35F;
    public static final float VISUAL_LENGTH = 1.2F;
    public static final float VISUAL_HALF_THICKNESS = 0.045F;
    public static final double HALF_WIDTH = HITBOX_WIDTH * 0.5D;
    public static final double HALF_HEIGHT = HITBOX_HEIGHT * 0.5D;
    public static final double FLIGHT_SPEED = 1.0D;

    public record Basis(Vec3 right, Vec3 up, Vec3 forward, float yawRad, float pitchRad) { }

    private SwordBeamGeometry() { }

    public static Basis basis(Vec3 movement, float fallbackYawDeg) {
        double lengthSqr = movement.lengthSqr();
        if (lengthSqr < 1.0E-12D) {
            float yawRad = fallbackYawDeg * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(Math.sin(yawRad), 0.0D, Math.cos(yawRad));
            Vec3 right = new Vec3(Math.cos(yawRad), 0.0D, -Math.sin(yawRad));
            return new Basis(right, new Vec3(0.0D, 1.0D, 0.0D), forward, yawRad, 0.0F);
        }
        Vec3 forward = movement.scale(1.0D / Math.sqrt(lengthSqr));
        double horizontal = forward.horizontalDistance();
        float yawRad = horizontal > 1.0E-4D
                ? (float) Math.atan2(forward.x, forward.z)
                : fallbackYawDeg * Mth.DEG_TO_RAD;
        float pitchRad = (float) -Math.atan2(forward.y, horizontal);
        Vec3 right = new Vec3(Math.cos(yawRad), 0.0D, -Math.sin(yawRad));
        Vec3 up = new Vec3(-forward.y * Math.sin(yawRad), horizontal, -forward.y * Math.cos(yawRad));
        return new Basis(right, up, forward, yawRad, pitchRad);
    }

    public static AABB sweptBounds(Vec3 startCenter, Vec3 endCenter, Basis basis) {
        return sweptBounds(startCenter, endCenter, basis, 1.0D);
    }

    public static AABB sweptBounds(Vec3 startCenter, Vec3 endCenter, Basis basis, double scale) {
        double halfWidth = HALF_WIDTH * scale;
        double halfHeight = HALF_HEIGHT * scale;
        double halfSweep = endCenter.subtract(startCenter).length() * 0.5D;
        Vec3 obbCenter = startCenter.add(endCenter).scale(0.5D);
        Vec3 r = basis.right();
        Vec3 u = basis.up();
        Vec3 f = basis.forward();
        double ex = halfWidth * Math.abs(r.x) + halfHeight * Math.abs(u.x) + halfSweep * Math.abs(f.x);
        double ey = halfWidth * Math.abs(r.y) + halfHeight * Math.abs(u.y) + halfSweep * Math.abs(f.y);
        double ez = halfWidth * Math.abs(r.z) + halfHeight * Math.abs(u.z) + halfSweep * Math.abs(f.z);
        return new AABB(
                obbCenter.x - ex, obbCenter.y - ey, obbCenter.z - ez,
                obbCenter.x + ex, obbCenter.y + ey, obbCenter.z + ez);
    }

    public static boolean intersectsSweptBlade(AABB box, Vec3 startCenter, Vec3 endCenter, Basis basis) {
        return intersectsSweptBlade(box, startCenter, endCenter, basis, 1.0D);
    }

    public static boolean intersectsSweptBlade(AABB box, Vec3 startCenter, Vec3 endCenter, Basis basis, double scale) {
        double halfSweep = endCenter.subtract(startCenter).length() * 0.5D;
        Vec3 obbCenter = startCenter.add(endCenter).scale(0.5D);
        return intersectsObb(box, obbCenter, basis.right(), basis.up(), basis.forward(),
                HALF_WIDTH * scale, HALF_HEIGHT * scale, halfSweep);
    }

    static boolean intersectsObb(AABB box, Vec3 obbCenter, Vec3 r, Vec3 u, Vec3 f,
                                 double er, double eu, double ef) {
        double ax = (box.maxX - box.minX) * 0.5D;
        double ay = (box.maxY - box.minY) * 0.5D;
        double az = (box.maxZ - box.minZ) * 0.5D;
        Vec3 d = obbCenter.subtract(box.getCenter());

        if (isSeparated(1.0D, 0.0D, 0.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(0.0D, 1.0D, 0.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(0.0D, 0.0D, 1.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;

        if (isSeparated(r.x, r.y, r.z, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(u.x, u.y, u.z, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(f.x, f.y, f.z, d, ax, ay, az, r, u, f, er, eu, ef)) return false;

        if (isSeparated(0.0D, -r.z, r.y, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(0.0D, -u.z, u.y, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(0.0D, -f.z, f.y, d, ax, ay, az, r, u, f, er, eu, ef)) return false;

        if (isSeparated(r.z, 0.0D, -r.x, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(u.z, 0.0D, -u.x, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(f.z, 0.0D, -f.x, d, ax, ay, az, r, u, f, er, eu, ef)) return false;

        if (isSeparated(-r.y, r.x, 0.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(-u.y, u.x, 0.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;
        if (isSeparated(-f.y, f.x, 0.0D, d, ax, ay, az, r, u, f, er, eu, ef)) return false;

        return true;
    }

    private static boolean isSeparated(double lx, double ly, double lz, Vec3 d,
                                       double ax, double ay, double az,
                                       Vec3 r, Vec3 u, Vec3 f,
                                       double er, double eu, double ef) {
        if (lx * lx + ly * ly + lz * lz < 1.0E-12D) return false;
        double dist = Math.abs(d.x * lx + d.y * ly + d.z * lz);
        double ra = ax * Math.abs(lx) + ay * Math.abs(ly) + az * Math.abs(lz);
        double rb = er * Math.abs(r.x * lx + r.y * ly + r.z * lz)
                + eu * Math.abs(u.x * lx + u.y * ly + u.z * lz)
                + ef * Math.abs(f.x * lx + f.y * ly + f.z * lz);
        return dist > ra + rb;
    }
}
