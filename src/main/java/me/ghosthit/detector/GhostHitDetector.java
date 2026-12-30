package me.ghosthit.detector;

import me.ghosthit.detector.bot.BotManager;
import me.ghosthit.detector.command.GhostHitCommand;
import me.ghosthit.detector.config.MessageManager;
import me.ghosthit.detector.data.PlayerDataManager;
import me.ghosthit.detector.detection.GhostHitManager;
import me.ghosthit.detector.listener.GhostHitListener;
import me.ghosthit.detector.sound.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class GhostHitDetector extends JavaPlugin {

    private MessageManager messageManager;
    private PlayerDataManager playerDataManager;
    private SoundManager soundManager;
    private BotManager botManager;
    private GhostHitManager ghostHitManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        messageManager = new MessageManager(this);
        playerDataManager = new PlayerDataManager(this);
        playerDataManager.load();

        soundManager = new SoundManager(this);
        botManager = new BotManager(this);
        ghostHitManager = new GhostHitManager(this, playerDataManager, soundManager, botManager);

        GhostHitCommand command = new GhostHitCommand(this);

        PluginCommand addbotCommand = getCommand("addbot");
        if (addbotCommand != null) {
            addbotCommand.setExecutor(command);
            addbotCommand.setTabCompleter(command);
        } else {
            getLogger().warning("Command 'addbot' is missing from plugin.yml!");
        }

        Bukkit.getPluginManager().registerEvents(new GhostHitListener(this), this);

        getLogger().info("GhostHitDetector enabled.");
    }

    @Override
    public void onDisable() {
        if (ghostHitManager != null) {
            ghostHitManager.shutdown();
        }

        if (botManager != null) {
            botManager.removeBot();
        }

        if (playerDataManager != null) {
            playerDataManager.save();
        }

        Bukkit.getScheduler().cancelTasks(this);

        getLogger().info("GhostHitDetector disabled.");
    }

    public void reloadPlugin() {
        reloadConfig();
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public SoundManager getSoundManager() {
        return soundManager;
    }

    public BotManager getBotManager() {
        return botManager;
    }

    public GhostHitManager getGhostHitManager() {
        return ghostHitManager;
    }
}
