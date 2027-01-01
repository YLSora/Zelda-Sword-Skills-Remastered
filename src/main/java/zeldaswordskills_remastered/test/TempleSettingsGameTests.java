package zeldaswordskills_remastered.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.LockedChestBlock;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.Storage;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.entity.npc.QuestNpc;
import zeldaswordskills_remastered.event.ZSSQuestEvents;
import zeldaswordskills_remastered.quest.QuestService;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.DungeonType;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TempleSettingsGameTests {
    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void hopperCannotLootLockedChest(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var chest = ZSSRegistries.CHEST_LOCKED.get().defaultBlockState();
        level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
        level.setBlockAndUpdate(pos, chest);
        var hopper = (HopperBlockEntity) level.getBlockEntity(pos.below());
        var storage = (Storage) level.getBlockEntity(pos);
        storage.setLootTable(DungeonLootTables.FAIRY_POOL, 1234L);
        var handler = storage.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElseThrow(IllegalStateException::new);
        helper.assertTrue(handler.getSlots() == 0 && !HopperBlockEntity.suckInItems(level, hopper)
                        && hopper.isEmpty() && storage.saveWithoutMetadata().contains("LootTable"),
                "A locked chest exposed or generated its loot before unlocking");
        level.setBlockAndUpdate(pos, chest.setValue(LockedChestBlock.UNLOCKED, true));
        helper.assertTrue(handler.getSlots() == 27 && HopperBlockEntity.suckInItems(level, hopper) && !hopper.isEmpty(),
                "Hopper could not extract after the chest was unlocked");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void warpStonesAreUnbreakableAndDropNothing(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (var entry : ZSSRegistries.WARP_STONES) {
            var state = entry.get().defaultBlockState();
            helper.assertTrue(state.getDestroySpeed(level, pos) == -1, "Warp stone hardness changed");
            helper.assertTrue(Block.getDrops(state, level, pos, null).isEmpty(), "Warp stone drops an item");
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void chestKeysAreConsumedOnlyOnFirstUnlock(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(java.util.UUID.randomUUID(), "[Key_Test]"));
        player.getAbilities().instabuild = false;
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var chest = ZSSRegistries.CHEST_LOCKED.get();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.setBlockAndUpdate(pos, chest.defaultBlockState());
        helper.assertTrue(level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F,
                "Locked chest must remain unmineable before unlocking");
        for (String id : new String[]{"big_key", "dungeon_key"}) {
            var wrongKey = ZSSRegistries.getItem(id);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wrongKey));
            chest.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(!level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED)
                    && player.getMainHandItem().is(wrongKey) && player.getMainHandItem().getCount() == 1,
                    id + " unlocked chest or was consumed");
        }
        for (String keyId : new String[]{"small_key", "skeleton_key"}) for (var hand : InteractionHand.values()) {
            level.setBlockAndUpdate(pos, chest.defaultBlockState());
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            var key = new ItemStack(ZSSRegistries.getItem(keyId), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(hand, key);
            chest.use(level.getBlockState(pos), level, pos, player, hand, hit);
            helper.assertTrue(key.getCount() == 1 && level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED),
                    "Chest must consume exactly one " + keyId + " from " + hand);
            chest.use(level.getBlockState(pos), level, pos, player, hand, hit);
            helper.assertTrue(key.getCount() == 1, "Already unlocked chest consumed a second " + keyId);
        }
        var single = new ItemStack(ZSSRegistries.getItem("small_key"));
        level.setBlockAndUpdate(pos, chest.defaultBlockState());
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, single);
        player.setShiftKeyDown(true);
        helper.assertTrue(single.doesSneakBypassUse(level, pos, player), "Small Key cannot unlock a chest while sneaking");
        chest.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.getMainHandItem().isEmpty() && level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED)
                        && level.getBlockState(pos).getDestroyProgress(player, level, pos) > 0.0F,
                "Last Small Key must clear the hand and make the chest breakable");

        // Minecraft dispatches the main hand first, even when only the off hand has a key.
        level.setBlockAndUpdate(pos, chest.defaultBlockState());
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZSSRegistries.getItem("small_key"), 2));
        chest.use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED) && player.getOffhandItem().getCount() == 1,
                "Main-hand interaction must spend one Small Key in the off hand");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft", batch = "zssLoot")
    public static void skeletonKeyRatesMatchTempleSettings(GameTestHelper helper) {
        var level = helper.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (var type : DungeonType.values()) for (boolean reward : new boolean[]{false, true}) {
            var table = level.getServer().getLootData().getLootTable(DungeonLootTables.temple(type, reward));
            int keys = 0;
            for (long seed = 1; seed <= 2000; seed++) {
                int count = table.getRandomItems(params, seed).stream()
                        .filter(stack -> stack.is(ZSSRegistries.getItem("skeleton_key")))
                        .mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(count <= 1, "Overlapping skeleton key pools");
                keys += count;
            }
            int expected = !reward ? 0 : switch (type) {
                case FIRE -> 600;
                case END -> 500;
                case EARTH -> 200;
                default -> 100;
            };
            int tolerance = expected == 0 ? 0 : 90;
            helper.assertTrue(Math.abs(keys - expected) <= tolerance,
                    "Incorrect key rate: " + type + " reward=" + reward + ": " + keys);
        }
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void chineseVillagerNamesAdvanceBiggoronTrades(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(java.util.UUID.randomUUID(), "[ZSS_Trades]"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.getItem("tentacle")));
        var wrongTrade = namedVillager(helper, "泰荣", VillagerProfession.BUTCHER);
        helper.assertTrue(!QuestService.attackForTrade(player, wrongTrade)
                        && player.getMainHandItem().is(ZSSRegistries.getItem("tentacle")),
                "A Chinese name bypassed the required profession");

        // Each trade uses the item returned by the previous one, starting with an otherwise empty inventory.
        var son = namedVillager(helper, "木匠儿子", VillagerProfession.BUTCHER);
        player.attack(namedVillager(helper, "泰荣", VillagerProfession.FARMER));
        player.attack(namedVillager(helper, "咕咕鸡姐姐", VillagerProfession.FARMER));
        player.attack(son);
        player.attack(namedVillager(helper, "老婆婆", VillagerProfession.LIBRARIAN));
        player.attack(son);
        player.attack(namedVillager(helper, "木匠师傅", VillagerProfession.TOOLSMITH));
        player.attack(ZSSRegistries.GORON.get().create(level));
        player.attack(namedVillager(helper, "卓拉王", VillagerProfession.CLERIC));
        player.attack(namedVillager(helper, "湖畔博士", VillagerProfession.LIBRARIAN));
        var data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing trade player data"));
        helper.assertTrue(player.getMainHandItem().is(ZSSRegistries.getItem("eye_drops"))
                        && data.quests().get(ZSSContentIds.BIGGORON_SWORD_QUEST).step() == 9,
                "Chinese trade names failed to advance the Biggoron quest from Tentacle to Eye Drops");
        helper.succeed();
    }

    private static Villager namedVillager(GameTestHelper helper, String name, VillagerProfession profession) {
        var villager = EntityType.VILLAGER.create(helper.getLevel());
        villager.setCustomName(Component.literal(name));
        villager.setVillagerData(villager.getVillagerData().setProfession(profession));
        return villager;
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void guruGuruWithSpaceTeachesStorms(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(java.util.UUID.randomUUID(), "[ZSS_Storms]"));
        var teacher = namedVillager(helper, "Guru Guru", VillagerProfession.NONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZSSRegistries.FAIRY_OCARINA.get()));
        player.interactOn(teacher, InteractionHand.MAIN_HAND);
        var data = ZSSCapabilities.get(player).orElseThrow(() -> new AssertionError("Missing song player data"));
        helper.assertTrue(!teacher.isRemoved() && data.songs().contains(ZSSContentIds.STORMS),
                "Guru Guru with a space did not teach the Song of Storms");
        helper.succeed();
    }

    @GameTest(template = "zssgametests.empty", templateNamespace = "minecraft")
    public static void namedVillagersConvertWithoutBypassingSpecialConditions(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (String name : new String[]{"Biggoron", "Darunia", "Zelda", "Barnes", "大哥隆", "达鲁尼亚", "塞尔达公主", "巴恩斯",
                "BIGGORON", "dArUnIa", "princess zELDa", "barnes", "Orca", "奥卡", "Happy Mask Salesman", "面具商人", "Impa"}) {
            var villager = EntityType.VILLAGER.create(helper.getLevel());
            villager.moveTo(Vec3.atCenterOf(pos));
            villager.setCustomName(Component.literal(name));
            helper.getLevel().addFreshEntity(villager);
            ZSSQuestEvents.namedVillager(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(villager));
            boolean converts = switch (name) {
                case "Orca", "奥卡", "Happy Mask Salesman", "面具商人", "Impa" -> false;
                default -> true;
            };
            helper.assertTrue(villager.isRemoved() == converts, "Unexpected conversion for " + name);
            if (converts) {
                var npcs = helper.getLevel().getEntitiesOfClass(QuestNpc.class, villager.getBoundingBox().inflate(1),
                        npc -> npc.getName().getString().equals(name));
                helper.assertTrue(npcs.size() == 1, "Conversion lost name or duplicated NPC");
                npcs.forEach(QuestNpc::discard);
            } else villager.discard();
        }
        helper.succeed();
    }
}
