package zeldaswordskills_remastered.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Standalone numerical checks of the production flight functions; no game bootstrap required. */
public final class NaviFlightCheck {
    public static void main(String[] args) {
        motionSamples();
        hoverContinuity();
        stationaryHover();
        sphereOrbit();
        randomWander();
        followAndStop();
        obstacleAvoidance();
        facingPlane();
        lockVoices();
        dialogueResources();
        dialogueSchedulerAndChatSelection();
        System.out.println("Fairy flight, Navi obstacle avoidance and dialogue checks passed.");
    }

    private static void obstacleAvoidance() {
        AABB body = AABB.ofSize(Vec3.ZERO, 0.25D, 0.25D, 0.25D);
        Vec3 forward = new Vec3(0.06D, 0, 0);
        near(NaviObstacleAvoidance.steer(body, forward, List.of(), move -> true), forward, 0,
                "Open space must preserve the existing orbit velocity");

        AABB wall = new AABB(0.8D, -1, -1, 1.2D, 1, 1);
        Vec3 detour = NaviObstacleAvoidance.steer(body, forward, List.of(wall), move -> true);
        check(detour.x < forward.x && (Math.abs(detour.y) > 0 || Math.abs(detour.z) > 0),
                "Navi must turn before hitting a wall");
        Vec3 position = Vec3.ZERO;
        Vec3 velocity = Vec3.ZERO;
        Vec3 destination = new Vec3(2.5D, 0, 0);
        for (int tick = 0; tick < 400; tick++) {
            AABB bounds = body.move(position);
            Vec3 requested = NaviFlight.steer(velocity, destination.subtract(position), Vec3.ZERO, 0.1D);
            velocity = NaviObstacleAvoidance.steer(bounds, requested, List.of(wall), move -> true);
            check(!wall.inflate(0.125D).clip(position, position.add(velocity)).isPresent(),
                    "The entire movement must clear the wall, not only its endpoint");
            position = position.add(velocity);
            check(!body.move(position).intersects(wall), "Detour must not enter the solid block");
        }
        check(position.distanceTo(destination) < 0.15D, "Navi must pass the obstacle and return to the intended path");

        AABB floor = new AABB(-4, -1, -4, 4, -0.3D, 4);
        AABB side = new AABB(0.3D, -1, -4, 1, 4, 4);
        Vec3 escape = NaviObstacleAvoidance.steer(body, new Vec3(0.04D, -0.04D, 0),
                List.of(floor, side), move -> true);
        check(escape.x <= 0 && escape.y >= 0 && escape.lengthSqr() > 0,
                "A floor-wall corner must steer away from both surfaces");
        near(NaviObstacleAvoidance.limitHover(body, new Vec3(0, -0.01D, 0), List.of(floor)), Vec3.ZERO, 0,
                "Crouching hover must stop approaching nearby blocks without wandering off");
        near(NaviObstacleAvoidance.limitHover(body, new Vec3(0, 0.01D, 0), List.of(floor)),
                new Vec3(0, 0.01D, 0), 1.0E-12D, "Crouching hover can drift away from a nearby block");
        AABB marginWall = new AABB(-1, -1, -1, -0.475D, 1, 1);
        near(NaviObstacleAvoidance.limitHover(body, new Vec3(-0.01D, 0, 0), List.of(marginWall)), Vec3.ZERO, 0,
                "The upper face of the clearance boundary must not bypass obstacle detection");

        AABB slab = new AABB(0.8D, -1, -1, 1.2D, -0.5D, 1);
        near(NaviObstacleAvoidance.steer(body, forward, List.of(slab), move -> true), forward, 0,
                "A clear path over a slab must not be treated as a full cube");
        Vec3 fast = NaviObstacleAvoidance.steer(body, new Vec3(3, 0, 0), List.of(wall), move -> true);
        check(!body.move(fast).intersects(wall) && !wall.inflate(0.125D).clip(Vec3.ZERO, fast).isPresent(),
                "Fast pursuit must not tunnel through a block");
        Vec3 confined = NaviObstacleAvoidance.steer(body, forward, List.of(wall), move -> false);
        near(confined, Vec3.ZERO, 0, "Navi must stop when every detour violates the follow boundary");
        List<AABB> enclosure = List.of(new AABB(-1, -1, -1, -0.3D, 1, 1),
                new AABB(0.3D, -1, -1, 1, 1, 1), new AABB(-1, -1, -1, 1, -0.3D, 1),
                new AABB(-1, 0.3D, -1, 1, 1, 1), new AABB(-1, -1, -1, 1, 1, -0.3D),
                new AABB(-1, -1, 0.3D, 1, 1, 1));
        near(NaviObstacleAvoidance.steer(body, forward, enclosure, move -> true), Vec3.ZERO, 0,
                "An enclosed Navi must stop without entering any block");
    }

