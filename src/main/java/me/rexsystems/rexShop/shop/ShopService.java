package me.rexsystems.rexShop.shop;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.Settings;
import me.rexsystems.rexShop.config.SoundSpec;
import me.rexsystems.rexShop.economy.VaultHook;
import me.rexsystems.rexShop.log.TransactionLog;
import me.rexsystems.rexShop.price.DynamicPricing;
import me.rexsystems.rexShop.price.Market;
import me.rexsystems.rexShop.price.MarketStore;
import me.rexsystems.rexShop.util.MessageService;
import me.rexsystems.rexShop.util.SchedulerUtils;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Buying and selling. Every method here runs on the player's own thread (their region on Folia).
 */
public final class ShopService {

    private static final int STORAGE_SLOTS = 36;

    private final RexShop plugin;
    private final Market market;
    private final MarketStore store;
    private final TransactionLog log;

    public ShopService(RexShop plugin, Market market, MarketStore store, TransactionLog log) {
        this.plugin = plugin;
        this.market = market;
        this.store = store;
        this.log = log;
    }

    public Settings settings() {
        return plugin.getConfigManager().settings();
    }

    public ShopCatalog catalog() {
        return plugin.getConfigManager().catalog();
    }

    public Market market() {
        return market;
    }

    // ---- prices ----

    public double pressure(ShopItem item) {
        if (!item.rules().dynamic()) {
            return 0.0;
        }
        return market.pressure(item.id(), item.rules().halfLifeMillis(), System.currentTimeMillis());
    }

    public BigDecimal buyPrice(ShopItem item, int amount) {
        return DynamicPricing.buyTotal(item.buyPrice(), pressure(item), amount, item.rules());
    }

    public BigDecimal sellPrice(ShopItem item, int amount) {
        return DynamicPricing.sellTotal(item.sellPrice(), pressure(item), amount, item.rules());
    }

    public String trend(ShopItem item) {
        return settings().trend(pressure(item), item.rules());
    }

    // ---- access ----

    public boolean canOpen(CommandSender sender, ShopCategory category) {
        return !category.locked() || sender.hasPermission(category.permission());
    }

    public boolean canTrade(CommandSender sender, ShopItem item) {
        if (item.permission() != null && !item.permission().isBlank() && !sender.hasPermission(item.permission())) {
            return false;
        }
        ShopCategory category = catalog().category(item.categoryId());
        return category == null || canOpen(sender, category);
    }

    // ---- inventory ----

    /**
     * Whether a stack counts as the shop item. With only-plain-items on, renamed, enchanted, damaged
     * or filled items (like a shulker box with items inside) don't count.
     */
    public boolean matches(ItemStack stack, ShopItem item) {
        if (stack == null || stack.getType() != item.material() || stack.getAmount() <= 0) {
            return false;
        }
        return !settings().onlyPlainItems() || stack.isSimilar(new ItemStack(item.material()));
    }

