package zeldaswordskills_remastered.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Each server particle carries one ring's forward velocity. The client animates its eight puffs. */
public final class DekuGustParticle extends TextureSheetParticle {
    private static final int PUFFS = 8;
    private final double vx, vy, vz;
    private float angle;
    private float radius = 0.15F;

    private DekuGustParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                             float angle, SpriteSet sprites) {
        super(level, x + 0.15 * Mth.cos(angle), y, z + 0.15 * Mth.sin(angle));
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.angle = angle;
        lifetime = 20;
        quadSize = 0.2F;
        alpha = 0.7F;
        pickSprite(sprites);
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz) -> {
            float angle = level.getGameTime() * 0.1F;
            for (int i = 1; i < PUFFS; i++) {
                Minecraft.getInstance().particleEngine.add(new DekuGustParticle(level, x, y, z, vx, vy, vz,
                        angle + i * Mth.TWO_PI / PUFFS, sprites));
            }
            return new DekuGustParticle(level, x, y, z, vx, vy, vz, angle, sprites);
        };
    }

    @Override public void tick() {
        // Rise 0.2 blocks per tick, widening from the stem to the rim four blocks above it.
        float nextRadius = 0.15F + (age + 1) * 0.04F;
        float nextAngle = angle + 0.4F;
        xd = vx + nextRadius * Mth.cos(nextAngle) - radius * Mth.cos(angle);
        yd = vy + 0.2;
        zd = vz + nextRadius * Mth.sin(nextAngle) - radius * Mth.sin(angle);
        angle = nextAngle;
        radius = nextRadius;
        super.tick();
        float fade = Math.max(0, 2.0F * age / lifetime - 1.0F);
        quadSize = 0.2F + 0.1F * fade;
        alpha = 0.7F * (1 - fade);
    }

    @Override public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
