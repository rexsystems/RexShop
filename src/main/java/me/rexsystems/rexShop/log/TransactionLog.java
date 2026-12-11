package me.rexsystems.rexShop.log;

import me.rexsystems.rexShop.RexShop;
import me.rexsystems.rexShop.util.SchedulerUtils;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Appends one line per trade to {@code logs/YYYY-MM-DD.log}, off the main thread.
 */
public final class TransactionLog {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RexShop plugin;
    private final File folder;
    private final Object writeLock = new Object();

    public TransactionLog(RexShop plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "logs");
    }

    public void log(String type, UUID playerId, String playerName, String itemId, int amount, BigDecimal total) {
        var settings = plugin.getConfigManager().settings();
        if (!settings.logTransactions() && !settings.logToConsole()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String line = line(now, type, playerId, playerName, itemId, amount, total);
        if (settings.logToConsole()) {
            plugin.getLogger().info(line);
        }
        if (settings.logTransactions()) {
            File file = new File(folder, now.format(DAY) + ".log");
            SchedulerUtils.runAsync(plugin, () -> append(file, line));
        }
    }

    public static String line(LocalDateTime time, String type, UUID playerId, String playerName, String itemId,
                              int amount, BigDecimal total) {
        return time.format(TIME) + " | " + type + " | " + playerName + " (" + playerId + ") | "
                + itemId + " x" + amount + " | " + total.toPlainString();
    }

    private void append(File file, String line) {
        synchronized (writeLock) {
            try {
                if (!folder.exists() && !folder.mkdirs()) {
                    throw new IOException("Could not create " + folder);
                }
                Files.writeString(file.toPath(), line + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not write the transaction log: " + ex.getMessage());
            }
        }
    }
}
