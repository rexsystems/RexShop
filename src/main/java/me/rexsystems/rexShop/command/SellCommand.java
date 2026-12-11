package me.rexsystems.rexShop.command;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.shop.ShopService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /sell hand [amount] and /sell all
 */
public final class SellCommand implements CommandExecutor, TabCompleter {

    private final RexShop plugin;

    public SellCommand(RexShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        ShopService service = plugin.service();
        if (!(sender instanceof Player player)) {
            service.send(sender, "players-only", Map.of());
            return true;
        }
        if (args.length == 0) {
            service.send(sender, "usage-sell", Map.of());
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "hand", "h" -> {
                int amount = -1;
                if (args.length >= 2) {
                    try {
                        amount = Integer.parseInt(args[1].trim());
                    } catch (NumberFormatException ex) {
                        amount = 0;
                    }
                    if (amount < 1) {
                        service.send(sender, "invalid-amount", Map.of("input", args[1]));
                        return true;
                    }
                }
                service.sellHand(player, amount);
            }
            case "all", "inventory", "inv" -> service.sellAll(player);
            default -> service.send(sender, "usage-sell", Map.of());
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return ShopCommand.filter(List.of("hand", "all"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("hand")) {
            return ShopCommand.filter(List.of("1", "16", "32", "64"), args[1]);
        }
        return List.of();
    }
}
