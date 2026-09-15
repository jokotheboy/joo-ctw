package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

public class DraftModeCMD implements CommandExecutor {

    private UltraCTW plugin;
    public DraftModeCMD(UltraCTW plugin){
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
                    scrimConfig.set("draft-enabled", Boolean.parseBoolean(args[0])); // Save as boolean
                    saveDraftFile(scrimConfig, scrimFile, p, plugin.plName + "§eDraft mode: §f" + args[0]);

                }else {
                    p.sendMessage(plugin.plName + "§cUse /draft true or /draft false §7to enable or disable draft maps mode.");
                }
            } else {
                boolean scrimEnabled = scrimConfig.getBoolean("draft-enabled");
                if(scrimEnabled){
                    p.sendMessage(plugin.plName + "§7Draft mode is currently: §aenabled");
                } else {
                    p.sendMessage(plugin.plName + "§7Draft mode is currently: §cdisabled");
                }
            }
        }
        return false;
    }

    private void saveDraftFile(FileConfiguration config, File file, CommandSender sender, String successMessage) {
        try {
            config.save(file);
            sender.sendMessage(successMessage);
        } catch (IOException e) {
            sender.sendMessage(ChatColor.RED + "An error occurred while saving scrim.yml.");
            e.printStackTrace();
        }
    }

}
