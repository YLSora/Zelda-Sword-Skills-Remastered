package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks.CrystalSwitch;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.entity.projectile.ThrownBomb;
import zeldaswordskills_remastered.entity.projectile.ThrownBomb.BombKind;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.item.ZeldaCombatItems.ArrowKind;
import zeldaswordskills_remastered.registry.ZSSRegistries;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BombAndFlightGameTests {
    private static FakePlayer player(ServerLevel level, Vec3 position) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "[ZSS_Items]"));
        player.getAbilities().instabuild = false;
        player.setPos(position);
        return player;
    }

    private static Cow target(ServerLevel level, Vec3 position) {
        Cow cow = EntityType.COW.create(level);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
        cow.setHealth(30);
        cow.setPos(position);
        level.addFreshEntity(cow);
        return cow;
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssBombDrops")
    public static void bombsFollowMobDropDecay(GameTestHelper helper) {
        var level = helper.getLevel();
        var rules = level.getGameRules();
        boolean oldMob = rules.getBoolean(GameRules.RULE_MOB_EXPLOSION_DROP_DECAY);
        boolean oldTnt = rules.getBoolean(GameRules.RULE_TNT_EXPLOSION_DROP_DECAY);
        try {
            for (boolean decay : new boolean[] {false, true}) {
                rules.getRule(GameRules.RULE_MOB_EXPLOSION_DROP_DECAY).set(decay, level.getServer());
                rules.getRule(GameRules.RULE_TNT_EXPLOSION_DROP_DECAY).set(!decay, level.getServer());
                var center = helper.absolutePos(new BlockPos(decay ? 22 : 8, 10, 10));
                var bomb = new ThrownBomb(level, player(level, Vec3.atCenterOf(center.above(10))), BombKind.STANDARD);
                bomb.setPos(Vec3.atCenterOf(center));
                bomb.setNoGravity(true);
                // Fix the sample at 512 blocks so ray randomness cannot mask the loot rule.
                var sample = BlockPos.betweenClosedStream(center.offset(-4, -4, -4), center.offset(3, 3, 3))
                        .map(BlockPos::immutable).toList();
                Consumer<ExplosionEvent.Detonate> fill = event -> {
                    if (event.getExplosion().getDirectSourceEntity() != bomb) return;
                    sample.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState()));
                    event.getAffectedBlocks().clear();
                    event.getAffectedBlocks().addAll(sample);
                };
                MinecraftForge.EVENT_BUS.addListener(fill);
                try {
                    for (int tick = 0; tick < 40; tick++) bomb.tick();
                } finally {
                    MinecraftForge.EVENT_BUS.unregister(fill);
                }
                int count = level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(5)).stream()
                        .map(ItemEntity::getItem).filter(stack -> stack.is(Items.DIRT)).mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(decay ? count > 95 && count < 246 : count == 512,
                        "Unexpected dirt drops with mobExplosionDropDecay=" + decay + ": " + count);
            }
        } finally {
            rules.getRule(GameRules.RULE_MOB_EXPLOSION_DROP_DECAY).set(oldMob, level.getServer());
            rules.getRule(GameRules.RULE_TNT_EXPLOSION_DROP_DECAY).set(oldTnt, level.getServer());
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.dungeon_empty", templateNamespace = "minecraft", batch = "zssBombDamage")
    public static void blastFallsOffAndStillPushes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(10, 8, 10)));
        var owner = player(level, center.add(0, 0, 10));
        var direct = helper.makeMockSurvivalPlayer();
        direct.setPos(center);
        float before = direct.getHealth();
        Cow near = target(level, center.add(2, 0, 0));
        Cow far = target(level, center.add(6, 0, 0));
        Cow outside = target(level, center.add(9, 0, 0));
        ThrownBomb bomb = new ThrownBomb(level, owner, BombKind.STANDARD);
        bomb.setPos(center);
        bomb.setNoGravity(true);
        // A mock survival player is not in the world's entity index. Include it in the actual blast.
        Consumer<ExplosionEvent.Detonate> includePlayer = event -> {
            if (event.getExplosion().getDirectSourceEntity() == bomb) event.getAffectedEntities().add(direct);
        };
        Difficulty previous = level.getDifficulty();
        MinecraftForge.EVENT_BUS.addListener(includePlayer);
        try {
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
            for (int i = 0; i < 40; i++) bomb.tick();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(includePlayer);
            level.getServer().setDifficulty(previous, true);
        }
        helper.assertTrue(Math.abs(before - direct.getHealth() - 15) < 0.001 && near.getHealth() > 15
                        && near.getHealth() < far.getHealth() && far.getHealth() < 30 && outside.getHealth() == 30,
                "Unexpected health after blast: " + direct.getHealth() + ", " + near.getHealth() + ", " + far.getHealth()
                        + ", " + outside.getHealth());
        helper.assertTrue(near.getDeltaMovement().x > far.getDeltaMovement().x && far.getDeltaMovement().x > 0,
                "Damage scaling lost knockback");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssWetBombs")
    public static void onlyWaterBombsDetonateUnderwater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(12, 8, 12));
        var owner = player(level, Vec3.atCenterOf(pos.above(2)));
        // Keep the water still for all 40 ticks. An exposed source can push a live bomb away.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(pos.relative(side), Blocks.BEDROCK.defaultBlockState());
        }
        level.setBlockAndUpdate(pos.below(), Blocks.BEDROCK.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        Cow cow = target(level, Vec3.atCenterOf(pos));
        for (var kind : new BombKind[]{BombKind.STANDARD, BombKind.FIRE, BombKind.WATER}) {
            var bomb = new ThrownBomb(level, owner, kind);
            bomb.setNoGravity(true);
            bomb.setPos(cow.position());
            for (int i = 0; i < 40 && !bomb.isRemoved(); i++) bomb.tick();
            boolean wet = kind == BombKind.WATER;
            helper.assertTrue(bomb.isRemoved() && (cow.getHealth() < 30) == wet,
                    kind + " health=" + cow.getHealth() + " offset=" + bomb.position().subtract(cow.position()));
            helper.assertTrue(level.getBlockState(pos.east()).getValue(CrystalSwitch.ACTIVE) == wet,
                    "Incorrect underwater crystal response for " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssNetherBombs")
    public static void netherBombsAndArrowsDetonateOnFirstTickExceptThrownWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos pos = new BlockPos(6848, 170, 6848);
        Vec3 center = Vec3.atCenterOf(pos);
        var owner = player(level, center.add(0, 0, 10));
        var off = ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState();
        BlockPos crystal = pos.east(2);
        try {
            for (var kind : new BombKind[]{BombKind.STANDARD, BombKind.FIRE}) {
                level.setBlockAndUpdate(crystal, off);
                var bomb = new ThrownBomb(level, owner, kind);
                bomb.setPos(center);
                bomb.tick();
                helper.assertTrue(bomb.isRemoved() && level.getBlockState(crystal).getValue(CrystalSwitch.ACTIVE),
                        "Nether fuse did not detonate " + kind + " on the first tick");
            }
            for (var kind : new ArrowKind[]{ArrowKind.BOMB, ArrowKind.FIRE_BOMB, ArrowKind.WATER_BOMB}) {
                level.setBlockAndUpdate(pos.west(), off);
                var arrow = new ZeldaArrow(ZSSRegistries.ARROW_BOMB.get(), level, owner, kind);
                arrow.setPos(center);
                arrow.setDeltaMovement(3, 0, 0);
                arrow.tick();
                helper.assertTrue(arrow.isRemoved() && level.getBlockState(pos.west()).getValue(CrystalSwitch.ACTIVE),
                        "Nether bomb arrow flew past the shooter: " + kind);
            }
            level.setBlockAndUpdate(crystal, off);
            var water = new ThrownBomb(level, owner, BombKind.WATER);
            water.setPos(center);
            water.setNoGravity(true);
            Cow direct = target(level, center);
            Cow outside = target(level, center.add(0, 0, 3));
            for (int i = 0; i < 39; i++) water.tick();
            helper.assertTrue(!water.isRemoved() && direct.getHealth() == 30, "Nether water bomb exploded early");
            water.tick();
            helper.assertTrue(water.isRemoved() && Math.abs(direct.getHealth() - 27) < 0.001
                            && outside.getHealth() == 30 && level.getBlockState(crystal) == off,
                    "Nether water bomb reached too far or dealt the wrong damage: " + direct.getHealth());
            direct.discard();
            outside.discard();
        } finally {
            level.removeBlock(crystal, false);
            level.removeBlock(pos.west(), false);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void leafAndFeatherWorkInEitherHand(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = player(level, Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 3, 3))));
        var leaf = new ItemStack(ZSSRegistries.getItem("deku_leaf"));
        var feather = new ItemStack(ZSSRegistries.getItem("rocs_feather"));
        player.setItemInHand(InteractionHand.OFF_HAND, leaf);
        player.getInventory().setItem(2, feather);
        player.setOnGround(true);
        for (int i = 0; i < 20; i++) player.getInventory().tick();
        helper.assertTrue(leaf.getMaxDamage() == 64 && leaf.getDamageValue() == 0
                && !player.hasEffect(MobEffects.JUMP) && !player.hasEffect(MobEffects.SLOW_FALLING),
                "Leaf wore out on land or backpack items granted effects");
        ZSSCapabilities.get(player).orElseThrow(IllegalStateException::new).setMagic(0, 10);
        leaf.use(level, player, InteractionHand.OFF_HAND);
        helper.assertTrue(level.getEntities(ZSSRegistries.CYCLONE_PROJECTILE.get(), p -> p.getOwner() == player).isEmpty()
                && leaf.getDamageValue() == 1, "Offhand leaf must fan without magic or a rod projectile");
        leaf.use(level, player, InteractionHand.OFF_HAND);
        helper.assertTrue(leaf.getDamageValue() == 1, "Leaf ignored its cooldown");
        player.setOnGround(false);
        for (int i = 0; i < 19; i++) player.getInventory().tick();
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING) && leaf.getDamageValue() == 1,
                "Leaf did not slow falling immediately or wore out before 20 ticks");
        player.getInventory().tick();
        helper.assertTrue(leaf.getDamageValue() == 2, "Leaf did not charge one durability per airborne second");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.removeEffect(MobEffects.SLOW_FALLING);
        player.getInventory().selected = 2;
        player.setOnGround(true);
        player.getInventory().tick();
        helper.assertTrue(player.hasEffect(MobEffects.JUMP) && !player.hasEffect(MobEffects.SLOW_FALLING),
                "Held feather did not boost a grounded jump");
        player.setOnGround(false);
        player.getInventory().tick();
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING), "Held feather did not slow falling");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssDekuLeaf")
    public static void leafSweepsForwardWithoutDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(6, 5, 10));
        Vec3 origin = Vec3.atBottomCenterOf(start);
        var player = player(level, origin);
        player.setYRot(-90);
        var leaf = new ItemStack(ZSSRegistries.getItem("deku_leaf"));
        player.setItemInHand(InteractionHand.MAIN_HAND, leaf);
        var near = target(level, origin.add(1.5, 0, 0));
        var side = target(level, origin.add(1.5, 0, 1.2));
        var behind = target(level, origin.add(-1, 0, 0));
        var far = target(level, origin.add(5, 0, 0));
        var shielded = target(level, origin.add(8, 0, 0));
        for (var cow : new Cow[]{near, side, behind, far, shielded}) {
            cow.setNoAi(cow != far);
            cow.setNoGravity(true);
        }
        // Keep the distant cow's normal motion integration, without voluntary walking.
        far.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        var drop = new ItemEntity(level, origin.x + 1, origin.y, origin.z, new ItemStack(Items.STICK));
        var key = new ItemEntity(level, origin.x + 1, origin.y, origin.z, new ItemStack(ZSSRegistries.getItem("dungeon_key")));
        key.getPersistentData().putLong("zeldaswordskills_remastered:whip_key_pos", start.asLong());
        for (var item : new ItemEntity[]{drop, key}) {
            item.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(item);
        }
        for (int y = 0; y < 4; y++) level.setBlockAndUpdate(start.offset(7, y, 0), Blocks.STONE.defaultBlockState());
        leaf.use(level, player, InteractionHand.MAIN_HAND);
        player.setYRot(90);
        helper.assertTrue(Math.abs(near.getDeltaMovement().x - 1.35) < 0.001 && near.getDeltaMovement().y == 0.5
                && side.getDeltaMovement().x > 1 && behind.getDeltaMovement().lengthSqr() == 0
                && far.getDeltaMovement().lengthSqr() == 0, "Leaf did not sweep directly forward from the player");
        helper.assertTrue(drop.getDeltaMovement().x > 0 && key.getDeltaMovement().lengthSqr() == 0,
                "Gust must move loose drops but leave whip keys in place");
        var other = player(level, origin.add(0, 0, 6));
        var otherLeaf = leaf.copy();
        other.setItemInHand(InteractionHand.MAIN_HAND, otherLeaf);
        other.setYRot(-90);
        var crystal = start.offset(5, 1, 6);
        level.setBlockAndUpdate(crystal, ZSSRegistries.CRYSTAL_SWITCH.get().defaultBlockState()
                .setValue(CrystalSwitch.ANY_PROJECTILE, true));
        otherLeaf.use(level, other, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(far.getX() > origin.x + 5.2, "Wind did not travel in the initial aim direction");
            helper.assertTrue(shielded.getDeltaMovement().lengthSqr() == 0, "Wind passed through a wall");
            helper.assertTrue(level.getBlockState(crystal).getValue(CrystalSwitch.ACTIVE),
                    "A direct gust missed a crystal that accepts all ranged hits");
            helper.assertTrue(near.getHealth() == 30 && side.getHealth() == 30 && far.getHealth() == 30,
                    "Leaf gust dealt direct damage");
            helper.succeed();
        });
    }
}
