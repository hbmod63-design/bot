package me.ghosthit.detector.bot;

import me.ghosthit.detector.GhostHitDetector;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;

import java.util.UUID;

public final class BotManager {

    private final GhostHitDetector plugin;

    private UUID botUuid;
    private Location botLocation;

    public BotManager(GhostHitDetector plugin) {
        this.plugin = plugin;
    }

    public boolean hasBot() {
        return botUuid != null;
    }

    public boolean isBot(Entity entity) {
        return entity != null && botUuid != null && botUuid.equals(entity.getUniqueId());
    }

    public boolean isBot(UUID uuid) {
        return uuid != null && botUuid != null && botUuid.equals(uuid);
    }

    public boolean spawn(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }

        removeBot();

        Entity spawned = location.getWorld().spawnEntity(location, EntityType.ZOMBIE);
        if (!(spawned instanceof Zombie zombie)) {
            spawned.remove();
            return false;
        }

        botUuid = zombie.getUniqueId();
        botLocation = location.clone();

        zombie.setAI(false);
        zombie.setSilent(true);
        zombie.setPersistent(true);
        zombie.setRemoveWhenFarAway(false);
        zombie.setCanPickupItems(false);
        zombie.setShouldBurnInDay(false);
        zombie.setCollidable(plugin.getConfig().getBoolean("bot.collidable", false));

        String name = plugin.getConfig().getString("bot.name", "GhostHit Bot");
        if (name == null) {
            name = "GhostHit Bot";
        }
        zombie.setCustomName(ChatColor.translateAlternateColorCodes('&', name));
        zombie.setCustomNameVisible(true);

        double health = Math.max(1.0, plugin.getConfig().getDouble("bot.health", 1024.0));
        zombie.setMaxHealth(health);
        zombie.setHealth(health);

        return true;
    }

    public UUID removeBot() {
        UUID removed = botUuid;

        if (removed != null) {
            Entity entity = Bukkit.getEntity(removed);

            if (entity != null) {
                entity.remove();
            } else if (botLocation != null && botLocation.getWorld() != null) {
                // The chunk may be unloaded. Load it once and remove the bot by UUID.
                Chunk chunk = botLocation.getChunk();
                if (!chunk.isLoaded()) {
                    chunk.load();
                }

                for (Entity chunkEntity : chunk.getEntities()) {
                    if (chunkEntity.getUniqueId().equals(removed)) {
                        chunkEntity.remove();
                        break;
                    }
                }
            }
        }

        botUuid = null;
        botLocation = null;

        return removed;
    }

    public void handleBotDeath(Entity entity) {
        if (isBot(entity)) {
            botUuid = null;
            botLocation = null;
        }
    }
}
