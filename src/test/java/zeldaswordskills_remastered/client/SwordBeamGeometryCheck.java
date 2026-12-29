package zeldaswordskills_remastered.client;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import zeldaswordskills_remastered.entity.projectile.SwordBeamGeometry;

/** Checks SwordBeam renderer orientation and swept OBB hitbox math without starting a game client. */
public final class SwordBeamGeometryCheck {
    public static void main(String[] args) {
        checkRendererBasisAlignment();
        checkExtrudedMeshWinding();
        checkSweptHitboxBounds();
        System.out.println("SwordBeam geometry: renderer orientation, extruded mesh winding, and swept blade OBB bounds passed.");
    }

    private static void checkRendererBasisAlignment() {
        for (Vec3 direction : new Vec3[]{
                new Vec3(1, 0, 0), new Vec3(-1, 0, 0),
                new Vec3(0, 1, 0), new Vec3(0, -1, 0),
                new Vec3(0, 0, 1), new Vec3(0, 0, -1),
                new Vec3(1, 0, 1), new Vec3(-1, 0, 1),
                new Vec3(3, 5, -7), new Vec3(-4, -8, 2)
        }) {
            float fallbackYaw = 37.0F;
            SwordBeamGeometry.Basis basis = SwordBeamGeometry.basis(direction, fallbackYaw);
            Quaternionf rotation = SwordBeamRenderer.orientation(basis);
            Vec3 expectedForward = direction.normalize();

            assertVecEquals(rotation.transform(new Vector3f(0, 0, 1)), expectedForward,
                    "Leading edge (+Z) did not match flight direction " + direction);
            assertVecEquals(rotation.transform(new Vector3f(1, 0, 0)), basis.right(),
                    "Blade width (+X) did not match basis.right for " + direction);
            assertVecEquals(rotation.transform(new Vector3f(0, 1, 0)), basis.up(),
                    "Blade normal (+Y) did not match basis.up for " + direction);
            require(Math.abs(basis.right().y) < 1.0E-6D, "Blade right axis was not horizontal for " + direction);
            require(Math.abs(basis.right().dot(basis.forward())) < 1.0E-6D, "Right not orthogonal to forward");
            require(Math.abs(basis.up().dot(basis.forward())) < 1.0E-6D, "Up not orthogonal to forward");
            require(Math.abs(basis.right().dot(basis.up())) < 1.0E-6D, "Right not orthogonal to up");
        }

        SwordBeamGeometry.Basis zeroBasis = SwordBeamGeometry.basis(Vec3.ZERO, 90.0F);
        Quaternionf zeroRot = SwordBeamRenderer.orientation(zeroBasis);
        assertVecEquals(zeroRot.transform(new Vector3f(0, 0, 1)), new Vec3(1, 0, 0),
                "Zero velocity fallback yaw 90 deg must point +X");
    }

    private static void checkExtrudedMeshWinding() {
        boolean[][] crescent = {
                {false, true, true, false},
                {true, true, true, true},
                {true, false, false, true}
        };
        var quads = SwordBeamRenderer.buildExtrudedMesh(crescent, SwordBeamGeometry.HITBOX_WIDTH,
                SwordBeamGeometry.VISUAL_LENGTH, SwordBeamGeometry.VISUAL_HALF_THICKNESS);
        require(!quads.isEmpty(), "Extruded crescent mesh must produce quads");
        for (SwordBeamRenderer.Quad q : quads) {
            Vec3 e1 = new Vec3(q.x1() - q.x0(), q.y1() - q.y0(), q.z1() - q.z0());
            Vec3 e2 = new Vec3(q.x2() - q.x0(), q.y2() - q.y0(), q.z2() - q.z0());
            Vec3 cross = e1.cross(e2);
            double dot = cross.x * q.nx() + cross.y * q.ny() + cross.z * q.nz();
            require(dot > 1.0E-7D, "Extruded quad winding did not match outward normal: " + q);
            for (float y : new float[]{q.y0(), q.y1(), q.y2(), q.y3()}) {
                require(Math.abs(y) <= SwordBeamGeometry.VISUAL_HALF_THICKNESS + 1.0E-5F,
                        "Extruded vertex Y exceeded thickness: " + y);
            }
            for (float x : new float[]{q.x0(), q.x1(), q.x2(), q.x3()}) {
                require(Math.abs(x) <= SwordBeamGeometry.HALF_WIDTH + 1.0E-5F,
                        "Extruded vertex X exceeded blade width: " + x);
            }
        }
    }

