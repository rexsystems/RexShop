package me.rexsystems.rexShop.price;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Reads and writes {@code prices.yml}. Writes go to a temp file first, then replace the old file.
 */
public final class MarketStore {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();

    public MarketStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load(Market market) {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection items = yaml.getConfigurationSection("items");
        if (items == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (String id : items.getKeys(false)) {
            ConfigurationSection entry = items.getConfigurationSection(id);
            if (entry == null) {
                continue;
            }
            market.restore(id, entry.getDouble("pressure", 0.0), entry.getLong("updated", now));
        }
    }

    public void save(Market market) {
        synchronized (writeLock) {
            Map<String, double[]> snapshot = market.snapshot();
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().setHeader(java.util.List.of(
                    "Price pressure per item. Positive = bought recently, negative = sold recently.",
                    "Use /shop resetprices instead of editing this while the server runs."));
            for (Map.Entry<String, double[]> e : snapshot.entrySet()) {
                yaml.set("items." + e.getKey() + ".pressure", Math.round(e.getValue()[0] * 10000.0) / 10000.0);
                yaml.set("items." + e.getKey() + ".updated", (long) e.getValue()[1]);
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException("Could not create " + parent);
                }
                Path temp = new File(parent, file.getName() + ".tmp").toPath();
                Files.writeString(temp, yaml.saveToString(), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicFailed) {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
            }
        }
    }
}
