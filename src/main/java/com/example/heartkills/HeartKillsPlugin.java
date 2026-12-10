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

        getServer().getPluginManager().registerEvents(new HeartListener(this, heartManager), this);

        HeartsCommand command = new HeartsCommand(this, heartManager);
        if (getCommand("hearts") != null) {
            getCommand("hearts").setExecutor(command);
            getCommand("hearts").setTabCompleter(command);
        }

        // Re-apply health for anyone already online (e.g. after /reload)
        for (Player player : Bukkit.getOnlinePlayers()) {
            heartManager.applyMaxHealth(player);
        }
    }

    public HeartManager getHeartManager() {
        return heartManager;
    }
}
