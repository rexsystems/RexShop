package me.rexsystems.rexShop.util;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class MessageService {

    private MessageService() {
    }

    public static Component parse(String input) {
        return TextParser.parse(input);
    }

    /**
     * Item names, category names and the price trend come from the config and may hold their own colors,
     * so they go in as they are. Every other value is escaped, so text typed by players can't add tags.
     */
    static final Set<String> CONFIG_VALUES = Set.of("item", "category", "trend");

    public static Component parse(String input, Map<String, String> placeholders) {
        return TextParser.parse(fill(input, placeholders));
    }

    static String fill(String input, Map<String, String> placeholders) {
        String value = input == null ? "" : input;
        if (placeholders == null || placeholders.isEmpty()) {
            return value;
        }
        Map<String, String> escaped = new HashMap<>();
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            if (CONFIG_VALUES.contains(entry.getKey())) {
                String raw = entry.getValue() == null ? "" : entry.getValue();
                value = value.replace("{" + entry.getKey() + "}", raw).replace("%" + entry.getKey() + "%", raw);
            } else {
                escaped.put(entry.getKey(), entry.getValue());
            }
        }
        return TextParser.apply(value, escaped);
    }

    public static void send(CommandSender sender, String message) {
        if (sender == null || message == null || message.isBlank()) {
            return;
        }
        sender.sendMessage(parse(message));
    }

    public static void send(CommandSender sender, String message, Map<String, String> placeholders) {
        if (sender == null || message == null || message.isBlank()) {
            return;
        }
        sender.sendMessage(parse(message, placeholders));
    }

    public static void actionBar(Player player, String message, Map<String, String> placeholders) {
        if (player == null || message == null || message.isBlank()) {
            return;
        }
        player.sendActionBar(parse(message, placeholders));
    }
}
