package me.rexsystems.rexShop.menu;

import me.rexsystems.rexShop.config.MenuButton;
import me.rexsystems.rexShop.util.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds menu items from config text.
 */
final class MenuItems {

    private MenuItems() {
    }

    static Material material(String name, Material fallback) {
        Material material = name == null ? null : Material.matchMaterial(name);
        if (material == null || !material.isItem() || material.isAir()) {
            return fallback;
        }
        return material;
    }

    static ItemStack item(String materialName, String name, List<String> lore, Map<String, String> values) {
        ItemStack item = new ItemStack(material(materialName, Material.GRAY_STAINED_GLASS_PANE));
        decorate(item, name, lore, values);
        return item;
    }

    static ItemStack filler(String materialName) {
        return item(materialName, " ", List.of(), Map.of());
    }

    static void fill(Inventory inventory, String materialName, int from, int to) {
        ItemStack filler = filler(materialName);
        for (int slot = Math.max(0, from); slot < Math.min(to, inventory.getSize()); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    static void put(Inventory inventory, MenuButton button, int slot, Map<String, String> values) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        inventory.setItem(slot, item(button.material(), button.name(), button.lore(), values));
    }

    /**
     * Sets the name (when given) and lore. A null name keeps the vanilla item name.
     */
    static void decorate(ItemStack item, String name, List<String> lore, Map<String, String> values) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (name != null) {
            meta.displayName(plain(MessageService.parse(name, values)));
        }
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(plain(MessageService.parse(line, values)));
        }
        meta.lore(lines);
        item.setItemMeta(meta);
    }

    static Component plain(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
