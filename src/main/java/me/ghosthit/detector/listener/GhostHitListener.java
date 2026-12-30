package me.ghosthit.detector.listener;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import me.ghosthit.detector.GhostHitDetector;
import me.ghosthit.detector.bot.BotManager;
import me.ghosthit.detector.detection.GhostHitManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class GhostHitListener implements Listener {

    private final GhostHitManager manager;
    private final BotManager bots;

    public GhostHitListener(GhostHitDetector plugin) {
        this.manager = plugin.getGhostHitManager();
        this.bots = plugin.getBotManager();
    }

    /**
     * Fires when a player tries to attack an entity with melee.
     * This is the attack attempt. A later EntityDamageByEntityEvent means the
     * server registered the hit.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPreAttack(PrePlayerAttackEntityEvent event) {
        manager.registerAttack(event.getPlayer(), event.getAttacked());
    }

    /**
     * Fires when the server actually processes damage.
     * If this fires for the pending target, the attack is not a ghost hit.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageByEntityEvent event) {
        manager.markDamage(event);

        // Keep the testing bot alive. The hit is already marked as registered above.
        if (bots.isBot(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        manager.clearAttacker(player.getUniqueId());
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (bots.isBot(event.getEntity())) {
            event.getDrops().clear();
            bots.handleBotDeath(event.getEntity());
            manager.clearTarget(event.getEntity().getUniqueId());
        }
    }
}
