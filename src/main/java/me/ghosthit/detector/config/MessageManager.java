package me.ghosthit.detector.config;

import me.ghosthit.detector.GhostHitDetector;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

public final class MessageManager {

    private final GhostHitDetector plugin;
    private final LegacyComponentSerializer serializer = LegacyComponentSerializer.legacyAmpersand();

    public MessageManager(GhostHitDetector plugin) {
        this.plugin = plugin;
    }

    public String raw(String key) {
        return plugin.getConfig().getString("messages." + key, key);
    }

    public String prefixed(String key, String... replacements) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String message = prefix + raw(key);
        return applyReplacements(message, replacements);
    }

    public Component component(String key, String... replacements) {
        return serializer.deserialize(prefixed(key, replacements));
    }

    public Component rawComponent(String key, String... replacements) {
        return serializer.deserialize(applyReplacements(raw(key), replacements));
    }

    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(component(key, replacements));
    }

    public void sendList(CommandSender sender, String key) {
        for (String line : plugin.getConfig().getStringList("messages." + key)) {
            sender.sendMessage(serializer.deserialize(line));
        }
    }

    private String applyReplacements(String text, String... replacements) {
        String result = text;
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace(replacements[i], replacements[i + 1]);
        }
        return result;
    }
}