    private static void checkSweptHitboxBounds() {
        Vec3 start = new Vec3(0, 10, 0);
        Vec3 end = new Vec3(1, 10, 0);
        SwordBeamGeometry.Basis horiz = SwordBeamGeometry.basis(end.subtract(start), 0.0F);

        require(SwordBeamGeometry.intersectsSweptBlade(boxAt(0.5, 10, 0.99, 0.3, 0.9, 0.3), start, end, horiz),
                "Target within halfWidth(0.7) + 0.3 should hit");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(0.5, 10, 1.02, 0.3, 0.9, 0.3), start, end, horiz),
                "Target beyond halfWidth(0.7) + 0.3 should miss");

        require(SwordBeamGeometry.intersectsSweptBlade(boxAt(0.5, 10.26, 0, 0.2, 0.1, 0.2), start, end, horiz),
                "Target within vertical blade height should hit");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(0.5, 10.30, 0, 0.2, 0.1, 0.2), start, end, horiz),
                "Target above vertical blade height should miss");

        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(-0.35, 10, 0, 0.3, 0.9, 0.3), start, end, horiz),
                "Target behind sweep start should miss");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(1.35, 10, 0, 0.3, 0.9, 0.3), start, end, horiz),
                "Target past sweep end should miss");

        Vec3 diagDir = new Vec3(1, 0, 1).normalize();
        Vec3 diagStart = new Vec3(0, 5, 0);
        Vec3 diagEnd = diagStart.add(diagDir.scale(2.0));
        SwordBeamGeometry.Basis diagBasis = SwordBeamGeometry.basis(diagDir, 0.0F);
        Vec3 mid = diagStart.add(diagDir);
        Vec3 nearSide = mid.add(diagBasis.right().scale(0.75));
        Vec3 farSide = mid.add(diagBasis.right().scale(1.15));
        require(SwordBeamGeometry.intersectsSweptBlade(boxAt(nearSide.x, nearSide.y, nearSide.z, 0.1, 0.5, 0.1),
                diagStart, diagEnd, diagBasis), "Diagonal sweep missed lateral target inside blade width");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(farSide.x, farSide.y, farSide.z, 0.1, 0.5, 0.1),
                diagStart, diagEnd, diagBasis), "Diagonal sweep hit lateral target outside blade width");

        Vec3 pitchDir = new Vec3(0, 1, 1).normalize();
        Vec3 pitchStart = new Vec3(0, 2, 0);
        Vec3 pitchEnd = pitchStart.add(pitchDir.scale(2.0));
        SwordBeamGeometry.Basis pitchBasis = SwordBeamGeometry.basis(pitchDir, 0.0F);
        Vec3 pitchMid = pitchStart.add(pitchDir);
        Vec3 pitchSide = pitchMid.add(pitchBasis.right().scale(0.65));
        Vec3 pitchAbove = pitchMid.add(pitchBasis.up().scale(0.45));
        require(SwordBeamGeometry.intersectsSweptBlade(boxAt(pitchSide.x, pitchSide.y, pitchSide.z, 0.1, 0.1, 0.1),
                pitchStart, pitchEnd, pitchBasis), "Pitched sweep missed lateral target inside blade width");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(pitchAbove.x, pitchAbove.y, pitchAbove.z, 0.1, 0.1, 0.1),
                pitchStart, pitchEnd, pitchBasis), "Pitched sweep hit target well above tilted blade plane");

        // Scaled Fierce Deity sweep (1.5x): halfWidth = 1.05, halfHeight = 0.2625
        AABB wideInside = boxAt(0.5, 10, 1.34, 0.3, 0.9, 0.3);
        AABB wideOutside = boxAt(0.5, 10, 1.37, 0.3, 0.9, 0.3);
        require(!SwordBeamGeometry.intersectsSweptBlade(wideInside, start, end, horiz, 1.0D),
                "Lateral target at z=1.34 should miss at scale=1.0");
        require(SwordBeamGeometry.intersectsSweptBlade(wideInside, start, end, horiz, 1.5D),
                "Lateral target within scaled halfWidth(1.05) + 0.3 should hit at scale=1.5");
        require(SwordBeamGeometry.sweptBounds(start, end, horiz, 1.5D).intersects(wideInside),
                "Scaled sweptBounds must include lateral target inside 1.5x blade width");
        require(!SwordBeamGeometry.intersectsSweptBlade(wideOutside, start, end, horiz, 1.5D),
                "Lateral target beyond scaled halfWidth(1.05) + 0.3 should miss at scale=1.5");

        AABB tallInside = boxAt(0.5, 10.35, 0, 0.2, 0.1, 0.2);
        AABB tallOutside = boxAt(0.5, 10.38, 0, 0.2, 0.1, 0.2);
        require(!SwordBeamGeometry.intersectsSweptBlade(tallInside, start, end, horiz, 1.0D),
                "Vertical target at y=10.35 should miss at scale=1.0");
        require(SwordBeamGeometry.intersectsSweptBlade(tallInside, start, end, horiz, 1.5D),
                "Vertical target within scaled halfHeight(0.2625) + 0.1 should hit at scale=1.5");
        require(!SwordBeamGeometry.intersectsSweptBlade(tallOutside, start, end, horiz, 1.5D),
                "Vertical target beyond scaled halfHeight(0.2625) + 0.1 should miss at scale=1.5");

        Vec3 diagScaledMiss = mid.add(diagBasis.right().scale(1.22));
        require(SwordBeamGeometry.intersectsSweptBlade(boxAt(farSide.x, farSide.y, farSide.z, 0.1, 0.5, 0.1),
                diagStart, diagEnd, diagBasis, 1.5D), "Scaled diagonal sweep missed lateral target inside 1.5x width");
        require(!SwordBeamGeometry.intersectsSweptBlade(boxAt(diagScaledMiss.x, diagScaledMiss.y, diagScaledMiss.z, 0.1, 0.5, 0.1),
                diagStart, diagEnd, diagBasis, 1.5D), "Scaled diagonal sweep hit lateral target outside 1.5x width");
    }

    private static AABB boxAt(double cx, double cy, double cz, double hx, double hy, double hz) {
        return new AABB(cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz);
    }

    private static void assertVecEquals(Vector3f actual, Vec3 expected, String message) {
        double dx = actual.x - expected.x;
        double dy = actual.y - expected.y;
        double dz = actual.z - expected.z;
        require(Math.sqrt(dx * dx + dy * dy + dz * dz) < 1.0E-5D,
                message + " (actual=" + actual + ", expected=" + expected + ")");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
