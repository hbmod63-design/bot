package me.ghosthit.detector.command;

import me.ghosthit.detector.GhostHitDetector;
import me.ghosthit.detector.bot.BotManager;
import me.ghosthit.detector.config.MessageManager;
import me.ghosthit.detector.data.PlayerDataManager;
import me.ghosthit.detector.detection.GhostHitManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class GhostHitCommand implements CommandExecutor, TabCompleter {

    private final GhostHitDetector plugin;
    private final MessageManager messages;
    private final PlayerDataManager data;
    private final BotManager bots;
    private final GhostHitManager manager;

    public GhostHitCommand(GhostHitDetector plugin) {
        this.plugin = plugin;
        this.messages = plugin.getMessageManager();
        this.data = plugin.getPlayerDataManager();
        this.bots = plugin.getBotManager();
        this.manager = plugin.getGhostHitManager();
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            if (!checkUse(sender)) {
                return true;
            }
            messages.sendList(sender, "help");
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "help" -> {
                if (!checkUse(sender)) {
                    return true;
                }
                messages.sendList(sender, "help");
            }

            case "on" -> {
                if (!checkUse(sender)) {
                    return true;
                }
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                data.setDetectionEnabled(player.getUniqueId(), true);
                messages.send(sender, "detection-enabled");
            }

            case "off" -> {
                if (!checkUse(sender)) {
                    return true;
                }
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                data.setDetectionEnabled(player.getUniqueId(), false);
                messages.send(sender, "detection-disabled");
            }

            case "toggle" -> {
                if (!checkUse(sender)) {
                    return true;
                }
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }

                boolean enabled = data.toggleDetection(player.getUniqueId());
                messages.send(
                        sender,
                        enabled ? "detection-toggled-on" : "detection-toggled-off"
                );
            }

            case "spawn" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }

                Location location = resolveBotLocation(sender);
                if (location == null) {
                    return true;
                }

                if (bots.hasBot()) {
                    UUID oldBot = bots.removeBot();
                    if (oldBot != null) {
                        manager.clearTarget(oldBot);
                    }
                }

                if (bots.spawn(location)) {
                    messages.send(sender, "bot-spawned");
                } else {
                    messages.send(sender, "bot-spawn-failed");
                }
            }

            case "remove" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }

                if (!bots.hasBot()) {
                    messages.send(sender, "bot-not-found");
                    return true;
                }

                UUID removed = bots.removeBot();
                if (removed != null) {
                    manager.clearTarget(removed);
                }

                messages.send(sender, "bot-removed");
            }

            case "count" -> {
                if (!checkUse(sender)) {
                    return true;
                }

                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }

                int count = data.getGhostHits(player.getUniqueId());
                messages.send(sender, "count-self", "%count%", String.valueOf(count));
            }

            case "reset" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }

                if (args.length < 2) {
                    messages.send(sender, "usage-reset");
                    return true;
                }

                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    messages.send(sender, "player-not-found", "%player%", args[1]);
                    return true;
                }

                data.resetGhostHits(target.getUniqueId());
                messages.send(sender, "count-reset", "%player%", target.getName());
            }

            case "reload" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }

                plugin.reloadPlugin();
                messages.send(sender, "reloaded");
            }

            case "status" -> {
                if (!checkAdmin(sender)) {
                    return true;
                }

                String global = String.valueOf(
                        plugin.getConfig().getBoolean("detection.enabled", true)
                );

                String player = sender instanceof Player p
                        ? String.valueOf(data.isDetectionEnabled(p.getUniqueId()))
                        : "n/a";

                String bot = bots.hasBot() ? "spawned" : "not spawned";

                String sound = plugin.getConfig().getBoolean("sound.enabled", true)
                        ? plugin.getConfig().getString(
                        "sound.name",
                        "entity.player.attack.nodamage"
                )
                        : "disabled";

                String delay = String.valueOf(
                        plugin.getConfig().getInt("detection.check-delay-ticks", 2)
                );

                messages.send(
                        sender,
                        "status",
                        "%global%", global,
                        "%player%", player,
                        "%bot%", bot,
                        "%sound%", sound,
                        "%delay%", delay
                );
            }

            default -> {
                if (!checkUse(sender)) {
                    return true;
                }
                messages.send(sender, "unknown-subcommand");
            }
        }

        return true;
    }

    private boolean checkUse(CommandSender sender) {
        if (!sender.hasPermission("ghosthit.use")) {
            messages.send(sender, "no-permission");
            return false;
        }
        return true;
    }

    private boolean checkAdmin(CommandSender sender) {
        if (!sender.hasPermission("ghosthit.admin")) {
            messages.send(sender, "no-permission");
            return false;
        }
        return true;
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        messages.send(sender, "player-only");
        return null;
    }

    private Location resolveBotLocation(CommandSender sender) {
        if (plugin.getConfig().getBoolean("bot.spawn-at-player", true)) {
            if (sender instanceof Player player) {
                return player.getLocation();
            }

            messages.send(sender, "console-spawn-at-player");
            return null;
        }

        String worldName = plugin.getConfig().getString("bot.location.world", "world");
        if (worldName == null) {
            worldName = "world";
        }

        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            messages.send(sender, "bot-world-not-found", "%world%", worldName);
            return null;
        }

        double x = plugin.getConfig().getDouble("bot.location.x", 0.0);
        double y = plugin.getConfig().getDouble("bot.location.y", 64.0);
        double z = plugin.getConfig().getDouble("bot.location.z", 0.0);

        return new Location(world, x, y, z);
    }

    @Override
    public List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();

            if (sender.hasPermission("ghosthit.use")) {
                options.add("help");
                options.add("on");
                options.add("off");
                options.add("toggle");
                options.add("count");
            }

            if (sender.hasPermission("ghosthit.admin")) {
                options.add("spawn");
                options.add("remove");
                options.add("reset");
                options.add("reload");
                options.add("status");
            }

            String input = args[0].toLowerCase(Locale.ROOT);
            options.removeIf(option -> !option.startsWith(input));
            return options;
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("reset")
                && sender.hasPermission("ghosthit.admin")) {
            String input = args[1].toLowerCase(Locale.ROOT);
            List<String> names = new ArrayList<>();

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(input)) {
                    names.add(player.getName());
                }
            }

            return names;
        }

        return List.of();
    }
}
