package me.rexsystems.rexShop.menu;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.MenuSpecs;
import me.rexsystems.rexShop.shop.ShopCategory;
import me.rexsystems.rexShop.shop.ShopService;
import me.rexsystems.rexShop.util.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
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
 * The category picker.
 */
public final class MainMenu implements InventoryHolder {

    private final MenuSpecs.Main spec;
    private final Map<Integer, String> categories = new HashMap<>();
    private final Inventory inventory;

    private MainMenu(RexShop plugin, Player player) {
        ShopService service = plugin.service();
        this.spec = service.settings().menus().main();
        int size = spec.rows() * 9;
        this.inventory = Bukkit.createInventory(this, size, MessageService.parse(spec.title()));
        MenuItems.fill(inventory, spec.filler(), 0, size);

        int next = 0;
        for (ShopCategory category : service.catalog().categories()) {
            int slot = category.slot();
            if (slot < 0 || slot >= size || categories.containsKey(slot) || slot == spec.close().slot()) {
                while (next < size && (categories.containsKey(next) || next == spec.close().slot())) {
                    next++;
                }
                if (next >= size) {
                    plugin.getLogger().warning("The main shop menu is too small for every category. Add rows in menus.main.rows.");
                    break;
                }
                slot = next;
            }
            List<String> lore = new ArrayList<>(category.lore());
            if (!service.canOpen(player, category)) {
                lore.addAll(spec.lockedLore());
            }
            Map<String, String> values = Map.of(
                    "category", category.name(),
                    "items", String.valueOf(category.items().size()));
            ItemStack icon = new ItemStack(MenuItems.material(category.icon(), Material.CHEST));
            MenuItems.decorate(icon, category.name(), lore, values);
            inventory.setItem(slot, icon);
            categories.put(slot, category.id());
        }
        if (spec.close().shown()) {
            MenuItems.put(inventory, spec.close(), spec.close().slot(), Map.of());
        }
    }

    public static void open(RexShop plugin, Player player) {
        player.openInventory(new MainMenu(plugin, player).getInventory());
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public MenuSpecs.Main spec() {
        return spec;
    }

    public String categoryAt(int slot) {
        return categories.get(slot);
    }
}
