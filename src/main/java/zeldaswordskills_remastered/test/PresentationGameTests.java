package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import io.netty.buffer.Unpooled;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.item.ZeldaCombatItems;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public final class PresentationGameTests {
    private PresentationGameTests() {
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void monstersTakeFallDamageExceptDarknutsAndKeese(GameTestHelper helper) {
        for (var type : ZSSRegistries.LEGACY_CREATURE_TYPES) {
            var creature = type.get().create(helper.getLevel());
            if (creature.kind().family() == zeldaswordskills_remastered.entity.LegacyCreature.Family.FAIRY) continue;
            float before = creature.getHealth();
            boolean immune = creature instanceof zeldaswordskills_remastered.entity.DarknutCreature
                    || creature instanceof zeldaswordskills_remastered.entity.KeeseCreature;
            creature.causeFallDamage(5, 1, creature.damageSources().fall());
            helper.assertTrue(immune ? creature.getHealth() == before : creature.getHealth() < before,
                    "Incorrect fall damage rule: " + type.getId());
            creature.discard();
        }
        var desert = ZSSRegistries.DESERT_BOSS.get().create(helper.getLevel());
        float before = desert.getHealth();
        desert.causeFallDamage(5, 1, desert.damageSources().fall());
        helper.assertTrue(desert.getHealth() < before, "Desert boss must take fall damage");
        desert.discard();
        helper.succeed();
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void shieldsUseVanillaBlocking(GameTestHelper helper) {
        var owner = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ShieldTest"));
        for (String id : new String[]{"deku_shield", "hylian_shield", "mirror_shield"}) {
            var stack = new net.minecraft.world.item.ItemStack(ZSSRegistries.getItem(id));
            owner.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, stack);
            stack.getItem().use(helper.getLevel(), owner, net.minecraft.world.InteractionHand.OFF_HAND);
            helper.assertTrue(owner.isUsingItem() && owner.getUseItem() == stack
                            && stack.getUseAnimation() == net.minecraft.world.item.UseAnim.BLOCK
                            && !owner.isBlocking(),
                    "Shield must start vanilla offhand use with its normal blocking delay: " + id);
            owner.stopUsingItem();
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void zssItemsRespectTheirDurability(GameTestHelper helper) {
        var owner = EntityType.ZOMBIE.create(helper.getLevel());
        for (var entry : ZSSRegistries.ITEMS.getEntries()) {
            var stack = new net.minecraft.world.item.ItemStack(entry.get());
            if (stack.isDamageableItem()) {
                int maximum = stack.getMaxDamage();
                stack.hurtAndBreak(1, owner, entity -> {});
                helper.assertTrue(stack.getDamageValue() == 1, "Equipment did not lose durability: " + entry.getId());
                stack = net.minecraft.world.item.ItemStack.of(stack.save(new CompoundTag()));
                helper.assertTrue(stack.getDamageValue() == 1 && stack.getMaxDamage() == maximum,
                        "Equipment durability did not survive reload: " + entry.getId());
                stack.hurtAndBreak(maximum, owner, entity -> {});
                helper.assertTrue(stack.isEmpty(), "Equipment did not break: " + entry.getId());
                continue;
            }
            // Damage may already be present on a saved stack or supplied by a command.
            stack.getOrCreateTag().putInt("Damage", 10000);
            stack = net.minecraft.world.item.ItemStack.of(stack.save(new CompoundTag()));
            int damage = stack.getDamageValue();
            helper.assertTrue(!stack.isDamageableItem() && !stack.isBarVisible(),
                    "ZSS item still exposes durability: " + entry.getId());
            stack.hurtAndBreak(10000, owner, entity -> {
                throw new AssertionError("ZSS item broke: " + entry.getId());
            });
            helper.assertTrue(stack.getCount() == 1 && stack.getDamageValue() == damage,
                    "Durability damage altered a ZSS item: " + entry.getId());
        }
        var vanilla = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        vanilla.hurtAndBreak(10000, owner, entity -> {});
        helper.assertTrue(vanilla.isEmpty(), "Vanilla durability was changed");
        for (String id : new String[]{"master_sword", "wooden_hammer", "hero_tunic_chestplate", "hero_bow"}) {
            helper.assertTrue(new net.minecraft.world.item.ItemStack(ZSSRegistries.getItem(id)).isEnchantable(),
                    "Equipment lost enchanting: " + id);
        }
        owner.discard();
        helper.succeed();
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void spiritCrystalsChargeOnlyForSuccessfulCasts(GameTestHelper helper) {
        // Cast Din in midair before building a recall platform, so fire has no surface to spread across.
        var player = MagicMirrorGameTests.testPlayer(helper);
        var target = helper.spawn(EntityType.IRON_GOLEM, 10, 10, 8);
        try {
            player.getAbilities().instabuild = false;
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 10, 8))));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("din_crystal")));
            checkInsufficientMagic(helper, player, 10);
            helper.assertTrue(target.getHealth() == target.getMaxHealth() && !target.isOnFire(), "Unpaid Din hit its target");
            checkCastAndCooldown(helper, player, 10, 2, 100);
            helper.assertTrue(target.getHealth() < target.getMaxHealth() && target.isOnFire(), "Din did not damage and ignite its target");
            target.discard();
            checkFinalCast(helper, player); // An empty area still permits a paid Din cast.

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("nayru_crystal")));
            checkInsufficientMagic(helper, player, 20);
            helper.assertTrue(!player.hasEffect(MobEffects.DAMAGE_RESISTANCE) && !player.hasEffect(MobEffects.ABSORPTION),
                    "Unpaid Nayru granted protection");
            checkCastAndCooldown(helper, player, 20, 8, 1200);
            var resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
            var absorption = player.getEffect(MobEffects.ABSORPTION);
            helper.assertTrue(resistance != null && resistance.getAmplifier() == 4 && resistance.getDuration() == 300
                            && absorption != null && absorption.getAmplifier() == 4 && absorption.getDuration() == 600,
                    "Nayru must grant Resistance V for 15 seconds and Absorption V for 30 seconds");
            checkNayruRefresh(helper, player);
            player.removeAllEffects();

            checkFaroreRecall(helper, player);
        } finally {
            if (!target.isRemoved()) target.discard();
            player.getAdvancements().stopListening();
            player.discard();
        }
        helper.succeed();
    }

    private static void checkInsufficientMagic(GameTestHelper helper, ServerPlayer player, int cost) {
        var stack = player.getMainHandItem();
        var data = ZSSCapabilities.get(player).orElseThrow(AssertionError::new);
        data.setMagic(cost - 1, 100);
        helper.assertTrue(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL
                        && !player.isUsingItem() && data.currentMagic() == cost - 1 && stack.getDamageValue() == 0
                        && !player.getCooldowns().isOnCooldown(stack.getItem()),
                "Insufficient magic did not prevent crystal use: " + stack);
    }

    private static void checkCastAndCooldown(GameTestHelper helper, ServerPlayer player, int cost, int wear, int cooldown) {
        var stack = player.getMainHandItem();
        var item = stack.getItem();
        var data = ZSSCapabilities.get(player).orElseThrow(AssertionError::new);
        var timers = player.getCooldowns();
        data.setMagic(cost, 100);
        castCrystal(helper, player, stack);
        helper.assertTrue(stack.getDamageValue() == wear && data.currentMagic() == 0 && timers.isOnCooldown(item),
                "Incorrect crystal cost or missing cooldown: " + item);
        data.setMagic(cost, 100);
        for (int tick = 1; tick < cooldown; tick++) timers.tick();
        // Nayru must be blocked by the timer even when a new cast would grant a missing effect.
        var resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance != null) player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        helper.assertTrue(timers.isOnCooldown(item)
                        && stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL
                        && stack.getDamageValue() == wear && data.currentMagic() == cost && !player.isUsingItem(),
                "Crystal reused before cooldown ended: " + item);
        if (resistance != null) player.addEffect(resistance);
        timers.tick();
        helper.assertTrue(!timers.isOnCooldown(item), "Excessive crystal cooldown: " + item);
        stack.setDamageValue(stack.getMaxDamage() - wear);
    }

    private static void checkFinalCast(GameTestHelper helper, ServerPlayer player) {
        var stack = player.getMainHandItem();
        var item = stack.getItem();
        var data = ZSSCapabilities.get(player).orElseThrow(AssertionError::new);
        castCrystal(helper, player, stack);
        helper.assertTrue(stack.isEmpty() && data.currentMagic() == 0 && player.getCooldowns().isOnCooldown(item),
                "Final crystal cast must charge once and break the item: " + item);
    }

    private static void castCrystal(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        helper.assertTrue(stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Crystal failed with exactly enough magic: " + stack);
        if (player.isUsingItem()) {
            stack.finishUsingItem(helper.getLevel(), player);
            player.stopUsingItem();
        }
    }

    private static void checkNayruRefresh(GameTestHelper helper, ServerPlayer player) {
        var stack = player.getMainHandItem();
        var data = ZSSCapabilities.get(player).orElseThrow(AssertionError::new);
        for (boolean stronger : new boolean[]{false, true}) {
            if (stronger) {
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 5));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20, 5));
            }
            // The saved effect also exposes any weaker effect queued behind it.
            var resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE).save(new CompoundTag());
            var absorption = player.getEffect(MobEffects.ABSORPTION).save(new CompoundTag());
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!stack.isEmpty() && stack.getDamageValue() == stack.getMaxDamage() - 8 && data.currentMagic() == 20
                            && !player.getCooldowns().isOnCooldown(stack.getItem())
                            && resistance.equals(player.getEffect(MobEffects.DAMAGE_RESISTANCE).save(new CompoundTag()))
                            && absorption.equals(player.getEffect(MobEffects.ABSORPTION).save(new CompoundTag())),
                    "Ineffective Nayru use charged or changed existing effects, stronger=" + stronger);
        }
        player.removeEffect(MobEffects.ABSORPTION);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 599, 4));
        checkFinalCast(helper, player);
        helper.assertTrue(player.getEffect(MobEffects.ABSORPTION).getDuration() == 600
                        && player.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() == 5,
                "Refreshing only Absorption should preserve stronger Resistance");
    }

    private static void checkFaroreRecall(GameTestHelper helper, ServerPlayer player) {
        var level = helper.getLevel();
        var destination = player.blockPosition();
        level.setBlockAndUpdate(destination.below(), Blocks.STONE.defaultBlockState());
        var stack = new ItemStack(ZSSRegistries.getItem("farore_crystal"));
        var data = ZSSCapabilities.get(player).orElseThrow(AssertionError::new);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        data.setMagic(5, 100);
        helper.assertTrue(stack.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL
                        && !player.isUsingItem() && data.currentMagic() == 5 && stack.getDamageValue() == 0,
                "Unbound Farore started a recall");
        data.setMagic(0, 100);
        player.setShiftKeyDown(true);
        helper.assertTrue(stack.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                        && !player.isUsingItem() && stack.getDamageValue() == 0 && !player.getCooldowns().isOnCooldown(stack.getItem()),
                "Setting a Farore recall point must be free");
        player.setShiftKeyDown(false);
        var start = destination.east(4);
        player.setPos(Vec3.atBottomCenterOf(start));
        checkInsufficientMagic(helper, player, 5);
        data.setMagic(5, 100);
        stack.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem() && player.getUseItemRemainingTicks() == 40 && data.currentMagic() == 5,
                "Farore must start a free 40-tick charge");
        player.releaseUsingItem();
        helper.assertTrue(stack.getDamageValue() == 0 && data.currentMagic() == 5 && player.blockPosition().equals(start)
                        && !player.getCooldowns().isOnCooldown(stack.getItem()), "Cancelled recall charged the player");

        level.setBlockAndUpdate(destination.above(), Blocks.STONE.defaultBlockState());
        castCrystal(helper, player, stack);
        helper.assertTrue(stack.getDamageValue() == 0 && data.currentMagic() == 5 && player.blockPosition().equals(start)
                        && !player.getCooldowns().isOnCooldown(stack.getItem()), "Blocked recall charged the player");
        level.removeBlock(destination.above(), false);
        stack.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem(), "Farore did not restart after a blocked recall");
        data.setMagic(4, 100);
        stack.finishUsingItem(level, player);
        player.stopUsingItem();
        helper.assertTrue(stack.getDamageValue() == 0 && data.currentMagic() == 4 && player.blockPosition().equals(start)
                        && !player.getCooldowns().isOnCooldown(stack.getItem()), "Farore ignored magic lost during charge");
        checkCastAndCooldown(helper, player, 5, 1, 200);
        helper.assertTrue(player.blockPosition().equals(destination), "Farore did not return the player to the saved point");
        castCrystal(helper, player, stack);
        helper.assertTrue(!stack.isEmpty() && stack.getDamageValue() == stack.getMaxDamage() - 1
                        && data.currentMagic() == 5 && !player.getCooldowns().isOnCooldown(stack.getItem()),
                "A recall without any displacement should be free");
        player.setPos(Vec3.atBottomCenterOf(start));
        checkFinalCast(helper, player);
        helper.assertTrue(player.blockPosition().equals(destination), "Final Farore use failed to teleport");
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft")
    public static void arrowVariantsSurviveTrackingAndReload(GameTestHelper helper) {
        var owner = EntityType.ZOMBIE.create(helper.getLevel());
        for (var kind : ZeldaCombatItems.ArrowKind.values()) {
            var type = switch (kind) {
                case BOMB, FIRE_BOMB, WATER_BOMB -> ZSSRegistries.ARROW_BOMB.get();
                case FIRE, ICE, LIGHT -> ZSSRegistries.ARROW_ELEMENTAL.get();
            };
            var arrow = new ZeldaArrow(type, helper.getLevel(), owner, kind);
            var loaded = new ZeldaArrow(type, helper.getLevel());
            var tag = new CompoundTag();
            arrow.addAdditionalSaveData(tag);
            loaded.readAdditionalSaveData(tag);
            helper.assertTrue(loaded.kind() == kind, "Arrow variant lost on reload: " + kind);
            helper.assertTrue(tag.getString("kind").equals(kind.name().toLowerCase(java.util.Locale.ROOT)),
                    "Arrow kind must remain a string ID");
            var tracked = new ZeldaArrow(type, helper.getLevel());
            var values = loaded.getEntityData().getNonDefaultValues();
            if (values != null) {
                var buffer = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    new ClientboundSetEntityDataPacket(loaded.getId(), values).write(buffer);
                    tracked.getEntityData().assignValues(new ClientboundSetEntityDataPacket(buffer).packedItems());
                } finally {
                    buffer.release();
                }
            }
            helper.assertTrue(tracked.kind() == kind, "Arrow variant lost in tracking packet: " + kind);
        }
        helper.succeed();
    }
}
