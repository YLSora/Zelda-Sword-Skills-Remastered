package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.item.EquipmentItem;
import zeldaswordskills_remastered.item.HoverBoots;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentBalanceGameTests {
    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void toolsConsumeDurabilityOnlyOnSuccessfulSurvivalUse(GameTestHelper helper) {
        var player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ToolDurability"));
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var feather = new ItemStack(ZSSRegistries.getItem("rocs_feather"));
        player.setItemInHand(hand, feather);
        player.getAbilities().instabuild = false;
        player.setOnGround(false);
        feather.getItem().use(helper.getLevel(), player, hand);
        helper.assertTrue(feather.getDamageValue() == 0, "Failed tool use consumed durability");
        player.setOnGround(true);
        feather.getItem().use(helper.getLevel(), player, hand);
        helper.assertTrue(feather.getDamageValue() == 1, "Successful tool use did not consume one durability");
        player.getCooldowns().removeCooldown(feather.getItem());
        player.getAbilities().instabuild = true;
        feather.getItem().use(helper.getLevel(), player, hand);
        helper.assertTrue(feather.getDamageValue() == 1, "Creative tool use consumed durability");
        player.getAbilities().instabuild = false;
        player.getCooldowns().removeCooldown(feather.getItem());
        feather.setDamageValue(255);
        feather.getItem().use(helper.getLevel(), player, hand);
        helper.assertTrue(feather.isEmpty(), "Tool did not break after its final use");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void equipmentHasRequestedDurability(GameTestHelper helper) {
        String[] ids = {"kokiri_sword", "ordon_sword", "giant_sword", "biggoron_sword", "darknut_sword",
                "wooden_hammer", "skull_hammer", "megaton_hammer", "hero_bow",
                "deku_shield", "hylian_shield", "mirror_shield",
                "din_crystal", "farore_crystal", "nayru_crystal",
                "bombos_medallion", "ether_medallion", "quake_medallion",
                "hookshot", "stoneshot", "multishot", "boomerang", "magic_boomerang",
                "fire_rod", "ice_rod", "tornado_rod", "whip", "magic_whip", "slingshot", "magic_mirror",
                "hero_tunic_helmet", "hero_tunic_chestplate", "hero_tunic_leggings", "hero_tunic_boots"};
        int[] uses = {256, 512, 1200, 2000, 768, 512, 512, 512, 512, 500, 3000, 3000,
                64, 64, 64, 128, 128, 128, 384, 384, 384, 384, 384, 384, 384, 384, 384, 384,
                256, 256, 363, 528, 495, 429};
        for (int i = 0; i < ids.length; i++) {
            ItemStack stack = new ItemStack(ZSSRegistries.getItem(ids[i]));
            helper.assertTrue(stack.isDamageableItem() && stack.getMaxDamage() == uses[i], "Wrong durability: " + ids[i]);
        }
        for (String id : new String[]{"master_sword", "tempered_sword", "golden_sword", "true_master_sword", "blast_mask", "bunny_hood",
                "fairy_ocarina", "ocarina_of_time", "goddess_harp"}) {
            helper.assertTrue(!new ItemStack(ZSSRegistries.getItem(id)).isDamageableItem(), "Item should remain unbreakable: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void pegasusJumpAndHeavyBootGravity(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(java.util.UUID.randomUUID(), "[ZSS_Boots]"));
        // ServerPlayer accepts one-block steps. Reproduce the local player's 0.6-block step instead.
        player.setMaxUpStep(0.6F);
        BlockPos floor = helper.absolutePos(new BlockPos(2, 20, 2));
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        double ordinaryHeight = jumpHeight(player, floor);
        var boots = new ItemStack(ZSSRegistries.getItem("pegasus_boots"));
        helper.assertTrue(boots.isDamageableItem() && boots.getMaxDamage() == 429, "Pegasus Boots durability");
        player.setItemSlot(EquipmentSlot.FEET, boots);
        double height = jumpHeight(player, floor);
        helper.assertTrue(height >= 2 && height < 2.5, "Pegasus jump height: " + height);

        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.setDeltaMovement(Vec3.ZERO);
        player.travel(Vec3.ZERO);
        double normal = player.getDeltaMovement().y;
        var heavy = new ItemStack(ZSSRegistries.getItem("heavy_boots"));
        player.setItemSlot(EquipmentSlot.FEET, heavy);
        var attributes = heavy.getAttributeModifiers(EquipmentSlot.FEET);
        player.getAttributes().addTransientAttributeModifiers(attributes);
        double heavyHeight = jumpHeight(player, floor);
        helper.assertTrue(heavyHeight > 0.5 && heavyHeight < 0.6 && ordinaryHeight > 1,
                "Heavy Boots should reduce jump height: " + ordinaryHeight + " -> " + heavyHeight);
        ZeldaSwordSkills_Remastered.LOGGER.info("Jump heights in blocks: ordinary={}, pegasus={}, heavy={}",
                ordinaryHeight, height, heavyHeight);
        player.setDeltaMovement(Vec3.ZERO);
        player.travel(Vec3.ZERO);
        helper.assertTrue(normal < 0 && Math.abs(player.getDeltaMovement().y / normal - 1.5) < 1e-5,
                "Heavy Boots did not accelerate free fall");
        BlockPos step = floor.east().above();
        helper.getLevel().setBlockAndUpdate(step, Blocks.STONE_SLAB.defaultBlockState());
        double slabLanding = jumpLandingHeight(player, floor);
        helper.assertTrue(slabLanding == 0.5, "Heavy Boots could not reach a slab: " + slabLanding);
        helper.getLevel().setBlockAndUpdate(step, Blocks.STONE.defaultBlockState());
        double wallLanding = jumpLandingHeight(player, floor);
        helper.assertTrue(wallLanding == 0, "Heavy Boots cleared a full block: " + wallLanding);
        player.getAttributes().removeAttributeModifiers(attributes);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertTrue(jumpLandingHeight(player, floor) == 1, "Ordinary jump could not clear the same block");
        helper.assertTrue(Math.abs(jumpHeight(player, floor) - ordinaryHeight) < 1e-5, "Jump did not recover");
        player.setDeltaMovement(Vec3.ZERO);
        player.travel(Vec3.ZERO);
        helper.assertTrue(Math.abs(player.getDeltaMovement().y - normal) < 1e-5, "Gravity changed after unequipping");
        helper.succeed();
    }

    private static double jumpHeight(FakePlayer player, BlockPos floor) {
        player.setPos(Vec3.atBottomCenterOf(floor.above()));
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.jumpFromGround();
        for (int i = 0; i < 12 && player.getDeltaMovement().y > 0; i++) player.travel(Vec3.ZERO);
        return player.getY() - floor.getY() - 1;
    }

    private static double jumpLandingHeight(FakePlayer player, BlockPos floor) {
        player.setPos(Vec3.atBottomCenterOf(floor.above()));
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        player.jumpFromGround();
        for (int i = 0; i < 15; i++) {
            player.setDeltaMovement(0.1, player.getDeltaMovement().y, 0);
            player.travel(Vec3.ZERO);
            if (player.onGround()) return player.getY() - floor.getY() - 1;
        }
        throw new AssertionError("Player did not land after jumping at the step");
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void hoverBootsGlideFromSolidGroundOnly(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(java.util.UUID.randomUUID(), "[ZSS_Hover]"));
        BlockPos floor = helper.absolutePos(new BlockPos(2, 20, 2));
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        player.setPos(Vec3.atBottomCenterOf(floor.above()));
        player.setOnGround(true);
        player.setSprinting(true);
        var boots = new ItemStack(ZSSRegistries.getItem("hover_boots"));
        player.setItemSlot(EquipmentSlot.FEET, boots);
        double y = player.getY();
        player.setDeltaMovement(0.9, -0.0784, 0);
        player.travel(Vec3.ZERO);
        helper.assertTrue(!player.isSprinting() && Math.abs(player.getDeltaMovement().x - 0.9 * 0.98 * 0.91) < 1e-5,
                "Hover Boots did not cancel sprint and slide like ice");
        player.setSprinting(true);
        helper.assertTrue(!player.isSprinting(), "Hover Boots permitted sprinting");
        double edge = player.getX();
        player.setDeltaMovement(0.08, -0.0784, 0);
        for (int tick = 0; tick < 60; tick++) {
            if (tick == 6) player.jumpFromGround();
            player.travel(Vec3.ZERO);
            helper.assertTrue(HoverBoots.hovering(player) && !player.onGround() && Math.abs(player.getY() - y) < 1e-5,
                    "Lost hover height or allowed an air jump at tick " + tick);
        }
        helper.assertTrue(player.getX() > edge + 0.5, "Hovering stopped horizontal movement");
        player.travel(Vec3.ZERO);
        helper.assertTrue(!HoverBoots.hovering(player) && player.getY() < y, "Hover did not end after three seconds");
        double falling = player.getY();
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.travel(Vec3.ZERO);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.travel(Vec3.ZERO);
        helper.assertTrue(player.getY() < falling && !HoverBoots.hovering(player), "Re-equipping in air renewed hover");
        player.setPos(Vec3.atBottomCenterOf(floor.above()));
        player.setDeltaMovement(0.9, -0.0784, 0);
        player.travel(Vec3.ZERO);
        player.setDeltaMovement(0, -0.0784, 0);
        player.travel(Vec3.ZERO);
        helper.assertTrue(HoverBoots.hovering(player), "Landing failed to rearm hover");
        helper.getLevel().setBlockAndUpdate(floor.east(), Blocks.STONE.defaultBlockState());
        player.travel(Vec3.ZERO);
        helper.assertTrue(!HoverBoots.hovering(player) && player.onGround(), "Hover continued on a level landing");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void weaponsHaveRequestedTotalDamageAndSpeed(GameTestHelper helper) {
        String[] ids = {"ordon_sword", "giant_sword", "biggoron_sword", "master_sword", "tempered_sword",
                "golden_sword", "true_master_sword", "darknut_sword", "wooden_hammer", "skull_hammer", "megaton_hammer"};
        double[] damage = {7, 10, 16, 9, 10, 12, 15, 10, 10, 14, 18};
        double[] speed = {1.6, 1, .9, 1.6, 1.6, 1.6, 1.6, 1.2, .8, .7, .6};
        for (int i = 0; i < ids.length; i++) {
            ItemStack stack = new ItemStack(ZSSRegistries.getItem(ids[i]));
            helper.assertTrue(Math.abs(1 + amount(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE) - damage[i]) < .00001,
                    "Incorrect total attack damage: " + ids[i]);
            helper.assertTrue(Math.abs(4 + amount(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_SPEED) - speed[i]) < .00001,
                    "Incorrect total attack speed: " + ids[i]);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void allZssArmorUsesBalancedStatsOnlyInItsSlot(GameTestHelper helper) {
        for (var entry : ZSSRegistries.ITEMS.getEntries()) {
            if (!(entry.get() instanceof EquipmentItem armor)) continue;
            ItemStack stack = new ItemStack(armor);
            EquipmentSlot slot = armor.getEquipmentSlot();
            if (armor.canBeDepleted()) helper.assertTrue(stack.getMaxDamage()
                            == net.minecraft.world.item.ArmorMaterials.DIAMOND.getDurabilityForType(armor.getType()),
                    "Armor must use diamond durability: " + entry.getId());
            int defense = switch (slot) {
                case CHEST -> 8;
                case LEGS -> 5;
                default -> 2;
            };
            helper.assertTrue(armor.getDefense() == defense
                            && amount(stack, slot, Attributes.ARMOR) == defense
                            && amount(stack, slot, Attributes.ARMOR_TOUGHNESS) == 2,
                    "Incorrect armor defense/toughness: " + entry.getId());
            double resistance = armor.gear() == EquipmentItem.Gear.HEAVY_BOOTS ? 1.06 : .06;
            helper.assertTrue(Math.abs(amount(stack, slot, Attributes.KNOCKBACK_RESISTANCE) - resistance) < .00001,
                    "Incorrect armor knockback resistance: " + entry.getId());
            for (EquipmentSlot other : EquipmentSlot.values()) {
                if (other != slot) helper.assertTrue(stack.getAttributeModifiers(other).isEmpty(),
                        "Armor grants attributes from the wrong slot: " + entry.getId());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void darknutSwordDoesNotAddToVariantAttackPower(GameTestHelper helper) {
        var types = java.util.List.of(ZSSRegistries.DARKNUT, ZSSRegistries.DARKNUT_MIGHTY, ZSSRegistries.DARKNUT_BOSS);
        double[] damage = {10, 12, 15};
        for (int i = 0; i < types.size(); i++) {
            var darknut = types.get(i).get().create(helper.getLevel());
            var victim = EntityType.ZOMBIE.create(helper.getLevel());
            try {
                victim.getAttribute(Attributes.ARMOR).setBaseValue(0);
                victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                victim.setHealth(100);
                // LivingEntity applies held-item modifiers during equipment updates.
                darknut.getAttributes().addTransientAttributeModifiers(
                        darknut.getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND));
                helper.assertTrue(darknut.doHurtTarget(victim) && Math.abs(100 - victim.getHealth() - damage[i]) < .00001,
                        "Equipped Darknut dealt incorrect normal-hit damage: " + types.get(i).getId());
            } finally {
                darknut.discard();
                victim.discard();
            }
        }
        helper.succeed();
    }

    private static double amount(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        return stack.getAttributeModifiers(slot).get(attribute).stream().mapToDouble(modifier -> modifier.getAmount()).sum();
    }
}
