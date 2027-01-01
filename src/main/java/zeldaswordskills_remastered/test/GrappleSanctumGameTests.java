package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.DungeonIronDoorBlock;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.block.ReturnCircleBlock;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile.Mode;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.NetherPuzzleChambers;
import zeldaswordskills_remastered.worldgen.PuzzleChamberCanvas;
import zeldaswordskills_remastered.worldgen.PuzzleChamberTheme;

import java.util.List;
import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrappleSanctumGameTests {
    private GrappleSanctumGameTests() {}

    @GameTest(template = "zssgametests.grapple_empty", templateNamespace = "minecraft", batch = "zssLavaLake", timeoutTicks = 400)
    public static void windingRoute(GameTestHelper h) {
        new Route(h, false, Rotation.CLOCKWISE_90).run();
    }

    @GameTest(template = "zssgametests.grapple_empty", templateNamespace = "minecraft", batch = "zssLavaLake", timeoutTicks = 400)
    public static void reverseRoute(GameTestHelper h) {
        new Route(h, true, Rotation.CLOCKWISE_180).run();
    }

    private static final class Route {
        final GameTestHelper h;
        final ServerLevel level;
        final FakePlayer player;
        final GrappleRun r;
        final boolean breakPegs;

        Route(GameTestHelper h, boolean mirror, Rotation turn) {
            this.h = h;
            breakPegs = mirror;
            level = h.getLevel();
            var theme = PuzzleChamberTheme.GRAPPLE_SANCTUM;
            BlockPos origin = h.absolutePos(new BlockPos(1, 2, 1));
            var bounds = PuzzleChamberCanvas.rotatedBounds(origin, theme.width(), theme.height(), theme.depth(), turn);
            var canvas = new PuzzleChamberCanvas(level, bounds, origin, theme.width(), theme.depth(), turn, 1754L);
            NetherPuzzleChambers.build(canvas, theme, mirror ? 1 : 0, 0);
            PuzzleChamberGameTests.assertCleanEventDungeon(h, level, canvas, theme.width(), theme.height(), theme.depth(), "LavaLake");
            player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "lake_solver"));
            player.getAbilities().instabuild = false;
            r = new GrappleRun(h, canvas, player, mirror);
        }

        void relay(int x, int y, int z) {
            BlockPos pos = r.at(x, y, z);
            h.assertTrue(level.getBlockEntity(pos) instanceof PuzzleControllerBlockEntity, "Missing relay " + pos);
            PuzzleControllerBlockEntity.evaluateNow(level, pos);
        }

        void gate(int x, int y, int z, boolean open) {
            var state = level.getBlockState(r.at(x, y, z));
            h.assertTrue(state.is(ZSSRegistries.PUZZLE_GATE.get()) && state.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) == open,
                    "Gate " + x + "," + y + "," + z + " expected open=" + open + " got " + state);
        }

        void take(int x, int y, int z) {
            BlockPos pos = r.at(x, y, z);
            h.assertTrue(player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) < 4.5 && level.isEmptyBlock(pos.above())
                    && level.getBlockEntity(pos) instanceof ChestBlockEntity, "Key chest out of reach at " + pos);
            var key = ((ChestBlockEntity) level.getBlockEntity(pos)).removeItem(13, 1);
            h.assertTrue(key.is(ZSSRegistries.getItem("dungeon_key")) && player.getInventory().add(key), "No key at " + pos);
        }

        void unlock(int x, int y, int z) {
            BlockPos door = r.at(x, y, z);
            var state = level.getBlockState(door);
            h.assertTrue(state.is(ZSSRegistries.DUNGEON_IRON_DOOR.get()) && !state.getValue(DungeonIronDoorBlock.UNLOCKED)
                    && player.blockPosition().distManhattan(door) == 1, "Expected locked door at " + door);
            Vec3 approach = player.position();
            Vec3 stride = Vec3.atBottomCenterOf(door).subtract(approach).scale(2);
            player.move(MoverType.SELF, stride);
            h.assertTrue(player.position().distanceTo(approach.add(stride)) > .2, "Passed a locked door " + door);
            player.move(MoverType.SELF, approach.subtract(player.position()));
            var key = new ItemStack(ZSSRegistries.getItem("dungeon_key"));
            int slot = player.getInventory().findSlotMatchingItem(key);
            h.assertTrue(slot >= 0 && player.getInventory().countItem(key.getItem()) == 1, "Wrong key count at " + door);
            player.setItemInHand(InteractionHand.MAIN_HAND, player.getInventory().removeItem(slot, 1));
            state.use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(door), Direction.UP, door, false));
            h.assertTrue(level.getBlockState(door).getValue(DungeonIronDoorBlock.OPEN) && player.getMainHandItem().isEmpty(),
                    "Lock did not consume the key at " + door);
        }

        void step(int x, int y, int z) {
            BlockPos goal = r.at(x, y, z);
            h.assertTrue(player.blockPosition().distManhattan(goal.below()) == 1, "Bad step to " + goal);
            player.move(MoverType.SELF, new Vec3(0, 1.05, 0));
            player.move(MoverType.SELF, Vec3.atBottomCenterOf(goal).add(0, .05, 0).subtract(player.position()));
            player.move(MoverType.SELF, new Vec3(0, -.1, 0));
            h.assertTrue(player.position().distanceTo(Vec3.atBottomCenterOf(goal)) < .01 && player.onGround(),
                    "Blocked step to " + goal);
        }

        void breakPeg(int x, int y, int z) {
            if (!breakPegs) return;
            BlockPos peg = r.at(x, y, z);
            ItemStack previous = player.getMainHandItem();
            h.assertTrue(player.getEyePosition().distanceTo(Vec3.atCenterOf(peg)) < 4.5, "Peg out of reach");
            PuzzleChamberGameTests.drivePeg(player, new ItemStack(ZSSRegistries.getItem("megaton_hammer")), peg, 2);
            relay(x, y - 2, z);
            h.assertTrue(level.getBlockState(peg).is(ZSSRegistries.HOOK_TARGET_ALL.get()), "Lost return target at " + peg);
            player.setItemInHand(InteractionHand.MAIN_HAND, previous);
            // The entire route runs in one server tick. Resolve the loose peg before the return shot.
            for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(peg))) {
                drop.setNoPickUpDelay();
                drop.playerTouch(player);
            }
        }

        void fly(int x, int y, int z, int tx, int ty, int tz, int landing) {
            r.walk(x, y, z);
            r.hook(tx, ty, tz, landing);
        }

        void lift(int y, int z) {
            h.assertTrue(!player.getInventory().contains(new ItemStack(ZSSRegistries.getItem("dungeon_key"))),
                    "A key carried over to the next floor");
            relay(46, y, z + 8);
            r.walk(46, y + 1, z + 13);
            step(46, y + 2, z + 14);
            r.hook(46, y + 8, z + 7, y + 7);
            r.walk(46, y + 7, z + 4);
            step(46, y + 8, z + 3);
            r.hook(46, y + 14, z + 10, y + 13);
        }

        void lake() {
            gate(41, 3, 49, false);
            gate(24, 15, 11, false);
            gate(44, 15, 20, false);
            gate(23, 27, 13, false);
            // The south crossing and the well are already visible before any puzzle.
            for (BlockPos pos : List.of(r.at(24, 4, 30), r.at(26, 4, 42), r.at(39, 4, 44))) {
                h.assertTrue(level.getBlockState(pos).is(ZSSRegistries.HOOK_TARGET_ALL.get()), "Missing lake target " + pos);
            }
            r.walk(29, 3, 10);
            r.blocked(26, 10, 15);
            fly(22, 3, 9, 11, 4, 9, 3);
            gate(8, 3, 10, false);
            fly(11, 3, 14, 11, 4, 24, 3);
            r.walk(16, 3, 23);
            r.blocked(22, 4, 26);
            r.whip(24, 4, 23);
            relay(15, 2, 23);
            r.walk(16, 3, 26);
            r.shoot(22, 4, 26);
            relay(26, 2, 26);
            r.shoot(27, 4, 26);
            relay(26, 6, 14);
            relay(22, 2, 28);
            fly(11, 3, 20, 11, 4, 9, 3);
            r.walk(9, 3, 10);
            take(7, 3, 10);
            fly(11, 3, 14, 11, 4, 24, 3);
            fly(16, 3, 30, 24, 4, 30, 3);
            if (breakPegs) {
                fly(26, 3, 32, 26, 4, 42, 3);
                fly(30, 3, 44, 39, 4, 44, 3);
                gate(41, 3, 49, false);
                gate(46, 14, 39, false);
                fly(37, 3, 42, 26, 4, 42, 3);
                fly(24, 3, 39, 24, 4, 30, 3);
            }
            h.assertTrue(level.isEmptyBlock(r.at(26, 10, 15)), "North beam already deployed");
            r.walk(29, 3, 29);
            unlock(29, 3, 28);
            r.walk(30, 3, 25);
            r.whip(38, 4, 25);
            relay(29, 2, 26);
            fly(26, 3, 24, 26, 10, 15, 7);
            r.walk(29, 7, 14);
            r.blocked(38, 8, 15);
            r.blocked(29, 15, 14);
            r.shoot(39, 8, 14);
            relay(38, 6, 14);
            fly(29, 7, 15, 38, 8, 15, 7);
            r.walk(42, 7, 15);
            r.whip(42, 8, 7);
            relay(42, 6, 13);
            r.walk(36, 7, 12);
            r.hookBeamSide(27, 10, 15, 7);
            r.walk(26, 7, 15);
            r.shoot(26, 8, 7);
            relay(25, 7, 7);
            r.collect(26, 10, 7);
            r.walk(26, 7, 16);
            r.drop(26, 5, 17);
            r.drop(26, 3, 18);
            fly(26, 3, 32, 26, 4, 42, 3);
            fly(30, 3, 44, 39, 4, 44, 3);
            r.walk(41, 3, 49);
            gate(46, 14, 39, false);
            unlock(42, 3, 49);
            lift(2, 34);
        }

        void spire() {
            relay(42, 14, 44);
            fly(42, 15, 44, 31, 16, 44, 15);
            fly(22, 15, 41, 13, 16, 41, 15);
            r.walk(9, 15, 38);
            if (breakPegs) {
                r.hitCrystal(9, 21, 30, Mode.WHIP);
                r.hitCrystal(9, 21, 30, Mode.NUT);
                r.hitCrystal(9, 21, 30, Mode.ICE);
            } else {
                r.hitCrystal(9, 21, 30, Mode.HOOKSHOT);
            }
            relay(16, 14, 25);
            fly(12, 15, 38, 12, 16, 27, 15);
            r.walk(12, 15, 22);
            r.blocked(12, 18, 11);
            fly(16, 15, 26, 26, 16, 26, 15);
            breakPeg(26, 16, 26);
            r.walk(30, 15, 26);
            r.blocked(39, 16, 28);
            gate(9, 15, 42, false);
            r.whip(38, 16, 26);
            gate(9, 15, 42, true);
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(r.at(8, 15, 42)),
                    PuzzleControllerBlockEntity::isWhipKey).size() == 1, "The lever must release the key immediately");
            h.assertTrue(level.getBlockState(r.at(9, 21, 30)).getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE),
                    "The key must appear while the tower is still gold");
            fly(22, 15, 27, 12, 16, 27, 15);
            fly(13, 15, 31, 13, 16, 41, 15);
            if (breakPegs) {
                // Deliberately miss the key and turn back from the locked door.
                fly(12, 15, 38, 12, 16, 27, 15);
                fly(12, 15, 22, 12, 18, 11, 15);
                fly(16, 15, 11, 23, 16, 11, 15);
                r.walk(21, 15, 8);
                r.hookBeamSide(13, 18, 11, 15);
                fly(12, 15, 16, 12, 16, 27, 15);
                fly(13, 15, 31, 13, 16, 41, 15);
            }
            r.walk(16, 15, 42);
            r.collect(8, 15, 42);
            fly(12, 15, 38, 12, 16, 27, 15);
            fly(12, 15, 22, 12, 18, 11, 15);
            fly(16, 15, 11, 23, 16, 11, 15);
            r.walk(24, 15, 11);
            unlock(25, 15, 11);
            gate(29, 15, 15, false);
            relay(30, 14, 10);
            r.walk(30, 15, 11);
            r.shoot(38, 16, 11);
            relay(29, 14, 14);
            fly(27, 15, 15, 26, 16, 26, 15);
            r.walk(29, 15, 22);
            r.collect(29, 15, 14);
            r.walk(23, 15, 22);
            r.shoot(23, 16, 14);
            relay(39, 14, 27);
            fly(30, 15, 28, 39, 16, 28, 15);
            r.walk(44, 15, 20);
            checkVents(false);
            unlock(44, 15, 19);
            checkVents(true);
            lift(14, 3);
        }

        void checkVents(boolean armed) {
            for (BlockPos pos : List.of(r.at(50, 28, 22), r.at(50, 28, 35), r.at(36, 28, 50),
                    r.at(20, 28, 50), r.at(2, 28, 34), r.at(18, 28, 2))) {
                PuzzleControllerBlockEntity.evaluateNow(level, pos);
                h.assertTrue(level.getBlockEntity(pos) instanceof PuzzleControllerBlockEntity be && be.isActive() == armed,
                        "Trap did not follow the second lift lock at " + pos);
            }
        }

        void tickVent(BlockPos pos) {
            PuzzleControllerBlockEntity.serverTick(level, pos, level.getBlockState(pos),
                    (PuzzleControllerBlockEntity) level.getBlockEntity(pos));
        }

        // Trace the shots to the actual crossing, including the long diagonal approach to the north door.
        void barrage(BlockPos vent, BlockPos crossing, Class<? extends Projectile> type) {
            boolean downward = vent.getY() > crossing.getY();
            var zone = downward ? new AABB(crossing).inflate(1, 0, 1) : new AABB(crossing).inflate(1.4, 1, 1.4);
            int waves = 0, first = -1;
            // Allow for the last vent's staggered start before checking two volleys.
            for (int tick = 0; tick < 360 && waves < 14; tick++) {
                tickVent(vent);
                var shots = level.getEntitiesOfClass(type, new AABB(vent).inflate(1.5));
                if (shots.isEmpty()) continue;
                int hits = 0;
                for (var shot : shots) {
                    for (int i = 0; i < 22 && shot.isAlive(); i++) {
                        // ServerLevel advances entity age before calling tick().
                        shot.tickCount++;
                        shot.tick();
                        if (shot.getBoundingBox().intersects(zone)) {
                            hits++;
                            break;
                        }
                    }
                    if (downward) {
                        while (shot.isAlive() && ++shot.tickCount <= 10) shot.tick();
                        h.assertTrue(!shot.isAlive() && shot.getY() > crossing.getY() - 3,
                                "Vault barrage outlived the crossing at " + shot.position());
                    }
                    shot.discard();
                }
                if (downward) {
                    h.assertTrue(shots.size() == 3 && hits == 3, "Volley missed the last flight at " + crossing);
                } else {
                    h.assertTrue(shots.size() >= 4 && hits > 0, "Volley missed crossing at " + crossing);
                }
                if (waves == 0) first = tick;
                if (waves == 6) h.assertTrue(tick - first == 48, "Burst should span 2.4 seconds at " + vent);
                if (waves == 7) h.assertTrue(tick - first == 112, "Wrong interval between bursts at " + vent);
                waves++;
            }
            h.assertTrue(waves == 14, "Only " + waves + " ranks at " + vent + " toward " + crossing);
        }

        void crosswind(BlockPos vent, BlockPos from, BlockPos anchor, int warmup) {
            Vec3 direction = Vec3.atCenterOf(anchor).subtract(Vec3.atCenterOf(from)).multiply(1, 0, 1).normalize();
            Vec3 offset = Vec3.atCenterOf(from).subtract(Vec3.atCenterOf(vent)).multiply(1, 0, 1);
            Vec3 across = offset.subtract(direction.scale(offset.dot(direction))).normalize();
            if (vent.getY() > anchor.getY()) across = new Vec3(0, -1, 0);
            var rider = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "wind_rider"));
            rider.setPos(Vec3.atBottomCenterOf(from));
            var hook = new ToolProjectile(ZSSRegistries.HOOKSHOT.get(), level, rider, Mode.HOOKSHOT)
                    .configureHook(12, false, false);
            Vec3 aim = Vec3.atCenterOf(anchor).subtract(hook.position());
            hook.shoot(aim.x, aim.y, aim.z, 1.6F, 0);
            level.addFreshEntity(rider);
            level.addFreshEntity(hook);
            try {
                for (int i = 0; i < 10 && !hook.isAnchored(); i++) hook.tick();
                for (int i = 0; i < warmup; i++) tickVent(vent);
                for (int i = 0; i < 8 && hook.isAnchored(); i++) {
                    hook.tick();
                    rider.move(MoverType.SELF, rider.getDeltaMovement());
                    h.assertTrue(hook.isAnchored() && rider.isNoGravity(), "Expected a mid-flight pull over the gap");
                    tickVent(vent);
                }
                h.assertTrue(hook.isReturning() && !rider.isNoGravity() && rider.getDeltaMovement().dot(across) > 1,
                        "Crosswind must release the rider and send them sideways");
            } finally {
                hook.discard();
                rider.discard();
            }
        }

        void suspendedTrap(BlockPos vent) {
            var controller = (PuzzleControllerBlockEntity) level.getBlockEntity(vent);
            var saved = controller.saveWithoutMetadata();
            var action = saved.getList("Actions", Tag.TAG_COMPOUND).getCompound(0);
            h.assertTrue(controller.isActive() && action.getString("s").equals("RANDOM"),
                    "Opening the vault must arm a random barrage");
            // Replay each possible roll through the saved controller, independent of random luck.
            action.putString("s", "ARROWS");
            controller.load(saved);
            barrage(vent, r.at(26, 28, 35), Arrow.class);
            action.putString("s", "FIRE");
            controller.load(saved);
            barrage(vent, r.at(26, 28, 35), SmallFireball.class);
            action.putString("s", "WIND");
            controller.load(saved);
            crosswind(vent, r.at(26, 27, 39), r.at(26, 28, 28), 16);
            action.putString("s", "RANDOM");
            controller.load(saved);
            // Exercise the actual roll too. Repeats are legal, mixing attacks within a cycle is not.
            var probe = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "vault_probe"));
            probe.setPos(Vec3.atBottomCenterOf(r.at(26, 27, 35)));
            level.addFreshEntity(probe);
            try {
                var outlets = new AABB(vent).inflate(1.5);
                for (int cycle = 0; cycle < 4; cycle++) {
                    int arrows = 0, fire = 0, wind = 0;
                    for (int tick = 0; tick < 112; tick++) {
                        probe.setDeltaMovement(Vec3.ZERO);
                        tickVent(vent);
                        if (probe.getDeltaMovement().y < -1) wind++;
                        for (var shot : level.getEntitiesOfClass(Projectile.class, outlets)) {
                            if (shot instanceof Arrow) arrows++;
                            if (shot instanceof SmallFireball) fire++;
                            shot.discard();
                        }
                    }
                    h.assertTrue(arrows == 21 && fire == 0 && wind == 0
                                    || arrows == 0 && fire == 21 && wind == 0
                                    || arrows == 0 && fire == 0 && wind == 48,
                            "Mixed or incomplete vault cycle: " + arrows + " arrows, " + fire + " fireballs, " + wind + " gust ticks");
                }
            } finally {
                probe.discard();
            }
        }

        void crown() {
            relay(46, 26, 12);
            barrage(r.at(50, 28, 22), r.at(46, 28, 22), Arrow.class);
            barrage(r.at(36, 28, 50), r.at(36, 28, 43), SmallFireball.class);
            barrage(r.at(20, 28, 50), r.at(20, 28, 42), Arrow.class);
            barrage(r.at(18, 28, 2), r.at(18, 28, 18), SmallFireball.class);
            crosswind(r.at(50, 28, 35), r.at(46, 27, 31), r.at(46, 28, 41), 35);
            h.assertTrue(level.isEmptyBlock(r.at(38, 26, 13)), "Unexpected return island");
            fly(46, 27, 19, 46, 28, 28, 27);
            fly(46, 27, 31, 46, 28, 41, 27);
            breakPeg(46, 28, 41);
            r.walk(39, 27, 43);
            r.blocked(28, 28, 43);
            r.walk(42, 27, 39);
            r.whip(34, 28, 39);
            relay(42, 26, 40);
            fly(39, 27, 43, 28, 28, 43, 27);
            r.walk(26, 27, 39);
            r.blocked(26, 28, 28);
            fly(23, 27, 42, 12, 28, 42, 27);
            r.walk(14, 27, 37);
            r.blocked(14, 28, 26);
            r.walk(12, 27, 39);
            r.whip(12, 28, 31);
            relay(30, 26, 35);
            // Enter the opposite wind lane more than two seconds into the same gust.
            crosswind(r.at(2, 28, 34), r.at(14, 27, 37), r.at(14, 28, 26), 135);
            if (breakPegs) {
                fly(14, 27, 37, 14, 28, 26, 27);
                fly(15, 27, 21, 22, 28, 14, 27);
                fly(20, 27, 16, 14, 28, 26, 27);
                fly(10, 27, 31, 12, 28, 42, 27);
            }
            fly(17, 27, 43, 28, 28, 43, 27);
            r.walk(30, 27, 42);
            r.collect(30, 27, 34);
            fly(23, 27, 42, 12, 28, 42, 27);
            fly(14, 27, 37, 14, 28, 26, 27);
            if (breakPegs) {
                fly(10, 27, 21, 10, 30, 12, 29);
                r.walk(8, 29, 12);
                h.assertTrue(level.getBlockState(r.at(6, 29, 12)).is(Blocks.CHEST), "Missing optional cache");
                fly(14, 29, 14, 22, 28, 14, 27);
            } else {
                fly(15, 27, 21, 22, 28, 14, 27);
            }
            r.walk(23, 27, 13);
            unlock(24, 27, 13);
            relay(26, 26, 25);
            r.walk(26, 27, 13);
            gate(26, 28, 30, false);
            BlockPos vent = r.at(26, 32, 35);
            relay(26, 32, 35);
            h.assertTrue(!((PuzzleControllerBlockEntity) level.getBlockEntity(vent)).isActive(),
                    "Suspended trap armed before the gate opened");
            r.shoot(26, 28, 23);
            gate(28, 27, 13, true);
            gate(26, 28, 30, true);
            relay(26, 32, 35);
            suspendedTrap(vent);
            h.assertTrue(level.getBlockState(r.at(26, 28, 28)).is(ZSSRegistries.HOOK_TARGET_ALL.get()),
                    "The final shot must deploy the vault target immediately");
            fly(35, 27, 13, 46, 28, 13, 27);
            fly(46, 27, 19, 46, 28, 28, 27);
            fly(46, 27, 31, 46, 28, 41, 27);
            fly(39, 27, 43, 28, 28, 43, 27);
            fly(26, 27, 39, 26, 28, 28, 27);
            r.walk(28, 27, 25);
            h.assertTrue(level.getBlockState(r.at(28, 27, 24)).is(Blocks.CHEST), "Missing main prize");
            r.walk(24, 27, 26);
            h.assertTrue(level.getBlockEntity(r.at(24, 27, 27)) instanceof ReturnCircleBlock.Destination circle
                    && r.at(26, 3, 1).equals(circle.entrance()), "Unbound return circle");
        }

        void run() {
            // The far edge of the mirrored temple can be outside the template's ticking chunks.
            // A fake player carries no chunk tickets. Keep the four item displays in range.
            var displays = List.of(r.at(26, 10, 7), r.at(8, 15, 42), r.at(29, 15, 14), r.at(30, 27, 34));
            var chunks = ChunkPos.rangeClosed(new ChunkPos(r.at(0, 0, 0)), new ChunkPos(r.at(52, 0, 52))).toList();
            var forced = chunks.stream().filter(c -> level.setChunkForced(c.x, c.z, true)).toList();
            h.startSequence().thenWaitUntil(() -> {
                for (ChunkPos chunk : chunks)
                    h.assertTrue(level.areEntitiesLoaded(chunk.toLong()), "Loading key displays in " + chunk);
            }).thenExecute(() -> {
                try {
                    // A failed run can leave an immortal display key in the reusable test world.
                    for (BlockPos pos : displays)
                        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos), PuzzleControllerBlockEntity::isWhipKey)
                                .forEach(ItemEntity::discard);
                    solve();
                } finally {
                    forced.forEach(c -> level.setChunkForced(c.x, c.z, false));
                }
            });
        }

        void solve() {
            r.start(26, 3, 1);
            lake();
            spire();
            crown();
            h.succeed();
        }
    }
}
