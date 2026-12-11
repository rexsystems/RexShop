package me.rexsystems.rexShop.config;

import java.util.List;

/**
 * A clickable item at a fixed slot. A slot below 0 hides it.
 */
public record MenuButton(int slot, String material, String name, List<String> lore) {

    public boolean shown() {
        return slot >= 0;
    }
}
