package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities.Storage;
import zeldaswordskills_remastered.config.ZSSConfig;
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.data.DungeonStructureDataProvider;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.DungeonType;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@GameTestHolder(ZeldaSwordSkills_Remastered.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonLootGameTests {
    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void templatesReferenceLoadedLootAndRewardsHaveStableIds(GameTestHelper helper) {
        var level=helper.getLevel();
        for(DungeonType type:DungeonType.values()) {
            for(int variant=0;variant<20;variant++) checkTemplate(helper,DungeonStructureDataProvider.templateId(type,variant));
            String pendant=switch(type) { case DESERT->"pendant_courage";case ICE->"pendant_power";case WATER->"pendant_wisdom";default->null; };
            var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
            var table=level.getServer().getLootData().getLootTable(DungeonLootTables.temple(type,true));
            var theme = DungeonLootTables.id("chests/pools/" + type.getSerializedName());
            checkGuaranteedChoices(helper, theme, Set.of(Set.of(themedItems(type))));
            for(long seed=1;seed<=100;seed++) {
                var loot=table.getRandomItems(params,seed);
                helper.assertTrue(loot.stream().noneMatch(stack->stack.is(ZSSRegistries.getItem("heart_piece"))),"Temple chest contained a heart piece: "+type);
                if(pendant!=null) helper.assertTrue(loot.stream().anyMatch(stack->stack.is(ZSSRegistries.getItem(pendant))),"Temple lost pendant: "+type);
                int skillCount=loot.stream().filter(stack->stack.is(ZSSRegistries.getItem("skill_orb"))).mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(skillCount>=1&&skillCount<=3,"Temple skill orb count is outside 1-3: "+type+" ("+skillCount+")");
                loot.stream().filter(stack->stack.is(ZSSRegistries.getItem("skill_orb"))).forEach(stack->
                        helper.assertTrue(ZSSContentIds.SKILLS.stream().filter(id->!id.equals(ZSSContentIds.BONUS_HEART))
                                .anyMatch(id->id.toString().equals(stack.getOrCreateTag().getString("skill"))),"Invalid or bonus-heart random skill"));
            }
            checkSpecialRewards(helper, table, params, type);
        }
        helper.succeed();
    }

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void fairyChestsGrantOneOfFourEqualBonusesAlongsideEnvironmentLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var secretParams=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        checkFairyChest(helper, secretParams, DungeonLootTables.FAIRY_POOL, Set.of("land", "mountain", "ocean"),
                Map.of("peg_wooden", "silver_gauntlets", "light_block", "skull_hammer",
                        "time_block", "chests/pools/boss", "door_locked", "magic_container"));
        checkFairyChest(helper, secretParams, DungeonLootTables.FAIRY_ROOT, Set.of("nether", "lava"),
                Map.of("peg_rusty", "golden_gauntlets", "heavy_block", "chests/pools/boss",
                        "quake_stone", "master_ore", "door_locked", "magic_container"));
        var lava = level.getServer().getLootData().getLootTable(DungeonLootTables.id("chests/pools/lava"));
        var seeds = net.minecraft.util.RandomSource.create(0x6070L);
        var counts = new java.util.HashMap<net.minecraft.world.item.Item, Integer>();
        for (int roll = 0; roll < 4_600; roll++) {
            for (ItemStack stack : lava.getRandomItems(secretParams, seeds.nextLong())) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        // Each piece has weight one of 23, or about 200 drops in this sample.
        for (String piece : new String[]{"goron_tunic_helmet", "goron_tunic_chestplate", "goron_tunic_leggings", "goron_tunic_boots"}) {
            int count = counts.getOrDefault(ZSSRegistries.getItem(piece), 0);
            helper.assertTrue(count >= 145 && count <= 255, "Unexpected lava drop rate for " + piece + ": " + count + "/4600");
        }
        for(String environment:new String[]{"land", "mountain", "ocean", "nether", "lava"}) {
            for(boolean locked:new boolean[]{false,true}) helper.assertTrue(level.getServer().getLootData().getLootTable(
                    DungeonLootTables.id("chests/secret/"+environment+(locked?"_locked":"")))==LootTable.EMPTY,
                    "Retired secret-room loot remains loaded");
        }
        helper.succeed();
    }

    private static void checkFairyChest(GameTestHelper helper, LootParams params, ResourceLocation chest,
                                        Set<String> environments, Map<String, String> bonuses) {
        var lootData = helper.getLevel().getServer().getLootData();
        assertOneHeartPiece(helper, lootData.getLootTable(chest), params);
        var environmentTables = new HashSet<String>();
        for (String environment : environments) {
            var id = chest.withSuffix("/" + environment);
            environmentTables.add(id.getPath());
            assertOneHeartPiece(helper, lootData.getLootTable(id), params);
        }
        var bonusTables = new HashSet<String>();
        bonuses.forEach((gate, reward) -> {
            var id = DungeonLootTables.id("chests/pools/fairy_rewards/" + gate);
            bonusTables.add(id.getPath());
            checkGuaranteedChoices(helper, id, Set.of(Set.of(reward)));
            var drop = lootData.getLootTable(id).getRandomItems(params, 12345L);
            helper.assertTrue(drop.size() == 1 && (reward.equals("chests/pools/boss")
                            || drop.get(0).is(ZSSRegistries.getItem(reward)) && drop.get(0).getCount() == 1),
                    "Expected one " + reward + " reward from " + id + ", got " + drop);
        });
        // The environment can also roll boss equipment, so counting it in the combined chest is ambiguous.
        checkGuaranteedChoices(helper, chest, Set.of(environmentTables, bonusTables));
    }

    private static void checkGuaranteedChoices(GameTestHelper helper, ResourceLocation id, Set<Set<String>> expected) {
        var table = helper.getLevel().getServer().getLootData().getLootTable(id);
        var pools = LootDataType.TABLE.parser().toJsonTree(table).getAsJsonObject().getAsJsonArray("pools");
        helper.assertTrue(pools != null && pools.size() == expected.size(), "Missing or extra reward pool in " + id);
        var actual = new HashSet<Set<String>>();
        for (var element : pools) {
            var pool = element.getAsJsonObject();
            var rolls = pool.get("rolls");
            boolean once = rolls.isJsonPrimitive() ? rolls.getAsFloat() == 1
                    : rolls.getAsJsonObject().get("min").getAsFloat() == 1 && rolls.getAsJsonObject().get("max").getAsFloat() == 1;
            helper.assertTrue(once && !pool.has("conditions") && pool.get("bonus_rolls").getAsFloat() == 0,
                    "Expected one unconditional roll per pool in " + id);
            var choices = new HashSet<String>();
            int weight = -1;
            for (var choice : pool.getAsJsonArray("entries")) {
                var entry = choice.getAsJsonObject();
                var name = ResourceLocation.parse(entry.get("name").getAsString());
                String type = name.getPath().startsWith("chests/") ? "minecraft:loot_table" : "minecraft:item";
                helper.assertTrue(name.getNamespace().equals(ZeldaSwordSkills_Remastered.MOD_ID)
                                && type.equals(entry.get("type").getAsString()) && !entry.has("conditions")
                                && !entry.has("quality") && choices.add(name.getPath()),
                        "Unexpected or duplicate choice in " + id + ": " + entry);
                int current = GsonHelper.getAsInt(entry, "weight", 1);
                helper.assertTrue(current > 0 && (weight == -1 || weight == current), "Unequal or zero weights in " + id);
                weight = current;
            }
            actual.add(choices);
        }
        helper.assertTrue(actual.equals(expected), "Wrong rewards in " + id + ": " + actual + " expected " + expected);
    }

    private static void checkSpecialRewards(GameTestHelper helper, LootTable table, LootParams params, DungeonType type) {
        int samples = switch (type) {
            case FOREST, END -> 5_000;
            case ICE -> 1_000; // Detect the previous 1% harp drop.
            default -> 500;
        };
        var missing = new HashSet<>(Set.of(themedItems(type)));
        int harps = 0, rods = 0, masks = 0;
        for (long seed = 1; seed <= samples; seed++) {
            for (ItemStack stack : table.getRandomItems(params, seed)) {
                var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (item.getNamespace().equals(ZeldaSwordSkills_Remastered.MOD_ID)) missing.remove(item.getPath());
                if (stack.is(ZSSRegistries.GODDESS_HARP.get())) harps += stack.getCount();
                if (stack.is(ZSSRegistries.getItem("tornado_rod"))) rods += stack.getCount();
                if (stack.is(ZSSRegistries.getItem("hawkeye_mask"))) masks += stack.getCount();
            }
        }
        helper.assertTrue(missing.isEmpty(), "Missing themed rewards in " + type + " chests: " + missing);
        // The special rewards should each appear in about 4% of their own temple's chests.
        helper.assertTrue(type == DungeonType.END ? harps >= 150 && harps <= 250 : harps == 0,
                "Unexpected Goddess Harp rate in " + type + ": " + harps + "/" + samples);
        helper.assertTrue(type == DungeonType.FOREST ? rods >= 150 && rods <= 250 : rods == 0,
                "Unexpected Tornado Rod rate in " + type + ": " + rods + "/" + samples);
        helper.assertTrue(type == DungeonType.FOREST ? masks >= 150 && masks <= 250 : masks == 0,
                "Unexpected Hawkeye Mask rate in " + type + ": " + masks + "/" + samples);
    }
    private static void checkTemplate(GameTestHelper helper,net.minecraft.resources.ResourceLocation id) {
        var tag=helper.getLevel().getStructureManager().get(id).orElseThrow().save(new CompoundTag());
        var palette=tag.getList("palette",Tag.TAG_COMPOUND);
        for(Tag entry:tag.getList("blocks",Tag.TAG_COMPOUND)) {
            var block=(CompoundTag)entry;
            String name=palette.getCompound(block.getInt("state")).getString("Name");
            if(!name.equals("minecraft:chest")&&!name.endsWith(":chest_locked")&&!name.endsWith(":chest_invisible")&&!name.endsWith(":ceramic_jar"))continue;
            var loot=net.minecraft.resources.ResourceLocation.tryParse(block.getCompound("nbt").getString("LootTable"));
            helper.assertTrue(loot!=null&&helper.getLevel().getServer().getLootData().getLootTable(loot)!=LootTable.EMPTY,"Missing container loot: "+id+" "+name);
        }
    }
    private static void assertOneHeartPiece(GameTestHelper helper,LootTable table,LootParams params) {
        for(long seed=1;seed<=10;seed++) helper.assertTrue(table.getRandomItems(params,seed).stream()
                .filter(stack->stack.is(ZSSRegistries.getItem("heart_piece"))).mapToInt(ItemStack::getCount).sum()==1,
                "Secret-room chest did not contain exactly one heart piece");
    }

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void pendingAndOpenedLootSurviveReloadAndJarTransfer(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(2,2,2));
        level.setBlockAndUpdate(pos,ZSSRegistries.CERAMIC_JAR.get().defaultBlockState());
        var jar=(Storage)level.getBlockEntity(pos);jar.setLootTable(DungeonLootTables.JAR,12345L);
        CompoundTag pending=jar.saveWithoutMetadata();
        helper.assertTrue(pending.contains("LootTable")&&!pending.contains("Items"),"Saving rolled unopened jar loot");
        jar.clearContent();level.removeBlock(pos,false);
        level.setBlockAndUpdate(pos,ZSSRegistries.CERAMIC_JAR.get().defaultBlockState());
        jar=(Storage)level.getBlockEntity(pos);jar.load(pending);
        ItemStack contents=jar.getItem(0).copy();
        helper.assertTrue(!contents.isEmpty()&&!jar.saveWithoutMetadata().contains("LootTable"),"Jar did not resolve its loot exactly once");
        CompoundTag opened=jar.saveWithoutMetadata();jar.load(opened);
        helper.assertTrue(ItemStack.matches(contents,jar.getItem(0)),"Jar contents changed on reload");
        level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard);
        level.destroyBlock(pos,false);
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
        helper.assertTrue(drops.size()==1&&ItemStack.matches(contents,drops.get(0).getItem()),"Breaking generated jar lost or duplicated loot");
        level.destroyBlock(pos,false);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2)).size()==1,"Repeated break duplicated loot");
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        level.setBlockAndUpdate(pos,ZSSRegistries.CHEST_LOCKED.get().defaultBlockState());
        var chest=(Storage)level.getBlockEntity(pos);chest.setLootTable(DungeonLootTables.temple(DungeonType.DESERT,true),98765L);
        chest.load(chest.saveWithoutMetadata());chest.unpackLootTable(null);
        CompoundTag saved=chest.saveWithoutMetadata();chest.load(saved);
        helper.assertTrue(saved.equals(chest.saveWithoutMetadata())&&!saved.contains("LootTable")&&!chest.isEmpty(),"Locked chest loot was lost or rerolled");
        chest.clearContent();level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());helper.succeed();
    }

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssConfigQuest")
    public static void vanillaChestsReceiveDataDrivenZssLoot(GameTestHelper helper) {
        var level=helper.getLevel();
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        var library = level.getServer().getLootData().getLootTable(BuiltInLootTables.STRONGHOLD_LIBRARY);
        var enabled = ZSSConfig.SERVER.generateZssLoot;
        boolean previous = enabled.get();
        helper.assertTrue(previous, "A fresh server should enable vanilla chest additions by default");
        try {
            checkInjectedLoot(helper, params, library);
            enabled.set(false);
            for (long seed = 1; seed <= 100; seed++) {
                var loot = library.getRandomItems(params, seed);
                helper.assertTrue(!loot.isEmpty() && loot.stream().noneMatch(stack -> BuiltInRegistries.ITEM
                                .getKey(stack.getItem()).getNamespace().equals(ZeldaSwordSkills_Remastered.MOD_ID)),
                        "Disabling injected loot must leave only vanilla library loot at seed " + seed + ": " + loot);
            }
        } finally {
            enabled.set(previous);
        }
        helper.succeed();
    }

    private static void checkInjectedLoot(GameTestHelper helper, LootParams params, LootTable library) {
        var level = helper.getLevel();
        boolean bomb=false,bag=false,heartPiece=false;
        LootTable mineshaft=level.getServer().getLootData().getLootTable(BuiltInLootTables.ABANDONED_MINESHAFT);
        for(long seed=1;seed<=10000;seed++) for(ItemStack stack:mineshaft.getRandomItems(params,seed)) {
            bomb|=stack.is(ZSSRegistries.getItem("standard_bomb"));
            bag|=stack.is(ZSSRegistries.getItem("bomb_bag"));
            heartPiece|=stack.is(ZSSRegistries.getItem("heart_piece"));
            helper.assertTrue(!stack.is(ZSSRegistries.getItem("skill_orb")),"Vanilla chest contained a forbidden heart-container skill orb");
        }
        helper.assertTrue(bomb&&bag&&heartPiece,"Mineshaft did not expose all configured ZSS loot branches");

        boolean book = false, smallKey = false;
        for (long seed = 1; seed <= 100; seed++) {
            for (var stack : library.getRandomItems(params, seed)) {
                book |= stack.is(ZSSRegistries.getItem("book_of_mudora"));
                smallKey |= stack.is(ZSSRegistries.getItem("small_key"));
            }
        }
        helper.assertTrue(book && smallKey, "Library chest lost its book or separate Small Key injection");

        boolean bonusBomb=false;
        LootTable bonus=level.getServer().getLootData().getLootTable(BuiltInLootTables.SPAWN_BONUS_CHEST);
        for(long seed=1;seed<=100;seed++) for(ItemStack stack:bonus.getRandomItems(params,seed)) {
            if(stack.is(ZSSRegistries.getItem("standard_bomb"))) {
                bonusBomb=true;
                helper.assertTrue(stack.getCount()>=1&&stack.getCount()<=3,"Bonus chest bomb count is outside 1-3");
            } else helper.assertTrue(!ZSSRegistries.ITEMS.getEntries().stream().anyMatch(item->stack.is(item.get())),
                    "Bonus chest received an unintended ZSS item");
        }
        helper.assertTrue(bonusBomb,"Bonus chest did not receive standard bombs");
    }

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void vanillaAdventureChestsRollOnlySmallKeys(GameTestHelper helper) {
        var level = helper.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        var smallKey = ZSSRegistries.getItem("small_key");
        var dungeonKey = ZSSRegistries.getItem("dungeon_key");
        var rates = java.util.Map.of(
                BuiltInLootTables.ABANDONED_MINESHAFT, .31,
                BuiltInLootTables.SIMPLE_DUNGEON, .24,
                BuiltInLootTables.STRONGHOLD_LIBRARY, .24,
                BuiltInLootTables.STRONGHOLD_CORRIDOR, .05,
                BuiltInLootTables.BASTION_OTHER, .12,
                BuiltInLootTables.VILLAGE_WEAPONSMITH, 0.0,
                BuiltInLootTables.JUNGLE_TEMPLE_DISPENSER, 0.0);
        for (var entry : rates.entrySet()) {
            var id = entry.getKey();
            var seeds = net.minecraft.util.RandomSource.create(0x54A11L);
            var table = level.getServer().getLootData().getLootTable(id);
            double chance = entry.getValue();
            int samples = chance == 0 ? 200 : 2000;
            int hits = 0;
            for (int i = 0; i < samples; i++) {
                int keys = 0;
                for (ItemStack stack : table.getRandomItems(params, seeds.nextLong())) {
                    if (stack.is(smallKey)) keys += stack.getCount();
                    helper.assertTrue(!stack.is(dungeonKey), "Dungeon Key leaked into " + id);
                }
                helper.assertTrue(keys <= 1, "Multiple Small Keys in one " + id + " chest");
                hits += keys;
            }
            double tolerance = 5 * Math.sqrt(samples * chance * (1 - chance));
            helper.assertTrue(Math.abs(hits - samples * chance) <= tolerance,
                    "Unexpected Small Key rate in " + id + ": " + hits + "/" + samples);
        }
        helper.succeed();
    }

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void lootTablesRespectQuestAndDimensionProgression(GameTestHelper helper) {
        var level = helper.getLevel();
        var lootData = level.getServer().getLootData();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);

        // 1-3: Quest-exclusive items must never appear in general/structure loot tables
        var questForbidden = java.util.List.of(
                ZSSRegistries.OCARINA_OF_TIME.get(),
                ZSSRegistries.getItem("zeldas_letter"),
                ZSSRegistries.getItem("light_arrow"));
        var equipment = DungeonLootTables.id("chests/pools/boss");
        var dedicatedGear = java.util.Set.of(ZSSRegistries.getItem("hylian_shield"),
                ZSSRegistries.getItem("hookshot_extender"), ZSSRegistries.getItem("claw_upgrade"),
                ZSSRegistries.getItem("heavy_boots"), ZSSRegistries.getItem("hover_boots"),
                ZSSRegistries.getItem("pegasus_boots"), ZSSRegistries.getItem("rubber_boots"),
                ZSSRegistries.getItem("magic_container"), ZSSRegistries.getItem("magic_mirror"));
        var timeCorridor = DungeonLootTables.puzzleChamber("time_corridor");
        var dungeonRewards = new java.util.HashSet<net.minecraft.resources.ResourceLocation>();
        dungeonRewards.add(DungeonLootTables.ROYAL_CRYPT);
        for (String chamber : new String[]{"bomb_chamber", "time_corridor", "strength_trial", "grapple_sanctum", "magma_vault"}) {
            dungeonRewards.add(DungeonLootTables.puzzleChamber(chamber));
        }
        var mainRewards = new java.util.HashSet<>(dungeonRewards);
        for (DungeonType type : DungeonType.values()) mainRewards.add(DungeonLootTables.temple(type, true));
        var allAuditedTables = new java.util.ArrayList<>(mainRewards);
        allAuditedTables.add(equipment);
        allAuditedTables.add(DungeonLootTables.id("chests/pools/basic"));
        allAuditedTables.add(DungeonLootTables.id("chests/pools/locked"));
        allAuditedTables.add(DungeonLootTables.FAIRY_POOL);
        allAuditedTables.add(DungeonLootTables.FAIRY_ROOT);
        allAuditedTables.add(DungeonLootTables.PUZZLE_BONUS_CACHE);
        allAuditedTables.add(DungeonLootTables.STRENGTH_TITAN_VAULT);
        for (DungeonType type : DungeonType.values()) allAuditedTables.add(DungeonLootTables.temple(type, false));
        for (var tableId : allAuditedTables) {
            LootTable table = lootData.getLootTable(tableId);
            helper.assertTrue(table != LootTable.EMPTY, "Missing loot table: " + tableId);
            boolean dungeonReward = dungeonRewards.contains(tableId);
            int samples = dungeonReward ? 2_000 : 400;
            int mirrors = 0, chestsWithShield = 0, purplePotions = 0;
            for (long seed = 1; seed <= samples; seed++) {
                int shields = 0, potions = 0;
                for (ItemStack stack : table.getRandomItems(params, seed)) {
                    if (tableId.equals(equipment)) helper.assertTrue(!dedicatedGear.contains(stack.getItem()),
                            "Dedicated reward still appears in general equipment: " + stack);
                    if (stack.is(ZSSRegistries.getItem("magic_mirror"))) mirrors += stack.getCount();
                    if (stack.is(ZSSRegistries.getItem("hylian_shield"))) shields += stack.getCount();
                    if (stack.is(ZSSRegistries.getItem("purple_potion"))) potions += stack.getCount();
                    for (var forbidden : questForbidden) {
                        helper.assertTrue(!stack.is(forbidden),
                                "Quest-exclusive item " + forbidden + " leaked into " + tableId);
                    }
                }
                helper.assertTrue(potions <= 1, "Duplicate Purple Potion in " + tableId + " at seed " + seed);
                purplePotions += potions;
                if (tableId.equals(DungeonLootTables.ROYAL_CRYPT)) {
                    helper.assertTrue(shields == 1, "Royal Crypt must contain exactly one Hylian Shield");
                } else if (tableId.equals(timeCorridor)) {
                    if (shields > 0) chestsWithShield++;
                } else helper.assertTrue(shields == 0, "Hylian Shield leaked into " + tableId);
            }
            helper.assertTrue(dungeonReward ? purplePotions >= samples * .07 && purplePotions <= samples * .13 : purplePotions == 0,
                    "Unexpected Purple Potion distribution in " + tableId + ": " + purplePotions + "/" + samples);
            if (tableId.equals(timeCorridor)) helper.assertTrue(chestsWithShield >= samples * .15 && chestsWithShield <= samples * .25,
                    "Time Corridor shield rate differs from 20%: " + chestsWithShield + "/" + samples);
            helper.assertTrue(mainRewards.contains(tableId) ? mirrors >= samples * .15 && mirrors <= samples * .35 : mirrors == 0,
                    "Unexpected Magic Mirror distribution in " + tableId + ": " + mirrors + "/" + samples);
        }

        // 4-6: Overworld pools must not drop Nether/endgame items or Overworld Skeleton Keys / Forest Big Keys
        var overworldForbidden = java.util.List.of(
                ZSSRegistries.getItem("golden_gauntlets"),
                ZSSRegistries.getItem("megaton_hammer"),
                ZSSRegistries.getItem("master_ore"),
                ZSSRegistries.getItem("multi_hook_upgrade"),
                ZSSRegistries.getItem("skeleton_key"));
        Set<String> overworldKeys = Set.of(DungeonType.WATER.id().toString(), DungeonType.DESERT.id().toString(),
                DungeonType.ICE.id().toString());
        for (var tableId : java.util.List.of(
                DungeonLootTables.FAIRY_POOL,
                DungeonLootTables.puzzleChamber("bomb_chamber"),
                DungeonLootTables.puzzleChamber("time_corridor"),
                DungeonLootTables.puzzleChamber("strength_trial"))) {
            LootTable table = lootData.getLootTable(tableId);
            var seen = new HashSet<String>();
            for (long seed = 1; seed <= 500; seed++) {
                for (ItemStack stack : table.getRandomItems(params, seed)) {
                    for (var forbidden : overworldForbidden) {
                        helper.assertTrue(!stack.is(forbidden),
                                "Late/Nether item " + forbidden + " leaked into Overworld table " + tableId);
                    }
                    if (stack.is(ZSSRegistries.getItem("big_key"))) seen.add(stack.getOrCreateTag().getString("dungeon"));
                }
            }
            helper.assertTrue(tableId.equals(DungeonLootTables.FAIRY_POOL) ? seen.equals(overworldKeys) : overworldKeys.containsAll(seen),
                    "Wrong obtainable temple keys in " + tableId + ": " + seen);
        }

        // Nether Fairy Root big keys stay in Earth/Fire/End and never drop Forest Big Key or Overworld Silver/Skull gear
        LootTable fairyRoot = lootData.getLootTable(DungeonLootTables.FAIRY_ROOT);
        var rootKeys = new HashSet<String>();
        var seeds = net.minecraft.util.RandomSource.create(0xFA17L);
        boolean nether = false, lava = false;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack stack : fairyRoot.getRandomItems(params, seeds.nextLong())) {
                // Fire bombs occur in both branches. Only the non-lava branch includes land equipment.
                nether |= stack.is(ZSSRegistries.getItem("kokiri_sword"));
                lava |= stack.is(ZSSRegistries.getItem("goron_tunic_boots"));
                helper.assertTrue(!stack.is(ZSSRegistries.getItem("silver_gauntlets"))
                                && !stack.is(ZSSRegistries.getItem("skull_hammer")),
                        "Nether Fairy Root dropped Overworld-tier gauntlets/hammer");
                helper.assertTrue(!stack.is(ZSSRegistries.getItem("megaton_hammer")),
                        "Fairy Root dropped the Magma Vault's Megaton Hammer");
                if (stack.is(ZSSRegistries.getItem("big_key"))) rootKeys.add(stack.getOrCreateTag().getString("dungeon"));
            }
        }
        helper.assertTrue(rootKeys.equals(Set.of(DungeonType.EARTH.id().toString(), DungeonType.FIRE.id().toString(),
                DungeonType.END.id().toString())), "Wrong obtainable temple keys in Fairy Root: " + rootKeys);
        helper.assertTrue(nether && lava, "Fairy Root lost a Nether or lava reward branch");

        // 7: Grapple Sanctum must not drop pre-upgraded Magic Whip
        LootTable grapple = lootData.getLootTable(DungeonLootTables.puzzleChamber("grapple_sanctum"));
        for (long seed = 1; seed <= 500; seed++) {
            helper.assertTrue(grapple.getRandomItems(params, seed).stream()
                            .noneMatch(stack -> stack.is(ZSSRegistries.getItem("magic_whip"))),
                    "Grapple Sanctum leaked pre-upgraded Magic Whip");
        }

        // 8: Strength Trial Post-Game Titan Return Vault guarantees 1 Master Ore and 1 Heart Piece every roll
        LootTable titanVault = lootData.getLootTable(DungeonLootTables.STRENGTH_TITAN_VAULT);
        for (long seed = 1; seed <= 100; seed++) {
            var loot = titanVault.getRandomItems(params, seed);
            int ores = loot.stream().filter(s -> s.is(ZSSRegistries.MASTER_ORE.get())).mapToInt(ItemStack::getCount).sum();
            int hearts = loot.stream().filter(s -> s.is(ZSSRegistries.getItem("heart_piece"))).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(ores == 1 && hearts == 1,
                    "Strength Titan Vault must guarantee 1 Master Ore and 1 Heart Piece: ores=" + ores + " hearts=" + hearts);
        }

        // 9: Puzzle Bonus Cache must not drop Nether Fire Bombs
        LootTable bonusCache = lootData.getLootTable(DungeonLootTables.PUZZLE_BONUS_CACHE);
        for (long seed = 1; seed <= 500; seed++) {
            helper.assertTrue(bonusCache.getRandomItems(params, seed).stream()
                            .noneMatch(stack -> stack.is(ZSSRegistries.getItem("fire_bomb"))),
                    "Puzzle Bonus Cache leaked Nether Fire Bombs");
        }

        // 10: Mod reward chests never roll either key. Puzzle keys are placed by the rooms themselves.
        for (var tableId : allAuditedTables) {
            LootTable table = lootData.getLootTable(tableId);
            for (long seed = 1; seed <= 300; seed++) {
                helper.assertTrue(table.getRandomItems(params, seed).stream()
                                .noneMatch(stack -> stack.is(ZSSRegistries.getItem("small_key"))
                                        || stack.is(ZSSRegistries.getItem("dungeon_key"))),
                        "Small Key or Dungeon Key leaked into chest loot table " + tableId);
            }
        }
        helper.succeed();
    }

    private static String[] themedItems(DungeonType type) {
        return switch(type) {
            case DESERT -> new String[]{"boomerang","hover_boots","hookshot_extender","gibdo_mask","fire_rod"};
            case EARTH -> new String[]{"pegasus_boots","wooden_hammer","blast_mask","claw_upgrade","broken_sword"};
            case FIRE -> new String[]{"hero_bow","multi_hook_upgrade","majora_mask","goron_tunic_chestplate"};
            case FOREST -> new String[]{"deku_leaf","hero_bow","hookshot","hawkeye_mask","whip","tornado_rod"};
            case ICE -> new String[]{"boomerang","hover_boots","silver_gauntlets","giants_mask","ice_rod"};
            case WATER -> new String[]{"heavy_boots","stone_mask","slingshot","zora_tunic_chestplate"};
            case END -> new String[]{"rubber_boots","wooden_hammer","hero_bow","goddess_harp"};
        };
    }
}
