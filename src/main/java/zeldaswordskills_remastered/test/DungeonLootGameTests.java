package zeldaswordskills_remastered.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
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
import zeldaswordskills_remastered.data.DungeonLootTables;
import zeldaswordskills_remastered.data.DungeonStructureDataProvider;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.DungeonType;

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
            boolean themed=false;
            for(long seed=1;seed<=100;seed++) {
                var loot=table.getRandomItems(params,seed);
                helper.assertTrue(loot.stream().noneMatch(stack->stack.is(ZSSRegistries.getItem("heart_piece"))),"Temple chest contained a heart piece: "+type);
                if(pendant!=null) helper.assertTrue(loot.stream().anyMatch(stack->stack.is(ZSSRegistries.getItem(pendant))),"Temple lost pendant: "+type);
                int skillCount=loot.stream().filter(stack->stack.is(ZSSRegistries.getItem("skill_orb"))).mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(skillCount>=1&&skillCount<=3,"Temple skill orb count is outside 1-3: "+type+" ("+skillCount+")");
                loot.stream().filter(stack->stack.is(ZSSRegistries.getItem("skill_orb"))).forEach(stack->
                        helper.assertTrue(ZSSContentIds.SKILLS.stream().filter(id->!id.equals(ZSSContentIds.BONUS_HEART))
                                .anyMatch(id->id.toString().equals(stack.getOrCreateTag().getString("skill"))),"Invalid or bonus-heart random skill"));
                themed|=loot.stream().anyMatch(stack->java.util.Arrays.stream(themedItems(type))
                        .anyMatch(name->stack.is(ZSSRegistries.getItem(name))));
            }
            checkSpecialRewards(helper, table, params, type);
            helper.assertTrue(themed,"Missing themed reward branch: "+type);
        }
        var secretParams=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        assertOneHeartPiece(helper,level.getServer().getLootData().getLootTable(DungeonLootTables.FAIRY_POOL),secretParams);
        for (String environment : new String[]{"land", "mountain", "ocean"}) {
            assertOneHeartPiece(helper,level.getServer().getLootData().getLootTable(DungeonLootTables.id("chests/fairy_pool/"+environment)),secretParams);
        }
        assertOneHeartPiece(helper,level.getServer().getLootData().getLootTable(DungeonLootTables.FAIRY_ROOT),secretParams);
        for (String gate : new String[]{"peg_wooden", "light_block", "peg_rusty", "heavy_block", "time_block", "quake_stone", "door_locked"}) {
            helper.assertTrue(level.getServer().getLootData().getLootTable(DungeonLootTables.id("chests/pools/fairy_rewards/"+gate)) != LootTable.EMPTY,
                    "Migrated fairy reward table is missing: " + gate);
        }
        boolean netherReward = false, lavaReward = false;
        for (long seed = 1; seed <= 1000; seed++) {
            var loot = level.getServer().getLootData().getLootTable(DungeonLootTables.FAIRY_ROOT).getRandomItems(secretParams, seed);
            netherReward |= loot.stream().anyMatch(stack -> stack.is(ZSSRegistries.getItem("fire_bomb")));
            lavaReward |= loot.stream().anyMatch(stack -> stack.is(ZSSRegistries.getItem("goron_tunic_boots")));
        }
        helper.assertTrue(netherReward && lavaReward, "Fairy root lost a Nether or lava reward branch");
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
        for(String environment:new String[]{"nether", "lava"}) {
            assertOneHeartPiece(helper,level.getServer().getLootData().getLootTable(DungeonLootTables.id("chests/fairy_root/"+environment)),secretParams);
        }
        for(String environment:new String[]{"land", "mountain", "ocean", "nether", "lava"}) {
            for(boolean locked:new boolean[]{false,true}) helper.assertTrue(level.getServer().getLootData().getLootTable(
                    DungeonLootTables.id("chests/secret/"+environment+(locked?"_locked":"")))==LootTable.EMPTY,
                    "Retired secret-room loot remains loaded");
        }
        var keys=level.getServer().getLootData().getLootTable(DungeonLootTables.id("chests/pools/big_keys"));
        var seen=new java.util.HashSet<String>();
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        for(int seed=1;seed<=100;seed++) keys.getRandomItems(params,seed).forEach(stack->seen.add(stack.getOrCreateTag().getString("dungeon")));
        helper.assertTrue(seen.equals(java.util.Arrays.stream(DungeonType.values()).map(type->type.id().toString()).collect(java.util.stream.Collectors.toSet())),"Not all seven keys are obtainable");
        helper.succeed();
    }

    private static void checkSpecialRewards(GameTestHelper helper, LootTable table, LootParams params, DungeonType type) {
        int samples = switch (type) {
            case FOREST, END -> 5_000;
            case ICE -> 1_000; // Detect the previous 1% harp drop.
            default -> 200;
        };
        int harps = 0, rods = 0, masks = 0;
        for (long seed = 1; seed <= samples; seed++) {
            for (ItemStack stack : table.getRandomItems(params, seed)) {
                if (stack.is(ZSSRegistries.GODDESS_HARP.get())) harps += stack.getCount();
                if (stack.is(ZSSRegistries.getItem("tornado_rod"))) rods += stack.getCount();
                if (stack.is(ZSSRegistries.getItem("hawkeye_mask"))) masks += stack.getCount();
            }
        }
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

    @GameTest(template="zssgametests.empty",templateNamespace="minecraft",batch="zssLoot")
    public static void vanillaChestsReceiveDataDrivenZssLoot(GameTestHelper helper) {
        var level=helper.getLevel();
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        boolean bomb=false,bag=false,heartPiece=false;
        LootTable mineshaft=level.getServer().getLootData().getLootTable(BuiltInLootTables.ABANDONED_MINESHAFT);
        for(long seed=1;seed<=10000;seed++) for(ItemStack stack:mineshaft.getRandomItems(params,seed)) {
            bomb|=stack.is(ZSSRegistries.getItem("standard_bomb"));
            bag|=stack.is(ZSSRegistries.getItem("bomb_bag"));
            heartPiece|=stack.is(ZSSRegistries.getItem("heart_piece"));
            helper.assertTrue(!stack.is(ZSSRegistries.getItem("skill_orb")),"Vanilla chest contained a forbidden heart-container skill orb");
        }
        helper.assertTrue(bomb&&bag&&heartPiece,"Mineshaft did not expose all configured ZSS loot branches");

        boolean book=false;
        LootTable library=level.getServer().getLootData().getLootTable(BuiltInLootTables.STRONGHOLD_LIBRARY);
        for(long seed=1;seed<=100&&!book;seed++) book=library.getRandomItems(params,seed).stream()
                .anyMatch(stack->stack.is(ZSSRegistries.getItem("book_of_mudora")));
        helper.assertTrue(book,"Stronghold library did not receive the Book of Mudora injection");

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
        for (var tableId : java.util.List.of(
                DungeonLootTables.FAIRY_POOL,
                DungeonLootTables.puzzleChamber("bomb_chamber"),
                DungeonLootTables.puzzleChamber("time_corridor"),
                DungeonLootTables.puzzleChamber("strength_trial"))) {
            LootTable table = lootData.getLootTable(tableId);
            for (long seed = 1; seed <= 500; seed++) {
                for (ItemStack stack : table.getRandomItems(params, seed)) {
                    for (var forbidden : overworldForbidden) {
                        helper.assertTrue(!stack.is(forbidden),
                                "Late/Nether item " + forbidden + " leaked into Overworld table " + tableId);
                    }
                    if (stack.is(ZSSRegistries.getItem("big_key"))) {
                        String dungeon = stack.getOrCreateTag().getString("dungeon");
                        helper.assertTrue(
                                dungeon.equals(DungeonType.WATER.id().toString())
                                        || dungeon.equals(DungeonType.DESERT.id().toString())
                                        || dungeon.equals(DungeonType.ICE.id().toString()),
                                "Overworld Fairy Pool dropped non-pendant Big Key: " + dungeon);
                    }
                }
            }
        }

        // Nether Fairy Root big keys stay in Earth/Fire/End and never drop Forest Big Key or Overworld Silver/Skull gear
        LootTable fairyRoot = lootData.getLootTable(DungeonLootTables.FAIRY_ROOT);
        for (long seed = 1; seed <= 500; seed++) {
            for (ItemStack stack : fairyRoot.getRandomItems(params, seed)) {
                helper.assertTrue(!stack.is(ZSSRegistries.getItem("silver_gauntlets"))
                                && !stack.is(ZSSRegistries.getItem("skull_hammer")),
                        "Nether Fairy Root dropped Overworld-tier gauntlets/hammer");
                helper.assertTrue(!stack.is(ZSSRegistries.getItem("megaton_hammer")),
                        "Fairy Root dropped the Magma Vault's Megaton Hammer");
                if (stack.is(ZSSRegistries.getItem("big_key"))) {
                    String dungeon = stack.getOrCreateTag().getString("dungeon");
                    helper.assertTrue(
                            dungeon.equals(DungeonType.EARTH.id().toString())
                                    || dungeon.equals(DungeonType.FIRE.id().toString())
                                    || dungeon.equals(DungeonType.END.id().toString()),
                            "Nether Fairy Root dropped unexpected Big Key: " + dungeon);
                }
            }
        }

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

        // 10: Small Keys are strictly earned via dungeon puzzle events, never random chest loot tables
        for (var tableId : allAuditedTables) {
            LootTable table = lootData.getLootTable(tableId);
            for (long seed = 1; seed <= 300; seed++) {
                helper.assertTrue(table.getRandomItems(params, seed).stream()
                                .noneMatch(stack -> stack.is(ZSSRegistries.getItem("small_key"))),
                        "Small Key leaked into chest loot table " + tableId);
            }
        }
        helper.succeed();
    }

    private static String[] themedItems(DungeonType type) {
        return switch(type) {
            case DESERT -> new String[]{"boomerang","hover_boots","hookshot_extender","gibdo_mask","fire_rod"};
            case EARTH -> new String[]{"pegasus_boots","wooden_hammer","blast_mask","claw_upgrade","broken_sword"};
            case FIRE -> new String[]{"skeleton_key","hero_bow","multi_hook_upgrade","majora_mask","goron_tunic_chestplate"};
            case FOREST -> new String[]{"deku_leaf","hero_bow","hookshot","hawkeye_mask","whip","tornado_rod"};
            case ICE -> new String[]{"boomerang","hover_boots","silver_gauntlets","giants_mask","ice_rod"};
            case WATER -> new String[]{"heavy_boots","stone_mask","slingshot","zora_tunic_chestplate"};
            case END -> new String[]{"rubber_boots","wooden_hammer","hero_bow","goddess_harp"};
        };
    }
}
