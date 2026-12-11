package me.rexsystems.rexShop.config;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.price.PriceRules;
import me.rexsystems.rexShop.shop.ShopCatalog;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigManager {

    private final RexShop plugin;
    private volatile Settings settings;
    private volatile ShopCatalog catalog;

    public ConfigManager(RexShop plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        Settings read = read(plugin.getConfig());

        File shopFile = new File(plugin.getDataFolder(), "shop.yml");
        if (!shopFile.exists()) {
            plugin.saveResource("shop.yml", false);
        }
        ShopCatalog loaded = ShopCatalog.load(YamlConfiguration.loadConfiguration(shopFile), read.priceRules(),
                plugin.getLogger());

        this.settings = read;
        this.catalog = loaded;
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    public ShopCatalog catalog() {
        return catalog;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messageSection = config.getConfigurationSection("messages");
        if (messageSection != null) {
            for (String key : messageSection.getKeys(false)) {
                if (messageSection.isString(key)) {
                    messages.put(key, messageSection.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", "<dark_gray>[<green>Shop</green>]</dark_gray> ");

        PriceRules rules = new PriceRules(
                config.getBoolean("dynamic-pricing.enabled", true),
                config.getDouble("dynamic-pricing.percent-per-item", 0.05),
                config.getDouble("dynamic-pricing.min-multiplier", 0.5),
                config.getDouble("dynamic-pricing.max-multiplier", 2.0),
                Math.round(Math.max(0.0, config.getDouble("dynamic-pricing.recovery-half-life-minutes", 60)) * 60_000.0)
        );

        return new Settings(
                config.getBoolean("settings.enabled", true),
                "short".equalsIgnoreCase(config.getString("settings.number-format", "full")),
                config.getString("settings.currency-format", "${amount}"),
                Math.max(1, Math.min(6400, config.getInt("settings.max-per-transaction", 2304))),
                config.getBoolean("selling.only-plain-items", true),
                config.getBoolean("selling.sell-all-details", true),
                rules,
                Math.max(1L, config.getLong("dynamic-pricing.save-interval-minutes", 5L)),
                config.getString("dynamic-pricing.trend-up", "<red>▲ {percent}%"),
                config.getString("dynamic-pricing.trend-down", "<green>▼ {percent}%"),
                config.getString("dynamic-pricing.trend-stable", "<gray>■ base price"),
                config.getBoolean("logging.enabled", true),
                config.getBoolean("logging.console", false),
                readMenus(config),
                readSounds(config),
                Map.copyOf(messages),
                List.copyOf(config.getStringList("messages.help")),
                List.copyOf(config.getStringList("messages.help-admin"))
        );
    }

    private MenuSpecs readMenus(FileConfiguration config) {
        int mainRows = rows(config, "menus.main.rows", 3);
        MenuSpecs.Main main = new MenuSpecs.Main(
                text(config, "menus.main.title", "<dark_gray>Shop"),
                mainRows,
                text(config, "menus.main.filler", "BLACK_STAINED_GLASS_PANE"),
                button(config, "menus.main.close", mainRows * 9, mainRows * 9 - 5, "BARRIER", "<red>Close"),
                list(config, "menus.main.locked-lore", List.of("", "<red>You can't open this category."))
        );

        // Category menus pick their own row count, so their button slots count from the start of the last row.
        MenuSpecs.Category category = new MenuSpecs.Category(
                text(config, "menus.category.filler", "BLACK_STAINED_GLASS_PANE"),
                lastRowButton(config, "menus.category.previous", 0, "ARROW", "<yellow>Previous page"),
                lastRowButton(config, "menus.category.next", 8, "ARROW", "<yellow>Next page"),
                lastRowButton(config, "menus.category.back", 4, "OAK_DOOR", "<red>Back"),
                list(config, "menus.category.lore-buy", List.of("<gray>Buy: <green>{buy} <dark_gray>each")),
                list(config, "menus.category.lore-sell", List.of("<gray>Sell: <gold>{sell} <dark_gray>each")),
                list(config, "menus.category.lore-actions-buy", List.of("<yellow>Left click <gray>to buy")),
                list(config, "menus.category.lore-actions-sell", List.of("<yellow>Right click <gray>to sell"))
        );

        int quantityRows = rows(config, "menus.quantity.rows", 3);
        int quantitySize = quantityRows * 9;
        List<MenuSpecs.AmountButton> amounts = new ArrayList<>();
        for (Map<?, ?> raw : config.getMapList("menus.quantity.amounts")) {
            int slot = number(raw.get("slot"), -1);
            int change = number(raw.get("change"), 0);
            if (slot < 0 || slot >= quantitySize || change == 0) {
                continue;
            }
            Object material = raw.get("material");
            Object name = raw.get("name");
            amounts.add(new MenuSpecs.AmountButton(slot, change,
                    material == null ? (change > 0 ? "LIME_STAINED_GLASS_PANE" : "RED_STAINED_GLASS_PANE") : material.toString(),
                    name == null ? (change > 0 ? "<green>+" + change : "<red>" + change) : name.toString()));
        }
        if (amounts.isEmpty() && quantitySize >= 18) {
            int[] changes = {-64, -16, -1, 1, 16, 64};
            int[] slots = {10, 11, 12, 14, 15, 16};
            for (int i = 0; i < changes.length; i++) {
                amounts.add(new MenuSpecs.AmountButton(slots[i], changes[i],
                        changes[i] > 0 ? "LIME_STAINED_GLASS_PANE" : "RED_STAINED_GLASS_PANE",
                        changes[i] > 0 ? "<green>+" + changes[i] : "<red>" + changes[i]));
            }
        }
        int itemSlot = config.getInt("menus.quantity.item-slot", 13);
        if (itemSlot < 0 || itemSlot >= quantitySize) {
            itemSlot = Math.min(13, quantitySize - 1);
        }
        MenuSpecs.Quantity quantity = new MenuSpecs.Quantity(
                text(config, "menus.quantity.title-buy", "<dark_gray>Buy {item}"),
                text(config, "menus.quantity.title-sell", "<dark_gray>Sell {item}"),
                quantityRows,
                text(config, "menus.quantity.filler", "GRAY_STAINED_GLASS_PANE"),
                itemSlot,
                list(config, "menus.quantity.lore-buy", List.of("<gray>Amount: <white>{amount}", "<gray>Total: <green>{total}")),
                list(config, "menus.quantity.lore-sell", List.of("<gray>Amount: <white>{amount}", "<gray>Total: <gold>{total}")),
                List.copyOf(amounts),
                button(config, "menus.quantity.confirm", quantitySize, Math.min(22, quantitySize - 1), "LIME_CONCRETE", "<green>Confirm"),
                button(config, "menus.quantity.max", quantitySize, Math.min(26, quantitySize - 1), "HOPPER", "<yellow>Max"),
                button(config, "menus.quantity.back", quantitySize, Math.min(18, quantitySize - 1), "OAK_DOOR", "<red>Back")
        );
        return new MenuSpecs(main, category, quantity);
    }

    private static MenuButton button(FileConfiguration config, String path, int size, int defaultSlot,
                                     String defaultMaterial, String defaultName) {
        int slot = config.getInt(path + ".slot", defaultSlot);
        if (slot >= size) {
            slot = defaultSlot;
        }
        return new MenuButton(slot,
                text(config, path + ".material", defaultMaterial),
                text(config, path + ".name", defaultName),
                List.copyOf(config.getStringList(path + ".lore")));
    }

    private static MenuButton lastRowButton(FileConfiguration config, String path, int defaultColumn,
                                            String defaultMaterial, String defaultName) {
        int column = config.getInt(path + ".column", defaultColumn);
        if (column > 8) {
            column = defaultColumn;
        }
        return new MenuButton(column,
                text(config, path + ".material", defaultMaterial),
                text(config, path + ".name", defaultName),
                List.copyOf(config.getStringList(path + ".lore")));
    }

    private Map<String, SoundSpec> readSounds(FileConfiguration config) {
        Map<String, SoundSpec> sounds = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return sounds;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            sounds.put(key.toLowerCase(Locale.ROOT), new SoundSpec(
                    child.getBoolean("enabled", false),
                    child.getString("sound", "ui.button.click"),
                    (float) child.getDouble("volume", 1.0),
                    (float) child.getDouble("pitch", 1.0)
            ));
        }
        return Map.copyOf(sounds);
    }

    private static int rows(FileConfiguration config, String path, int fallback) {
        return Math.max(1, Math.min(6, config.getInt(path, fallback)));
    }

    private static List<String> list(FileConfiguration config, String path, List<String> fallback) {
        if (!config.isList(path)) {
            return fallback;
        }
        return List.copyOf(config.getStringList(path));
    }

    private static String text(FileConfiguration config, String path, String fallback) {
        String value = config.getString(path);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int number(Object raw, int fallback) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.toString().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
