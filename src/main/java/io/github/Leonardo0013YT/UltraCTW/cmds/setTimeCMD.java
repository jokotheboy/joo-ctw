package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

public class setTimeCMD implements CommandExecutor {
    private UltraCTW plugin;

    public setTimeCMD(UltraCTW plugin){
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can execute this command.");
            return true;
        }

        Player p = (Player) sender;

        if(plugin.getGm().getGameByPlayer(p) == null){
            p.sendMessage("§cYou are not in any game.");
            return true;
        }

        State gameState = plugin.getGm().getGameByPlayer(p).getState();

        if(gameState != State.WAITING && gameState != State.STARTING){
            p.sendMessage("§cError: The match has already started.");
            return true;
        }

        if(args.length != 1){
            p.sendMessage("§cUsage: /settime <seconds>");
            return true;
        }

        int seconds;
        try {
            seconds = Integer.parseInt(args[0]);
        } catch (NumberFormatException e){
            p.sendMessage("§cPlease enter a valid number.");
            return true;
        }

        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);

        scrimConfig.set("scrimTime", seconds);
        saveScrimFile(scrimConfig, scrimFile, p, plugin.plName + "§dSpecified time: §f" + seconds);

        return true;
    }

    private void saveScrimFile(FileConfiguration config, File file, CommandSender sender, String successMessage) {
        try {
            config.save(file);
            sender.sendMessage(successMessage);
        } catch (IOException e) {
            sender.sendMessage("§cAn error occurred while saving scrim.yml.");
            e.printStackTrace();
        }
    }
}
