package lt.kodari.warehouse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RaceBridge {
    private final WarehousePlugin plugin;

    public RaceBridge(WarehousePlugin plugin) {
        this.plugin = plugin;
    }

    public RaceInfo getRace(Player player) {
        Plugin racePlugin = findRacePlugin();
        if (racePlugin == null) {
            return null;
        }
        try {
            Object manager = racePlugin.getClass().getMethod("getRaceManager").invoke(racePlugin);
            Object race = manager.getClass().getMethod("getRace", Player.class).invoke(manager, player);
            if (race == null) {
                return null;
            }
            String id = String.valueOf(race.getClass().getMethod("getId").invoke(race));
            String displayName = String.valueOf(race.getClass().getMethod("getDisplayName").invoke(race));
            return new RaceInfo(id, displayName);
        } catch (ReflectiveOperationException | LinkageError exception) {
            plugin.getLogger().warning("Nepavyko gauti rasės iš RaceBorder API: " + exception.getMessage());
            return null;
        }
    }

    public boolean isAvailable() {
        Plugin racePlugin = findRacePlugin();
        return racePlugin != null;
    }

    private Plugin findRacePlugin() {
        Plugin named = Bukkit.getPluginManager().getPlugin("RaceBorder");
        if (hasRaceManager(named)) {
            return named;
        }
        for (Plugin candidate : Bukkit.getPluginManager().getPlugins()) {
            if (hasRaceManager(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean hasRaceManager(Plugin candidate) {
        if (candidate == null || !candidate.isEnabled()) {
            return false;
        }
        try {
            Method method = candidate.getClass().getMethod("getRaceManager");
            return method.getReturnType() != Void.TYPE;
        } catch (NoSuchMethodException | LinkageError ignored) {
            return false;
        }
    }

    public record RaceInfo(String id, String displayName) {
    }
}