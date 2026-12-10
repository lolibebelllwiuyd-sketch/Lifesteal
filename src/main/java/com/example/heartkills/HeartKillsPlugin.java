package com.example.heartkills;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class HeartKillsPlugin extends JavaPlugin {

    private HeartManager heartManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        heartManager = new HeartManager(this);

        Messages messages = new Messages(this, heartManager);
        getServer().getPluginManager().registerEvents(new HeartListener(this, heartManager, messages), this);

        HeartsCommand command = new HeartsCommand(this, heartManager);
        if (getCommand("hearts") != null) {
            getCommand("hearts").setExecutor(command);
            getCommand("hearts").setTabCompleter(command);
        }

        // Create the heart counter, then re-apply health for anyone already online (e.g. after /reload)
        heartManager.reloadDisplay();
        for (Player player : Bukkit.getOnlinePlayers()) {
            heartManager.applyMaxHealth(player);
        }
    }

    @Override
    public void onDisable() {
        if (heartManager != null) {
            heartManager.removeDisplay();
        }
    }

    public HeartManager getHeartManager() {
        return heartManager;
    }
}
