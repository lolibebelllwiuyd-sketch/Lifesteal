package com.example.heartkills;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

public final class HeartListener implements Listener {

    private final HeartKillsPlugin plugin;
    private final HeartManager manager;
    private final Messages messages;

    public HeartListener(HeartKillsPlugin plugin, HeartManager manager, Messages messages) {
        this.plugin = plugin;
        this.manager = manager;
        this.messages = messages;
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
        boolean playerKill = killer != null && !killer.equals(victim);

        if (!playerKill && !manager.isLoseOnAnyDeath()) {
            return;
        }

        // The victim loses hearts (never below 1)
        int lost = manager.removeHearts(victim, manager.getHeartsLostPerDeath());
        if (lost > 0) {
            if (playerKill) {
                messages.send(victim, "death-lose",
                        Placeholder.unparsed("killer", killer.getName()),
                        Placeholder.unparsed("amount", String.valueOf(lost)));
            } else {
                messages.send(victim, "death-lose-other",
                        Placeholder.unparsed("amount", String.valueOf(lost)));
            }
        }

        if (!playerKill) {
            return;
        }

        int before = manager.getHearts(killer);
        if (before >= manager.getMaxHearts()) {
            // Killer is maxed out: the victim drops a Heart item
            victim.getWorld().dropItemNaturally(victim.getLocation(), manager.createHeartItem(1));
            messages.send(killer, "kill-maxed", Placeholder.unparsed("victim", victim.getName()));
        } else {
            int gained = manager.addHearts(killer, manager.getHeartsPerKill());
            messages.send(killer, "kill-gain",
                    Placeholder.unparsed("victim", victim.getName()),
                    Placeholder.unparsed("amount", String.valueOf(gained)));
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            checkMaxReached(killer, before);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (!manager.isHeartItem(event.getItem())) {
            return;
        }
        Player player = event.getPlayer();
        int before = manager.getHearts(player);

        if (before >= manager.getMaxHearts()) {
            // Don't waste the item
            event.setCancelled(true);
            player.updateInventory();
            messages.send(player, "eat-maxed");
            return;
        }

        manager.addHearts(player, 1);
        messages.send(player, "eat-gain");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        checkMaxReached(player, before);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (manager.isHeartItem(event.getItem().getItemStack())) {
            messages.send(player, "pickup");
        }
    }

    /** Tells the player (and optionally the server) when they just hit max hearts. */
    private void checkMaxReached(Player player, int heartsBefore) {
        int max = manager.getMaxHearts();
        if (heartsBefore < max && manager.getHearts(player) >= max) {
            messages.send(player, "max-reached");
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            if (plugin.getConfig().getBoolean("broadcast-max-reached", true)) {
                messages.broadcast("broadcast-max", Placeholder.unparsed("player", player.getName()));
            }
        }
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
