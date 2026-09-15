package io.github.Leonardo0013YT.UltraCTW.cmds;


import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AddSKCMD implements CommandExecutor {

    private UltraCTW plugin;
    public AddSKCMD(UltraCTW plugin){
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("Solo jugadores pueden usar este comando.");
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage("§cUso: /addsk <nombre>");
            return true;
        }

        Player player = (Player) sender;
        Location loc = player.getLocation();
        String name = args[0];
        String world = loc.getWorld().getName();

       saveLocation(plugin, world, name, loc);

        player.sendMessage("§aPosición guardada como §e" + name + " §apara el mundo §e" + world);
        return true;
    }

    public void saveLocation(JavaPlugin plugin, String world, String name, Location loc) {
        File file = new File(plugin.getDataFolder(), "sklocations.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        String path = world + "." + name;
        config.set(path + ".x", loc.getX());
        config.set(path + ".y", loc.getY());
        config.set(path + ".z", loc.getZ());
        config.set(path + ".yaw", loc.getYaw());
        config.set(path + ".pitch", loc.getPitch());

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
