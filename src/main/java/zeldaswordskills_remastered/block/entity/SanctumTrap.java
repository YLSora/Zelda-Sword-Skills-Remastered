package zeldaswordskills_remastered.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import zeldaswordskills_remastered.registry.ZSSRegistries;

/** Wall vents across the upper ring and a suspended volley above the last crossing. */
public enum SanctumTrap {
    ARROWS(0, ParticleTypes.CRIT),
    WIND(19, ParticleTypes.CLOUD),
    FIRE(37, ParticleTypes.FLAME);

    public static final String RANDOM = "RANDOM";
    static final int PERIOD = 112;
    private static final int WARNING = 20;
    private static final int ACTIVE = 48;
    private static final int RANK_INTERVAL = 8;
    private final int delay;
    private final SimpleParticleType particle;

    SanctumTrap(int delay, SimpleParticleType particle) {
        this.delay = delay;
        this.particle = particle;
    }

    static SanctumTrap choose(ServerLevel level, String pattern) {
        return RANDOM.equals(pattern) ? net.minecraft.Util.getRandom(values(), level.random) : valueOf(pattern);
    }

    void tick(ServerLevel level, BlockPos pos, PuzzleControllerBlockEntity.Action trap, int ticks) {
        Direction facing = trap.facing();
        boolean down = facing == Direction.DOWN;
        // Wall banks are staggered. The overhead warning must always start on the roll.
        int elapsed = down ? ticks : ticks - delay - (trap.flag() ? PERIOD / 2 : 0);
        if (elapsed < 0) return;
        int phase = elapsed % PERIOD - WARNING;
        if (phase > ACTIVE || phase < 0 && phase % 4 != 0) return;

        Vec3 forward = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 mouth = Vec3.atCenterOf(pos).add(forward.scale(0.75));
        if (phase < 0) {
            if (phase == -WARNING)
                level.playSound(null, pos, SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 1.2F, 0.7F);
            for (BlockPos port : ports(pos, trap)) {
                Vec3 start = Vec3.atCenterOf(port).add(forward.scale(0.75));
                level.sendParticles(particle, start.x, start.y, start.z, 10, 0.25, 0.35, 0.25, 0.035);
                // Trace the danger zone before the first shot.
                Vec3 cue = start.add(forward.scale((phase + WARNING) * (down ? 0.2 : 0.9)));
                level.sendParticles(particle, cue.x, cue.y, cue.z, 4, 0.15, 0.2, 0.15, 0.025);
            }
        } else if (this == WIND) {
            if (phase == ACTIVE) return;
            if (phase == 0)
                level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.BLOCKS, 1.2F, 0.55F);
            if (down && phase % 2 == 0) {
                for (BlockPos port : ports(pos, trap)) {
                    level.sendParticles(ParticleTypes.CLOUD, port.getX() + 0.5, mouth.y, port.getZ() + 0.5,
                            0, 0, -1, 0, 0.8);
                }
            }
            gust(level, mouth, forward, phase);
        } else if (phase % RANK_INTERVAL == 0) {
            level.playSound(null, pos, this == FIRE ? SoundEvents.BLAZE_SHOOT : SoundEvents.DISPENSER_LAUNCH,
                    SoundSource.BLOCKS, 1.0F, 1.1F);
            if (down) {
                for (BlockPos port : ports(pos, trap)) {
                    launch(level, Vec3.atCenterOf(port).add(0, -0.75, 0), forward);
                }
                return;
            }
            Vec3 side = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
            // Alternate high and low ranks, covering the gaps in the preceding fan.
            boolean low = (phase / RANK_INTERVAL) % 2 != 0;
            for (int i = -2; i <= 2; i++) {
                double lane = i + (low ? 0.5 : 0);
                Vec3 start = mouth.add(side.scale(lane * 0.25)).add(0, low ? -0.65 : -0.1, 0);
                Vec3 aim = forward.add(side.scale(lane * 0.115)).normalize();
                launch(level, start, aim);
            }
        }
    }

    private static Iterable<BlockPos> ports(BlockPos pos, PuzzleControllerBlockEntity.Action trap) {
        return BlockPos.betweenClosed(pos.offset(trap.x0(), trap.y0(), trap.z0()),
                pos.offset(trap.x1(), trap.y1(), trap.z1()));
    }

    private void launch(ServerLevel level, Vec3 start, Vec3 aim) {
        level.addFreshEntity(this == FIRE ? new Ember(level, start, aim) : new Dart(level, start, aim));
    }

    private static void gust(ServerLevel level, Vec3 mouth, Vec3 forward, int phase) {
        boolean down = forward.y < 0;
        Vec3 end = mouth.add(forward.scale(down ? 5 : 15));
        AABB lane = down ? new AABB(mouth, end).inflate(1.5, 0, 1.5)
                : new AABB(mouth, end).inflate(1.3, 1.4, 1.3);
        if (phase % 2 == 0) {
            for (int d = 0; d < 5; d++) {
                Vec3 p = mouth.add(forward.scale(down ? d : d * 3));
                level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, forward.x, forward.y, forward.z, 0.8);
            }
        }
        for (Player player : level.getEntitiesOfClass(Player.class, lane, p -> p.isAlive() && !p.isSpectator())) {
            // Finishing a pull restores gravity and clears velocity. Push only after releasing it.
            for (var hook : level.getEntities(ZSSRegistries.HOOKSHOT.get(), player.getBoundingBox().inflate(28),
                    shot -> shot.isAnchored())) {
                hook.interruptHookPull(player);
            }
            Vec3 motion = player.getDeltaMovement();
            double along = motion.dot(forward);
            if (along < 0.8) {
                player.setDeltaMovement(motion.add(forward.scale(1.15 - along)));
                player.hasImpulse = true;
                player.hurtMarked = true;
            }
        }
    }

    // Use vanilla visuals and entity hits, but never light blocks, trip switches,
    // leave arrows in the walls or reload a volley as ordinary projectiles.
    private static final class Dart extends Arrow {
        private final int lifetime;

        Dart(ServerLevel level, Vec3 start, Vec3 aim) {
            super(level, start.x, start.y, start.z);
            // A descending shot must expire below the crossing, above the next ring.
            lifetime = aim.y < 0 ? 4 : 12;
            setNoGravity(true);
            shoot(aim.x, aim.y, aim.z, 1.35F, 0);
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override protected boolean canHitEntity(Entity target) { return target instanceof Player && super.canHitEntity(target); }
        @Override protected void onHitBlock(BlockHitResult hit) { discard(); }
        @Override public void tick() {
            if (tickCount >= lifetime) discard();
            else super.tick();
        }
    }

    private static final class Ember extends SmallFireball {
        private final int lifetime;

        Ember(ServerLevel level, Vec3 start, Vec3 aim) {
            super(level, start.x, start.y, start.z, aim.x, aim.y, aim.z);
            lifetime = aim.y < 0 ? 5 : 17;
            setDeltaMovement(aim.scale(0.9));
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override protected boolean canHitEntity(Entity target) { return target instanceof Player && super.canHitEntity(target); }
        @Override protected void onHitBlock(BlockHitResult hit) { discard(); }
        @Override public void tick() {
            if (tickCount >= lifetime) discard();
            else super.tick();
        }
    }
}
