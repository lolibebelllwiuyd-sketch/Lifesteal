package com.example.heartkills;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Builds chat messages from config.yml (MiniMessage format).
 * Built-in defaults are used for any message missing from the config.
 * Setting a message to "" in the config disables it.
 */
public final class Messages {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final String DEFAULT_PREFIX = "<dark_gray>[<red>♥<dark_gray>] <gray>";

    private static final Map<String, String> DEFAULTS = Map.of(
            "kill-gain",
            "<prefix><green>You killed <white><victim><green>! <red>+<amount> ♥ <dark_gray>» <bar> <dark_gray>(<white><hearts><gray>/<white><max><dark_gray>)",
            "kill-maxed",
            "<prefix><gold>You're already at max hearts, so <white><victim> <gold>dropped a <red>♥ Heart <gold>for you to keep.",
            "eat-gain",
            "<prefix><green>You ate a <red>♥ Heart<green>! <red>+1 ♥ <dark_gray>» <bar> <dark_gray>(<white><hearts><gray>/<white><max><dark_gray>)",
            "eat-maxed",
            "<prefix><red>You're already at max hearts <dark_gray>(<white><max><gray>/<white><max><dark_gray>)<red>. Keep the Heart for later!",
            "pickup",
            "<prefix><gray>You picked up a <red>♥ Heart<gray>. <white>Eat it <gray>to gain <red>+1 ♥<gray>.",
            "max-reached",
            "<prefix><gold><bold>MAX HEARTS! <reset><gray>You reached <red><max> ♥<gray>. Your next kills drop Hearts.",
            "broadcast-max",
            "<prefix><white><player> <gray>reached the maximum of <red><max> ♥<gray>!",
            "death-lose",
            "<prefix><white><killer> <red>took <amount> ♥ <red>from you! <dark_gray>» <bar> <dark_gray>(<white><hearts><gray>/<white><max><dark_gray>)",
            "death-lose-other",
            "<prefix><red>You died and lost <amount> ♥ <dark_gray>» <bar> <dark_gray>(<white><hearts><gray>/<white><max><dark_gray>)"
    );

    private final HeartKillsPlugin plugin;
    private final HeartManager manager;

    public Messages(HeartKillsPlugin plugin, HeartManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    /** Sends a message to a player; placeholders reflect that player's current hearts. */
    public void send(Player player, String key, TagResolver... extra) {
        Component message = render(key, manager.getHearts(player), extra);
        if (message != null) {
            player.sendMessage(message);
        }
    }

    /** Broadcasts a message to everyone on the server. */
    public void broadcast(String key, TagResolver... extra) {
        Component message = render(key, manager.getMaxHearts(), extra);
        if (message != null) {
            Bukkit.broadcast(message);
        }
    }

    /** Returns null if the message is disabled (empty) in the config. */
    private Component render(String key, int hearts, TagResolver... extra) {
        String raw = plugin.getConfig().getString("messages." + key, DEFAULTS.get(key));
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String prefix = plugin.getConfig().getString("messages.prefix", DEFAULT_PREFIX);
        int max = manager.getMaxHearts();
        int shown = Math.max(0, Math.min(hearts, max));

        List<TagResolver> resolvers = new ArrayList<>();
        resolvers.add(Placeholder.parsed("prefix", prefix == null ? "" : prefix));
        resolvers.add(Placeholder.unparsed("hearts", String.valueOf(shown)));
        resolvers.add(Placeholder.unparsed("max", String.valueOf(max)));
        resolvers.add(Placeholder.component("bar", heartBar(shown, max)));
        resolvers.addAll(Arrays.asList(extra));

        return MM.deserialize(raw, TagResolver.resolver(resolvers));
    }

    /** Red hearts for what you have, dark gray for what is still missing. */
    private static Component heartBar(int hearts, int max) {
        return Component.text("♥".repeat(hearts), NamedTextColor.RED)
                .append(Component.text("♥".repeat(Math.max(0, max - hearts)), NamedTextColor.DARK_GRAY));
    }
}
