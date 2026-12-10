package com.example.heartkills;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

public final class HeartListener implements Listener {

    private final HeartKillsPlugin plugin;
    private final HeartManager manager;

    public HeartListener(HeartKillsPlugin plugin, HeartManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        manager.applyMaxHealth(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        // Run next tick so the respawn has fully finished
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                manager.applyAndHeal(player);
            }
        });
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }

        int hearts = manager.getHearts(killer);
        if (hearts >= manager.getMaxHearts()) {
            // Killer is maxed out: the victim drops a Heart item
            victim.getWorld().dropItemNaturally(victim.getLocation(), manager.createHeartItem(1));
            killer.sendMessage(Component.text(
                    "You are at max hearts! " + victim.getName() + " dropped a Heart.",
                    NamedTextColor.GOLD));
        } else {
            int gained = manager.addHearts(killer, manager.getHeartsPerKill());
            killer.sendMessage(Component.text(
                    "+" + gained + (gained == 1 ? " heart" : " hearts")
                            + " (" + manager.getHearts(killer) + "/" + manager.getMaxHearts() + ")",
                    NamedTextColor.RED));
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (!manager.isHeartItem(event.getItem())) {
            return;
        }
        Player player = event.getPlayer();

        if (manager.getHearts(player) >= manager.getMaxHearts()) {
            // Don't waste the item
            event.setCancelled(true);
            player.updateInventory();
            player.sendMessage(Component.text("You already have the maximum number of hearts.",
                    NamedTextColor.RED));
            return;
        }

        manager.addHearts(player, 1);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        player.sendMessage(Component.text(
                "+1 heart (" + manager.getHearts(player) + "/" + manager.getMaxHearts() + ")",
                NamedTextColor.RED));
    }

    /** Heart items must not be usable as crafting ingredients (e.g. golden apples). */
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (manager.isHeartItem(ingredient)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    /** Dropped Heart items survive fire, lava, explosions, cactus, etc. (not the void). */
    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Item item
                && event.getCause() != EntityDamageEvent.DamageCause.VOID
                && manager.isHeartItem(item.getItemStack())) {
            event.setCancelled(true);
        }
    }
}
