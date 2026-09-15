package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;

public class TestCMD implements CommandExecutor {
    private UltraCTW plugin;
    public TestCMD(UltraCTW plugin){
        this.plugin = plugin;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
            Player p = (Player) sender;
        openMapListInventory(p);
        return false;
    }

    public void openMapListInventory(Player player) {
        HashMap<String, Integer> gameNames = plugin.getGm().getGameNames();

        int size = ((gameNames.size() / 9) + 1) * 9; // Redondea al múltiplo de 9 necesario
        Inventory inv = Bukkit.createInventory(null, size, "Lista de Mapas");

        for (String mapName : gameNames.keySet()) {
            ItemStack item = new ItemStack(Material.PAPER); // O BOOK, o cualquier ítem
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + mapName); // Nombre del mapa en dorado
            item.setItemMeta(meta);
            inv.addItem(item);
        }

        player.openInventory(inv);
    }
}
