package me.rexsystems.rexShop.config;

import me.rexsystems.rexShop.price.DynamicPricing;
import me.rexsystems.rexShop.price.PriceRules;
import me.rexsystems.rexShop.util.Money;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One immutable read of config.yml. A reload swaps in a new instance.
 */
public record Settings(
        boolean enabled,
        boolean compactNumbers,
        String currencyFormat,
        int maxPerTransaction,
        boolean onlyPlainItems,
        boolean sellAllDetails,
        PriceRules priceRules,
        long saveIntervalMinutes,
        String trendUp,
        String trendDown,
        String trendStable,
        boolean logTransactions,
        boolean logToConsole,
        MenuSpecs menus,
        Map<String, SoundSpec> sounds,
        Map<String, String> messages,
        List<String> help,
        List<String> adminHelp
) {

    public String money(BigDecimal amount) {
        String number = Money.format(amount, compactNumbers);
        String format = currencyFormat == null || currencyFormat.isBlank() ? "{amount}" : currencyFormat;
        return format.replace("{amount}", number);
    }

    /**
     * The trend text for a price, with {percent} filled in.
     */
    public String trend(double pressure, PriceRules rules) {
        int percent = DynamicPricing.percentChange(pressure, rules);
        String template = percent > 0 ? trendUp : percent < 0 ? trendDown : trendStable;
        return template == null ? "" : template.replace("{percent}", String.valueOf(Math.abs(percent)));
    }

    public SoundSpec sound(String key) {
        return sounds.get(key.toLowerCase(Locale.ROOT));
    }

    public String message(String path) {
        return messages.getOrDefault(path, "");
    }

    public String prefix() {
        return message("prefix");
    }

    public String prefixed(String path) {
        return message(path).replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }
}
