package me.rexsystems.rexShop.shop;

import java.util.List;

/**
 * A page group in the main menu. Items fill every row except the last, which holds the buttons.
 */
public record ShopCategory(
        String id,
        String name,
        String icon,
        List<String> lore,
        int slot,
        String title,
        int rows,
        String permission,
        List<ShopItem> items
) {

    public int size() {
        return rows * 9;
    }

    public int contentSlots() {
        return (rows - 1) * 9;
    }

    public int pages() {
        int perPage = contentSlots();
        return Math.max(1, (items.size() + perPage - 1) / perPage);
    }

    public boolean locked() {
        return permission != null && !permission.isBlank();
    }
}
