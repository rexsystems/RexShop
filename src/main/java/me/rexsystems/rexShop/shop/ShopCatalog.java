package me.rexsystems.rexShop.shop;

import me.rexsystems.rexShop.price.DynamicPricing;
import me.rexsystems.rexShop.price.PriceRules;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Everything in {@code shop.yml}, read once per reload.
 */
public final class ShopCatalog {

    private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,64}");

    private final Map<String, ShopCategory> categories;
    private final Map<String, ShopItem> items;
    private final Map<Material, ShopItem> sellByMaterial;

    private ShopCatalog(Map<String, ShopCategory> categories, Map<String, ShopItem> items,
                        Map<Material, ShopItem> sellByMaterial) {
        this.categories = categories;
        this.items = items;
        this.sellByMaterial = sellByMaterial;
    }

    public Collection<ShopCategory> categories() {
        return categories.values();
    }

    public ShopCategory category(String id) {
        return id == null ? null : categories.get(id.toLowerCase(Locale.ROOT));
    }

    public ShopItem item(String id) {
        return id == null ? null : items.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<ShopItem> items() {
        return items.values();
    }

    /**
     * The first item in shop.yml that sells this material, or null.
     */
    public ShopItem sellable(Material material) {
        return material == null ? null : sellByMaterial.get(material);
    }

    public static ShopCatalog load(YamlConfiguration yaml, PriceRules defaults, Logger logger) {
        Map<String, ShopCategory> categories = new LinkedHashMap<>();
        Map<String, ShopItem> items = new LinkedHashMap<>();
        Map<Material, ShopItem> sellByMaterial = new EnumMap<>(Material.class);

        ConfigurationSection root = yaml.getConfigurationSection("categories");
        if (root == null) {
            logger.warning("shop.yml has no categories section. The shop is empty.");
            return new ShopCatalog(categories, items, sellByMaterial);
        }

        for (String rawId : root.getKeys(false)) {
            String categoryId = rawId.toLowerCase(Locale.ROOT);
            ConfigurationSection section = root.getConfigurationSection(rawId);
            if (section == null) {
                continue;
            }
            if (!ID.matcher(categoryId).matches()) {
                logger.warning("Category '" + rawId + "' skipped: ids may only use a-z, 0-9, _ and -.");
                continue;
            }
            int rows = Math.max(2, Math.min(6, section.getInt("rows", 6)));
            List<ShopItem> categoryItems = new ArrayList<>();
            ConfigurationSection itemSection = section.getConfigurationSection("items");
            if (itemSection != null) {
                for (String rawItemId : itemSection.getKeys(false)) {
                    ShopItem item = readItem(categoryId, rawItemId, itemSection.getConfigurationSection(rawItemId),
                            defaults, logger);
                    if (item == null) {
                        continue;
                    }
                    if (items.containsKey(item.id())) {
                        logger.warning("Item id '" + item.id() + "' in category '" + categoryId
                                + "' is already used. Item ids must be unique across all categories; skipped.");
                        continue;
                    }
                    items.put(item.id(), item);
                    categoryItems.add(item);
                    if (item.sellable()) {
                        sellByMaterial.putIfAbsent(item.material(), item);
                    }
                }
            }
            String name = section.getString("name", ShopItem.prettyName(categoryId));
            categories.put(categoryId, new ShopCategory(
                    categoryId,
                    name,
                    section.getString("icon", "CHEST"),
                    List.copyOf(section.getStringList("lore")),
                    section.getInt("slot", -1),
                    section.getString("title", "<dark_gray>Shop » " + name + " <gray>({page}/{pages})"),
                    rows,
                    section.getString("permission", ""),
                    List.copyOf(categoryItems)
            ));
        }
        return new ShopCatalog(categories, items, sellByMaterial);
    }

    private static ShopItem readItem(String categoryId, String rawId, ConfigurationSection section,
                                     PriceRules defaults, Logger logger) {
        String id = rawId.toLowerCase(Locale.ROOT);
        if (section == null) {
            return null;
        }
        if (!ID.matcher(id).matches()) {
            logger.warning("Item '" + rawId + "' skipped: ids may only use a-z, 0-9, _ and -.");
            return null;
        }
        String materialName = section.getString("material", id);
        Material material = Material.matchMaterial(materialName == null ? "" : materialName);
        if (material == null || material.isAir() || !material.isItem()) {
            logger.warning("Item '" + id + "' skipped: '" + materialName + "' is not an item.");
            return null;
        }
        BigDecimal buy = decimal(section.get("buy"));
        BigDecimal sell = decimal(section.get("sell"));
        BigDecimal safeSell = DynamicPricing.safeSellPrice(buy, sell);
        if (safeSell.compareTo(sell) != 0) {
            logger.warning("Item '" + id + "' sells for more than it costs, which lets players make free money. "
                    + "Its sell price was lowered to " + safeSell.toPlainString() + ".");
        }
        if (buy.signum() <= 0 && safeSell.signum() <= 0) {
            logger.warning("Item '" + id + "' has no buy or sell price; skipped.");
            return null;
        }
        return new ShopItem(
                id,
                categoryId,
                material,
                section.getString("name", ""),
                List.copyOf(section.getStringList("lore")),
                buy,
                safeSell,
                rules(section, defaults),
                section.getString("permission", "")
        );
    }

    /**
     * {@code dynamic: false} fixes the price. A {@code dynamic:} section overrides single values.
     */
    private static PriceRules rules(ConfigurationSection item, PriceRules defaults) {
        if (item.isBoolean("dynamic")) {
            return item.getBoolean("dynamic") && defaults.enabled() ? defaults : PriceRules.FIXED;
        }
        ConfigurationSection custom = item.getConfigurationSection("dynamic");
        if (custom == null || !defaults.enabled()) {
            return defaults;
        }
        return new PriceRules(
                custom.getBoolean("enabled", true),
                custom.getDouble("percent-per-item", defaults.percentPerItem()),
                custom.getDouble("min-multiplier", defaults.minMultiplier()),
                custom.getDouble("max-multiplier", defaults.maxMultiplier()),
                custom.contains("recovery-half-life-minutes")
                        ? Math.round(custom.getDouble("recovery-half-life-minutes") * 60_000.0)
                        : defaults.halfLifeMillis()
        );
    }

    private static BigDecimal decimal(Object raw) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal value = new BigDecimal(raw.toString().trim());
            return value.signum() < 0 ? BigDecimal.ZERO : value.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }
}
