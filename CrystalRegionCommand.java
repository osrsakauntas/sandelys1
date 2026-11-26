package lt.kodari.warehouse;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class CrystalRegionCommand implements CommandExecutor, TabCompleter {
    private final WarehouseManager manager;

    public CrystalRegionCommand(WarehouseManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("warehouse.admin")) {
            sender.sendMessage(color("&cNeturite teisės naudoti šią komandą."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(color("&e/kristaluzona pos1|pos2 &7— nustatyti kristalų zonos kampus"));
            sender.sendMessage(color("&e/kristaluzona istrinti &7— ištrinti kristalų zoną"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "pos1", "pos2" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(color("&cŠią komandą gali naudoti tik žaidėjas."));
                    return true;
                }
                int position = args[0].equalsIgnoreCase("pos1") ? 1 : 2;
                manager.setCrystalProtectionPosition(player, position);
                player.sendMessage(color("&aKristalų zonos &e" + position + "&a-asis taškas nustatytas pagal tavo vietą."));
            }
            case "istrinti" -> {
                manager.deleteCrystalProtectionRegion();
                sender.sendMessage(color("&aKristalų zona ištrinta. Sandėlio užėmimo teritorija nepakeista."));
            }
            default -> sender.sendMessage(color("&cNaudojimas: /kristaluzona <pos1|pos2|istrinti>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission("warehouse.admin")) {
            return List.of();
        }
        List<String> matches = new ArrayList<>();
        for (String option : List.of("pos1", "pos2", "istrinti")) {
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