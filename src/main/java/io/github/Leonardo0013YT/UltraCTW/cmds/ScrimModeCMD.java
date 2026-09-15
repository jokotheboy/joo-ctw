package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

public class ScrimModeCMD implements CommandExecutor {

    private UltraCTW plugin;
    public ScrimModeCMD(UltraCTW plugin){
        this.plugin = plugin;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be executed by a player.");
            return true;
        }
        Player p = (Player) sender;
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);

        if(p.isOp() || p.hasPermission("ctw.host")){

            if(args.length > 0){
                if(args[0].equalsIgnoreCase("true") || args[0].equalsIgnoreCase("false")){
                    scrimConfig.set("enabled", Boolean.parseBoolean(args[0])); // Save as boolean
                    saveScrimFile(scrimConfig, scrimFile, p, plugin.plName + "§dScrim mode: §f" + args[0]);

                } else if(args[0].equalsIgnoreCase("start")){
                    scrimConfig.set("enabled", false);
                    saveScrimFile(scrimConfig, scrimFile, p, plugin.plName + "§dScrim mode: §ffalse");

                    for (Player player : Bukkit.getOnlinePlayers()) {
                        player.kickPlayer(ChatColor.GREEN + "Starting scrim mode, please rejoin...");
                    }

                    scrimConfig.set("enabled", true);
                    saveScrimFileRestart(scrimConfig, scrimFile);
                    Bukkit.getConsoleSender().sendMessage(ChatColor.GREEN + "Scrim mode started...");
                } else {
                    p.sendMessage(plugin.plName + "§cUse /scrim true or /scrim false §7to enable or disable scrim mode.");
                }
            } else {
                boolean scrimEnabled = scrimConfig.getBoolean("enabled");
                if(scrimEnabled){
                    p.sendMessage(plugin.plName + "§7Scrim mode is currently: §aenabled");
                } else {
                    p.sendMessage(plugin.plName + "§7Scrim mode is currently: §cdisabled");
                }
            }
        }
        return false;
    }

    private void saveScrimFile(FileConfiguration config, File file, CommandSender sender, String successMessage) {
        try {
            config.save(file);
            sender.sendMessage(successMessage);
        } catch (IOException e) {
            sender.sendMessage(ChatColor.RED + "An error occurred while saving scrim.yml.");
            e.printStackTrace();
        }
    }

    private void saveScrimFileRestart(FileConfiguration config, File file) {
        try {
            config.save(file);
        } catch (IOException e) {
            Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "An error occurred while saving scrim.yml.");
            e.printStackTrace();
        }
    }
}
