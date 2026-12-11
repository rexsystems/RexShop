package me.rexsystems.rexShop.shop;

import me.rexsystems.rexShop.price.PriceRules;
import org.bukkit.Material;

import java.math.BigDecimal;
import java.util.List;

/**
 * One item for sale. A buy or sell price of 0 turns that side off.
 *
 * @param name display name for menus and messages, or empty to use the vanilla name in menus
 */
public record ShopItem(
        String id,
        String categoryId,
        Material material,
        String name,
        List<String> lore,
        BigDecimal buyPrice,
        BigDecimal sellPrice,
        PriceRules rules,
        String permission
) {

    public boolean buyable() {
        return buyPrice != null && buyPrice.signum() > 0;
    }

    public boolean sellable() {
        return sellPrice != null && sellPrice.signum() > 0;
    }

    public boolean hasName() {
        return name != null && !name.isBlank();
    }

    public int maxStack() {
        return Math.max(1, material.getMaxStackSize());
    }

    /**
     * The name used in chat. Falls back to the material written in words, like "Oak Log".
     */
    public String displayName() {
        return hasName() ? name : prettyName(material.name());
    }

    public static String prettyName(String enumName) {
        StringBuilder out = new StringBuilder();
        for (String part : enumName.toLowerCase(java.util.Locale.ROOT).split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
