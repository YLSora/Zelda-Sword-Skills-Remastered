package zeldaswordskills_remastered.data;

import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetNbtFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.registry.MusicDiscCatalog;
import zeldaswordskills_remastered.registry.ZSSContentIds;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.worldgen.DungeonType;

import java.util.function.BiConsumer;

/** Datapack replacement for DungeonLootLists, respecting questline exclusivity and dimension progression tiers. */
public final class DungeonLootTables implements LootTableSubProvider {
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ZeldaSwordSkills_Remastered.MOD_ID, path);
    }

    public static ResourceLocation temple(DungeonType type, boolean reward) {
        return id("chests/temples/" + type.getSerializedName() + (reward ? "_reward" : "_extra"));
    }

    public static final ResourceLocation JAR = id("chests/ceramic_jar");
    public static final ResourceLocation FAIRY_POOL = id("chests/fairy_pool");
    public static final ResourceLocation FAIRY_ROOT = id("chests/fairy_root");
    public static final ResourceLocation VANILLA_SMALL_KEY = id("chests/inject/small_key");
    public static final ResourceLocation PUZZLE_BONUS_CACHE = id("chests/puzzle_chambers/bonus_cache");
    public static final ResourceLocation STRENGTH_TITAN_VAULT = id("chests/puzzle_chambers/strength_titan_vault");
    public static final ResourceLocation ROYAL_CRYPT = id("chests/puzzle_chambers/royal_crypt");

    public static ResourceLocation puzzleChamber(String themeId) {
        return id("chests/puzzle_chambers/" + themeId);
    }

    @Override
    public void generate(BiConsumer<ResourceLocation, LootTable.Builder> out) {
        LootPool.Builder musicDiscs = pool(1, 1);
        MusicDiscCatalog.DISCS.forEach(disc -> musicDiscs.add(item(disc.id())));
        out.accept(id("chests/pools/music_discs"), table(musicDiscs));

        out.accept(id("chests/pools/basic"), table(pool(4, 8,
                vanilla("apple", 1, 2, 3), vanilla("golden_apple", 1, 1, 1), vanilla("bread", 1, 2, 3),
                vanilla("bucket", 1, 1, 1), vanilla("compass", 1, 1, 2), vanilla("map", 1, 2, 2),
                vanilla("experience_bottle", 1, 5, 2), vanilla("name_tag", 1, 2, 2), vanilla("diamond", 1, 2, 1),
                vanilla("gold_ingot", 1, 2, 2), vanilla("iron_ingot", 1, 2, 3), vanilla("leather", 1, 3, 3),
                vanilla("glass_bottle", 1, 2, 3), vanilla("emerald", 2, 5, 5), vanilla("arrow", 3, 7, 5),
                vanilla("melon_seeds", 1, 3, 2), vanilla("pumpkin_seeds", 1, 3, 2), item("deku_nut", 1, 3, 2),
                item("standard_bomb", 1, 2, 5), item("bomb_bag"),
                item("red_potion", 1, 1, 3), item("green_potion"), item("deku_shield"), item("broken_sword"))));

        // General boss gear pool: excludes quest-exclusive rewards (ocarina_of_time, light_arrow, zeldas_letter)
        // and late-game/Nether-gated materials (master_ore, multi_hook_upgrade).
        out.accept(id("chests/pools/boss"), table(pool(1, 1,
                item("fire_arrow", 7, 15, 1), item("ice_arrow", 7, 15, 1), item("bomb_bag"),
                item("boomerang", 1, 1, 2),
                item("empty_spirit_crystal"), item("deku_leaf"), LootItem.lootTableItem(Items.ENCHANTED_GOLDEN_APPLE),
                item("wooden_hammer", 1, 1, 2), item("hero_bow", 1, 1, 2), item("hookshot", 1, 1, 2),
                item("blue_potion"), item("rocs_feather"), item("slingshot", 1, 1, 2), item("whip", 1, 1, 2))));

        // Locked chest pool: excludes quest-gated light_arrow so early chests never bypass the Light Arrow quest.
        out.accept(id("chests/pools/locked"), table(pool(1, 3,
                item("fire_arrow", 2, 5, 3), item("ice_arrow", 2, 5, 3),
                vanilla("golden_apple", 1, 2, 1), potion("strong_healing", 2), potion("healing", 2), item("bomb_bag", 1, 1, 3),
                item("blue_potion"), item("ordon_sword", 1, 1, 3),
                item("hero_tunic_boots"), item("hero_tunic_leggings"), item("hero_tunic_chestplate"), item("hero_tunic_helmet"))));

        out.accept(JAR, table(pool(1, 1, item("small_heart"), vanilla("emerald", 1, 1, 1),
                vanilla("arrow", 1, 1, 1), item("deku_nut"), item("throwing_rock"), item("standard_bomb"))));

        vanillaChestInjections(out);
        environmentPools(out);

        LootPool.Builder skills = pool(1, 1);
        ZSSContentIds.SKILL_ORDER.stream().filter(skill -> !skill.equals(ZSSContentIds.BONUS_HEART)
                        && !skill.equals(ZSSContentIds.SUPER_SPIN_ATTACK)
                        && !skill.equals(ZSSContentIds.CONTINUOUS_FLASH))
                .forEach(skill -> skills.add(chestSkill(skill)));
        out.accept(id("chests/pools/skills"), table(skills));

        // Complete key pool preserved for registry verification, while actual structures draw from tiered pools
        // so Forest Temple Big Key remains exclusive to Princess Zelda's three-pendant questline.
        LootPool.Builder keys = pool(1, 1);
        for (DungeonType type : DungeonType.values()) keys.add(tagged("big_key", "dungeon", type.id().toString()));
        out.accept(id("chests/pools/big_keys"), table(keys));

        LootPool.Builder overworldKeys = pool(1, 1);
        for (DungeonType type : new DungeonType[]{DungeonType.WATER, DungeonType.DESERT, DungeonType.ICE}) {
            overworldKeys.add(tagged("big_key", "dungeon", type.id().toString()));
        }
        out.accept(id("chests/pools/big_keys_overworld"), table(overworldKeys));

        LootPool.Builder netherKeys = pool(1, 1);
        for (DungeonType type : new DungeonType[]{DungeonType.EARTH, DungeonType.FIRE, DungeonType.END}) {
            netherKeys.add(tagged("big_key", "dungeon", type.id().toString()));
        }
        out.accept(id("chests/pools/big_keys_nether"), table(netherKeys));

        for (DungeonType type : DungeonType.values()) {
            String environment = switch (type) {
                case FIRE -> "nether";
                case WATER -> "ocean";
                case EARTH -> "mountain";
                default -> "land";
            };
            float rewardKeyChance = switch (type) {
                case FIRE -> .30F;
                case END -> .25F;
                case EARTH -> .10F;
                default -> .05F;
            };
            LootTable.Builder reward = dungeonReward(environment).withPool(skeletonKey(rewardKeyChance))
                    .withPool(reference("boss").setRolls(UniformGenerator.between(1, 2)));
            String pendant = switch (type) {
                case DESERT -> "pendant_courage";
                case ICE -> "pendant_power";
                case WATER -> "pendant_wisdom";
                default -> null;
            };
            if (pendant != null) reward.withPool(pool(1, 1, item(pendant)));
            var theme = themed(type);
            out.accept(id("chests/pools/" + type.getSerializedName()), table(pool(1, 1, theme)));
            // Each themed item gets 4% per chest, except the 5% Fire and Water rewards.
            int percentPerItem = type == DungeonType.FIRE || type == DungeonType.WATER ? 5 : 4;
            float themeChance = theme.length * percentPerItem / 100F;
            reward.withPool(reference("skills").setRolls(UniformGenerator.between(1, 3)))
                    .withPool(reference(type.getSerializedName()).when(LootItemRandomChanceCondition.randomChance(themeChance)));
            if (type == DungeonType.FIRE) {
                reward.withPool(pool(1, 1, item("master_ore")).when(LootItemRandomChanceCondition.randomChance(.35F)));
            } else if (type == DungeonType.END) {
                reward.withPool(pool(1, 1, item("master_ore")).when(LootItemRandomChanceCondition.randomChance(.50F)));
            }
            out.accept(temple(type, true), reward);
            // Extra temple chests no longer hand out Skeleton Keys before defeating the boss.
            out.accept(temple(type, false), base(environment, true));
        }

        for (String environment : new String[]{"land", "mountain", "ocean", "nether", "lava"}) {
            boolean nether = environment.equals("nether") || environment.equals("lava");
            LootTable.Builder loot = base(environment, true)
                    .withPool(pool(1, 1, item("heart_piece")))
                    .withPool(reference("boss").when(LootItemRandomChanceCondition.randomChance(.25F)))
                    .withPool(reference(nether ? "big_keys_nether" : "big_keys_overworld")
                            .when(LootItemRandomChanceCondition.randomChance(.20F)));
            if (nether) {
                loot.withPool(skeletonKey(.10F));
            }
            out.accept(id("chests/" + (nether ? "fairy_root/" : "fairy_pool/") + environment), loot);
        }

        // Each chest grants one of four equally likely gate rewards in addition to its environment loot.
        String rewards = "chests/pools/fairy_rewards/";
        out.accept(id(rewards + "peg_wooden"), table(pool(1, 1, item("silver_gauntlets"))));
        out.accept(id(rewards + "light_block"), table(pool(1, 1, item("skull_hammer"))));
        out.accept(id(rewards + "time_block"), table(reference("boss")));
        out.accept(id(rewards + "peg_rusty"), table(pool(1, 1, item("golden_gauntlets"))));
        out.accept(id(rewards + "heavy_block"), table(reference("boss")));
        out.accept(id(rewards + "quake_stone"), table(pool(1, 1, item("master_ore"))));
        out.accept(id(rewards + "door_locked"), table(pool(1, 1, item("magic_container"))));

        LootPool.Builder poolRewards = pool(1, 1);
        for (String environment : new String[]{"land", "mountain", "ocean"}) {
            poolRewards.add(LootTableReference.lootTableReference(id("chests/fairy_pool/" + environment)));
        }
        LootPool.Builder overworldGateRewards = pool(1, 1);
        for (String gate : new String[]{"peg_wooden", "light_block", "time_block", "door_locked"}) {
            overworldGateRewards.add(LootTableReference.lootTableReference(id(rewards + gate)));
        }
        out.accept(FAIRY_POOL, table(poolRewards).withPool(overworldGateRewards));

        LootPool.Builder netherGateRewards = pool(1, 1);
        for (String gate : new String[]{"peg_rusty", "heavy_block", "quake_stone", "door_locked"}) {
            netherGateRewards.add(LootTableReference.lootTableReference(id(rewards + gate)));
        }
        out.accept(FAIRY_ROOT, table(pool(1, 1,
                LootTableReference.lootTableReference(id("chests/fairy_root/nether")),
                LootTableReference.lootTableReference(id("chests/fairy_root/lava")))).withPool(netherGateRewards));

        puzzleChamberLootTables(out);
    }

    private static void puzzleChamberLootTables(BiConsumer<ResourceLocation, LootTable.Builder> out) {
        // Bomb Chamber (Overworld): early-to-mid demolition rewards
        out.accept(puzzleChamber("bomb_chamber"), chamberReward("land")
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 2, item("standard_bomb", 2, 5, 4), item("bomb_bag", 1, 1, 2),
                        item("red_potion", 1, 1, 2), item("deku_nut", 2, 4, 2)))
                .withPool(reference("boss").when(LootItemRandomChanceCondition.randomChance(.45F)))
                .withPool(reference("skills").when(LootItemRandomChanceCondition.randomChance(.55F))));

        // Time Corridor (Overworld): Song of Time rewards (no Overworld skeleton_key flood)
        out.accept(puzzleChamber("time_corridor"), dungeonReward("land")
                .withPool(pool(1, 1, item("hylian_shield")).when(LootItemRandomChanceCondition.randomChance(.20F)))
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 1, item("magic_container", 1, 1, 2), item("blue_potion", 1, 1, 3),
                        item("purple_potion"), item("large_magic_jar", 1, 2, 3))
                        .when(LootItemRandomChanceCondition.randomChance(.90F)))
                .withPool(reference("boss"))
                .withPool(reference("skills").setRolls(UniformGenerator.between(1, 2))));

        // Strength Trial (Overworld): strictly Overworld martial tier (Silver Gauntlets & Skull Hammer;
        // Golden Gauntlets & Megaton Hammer are reserved for Nether progression!)
        out.accept(puzzleChamber("strength_trial"), chamberReward("mountain")
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 1, item("silver_gauntlets", 1, 1, 3), item("skull_hammer", 1, 1, 3),
                        item("pegasus_boots", 1, 1, 1), item("heavy_boots", 1, 1, 1)))
                .withPool(reference("boss"))
                .withPool(reference("skills").when(LootItemRandomChanceCondition.randomChance(.75F))));

        // Strength Trial Post-Game Titan Return Vault (behind the single HEAVY_BLOCK seal beside B3 finish):
        // guarantees Master Ore + Heart Piece + high-tier martial/magic bonuses + 1-2 Skill Orbs
        out.accept(STRENGTH_TITAN_VAULT, table(musicDiscPool())
                .withPool(pool(1, 1, item("master_ore")))
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 1, item("magic_container", 1, 1, 3),
                        LootItem.lootTableItem(Items.ENCHANTED_GOLDEN_APPLE).setWeight(1),
                        item("blue_potion", 1, 1, 2), vanilla("diamond", 3, 6, 2), vanilla("emerald", 8, 16, 2))
                        .when(LootItemRandomChanceCondition.randomChance(10F / 12F)))
                .withPool(reference("skills").setRolls(UniformGenerator.between(1, 2))));

        // Grapple Sanctum (Nether): hookshot upgrade components & aerial mobility (no pre-upgraded magic_whip)
        out.accept(puzzleChamber("grapple_sanctum"), chamberReward("nether")
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 1, item("hookshot_extender", 1, 1, 3), item("claw_upgrade", 1, 1, 2),
                        item("multi_hook_upgrade", 1, 1, 2), item("magic_container", 1, 1, 2),
                        item("hover_boots", 1, 1, 2), item("rocs_feather", 1, 1, 2)))
                .withPool(reference("boss"))
                .withPool(reference("skills").setRolls(UniformGenerator.between(1, 2)))
                .withPool(skeletonKey(.15F)));

        // Magma Vault (Nether): peak Nether reliquary granting Golden Gauntlets, Megaton Hammer & Master Ore
        out.accept(puzzleChamber("magma_vault"), chamberReward("lava")
                .withPool(pool(1, 1, item("heart_piece")))
                .withPool(pool(1, 1, item("master_ore", 1, 1, 2), item("magic_container", 1, 1, 2),
                        item("megaton_hammer", 1, 1, 2), item("golden_gauntlets", 1, 1, 2),
                        item("fire_rod", 1, 1, 2), item("goron_tunic_chestplate", 1, 1, 2)))
                .withPool(reference("boss").setRolls(UniformGenerator.between(1, 2)))
                .withPool(reference("skills").setRolls(UniformGenerator.between(1, 2)))
                .withPool(skeletonKey(.25F)));

        // Bonus hidden alcoves & invisible chests inside chambers (no Nether fire_bomb leaking into Overworld caches)
        out.accept(PUZZLE_BONUS_CACHE, table(musicDiscPool())
                .withPool(pool(2, 4, vanilla("emerald", 2, 5, 4), vanilla("diamond", 1, 2, 2),
                        vanilla("golden_apple", 1, 2, 2),
                        item("standard_bomb", 2, 4, 3), item("deku_nut", 2, 5, 2),
                        item("blue_potion", 1, 1, 2), item("large_magic_jar", 1, 2, 3)))
                .withPool(pool(1, 1, item("heart_piece")).when(LootItemRandomChanceCondition.randomChance(.50F)))
                .withPool(reference("skills").when(LootItemRandomChanceCondition.randomChance(.40F))));

        // Royal Crest Crypt beneath the unique once-per-world Royal Castle (no quest-breaking ocarina_of_time)
        out.accept(ROYAL_CRYPT, dungeonReward("land")
                .withPool(pool(1, 1, item("hylian_shield")))
                .withPool(pool(2, 2, item("heart_piece")))
                // As in the Time Corridor, 90% x 1/9 gives 10% without exceeding a chest's 27 slots.
                .withPool(pool(1, 1, item("master_ore", 1, 2, 3), item("magic_container", 1, 1, 3),
                        item("empty_spirit_crystal", 1, 1, 2), item("purple_potion"))
                        .when(LootItemRandomChanceCondition.randomChance(.90F)))
                .withPool(pool(1, 2, vanilla("golden_apple", 1, 2, 3),
                        LootItem.lootTableItem(Items.ENCHANTED_GOLDEN_APPLE).setWeight(1),
                        vanilla("diamond", 2, 5, 3), vanilla("emerald", 4, 9, 4)))
                .withPool(reference("boss").setRolls(UniformGenerator.between(2, 2)))
                .withPool(reference("skills").setRolls(UniformGenerator.between(2, 3)))
                .withPool(skeletonKey(.35F)));
    }

    private static void vanillaChestInjections(BiConsumer<ResourceLocation, LootTable.Builder> out) {
        out.accept(VANILLA_SMALL_KEY, table(pool(1, 1, item("small_key"))));
        LootPool.Builder common = pool(1, 1, item("standard_bomb", 1, 3, 1))
                .when(LootItemRandomChanceCondition.randomChance(.25F));
        LootTable.Builder commonTable = table(musicDiscPool()).withPool(common)
                .withPool(pool(1, 1, item("bomb_bag")).when(LootItemRandomChanceCondition.randomChance(.12F)))
                .withPool(pool(1, 1, item("heart_piece")).when(LootItemRandomChanceCondition.randomChance(.002F)));
        out.accept(id("chests/inject/vanilla_common"), commonTable);
        out.accept(id("chests/inject/stronghold_library"), table(referenceInjection("vanilla_common"))
                .withPool(pool(1, 1, item("book_of_mudora")).when(LootItemRandomChanceCondition.randomChance(.20F))));
        out.accept(id("chests/inject/village_blacksmith"), table(musicDiscPool())
                .withPool(pool(1, 1, item("book_of_mudora")).when(LootItemRandomChanceCondition.randomChance(.20F)))
                .withPool(pool(1, 1, item("standard_bomb", 1, 3, 1)).when(LootItemRandomChanceCondition.randomChance(.25F)))
                .withPool(pool(1, 1, item("bomb_bag")).when(LootItemRandomChanceCondition.randomChance(.12F))));
        out.accept(id("chests/inject/bonus_chest"), table(pool(1, 1, item("standard_bomb", 1, 3, 1))
                .when(LootItemRandomChanceCondition.randomChance(.25F))));
    }

    private static LootPool.Builder referenceInjection(String path) {
        return pool(1, 1, LootTableReference.lootTableReference(id("chests/inject/" + path)));
    }

    private static LootTable.Builder chamberReward(String environment) {
        return dungeonReward(environment).withPool(pool(1, 1, item("purple_potion"))
                .when(LootItemRandomChanceCondition.randomChance(.10F)));
    }

    private static LootTable.Builder dungeonReward(String environment) {
        return base(environment, true).withPool(pool(1, 1, item("magic_mirror"))
                .when(LootItemRandomChanceCondition.randomChance(.25F)));
    }

    private static LootTable.Builder base(String environment, boolean locked) {
        LootTable.Builder table = table(musicDiscPool()).withPool(reference("basic"));
        LootPool.Builder environmentPool = pool(0, 2, LootTableReference.lootTableReference(id("chests/pools/" + (environment.equals("nether") ? "land" : environment))));
        if (!locked) environmentPool.when(LootItemRandomChanceCondition.randomChance(.25F));
        table.withPool(environmentPool);
        if (environment.equals("nether") || environment.equals("lava")) table.withPool(reference("nether").setRolls(UniformGenerator.between(1, 2)));
        if (locked) table.withPool(reference("locked"));
        return table;
    }

    private static void environmentPools(BiConsumer<ResourceLocation, LootTable.Builder> out) {
        out.accept(id("chests/pools/land"), table(pool(1, 1, vanilla("diamond_horse_armor", 1, 1, 1), vanilla("golden_horse_armor", 1, 1, 1),
                vanilla("iron_horse_armor", 1, 1, 2), vanilla("saddle", 1, 1, 3), item("bomb_arrow", 2, 5, 3), item("standard_bomb", 1, 3, 5), item("broken_sword"), item("kokiri_sword"))));
        out.accept(id("chests/pools/mountain"), table(pool(1, 1, potion("strong_strength", 1), potion("strength", 3), vanilla("diamond", 1, 3, 3),
                item("bomb_arrow", 2, 5, 3), item("standard_bomb", 1, 2, 10), item("rocs_feather"), item("broken_sword"))));
        out.accept(id("chests/pools/nether"), table(pool(1, 1, vanilla("ghast_tear", 1, 2, 1), vanilla("nether_wart", 1, 2, 1), potion("fire_resistance", 2),
                vanilla("blaze_rod", 1, 3, 2), vanilla("fire_charge", 1, 3, 3), vanilla("magma_cream", 1, 3, 3), item("fire_bomb_arrow", 2, 5, 3), item("fire_bomb", 1, 2, 10))));
        out.accept(id("chests/pools/lava"), table(pool(1, 1, vanilla("nether_wart", 1, 2, 1), potion("fire_resistance", 2), vanilla("fire_charge", 1, 2, 3),
                item("fire_bomb_arrow", 2, 5, 3), item("fire_bomb", 1, 2, 10),
                item("goron_tunic_helmet"), item("goron_tunic_chestplate"), item("goron_tunic_leggings"), item("goron_tunic_boots"))));
        out.accept(id("chests/pools/ocean"), table(pool(1, 1, vanilla("fishing_rod", 1, 1, 1), vanilla("cod", 1, 2, 3), potion("water_breathing", 2),
                item("water_bomb_arrow", 2, 5, 3), item("water_bomb", 1, 2, 10), item("zora_tunic_helmet"), item("zora_tunic_chestplate"), item("zora_tunic_leggings"), item("zora_tunic_boots"))));
    }

    private static LootPoolSingletonContainer.Builder<?>[] themed(DungeonType type) {
        String[] items = switch (type) {
            case DESERT -> new String[]{"boomerang", "hover_boots", "hookshot_extender", "gibdo_mask", "fire_rod"};
            case EARTH -> new String[]{"pegasus_boots", "wooden_hammer", "blast_mask", "claw_upgrade", "broken_sword"};
            case FIRE -> new String[]{"hero_bow", "multi_hook_upgrade", "majora_mask", "goron_tunic_chestplate"};
            case FOREST -> new String[]{"deku_leaf", "hero_bow", "hookshot", "hawkeye_mask", "whip", "tornado_rod"};
            case ICE -> new String[]{"boomerang", "hover_boots", "silver_gauntlets", "giants_mask", "ice_rod"};
            case WATER -> new String[]{"heavy_boots", "stone_mask", "slingshot", "zora_tunic_chestplate"};
            case END -> new String[]{"rubber_boots", "wooden_hammer", "hero_bow", "goddess_harp"};
        };
        return java.util.Arrays.stream(items).map(DungeonLootTables::item).toArray(LootPoolSingletonContainer.Builder<?>[]::new);
    }

    private static LootPool.Builder skeletonKey(float chance) {
        return pool(1, 1, item("skeleton_key")).when(LootItemRandomChanceCondition.randomChance(chance));
    }

    private static LootItem.Builder item(String name) {
        return item(name, 1, 1, 1);
    }

    private static LootItem.Builder item(String name, int min, int max, int weight) {
        return LootItem.lootTableItem(ZSSRegistries.getItem(name)).setWeight(weight)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
    }

    private static LootItem.Builder vanilla(String name, int min, int max, int weight) {
        return LootItem.lootTableItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("minecraft", name)))
                .setWeight(weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
    }

    private static LootItem.Builder tagged(String item, String key, String value) {
        CompoundTag tag = new CompoundTag();
        tag.putString(key, value);
        return item(item).apply(SetNbtFunction.setTag(tag));
    }

    private static LootItem.Builder chestSkill(ResourceLocation skill) {
        CompoundTag tag = new CompoundTag();
        tag.putString(zeldaswordskills_remastered.item.ProgressionItem.SKILL_TAG, skill.toString());
        tag.putBoolean(zeldaswordskills_remastered.item.ProgressionItem.CHEST_SKILL_TAG, true);
        return item("skill_orb").apply(SetNbtFunction.setTag(tag));
    }

    private static LootItem.Builder potion(String potion, int weight) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Potion", "minecraft:" + potion);
        return LootItem.lootTableItem(Items.POTION).setWeight(weight).apply(SetNbtFunction.setTag(tag));
    }

    private static LootPool.Builder musicDiscPool() {
        return reference("music_discs").when(LootItemRandomChanceCondition.randomChance(.10F));
    }

    private static LootPool.Builder reference(String pool) {
        return pool(1, 1, LootTableReference.lootTableReference(id("chests/pools/" + pool)));
    }

    private static LootPool.Builder pool(int min, int max, LootPoolSingletonContainer.Builder<?>... entries) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(UniformGenerator.between(min, max));
        for (var entry : entries) pool.add(entry);
        return pool;
    }

    private static LootTable.Builder table(LootPool.Builder pool) {
        return LootTable.lootTable().withPool(pool);
    }
}
