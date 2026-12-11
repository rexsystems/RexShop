package me.rexsystems.rexShop.menu;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.MenuSpecs;
import me.rexsystems.rexShop.config.Settings;
import me.rexsystems.rexShop.shop.ShopCategory;
import me.rexsystems.rexShop.shop.ShopItem;
import me.rexsystems.rexShop.shop.ShopService;
import me.rexsystems.rexShop.util.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One page of a category. Left click buys, right click sells, shift clicks trade a stack at once.
 */
public final class CategoryMenu implements InventoryHolder {

    private final String categoryId;
    private final int page;
    private final int pages;
    private final int previousSlot;
    private final int nextSlot;
    private final int backSlot;
    private final Map<Integer, String> items = new HashMap<>();
    private final Inventory inventory;

    private CategoryMenu(RexShop plugin, ShopCategory category, int requestedPage) {
        ShopService service = plugin.service();
        Settings settings = service.settings();
        MenuSpecs.Category spec = settings.menus().category();
        this.categoryId = category.id();
        this.pages = category.pages();
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));

        int lastRow = category.contentSlots();
        this.previousSlot = spec.previous().shown() ? lastRow + spec.previous().slot() : -1;
        this.nextSlot = spec.next().shown() ? lastRow + spec.next().slot() : -1;
        this.backSlot = spec.back().shown() ? lastRow + spec.back().slot() : -1;

        Map<String, String> titleValues = Map.of(
                "category", category.name(),
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages));
        this.inventory = Bukkit.createInventory(this, category.size(),
                MessageService.parse(category.title(), titleValues));
        MenuItems.fill(inventory, spec.filler(), lastRow, category.size());

        int perPage = category.contentSlots();
        List<ShopItem> all = category.items();
        int start = page * perPage;
        int end = Math.min(all.size(), start + perPage);
        for (int i = start; i < end; i++) {
            ShopItem item = all.get(i);
            int slot = i - start;
            inventory.setItem(slot, display(service, settings, item));
            items.put(slot, item.id());
        }

        if (page > 0 && previousSlot >= 0) {
            MenuItems.put(inventory, spec.previous(), previousSlot, titleValues);
        }
        if (page < pages - 1 && nextSlot >= 0) {
            MenuItems.put(inventory, spec.next(), nextSlot, titleValues);
        }
        if (backSlot >= 0) {
            MenuItems.put(inventory, spec.back(), backSlot, titleValues);
        }
    }

    static ItemStack display(ShopService service, Settings settings, ShopItem item) {
        MenuSpecs.Category spec = settings.menus().category();
        Map<String, String> values = values(service, settings, item);
        List<String> lore = new ArrayList<>(item.lore());
        if (item.buyable()) {
            lore.addAll(spec.buyLore());
        }
        if (item.sellable()) {
            lore.addAll(spec.sellLore());
        }
        if (item.buyable()) {
            lore.addAll(spec.buyActions());
        }
        if (item.sellable()) {
            lore.addAll(spec.sellActions());
        }
        ItemStack stack = new ItemStack(item.material());
        MenuItems.decorate(stack, item.hasName() ? item.name() : null, lore, values);
        return stack;
    }

    static Map<String, String> values(ShopService service, Settings settings, ShopItem item) {
        Map<String, String> values = new HashMap<>();
        values.put("item", item.displayName());
        values.put("buy", item.buyable() ? settings.money(service.buyPrice(item, 1)) : "-");
        values.put("sell", item.sellable() ? settings.money(service.sellPrice(item, 1)) : "-");
        values.put("buy_stack", item.buyable() ? settings.money(service.buyPrice(item, item.maxStack())) : "-");
        values.put("sell_stack", item.sellable() ? settings.money(service.sellPrice(item, item.maxStack())) : "-");
        values.put("base_buy", item.buyable() ? settings.money(item.buyPrice()) : "-");
        values.put("base_sell", item.sellable() ? settings.money(item.sellPrice()) : "-");
        values.put("stack", String.valueOf(item.maxStack()));
        values.put("trend", item.rules().dynamic() ? service.trend(item) : "");
        return values;
    }

    public static void open(RexShop plugin, Player player, ShopCategory category, int page) {
        player.openInventory(new CategoryMenu(plugin, category, page).getInventory());
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public String categoryId() {
        return categoryId;
    }

    public int page() {
        return page;
    }

    public int pages() {
        return pages;
    }

    public int previousSlot() {
        return previousSlot;
    }

    public int nextSlot() {
        return nextSlot;
    }

    public int backSlot() {
        return backSlot;
    }

    public String itemAt(int slot) {
        return items.get(slot);
    }
}
