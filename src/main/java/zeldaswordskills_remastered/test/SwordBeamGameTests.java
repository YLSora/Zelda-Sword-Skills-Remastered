package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.capability.ZSSPlayerData;
import zeldaswordskills_remastered.combat.AdvancedSwordSkills;
import zeldaswordskills_remastered.combat.BasicSwordSkill;
import zeldaswordskills_remastered.entity.projectile.SwordBeam;
import zeldaswordskills_remastered.network.SkillIntentMessage;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SwordBeamGameTests {
    private SwordBeamGameTests() { }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void releaseRequirementsAndLevelValues(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ZSSPlayerData data = data(player);
        float[] factors = {0.50F, 0.60F, 0.75F, 0.85F, 1.00F};
        float[] ranges = {9.0F, 12.0F, 15.0F, 18.0F, 24.0F};
        for (int level = 1; level <= 5; level++) {
            data.combat().reset();
            data.setSkillLevel(ZSSContentIds.SWORD_BEAM, level);
            fire(player, data);
            List<? extends SwordBeam> beams = beams(helper, player);
            helper.assertTrue(beams.size() == 1 && data.currentMagic() == 0.0F,
                    "Zero-magic release failed or produced multiple beams");
            CompoundTag tag = new CompoundTag();
            beams.get(0).addAdditionalSaveData(tag);
            float expected = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * factors[level - 1];
            helper.assertTrue(Math.abs(tag.getFloat("damage") - expected) < 0.001F
                            && tag.getFloat("maximum_range") == ranges[level - 1] && tag.getBoolean("piercing"),
                    "Beam damage, range or Master Sword piercing differs at level " + level);
            beams.get(0).discard();
        }
        data.combat().reset();
        player.setHealth(player.getMaxHealth());
        player.setOnGround(false);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.MASTER_SWORD.get()));
        fire(player, data);
        List<? extends SwordBeam> airborneBeams = beams(helper, player);
        helper.assertTrue(airborneBeams.size() == 1, "Airborne sneaking release failed to spawn a beam");
        airborneBeams.get(0).discard();

        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24.0D);
        for (int failure = 0; failure < 3; failure++) {
            data.combat().reset();
            player.setHealth(player.getMaxHealth());
            player.setOnGround(true);
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.MASTER_SWORD.get()));
            switch (failure) {
                case 0 -> player.setHealth(player.getMaxHealth() - 0.1F);
                case 1 -> player.setShiftKeyDown(false);
                case 2 -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                default -> throw new AssertionError();
            }
            fire(player, data);
            helper.assertTrue(beams(helper, player).isEmpty()
                            && !data.combat().swordBeamCoolingDown(helper.getLevel().getGameTime()),
                    "Failed release spawned a beam or started cooldown: " + failure);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void missAndHitKeepReleaseCooldown(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ZSSPlayerData data = data(player);
        fire(player, data);
        beams(helper, player).get(0).discard();
        fire(player, data);
        helper.assertTrue(beams(helper, player).isEmpty(), "A missed beam cleared the cooldown");
        helper.runAfterDelay(19, () -> {
            fire(player, data);
            helper.assertTrue(beams(helper, player).isEmpty(), "Cooldown ended before twenty ticks");
        });
        helper.runAfterDelay(20, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            fire(player, data);
            List<? extends SwordBeam> beams = beams(helper, player);
            helper.assertTrue(beams.size() == 1, "Cooldown did not permit release at tick twenty");
            IronGolem target = target(helper, player.position().add(3, 0, 0));
            strike(beams.get(0), target);
            helper.assertTrue(beams.get(0).isRemoved(), "Ordinary beam pierced an enemy");
            fire(player, data);
            helper.assertTrue(beams(helper, player).isEmpty(), "A hit cleared the release cooldown");
            long now = helper.getLevel().getGameTime();
            helper.assertTrue(data.combat().swordBeamCoolingDown(now + 19)
                            && !data.combat().swordBeamCoolingDown(now + 20), "Hit changed the cooldown deadline");
            data.combat().reset();
            helper.assertTrue(!data.combat().swordBeamCoolingDown(now), "Reset retained Sword Beam cooldown");
            target.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void piercingUpdatesLockedComboAndClipsRange(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ZSSPlayerData data = data(player);
        IronGolem first = target(helper, player.position().add(3, 0, 0));
        IronGolem second = target(helper, player.position().add(7, 0, 0));
        data.setSkillLevel(ZSSContentIds.SWORD_BASIC, 1);
        data.combat().setTarget(first.getId());
        long now = helper.getLevel().getGameTime();
        long oldDeadline = now + 5;
        long expectedDeadline = now + BasicSwordSkill.comboDuration(1);
        data.combat().recordHit(first.getId(), 2.0F, 3, oldDeadline);
        SwordBeam beam = new SwordBeam(helper.getLevel(), player, 10.0F, 13.0F, true);
        strike(beam, first);
        helper.assertTrue(!beam.isRemoved() && Math.abs(first.getHealth() - 90.0F) < 0.001F,
                "Piercing beam did not damage its first target");
        helper.assertTrue(data.combat().comboCount() == 2
                        && Math.abs(data.combat().comboDamage() - 12.0F) < 0.001F
                        && data.combat().comboDeadline() == expectedDeadline
                        && !data.combat().comboFinished(),
                "Sword Beam did not advance or refresh the locked target's combo");
        first.invulnerableTime = 0;
        strike(beam, first);
        helper.assertTrue(Math.abs(first.getHealth() - 90.0F) < 0.001F && data.combat().comboCount() == 2,
                "Beam hit the same target twice");
        strike(beam, second);
        helper.assertTrue(Math.abs(second.getHealth() - 92.0F) < 0.001F,
                "Master Sword piercing did not retain twenty-percent damage decay");
        helper.assertTrue(data.combat().comboCount() == 2
                        && Math.abs(data.combat().comboDamage() - 12.0F) < 0.001F
                        && data.combat().comboDeadline() == expectedDeadline,
                "Bystander hit modified the locked target's combo");
        beam.discard();
        first.discard();
        second.discard();

        // True Master Sword beam pierces without multi-target damage decay.
        IronGolem trueFirst = target(helper, player.position().add(3, 0, 4));
        IronGolem trueSecond = target(helper, player.position().add(7, 0, 4));
        data.combat().reset();
        data.setSkillLevel(ZSSContentIds.SWORD_BEAM, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.TRUE_MASTER_SWORD.get()));
        fire(player, data);
        List<? extends SwordBeam> trueBeams = beams(helper, player);
        helper.assertTrue(trueBeams.size() == 1, "True Master Sword failed to fire a beam");
        SwordBeam trueBeam = trueBeams.get(0);
        float fullDamage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        strike(trueBeam, trueFirst);
        strike(trueBeam, trueSecond);
        helper.assertTrue(!trueBeam.isRemoved()
                        && Math.abs((trueFirst.getMaxHealth() - trueFirst.getHealth()) - fullDamage) < 0.001F
                        && Math.abs((trueSecond.getMaxHealth() - trueSecond.getHealth()) - fullDamage) < 0.001F,
                "True Master Sword beam decayed across multiple targets");
        trueBeam.discard();
        trueFirst.discard();
        trueSecond.discard();

        SwordBeam ranged = new SwordBeam(helper.getLevel(), player, 10.0F, 9.0F, true);
        Vec3 start = player.position().add(0, 10, 0);
        ranged.setPos(start);
        ranged.setDeltaMovement(20.0D, 0.0D, 0.0D);
        ranged.tick();
        helper.assertTrue(ranged.isRemoved() && Math.abs(ranged.position().distanceTo(start) - 9.0D) < 0.001D,
                "Final collision sweep exceeded the beam range");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void straightFlightAndAlignedWideSweep(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ZSSPlayerData data = data(player);
        player.setYRot(-90.0F);
        player.setXRot(0.0F);
        fire(player, data);
        List<? extends SwordBeam> spawned = beams(helper, player);
        helper.assertTrue(spawned.size() == 1, "Expected one straight-flying beam");
        SwordBeam flying = spawned.get(0);
        Vec3 startPos = flying.position();
        Vec3 startVel = flying.getDeltaMovement();
        helper.assertTrue(flying.isNoGravity()
                        && Math.abs(startVel.y) < 1.0E-6D
                        && Math.abs(startVel.x - SwordBeam.FLIGHT_SPEED) < 1.0E-6D,
                "Spawned beam was not zero-gravity and aligned with player look");
        for (int i = 0; i < 5; i++) {
            flying.tick();
            helper.assertTrue(Math.abs(flying.getY() - startPos.y) < 1.0E-6D
                            && Math.abs(flying.getDeltaMovement().length() - SwordBeam.FLIGHT_SPEED) < 1.0E-6D,
                    "Beam dropped or lost speed on tick " + i);
        }
        helper.assertTrue(Math.abs(flying.position().distanceTo(startPos) - 5.0D * SwordBeam.FLIGHT_SPEED) < 1.0E-4D,
                "Beam traveled an unexpected distance over five ticks");
        flying.discard();

        Vec3 laneOrigin = player.position().add(0.0D, 4.0D, 0.0D);
        Creeper leftWing = creeper(helper, laneOrigin.add(2.0D, 0.0D, -0.85D));
        Creeper rightWing = creeper(helper, laneOrigin.add(2.0D, 0.0D, 0.85D));
        Creeper outside = creeper(helper, laneOrigin.add(2.0D, 0.0D, 1.25D));
        SwordBeam wide = new SwordBeam(helper.getLevel(), player, 10.0F, 13.0F, true);
        wide.setPos(laneOrigin.add(0.0D, 0.8D, 0.0D));
        wide.setDeltaMovement(3.0D, 0.0D, 0.0D);
        wide.tick();
        float leftDamage = leftWing.getMaxHealth() - leftWing.getHealth();
        float rightDamage = rightWing.getMaxHealth() - rightWing.getHealth();
        helper.assertTrue(leftDamage > 0.0F && rightDamage > 0.0F
                        && Math.abs((leftDamage + rightDamage) - 18.0F) < 0.01F,
                "Wide crescent sweep did not hit both side-by-side targets within blade width: left="
                        + leftDamage + ", right=" + rightDamage);
        helper.assertTrue(outside.getHealth() == outside.getMaxHealth(),
                "Wide crescent sweep hit a target outside the visual blade width");
        wide.discard();
        leftWing.discard();
        rightWing.discard();
        outside.discard();
        helper.succeed();
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "[Sword_Beam]")) {
            @Override
            public float getAttackStrengthScale(float partialTick) { return 1.0F; }
        };
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 20, 1))));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.MASTER_SWORD.get()));
        player.setHealth(player.getMaxHealth());
        player.setOnGround(true);
        player.setShiftKeyDown(true);
        data(player).setSkillLevel(ZSSContentIds.SWORD_BEAM, 1);
        data(player).setMagic(0.0F, 50.0F);
        return player;
    }

    private static ZSSPlayerData data(FakePlayer player) {
        return ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing player data"));
    }

    private static void fire(FakePlayer player, ZSSPlayerData data) {
        AdvancedSwordSkills.handleIntent(player, data, new SkillIntentMessage(
                ZSSContentIds.SWORD_BEAM, SkillIntentMessage.Action.ATTACK, Optional.empty()));
    }

    private static List<? extends SwordBeam> beams(GameTestHelper helper, FakePlayer player) {
        return helper.getLevel().getEntities(ZSSRegistries.SWORD_BEAM.get(), beam -> !beam.isRemoved() && beam.getOwner() == player);
    }

    private static IronGolem target(GameTestHelper helper, Vec3 position) {
        IronGolem target = EntityType.IRON_GOLEM.create(helper.getLevel());
        target.setPos(position);
        target.setNoAi(true);
        target.setNoGravity(true);
        helper.getLevel().addFreshEntity(target);
        return target;
    }

    private static Creeper creeper(GameTestHelper helper, Vec3 position) {
        Creeper creeper = EntityType.CREEPER.create(helper.getLevel());
        creeper.setPos(position);
        creeper.setNoAi(true);
        creeper.setNoGravity(true);
        helper.getLevel().addFreshEntity(creeper);
        return creeper;
    }

    private static void strike(SwordBeam beam, IronGolem target) {
        beam.setPos(target.position().add(-2, 1, 0));
        beam.setDeltaMovement(3.0D, 0.0D, 0.0D);
        beam.tick();
    }
}
