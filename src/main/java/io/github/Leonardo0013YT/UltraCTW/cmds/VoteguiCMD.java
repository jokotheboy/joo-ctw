package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.config.Settings;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class VoteguiCMD implements CommandExecutor {

    private final UltraCTW plugin;
    private Settings arenas;
    public VoteguiCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String label, String[] args) {
        arenas = new Settings(plugin, "arenas", true, true);
        if (!(commandSender instanceof Player)) return true;
        Player p = (Player) commandSender;
        if(args.length != 0){
            p.sendMessage(ChatColor.RED + "Error");
        }else{
            openMapListInventory(p);
        }
        return false;
    }

    public void openMapListInventory(Player player) {
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("tourney-enabled");

        HashMap<String, Integer> gameNames = plugin.getGm().getGameNames();

        // Load current votes
        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        int size = ((gameNames.size() / 9) + 1) * 9;
        Inventory inv = Bukkit.createInventory(null, size, "Vote Map");

        String topMap = getMostVotedMap(); // Get the most voted map

        if(scrimEnabled){
            for (String mapName : gameNames.keySet()) {
                if(arenas.getConfig().getBoolean("arenas."+mapName+".tmode")){
                int votes = config.getInt("votos." + mapName, 0);

                // Determine wool color
                short woolColor = (votes > 0) ? (short) 5 : (short) 0; // Green if has votes, red if no votes

                // Create the item (wool)
                ItemStack item = new ItemStack(Material.WOOL, 1, woolColor);
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(ChatColor.GREEN + mapName);

                // Add lore with number of votes
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.YELLOW + "Votes: " + ChatColor.AQUA + votes);

                // If it's the top voted map, add enchantment
                if (mapName.equals(topMap)) {
                    meta.addEnchant(Enchantment.DURABILITY, 1, true); // Durability enchantment (1)
                    lore.add(ChatColor.LIGHT_PURPLE + "Top Voted Map!");
                }

                meta.setLore(lore);
                item.setItemMeta(meta);
                inv.addItem(item);
                }
            }
        }else{
        for (String mapName : gameNames.keySet()) {
            int votes = config.getInt("votos." + mapName, 0);

            // Determine wool color
            short woolColor = (votes > 0) ? (short) 5 : (short) 0; // Green if has votes, red if no votes

            // Create the item (wool)
            ItemStack item = new ItemStack(Material.WOOL, 1, woolColor);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.GREEN + mapName);

            // Add lore with number of votes
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.YELLOW + "Votes: " + ChatColor.AQUA + votes);

            // If it's the top voted map, add enchantment
            if (mapName.equals(topMap)) {
                meta.addEnchant(Enchantment.DURABILITY, 1, true); // Durability enchantment (1)
                lore.add(ChatColor.LIGHT_PURPLE + "Top Voted Map!");
            }

            meta.setLore(lore);
            item.setItemMeta(meta);
            inv.addItem(item);
        }
    }
        player.openInventory(inv);
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&a Map voting inventory opened"));
    }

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
}
