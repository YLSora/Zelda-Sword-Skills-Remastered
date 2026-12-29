package zeldaswordskills_remastered.client;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import zeldaswordskills_remastered.config.StructureRate;
import zeldaswordskills_remastered.config.ZSSConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;

/** An editable copy. The title screen edits Forge's new-world template, never a remote server. */
public final class StructureSettings {
    public boolean enabled, castle;
    public final EnumMap<StructureRate, Double> rates = new EnumMap<>(StructureRate.class);

    public void reset() {
        enabled = castle = true;
        for (var rate : StructureRate.values()) rates.put(rate, 1.0);
    }

    private static ModConfig serverConfig() {
        return ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER).stream()
                .filter(config -> config.getSpec() == ZSSConfig.SERVER_SPEC).findFirst().orElseThrow();
    }

    private static Path template() {
        return FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(serverConfig().getFileName());
    }

    public static StructureSettings load() {
        StructureSettings settings = new StructureSettings();
        Minecraft game = Minecraft.getInstance();
        if (game.hasSingleplayerServer() || game.level != null || game.getConnection() != null) {
            settings.enabled = ZSSConfig.SERVER.generateStructures.get();
            settings.castle = ZSSConfig.SERVER.generateRoyalCastle.get();
            for (var rate : StructureRate.values()) settings.rates.put(rate, rate.multiplier());
        } else {
            settings.reset();
            Path path = template();
            if (Files.isRegularFile(path)) {
                try (var file = CommentedFileConfig.of(path)) {
                    file.load();
                    settings.read(file);
                }
            }
        }
        return settings;
    }

    private void read(CommentedConfig file) {
        enabled = file.getOrElse("worldgen.generateStructures", true);
        castle = file.getOrElse("worldgen.generateRoyalCastle", true);
        for (var rate : StructureRate.values()) {
            Object value = file.get("worldgen.multipliers." + rate.id());
            if (StructureRate.isValid(value)) rates.put(rate, ((Number) value).doubleValue());
        }
    }

    private void write(CommentedConfig file) {
        // Edit the nested table so Forge keeps the comments and saves all changes together.
        CommentedConfig worldgen = file.get("worldgen");
        if (worldgen == null) {
            worldgen = file.createSubConfig();
            file.set("worldgen", worldgen);
        }
        worldgen.set("generateStructures", enabled);
        worldgen.set("generateRoyalCastle", castle);
        for (var rate : StructureRate.values()) worldgen.set("multipliers." + rate.id(), rates.get(rate));
    }

    public void save() {
        Minecraft game = Minecraft.getInstance();
        var server = game.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                var config = serverConfig();
                write(config.getConfigData());
                config.save();
                ZSSConfig.SERVER_SPEC.afterReload();
            });
        } else if (game.level == null && game.getConnection() == null) {
            Path path = template();
            try (var file = CommentedFileConfig.builder(path).sync().build()) {
                if (Files.isRegularFile(path)) file.load();
                write(file);
                ZSSConfig.SERVER_SPEC.correct(file);
                file.save();
            }
        }
    }
}
