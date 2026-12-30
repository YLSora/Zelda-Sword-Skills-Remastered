package zeldaswordskills_remastered.client;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import zeldaswordskills_remastered.config.ZSSConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One page's unsaved values. Saving or resetting a page leaves the others alone. */
public final class ServerSettings {
    public enum Page {
        STRUCTURES, FEATURES, MOBS, GEAR
    }

    public final Map<String, ConfigValue<Number>> rates = new LinkedHashMap<>();
    private final List<ConfigValue<?>> fields = new ArrayList<>();
    private final CommentedConfig values = CommentedConfig.inMemory();

    public ServerSettings(Page page) {
        var server = ZSSConfig.SERVER;
        switch (page) {
            case STRUCTURES -> {
                fields.add(server.generateStructures);
                fields.add(server.generateRoyalCastle);
                server.structureMultipliers.forEach((rate, option) -> rates.put(rate.id(), option));
            }
            case FEATURES -> {
                fields.add(server.allowJarsInWater);
                fields.add(server.maxJarsPerCluster);
                rates.putAll(server.featureMultipliers);
            }
            case MOBS -> {
                fields.add(server.naturalMonsterSpawning);
                fields.add(server.darknutGraceDays);
                fields.add(server.wizzrobeGraceDays);
                rates.putAll(server.mobMultipliers);
            }
            case GEAR -> {
                fields.add(server.giveLinksHouse);
                fields.add(server.giveBasicSwordOrb);
            }
        }
        fields.addAll(rates.values());
        reset();
    }

    public <T> T get(ConfigValue<T> field) { return values.get(field.getPath()); }
    public <T> void set(ConfigValue<T> field, T value) { values.set(field.getPath(), value); }

    public void reset() {
        for (var field : fields) values.set(field.getPath(), field.getDefault());
    }

    private static ModConfig serverConfig() {
        return ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER).stream()
                .filter(config -> config.getSpec() == ZSSConfig.SERVER_SPEC).findFirst().orElseThrow();
    }

    private static Path template() {
        return FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(serverConfig().getFileName());
    }

    public void load(boolean inWorld) {
        if (inWorld) {
            for (var field : fields) values.set(field.getPath(), field.get());
        } else {
            Path path = template();
            if (!Files.isRegularFile(path)) return;
            try (var file = CommentedFileConfig.of(path)) {
                file.load();
                ZSSConfig.SERVER_SPEC.correct(file);
                for (var field : fields) values.set(field.getPath(), file.get(field.getPath()));
            }
        }
    }

    private void write(CommentedConfig file) {
        // Update nested sections to preserve comments and avoid one autosave per slider.
        for (var field : fields) {
            var path = field.getPath();
            CommentedConfig section = file.get(path.get(0));
            section.set(path.subList(1, path.size()), values.get(path));
        }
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
                ZSSConfig.SERVER_SPEC.correct(file);
                write(file);
                file.save();
            }
        }
    }
}
