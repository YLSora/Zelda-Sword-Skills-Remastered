package zeldaswordskills_remastered.data;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.common.data.GlobalLootModifierProvider;
import net.minecraftforge.common.loot.LootTableIdCondition;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.loot.AddTableLootModifier;

import java.util.LinkedHashMap;
import java.util.Map;

public final class VanillaLootModifierProvider extends GlobalLootModifierProvider {
    public VanillaLootModifierProvider(PackOutput output) { super(output, ZeldaSwordSkills_Remastered.MOD_ID); }

    @Override
    protected void start() {
        Map<ResourceLocation, ResourceLocation> targets = new LinkedHashMap<>();
        ResourceLocation common = DungeonLootTables.id("chests/inject/vanilla_common");
        targets.put(BuiltInLootTables.ABANDONED_MINESHAFT, common);
        targets.put(BuiltInLootTables.DESERT_PYRAMID, common);
        targets.put(BuiltInLootTables.JUNGLE_TEMPLE, common);
        targets.put(BuiltInLootTables.STRONGHOLD_CORRIDOR, common);
        targets.put(BuiltInLootTables.STRONGHOLD_CROSSING, common);
        targets.put(BuiltInLootTables.SIMPLE_DUNGEON, common);
        targets.put(BuiltInLootTables.STRONGHOLD_LIBRARY, DungeonLootTables.id("chests/inject/stronghold_library"));
        targets.put(BuiltInLootTables.VILLAGE_WEAPONSMITH, DungeonLootTables.id("chests/inject/village_blacksmith"));
        targets.put(BuiltInLootTables.SPAWN_BONUS_CHEST, DungeonLootTables.id("chests/inject/bonus_chest"));
        for (String grass : new String[]{"grass", "tall_grass"}) {
            targets.put(ResourceLocation.fromNamespaceAndPath("minecraft", "blocks/" + grass),
                    DungeonLootTables.id("blocks/inject/" + grass + "_heart"));
        }
        targets.forEach((target, addition) -> add(target.getPath().replace('/', '_'), new AddTableLootModifier(
                new LootItemCondition[]{LootTableIdCondition.builder(target).build()}, addition)));

        // One extra key roll per chest, about 2–3 percentage points above the vanilla 1.20.1
        // golden apple chance. Adventure chests without apples use the simple dungeon rate.
        LootItemCondition smallKey = AnyOfCondition.anyOf(
                keyRoll(.31F, BuiltInLootTables.ABANDONED_MINESHAFT),
                keyRoll(.26F, BuiltInLootTables.DESERT_PYRAMID),
                keyRoll(.24F, BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.WOODLAND_MANSION,
                        BuiltInLootTables.JUNGLE_TEMPLE, BuiltInLootTables.STRONGHOLD_CROSSING,
                        BuiltInLootTables.STRONGHOLD_LIBRARY, BuiltInLootTables.ANCIENT_CITY,
                        BuiltInLootTables.ANCIENT_CITY_ICE_BOX, BuiltInLootTables.NETHER_BRIDGE,
                        BuiltInLootTables.BASTION_BRIDGE, BuiltInLootTables.BASTION_TREASURE,
                        BuiltInLootTables.END_CITY_TREASURE, BuiltInLootTables.PILLAGER_OUTPOST,
                        BuiltInLootTables.UNDERWATER_RUIN_SMALL),
                keyRoll(.23F, BuiltInLootTables.RUINED_PORTAL),
                keyRoll(.12F, BuiltInLootTables.BASTION_OTHER, BuiltInLootTables.BASTION_HOGLIN_STABLE),
                keyRoll(.07F, BuiltInLootTables.UNDERWATER_RUIN_BIG),
                keyRoll(.05F, BuiltInLootTables.STRONGHOLD_CORRIDOR)).build();
        add("chests_small_key", new AddTableLootModifier(new LootItemCondition[]{smallKey}, DungeonLootTables.VANILLA_SMALL_KEY));
    }

    private static LootItemCondition.Builder keyRoll(float chance, ResourceLocation... tables) {
        var matches = AnyOfCondition.anyOf();
        for (ResourceLocation table : tables) matches.or(LootTableIdCondition.builder(table));
        return matches.and(LootItemRandomChanceCondition.randomChance(chance));
    }
}
