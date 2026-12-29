package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.capability.ZSSPlayerData;
import zeldaswordskills_remastered.combat.AdvancedSwordSkills;
import zeldaswordskills_remastered.entity.ChuCreature;
import zeldaswordskills_remastered.entity.LegacyCreature;
import zeldaswordskills_remastered.entity.ZSSDamageSources;
import zeldaswordskills_remastered.entity.projectile.HomingArrow;
import zeldaswordskills_remastered.entity.projectile.SwordBeam;
import zeldaswordskills_remastered.entity.projectile.ToolProjectile;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.event.ZSSItemEvents;
import zeldaswordskills_remastered.item.EquipmentItem;
import zeldaswordskills_remastered.network.SkillIntentMessage;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MaskMechanicsGameTests {
    private MaskMechanicsGameTests() { }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void hawkeyeMaskHomingAndNoNightVision(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_Hawkeye]");
        IronGolem target = EntityType.IRON_GOLEM.create(level);
        try {
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 20, 16)));
            player.setPos(origin);
            player.setYRot(-90.0F);
            player.setXRot(0.0F);
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("hawkeye_mask")));
            helper.assertTrue(EquipmentItem.isWearingMask(player, EquipmentItem.Gear.HAWKEYE_MASK),
                    "Hawkeye Mask was not recognized as equipped");

            player.tickCount = 4;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            helper.assertTrue(!player.hasEffect(MobEffects.NIGHT_VISION),
                    "Hawkeye Mask should no longer grant Night Vision");

            target.setPos(origin.add(20.0D, 0.0D, 0.0D));
            target.setNoAi(true);
            target.setNoGravity(true);
            level.addFreshEntity(target);

            helper.assertTrue(HomingArrow.acquireLookTarget(player, 64, 1.0D) == target,
                    "Hawkeye look targeting failed to acquire the golem 20 blocks ahead");

            ItemStack bow = new ItemStack(ZSSRegistries.getItem("hero_bow"));
            bow.getOrCreateTag().putInt("fairy_level", 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, bow);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 16));

            bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration() - 20);
            List<AbstractArrow> standardArrows = level.getEntitiesOfClass(AbstractArrow.class,
                    player.getBoundingBox().inflate(4.0D), arrow -> arrow.getOwner() == player && !arrow.isRemoved());
            helper.assertTrue(standardArrows.size() == 1,
                    "Expected one spawned standard arrow, found " + standardArrows.size());
            AbstractArrow arrow = standardArrows.get(0);
            try {
                helper.assertTrue(arrow instanceof HomingArrow homing && homing.zss$isHoming() && arrow.isNoGravity(),
                        "Standard arrow fired with Hawkeye Mask did not enable zero-gravity homing");

                // Shift target vertically and sideways after launch so a ballistic shot would miss.
                target.setPos(origin.add(20.0D, 3.5D, 2.0D));
                float healthBefore = target.getHealth();
                for (int i = 0; i < 30 && !arrow.isRemoved(); i++) {
                    arrow.tick();
                }
                helper.assertTrue(target.getHealth() < healthBefore,
                        "Homing arrow failed to curve into and damage the offset target");
            } finally {
                arrow.discard();
            }

            // Reset target on look axis and verify ZeldaArrow (fire_arrow) also gains homing.
            target.setPos(origin.add(20.0D, 0.0D, 0.0D));
            target.invulnerableTime = 0;
            target.setHealth(target.getMaxHealth());
            data(player).setMagic(100.0F, 100.0F);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZSSRegistries.getItem("fire_arrow"), 4));
            bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration() - 20);
            List<ZeldaArrow> fireArrows = level.getEntitiesOfClass(ZeldaArrow.class,
                    player.getBoundingBox().inflate(4.0D), a -> a.getOwner() == player && !a.isRemoved());
            helper.assertTrue(fireArrows.size() == 1,
                    "Expected one spawned fire arrow, found " + fireArrows.size());
            AbstractArrow fireArrow = fireArrows.get(0);
            try {
                helper.assertTrue(fireArrow instanceof HomingArrow homing && homing.zss$isHoming() && fireArrow.isNoGravity(),
                        "Fire arrow fired with Hawkeye Mask did not enable zero-gravity homing");
            } finally {
                fireArrow.discard();
            }

            // Without Hawkeye Mask, Hero Bow shots must not home.
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 4));
            bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration() - 20);
            List<AbstractArrow> unguidedArrows = level.getEntitiesOfClass(AbstractArrow.class,
                    player.getBoundingBox().inflate(4.0D), a -> a.getOwner() == player && !a.isRemoved());
            helper.assertTrue(unguidedArrows.size() == 1,
                    "Expected one spawned unguided arrow, found " + unguidedArrows.size());
            AbstractArrow unguided = unguidedArrows.get(0);
            try {
                helper.assertTrue(unguided instanceof HomingArrow homing && !homing.zss$isHoming() && !unguided.isNoGravity(),
                        "Arrow fired without Hawkeye Mask should not be homing");
            } finally {
                unguided.discard();
            }
        } finally {
            target.discard();
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void blastMaskRightClickExplodesWithoutSelfDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_BlastMask]");
        Zombie zombie = EntityType.ZOMBIE.create(level);
        boolean[] explosionSeen = {false};
        Consumer<ExplosionEvent.Detonate> includePlayer = event -> {
            if (event.getExplosion().getDirectSourceEntity() == player) {
                explosionSeen[0] = true;
                event.getAffectedEntities().add(player);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, ExplosionEvent.Detonate.class, includePlayer);
        try {
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(16, 20, 16)));
            player.setPos(origin);
            player.setHealth(20.0F);
            ItemStack blastMask = new ItemStack(ZSSRegistries.getItem("blast_mask"));
            player.setItemInHand(InteractionHand.MAIN_HAND, blastMask);
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);

            zombie.setPos(origin.add(2.0D, 0.0D, 0.0D));
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0D);
            zombie.setHealth(100.0F);
            level.addFreshEntity(zombie);

            InteractionResultHolder<ItemStack> first = blastMask.getItem().use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(explosionSeen[0] && first.getResult().consumesAction(),
                    "Blast Mask right-click did not trigger an explosion");
            helper.assertTrue(player.getHealth() == 20.0F,
                    "Blast Mask dealt self-damage: health=" + player.getHealth());
            helper.assertTrue(zombie.getHealth() < 100.0F,
                    "Blast Mask explosion did not damage nearby zombie");
            helper.assertTrue(player.getCooldowns().isOnCooldown(blastMask.getItem()),
                    "Blast Mask did not enter cooldown after detonation");
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                    "Blast Mask equipped onto head instead of detonating");

            float zombieHealthAfterFirst = zombie.getHealth();
            InteractionResultHolder<ItemStack> second = blastMask.getItem().use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(second.getResult() == InteractionResult.FAIL,
                    "Blast Mask right-click during cooldown did not fail: " + second.getResult());
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                    "Blast Mask equipped onto head while on cooldown");
            helper.assertTrue(zombie.getHealth() == zombieHealthAfterFirst,
                    "Blast Mask detonated again during cooldown");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(includePlayer);
            zombie.discard();
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void spookyMaskPreventsUnprovokedTargetingAndRemovesResistance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_Spooky]");
        Zombie zombie = EntityType.ZOMBIE.create(level);
        try {
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(16, 20, 16)));
            player.setPos(origin);
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("spooky_mask")));
            helper.assertTrue(EquipmentItem.isWearingMask(player, EquipmentItem.Gear.SPOOKY_MASK),
                    "Spooky Mask was not recognized as equipped");

            player.tickCount = 4;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            helper.assertTrue(!player.hasEffect(MobEffects.DAMAGE_RESISTANCE),
                    "Spooky Mask should no longer grant Resistance");

            zombie.setPos(origin.add(3.0D, 0.0D, 0.0D));
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            level.addFreshEntity(zombie);

            zombie.setTarget(player);
            helper.assertTrue(zombie.getTarget() == null,
                    "Unprovoked zombie targeted a player wearing Spooky Mask");

            zombie.setLastHurtByMob(player);
            zombie.setTarget(player);
            helper.assertTrue(zombie.getTarget() == player,
                    "Provoked zombie failed to retaliate against a player wearing Spooky Mask");
        } finally {
            zombie.discard();
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void fierceDeityMaskBuffsAndEnhancedSwordBeam(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer buffPlayer = testPlayer(level, "[ZSS_FierceBuff]");
        FakePlayer beamPlayer = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[ZSS_FierceBeam]")) {
            @Override
            public float getAttackStrengthScale(float partialTick) {
                return 0.1F;
            }
        };
        Creeper sideCreeper = EntityType.CREEPER.create(level);
        try {
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 20, 16)));
            buffPlayer.setPos(origin);
            buffPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("fierce_deity_mask")));
            helper.assertTrue(EquipmentItem.isWearingMask(buffPlayer, EquipmentItem.Gear.FIERCE_DEITY_MASK),
                    "Fierce Deity Mask was not recognized as equipped");

            float startHealth = Math.min(10.0F, buffPlayer.getMaxHealth() - 4.0F);
            buffPlayer.setHealth(startHealth);
            for (int tick = 1; tick <= 40; tick++) {
                buffPlayer.tickCount = tick;
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, buffPlayer));
                buffPlayer.stepEffects();
            }
            MobEffectInstance strength = buffPlayer.getEffect(MobEffects.DAMAGE_BOOST);
            MobEffectInstance regen = buffPlayer.getEffect(MobEffects.REGENERATION);
            helper.assertTrue(strength != null && strength.getAmplifier() == 2,
                    "Fierce Deity Mask did not grant Strength III");
            helper.assertTrue(regen != null && regen.getAmplifier() == 1,
                    "Fierce Deity Mask did not grant Regeneration II");
            helper.assertTrue(buffPlayer.getHealth() > startHealth,
                    "Fierce Deity Mask Regeneration II did not actually restore health over 40 ticks");

            beamPlayer.setPos(origin);
            beamPlayer.setYRot(-90.0F);
            beamPlayer.setXRot(0.0F);
            beamPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("fierce_deity_mask")));
            beamPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.MASTER_SWORD.get()));
            beamPlayer.setHealth(beamPlayer.getMaxHealth());
            beamPlayer.setOnGround(true);
            beamPlayer.setShiftKeyDown(true);

            ZSSPlayerData beamData = data(beamPlayer);
            beamData.combat().reset();
            beamData.setSkillLevel(ZSSContentIds.SWORD_BEAM, 1);
            beamData.setMagic(0.0F, 50.0F);

            SkillIntentMessage intent = new SkillIntentMessage(
                    ZSSContentIds.SWORD_BEAM, SkillIntentMessage.Action.ATTACK, Optional.empty());
            AdvancedSwordSkills.handleIntent(beamPlayer, beamData, intent);
            AdvancedSwordSkills.handleIntent(beamPlayer, beamData, intent);

            long now = level.getGameTime();
            List<? extends SwordBeam> beams = level.getEntities(ZSSRegistries.SWORD_BEAM.get(),
                    beam -> !beam.isRemoved() && beam.getOwner() == beamPlayer);
            try {
                helper.assertTrue(beams.size() == 2 && !beamData.combat().swordBeamCoolingDown(now),
                        "Fierce Deity Mask failed to allow rapid uncharged back-to-back Sword Beams: count=" + beams.size());

                float expectedNormalDamage = (float) beamPlayer.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.50F;
                float expectedDamage = expectedNormalDamage * 1.5F;
                float expectedRange = 9.0F * 1.5F;
                for (SwordBeam beam : beams) {
                    CompoundTag tag = new CompoundTag();
                    beam.addAdditionalSaveData(tag);
                    helper.assertTrue(Math.abs(beam.beamScale() - 1.5F) < 0.001F && beam.isFierceDeity(),
                            "Fierce Deity Sword Beam missing 1.5x scale or fierce deity flag");
                    helper.assertTrue(Math.abs(tag.getFloat("damage") - expectedDamage) < 0.001F
                                    && Math.abs(tag.getFloat("maximum_range") - expectedRange) < 0.001F
                                    && Math.abs(tag.getFloat("scale") - 1.5F) < 0.001F
                                    && tag.getBoolean("fierce_deity"),
                            "Fierce Deity Sword Beam NBT values differ: damage=" + tag.getFloat("damage")
                                    + ", range=" + tag.getFloat("maximum_range")
                                    + ", scale=" + tag.getFloat("scale"));
                }

                // Verify the 1.5x scaled beam hits a side-offset Creeper at z = 1.25 where a 1.0x beam misses.
                Vec3 laneOrigin = origin.add(0.0D, 4.0D, 0.0D);
                sideCreeper.setPos(laneOrigin.add(2.0D, 0.0D, 1.25D));
                sideCreeper.setNoAi(true);
                sideCreeper.setNoGravity(true);
                level.addFreshEntity(sideCreeper);

                SwordBeam wideBeam = beams.get(0);
                wideBeam.setPos(laneOrigin.add(0.0D, 0.8D, 0.0D));
                wideBeam.setDeltaMovement(3.0D, 0.0D, 0.0D);
                wideBeam.tick();
                helper.assertTrue(sideCreeper.getHealth() < sideCreeper.getMaxHealth(),
                        "1.5x Fierce Deity Sword Beam failed to hit side-offset creeper at z = 1.25");
            } finally {
                for (SwordBeam beam : beams) {
                    beam.discard();
                }
            }
        } finally {
            sideCreeper.discard();
            beamPlayer.discard();
            dispose(buffPlayer);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void dekuMaskSlowFallAndFallImmunity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_DekuMask]");
        try {
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(16, 20, 16))));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("deku_mask")));
            helper.assertTrue(EquipmentItem.isWearingMask(player, EquipmentItem.Gear.DEKU_MASK),
                    "Deku Mask was not recognized as equipped");
            player.setOnGround(false);
            player.tickCount = 4;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));

            MobEffectInstance jump = player.getEffect(MobEffects.JUMP);
            helper.assertTrue(jump != null && jump.getAmplifier() == 1,
                    "Deku Mask did not grant Jump Boost II");
            helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING),
                    "Deku Mask did not grant Slow Falling in mid-air");

            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.causeFallDamage(30.0F, 1.0F, level.damageSources().fall());
            helper.assertTrue(player.getHealth() == player.getMaxHealth(),
                    "Deku Mask did not negate 30-block fall damage: health=" + player.getHealth());

            // Confirm the survival test player genuinely takes fall damage once the mask is removed.
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.removeEffect(MobEffects.JUMP);
            player.removeEffect(MobEffects.SLOW_FALLING);
            player.invulnerableTime = 0;
            player.causeFallDamage(10.0F, 1.0F, level.damageSources().fall());
            helper.assertTrue(player.getHealth() < player.getMaxHealth(),
                    "Survival player did not take fall damage after removing Deku Mask");
        } finally {
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void bunnyHoodJumpBoostAndFallReduction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_BunnyHood]");
        BlockPos floor = helper.absolutePos(new BlockPos(16, 10, 16));
        try {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            double ordinaryHeight = jumpHeight(player, floor);

            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("bunny_hood")));
            helper.assertTrue(EquipmentItem.isWearingMask(player, EquipmentItem.Gear.BUNNY_HOOD),
                    "Bunny Hood was not recognized as equipped");
            double bunnyHeight = jumpHeight(player, floor);
            helper.assertTrue(bunnyHeight > ordinaryHeight + 1.5D,
                    "Bunny Hood did not significantly raise jump height: ordinary="
                            + ordinaryHeight + ", bunny=" + bunnyHeight);

            // 7.5-block fall reduced by 5.0 -> 2.5 <= 3.0 -> zero fall damage.
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.causeFallDamage(7.5F, 1.0F, level.damageSources().fall());
            helper.assertTrue(player.getHealth() == player.getMaxHealth(),
                    "Bunny Hood failed to absorb a 7.5-block fall: health=" + player.getHealth());

            // 12.0-block fall reduced by 5.0 -> 7.0 -> 4.0 damage instead of 9.0.
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.causeFallDamage(12.0F, 1.0F, level.damageSources().fall());
            float bunnyDamage = player.getMaxHealth() - player.getHealth();
            helper.assertTrue(Math.abs(bunnyDamage - 4.0F) < 0.01F,
                    "Bunny Hood 12-block fall dealt unexpected damage: " + bunnyDamage);

            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.causeFallDamage(12.0F, 1.0F, level.damageSources().fall());
            float ordinaryDamage = player.getMaxHealth() - player.getHealth();
            helper.assertTrue(Math.abs(ordinaryDamage - 9.0F) < 0.01F
                            && Math.abs((ordinaryDamage - bunnyDamage) - 5.0F) < 0.01F,
                    "Expected 5-block fall reduction: ordinary=" + ordinaryDamage + ", bunny=" + bunnyDamage);
        } finally {
            level.removeBlock(floor, false);
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void maskOfScentsLuckAndSoilMushroomDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_Scents]");
        BlockPos blockPos = helper.absolutePos(new BlockPos(16, 15, 16));
        AABB dropBox = new AABB(blockPos).inflate(2.5D);
        try {
            player.setPos(Vec3.atBottomCenterOf(blockPos.above()));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ZSSRegistries.getItem("mask_of_scents")));
            helper.assertTrue(EquipmentItem.isWearingMask(player, EquipmentItem.Gear.MASK_OF_SCENTS),
                    "Mask of Scents was not recognized as equipped");

            player.tickCount = 4;
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            MobEffectInstance luck = player.getEffect(MobEffects.LUCK);
            helper.assertTrue(luck != null && luck.getAmplifier() == 0,
                    "Mask of Scents did not grant Luck I");

            Block[] soilBlocks = {
                    Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MYCELIUM, Blocks.PODZOL,
                    Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.MOSS_BLOCK, Blocks.MUD,
                    Blocks.MUDDY_MANGROVE_ROOTS, Blocks.DIRT_PATH, Blocks.FARMLAND
            };
            for (Block block : soilBlocks) {
                helper.assertTrue(ZSSItemEvents.isScentSoilBlock(block.defaultBlockState()),
                        "Expected soil block to match Mask of Scents: " + block);
            }
            helper.assertTrue(!ZSSItemEvents.isScentSoilBlock(Blocks.STONE.defaultBlockState()),
                    "Stone must not qualify as a Mask of Scents soil block");

            RandomSource random = RandomSource.create(42L);
            BlockState mycelium = Blocks.MYCELIUM.defaultBlockState();
            int red = 0;
            int brown = 0;
            for (int i = 0; i < 3200; i++) {
                ItemStack drop = ZSSItemEvents.rollScentsMushroom(mycelium, random);
                if (drop.isEmpty()) continue;
                if (drop.is(Items.RED_MUSHROOM)) red++;
                else if (drop.is(Items.BROWN_MUSHROOM)) brown++;
                else helper.fail("Unexpected Mask of Scents drop: " + drop);
            }
            int total = red + brown;
            helper.assertTrue(total >= 60 && total <= 150 && brown > red && red > 0,
                    "Unexpected Mask of Scents mushroom distribution over 3200 rolls: brown=" + brown + ", red=" + red);
            helper.assertTrue(ZSSItemEvents.rollScentsMushroom(Blocks.STONE.defaultBlockState(), RandomSource.create(42L)).isEmpty(),
                    "Non-soil block rolled a mushroom drop");

            BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
            level.setBlockAndUpdate(blockPos, grass);
            clearItems(level, dropBox);

            // Survival + Mask of Scents should spawn at least one mushroom ItemEntity.
            player.setGameMode(GameType.SURVIVAL);
            boolean spawnedMushroom = false;
            for (int i = 0; i < 600; i++) {
                MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, blockPos, grass, player));
                List<ItemEntity> drops = mushroomDrops(level, dropBox);
                if (!drops.isEmpty()) {
                    spawnedMushroom = true;
                    break;
                }
            }
            helper.assertTrue(spawnedMushroom,
                    "Breaking grass blocks in survival with Mask of Scents never spawned a mushroom drop");
            clearItems(level, dropBox);

            // Creative mode with Mask of Scents must not drop bonus mushrooms.
            player.setGameMode(GameType.CREATIVE);
            for (int i = 0; i < 256; i++) {
                MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, blockPos, grass, player));
            }
            helper.assertTrue(mushroomDrops(level, dropBox).isEmpty(),
                    "Creative mode spawned Mask of Scents mushroom drops");

            // Survival mode without Mask of Scents must not drop bonus mushrooms.
            player.setGameMode(GameType.SURVIVAL);
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            for (int i = 0; i < 256; i++) {
                MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, blockPos, grass, player));
            }
            helper.assertTrue(mushroomDrops(level, dropBox).isEmpty(),
                    "Breaking grass blocks without Mask of Scents spawned bonus mushroom drops");
        } finally {
            clearItems(level, dropBox);
            level.removeBlock(blockPos, false);
            dispose(player);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void rubberBootsResistLightningAndShock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = testPlayer(level, "[ZSS_RubberBoots]");
        LegacyCreature chuYellow = ZSSRegistries.CHU_YELLOW.get().create(level);
        LegacyCreature chuBlue = ZSSRegistries.CHU_BLUE.get().create(level);
        LegacyCreature chuRed = ZSSRegistries.CHU.get().create(level);
        LegacyCreature keeseThunder = ZSSRegistries.KEESE_THUNDER.get().create(level);
        LegacyCreature wizzrobe = ZSSRegistries.WIZZROBE_LIGHTNING.get().create(level);
        try {
            Vec3 origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 20, 4)));
            player.setPos(origin);
            chuYellow.setPos(origin.add(2, 0, 0));
            chuBlue.setPos(origin.add(4, 0, 0));
            chuRed.setPos(origin.add(6, 0, 0));
            keeseThunder.setPos(origin.add(8, 0, 0));
            wizzrobe.setPos(origin.add(10, 0, 0));

            ItemStack rubberBoots = new ItemStack(ZSSRegistries.getItem("rubber_boots"));
            player.setItemSlot(EquipmentSlot.FEET, rubberBoots);
            helper.assertTrue(ZSSItemEvents.wearsRubberBoots(player), "Rubber Boots were not recognized");

            // 1. Vanilla lightning bolt damage is reduced by 50% (not negated).
            LivingHurtEvent boltHurt = new LivingHurtEvent(player, level.damageSources().lightningBolt(), 5.0F);
            MinecraftForge.EVENT_BUS.post(boltHurt);
            helper.assertTrue(Math.abs(boltHurt.getAmount() - 2.5F) < 1.0E-4F,
                    "Vanilla lightning bolt damage was not halved by Rubber Boots: " + boltHurt.getAmount());
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.hurt(level.damageSources().lightningBolt(), 5.0F);
            helper.assertTrue(player.getHealth() < player.getMaxHealth()
                            && Math.abs((player.getMaxHealth() - player.getHealth()) - 2.5F) < 0.5F,
                    "Rubber Boots should halve rather than negate vanilla lightning bolt damage: remaining=" + player.getHealth());

            // 2. Mod lightning / shock damage is reduced by 50% (matching original RESIST_SHOCK 50).
            LivingHurtEvent yellowHurt = new LivingHurtEvent(player, level.damageSources().mobAttack(chuYellow), 10.0F);
            MinecraftForge.EVENT_BUS.post(yellowHurt);
            helper.assertTrue(Math.abs(yellowHurt.getAmount() - 5.0F) < 1.0E-4F,
                    "Yellow Chu damage was not halved by Rubber Boots: " + yellowHurt.getAmount());

            // Charged Blue Chu shock recoil is also treated as lightning.
            helper.assertTrue(chuBlue instanceof ChuCreature blue && blue.isCharged(),
                    "Fresh Blue Chu at tick 0 should be charged");
            LivingHurtEvent blueShockHurt = new LivingHurtEvent(player, level.damageSources().mobAttack(chuBlue), 10.0F);
            MinecraftForge.EVENT_BUS.post(blueShockHurt);
            helper.assertTrue(Math.abs(blueShockHurt.getAmount() - 5.0F) < 1.0E-4F,
                    "Charged Blue Chu shock damage was not halved by Rubber Boots: " + blueShockHurt.getAmount());

            LivingHurtEvent keeseHurt = new LivingHurtEvent(player, level.damageSources().mobAttack(keeseThunder), 8.0F);
            MinecraftForge.EVENT_BUS.post(keeseHurt);
            helper.assertTrue(Math.abs(keeseHurt.getAmount() - 4.0F) < 1.0E-4F,
                    "Thunder Keese damage was not halved by Rubber Boots: " + keeseHurt.getAmount());

            ToolProjectile lightningSpell = new ToolProjectile(
                    ZSSRegistries.MAGIC_SPELL.get(), level, wizzrobe, ToolProjectile.Mode.LIGHTNING);
            LivingHurtEvent spellHurt = new LivingHurtEvent(player,
                    ZSSDamageSources.toolProjectile(level, ToolProjectile.Mode.LIGHTNING, lightningSpell, wizzrobe), 6.0F);
            MinecraftForge.EVENT_BUS.post(spellHurt);
            helper.assertTrue(Math.abs(spellHurt.getAmount() - 3.0F) < 1.0E-4F,
                    "Lightning Wizzrobe spell damage was not halved by Rubber Boots: " + spellHurt.getAmount());

            // Non-lightning damage (Red Chu) must remain untouched.
            LivingHurtEvent redHurt = new LivingHurtEvent(player, level.damageSources().mobAttack(chuRed), 10.0F);
            MinecraftForge.EVENT_BUS.post(redHurt);
            helper.assertTrue(Math.abs(redHurt.getAmount() - 10.0F) < 1.0E-4F,
                    "Non-lightning damage should not be reduced by Rubber Boots: " + redHurt.getAmount());

            // 3. Real mob shock attacks halve STUN duration while wearing Rubber Boots.
            player.removeEffect(ZSSRegistries.STUN.get());
            player.invulnerableTime = 0;
            chuYellow.doHurtTarget(player);
            MobEffectInstance yellowStun = player.getEffect(ZSSRegistries.STUN.get());
            helper.assertTrue(yellowStun != null && yellowStun.getDuration() == 17,
                    "Yellow Chu stun was not halved to 17 ticks: " + (yellowStun == null ? "none" : yellowStun.getDuration()));

            player.removeEffect(ZSSRegistries.STUN.get());
            player.invulnerableTime = 0;
            keeseThunder.doHurtTarget(player);
            MobEffectInstance keeseStun = player.getEffect(ZSSRegistries.STUN.get());
            helper.assertTrue(keeseStun != null && keeseStun.getDuration() == 20,
                    "Thunder Keese stun was not halved to 20 ticks: " + (keeseStun == null ? "none" : keeseStun.getDuration()));

            // Charged Blue Chu melee shock recoil stun halved from 30 to 15 ticks.
            player.removeEffect(ZSSRegistries.STUN.get());
            player.invulnerableTime = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            chuBlue.hurt(level.damageSources().playerAttack(player), 4.0F);
            MobEffectInstance recoilStun = player.getEffect(ZSSRegistries.STUN.get());
            helper.assertTrue(recoilStun != null && recoilStun.getDuration() == 15,
                    "Charged Chu recoil stun was not halved to 15 ticks: " + (recoilStun == null ? "none" : recoilStun.getDuration()));

            // Lightning Wizzrobe projectile hit halves stun from 50 to 25 ticks; Deku Nut stun stays 40 ticks.
            Zombie spellTarget = EntityType.ZOMBIE.create(level);
            spellTarget.setPos(origin.add(0.0D, 0.0D, 3.0D));
            spellTarget.setNoAi(true);
            spellTarget.setNoGravity(true);
            spellTarget.setItemSlot(EquipmentSlot.FEET, rubberBoots.copy());
            level.addFreshEntity(spellTarget);
            lightningSpell.setPos(spellTarget.getX() - 2.0D, spellTarget.getY() + 0.8D, spellTarget.getZ());
            lightningSpell.setDeltaMovement(0.5D, 0.0D, 0.0D);
            lightningSpell.setNoGravity(true);
            level.addFreshEntity(lightningSpell);
            try {
                for (int i = 0; i < 8 && !lightningSpell.isRemoved(); i++) lightningSpell.tick();
                MobEffectInstance spellStun = spellTarget.getEffect(ZSSRegistries.STUN.get());
                helper.assertTrue(lightningSpell.isRemoved() && spellStun != null && spellStun.getDuration() == 25,
                        "Lightning spell stun was not halved to 25 ticks: " + (spellStun == null ? "none" : spellStun.getDuration()));

                // Non-shock stun (Deku Nut) must stay at full 40 ticks even with Rubber Boots.
                spellTarget.removeEffect(ZSSRegistries.STUN.get());
                spellTarget.invulnerableTime = 0;
                ToolProjectile dekuNut = new ToolProjectile(
                        ZSSRegistries.SEEDSHOT.get(), level, wizzrobe, ToolProjectile.Mode.NUT);
                dekuNut.setPos(spellTarget.getX() - 2.0D, spellTarget.getY() + 0.8D, spellTarget.getZ());
                dekuNut.setDeltaMovement(0.5D, 0.0D, 0.0D);
                dekuNut.setNoGravity(true);
                level.addFreshEntity(dekuNut);
                try {
                    for (int i = 0; i < 8 && !dekuNut.isRemoved(); i++) dekuNut.tick();
                    MobEffectInstance nutStun = spellTarget.getEffect(ZSSRegistries.STUN.get());
                    helper.assertTrue(dekuNut.isRemoved() && nutStun != null && nutStun.getDuration() == 40,
                            "Non-shock Deku Nut stun should remain 40 ticks: " + (nutStun == null ? "none" : nutStun.getDuration()));
                } finally {
                    dekuNut.discard();
                }
            } finally {
                lightningSpell.discard();
                spellTarget.discard();
            }

            // 4. Without Rubber Boots, shock damage & stun remain at full values.
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            LivingHurtEvent unresistedBolt = new LivingHurtEvent(player, level.damageSources().lightningBolt(), 5.0F);
            MinecraftForge.EVENT_BUS.post(unresistedBolt);
            helper.assertTrue(Math.abs(unresistedBolt.getAmount() - 5.0F) < 1.0E-4F,
                    "Removing Rubber Boots did not restore full vanilla lightning bolt damage");
            LivingHurtEvent unresistedHurt = new LivingHurtEvent(player, level.damageSources().mobAttack(chuYellow), 10.0F);
            MinecraftForge.EVENT_BUS.post(unresistedHurt);
            helper.assertTrue(Math.abs(unresistedHurt.getAmount() - 10.0F) < 1.0E-4F,
                    "Removing Rubber Boots did not restore full Yellow Chu damage");
            player.removeEffect(ZSSRegistries.STUN.get());
            player.invulnerableTime = 0;
            keeseThunder.doHurtTarget(player);
            MobEffectInstance fullKeeseStun = player.getEffect(ZSSRegistries.STUN.get());
            helper.assertTrue(fullKeeseStun != null && fullKeeseStun.getDuration() == 40,
                    "Removing Rubber Boots did not restore 40-tick Thunder Keese stun");
        } finally {
            chuYellow.discard();
            chuBlue.discard();
            chuRed.discard();
            keeseThunder.discard();
            wizzrobe.discard();
            dispose(player);
        }
        helper.succeed();
    }

    private static double jumpHeight(ServerPlayer player, BlockPos floor) {
        player.setPos(Vec3.atBottomCenterOf(floor.above()));
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.jumpFromGround();
        for (int i = 0; i < 20 && player.getDeltaMovement().y > 0.0D; i++) {
            player.travel(Vec3.ZERO);
        }
        return player.getY() - floor.getY() - 1.0D;
    }

    private static List<ItemEntity> mushroomDrops(ServerLevel level, AABB box) {
        return level.getEntitiesOfClass(ItemEntity.class, box,
                item -> !item.isRemoved()
                        && (item.getItem().is(Items.RED_MUSHROOM) || item.getItem().is(Items.BROWN_MUSHROOM)));
    }

    private static void clearItems(ServerLevel level, AABB box) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            item.discard();
        }
    }

    private static ZSSPlayerData data(ServerPlayer player) {
        return ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing player data"));
    }

    private static TestPlayer testPlayer(ServerLevel level, String name) {
        return new TestPlayer(level, name);
    }

    private static void dispose(ServerPlayer player) {
        player.getAdvancements().stopListening();
        player.discard();
    }

    private static final class TestPlayer extends ServerPlayer {
        TestPlayer(ServerLevel level, String name) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
            this.connection = new ServerGamePacketListenerImpl(
                    level.getServer(), new Connection(PacketFlow.SERVERBOUND), this) {
                @Override
                public void send(Packet<?> packet) { }

                @Override
                public void send(Packet<?> packet, PacketSendListener listener) { }
            };
            setGameMode(GameType.SURVIVAL);
            getAbilities().invulnerable = false;
            getAbilities().instabuild = false;
            getAbilities().mayfly = false;
            getAbilities().flying = false;
            // Clear the 60-tick ServerPlayer spawn invulnerability window so damage checks are genuine.
            for (int i = 0; i < 61; i++) {
                tick();
            }
            this.tickCount = 0;
        }

        void stepEffects() {
            super.tickEffects();
        }

        @Override
        public boolean canHarmPlayer(Player other) {
            return true;
        }
    }
}
