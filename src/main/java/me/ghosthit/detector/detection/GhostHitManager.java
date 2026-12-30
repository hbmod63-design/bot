package me.ghosthit.detector.detection;

import me.ghosthit.detector.GhostHitDetector;
import me.ghosthit.detector.bot.BotManager;
import me.ghosthit.detector.config.MessageManager;
import me.ghosthit.detector.data.PlayerDataManager;
import me.ghosthit.detector.sound.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GhostHitManager {

    private final GhostHitDetector plugin;
    private final PlayerDataManager data;
    private final SoundManager sounds;
    private final BotManager bots;
    private final MessageManager messages;

    private final Map<UUID, List<PendingAttack>> pendingAttacks = new HashMap<>();

    public GhostHitManager(
            GhostHitDetector plugin,
            PlayerDataManager data,
            SoundManager sounds,
            BotManager bots
    ) {
        this.plugin = plugin;
        this.data = data;
        this.sounds = sounds;
        this.bots = bots;
        this.messages = plugin.getMessageManager();
    }

    public void registerAttack(Player attacker, Entity target) {
        if (!plugin.isEnabled()) {
            return;
        }

        if (!plugin.getConfig().getBoolean("detection.enabled", true)) {
            return;
        }

        if (!data.isDetectionEnabled(attacker.getUniqueId())) {
            return;
        }

        if (target == null || target.equals(attacker)) {
            return;
        }

        if (!(target instanceof Player) && !bots.isBot(target)) {
            return;
        }

        if (!target.isValid()) {
            return;
        }

        if (!isValidAttacker(attacker)) {
            return;
        }

        if (target instanceof Player victim && shouldIgnoreVictim(victim)) {
            return;
        }

        if (!sameWorld(attacker, target)) {
            return;
        }

        if (!withinReach(attacker, target)) {
            return;
        }

        if (isOnCooldown(attacker)) {
            return;
        }

        PendingAttack pendingAttack = new PendingAttack(
                target.getUniqueId(),
                System.currentTimeMillis()
        );

        pendingAttacks
                .computeIfAbsent(attacker.getUniqueId(), uuid -> new ArrayList<>())
                .add(pendingAttack);

        int delay = Math.max(1, plugin.getConfig().getInt("detection.check-delay-ticks", 2));

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> checkAttack(attacker.getUniqueId(), pendingAttack),
                delay
        );
    }

    public void markDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) {
            return;
        }

        Entity victim = event.getEntity();

        if (!(victim instanceof Player) && !bots.isBot(victim)) {
            return;
        }

        if (event.isCancelled()
                && !plugin.getConfig().getBoolean(
                "detection.count-cancelled-damage-as-registered",
                true
        )) {
            return;
        }

        List<PendingAttack> list = pendingAttacks.get(attacker.getUniqueId());
        if (list == null) {
            return;
        }

        Iterator<PendingAttack> iterator = list.iterator();
        while (iterator.hasNext()) {
            PendingAttack attack = iterator.next();

            if (attack.getTargetUuid().equals(victim.getUniqueId())) {
                attack.markRegistered();
                iterator.remove();
                return;
            }
        }
    }

    private void checkAttack(UUID attackerId, PendingAttack attack) {
        List<PendingAttack> list = pendingAttacks.get(attackerId);

        if (list == null || !list.remove(attack)) {
            return;
        }

        if (attack.isRegistered()) {
            return;
        }

        Player attacker = Bukkit.getPlayer(attackerId);
        if (attacker == null || !attacker.isOnline()) {
            return;
        }

        if (!plugin.getConfig().getBoolean("detection.enabled", true)) {
            return;
        }

        if (!data.isDetectionEnabled(attackerId)) {
            return;
        }

        Entity target = Bukkit.getEntity(attack.getTargetUuid());
        if (target == null || !target.isValid()) {
            return;
        }

        if (!(target instanceof Player) && !bots.isBot(target)) {
            return;
        }

        if (target instanceof Player victim && shouldIgnoreVictim(victim)) {
            return;
        }

        if (!sameWorld(attacker, target)) {
            return;
        }

        if (!isValidAttacker(attacker)) {
            return;
        }

        int count = data.incrementGhostHits(attackerId);

        // Only the attacking player hears this sound.
        sounds.playGhostHitSound(attacker);

        if (plugin.getConfig().getBoolean("notifications.actionbar", true)) {
            attacker.sendActionBar(
                    messages.rawComponent(
                            "ghost-hit-actionbar",
                            "%count%", String.valueOf(count)
                    )
            );
        }
    }

    private boolean isValidAttacker(Player attacker) {
        if (attacker.isDead()) {
            return false;
        }

        GameMode mode = attacker.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }

    private boolean shouldIgnoreVictim(Player victim) {
        if (victim.isDead()) {
            return true;
        }

        if (plugin.getConfig().getBoolean("detection.ignore-invulnerable-targets", true)
                && victim.isInvulnerable()) {
            return true;
        }

        if (plugin.getConfig().getBoolean("detection.ignore-targets-with-no-damage-ticks", true)
                && victim.getNoDamageTicks() > 0) {
            return true;
        }

        if (plugin.getConfig().getBoolean("detection.ignore-blocking-targets", true)
                && victim.isBlocking()) {
            return true;
        }

        GameMode mode = victim.getGameMode();
        return mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE;
    }

    private boolean sameWorld(Entity attacker, Entity target) {
        return attacker.getWorld().equals(target.getWorld());
    }

    private boolean withinReach(Player attacker, Entity target) {
        double maxReach = plugin.getConfig().getDouble("detection.max-reach", 4.5);
        double distanceSquared = attacker.getLocation().distanceSquared(target.getLocation());
        return distanceSquared <= maxReach * maxReach;
    }

    private boolean isOnCooldown(Player attacker) {
        double minimum = plugin.getConfig().getDouble("detection.min-attack-cooldown", 0.5);

        if (minimum <= 0.0) {
            return false;
        }

        return attacker.getAttackCooldown() < minimum;
    }

    public void clearAttacker(UUID attackerId) {
        pendingAttacks.remove(attackerId);
    }

    public void clearTarget(UUID targetUuid) {
        for (List<PendingAttack> list : pendingAttacks.values()) {
            list.removeIf(attack -> attack.getTargetUuid().equals(targetUuid));
        }
    }

    public void shutdown() {
        pendingAttacks.clear();
    }
}