    public int freeSpace(Player player, ShopItem item) {
        ItemStack template = new ItemStack(item.material());
        int max = item.maxStack();
        int space = 0;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) {
                space += max;
            } else if (stack.isSimilar(template)) {
                space += Math.max(0, max - stack.getAmount());
            }
        }
        return space;
    }

    public int count(Player player, ShopItem item) {
        int total = 0;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (matches(stack, item)) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    public int maxBuy(Player player, ShopItem item) {
        int limit = Math.min(settings().maxPerTransaction(), freeSpace(player, item));
        if (limit <= 0 || !VaultHook.available()) {
            return Math.max(0, limit);
        }
        BigDecimal balance = VaultHook.balance(player);
        return DynamicPricing.affordable(item.buyPrice(), pressure(item), limit, balance, item.rules());
    }

    public int maxSell(Player player, ShopItem item) {
        return Math.min(settings().maxPerTransaction(), count(player, item));
    }

    // ---- trades ----

    public boolean buy(Player player, ShopItem item, int requested) {
        Settings s = settings();
        if (!ready(player, "rexshop.buy")) {
            return false;
        }
        if (!item.buyable()) {
            send(player, "not-buyable", Map.of("item", item.displayName()));
            return fail(player);
        }
        if (!canTrade(player, item)) {
            send(player, "item-locked", Map.of("item", item.displayName()));
            return fail(player);
        }
        int amount = Math.max(1, Math.min(requested, s.maxPerTransaction()));
        int space = freeSpace(player, item);
        if (space < amount) {
            send(player, "no-space", Map.of("item", item.displayName(), "amount", String.valueOf(amount),
                    "space", String.valueOf(space)));
            return fail(player);
        }
        BigDecimal cost = buyPrice(item, amount);
        if (!VaultHook.has(player, cost)) {
            send(player, "not-enough-money", Map.of("item", item.displayName(), "amount", String.valueOf(amount),
                    "cost", s.money(cost)));
            return fail(player);
        }
        if (!VaultHook.withdraw(player, cost)) {
            send(player, "buy-failed", Map.of("item", item.displayName()));
            return fail(player);
        }
        if (item.rules().dynamic()) {
            market.record(item.id(), amount, item.rules().halfLifeMillis(), System.currentTimeMillis());
        }
        give(player, item, amount);
        log.log("BUY", player.getUniqueId(), player.getName(), item.id(), amount, cost);
        send(player, "bought", Map.of("item", item.displayName(), "amount", String.valueOf(amount),
                "total", s.money(cost)));
        play(player, "buy");
        return true;
    }

    public boolean sell(Player player, ShopItem item, int requested) {
        Settings s = settings();
        if (!ready(player, "rexshop.sell")) {
            return false;
        }
        if (!item.sellable()) {
            send(player, "not-sellable", Map.of("item", item.displayName()));
            return fail(player);
        }
        if (!canTrade(player, item)) {
            send(player, "item-locked", Map.of("item", item.displayName()));
            return fail(player);
        }
        int amount = Math.min(Math.min(requested, s.maxPerTransaction()), count(player, item));
        if (amount <= 0) {
            send(player, "none-to-sell", Map.of("item", item.displayName()));
            return fail(player);
        }
        BigDecimal payout = sellPrice(item, amount);
        if (!payOut(player, item, amount, payout)) {
            return fail(player);
        }
        send(player, "sold", Map.of("item", item.displayName(), "amount", String.valueOf(amount),
                "total", s.money(payout)));
        play(player, "sell");
        return true;
    }

    /**
     * Sells what the player holds in their main hand. {@code requested} below 1 sells the whole stack.
     */
    public void sellHand(Player player, int requested) {
        Settings s = settings();
        if (!ready(player, "rexshop.sell.hand")) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        int slot = inventory.getHeldItemSlot();
        ItemStack hand = inventory.getItem(slot);
        if (hand == null || hand.getType().isAir()) {
            send(player, "hand-empty", Map.of());
            fail(player);
            return;
        }
        ShopItem item = catalog().sellable(hand.getType());
        if (item == null || !matches(hand, item)) {
            send(player, "hand-not-sellable", Map.of("item", ShopItem.prettyName(hand.getType().name())));
            fail(player);
            return;
        }
        if (!canTrade(player, item)) {
            send(player, "item-locked", Map.of("item", item.displayName()));
            fail(player);
            return;
        }
        int amount = requested < 1 ? hand.getAmount() : Math.min(requested, hand.getAmount());
        amount = Math.min(amount, s.maxPerTransaction());
        BigDecimal payout = sellPrice(item, amount);
        Map<Integer, Integer> take = Map.of(slot, amount);
        if (!payOut(player, item, take, amount, payout)) {
            fail(player);
            return;
        }
        send(player, "sold", Map.of("item", item.displayName(), "amount", String.valueOf(amount),
                "total", s.money(payout)));
        play(player, "sell");
    }

    /**
     * Sells every sellable item in the main inventory (not armor or the off hand).
     */
    public void sellAll(Player player) {
        Settings s = settings();
        if (!ready(player, "rexshop.sell.all")) {
            return;
        }
        Map<ShopItem, Integer> found = new LinkedHashMap<>();
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            ShopItem item = catalog().sellable(stack.getType());
            if (item != null && matches(stack, item) && canTrade(player, item)) {
                found.merge(item, stack.getAmount(), Integer::sum);
            }
        }
        if (found.isEmpty()) {
            send(player, "sell-all-none", Map.of());
            fail(player);
            return;
        }
        BigDecimal total = BigDecimal.ZERO;
        int items = 0;
        for (Map.Entry<ShopItem, Integer> entry : found.entrySet()) {
            ShopItem item = entry.getKey();
            int amount = entry.getValue();
            BigDecimal payout = sellPrice(item, amount);
            if (!payOut(player, item, amount, payout)) {
                continue;
            }
            total = total.add(payout);
            items += amount;
            if (s.sellAllDetails()) {
                MessageService.send(player, s.message("sold-all-line"), Map.of(
                        "item", item.displayName(), "amount", String.valueOf(amount), "total", s.money(payout)));
            }
        }
        if (items == 0) {
            fail(player);
            return;
        }
        send(player, "sold-all", Map.of("items", String.valueOf(items), "total", s.money(total)));
        play(player, "sell");
    }

    /**
     * Takes {@code amount} matching items from the inventory, pays the player, and records the trade.
     * Gives the items back if the economy refuses the deposit.
     */
    private boolean payOut(Player player, ShopItem item, int amount, BigDecimal payout) {
        Map<Integer, Integer> take = new HashMap<>();
        int left = amount;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < STORAGE_SLOTS && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (matches(stack, item)) {
                int use = Math.min(left, stack.getAmount());
                take.put(slot, use);
                left -= use;
            }
        }
        if (left > 0) {
            send(player, "none-to-sell", Map.of("item", item.displayName()));
            return false;
        }
        return payOut(player, item, take, amount, payout);
    }

    private boolean payOut(Player player, ShopItem item, Map<Integer, Integer> take, int amount, BigDecimal payout) {
        PlayerInventory inventory = player.getInventory();
        Map<Integer, ItemStack> before = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : take.entrySet()) {
            ItemStack stack = inventory.getItem(entry.getKey());
            if (stack == null) {
                continue;
            }
            before.put(entry.getKey(), stack.clone());
            int remaining = stack.getAmount() - entry.getValue();
            if (remaining <= 0) {
                inventory.setItem(entry.getKey(), null);
            } else {
                stack.setAmount(remaining);
                inventory.setItem(entry.getKey(), stack);
            }
        }
        if (!VaultHook.deposit(player, payout)) {
            for (Map.Entry<Integer, ItemStack> entry : before.entrySet()) {
                inventory.setItem(entry.getKey(), entry.getValue());
            }
            send(player, "sell-failed", Map.of("item", item.displayName()));
            return false;
        }
        if (item.rules().dynamic()) {
            market.record(item.id(), -amount, item.rules().halfLifeMillis(), System.currentTimeMillis());
        }
        log.log("SELL", player.getUniqueId(), player.getName(), item.id(), amount, payout);
        return true;
    }

    private void give(Player player, ShopItem item, int amount) {
        int left = amount;
        int max = item.maxStack();
        while (left > 0) {
            int size = Math.min(max, left);
            left -= size;
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack(item.material(), size));
            for (ItemStack extra : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), extra);
            }
        }
    }

    private boolean ready(Player player, String permission) {
        Settings s = settings();
        if (!s.enabled()) {
            send(player, "disabled", Map.of());
            return fail(player);
        }
        if (!player.hasPermission(permission)) {
            send(player, "no-permission", Map.of());
            return fail(player);
        }
        if (!VaultHook.available()) {
            send(player, "economy-missing", Map.of());
            return fail(player);
        }
        return true;
    }

    private boolean fail(Player player) {
        play(player, "error");
        return false;
    }

    public void play(Player player, String key) {
        SoundSpec sound = settings().sound(key);
        if (sound != null) {
            sound.play(player);
        }
    }

    public void send(CommandSender sender, String key, Map<String, String> values) {
        MessageService.send(sender, settings().prefixed(key), values);
    }

    // ---- saving ----

    public void saveIfDirty() {
        if (market.dirty()) {
            SchedulerUtils.runAsync(plugin, () -> store.save(market));
        }
    }

    public void saveNow() {
        store.save(market);
    }

    /**
     * A material the player can sell with /sell, if any.
     */
    public ShopItem sellable(Material material) {
        return catalog().sellable(material);
    }
}
