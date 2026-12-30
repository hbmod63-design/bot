package me.ghosthit.detector.sound;

import me.ghosthit.detector.GhostHitDetector;
import org.bukkit.entity.Player;

public final class SoundManager {

    private final GhostHitDetector plugin;

    public SoundManager(GhostHitDetector plugin) {
        this.plugin = plugin;
    }

    public void playGhostHitSound(Player player) {
        if (!plugin.getConfig().getBoolean("sound.enabled", true)) {
            return;
        }

        String sound = plugin.getConfig().getString("sound.name", "entity.player.attack.nodamage");
        if (sound == null || sound.isBlank()) {
            return;
        }

        float volume = (float) plugin.getConfig().getDouble("sound.volume", 1.0);
        float pitch = (float) plugin.getConfig().getDouble("sound.pitch", 1.5);

        // Player#playSound only plays to the specified player.
        player.playSound(player.getLocation(), sound, volume, pitch);
    }
}
