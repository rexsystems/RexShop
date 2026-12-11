package me.rexsystems.rexShop.menu;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.shop.ShopCategory;
import me.rexsystems.rexShop.shop.ShopItem;
import me.rexsystems.rexShop.shop.ShopService;
import me.rexsystems.rexShop.util.SchedulerUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;

public final class MenuListener implements Listener {

    private final RexShop plugin;

    public MenuListener(RexShop plugin) {
        this.plugin = plugin;
    }

    private static boolean ours(InventoryHolder holder) {
        return holder instanceof MainMenu || holder instanceof CategoryMenu || holder instanceof QuantityMenu;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder(false);
        if (!ours(holder)) {
            return;
        }
        // Every click is cancelled, including shift clicks and number keys from the player's own inventory.
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getRawSlot();
        if (holder instanceof MainMenu menu) {
            clickMain(player, menu, slot);
        } else if (holder instanceof CategoryMenu menu) {
            clickCategory(player, menu, slot, event.getClick());
        } else if (holder instanceof QuantityMenu menu) {
            clickQuantity(player, menu, slot);
        }
    }

    private void clickMain(Player player, MainMenu menu, int slot) {
        ShopService service = plugin.service();
        if (menu.spec().close().shown() && slot == menu.spec().close().slot()) {
            later(player, player::closeInventory);
            return;
        }
        ShopCategory category = service.catalog().category(menu.categoryAt(slot));
        if (category == null) {
            return;
        }
        if (!service.canOpen(player, category)) {
            service.send(player, "category-locked", Map.of("category", category.name()));
            service.play(player, "error");
            return;
        }
        service.play(player, "click");
        // Opening or closing a window inside a click event is unsafe, so it waits for the player's next tick.
        later(player, () -> CategoryMenu.open(plugin, player, category, 0));
    }

    private void clickCategory(Player player, CategoryMenu menu, int slot, ClickType click) {
        ShopService service = plugin.service();
        ShopCategory category = service.catalog().category(menu.categoryId());
        if (category == null) {
            later(player, player::closeInventory);
            return;
        }
        if (slot == menu.previousSlot() && menu.page() > 0) {
            service.play(player, "click");
            later(player, () -> CategoryMenu.open(plugin, player, category, menu.page() - 1));
            return;
        }
        if (slot == menu.nextSlot() && menu.page() < menu.pages() - 1) {
            service.play(player, "click");
            later(player, () -> CategoryMenu.open(plugin, player, category, menu.page() + 1));
            return;
        }
        if (slot == menu.backSlot()) {
            service.play(player, "click");
            later(player, () -> MainMenu.open(plugin, player));
            return;
        }
        ShopItem item = service.catalog().item(menu.itemAt(slot));
        if (item == null) {
            return;
        }
        switch (click) {
            case LEFT -> {
                if (item.buyable()) {
                    service.play(player, "click");
                    later(player, () -> QuantityMenu.open(plugin, player, item, QuantityMenu.Mode.BUY, menu.page()));
                } else {
                    service.send(player, "not-buyable", Map.of("item", item.displayName()));
                    service.play(player, "error");
                }
            }
            case RIGHT -> {
                if (item.sellable()) {
                    service.play(player, "click");
                    later(player, () -> QuantityMenu.open(plugin, player, item, QuantityMenu.Mode.SELL, menu.page()));
                } else {
                    service.send(player, "not-sellable", Map.of("item", item.displayName()));
                    service.play(player, "error");
                }
            }
            case SHIFT_LEFT -> {
                if (service.buy(player, item, item.maxStack())) {
                    refresh(player, category, menu.page());
                }
            }
            case SHIFT_RIGHT -> {
                if (service.sell(player, item, Integer.MAX_VALUE)) {
                    refresh(player, category, menu.page());
                }
            }
            default -> {
            }
        }
    }

    private void clickQuantity(Player player, QuantityMenu menu, int slot) {
        if (menu.isBack(slot)) {
            ShopService service = plugin.service();
            ShopCategory category = service.catalog().category(menu.categoryId());
            service.play(player, "click");
            later(player, () -> {
                if (category == null) {
                    MainMenu.open(plugin, player);
                } else {
                    CategoryMenu.open(plugin, player, category, menu.categoryPage());
                }
            });
            return;
        }
        menu.click(player, slot);
    }

    /**
     * Reopens the page so the prices in the lore show the new values.
     */
    private void refresh(Player player, ShopCategory category, int page) {
        later(player, () -> CategoryMenu.open(plugin, player, category, page));
    }

    private void later(Player player, Runnable task) {
        SchedulerUtils.runForPlayerLater(plugin, player, task, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (ours(event.getView().getTopInventory().getHolder(false))) {
            event.setCancelled(true);
        }
    }
}
