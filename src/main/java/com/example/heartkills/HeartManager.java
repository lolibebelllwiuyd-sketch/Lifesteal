package com.example.heartkills;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.components.FoodComponent;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class HeartManager {

    private final HeartKillsPlugin plugin;
    private final NamespacedKey heartsKey;
    private final NamespacedKey itemKey;

    private int startingHearts;
    private int maxHearts;
    private int heartsPerKill;

    public HeartManager(HeartKillsPlugin plugin) {
        this.plugin = plugin;
        this.heartsKey = new NamespacedKey(plugin, "hearts");
        this.itemKey = new NamespacedKey(plugin, "heart_item");
        reloadSettings();
    }

    public void reloadSettings() {
        FileConfiguration config = plugin.getConfig();
        maxHearts = clamp(config.getInt("max-hearts", 20), 1, 512);
        startingHearts = clamp(config.getInt("starting-hearts", 10), 1, maxHearts);
        heartsPerKill = Math.max(1, config.getInt("hearts-per-kill", 1));
    }

    public int getMaxHearts() {
        return maxHearts;
    }

    public int getHeartsPerKill() {
        return heartsPerKill;
    }

    /** Hearts a player currently has (stored on the player, survives restarts). */
    public int getHearts(Player player) {
        Integer stored = player.getPersistentDataContainer().get(heartsKey, PersistentDataType.INTEGER);
        int hearts = stored == null ? startingHearts : stored;
        return clamp(hearts, 1, maxHearts);
    }

    /** Sets hearts (clamped to 1..max) and updates the player's max health. */
    public void setHearts(Player player, int hearts) {
        int value = clamp(hearts, 1, maxHearts);
        player.getPersistentDataContainer().set(heartsKey, PersistentDataType.INTEGER, value);
        applyMaxHealth(player);
    }

    /** Adds hearts (capped at max), heals by the gained amount. Returns hearts actually gained. */
    public int addHearts(Player player, int amount) {
        int before = getHearts(player);
        setHearts(player, before + amount);
        int gained = getHearts(player) - before;
        if (gained > 0) {
            AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
            double max = attr != null ? attr.getValue() : 20.0;
            player.setHealth(Math.min(max, player.getHealth() + gained * 2.0));
        }
        return gained;
    }

    /** Makes the player's max health match their stored hearts. */
    public void applyMaxHealth(Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) {
            return;
        }
        double target = getHearts(player) * 2.0;
        if (attr.getBaseValue() != target) {
            attr.setBaseValue(target);
        }
        if (player.getHealth() > attr.getValue()) {
            player.setHealth(attr.getValue());
        }
    }

    /** Applies max health and fully heals (used after respawn). */
    public void applyAndHeal(Player player) {
        applyMaxHealth(player);
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr != null) {
            player.setHealth(attr.getValue());
        }
    }

    /** Creates the stackable, edible Heart item. */
    public ItemStack createHeartItem(int amount) {
        ItemStack item = new ItemStack(Material.APPLE, amount);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Heart", NamedTextColor.RED, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Eat to gain +1 heart", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)));

        // Edible like normal food, even with a full hunger bar, but gives no food value
        FoodComponent food = meta.getFood();
        food.setNutrition(0);
        food.setSaturation(0f);
        food.setCanAlwaysEat(true);
        meta.setFood(food);

        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    public boolean isHeartItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(itemKey, PersistentDataType.BYTE);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
