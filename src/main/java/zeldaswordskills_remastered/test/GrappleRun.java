package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas;

import java.util.ArrayDeque;
import java.util.HashMap;

/** One continuous traversal. Coordinates in the script are unmirrored, player Y is the feet. */
final class GrappleRun {
    private final GameTestHelper h;
    private final ServerLevel level;
    private final PuzzleChamberCanvas canvas;
    private final FakePlayer player;
    private final boolean mirror;

    GrappleRun(GameTestHelper h, PuzzleChamberCanvas canvas, FakePlayer player, boolean mirror) {
        this.h = h;
        this.level = h.getLevel();
        this.canvas = canvas;
        this.player = player;
        this.mirror = mirror;
    }

    BlockPos at(int x, int y, int z) {
        return canvas.toWorld(mirror ? canvas.width() - 1 - x : x, y, z);
    }

    private BlockPos local(BlockPos pos) {
        BlockPos origin = at(0, 0, 0);
        Vec3 delta = Vec3.atLowerCornerOf(pos.subtract(origin));
        return new BlockPos((int) delta.dot(Vec3.atLowerCornerOf(at(1, 0, 0).subtract(origin))),
                pos.getY() - origin.getY(), (int) delta.dot(Vec3.atLowerCornerOf(at(0, 0, 1).subtract(origin))));
    }

    private String route(BlockPos target) {
        return local(player.blockPosition()).toShortString() + " -> " + local(target).toShortString();
    }

    private String describe(BlockPos pos) {
        return local(pos).toShortString() + " " + level.getBlockState(pos) + " on " + level.getBlockState(pos.below());
    }

    private boolean supported(BlockPos pos) {
        AABB body = new AABB(0.2, 0, 0.2, 0.8, 1.8, 0.8).move(pos);
        return level.getFluidState(pos).isEmpty() && level.noCollision(player, body)
                && !level.noCollision(player, body.move(0, -0.01, 0));
    }

    void start(int x, int y, int z) {
        BlockPos pos = at(x, y, z);
        h.assertTrue(supported(pos), "Invalid entrance " + describe(pos));
        player.setPos(Vec3.atBottomCenterOf(pos));
        player.setOnGround(true);
        player.setNoGravity(false);
        player.setDeltaMovement(Vec3.ZERO);
    }

    void walk(int x, int y, int z) {
        BlockPos from = player.blockPosition(), end = at(x, y, z);
        String route = route(end);
        h.assertTrue(from.getY() == end.getY() && supported(end), "Invalid walk " + route + ": " + describe(end));
        var queue = new ArrayDeque<BlockPos>();
        var parent = new HashMap<BlockPos, BlockPos>();
        parent.put(from, null);
        queue.add(from);
        BlockPos nearest = from;
        while (!queue.isEmpty() && !parent.containsKey(end)) {
            BlockPos pos = queue.remove();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(d);
                if (parent.containsKey(next)) continue;
                BlockPos p = local(next);
                if (p.getX() < 0 || p.getX() >= canvas.width() || p.getZ() < 0 || p.getZ() >= canvas.depth()
                        || !supported(next)) continue;
                // A closed door's thin collision shape can lie entirely between two clear block centres.
                AABB sweep = new AABB(0.2, 0, 0.2, 0.8, 1.8, 0.8).move(pos)
                        .expandTowards(d.getStepX(), 0, d.getStepZ());
                if (!level.noCollision(player, sweep)) continue;
                if (next.distSqr(end) < nearest.distSqr(end)) nearest = next;
                parent.put(next, pos);
                queue.add(next);
            }
        }
        h.assertTrue(parent.containsKey(end), "No walk " + route + ", nearest " + describe(nearest)
                + ", ahead " + describe(nearest.relative(Direction.getNearest(end.getX() - nearest.getX(), 0,
                end.getZ() - nearest.getZ()))));
        var steps = new ArrayDeque<BlockPos>();
        for (BlockPos p = end; p != null; p = parent.get(p)) steps.addFirst(p);
        for (BlockPos p : steps) {
            Vec3 centre = Vec3.atBottomCenterOf(p);
            player.move(MoverType.SELF, centre.subtract(player.position()));
            h.assertTrue(player.position().distanceToSqr(centre) < 1.0E-6, "Blocked walk " + route + " at " + describe(p));
        }
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    void drop(int x, int y, int z) {
        BlockPos from = player.blockPosition(), end = at(x, y, z);
        String route = route(end);
        int height = from.getY() - end.getY();
        h.assertTrue(height > 0 && from.distManhattan(end.above(height)) == 1 && supported(end),
                "Invalid drop " + route + " onto " + describe(end));
        player.move(MoverType.SELF, Vec3.atBottomCenterOf(end.above(height)).subtract(player.position()));
        player.move(MoverType.SELF, new Vec3(0, -height - 0.1, 0));
        h.assertTrue(player.position().distanceToSqr(Vec3.atBottomCenterOf(end)) < 1.0E-6
                        && player.onGround() && level.noCollision(player),
                "Blocked drop " + route + " at " + describe(player.blockPosition()));
    }

