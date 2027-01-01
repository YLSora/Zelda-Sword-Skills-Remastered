package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.entity.ZSSDamageSources;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.item.ZeldaCombatItems;
import zeldaswordskills_remastered.item.ZeldaCombatItems.ArrowKind;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ElementArrowGameTests {
    private static final Map<String, ArrowKind> SPECIAL_ARROWS = Map.of(
            "bomb_arrow", ArrowKind.BOMB, "fire_bomb_arrow", ArrowKind.FIRE_BOMB,
            "water_bomb_arrow", ArrowKind.WATER_BOMB, "fire_arrow", ArrowKind.FIRE,
            "ice_arrow", ArrowKind.ICE, "light_arrow", ArrowKind.LIGHT);

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void specialArrowsRespectDrawSpeedAndMagic(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arrow_test"));
        player.setPos(helper.absoluteVec(new Vec3(4, 10, 4)));
        var data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing player data"));
        ItemStack bow = new ItemStack(ZSSRegistries.getItem("hero_bow"));
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        for (var entry : SPECIAL_ARROWS.entrySet()) {
            String id = entry.getKey();
            var kind = entry.getValue();
            boolean bomb = id.endsWith("bomb_arrow");
            var expectedType = bomb ? ZSSRegistries.ARROW_BOMB.get() : ZSSRegistries.ARROW_ELEMENTAL.get();
            for (int upgrade = 1; upgrade <= 3; upgrade++) {
                bow.getOrCreateTag().putInt("fairy_level", upgrade);
                int fullDraw = switch (upgrade) { case 1 -> 20; case 2 -> 17; default -> 14; };
                for (int charge : new int[]{0, fullDraw - 1, fullDraw}) {
                    for (int magic : new int[]{0, 9, 10}) {
                        ItemStack ammo = new ItemStack(ZSSRegistries.getItem(id), 2);
                        player.setItemInHand(InteractionHand.OFF_HAND, ammo);
                        data.setMagic(magic, 100);
                        int cost = bomb ? 0 : 10;
                        boolean fires = charge > 0 && magic >= cost;
                        bow.getItem().releaseUsing(bow, helper.getLevel(), player, bow.getUseDuration() - charge);
                        var arrows = helper.getLevel().getEntitiesOfClass(ZeldaArrow.class, player.getBoundingBox().inflate(2), arrow -> arrow.getOwner() == player);
                        helper.assertTrue(arrows.size() == (fires ? 1 : 0), "Wrong projectile count: " + id + "/" + upgrade + "/" + charge + "/" + magic);
                        helper.assertTrue(ammo.getCount() == (fires ? 1 : 2), "Incorrect ammo consumption");
                        helper.assertTrue(data.currentMagic() == magic - (fires ? cost : 0), "Incorrect magic consumption");
                        for (var arrow : arrows) {
                            helper.assertTrue(arrow.getType() == expectedType && arrow.kind() == kind
                                            && arrow.getDeltaMovement().lengthSqr() > 0,
                                    "Wrong projectile family, kind or velocity for " + id);
                            helper.assertTrue(arrow.isCritArrow() == (charge == fullDraw),
                                    "Wrong full-draw tick at level " + upgrade + " after " + charge + " ticks");
                            arrow.discard();
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void specialArrowsResolveEntityHitsAfterReflection(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arrow_impact"));
        var cow = helper.spawn(EntityType.COW, 4, 2, 5);
        // Equipping a two-handed sword before impact must not apply its melee penalty to an arrow.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.BIGGORON_SWORD.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        float before = cow.getHealth();
        var light = hitBody(player, cow, "light_arrow");
        var damage = cow.getLastDamageSource();
        helper.assertTrue(light.isRemoved() && cow.getHealth() == before - 5 && cow.hasEffect(MobEffects.GLOWING)
                        && damage != null && damage.is(ZSSDamageSources.HOLY)
                        && damage.getDirectEntity() == light && damage.getEntity() == player,
                "Light Arrow must inflict one shooter-owned holy hit and apply glowing");

        var darknut = helper.spawn(ZSSRegistries.DARKNUT.get(), 8, 2, 5);
        before = darknut.getHealth();
        for (String id : SPECIAL_ARROWS.keySet()) {
            if (id.equals("water_bomb_arrow")) darknut.setSecondsOnFire(5);
            int fire = darknut.getRemainingFireTicks();
            var reflected = hitBody(player, darknut, id);
            helper.assertTrue(!reflected.isRemoved() && reflected.getDeltaMovement().z < 0
                            && darknut.getHealth() == before && darknut.getRemainingFireTicks() == fire
                            && !darknut.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !darknut.hasEffect(MobEffects.GLOWING),
                    "Darknut reflection must precede all arrow effects: " + id);
            reflected.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void mirrorShieldKeepsReflectedElementalArrowsInFlight(GameTestHelper helper) {
        var level = helper.getLevel();
        var defender = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "arrow_mirror")) {
            @Override public boolean hurt(DamageSource source, float amount) {
                // FakePlayer is otherwise invulnerable and never dispatches the shield event.
                ForgeHooks.onShieldBlock(this, source, amount);
                return false;
            }
        };
        defender.setPos(helper.absoluteVec(new Vec3(4, 2, 5)));
        level.addFreshEntity(defender);
        try {
            defender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.MIRROR_SHIELD.get()));
            defender.startUsingItem(InteractionHand.MAIN_HAND);
            var shooter = EntityType.SKELETON.create(level);
            for (var id : new String[]{"fire_arrow", "ice_arrow", "light_arrow"}) {
                var arrow = hitBody(shooter, defender, id);
                helper.assertTrue(!arrow.isRemoved() && arrow.getOwner() == defender && arrow.getDeltaMovement().z < 0,
                        "Mirror Shield lost reflected " + id);
                arrow.discard();
            }
        } finally {
            defender.discard();
        }
        helper.succeed();
    }

    private static ZeldaArrow hitBody(LivingEntity player, LivingEntity target, String id) {
        var ammo = new ItemStack(ZSSRegistries.getItem(id));
        var arrow = (ZeldaArrow) ((ZeldaCombatItems.ElementArrow) ammo.getItem()).createArrow(player.level(), ammo, player);
        arrow.setPos(target.position().add(0, target.getBbHeight() * .5, -2));
        arrow.setDeltaMovement(0, 0, 3);
        arrow.tick();
        return arrow;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void vanillaBowsSkipSpecialAmmunition(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "arrow_filter"));
        player.setPos(helper.absoluteVec(new Vec3(4, 10, 4)));
        player.getAbilities().instabuild = false;
        for (var weapon : new ItemStack[]{new ItemStack(Items.BOW), new ItemStack(Items.CROSSBOW)}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            for (String id : SPECIAL_ARROWS.keySet()) {
                ItemStack special = new ItemStack(ZSSRegistries.getItem(id));
                player.setItemInHand(InteractionHand.OFF_HAND, special);
                helper.assertTrue(player.getProjectile(weapon).isEmpty(), "Vanilla weapon selected " + id);
                player.getInventory().setItem(1, new ItemStack(Items.ARROW));
                helper.assertTrue(player.getProjectile(weapon).is(Items.ARROW), "Held " + id + " blocked ordinary ammo");
                player.getInventory().setItem(1, ItemStack.EMPTY);
            }
        }
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var crossbow = player.getMainHandItem();
        var light = ZSSRegistries.getItem("light_arrow");
        var loaded = new ListTag();
        for (int i = 0; i < 3; i++) loaded.add(new ItemStack(light).save(new CompoundTag()));
        crossbow.getOrCreateTag().put("ChargedProjectiles", loaded);
        CrossbowItem.setCharged(crossbow, true);
        crossbow.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(level.getEntitiesOfClass(ZeldaArrow.class, player.getBoundingBox().inflate(2),
                        arrow -> arrow.getOwner() == player).isEmpty()
                        && player.getInventory().countItem(light) == 1 && !CrossbowItem.isCharged(crossbow),
                "A legacy multishot crossbow must return exactly one special arrow without firing");
        helper.succeed();
    }
}
