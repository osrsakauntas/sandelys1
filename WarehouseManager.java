package lt.kodari.warehouse;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class WarehouseManager {
    private static final String PREFIX = "&6&lSANDĖLIS &8» &r";
    private static final String PRIZE_TITLE = ChatColor.GOLD + "Sandėlio prizai";

    private final WarehousePlugin plugin;
    private final RaceBridge raceBridge;
    private final BossBar bossBar;
    private BukkitTask schedulerTask;
    private boolean eventActive;
    private int progressSeconds;
    private String capturingRaceId;
    private String capturingRaceName;
    private LocalDate lastScheduledDate;

    public WarehouseManager(WarehousePlugin plugin) {
        this.plugin = plugin;
        this.raceBridge = new RaceBridge(plugin);
        this.bossBar = Bukkit.createBossBar("Sandėlio užėmimas", BarColor.GREEN, BarStyle.SOLID);
    }

    public void startScheduler() {
        schedulerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void shutdown() {
        eventActive = false;
        bossBar.removeAll();
        if (schedulerTask != null) {
            schedulerTask.cancel();
        }
    }

    private void tick() {
        checkSchedule();
        if (eventActive) {
            updateCapture();
        }
    }

    private void checkSchedule() {
        LocalDateTime now;
        try {
            now = LocalDateTime.now(ZoneId.of(plugin.getConfig().getString("schedule.timezone", "Europe/Vilnius")));
        } catch (Exception exception) {
            plugin.getLogger().warning("Neteisinga laiko juostos reikšmė (schedule.timezone); naudojama Europe/Vilnius.");
            now = LocalDateTime.now(ZoneId.of("Europe/Vilnius"));
        }
        if (lastScheduledDate != null && lastScheduledDate.equals(now.toLocalDate())) {
            return;
        }

        DayOfWeek scheduledDay;
        LocalTime scheduledTime;
        try {
            scheduledDay = DayOfWeek.valueOf(plugin.getConfig().getString("schedule.day", "SATURDAY").toUpperCase());
            scheduledTime = LocalTime.parse(plugin.getConfig().getString("schedule.time", "19:00"));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Neteisingai nustatyta savaitės diena arba laikas (schedule.day / schedule.time).");
            return;
        }

        if (now.getDayOfWeek() == scheduledDay && now.getHour() == scheduledTime.getHour()
                && now.getMinute() == scheduledTime.getMinute()) {
            if (startEvent(true)) {
                lastScheduledDate = now.toLocalDate();
            }
        }
    }

    public boolean startEvent(boolean scheduledRestart) {
        if (!isRegionConfigured()) {
            return false;
        }
        if (!raceBridge.isAvailable()) {
            return false;
        }
        if (eventActive && !scheduledRestart) {
            return false;
        }

        eventActive = true;
        progressSeconds = 0;
        capturingRaceId = null;
        capturingRaceName = null;
        bossBar.setProgress(0.0);
        bossBar.setTitle(color("&eSandėlis laisvas — įeikite į teritoriją ir pradėkite jį užiminėti!"));
        Bukkit.broadcastMessage(color(PREFIX + "&eSandėlis atidarytas! Rasių kova dėl jo užėmimo prasideda dabar."));
        return true;
    }

    public void stopEvent() {
        if (!eventActive) {
            return;
        }
        eventActive = false;
        progressSeconds = 0;
        capturingRaceId = null;
        capturingRaceName = null;
        bossBar.removeAll();
        Bukkit.broadcastMessage(color(PREFIX + "&cSandėlio įvykis sustabdytas administratoriaus."));
    }

    private void updateCapture() {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Set<Player> occupants = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isInside(player.getLocation())) {
                continue;
            }
            RaceBridge.RaceInfo race = raceBridge.getRace(player);
            if (race == null) {
                continue;
            }
            occupants.add(player);
            counts.merge(race.id(), 1, Integer::sum);
            names.put(race.id(), race.displayName());
        }

        for (Player player : new HashSet<>(bossBar.getPlayers())) {
            if (!occupants.contains(player)) {
                bossBar.removePlayer(player);
            }
        }
        occupants.forEach(bossBar::addPlayer);

        String leadingRace = null;
        int highestCount = 0;
        boolean tied = false;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > highestCount) {
                leadingRace = entry.getKey();
                highestCount = entry.getValue();
                tied = false;
            } else if (entry.getValue() == highestCount) {
                tied = true;
            }
        }

        if (highestCount == 0) {
            resetCapture();
            bossBar.setTitle(color("&eSandėlis laisvas — įeikite į teritoriją ir pradėkite jį užiminėti"));
            return;
        }
        if (tied) {
            bossBar.setTitle(color("&cDėl sandėlio vyksta kova — rasių žaidėjų skaičius vienodas"));
            return;
        }

        if (!leadingRace.equals(capturingRaceId)) {
            capturingRaceId = leadingRace;
            capturingRaceName = names.getOrDefault(leadingRace, leadingRace);
            progressSeconds = 0;
            Bukkit.broadcastMessage(color(PREFIX + "&eRasė &f" + capturingRaceName
                    + " &epradėjo sandėlio užėmimą!"));
        } else {
            capturingRaceName = names.getOrDefault(leadingRace, capturingRaceName);
        }

        progressSeconds++;
        int duration = Math.max(1, plugin.getConfig().getInt("capture.duration-seconds", 180));
        double progress = Math.min(1.0, (double) progressSeconds / duration);
        bossBar.setProgress(progress);
        bossBar.setTitle(color("&6" + capturingRaceName + " &eužiminėja sandėlį &7(" + progressSeconds + "/" + duration + " s)"));

        if (progressSeconds >= duration) {
            completeCapture(capturingRaceId, capturingRaceName);
        }
    }

    private void resetCapture() {
        progressSeconds = 0;
        capturingRaceId = null;
        capturingRaceName = null;
        bossBar.setProgress(0.0);
    }

    private void completeCapture(String raceId, String raceName) {
        eventActive = false;
        bossBar.removeAll();
        plugin.getConfig().set("last-winner", raceName);
        plugin.saveConfig();
        Bukkit.broadcastMessage(color(PREFIX + "&aRasė &f" + raceName + " &aužėmė sandėlį ir laimėjo prizą!"));
        giveRewardsToRace(raceId);
    }

    private void giveRewardsToRace(String raceId) {
        List<ItemStack> rewards = getRewards();
        if (rewards.isEmpty()) {
            Bukkit.broadcastMessage(color(PREFIX + "&cPrizai dar nenustatyti."));
            return;
        }
        int recipients = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            RaceBridge.RaceInfo race = raceBridge.getRace(player);
            if (race == null || !race.id().equals(raceId)) {
                continue;
            }
            recipients++;
            for (ItemStack reward : rewards) {
                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(reward.clone());
                leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            }
            player.sendMessage(color(PREFIX + "&aJūsų rasė užėmė sandėlį — prizas įteiktas!"));
        }
        if (recipients == 0) {
            Bukkit.broadcastMessage(color(PREFIX + "&ePrizai neįteikti: laimėjusios rasės žaidėjų šiuo metu nėra serveryje."));
        }
    }

    public List<ItemStack> getRewards() {
        List<ItemStack> rewards = new ArrayList<>();
        List<?> configured = plugin.getConfig().getList("rewards", List.of());
        for (Object value : configured) {
            if (value instanceof ItemStack item && !item.getType().isAir()) {
                rewards.add(item.clone());
            }
        }
        return rewards;
    }

    public void saveRewards(List<ItemStack> rewards) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack reward : rewards) {
            if (reward != null && !reward.getType().isAir()) {
                copy.add(reward.clone());
            }
        }
        plugin.getConfig().set("rewards", copy);
        plugin.saveConfig();
    }

    public boolean setPosition(Player player, int position) {
        Location location = player.getLocation();
        String root = "warehouse.pos" + position;
        plugin.getConfig().set("warehouse.world", location.getWorld().getName());
        plugin.getConfig().set(root + ".x", location.getBlockX());
        plugin.getConfig().set(root + ".y", location.getBlockY());
        plugin.getConfig().set(root + ".z", location.getBlockZ());
        plugin.saveConfig();
        return true;
    }

    public void setCrystalProtectionPosition(Player player, int position) {
        Location location = player.getLocation();
        String root = "crystal-protection.pos" + position;
        plugin.getConfig().set("crystal-protection.world", location.getWorld().getName());
        plugin.getConfig().set(root + ".x", location.getBlockX());
        plugin.getConfig().set(root + ".y", location.getBlockY());
        plugin.getConfig().set(root + ".z", location.getBlockZ());
        plugin.saveConfig();
    }

    public void deleteCrystalProtectionRegion() {
        plugin.getConfig().set("crystal-protection", null);
        plugin.saveConfig();
    }

    public boolean isInsideCrystalProtectionRegion(Location location) {
        if (location == null || location.getWorld() == null
                || !plugin.getConfig().contains("crystal-protection.pos1.x")
                || !plugin.getConfig().contains("crystal-protection.pos2.x")) {
            return false;
        }
        if (!location.getWorld().getName().equals(plugin.getConfig().getString("crystal-protection.world"))) {
            return false;
        }
        int minX = Math.min(plugin.getConfig().getInt("crystal-protection.pos1.x"), plugin.getConfig().getInt("crystal-protection.pos2.x"));
        int maxX = Math.max(plugin.getConfig().getInt("crystal-protection.pos1.x"), plugin.getConfig().getInt("crystal-protection.pos2.x"));
        int minY = Math.min(plugin.getConfig().getInt("crystal-protection.pos1.y"), plugin.getConfig().getInt("crystal-protection.pos2.y"));
        int maxY = Math.max(plugin.getConfig().getInt("crystal-protection.pos1.y"), plugin.getConfig().getInt("crystal-protection.pos2.y"));
        int minZ = Math.min(plugin.getConfig().getInt("crystal-protection.pos1.z"), plugin.getConfig().getInt("crystal-protection.pos2.z"));
        int maxZ = Math.max(plugin.getConfig().getInt("crystal-protection.pos1.z"), plugin.getConfig().getInt("crystal-protection.pos2.z"));
        return location.getBlockX() >= minX && location.getBlockX() <= maxX
                && location.getBlockY() >= minY && location.getBlockY() <= maxY
                && location.getBlockZ() >= minZ && location.getBlockZ() <= maxZ;
    }

    public void deleteRegion() {
        if (eventActive) {
            stopEvent();
        }
        plugin.getConfig().set("warehouse", null);
        plugin.saveConfig();
    }

    public boolean isRegionConfigured() {
        String world = plugin.getConfig().getString("warehouse.world", "");
        return world != null && !world.isBlank() && plugin.getConfig().contains("warehouse.pos1.x")
                && plugin.getConfig().contains("warehouse.pos2.x");
    }

    public boolean isInside(Location location) {
        if (location == null || location.getWorld() == null || !isRegionConfigured()) {
            return false;
        }
        if (!location.getWorld().getName().equals(plugin.getConfig().getString("warehouse.world"))) {
            return false;
        }
        int minX = Math.min(plugin.getConfig().getInt("warehouse.pos1.x"), plugin.getConfig().getInt("warehouse.pos2.x"));
        int maxX = Math.max(plugin.getConfig().getInt("warehouse.pos1.x"), plugin.getConfig().getInt("warehouse.pos2.x"));
        int minY = Math.min(plugin.getConfig().getInt("warehouse.pos1.y"), plugin.getConfig().getInt("warehouse.pos2.y"));
        int maxY = Math.max(plugin.getConfig().getInt("warehouse.pos1.y"), plugin.getConfig().getInt("warehouse.pos2.y"));
        int minZ = Math.min(plugin.getConfig().getInt("warehouse.pos1.z"), plugin.getConfig().getInt("warehouse.pos2.z"));
        int maxZ = Math.max(plugin.getConfig().getInt("warehouse.pos1.z"), plugin.getConfig().getInt("warehouse.pos2.z"));
        return location.getBlockX() >= minX && location.getBlockX() <= maxX
                && location.getBlockY() >= minY && location.getBlockY() <= maxY
                && location.getBlockZ() >= minZ && location.getBlockZ() <= maxZ;
    }

    public boolean isEventActive() {
        return eventActive;
    }

    public int getProgressSeconds() {
        return progressSeconds;
    }

    public int getDurationSeconds() {
        return Math.max(1, plugin.getConfig().getInt("capture.duration-seconds", 180));
    }

    public String getCapturingRaceName() {
        return capturingRaceName;
    }

    public String getPrizeTitle() {
        return PRIZE_TITLE;
    }

    public RaceBridge getRaceBridge() {
        return raceBridge;
    }

    public WarehousePlugin getPlugin() {
        return plugin;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}