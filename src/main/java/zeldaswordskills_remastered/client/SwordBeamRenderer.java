package zeldaswordskills_remastered.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Quaternionf;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.entity.projectile.SwordBeam;
import zeldaswordskills_remastered.entity.projectile.SwordBeamGeometry;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class SwordBeamRenderer extends EntityRenderer<SwordBeam> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ZeldaSwordSkills_Remastered.MOD_ID, "textures/entity/sword_beam.png");

    record Quad(float x0, float y0, float z0, float u0, float v0,
                float x1, float y1, float z1, float u1, float v1,
                float x2, float y2, float z2, float u2, float v2,
                float x3, float y3, float z3, float u3, float v3,
                float nx, float ny, float nz) { }

    private final List<Quad> mesh;

    public SwordBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.mesh = loadMesh(context.getResourceManager());
    }

    @Override
    public void render(SwordBeam beam, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0D, beam.getBbHeight() * 0.5D, 0.0D);
        poseStack.mulPose(orientation(SwordBeamGeometry.basis(beam.getDeltaMovement(), beam.getYRot())));
        float scale = beam.beamScale();
        if (scale != 1.0F) {
            poseStack.scale(scale, scale, scale);
        }

        boolean fierce = beam.isFierceDeity();
        int r = fierce ? 75 : 255;
        int g = fierce ? 40 : 255;
        int b = fierce ? 120 : 255;
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vertices = buffers.getBuffer(BeamRenderType.INSTANCE);
        for (Quad quad : mesh) {
            emit(vertices, pose, quad, r, g, b);
        }

        poseStack.popPose();
        super.render(beam, yaw, partialTick, poseStack, buffers, packedLight);
    }

    static Quaternionf orientation(SwordBeamGeometry.Basis basis) {
        return Axis.YP.rotation(basis.yawRad()).mul(Axis.XP.rotation(basis.pitchRad()));
    }

    private static List<Quad> loadMesh(ResourceManager resources) {
        try {
            var resource = resources.getResource(TEXTURE);
            if (resource.isPresent()) {
                try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
                    int cols = image.getWidth();
                    int rows = image.getHeight();
                    if (cols > 0 && rows > 0) {
                        boolean[][] opaque = new boolean[rows][cols];
                        for (int py = 0; py < rows; py++) {
                            for (int px = 0; px < cols; px++) {
                                opaque[py][px] = ((image.getPixelRGBA(px, py) >>> 24) & 0xFF) > 10;
                            }
                        }
                        List<Quad> built = buildExtrudedMesh(opaque, SwordBeamGeometry.HITBOX_WIDTH,
                                SwordBeamGeometry.VISUAL_LENGTH, SwordBeamGeometry.VISUAL_HALF_THICKNESS);
                        if (!built.isEmpty()) return built;
                    }
                }
            }
        } catch (IOException ignored) {
            // Fall back to a single thin slab if a custom pack supplies an unreadable image.
        }
        return buildExtrudedMesh(new boolean[][]{{true}}, SwordBeamGeometry.HITBOX_WIDTH,
                SwordBeamGeometry.VISUAL_LENGTH, SwordBeamGeometry.VISUAL_HALF_THICKNESS);
    }

    /**
     * Builds a single thin 3D extruded blade mesh from a pixel mask with outward-facing CCW quads.
     * Row 0 (+Z) is the leading edge; columns span [-width/2, +width/2].
     */
    static List<Quad> buildExtrudedMesh(boolean[][] opaque, float width, float length, float halfThickness) {
        int rows = opaque.length;
        int cols = rows == 0 ? 0 : opaque[0].length;
        if (rows == 0 || cols == 0) return List.of();

        float halfWidth = width * 0.5F;
        float halfLength = length * 0.5F;
        float yTop = halfThickness;
        float yBot = -halfThickness;
        List<Quad> quads = new ArrayList<>();

        // Top and bottom faces merged into contiguous opaque horizontal row spans.
        for (int py = 0; py < rows; py++) {
            float zFront = halfLength - (py / (float) rows) * length;
            float zBack = halfLength - ((py + 1) / (float) rows) * length;
            float v0 = py / (float) rows;
            float v1 = (py + 1) / (float) rows;

            int px = 0;
            while (px < cols) {
                if (!opaque[py][px]) {
                    px++;
                    continue;
                }
                int start = px;
                while (px < cols && opaque[py][px]) px++;
                int end = px;

                float x0 = -halfWidth + (start / (float) cols) * width;
                float x1 = -halfWidth + (end / (float) cols) * width;
                float u0 = start / (float) cols;
                float u1 = end / (float) cols;

                // Top (+Y)
                quads.add(new Quad(
                        x0, yTop, zBack, u0, v1,
                        x0, yTop, zFront, u0, v0,
                        x1, yTop, zFront, u1, v0,
                        x1, yTop, zBack, u1, v1,
                        0.0F, 1.0F, 0.0F));
                // Bottom (-Y)
                quads.add(new Quad(
                        x0, yBot, zBack, u0, v1,
                        x1, yBot, zBack, u1, v1,
                        x1, yBot, zFront, u1, v0,
                        x0, yBot, zFront, u0, v0,
                        0.0F, -1.0F, 0.0F));
            }
        }

        // Extruded perimeter rim walls around the pixel silhouette.
        for (int py = 0; py < rows; py++) {
            float zFront = halfLength - (py / (float) rows) * length;
            float zBack = halfLength - ((py + 1) / (float) rows) * length;
            float vMid = (py + 0.5F) / rows;
            for (int px = 0; px < cols; px++) {
                if (!opaque[py][px]) continue;
                float x0 = -halfWidth + (px / (float) cols) * width;
                float x1 = -halfWidth + ((px + 1) / (float) cols) * width;
                float uMid = (px + 0.5F) / cols;

                if (py == 0 || !opaque[py - 1][px]) {
                    // Front (+Z)
                    quads.add(new Quad(
                            x0, yBot, zFront, uMid, vMid,
                            x1, yBot, zFront, uMid, vMid,
                            x1, yTop, zFront, uMid, vMid,
                            x0, yTop, zFront, uMid, vMid,
                            0.0F, 0.0F, 1.0F));
                }
                if (py == rows - 1 || !opaque[py + 1][px]) {
                    // Back (-Z)
                    quads.add(new Quad(
                            x1, yBot, zBack, uMid, vMid,
                            x0, yBot, zBack, uMid, vMid,
                            x0, yTop, zBack, uMid, vMid,
                            x1, yTop, zBack, uMid, vMid,
                            0.0F, 0.0F, -1.0F));
                }
                if (px == 0 || !opaque[py][px - 1]) {
                    // Left (-X)
                    quads.add(new Quad(
                            x0, yBot, zBack, uMid, vMid,
                            x0, yBot, zFront, uMid, vMid,
                            x0, yTop, zFront, uMid, vMid,
                            x0, yTop, zBack, uMid, vMid,
                            -1.0F, 0.0F, 0.0F));
                }
                if (px == cols - 1 || !opaque[py][px + 1]) {
                    // Right (+X)
                    quads.add(new Quad(
                            x1, yBot, zFront, uMid, vMid,
                            x1, yBot, zBack, uMid, vMid,
                            x1, yTop, zBack, uMid, vMid,
                            x1, yTop, zFront, uMid, vMid,
                            1.0F, 0.0F, 0.0F));
                }
            }
        }
        return List.copyOf(quads);
    }

    private static void emit(VertexConsumer vertices, PoseStack.Pose pose, Quad q, int r, int g, int b) {
        vertex(vertices, pose, q.x0, q.y0, q.z0, q.u0, q.v0, q.nx, q.ny, q.nz, r, g, b);
        vertex(vertices, pose, q.x1, q.y1, q.z1, q.u1, q.v1, q.nx, q.ny, q.nz, r, g, b);
        vertex(vertices, pose, q.x2, q.y2, q.z2, q.u2, q.v2, q.nx, q.ny, q.nz, r, g, b);
        vertex(vertices, pose, q.x3, q.y3, q.z3, q.u3, q.v3, q.nx, q.ny, q.nz, r, g, b);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose,
                               float x, float y, float z, float u, float v,
                               float nx, float ny, float nz, int r, int g, int b) {
        vertices.vertex(pose.pose(), x, y, z)
                .color(r, g, b, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), nx, ny, nz).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(SwordBeam beam) {
        return TEXTURE;
    }

    /** Full-bright translucent render type with backface culling and depth write for a crisp single-layer slab. */
    private static final class BeamRenderType extends RenderType {
        private static final RenderType INSTANCE = create(
                "zss_sword_beam",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                256,
                true,
                true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new TextureStateShard(TEXTURE, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(CULL)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false));

        private BeamRenderType() {
            super("zss_sword_beam", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                    256, true, true, () -> { }, () -> { });
        }
    }
}
