package pl.bkubiak.bkrynek.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CoreConfigLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEFAULT_CONFIG_NAME = "bkrynek-config";
    private static final String SELECTED_CONFIG_FILE = "selected.txt";
    private static String activeConfigName = DEFAULT_CONFIG_NAME;
    private static Path lastModConfigDir = null;

    public static java.util.function.Consumer<ServersConfig> beforeSave = config -> {};

    private CoreConfigLoader() {
    }

    public static ServersConfig loadConfig(Path modConfigDir) {
        lastModConfigDir = modConfigDir;
        Path configDir = ensureConfigDir(modConfigDir);

        loadActiveConfigName(configDir);

        Path configFile = configDir.resolve(activeConfigName + ".json");
        ServersConfig config;
        if (!Files.exists(configFile)) {
            config = createDefaultConfig();
            saveAllConfigs(config, modConfigDir);
        } else {
            try (Reader reader = Files.newBufferedReader(configFile)) {
                config = GSON.fromJson(reader, ServersConfig.class);
                if (config == null) {
                    config = createDefaultConfig();
                }
                if (config.discordWebhookUrl == null) {
                    config.discordWebhookUrl = "";
                }
            } catch (IOException e) {
                e.printStackTrace();
                config = createDefaultConfig();
            }
        }

        for (ServerEntry entry : config.servers) {
            applyDefaults(entry);
        }
        return config;
    }

    private static void loadActiveConfigName(Path configDir) {
        Path selectedFile = configDir.resolve(SELECTED_CONFIG_FILE);
        if (Files.exists(selectedFile)) {
            try {
                String name = Files.readString(selectedFile).trim();
                if (!name.isEmpty()) {
                    activeConfigName = name;
                }
            } catch (IOException ignored) {
            }
        }
    }

    public static void setActiveConfigName(String name) {
        if (name == null || name.isEmpty())
            name = DEFAULT_CONFIG_NAME;
        activeConfigName = name;
        if (lastModConfigDir != null) {
            Path configDir = ensureConfigDir(lastModConfigDir);
            Path selectedFile = configDir.resolve(SELECTED_CONFIG_FILE);
            try {
                Files.writeString(selectedFile, name);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static String getActiveConfigName() {
        return activeConfigName;
    }

    public static void saveAllConfigs(ServersConfig config, Path modConfigDir) {
        beforeSave.accept(config);
        Path configDir = ensureConfigDir(modConfigDir);
        ServersConfig mainConfig = new ServersConfig();
        mainConfig.defaultProfile = config.defaultProfile;
        mainConfig.soundsEnabled = config.soundsEnabled;
        mainConfig.discordWebhookUrl = config.discordWebhookUrl;
        mainConfig.webhookBuyEnabled = config.webhookBuyEnabled;
        mainConfig.webhookSellEnabled = config.webhookSellEnabled;
        mainConfig.language = config.language;
        mainConfig.hudX = config.hudX;
        mainConfig.hudY = config.hudY;
        mainConfig.hud = config.hud;
        mainConfig.logX = config.logX;
        mainConfig.logY = config.logY;
        mainConfig.webhookListingEnabled = config.webhookListingEnabled;
        mainConfig.servers = config.servers;

        Path configFile = configDir.resolve(activeConfigName + ".json");
        try {pl.bkubiak.bkrynek.market.ProfileCodec.atomicWrite(configFile,GSON.toJson(mainConfig));}
        catch(IOException e){throw new IllegalStateException("Nie zapisano konfiguracji",e);}

    }

    private static Path ensureConfigDir(Path modConfigDir) {
        if (modConfigDir == null) {
            return null;
        }
        try {
            if (!Files.exists(modConfigDir)) {
                Files.createDirectories(modConfigDir);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return modConfigDir;
    }

    public static void saveFullConfigObject(ServersConfig config) {
        saveAllConfigs(config, lastModConfigDir);
    }

    public static void saveSnapshot(String name, ServersConfig config) throws IOException {
        if (lastModConfigDir == null || name.equals(activeConfigName))
            return;
        Path configDir = ensureConfigDir(lastModConfigDir);
        Path file = configDir.resolve(name + ".json");
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(config, writer);
        }
    }

    public static void deleteSnapshot(String name) throws IOException {
        if (lastModConfigDir == null || name.equals(DEFAULT_CONFIG_NAME))
            return;
        Path configDir = ensureConfigDir(lastModConfigDir);
        Path file = configDir.resolve(name + ".json");
        Files.deleteIfExists(file);

        if (name.equals(activeConfigName)) {
            setActiveConfigName(DEFAULT_CONFIG_NAME);
        }
    }

    public static List<String> listSnapshots() {
        List<String> snapshots = new ArrayList<>();
        if (lastModConfigDir == null)
            return snapshots;
        Path configDir = ensureConfigDir(lastModConfigDir);

        if (Files.exists(configDir.resolve(DEFAULT_CONFIG_NAME + ".json"))) {
            snapshots.add(DEFAULT_CONFIG_NAME);
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(configDir, "*.json")) {
            for (Path entry : stream) {
                String fileName = entry.getFileName().toString();
                String nameOnly = fileName.substring(0, fileName.lastIndexOf('.'));
                if (nameOnly.equals(DEFAULT_CONFIG_NAME))
                    continue;
                snapshots.add(nameOnly);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return snapshots;
    }

    public static ServersConfig loadFullConfig(String name) {
        if (lastModConfigDir == null)
            return null;
        Path configDir = ensureConfigDir(lastModConfigDir);
        Path file = configDir.resolve(name + ".json");
        if (!Files.exists(file))
            return null;

        try {
            String content = Files.readString(file);

            if (content.contains("\"servers\":")) {
                ServersConfig cfg = GSON.fromJson(content, ServersConfig.class);
                if (cfg != null) {

                    for (ServerEntry entry : cfg.servers) {
                        applyDefaults(entry);
                    }
                    return cfg;
                }
            }

            ServerEntry entry = GSON.fromJson(content, ServerEntry.class);
            if (entry != null) {
                ServersConfig sc = new ServersConfig();
                sc.servers.add(entry);
                sc.defaultProfile = entry.profileName != null ? entry.profileName : "default";
                sc.discordWebhookUrl = "";
                return sc;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static ServerEntry loadSnapshot(String name) {
        ServersConfig full = loadFullConfig(name);
        if (full != null && !full.servers.isEmpty()) {
            for (ServerEntry se : full.servers) {
                if (se.profileName != null && se.profileName.equalsIgnoreCase(full.defaultProfile))
                    return se;
            }
            return full.servers.get(0);
        }
        return null;
    }

    public static void saveConfigJson(String jsonContent) throws IOException {
        if (lastModConfigDir == null) {
            throw new IllegalStateException("Config directory not initialized yet!");
        }
        Path configDir = ensureConfigDir(lastModConfigDir);
        Path configFile = configDir.resolve(activeConfigName + ".json");
        Files.writeString(configFile, jsonContent, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static String getConfigJson() throws IOException {
        if (lastModConfigDir == null) {
            throw new IllegalStateException("Config directory not initialized yet!");
        }
        Path configDir = ensureConfigDir(lastModConfigDir);
        Path configFile = configDir.resolve(activeConfigName + ".json");
        if (!Files.exists(configFile)) {
            return "{}";
        }
        return Files.readString(configFile, java.nio.charset.StandardCharsets.UTF_8);
    }

    public static ServersConfig reloadConfig() {
        if (lastModConfigDir == null) {
            throw new IllegalStateException("Config directory not initialized yet!");
        }
        return loadConfig(lastModConfigDir);
    }

    public static String getDefaultConfigJson() {
        return GSON.toJson(createDefaultConfig());
    }

    public static ServersConfig createDefaultConfig() {
        return pl.bkubiak.bkrynek.market.BundledProfiles.createDefaultConfig();
    }

    private static void applyDefaults(ServerEntry entry) {
        if (entry.prices == null) {
            entry.prices = new ArrayList<>();
        }
        if (entry.loreRegex == null || entry.loreRegex.equals("Cena: (\\d+)")) {
            entry.loreRegex = "(?i).*Cena\\s*:?\\s*(?:\\$\\s*)?((?:\\d{1,3}(?:[\\s\\u00A0.,]\\d{3})*|\\d+)(?:mld|m|k)?)(?:\\s*\\$)?.*";
        }
        if (entry.highlightColor == null) {
            entry.highlightColor = "#00FF00";
        }
        if (entry.highlightColorStack == null) {
            entry.highlightColorStack = "#FF9900";
        }
        if (entry.miniAlarmSound == null) {
            entry.miniAlarmSound = "minecraft:ui.button.click";
        }
        if (entry.miniAlarmSoundStack == null) {
            entry.miniAlarmSoundStack = "minecraft:entity.player.levelup";
        }
        if (entry.marketCommands == null) {
            entry.marketCommands = new ArrayList<>();
        }
        if (entry.marketOpenDelayMs == null) {
            entry.marketOpenDelayMs = 1500;
        }
        if (entry.marketNextDelayMs == null) {
            entry.marketNextDelayMs = 800;
        }
        if (entry.marketCloseDelayMs == null) {
            entry.marketCloseDelayMs = 500;
        }
        if (entry.marketConfirmDelayMs == null) {
            entry.marketConfirmDelayMs = 100;
        }
        if (entry.marketActionDelayMs == null) {
            entry.marketActionDelayMs = 50;
        }
        if (entry.loreSellerRegex == null) {
            entry.loreSellerRegex = "";
        }
        if (entry.confirmItemName == null) {
            entry.confirmItemName = "";
        }
        if (entry.marketConfirmAttempts == null) {
            entry.marketConfirmAttempts = 1;
        }
        if (entry.autoRepair == null) {
            entry.autoRepair = false;
        }
        if (entry.repairCommand == null) {
            entry.repairCommand = "repair";
        }
    }
}
