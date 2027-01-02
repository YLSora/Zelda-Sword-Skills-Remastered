package zeldaswordskills_remastered.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.utils.UnmodifiableConfigWrapper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.IConfigSpec;

import java.util.EnumMap;
import java.util.LinkedHashMap;

public final class ZSSConfig {
    public static final ServerSpec SERVER_SPEC;
    public static final Server SERVER;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        SERVER = new Server(builder);
        SERVER_SPEC = new ServerSpec(builder.build());
        builder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(builder);
        CLIENT_SPEC = builder.build();
    }

    private ZSSConfig() {
    }

    /** Split old starting kits before Forge removes unknown keys and inserts defaults. */
    public static final class ServerSpec extends UnmodifiableConfigWrapper<ForgeConfigSpec> implements IConfigSpec<ServerSpec> {
        private ServerSpec(ForgeConfigSpec delegate) { super(delegate); }

        private static void migrateStartingKit(CommentedConfig file) {
            if (file == null || !(file.get("player") instanceof CommentedConfig player)
                    || !(player.get("giveStartingItems") instanceof Boolean enabled)) return;
            player.add("giveLinksHouse", enabled);
            player.add("giveBasicSwordOrb", enabled);
            player.remove("giveStartingItems");
        }

        @Override public void acceptConfig(CommentedConfig file) {
            migrateStartingKit(file);
            config.acceptConfig(file);
        }

        @Override public int correct(CommentedConfig file) {
            migrateStartingKit(file);
            return config.correct(file);
        }

        @Override public boolean isCorrect(CommentedConfig file) { return config.isCorrect(file); }
        @Override public boolean isCorrecting() { return config.isCorrecting(); }
        @Override public void afterReload() { config.afterReload(); }
        public boolean isLoaded() { return config.isLoaded(); }
        public void setConfig(CommentedConfig file) { acceptConfig(file); }
    }

    public static final class Client {
        public final ForgeConfigSpec.EnumValue<MagicBarDisplayMode> magicBarDisplayMode;
        public final ForgeConfigSpec.EnumValue<MagicBarTextMode> magicBarTextMode;
        public final ForgeConfigSpec.EnumValue<MagicBarPosition> magicBarPosition;
        public final ForgeConfigSpec.DoubleValue magicBarCustomX;
        public final ForgeConfigSpec.DoubleValue magicBarCustomY;
        public final ForgeConfigSpec.DoubleValue magicBarScale;
        public final ForgeConfigSpec.BooleanValue naviMovingLight;
        public final ForgeConfigSpec.BooleanValue naviSilent;
        public final ForgeConfigSpec.BooleanValue replacePickupSounds;
        public final ForgeConfigSpec.BooleanValue renameEmeralds;

        private Client(ForgeConfigSpec.Builder builder) {
            builder.push("hud");
            magicBarDisplayMode = builder.comment("Magic bar HUD visibility: ALWAYS, SNEAK_ONLY (visible only while sneaking), or HIDDEN.")
                    .defineEnum("magicBarDisplayMode", MagicBarDisplayMode.ALWAYS);
            magicBarTextMode = builder.comment("Magic value text placement: BELOW or ABOVE the bar.")
                    .defineEnum("magicBarTextMode", MagicBarTextMode.BELOW);
            magicBarPosition = builder.comment("Magic bar HUD placement preset, or CUSTOM to use the custom screen position.")
                    .defineEnum("magicBarPosition", MagicBarPosition.TOP_LEFT);
            magicBarCustomX = builder.comment("Horizontal custom magic bar position ratio (0.0 = left edge, 1.0 = right edge). Used when magicBarPosition is CUSTOM.")
                    .defineInRange("magicBarCustomX", 0.02D, 0.0D, 1.0D);
            magicBarCustomY = builder.comment("Vertical custom magic bar position ratio (0.0 = top edge, 1.0 = bottom edge). Used when magicBarPosition is CUSTOM.")
                    .defineInRange("magicBarCustomY", 0.02D, 0.0D, 1.0D);
            magicBarScale = builder.comment("Display scale multiplier for the magic bar HUD (0.5 to 2.5).")
                    .defineInRange("magicBarScale", 1.0D, 0.5D, 2.5D);
            builder.pop();
            builder.push("player");
            naviMovingLight = builder.comment("Show Navi's moving light locally, without changing server lighting.")
                    .define("naviMovingLight", true);
            naviSilent = builder.comment("Silence Navi's voice and interaction sounds on this client.")
                    .define("naviSilent", false);
            replacePickupSounds = builder.comment("Replace item pickup sounds with the ZeldaSwordSkills_Remastered pickup sounds on this client.")
                    .define("replacePickupSounds", true);
            renameEmeralds = builder.comment("Display emeralds as Rupees on this client. Custom item names take precedence.")
                    .define("renameEmeralds", true);
            builder.pop();
        }
    }

    public static final class Server {
        public final ForgeConfigSpec.DoubleValue startingMagic;
        public final ForgeConfigSpec.DoubleValue maximumMagic;
        public final ForgeConfigSpec.BooleanValue resetSkillsOnDeath;
        public final ForgeConfigSpec.BooleanValue giveLinksHouse;
        public final ForgeConfigSpec.BooleanValue giveBasicSwordOrb;
        public final ForgeConfigSpec.BooleanValue naturalMonsterSpawning;
        public final ForgeConfigSpec.BooleanValue canTargetPlayers;
        public final ForgeConfigSpec.IntValue intentsPerSecond;
        public final ForgeConfigSpec.IntValue maximumHeartContainers;
        public final ForgeConfigSpec.BooleanValue flashAssaultCanRemovePlayerArmor;
        public final ForgeConfigSpec.BooleanValue generateStructures;
        public final ForgeConfigSpec.BooleanValue generateRoyalCastle;
        public final EnumMap<StructureRate, ForgeConfigSpec.ConfigValue<Number>> structureMultipliers =
                new EnumMap<>(StructureRate.class);
        public final LinkedHashMap<String, ForgeConfigSpec.ConfigValue<Number>> featureMultipliers = new LinkedHashMap<>();
        public final LinkedHashMap<String, ForgeConfigSpec.ConfigValue<Number>> mobMultipliers = new LinkedHashMap<>();
        public final ForgeConfigSpec.BooleanValue allowJarsInWater;
        public final ForgeConfigSpec.IntValue maxJarsPerCluster;
        public final ForgeConfigSpec.IntValue darknutGraceDays;
        public final ForgeConfigSpec.IntValue wizzrobeGraceDays;
        public final ForgeConfigSpec.BooleanValue masterMode;
        public final ForgeConfigSpec.BooleanValue generateZssLoot;

        private Server(ForgeConfigSpec.Builder builder) {
            builder.push("player");
            startingMagic = builder.comment("Magic available to a new player.")
                    .defineInRange("startingMagic", 50.0D, 0.0D, 1000.0D);
            maximumMagic = builder.comment("Maximum magic capacity a player can obtain.")
                    .defineInRange("maximumMagic", 200.0D, 50.0D, 1000.0D);
            resetSkillsOnDeath = builder.comment("Reset learned sword skills on death, independently of keepInventory. Heart Containers and other progression are retained.")
                    .define("resetSkillsOnDeath", false);
            giveLinksHouse = builder.comment("Give Link's House once when a player first joins this world.")
                    .define("giveLinksHouse", true);
            giveBasicSwordOrb = builder.comment("Give one Basic Sword Skill Orb once when a player first joins this world.")
                    .define("giveBasicSwordOrb", true);
            canTargetPlayers = builder.comment("Allow lock-on targeting of other players.")
                    .define("canTargetPlayers", false);
            maximumHeartContainers = builder.comment("Maximum number of Heart Containers a player can obtain.")
                    .defineInRange("maximumHeartContainers", 20, 5, 100);
            flashAssaultCanRemovePlayerArmor = builder.comment("Allow Flash Assault to remove another player's chest armor.")
                    .define("flashAssaultCanRemovePlayerArmor", false);
            builder.pop();

            builder.push("worldgen");
            generateStructures = builder.comment("Generate Zelda temples, fairy pools, fairy roots, puzzle chambers and the unique royal castle in newly generated chunks.")
                    .define("generateStructures", true);
            generateRoyalCastle = builder.comment("Allow the unique royal castle and its underground crypt.")
                    .define("generateRoyalCastle", true);
            builder.comment("Structure generation multipliers for new chunks. Reopen the world after editing.",
                    "0.0 disables a structure, 1.0 keeps its normal rate. Terrain and biome checks still apply.",
                    "Allowed values: " + StructureRate.STEPS)
                    .push("multipliers");
            for (StructureRate rate : StructureRate.values()) {
                structureMultipliers.put(rate, builder.<Number>define(rate.id(), 1.0D, StructureRate::isValid));
            }
            builder.pop();
            builder.pop();

            builder.push("smallFeatures");
            allowJarsInWater = builder.comment("Allow naturally generated ceramic jars in water.")
                    .define("allowJarsInWater", false);
            maxJarsPerCluster = builder.comment("Maximum number of naturally generated ceramic jars in each cluster.")
                    .defineInRange("maxJarsPerCluster", 4, 1, 20);
            defineRates(builder, featureMultipliers, "surface_jars", "underground_jars", "nether_jars",
                    "surface_bomb_flowers", "underground_bomb_flowers", "gossip_stone", "song_pillar");
            builder.pop();

            builder.push("naturalSpawns");
            darknutGraceDays = builder.comment("Days before Darknuts can spawn naturally. Zero disables the delay.")
                    .defineInRange("darknutGraceDays", 0, 0, 30);
            wizzrobeGraceDays = builder.comment("Days before Wizzrobes can spawn naturally. Zero disables the delay.")
                    .defineInRange("wizzrobeGraceDays", 0, 0, 30);
            defineRates(builder, mobMultipliers,
                    "chu", "chu_green", "chu_blue", "chu_yellow", "baba_deku", "baba_fire", "baba_withered",
                    "octorok", "octorok_bomb", "skulltula", "skulltula_gold", "fairy",
                    "keese", "keese_fire", "keese_ice", "keese_thunder", "keese_cursed", "darknut", "darknut_mighty",
                    "wizzrobe", "wizzrobe_ice", "wizzrobe_lightning", "wizzrobe_wind");
            builder.pop();

            builder.push("gameplay");
            naturalMonsterSpawning = builder.comment("Allow natural ZSS monster spawning. Also requires doMobSpawning; does not affect dungeon encounters or explicit summons.")
                    .define("naturalMonsterSpawning", true);
            masterMode = builder.comment("Enable Master Mode: five base hearts, double enemy health and damage, enemy health regeneration, no dropped Small Hearts, and no natural magic regeneration.")
                    .define("masterMode", false);
            generateZssLoot = builder.comment("Generate ZeldaSwordSkills_Remastered loot in injected vanilla loot tables.")
                    .define("generateZssLoot", true);
            builder.pop();

            builder.push("network");
            intentsPerSecond = builder.comment("Maximum accepted gameplay intent packets per player per second.")
                    .defineInRange("intentsPerSecond", 10, 1, 20);
            builder.pop();
        }

        private static void defineRates(ForgeConfigSpec.Builder builder,
                                        LinkedHashMap<String, ForgeConfigSpec.ConfigValue<Number>> target,
                                        String... ids) {
            builder.comment("0.0 disables natural generation. 1.0 preserves the normal rate.",
                    "Allowed values: " + StructureRate.STEPS).push("multipliers");
            for (String id : ids) target.put(id, builder.<Number>define(id, 1.0D, StructureRate::isValid));
            builder.pop();
        }
    }
}
