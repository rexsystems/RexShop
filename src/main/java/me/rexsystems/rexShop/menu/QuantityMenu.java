package me.rexsystems.rexShop.menu;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.MenuSpecs;
import me.rexsystems.rexShop.config.Settings;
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
import java.util.List;
import java.util.Map;

/**
 * Picks how many to buy or sell. The window stays open after a trade so the player can repeat it.
 */
public final class QuantityMenu implements InventoryHolder {

    public enum Mode { BUY, SELL }

    private final RexShop plugin;
    private final String itemId;
    private final Mode mode;
    private final String categoryId;
    private final int categoryPage;
    private final Inventory inventory;
    private int amount;

    private QuantityMenu(RexShop plugin, ShopItem item, Mode mode, int categoryPage) {
        this.plugin = plugin;
        this.itemId = item.id();
        this.mode = mode;
        this.categoryId = item.categoryId();
        this.categoryPage = categoryPage;
        MenuSpecs.Quantity spec = spec();
        String title = mode == Mode.BUY ? spec.buyTitle() : spec.sellTitle();
        this.inventory = Bukkit.createInventory(this, spec.size(),
                MessageService.parse(title, Map.of("item", item.displayName())));
        this.amount = 1;
    }

    public static void open(RexShop plugin, Player player, ShopItem item, Mode mode, int categoryPage) {
        QuantityMenu menu = new QuantityMenu(plugin, item, mode, categoryPage);
        menu.render(player);
        player.openInventory(menu.getInventory());
    }

    private MenuSpecs.Quantity spec() {
        return plugin.service().settings().menus().quantity();
    }

    public ShopItem item() {
        return plugin.service().catalog().item(itemId);
    }

    /**
     * Redraws every slot with the current amount and prices.
     */
    public void render(Player player) {
        ShopService service = plugin.service();
        Settings settings = service.settings();
        MenuSpecs.Quantity spec = settings.menus().quantity();
        ShopItem item = item();
        if (item == null) {
            return;
        }
        amount = Math.max(1, Math.min(amount, settings.maxPerTransaction()));

        MenuItems.fill(inventory, spec.filler(), 0, inventory.getSize());

        Map<String, String> values = new java.util.HashMap<>(CategoryMenu.values(service, settings, item));
        values.put("amount", String.valueOf(amount));
        values.put("total", settings.money(mode == Mode.BUY ? service.buyPrice(item, amount) : service.sellPrice(item, amount)));
        values.put("have", String.valueOf(service.count(player, item)));
        values.put("max", String.valueOf(mode == Mode.BUY ? service.maxBuy(player, item) : service.maxSell(player, item)));

        ItemStack preview = new ItemStack(item.material(), Math.max(1, Math.min(amount, item.maxStack())));
        List<String> lore = new ArrayList<>(item.lore());
        lore.addAll(mode == Mode.BUY ? spec.buyLore() : spec.sellLore());
        MenuItems.decorate(preview, item.hasName() ? item.name() : null, lore, values);
        inventory.setItem(spec.itemSlot(), preview);

        for (MenuSpecs.AmountButton button : spec.amounts()) {
            int shown = Math.max(1, Math.min(Math.abs(button.change()), 64));
            ItemStack stack = new ItemStack(MenuItems.material(button.material(),
                    org.bukkit.Material.GRAY_STAINED_GLASS_PANE), shown);
            MenuItems.decorate(stack, button.name(), List.of(), values);
            inventory.setItem(button.slot(), stack);
        }
        if (spec.confirm().shown()) {
            MenuItems.put(inventory, spec.confirm(), spec.confirm().slot(), values);
        }
        if (spec.max().shown()) {
            MenuItems.put(inventory, spec.max(), spec.max().slot(), values);
        }
        if (spec.back().shown()) {
            MenuItems.put(inventory, spec.back(), spec.back().slot(), values);
        }
    }

    /**
     * @return true when the click was on one of this menu's controls.
     */
    public boolean click(Player player, int slot) {
        MenuSpecs.Quantity spec = spec();
        ShopService service = plugin.service();
        ShopItem item = item();
        if (item == null) {
            player.closeInventory();
            return true;
        }
        for (MenuSpecs.AmountButton button : spec.amounts()) {
            if (button.slot() == slot) {
                amount = Math.max(1, amount + button.change());
                service.play(player, "click");
                render(player);
                return true;
            }
        }
        if (slot == spec.max().slot() && spec.max().shown()) {
            int max = mode == Mode.BUY ? service.maxBuy(player, item) : service.maxSell(player, item);
            amount = Math.max(1, max);
            service.play(player, "click");
            render(player);
            return true;
        }
        if (slot == spec.confirm().slot() && spec.confirm().shown()) {
            if (mode == Mode.BUY) {
                service.buy(player, item, amount);
            } else {
                service.sell(player, item, amount);
            }
            render(player);
            return true;
        }
        return false;
    }

    public boolean isBack(int slot) {
        MenuSpecs.Quantity spec = spec();
        return spec.back().shown() && slot == spec.back().slot();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public String categoryId() {
        return categoryId;
    }

    public int categoryPage() {
        return categoryPage;
    }
}
