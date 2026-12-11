package me.rexsystems.rexShop.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.Settings;
import me.rexsystems.rexShop.price.DynamicPricing;
import me.rexsystems.rexShop.shop.ShopItem;
import me.rexsystems.rexShop.shop.ShopService;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * %rexshop_buy_&lt;item&gt;%, %rexshop_sell_raw_&lt;item&gt;% and the rest. See docs/reference/placeholders.md.
 */
public final class RexShopPlaceholders extends PlaceholderExpansion {

    // Longest first, so "buy_raw_" is tried before "buy_".
    private static final String[] PREFIXES = {
            "buy_stack_raw_", "sell_stack_raw_", "buy_stack_", "sell_stack_",
            "base_buy_", "base_sell_", "buy_raw_", "sell_raw_", "buy_", "sell_",
            "multiplier_", "change_", "trend_", "name_"
    };

    private final RexShop plugin;

    public RexShopPlaceholders(RexShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexshop";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String key = params.toLowerCase(Locale.ROOT);
        ShopService service = plugin.service();
        Settings s = service.settings();
        switch (key) {
            case "categories" -> {
                return String.valueOf(service.catalog().categories().size());
            }
            case "items" -> {
                return String.valueOf(service.catalog().items().size());
            }
            default -> {
            }
        }
        for (String prefix : PREFIXES) {
            if (!key.startsWith(prefix)) {
                continue;
            }
            ShopItem item = service.catalog().item(key.substring(prefix.length()));
            if (item == null) {
                return "";
            }
            int stack = item.maxStack();
            return switch (prefix) {
                case "buy_" -> item.buyable() ? s.money(service.buyPrice(item, 1)) : "-";
                case "sell_" -> item.sellable() ? s.money(service.sellPrice(item, 1)) : "-";
                case "buy_raw_" -> service.buyPrice(item, 1).toPlainString();
                case "sell_raw_" -> service.sellPrice(item, 1).toPlainString();
                case "buy_stack_" -> item.buyable() ? s.money(service.buyPrice(item, stack)) : "-";
                case "sell_stack_" -> item.sellable() ? s.money(service.sellPrice(item, stack)) : "-";
                case "buy_stack_raw_" -> service.buyPrice(item, stack).toPlainString();
                case "sell_stack_raw_" -> service.sellPrice(item, stack).toPlainString();
                case "base_buy_" -> item.buyable() ? s.money(item.buyPrice()) : "-";
                case "base_sell_" -> item.sellable() ? s.money(item.sellPrice()) : "-";
                case "multiplier_" -> String.format(Locale.ROOT, "%.2f",
                        DynamicPricing.multiplier(service.pressure(item), item.rules()));
                case "change_" -> String.valueOf(DynamicPricing.percentChange(service.pressure(item), item.rules()));
                case "trend_" -> item.rules().dynamic() ? service.trend(item) : "";
                case "name_" -> item.displayName();
                default -> null;
            };
        }
        return null;
    }
}