    private static void motionSamples() {
        NaviFlight.Motion motion = new NaviFlight.Motion();
        near(motion.sample(Vec3.ZERO, 10), Vec3.ZERO, 0, "First sample");
        near(motion.sample(new Vec3(0.28D, 0.42D, 0), 11), new Vec3(0.28D, 0.42D, 0), 1.0E-12D, "Three-dimensional velocity");
        near(motion.sample(new Vec3(1.28D, 0.42D, 0), 13), new Vec3(0.5D, 0, 0), 1.0E-12D, "Elapsed ticks");
        near(motion.sample(new Vec3(100, 50, 0), 14), Vec3.ZERO, 0, "Teleport reset");
        near(motion.sample(new Vec3(100, 50, 0), 15), Vec3.ZERO, 0, "Stationary sample");
        motion.reset();
        near(motion.sample(new Vec3(-100, 5, 0), 16), Vec3.ZERO, 0, "Dimension reset");
    }

    private static void hoverContinuity() {
        for (int seed = 0; seed < 32; seed++) {
            Vec3 phase = new Vec3(seed * 0.73D, seed * 1.13D, seed * 1.89D);
            Vec3 previous = NaviFlight.hover(0, phase);
            Vec3 oldVelocity = Vec3.ZERO;
            for (int tick = 1; tick <= 4000; tick++) {
                Vec3 position = NaviFlight.hover(tick, phase);
                Vec3 velocity = position.subtract(previous);
                check(velocity.length() < 0.05D, "Idle drift must remain slow");
                if (tick > 1) check(velocity.subtract(oldVelocity).length() < 0.003D, "No random velocity discontinuity");
                check(position.length() < 1.0D, "Floating motion stays close to the wander offset");
                oldVelocity = velocity;
                previous = position;
            }
        }
    }

    private static void randomWander() {
        for (double radius : new double[]{4.0D, 6.0D}) {
            for (int seed = 0; seed < 32; seed++) {
                var random = RandomSource.create(seed);
                var wander = new NaviFlight.Wander();
                Vec3 phase = new Vec3(seed * 0.73D, seed * 1.13D, seed * 1.89D);
                Vec3 previous = wander.tick(random, 0, phase, radius);
                Vec3 previousVelocity = Vec3.ZERO;
                int quadrants = 0;
                for (int tick = 1; tick <= 12000; tick++) {
                    Vec3 offset = wander.tick(random, tick, phase, radius);
                    Vec3 velocity = offset.subtract(previous);
                    check(velocity.length() < 0.075D, "Random wandering must remain slow");
                    if (tick > 1) check(velocity.subtract(previousVelocity).length() < 0.008D,
                            "Changing random destinations must not snap velocity");
                    Vec3 fromOrigin = radius == 4.0D ? offset.add(0, 1.62D, 0) : offset;
                    check(fromOrigin.length() < radius + 2.0D, "Wandering must stay inside the tether");
                    if (Math.abs(offset.x) > 0.5D && Math.abs(offset.z) > 0.5D)
                        quadrants |= 1 << ((offset.x > 0 ? 1 : 0) + (offset.z > 0 ? 2 : 0));
                    previous = offset;
                    previousVelocity = velocity;
                }
                check(quadrants == 15, "Random wandering must visit every horizontal quadrant");
            }
        }
    }

