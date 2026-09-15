package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.TiendaManager;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;

public class ShopCMD implements CommandExecutor {

    private final TiendaManager tienda;
    private final File shopFile;
    private final UltraCTW plugin;

    public ShopCMD(TiendaManager tienda, File shopFile, UltraCTW plugin) {
        this.tienda = tienda;
        this.shopFile = shopFile;
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {

            if (!sender.hasPermission("ctw.host") && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
                return true;
            }

            FileConfiguration nuevaConfig = YamlConfiguration.loadConfiguration(shopFile);
            tienda.recargar(nuevaConfig);
            sender.sendMessage(ChatColor.GREEN + "Shop successfully reloaded from shop.yml.");
            return true;

        } else if (args.length > 0 && args[0].equalsIgnoreCase("getworld")) {
            if (sender instanceof Player) {
                Player player = (Player) sender;
                if (player.hasPermission("ctw.host") || player.isOp()) {
                    player.sendMessage(player.getLocation().getWorld().getName());
                    return true;
                }
            }
        }

        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (plugin.getGm().getGameByPlayer(player) != null && plugin.getGm().getGameByPlayer(player).getTeamPlayer(player) != null) {
                tienda.abrirMenu(player);
            }
        } else {
            sender.sendMessage(ChatColor.RED + "Only players can open the shop.");
        }

        return true;
    }
}
