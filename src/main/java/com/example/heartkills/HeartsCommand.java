package com.example.heartkills;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HeartsCommand implements TabExecutor {

    private static final String PERMISSION = "heartkills.admin";
    private static final List<String> SUBCOMMANDS = List.of("give", "set", "get", "reload");

    private final HeartKillsPlugin plugin;
    private final HeartManager manager;

    public HeartsCommand(HeartKillsPlugin plugin, HeartManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            send(sender, "You don't have permission to do that.", NamedTextColor.RED);
            return true;
        }
        if (args.length == 0) {
            send(sender, "Usage: /" + label + " <give|set|get|reload>", NamedTextColor.RED);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadConfig();
                manager.reloadSettings();
                manager.reloadDisplay();
                for (Player online : Bukkit.getOnlinePlayers()) {
                    manager.applyMaxHealth(online);
                }
                send(sender, "HeartKills config reloaded.", NamedTextColor.GREEN);
            }
            case "get" -> {
                Player target = target(sender, args);
                if (target == null) return true;
                send(sender, target.getName() + " has " + manager.getHearts(target)
                        + "/" + manager.getMaxHearts() + " hearts.", NamedTextColor.GREEN);
            }
            case "set" -> {
                Player target = target(sender, args);
                if (target == null) return true;
                Integer value = args.length >= 3 ? parseInt(args[2]) : null;
                if (value == null || value < 1) {
                    send(sender, "Usage: /" + label + " set <player> <hearts>", NamedTextColor.RED);
                    return true;
                }
                manager.setHearts(target, value);
                send(sender, target.getName() + " now has " + manager.getHearts(target)
                        + "/" + manager.getMaxHearts() + " hearts.", NamedTextColor.GREEN);
            }
            case "give" -> {
                Player target = target(sender, args);
                if (target == null) return true;
                int amount = 1;
                if (args.length >= 3) {
                    Integer parsed = parseInt(args[2]);
                    if (parsed == null || parsed < 1 || parsed > 64) {
                        send(sender, "Amount must be between 1 and 64.", NamedTextColor.RED);
                        return true;
                    }
                    amount = parsed;
                }
                ItemStack heart = manager.createHeartItem(amount);
                for (ItemStack leftover : target.getInventory().addItem(heart).values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), leftover);
                }
                send(sender, "Gave " + amount + " Heart item(s) to " + target.getName() + ".",
                        NamedTextColor.GREEN);
            }
            default -> send(sender, "Usage: /" + label + " <give|set|get|reload>", NamedTextColor.RED);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            return StringUtil.copyPartialMatches(args[0], SUBCOMMANDS, new ArrayList<>());
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) {
            List<String> names = Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            return StringUtil.copyPartialMatches(args[1], names, new ArrayList<>());
        }
        return List.of();
    }

    private Player target(CommandSender sender, String[] args) {
        if (args.length < 2) {
            send(sender, "You must specify a player.", NamedTextColor.RED);
            return null;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            send(sender, "Player not found (must be online).", NamedTextColor.RED);
        }
        return target;
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void send(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(Component.text(text, color));
    }
}
