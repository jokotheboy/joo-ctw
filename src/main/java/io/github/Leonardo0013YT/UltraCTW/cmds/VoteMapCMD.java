package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;

public class VoteMapCMD implements CommandExecutor {

    private final UltraCTW plugin;

    public VoteMapCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) return true;
        Player player = (Player) sender;

        // Check if player has already voted
        if (hasPlayerVoted(player)) {
            player.sendMessage("§cYou have already voted for a map!");
            return true;
        }

        if (args.length != 1) {
            player.sendMessage("§cCorrect usage: /votemap <map>");
            String mostVoted = getMostVotedMap();
            if (mostVoted != null) {
                Bukkit.broadcastMessage("§aThe most voted map was: §e" + mostVoted + "§a!");
            } else {
                Bukkit.broadcastMessage("§cNo votes were registered.");
            }
            return true;
        }

        String votedMap = args[0];
        HashMap<String, Integer> gameNames = plugin.getGm().getGameNames();

        if (!gameNames.containsKey(votedMap)) {
            player.sendMessage("§cThat map is not available for voting.");
            return true;
        }

        boolean rankedEnabled = plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled();
        if (rankedEnabled) {
            io.github.Leonardo0013YT.UltraCTW.config.Settings arenas = new io.github.Leonardo0013YT.UltraCTW.config.Settings(plugin, "arenas", true, true);
            if (!arenas.getConfig().getBoolean("arenas." + votedMap + ".ranked-mode")) {
                player.sendMessage("§cThat map is not available for ranked voting.");
                return true;
            }
        }

        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        // Get current votes for the map, default to 0
        int currentVotes = config.getInt("votos." + votedMap, 0);
        if(player.isOp() || player.hasPermission("ctw.host")){
            config.set("votos." + votedMap, currentVotes + 25);
        }else if(player.hasPermission("ctw.vip")){
            config.set("votos." + votedMap, currentVotes + 3);
        }else{
            config.set("votos." + votedMap, currentVotes + 1);
        }

        // Mark player as voted
        markPlayerAsVoted(player);

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }

        player.sendMessage("§aYou have voted for the map: §e" + votedMap);
        return true;
    }

    // Method to get the most voted map
    public String getMostVotedMap() {
        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        if (!config.contains("votos")) return null;

        String topMap = null;
        int maxVotes = -1;

        for (String map : config.getConfigurationSection("votos").getKeys(false)) {
            int votes = config.getInt("votos." + map);
            if (votes > maxVotes) {
                maxVotes = votes;
                topMap = map;
            }
        }

        return topMap;
    }

    // Check if player has already voted
    private boolean hasPlayerVoted(Player player) {
        File file = new File(plugin.getDataFolder(), "voters.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        return config.contains("voters." + player.getUniqueId().toString());
    }

    // Mark player as having voted
    private void markPlayerAsVoted(Player player) {
        File file = new File(plugin.getDataFolder(), "voters.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        config.set("voters." + player.getUniqueId().toString(), true);

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
