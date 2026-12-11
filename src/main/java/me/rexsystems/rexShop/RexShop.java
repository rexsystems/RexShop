package me.rexsystems.rexShop;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexShop.command.SellCommand;
import me.rexsystems.rexShop.command.ShopCommand;
import me.rexsystems.rexShop.config.ConfigManager;
import me.rexsystems.rexShop.economy.VaultHook;
import me.rexsystems.rexShop.log.TransactionLog;
import me.rexsystems.rexShop.menu.MenuListener;
import me.rexsystems.rexShop.papi.RexShopPlaceholders;
import me.rexsystems.rexShop.price.Market;
import me.rexsystems.rexShop.price.MarketStore;
import me.rexsystems.rexShop.shop.ShopService;
import me.rexsystems.rexShop.util.SchedulerUtils;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class RexShop extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36011;

    private ConfigManager configManager;
    private Market market;
    private MarketStore store;
    private ShopService service;
    private ScheduledTask saveTask;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.market = new Market();
        this.store = new MarketStore(new File(getDataFolder(), "prices.yml"), getLogger());
        this.store.load(market);
        this.service = new ShopService(this, market, store, new TransactionLog(this));

        getServer().getPluginManager().registerEvents(new MenuListener(this), this);

        ShopCommand shop = new ShopCommand(this);
        register("rexshop", shop, shop);
        SellCommand sell = new SellCommand(this);
        register("rexsell", sell, sell);

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RexShopPlaceholders(this).register();
        }

        scheduleSaves();

        new Metrics(this, BSTATS_PLUGIN_ID);

        // Vault economies often register late, so check once the server has finished starting.
        SchedulerUtils.runSyncLater(this, () -> {
            if (!VaultHook.available()) {
                getLogger().warning("No Vault economy found. Nothing can be bought or sold until one is installed.");
            }
        }, 20L);

        getLogger().info("RexShop enabled with " + configManager.catalog().categories().size() + " categories and "
                + configManager.catalog().items().size() + " items.");
    }

    @Override
    public void onDisable() {
        if (saveTask != null) {
            saveTask.cancel();
        }
        if (store != null && market != null) {
            store.save(market);
        }
        getLogger().info("RexShop disabled.");
    }

    public void reloadPlugin() {
        configManager.reload();
        scheduleSaves();
    }

    private void scheduleSaves() {
        if (saveTask != null) {
            saveTask.cancel();
        }
        long period = configManager.settings().saveIntervalMinutes() * 60L * 20L;
        this.saveTask = SchedulerUtils.runSyncRepeating(this, () -> service.saveIfDirty(), period, period);
    }

    private void register(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(completer);
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ShopService service() {
        return service;
    }
}
