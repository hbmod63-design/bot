package me.ghosthit.detector.data;

import me.ghosthit.detector.GhostHitDetector;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerDataManager {

    private final GhostHitDetector plugin;
    private final File file;

    private final Map<UUID, Integer> ghostHits = new HashMap<>();
    private final Map<UUID, Boolean> detectionEnabled = new HashMap<>();

    public PlayerDataManager(GhostHitDetector plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        ghostHits.clear();
        detectionEnabled.clear();

        if (!file.exists()) {
            return;
        }

        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);

        if (!data.isConfigurationSection("players")) {
            return;
        }

        for (String key : data.getConfigurationSection("players").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);

                ghostHits.put(uuid, data.getInt("players." + key + ".ghost-hits", 0));

                if (data.contains("players." + key + ".detection-enabled")) {
                    detectionEnabled.put(
                            uuid,
                            data.getBoolean("players." + key + ".detection-enabled")
                    );
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUID entries.
            }
        }
    }

    public void save() {
        YamlConfiguration data = new YamlConfiguration();

        for (Map.Entry<UUID, Integer> entry : ghostHits.entrySet()) {
            data.set("players." + entry.getKey() + ".ghost-hits", entry.getValue());
        }

        for (Map.Entry<UUID, Boolean> entry : detectionEnabled.entrySet()) {
            data.set("players." + entry.getKey() + ".detection-enabled", entry.getValue());
        }

        try {
            plugin.getDataFolder().mkdirs();
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save data.yml: " + exception.getMessage());
        }
    }

    public int getGhostHits(UUID uuid) {
        return ghostHits.getOrDefault(uuid, 0);
    }

    public int incrementGhostHits(UUID uuid) {
        int value = getGhostHits(uuid) + 1;
        ghostHits.put(uuid, value);
        return value;
    }

    public void resetGhostHits(UUID uuid) {
        ghostHits.put(uuid, 0);
    }

    public boolean isDetectionEnabled(UUID uuid) {
        Boolean value = detectionEnabled.get(uuid);
        if (value != null) {
            return value;
        }
        return plugin.getConfig().getBoolean("detection.default-enabled", true);
    }

    public void setDetectionEnabled(UUID uuid, boolean enabled) {
        detectionEnabled.put(uuid, enabled);
    }

    public boolean toggleDetection(UUID uuid) {
        boolean value = !isDetectionEnabled(uuid);
        detectionEnabled.put(uuid, value);
        return value;
    }
}
