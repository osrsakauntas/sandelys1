package lt.kodari.warehouse;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WarehouseCommand implements CommandExecutor, TabCompleter {
    private final WarehouseManager manager;

    public WarehouseCommand(WarehouseManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("warehouse.admin")) {
            sender.sendMessage(color("&cNeturite teisės naudoti šią komandą."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(color("&e/sandelys pos1|pos2 &7— nustatyti teritorijos kampus"));
            sender.sendMessage(color("&e/sandelys istrinti &7— ištrinti nustatytą teritoriją"));
            sender.sendMessage(color("&e/sandelys start|stop &7— pradėti arba sustabdyti įvykį"));
            sender.sendMessage(color("&e/sandelys prizai &7— nustatyti sandėlio prizus"));
            sender.sendMessage(color("&e/sandelys status &7— peržiūrėti būseną"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "pos1", "pos2" -> setPosition(sender, args[0].equalsIgnoreCase("pos1") ? 1 : 2);
            case "istrinti" -> {
                manager.deleteRegion();
            sender.sendMessage(color("&aSandėlio teritorija ištrinta. Norėdami ją nustatyti iš naujo, naudokite /sandelys pos1 ir /sandelys pos2."));
            }
            case "start" -> start(sender);
            case "stop" -> {
                if (!manager.isEventActive()) {
                    sender.sendMessage(color("&cSandėlio įvykis šiuo metu nevyksta."));
                } else {
                    manager.stopEvent();
                    sender.sendMessage(color("&aSandėlio įvykis sustabdytas."));
                }
            }
            case "prizai" -> openRewards(sender);
            case "status" -> showStatus(sender);
            default -> sender.sendMessage(color("&cNaudojimas: /sandelys <pos1|pos2|istrinti|start|stop|prizai|status>"));
        }
        return true;
    }

    private void setPosition(CommandSender sender, int position) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cŠią komandą gali naudoti tik žaidėjas."));
            return;
        }
        manager.setPosition(player, position);
        player.sendMessage(color("&aSandėlio teritorijos &e" + position + "&a-asis taškas nustatytas pagal tavo vietą."));
    }

    private void start(CommandSender sender) {
        if (!manager.isRegionConfigured()) {
            sender.sendMessage(color("&cPirmiausia pažymėkite teritoriją: /sandelys pos1 ir /sandelys pos2."));
            return;
        }
        if (!manager.getRaceBridge().isAvailable()) {
            sender.sendMessage(color("&cRasių papildinys „RaceBorder“ nerastas arba jo API nesuderinama."));
            return;
        }
        if (!manager.startEvent(false)) {
            sender.sendMessage(color("&cSandėlio įvykis jau vyksta."));
            return;
        }
        sender.sendMessage(color("&aSandėlio užėmimo įvykis pradėtas."));
    }

    private void openRewards(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(color("&cPrizų langą gali atidaryti tik žaidėjas."));
            return;
        }
        Inventory inventory = manager.getPlugin().getServer().createInventory(null, 54, manager.getPrizeTitle());
        List<ItemStack> rewards = manager.getRewards();
        for (int slot = 0; slot < Math.min(inventory.getSize(), rewards.size()); slot++) {
            inventory.setItem(slot, rewards.get(slot));
        }
        player.openInventory(inventory);
        player.sendMessage(color("&7Įdėkite prizus į langą. Jį uždarius, pakeitimai bus išsaugoti."));
    }

    private void showStatus(CommandSender sender) {
        if (!manager.isEventActive()) {
            sender.sendMessage(color("&eSandėlio įvykis nevyksta. Paskutinė sandėlį užėmusi rasė: &f"
                    + manager.getPlugin().getConfig().getString("last-winner", "dar nėra")));
            return;
        }
        String raceName = manager.getCapturingRaceName() == null ? "dar neužimamas" : manager.getCapturingRaceName();
        sender.sendMessage(color("&eSandėlį užiminėja: &f" + raceName + " &e— "
                + manager.getProgressSeconds() + "/" + manager.getDurationSeconds() + " s."));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission("warehouse.admin")) {
            return List.of();
        }
        List<String> matches = new ArrayList<>();
        for (String option : List.of("pos1", "pos2", "istrinti", "start", "stop", "prizai", "status")) {
            if (option.startsWith(args[0].toLowerCase())) {
                matches.add(option);
            }
        }
        return matches;
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}