    private static void stationaryHover() {
        Vec3 position = new Vec3(7, 3, -4);
        for (int seed = 0; seed < 32; seed++) {
            Vec3 phase = new Vec3(seed * 0.73D, seed * 1.13D, seed * 1.89D);
            Vec3 anchor = position.subtract(NaviFlight.smallHover(0, phase));
            Vec3 previous = position;
            for (int tick = 1; tick <= 4000; tick++) {
                Vec3 target = anchor.add(NaviFlight.smallHover(tick, phase));
                check(target.distanceTo(position) < 0.35D, "Crouching hover must stay near its original position");
                check(target.distanceTo(previous) < 0.01D, "Crouching hover must remain smooth");
                previous = target;
            }
        }
    }

    private static void followAndStop() {
        for (Vec3 ownerVelocity : new Vec3[]{new Vec3(0.2159D, 0, 0), new Vec3(0.2807D, 0, 0),
                new Vec3(1.2D, 0, 0.4D), new Vec3(0.8D, 0.6D, 0), new Vec3(0, -1.2D, 0), new Vec3(2.1D, 0.3D, 0)}) {
            Vec3 position = new Vec3(-5, 1, 0);
            Vec3 velocity = Vec3.ZERO;
            Vec3 owner = Vec3.ZERO;
            Vec3 previousTarget = null;
            var orbitRandom = RandomSource.create(42);
            var speedRandom = RandomSource.create(43);
            var orbit = new NaviFlight.SphereOrbit();
            double activity = 0;
            double orbitAngularSpeed = 0;
            int orbitSpeedTicks = 0;
            for (int tick = 0; tick < 900; tick++) {
                Vec3 step = tick < 600 ? ownerVelocity : Vec3.ZERO;
                owner = owner.add(step);
                activity += (Math.min(1, step.length() / 0.28D) - activity) * 0.12D;
                Vec3 center = owner.add(0, 1.95D, 0);
                if (!orbit.isInitialized()) orbit.reset(orbitRandom, position.subtract(center));
                if (--orbitSpeedTicks <= 0) {
                    orbitSpeedTicks = 60 + speedRandom.nextInt(141);
                    orbitAngularSpeed = ((1.0D + speedRandom.nextDouble() * 0.25D) / 20.0D) / 1.5D;
                }
                double angularStep = orbitAngularSpeed + activity * 0.0275D;
                Vec3 target = center.add(orbit.tick(orbitRandom, angularStep, 1.5D));
                check(target.y - owner.y > 0.4D, "Player sphere must remain clear of the floor");
                double anchorSpeed = previousTarget == null ? 0 : target.distanceTo(previousTarget);
                double maxSpeed = Math.min(1.5D, Math.max(0.3D, Math.max(step.length(), anchorSpeed) * 0.6D + 0.2D));
                Vec3 feed = previousTarget == null ? Vec3.ZERO : NaviFlight.limit(target.subtract(previousTarget), maxSpeed);
                Vec3 next = NaviFlight.steer(velocity, target.subtract(position), feed, maxSpeed);
                check(Double.isFinite(next.length()), "Finite steering");
                check(next.subtract(velocity).length() <= 0.12D + feed.length() * 0.3D + 1.0E-8D, "Acceleration bound");
                velocity = owner.add(NaviFlight.limit(position.add(next).subtract(owner), 3.5D)).subtract(position);
                position = position.add(velocity);
                check(position.distanceTo(owner) <= 3.500001D, "Following and stopping must respect the sphere tether");
                if (tick > 200 && tick < 600 && ownerVelocity.length() <= 0.4D) {
                    check(position.distanceTo(target) < 3.0D, "Real-time movement must not accumulate a following gap");
                }
                if (tick > 720) check(velocity.length() < 0.08D, "Stopping must return to slow hover");
                if (tick > 720) check(maxSpeed <= 0.300001D, "Idle orbit speed must be half the locked minimum");
                if (tick > 820) {
                    double blocksPerSecond = orbitAngularSpeed * 1.5D * 20.0D;
                    check(blocksPerSecond >= 1.0D && blocksPerSecond <= 1.25D,
                            "Stationary orbit speed must remain within its configured range");
                }
                previousTarget = target;
            }
        }
    }

