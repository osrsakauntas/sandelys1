package lt.kodari.warehouse;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

public final class WarehousePlugin extends JavaPlugin {
    private WarehouseManager warehouseManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        warehouseManager = new WarehouseManager(this);
        getServer().getPluginManager().registerEvents(new WarehouseListener(warehouseManager), this);

        WarehouseCommand command = new WarehouseCommand(warehouseManager);
        getCommand("sandelys").setExecutor(command);
        getCommand("sandelys").setTabCompleter(command);

        CrystalRegionCommand crystalRegionCommand = new CrystalRegionCommand(warehouseManager);
        getCommand("kristaluzona").setExecutor(crystalRegionCommand);
        getCommand("kristaluzona").setTabCompleter(crystalRegionCommand);
        warehouseManager.startScheduler();
    }

    @Override
    public void onDisable() {
        if (warehouseManager != null) {
            warehouseManager.shutdown();
        }
        Bukkit.getScheduler().cancelTasks(this);
    }

    public boolean isCrystalEffectDisabledAt(Location location) {
        return warehouseManager != null && warehouseManager.isInsideCrystalProtectionRegion(location);
    }
}