    private void fire(Projectile projectile, Vec3 direction, float speed) {
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        projectile.shootFromRotation(player, pitch, yaw, 0, speed, 0);
    }

    private void sight(BlockPos target) {
        sight(target, Vec3.atCenterOf(target));
    }

    private void sight(BlockPos target, Vec3 aim) {
        var hit = level.clip(new ClipContext(player.getEyePosition(), aim,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        h.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target),
                "Blocked sight " + route(target) + " at " + describe(hit.getBlockPos()));
    }

    // Probe from a reachable edge with normal range and both hookable material sets.
    void blocked(int x, int y, int z) {
        BlockPos target = at(x, y, z);
        Vec3 aim = Vec3.atCenterOf(target);
        h.assertTrue(player.getEyePosition().distanceTo(aim) <= 12.8, "Invalid shortcut probe " + route(target));
        var hook = new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level, player, ToolProjectile.Mode.HOOKSHOT)
                .configureHook(12, true, true);
        fire(hook, aim.subtract(player.getEyePosition()), 1.6F);
        for (int i = 0; i < 10 && !hook.isAnchored() && !hook.isReturning(); i++) hook.tick();
        h.assertTrue(!hook.isAnchored(),
                "Premature anchor " + route(target) + " at " + describe(hook.blockPosition()));
        hook.discard();
    }

    void hook(int x, int y, int z, int landingY) {
        hook(x, y, z, landingY, Vec3.atCenterOf(at(x, y, z)));
    }

    // Aim diagonally at the middle of a straight beam. The hook should catch
    // the side of its nearest block before reaching the crosshair.
    void hookBeamSide(int endX, int y, int z, int landingY) {
        hook(endX, y, z, landingY, Vec3.atCenterOf(at(endX - 1, y, z)));
    }

    private void hook(int x, int y, int z, int landingY, Vec3 aim) {
        BlockPos target = at(x, y, z);
        String route = route(target);
        sight(target, aim);
        var hook = new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level, player, ToolProjectile.Mode.HOOKSHOT)
                .configureHook(12, false, false);
        fire(hook, aim.subtract(player.getEyePosition()), 1.6F);
        for (int i = 0; i < 10 && !hook.isAnchored() && !hook.isReturning(); i++) hook.tick();
        h.assertTrue(hook.isAnchored() && hook.position().distanceTo(Vec3.atCenterOf(target)) < 1,
                "Missed hook " + route + " near " + describe(hook.blockPosition()) + ", target " + describe(target));
        for (int i = 0; i < 24 && hook.isAnchored(); i++) {
            hook.tick();
            // Simulate the client's movement packets, including collisions with the landing lip.
            player.move(MoverType.SELF, player.getDeltaMovement());
        }
        h.assertTrue(!hook.isAnchored() && !player.isNoGravity(), "Hook failed to release " + route);
        hook.discard();
        player.move(MoverType.SELF, new Vec3(0, -4, 0));
        h.assertTrue(Math.abs(player.getY() - at(x, landingY, z).getY()) < 1.0E-5
                        && player.position().subtract(Vec3.atCenterOf(target)).horizontalDistance() <= 2.5
                        && player.onGround() && level.noCollision(player),
                "Missed landing " + route + ", wanted Y " + landingY + ", got " + describe(player.blockPosition()));
    }

    void whip(int x, int y, int z) {
        BlockPos target = at(x, y, z);
        sight(target);
        var state = level.getBlockState(target);
        h.assertTrue(state.is(ZSSRegistries.LEVER_GIANT.get()), "No lever " + describe(target));
        lash(Vec3.atCenterOf(target), null);
        h.assertTrue(level.getBlockState(target).getValue(MechanismBlocks.GiantLever.POWERED)
                != state.getValue(MechanismBlocks.GiantLever.POWERED), "Whip missed " + route(target));
    }

    void collect(int x, int y, int z) {
        BlockPos target = at(x, y, z);
        var key = ZSSRegistries.getItem("dungeon_key");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(target), it -> it.getItem().is(key));
        h.assertTrue(drops.size() == 1, "Expected one key " + route(target) + ", found " + drops.size());
        ItemEntity drop = drops.get(0);
        for (int i = 0; i < 15; i++) drop.tick();
        int before = player.getInventory().countItem(key);
        lash(drop.getBoundingBox().getCenter(), drop);
        h.assertTrue(drop.isRemoved() && player.getInventory().countItem(key) == before + 1,
                "Whip failed to collect " + route(target) + ", key at " + describe(drop.blockPosition()));
    }

    private void lash(Vec3 aim, ItemEntity drop) {
        var whip = new ToolProjectile(ZSSRegistries.WHIP.get(), level, player, ToolProjectile.Mode.WHIP).configureWhip(1);
        fire(whip, aim.subtract(whip.position()), 1.5F);
        for (int i = 0; i < 40 && !whip.isRemoved(); i++) {
            if (drop != null && drop.isAlive()) drop.tick();
            whip.tick();
        }
        whip.discard();
    }

    void hitCrystal(int x, int y, int z, ToolProjectile.Mode mode) {
        BlockPos target = at(x, y, z);
        sight(target);
        var before = level.getBlockState(target);
        var shot = switch (mode) {
            case HOOKSHOT -> new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level, player, mode).configureHook(12, false, false);
            case WHIP -> new ToolProjectile(ZSSRegistries.WHIP.get(), level, player, mode).configureWhip(1);
            case NUT -> new ToolProjectile(ZSSRegistries.SEEDSHOT.get(), level, player, mode);
            case ICE -> new ToolProjectile(ZSSRegistries.MAGIC_SPELL.get(), level, player, mode);
            default -> throw new IllegalArgumentException("Unexpected tool " + mode);
        };
        Vec3 centre = Vec3.atCenterOf(target);
        if (mode.isTethered()) {
            fire(shot, centre.subtract(player.getEyePosition()), mode == ToolProjectile.Mode.HOOKSHOT ? 1.6F : 1.5F);
        } else {
            float speed = mode == ToolProjectile.Mode.NUT ? 1.25F : 1.2F;
            Vec3 aim = centre.subtract(shot.position());
            double t = aim.length() / speed;
            fire(shot, aim.add(0, 0.015 * t * (t - 1), 0), speed);
        }
        for (int i = 0; i < 30 && !shot.isRemoved(); i++) shot.tick();
        shot.discard();
        h.assertTrue(level.getBlockState(target) != before, mode + " failed to toggle " + route(target));
    }

    void shoot(int x, int y, int z) {
        BlockPos target = at(x, y, z);
        sight(target);
        var before = level.getBlockState(target);
        var arrow = new Arrow(level, player);
        Vec3 aim = Vec3.atCenterOf(target).subtract(arrow.position());
        // A fully drawn arrow loses 0.05 vertical velocity per tick after the first.
        double t = aim.length() / 3;
        fire(arrow, aim.add(0, 0.025 * t * (t - 1), 0), 3);
        for (int i = 0; i < t + 3 && !arrow.isRemoved() && level.getBlockState(target) == before; i++) arrow.tick();
        arrow.discard();
        h.assertTrue(level.getBlockState(target) != before,
                "Arrow missed " + route(target) + " near " + describe(arrow.blockPosition()) + ", target " + before);
    }
}