    private static void facingPlane() {
        Vec3 right = null;
        Vec3 phase = new Vec3(1, 2, 3);
        for (int tick = 0; tick <= 2000; tick++) {
            double angle = tick * Math.PI * 2 / 2000;
            Vec3 eye = new Vec3(Math.sin(angle) * 8, Math.cos(angle) * 8, 0.0001D);
            Vec3 normal = NaviFlight.facingNormal(eye, Vec3.ZERO);
            Vec3 next = NaviFlight.planeRight(normal, right);
            check(Math.abs(next.dot(normal)) < 1.0E-8D && Math.abs(next.length() - 1) < 1.0E-8D, "Orthonormal plane");
            if (right != null) check(right.dot(next) > 0.99D, "No pole flip when crossing above/below the enemy");
            for (double size : new double[]{0.25D, 0.6D, 2, 4}) {
                Vec3 orbit = NaviFlight.orbit(tick * 0.075D, phase, size, size * 2, normal, next);
                check(Double.isFinite(orbit.length()) && Math.abs(orbit.dot(normal)) < 1.0E-8D,
                        "All enemy sizes orbit on the player-facing plane");
            }
            right = next;
        }
        Vec3 normal = NaviFlight.facingNormal(Vec3.ZERO, Vec3.ZERO);
        check(Double.isFinite(NaviFlight.planeRight(normal, normal).length()), "Degenerate coincident view");
    }

    private static void lockVoices() {
        NaviFlight.LockVoice voice = new NaviFlight.LockVoice();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        check(!voice.update(null), "No voice without target");
        check(voice.update(a), "First lock speaks");
        for (int tick = 0; tick < 100; tick++) check(!voice.update(a), "Maintaining a lock must stay quiet");
        check(voice.update(b), "Manual or kill transfer speaks");
        check(!voice.update(null), "Clearing is quiet");
        check(voice.update(b), "Reacquiring speaks");
    }

    private static void sphereOrbit() {
        for (int seed = 0; seed < 32; seed++) {
            var random = RandomSource.create(seed);
            var orbit = new NaviFlight.SphereOrbit();
            orbit.reset(random, new Vec3(1, 0, 0));
            Vec3 previous = new Vec3(1.5D, 0, 0);
            Vec3 firstNormal = null;
            boolean changedPlane = false;
            for (int tick = 0; tick < 1000; tick++) {
                Vec3 point = orbit.tick(random, 0.0375D, 1.5D);
                check(Math.abs(point.length() - 1.5D) < 1.0E-9D, "Great-circle path must remain on the sphere");
                check(point.distanceTo(previous) < 0.06D, "Changing the great-circle plane must not jump");
                if (tick == 1) firstNormal = previous.cross(point).normalize();
                if (firstNormal != null && Math.abs(point.dot(firstNormal)) > 0.1D) changedPlane = true;
                previous = point;
            }
            check(changedPlane, "Sphere orbit must choose new great-circle planes");
        }
    }

