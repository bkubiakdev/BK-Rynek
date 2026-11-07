package pl.bkubiak.bkrynek.client.config;

import net.fabricmc.loader.api.FabricLoader;
import pl.bkubiak.bkrynek.core.config.CoreConfigLoader;
import pl.bkubiak.bkrynek.core.config.ServersConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigLoader {
    private static final Path MOD_CONFIG_DIR;

    static {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        MOD_CONFIG_DIR = configDir.resolve("BK-Mods").resolve("BK-Rynek");
        try {
            if (!Files.exists(MOD_CONFIG_DIR)) {
                Files.createDirectories(MOD_CONFIG_DIR);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static pl.bkubiak.bkrynek.market.ProfileStore profiles() { return new pl.bkubiak.bkrynek.market.ProfileStore(MOD_CONFIG_DIR); }
    public static Path directory() { return MOD_CONFIG_DIR; }

    public static ServersConfig loadConfig() {
        ServersConfig config = CoreConfigLoader.loadConfig(MOD_CONFIG_DIR);
        try { profiles().loadInto(config); if(pl.bkubiak.bkrynek.market.BundledProfiles.install(profiles(),config)) CoreConfigLoader.saveAllConfigs(config,MOD_CONFIG_DIR); }
        catch (Exception e) { throw new IllegalStateException("Nie można wczytać profili AutoMarket; oryginały zachowane", e); }
        CoreConfigLoader.beforeSave = ConfigLoader::saveProfiles;
        return config;
    }

    private static void saveProfiles(ServersConfig config) {
        try { for (var profile : config.servers) profiles().save(profile); }
        catch (Exception e) { throw new IllegalStateException("Nie zapisano profilu AutoMarket", e); }
    }
    public static void saveAllConfigs(ServersConfig config) {
        CoreConfigLoader.saveAllConfigs(config, MOD_CONFIG_DIR);
    }
}
