package me.rexsystems.rexShop.config;

import java.util.List;

/**
 * Layouts for the three menus, read from the {@code menus} section.
 */
public record MenuSpecs(Main main, Category category, Quantity quantity) {

    public record Main(String title, int rows, String filler, MenuButton close, List<String> lockedLore) {
    }

    public record Category(
            String filler,
            MenuButton previous,
            MenuButton next,
            MenuButton back,
            List<String> buyLore,
            List<String> sellLore,
            List<String> buyActions,
            List<String> sellActions
    ) {
    }

    public record Quantity(
            String buyTitle,
            String sellTitle,
            int rows,
            String filler,
            int itemSlot,
            List<String> buyLore,
            List<String> sellLore,
            List<AmountButton> amounts,
            MenuButton confirm,
            MenuButton max,
            MenuButton back
    ) {

        public int size() {
            return rows * 9;
        }
    }

    /**
     * Changes the chosen amount. {@code change} is added; negative numbers take away.
     */
    public record AmountButton(int slot, int change, String material, String name) {
    }
}