    private static void dialogueResources() {
        var zh = NaviDialogueService.catalog(true);
        var en = NaviDialogueService.catalog(false);
        check(zh.achievementIds().equals(en.achievementIds()),
                "Chinese and English Navi achievement catalogs must cover the exact same advancements");
        long mcCount = zh.achievementIds().stream().filter(id -> "minecraft".equals(id.getNamespace())).count();
        long zssCount = zh.achievementIds().stream().filter(id -> "zeldaswordskills_remastered".equals(id.getNamespace())).count();
        check(mcCount == 110, "Expected all 110 vanilla MC 1.20.1 advancements, found " + mcCount);
        check(zssCount == 74, "Expected all 74 ZSSRe advancements, found " + zssCount);

        var craftId = ResourceLocation.fromNamespaceAndPath("minecraft", "story/root");
        check("可以制作更多东西了呢！".equals(zh.achievementLine(craftId)),
                "Crafting table achievement line must match specification");

        Set<String> allZh = new HashSet<>();
        Set<String> allEn = new HashSet<>();
        for (ResourceLocation id : zh.achievementIds()) {
            String zhLine = zh.achievementLine(id);
            String enLine = en.achievementLine(id);
            checkChineseLine("adv:" + id, zhLine);
            check(enLine != null && !enLine.isBlank(), "Blank English achievement line for " + id);
            check(allZh.add(zhLine), "Duplicate Chinese dialogue line: " + zhLine);
            check(allEn.add(enLine), "Duplicate English dialogue line: " + enLine);
        }

        check(zh.totalChatLines() == 200 && en.totalChatLines() == 200,
                "Expected 200 independent idle chat lines per language, found zh="
                        + zh.totalChatLines() + ", en=" + en.totalChatLines());
        for (var category : NaviDialogueService.ChatCategory.values()) {
            List<String> zhChat = zh.chatLines(category);
            List<String> enChat = en.chatLines(category);
            check(!zhChat.isEmpty() && zhChat.size() == enChat.size(),
                    "Mismatched idle chat pool size for " + category);
            for (int i = 0; i < zhChat.size(); i++) {
                String zhLine = zhChat.get(i);
                String enLine = enChat.get(i);
                checkChineseLine(category + "#" + i, zhLine);
                check(!zhLine.contains("成就"), "Idle chat must not explicitly point at achievements: " + zhLine);
                check(enLine != null && !enLine.isBlank() && !enLine.toLowerCase().contains("advancement"),
                        "Invalid English idle chat line: " + enLine);
                check(allZh.add(zhLine), "Duplicate Chinese dialogue line: " + zhLine);
                check(allEn.add(enLine), "Duplicate English dialogue line: " + enLine);
            }
        }
        check(zh.chatLines(NaviDialogueService.ChatCategory.DAILY).contains("外出时，身上一定要常备一个工作台！"),
                "Daily idle chat pool must include the crafting-table travel tip");

        // Cross-check every non-recipe ZSSRe generated advancement file when running from the repo root.
        Path zssAdvDir = Path.of("src/generated/resources/data/zeldaswordskills_remastered/advancements");
        if (Files.isDirectory(zssAdvDir)) {
            Set<ResourceLocation> diskZss = new HashSet<>();
            try (var stream = Files.walk(zssAdvDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(".json"))
                        .filter(p -> !zssAdvDir.relativize(p).startsWith("recipes"))
                        .forEach(p -> {
                            String rel = zssAdvDir.relativize(p).toString().replace('\\', '/');
                            diskZss.add(ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered",
                                    rel.substring(0, rel.length() - 5)));
                        });
            } catch (IOException exception) {
                throw new AssertionError("Failed to scan ZSSRe advancements directory", exception);
            }
            for (ResourceLocation expected : diskZss) {
                check(zh.containsAchievement(expected), "Missing Navi dialogue coverage for ZSSRe advancement: " + expected);
            }
        }
    }

    private static void checkChineseLine(String label, String text) {
        check(text != null && !text.isBlank(), "Empty Chinese line: " + label);
        check(text.length() <= 20, "Chinese line exceeds 20 chars (" + text.length() + ") at " + label + ": " + text);
        String body = text.endsWith("……") ? text.substring(0, text.length() - 2) : text.substring(0, text.length() - 1);
        check(body.indexOf('。') < 0 && body.indexOf('！') < 0 && body.indexOf('？') < 0
                && body.indexOf('!') < 0 && body.indexOf('?') < 0 && body.indexOf('…') < 0,
                "Chinese line must be a single sentence at " + label + ": " + text);
    }

    private static void dialogueSchedulerAndChatSelection() {
        ResourceLocation a = ResourceLocation.fromNamespaceAndPath("minecraft", "story/root");
        ResourceLocation b = ResourceLocation.fromNamespaceAndPath("minecraft", "story/mine_stone");
        ResourceLocation c = ResourceLocation.fromNamespaceAndPath("minecraft", "story/upgrade_tools");
        ResourceLocation d = ResourceLocation.fromNamespaceAndPath("minecraft", "story/smelt_iron");
        ResourceLocation nether = ResourceLocation.fromNamespaceAndPath("minecraft", "story/enter_the_nether");
        ResourceLocation dragon = ResourceLocation.fromNamespaceAndPath("minecraft", "end/kill_dragon");

        // 1. 5-second delay (~100 ticks)
        var scheduler = new NaviDialogueService.AchievementScheduler();
        scheduler.schedule(a, 100L);
        check(scheduler.pollReady(199L, true) == null, "Must wait full 5 seconds (100 ticks) before speaking");
        check(a.equals(scheduler.pollReady(200L, true)), "Must emit advancement line at 5-second mark");
        check(scheduler.pollReady(201L, true) == null, "Must not repeat after speaking");

        // 2. Coalescing multiple advancements in a short window -> last earned wins
        var burst = new NaviDialogueService.AchievementScheduler();
        burst.schedule(a, 1000L);
        burst.schedule(b, 1030L);
        burst.schedule(c, 1060L);
        check(burst.pollReady(1100L, true) == null, "Earlier advancement deadline must be pushed by later earn");
        check(burst.pollReady(1159L, true) == null, "Must still wait 5 seconds after last earned advancement");
        check(c.equals(burst.pollReady(1160L, true)), "Last earned advancement in a burst must win");

        // 3. Same-tick burst -> last earned wins
        var sameTick = new NaviDialogueService.AchievementScheduler();
        sameTick.schedule(a, 500L);
        sameTick.schedule(b, 500L);
        sameTick.schedule(c, 500L);
        check(c.equals(sameTick.pollReady(600L, true)), "Same-tick burst must emit the last advancement");

        // 4. Rate limit: at most 1 message per 20 seconds (400 ticks)
        var rate = new NaviDialogueService.AchievementScheduler();
        rate.schedule(a, 0L);
        check(a.equals(rate.pollReady(100L, true)), "First achievement speaks at tick 100");
        rate.schedule(b, 150L);
        rate.schedule(c, 300L);
        for (long t = 101L; t < 500L; t++) {
            check(rate.pollReady(t, true) == null, "Must stay quiet during 20-second cooldown (tick " + t + ")");
        }
        check(c.equals(rate.pollReady(500L, true)), "Should speak last earned advancement once 20-second window opens");

        // Stress test: earn a new advancement every 20 ticks over 3000 ticks -> never closer than 400 ticks apart
        var stress = new NaviDialogueService.AchievementScheduler();
        List<Long> spokenTicks = new ArrayList<>();
        ResourceLocation[] cycle = {a, b, c, d};
        for (long t = 0; t <= 3000; t++) {
            if (t % 20 == 0 && t <= 2500) stress.schedule(cycle[(int) ((t / 20) % cycle.length)], t);
            ResourceLocation emitted = stress.pollReady(t, true);
            if (emitted != null) spokenTicks.add(t);
        }
        check(spokenTicks.size() >= 2, "Stress test must emit multiple messages");
        for (int i = 1; i < spokenTicks.size(); i++) {
            long gap = spokenTicks.get(i) - spokenTicks.get(i - 1);
            check(gap >= NaviDialogueService.MESSAGE_COOLDOWN_TICKS,
                    "Two spoken messages were only " + gap + " ticks apart (< 400)");
        }

        // 5. Navi absent at fire time -> suppressed without consuming cooldown
        var absent = new NaviDialogueService.AchievementScheduler();
        absent.schedule(a, 100L);
        check(absent.pollReady(200L, false) == null, "Must not speak when Navi is not nearby");
        check(!absent.hasPending(), "Suppressed advancement must be cleared rather than lingering");
        absent.schedule(b, 210L);
        check(b.equals(absent.pollReady(310L, true)), "Suppressed message must not trigger a false 20-second cooldown");

        // 6. clearPending (e.g. Navi bottled before 5s elapses)
        var cleared = new NaviDialogueService.AchievementScheduler();
        cleared.schedule(a, 100L);
        cleared.clearPending();
        check(cleared.pollReady(200L, true) == null, "Cleared pending advancement must not speak");

        // 7. Decoupled right-click idle chat selection across progression stages
        var zh = NaviDialogueService.catalog(true);
        var random = RandomSource.create(99L);

        var earlyCats = NaviDialogueService.activeChatCategories(List.of());
        check(earlyCats.contains(NaviDialogueService.ChatCategory.DAILY)
                && earlyCats.contains(NaviDialogueService.ChatCategory.MC_TRIVIA)
                && earlyCats.contains(NaviDialogueService.ChatCategory.ZSS_KNOWLEDGE)
                && earlyCats.contains(NaviDialogueService.ChatCategory.PROGRESS_EARLY)
                && !earlyCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MASTER),
                "Fresh player must receive general pools plus early progress hints");

        var midCats = NaviDialogueService.activeChatCategories(List.of(d));
        check(midCats.contains(NaviDialogueService.ChatCategory.PROGRESS_EARLY)
                && midCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MID)
                && !midCats.contains(NaviDialogueService.ChatCategory.PROGRESS_LATE),
                "Iron/mid-stage player must unlock mid progress pool");

        var lateCats = NaviDialogueService.activeChatCategories(List.of(d, nether));
        check(!lateCats.contains(NaviDialogueService.ChatCategory.PROGRESS_EARLY)
                && lateCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MID)
                && lateCats.contains(NaviDialogueService.ChatCategory.PROGRESS_LATE)
                && !lateCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MASTER),
                "Nether/late-stage player must drop starter hints and unlock late progress pool");

        var masterCats = NaviDialogueService.activeChatCategories(List.of(d, nether, dragon));
        check(!masterCats.contains(NaviDialogueService.ChatCategory.PROGRESS_EARLY)
                && !masterCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MID)
                && masterCats.contains(NaviDialogueService.ChatCategory.PROGRESS_LATE)
                && masterCats.contains(NaviDialogueService.ChatCategory.PROGRESS_MASTER),
                "Endgame player must unlock master progress reflections");

        Set<String> achievementTexts = new HashSet<>();
        for (ResourceLocation id : zh.achievementIds()) achievementTexts.add(zh.achievementLine(id));

        String prev = null;
        for (int i = 0; i < 60; i++) {
            String picked = NaviDialogueService.selectChatLine(zh, List.of(), random, prev);
            check(!achievementTexts.contains(picked),
                    "Idle chat selection must remain decoupled from achievement-earned lines: " + picked);
            if (prev != null) check(!picked.equals(prev), "Repeated right-click chats must not immediately repeat");
            prev = picked;
        }
    }

    private static void near(Vec3 actual, Vec3 expected, double tolerance, String message) {
        check(actual.distanceTo(expected) <= tolerance, message);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
