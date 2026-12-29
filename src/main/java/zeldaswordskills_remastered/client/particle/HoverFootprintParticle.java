package zeldaswordskills_remastered.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One stationary footprint. Only its individual sparks turn towards the camera. */
public final class HoverFootprintParticle extends TextureSheetParticle {
    // Toe to heel, leaving one row open under the arch.
    private static final int[] ROW_WIDTHS = {2, 3, 2, 1, 0, 2};
    private static final float SPACING = 0.115F;
    private final float leftX, leftZ, side;

    private HoverFootprintParticle(ClientLevel level, double x, double y, double z,
                                   double leftX, double side, double leftZ, SpriteSet sprites) {
        super(level, x, y, z);
        this.leftX = (float) leftX * SPACING;
        this.leftZ = (float) leftZ * SPACING;
        this.side = (float) side;
        lifetime = 10;
        hasPhysics = false;
        setBoundingBox(getBoundingBox().inflate(0.4, 0.15, 0.4));
        pickSprite(sprites);
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz) -> new HoverFootprintParticle(level, x, y, z, dx, dy, dz, sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partialTick) {
        Vec3 eye = camera.getPosition();
        float progress = (age + partialTick) / lifetime;
        alpha = Math.max(0, Math.min(1, 2 * (1 - progress)));
        float y0 = (float) (y - eye.y);
        for (int row = 0; row < ROW_WIDTHS.length; row++) {
            int width = ROW_WIDTHS[row];
            float forward = 2.5F - row;
            for (int col = 0; col < width; col++) {
                float across = (width == 1 ? 0.8F : col - (width - 1) * 0.5F) * side;
                float x0 = (float) (x - eye.x) + across * leftX - forward * leftZ;
                float z0 = (float) (z - eye.z) + across * leftZ + forward * leftX;
                boolean highlight = (row + col) % 3 == 0;
                gCol = highlight ? 0.97F : 0.85F;
                bCol = highlight ? 0.57F : 0.14F;
                float size = (highlight ? 0.14F : 0.115F) * (1 - 0.2F * progress);
                spark(out, camera, x0, y0, z0, size);
            }
        }
    }

    private void spark(VertexConsumer out, Camera camera, float x, float y, float z, float size) {
        Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
        vertex(out, x, y, z, left, up, -size, -size, getU1(), getV1());
        vertex(out, x, y, z, left, up, -size,  size, getU1(), getV0());
        vertex(out, x, y, z, left, up,  size,  size, getU0(), getV0());
        vertex(out, x, y, z, left, up,  size, -size, getU0(), getV1());
    }

    private void vertex(VertexConsumer out, float x, float y, float z, Vector3f left, Vector3f up,
                        float uOffset, float vOffset, float u, float v) {
        out.vertex(x + left.x * uOffset + up.x * vOffset, y + left.y * uOffset + up.y * vOffset,
                        z + left.z * uOffset + up.z * vOffset)
                .uv(u, v).color(1.0F, gCol, bCol, alpha).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
