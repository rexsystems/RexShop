package me.rexsystems.rexShop.command;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.config.Settings;
import me.rexsystems.rexShop.menu.CategoryMenu;
import me.rexsystems.rexShop.menu.MainMenu;
import me.rexsystems.rexShop.shop.ShopCategory;
import me.rexsystems.rexShop.shop.ShopItem;
import me.rexsystems.rexShop.shop.ShopService;
import me.rexsystems.rexShop.util.MessageService;
import me.rexsystems.rexShop.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /shop [category], /shop open &lt;player&gt; [category], /shop price &lt;item&gt;, /shop resetprices, /shop reload
 */
public final class ShopCommand implements CommandExecutor, TabCompleter {

    private final RexShop plugin;

    public ShopCommand(RexShop plugin) {
        this.plugin = plugin;
    }

    private ShopService service() {
        return plugin.service();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            return open(sender, null);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "open" -> openFor(sender, args);
            case "price", "worth" -> price(sender, args);
            case "resetprices", "resetprice" -> resetPrices(sender, args);
            case "reload" -> reload(sender);
            default -> open(sender, args[0]);
        };
    }

    private boolean help(CommandSender sender) {
        Settings s = service().settings();
        service().send(sender, "help-header", Map.of());
        for (String line : s.help()) {
            MessageService.send(sender, line);
        }
        if (sender.hasPermission("rexshop.admin")) {
            for (String line : s.adminHelp()) {
                MessageService.send(sender, line);
            }
        }
        return true;
    }

    private boolean open(CommandSender sender, String categoryId) {
        if (!(sender instanceof Player player)) {
            if (categoryId == null) {
                return help(sender);
            }
            service().send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexshop.use")) {
            service().send(sender, "no-permission", Map.of());
            return true;
        }
        if (!service().settings().enabled()) {
            service().send(sender, "disabled", Map.of());
            return true;
        }
        return show(sender, player, categoryId);
    }

    private boolean show(CommandSender sender, Player player, String categoryId) {
        if (categoryId == null) {
            SchedulerUtils.runForPlayer(plugin, player, () -> MainMenu.open(plugin, player));
            return true;
        }
        ShopCategory category = service().catalog().category(categoryId);
        if (category == null) {
            service().send(sender, "unknown-category", Map.of("input", categoryId));
            return true;
        }
        if (!service().canOpen(player, category)) {
            service().send(sender, "category-locked", Map.of("category", category.name()));
            return true;
        }
        SchedulerUtils.runForPlayer(plugin, player, () -> CategoryMenu.open(plugin, player, category, 0));
        return true;
    }

    private boolean openFor(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexshop.admin")) {
            service().send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length < 2) {
            service().send(sender, "usage-open", Map.of());
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            service().send(sender, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        show(sender, target, args.length >= 3 ? args[2] : null);
        if (sender != target) {
            service().send(sender, "opened-for", Map.of("player", target.getName()));
        }
        return true;
    }

    private boolean price(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexshop.use")) {
            service().send(sender, "no-permission", Map.of());
            return true;
        }
        ShopItem item;
        if (args.length >= 2) {
            item = service().catalog().item(args[1]);
            if (item == null) {
                service().send(sender, "unknown-item", Map.of("input", args[1]));
                return true;
            }
        } else if (sender instanceof Player player) {
            var hand = player.getInventory().getItemInMainHand();
            item = hand.getType().isAir() ? null : findByMaterial(hand.getType());
            if (item == null) {
                service().send(sender, "hand-not-sellable", Map.of("item",
                        hand.getType().isAir() ? "-" : ShopItem.prettyName(hand.getType().name())));
                return true;
            }
        } else {
            service().send(sender, "usage-price", Map.of());
            return true;
        }
        Settings s = service().settings();
        service().send(sender, "price", Map.of(
                "item", item.displayName(),
                "buy", item.buyable() ? s.money(service().buyPrice(item, 1)) : "-",
                "sell", item.sellable() ? s.money(service().sellPrice(item, 1)) : "-",
                "trend", item.rules().dynamic() ? service().trend(item) : ""));
        return true;
    }

    private ShopItem findByMaterial(org.bukkit.Material material) {
        ShopItem sellable = service().catalog().sellable(material);
        if (sellable != null) {
            return sellable;
        }
        for (ShopItem item : service().catalog().items()) {
            if (item.material() == material) {
                return item;
            }
        }
        return null;
    }

    private boolean resetPrices(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexshop.admin")) {
            service().send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length >= 2 && !args[1].equalsIgnoreCase("all")) {
            ShopItem item = service().catalog().item(args[1]);
            if (item == null) {
                service().send(sender, "unknown-item", Map.of("input", args[1]));
                return true;
            }
            service().market().reset(item.id());
            service().saveIfDirty();
            service().send(sender, "prices-reset", Map.of("item", item.displayName()));
            return true;
        }
        int count = service().market().resetAll();
        service().saveIfDirty();
        service().send(sender, "prices-reset-all", Map.of("count", String.valueOf(count)));
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission("rexshop.admin")) {
            service().send(sender, "no-permission", Map.of());
            return true;
        }
        plugin.reloadPlugin();
        service().send(sender, "reload", Map.of(
                "categories", String.valueOf(service().catalog().categories().size()),
                "items", String.valueOf(service().catalog().items().size())));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("help", "price"));
            for (ShopCategory category : service().catalog().categories()) {
                if (service().canOpen(sender, category)) {
                    options.add(category.id());
                }
            }
            if (sender.hasPermission("rexshop.admin")) {
                options.addAll(List.of("open", "resetprices", "reload"));
            }
            return filter(options, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("price") || sub.equals("worth")) {
                return filter(itemIds(), args[1]);
            }
            if (sub.startsWith("resetprice") && sender.hasPermission("rexshop.admin")) {
                List<String> ids = itemIds();
                ids.add(0, "all");
                return filter(ids, args[1]);
            }
            if (sub.equals("open") && sender.hasPermission("rexshop.admin")) {
                List<String> names = new ArrayList<>();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    names.add(player.getName());
                }
                return filter(names, args[1]);
            }
        }
        if (args.length == 3 && sub.equals("open") && sender.hasPermission("rexshop.admin")) {
            List<String> ids = new ArrayList<>();
            for (ShopCategory category : service().catalog().categories()) {
                ids.add(category.id());
            }
            return filter(ids, args[2]);
        }
        return List.of();
    }

    private List<String> itemIds() {
        List<String> ids = new ArrayList<>();
        for (ShopItem item : service().catalog().items()) {
            ids.add(item.id());
        }
        return ids;
    }

    static List<String> filter(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                out.add(option);
            }
        }
        return out;
    }
}
