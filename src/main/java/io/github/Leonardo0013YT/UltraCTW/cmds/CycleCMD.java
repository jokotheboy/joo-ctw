package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.config.Settings;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.HashMap;

public class CycleCMD implements CommandExecutor {
    private UltraCTW plugin;
    private Settings arenas;
    public CycleCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        arenas = new Settings(plugin, "arenas", true, true);

        Player p = (Player) sender;
        if (p.hasPermission("ctw.host") || p.isOp()) {

            if (args.length > 0) {
                String arena = args[0];

                Game found = plugin.getGm().getGameByName(arena);
                if (found != null) {
                    GameManager gm = plugin.getGm();
                    if (gm.getGameByPlayer(p) != null) {

                        Team team = gm.getGameByPlayer(p).getTeamByColor(ChatColor.BLUE);
                        Game game = plugin.getGm().getGameByName(arena);
                        plugin.getGm().getGameByPlayer(p).winCycle(team, game.getId());
                        gm.getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                "&b&l" + p.getName() + "&f has changed to map &e&l" + args[0]));
                        gm.getGameByPlayer(p).sendGameTitle("§f§lNext Map:", "§d§l" + arena, 10, 60, 10);
                        gm.getGameByPlayer(p).sendGameSound(Sound.LEVEL_UP);

                        plugin.getGm().setSelectedGame(game);

                    } else {
                        p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                                plugin.plName + "&c You must be in a game to use this command!"));
                    }
                } else {
                    p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                            plugin.plName + "&c That map was not found!"));
                }

            } else {
                openMapListInventory(p);
            }
        } else {
            p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.plName + "&c You don't have permission."));
        }
        return false;
    }

    public void openMapListInventory(Player player) {
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("tourney-enabled");

        if (plugin.getGm().getGameByPlayer(player) != null) {
            HashMap<String, Integer> gameNames = plugin.getGm().getGameNames();
            String gName = plugin.getGm().getGameByPlayer(player).getName();
            int size = ((gameNames.size() / 9) + 1) * 9;
            Inventory inv = Bukkit.createInventory(null, size, "Map List");

            if(scrimEnabled){
                for (String mapName : gameNames.keySet()) {
                    if(arenas.getConfig().getBoolean("arenas."+mapName+".tmode")){
                        if (!gName.equals(mapName)) {
                            ItemStack item = new ItemStack(Material.PAPER);
                            ItemMeta meta = item.getItemMeta();
                            meta.setDisplayName(ChatColor.GOLD + mapName);
                            item.setItemMeta(meta);
                            inv.addItem(item);
                        }
                    }
                }
            }else{
            for (String mapName : gameNames.keySet()) {
                    if (!gName.equals(mapName)) {
                    ItemStack item = new ItemStack(Material.PAPER);
                    ItemMeta meta = item.getItemMeta();
                    meta.setDisplayName(ChatColor.GOLD + mapName);
                    item.setItemMeta(meta);
                    inv.addItem(item);
                    }
            }
            }
            player.openInventory(inv);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.plName + "&a Opened inventory to cycle maps"));
        } else {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.plName + "&c You must be in a game to use this command!"));
        }
    }
}
