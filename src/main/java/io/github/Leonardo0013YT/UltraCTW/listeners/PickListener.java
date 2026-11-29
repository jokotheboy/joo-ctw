package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.File;
import java.util.*;

public class PickListener implements Listener, CommandExecutor {
    private final int INVENTORY_SIZE = 54;

    private UltraCTW plugin;
    public PickListener(UltraCTW plugin){
        this.plugin = plugin;
    }


    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Este comando solo puede ser ejecutado por un jugador.");
            return true;
        }

        Player player = (Player) sender;
        openPickMenu(player);
        return false;
    }



    public void openPickMenu(Player player) {
        Game g = plugin.getGm().getGameByPlayer(player);
        if (g == null) {
            player.sendMessage(plugin.getLang().get(player, "messages.notInMatch"));
            return;
        }

        List<Player> matchPlayers = new ArrayList<>(g.getPlayers());
        String menuTitle = plugin.getLang().get("messages.pickMenuTitle");
        Inventory menu = Bukkit.createInventory(null, INVENTORY_SIZE, menuTitle);

        for (int i = 0; i < Math.min(matchPlayers.size(), 50); i++) { // Máximo 50 jugadores
            Player target = matchPlayers.get(i);
            if (plugin.getGm().getGameByPlayer(target).getTeamPlayer(target) == null) {
                ItemStack skull = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
                SkullMeta meta = (SkullMeta) skull.getItemMeta();
                meta.setOwner(target.getName());
                meta.setDisplayName("§7" + target.getName());
                skull.setItemMeta(meta);
                menu.addItem(skull);
            }

        }
        player.openInventory(menu);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        Game g = plugin.getGm().getGameByPlayer(player);
        File playersFile = new File(plugin.getDataFolder(), "players.yml");
        FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        if (event.getClickedInventory() == null || !event.getView().getTitle().equals(plugin.getLang().get("messages.pickMenuTitle"))) return;

        event.setCancelled(true);
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() != Material.SKULL_ITEM) return;

        String targetPlayer = clickedItem.getItemMeta().getDisplayName().replace("§7", "");
        player.performCommand("pick " + targetPlayer);
        player.closeInventory();


    }

    // Evento que detecta el clic en el ítem
    @EventHandler
    public void onPlayerUseItem(PlayerInteractEvent event) {
        File playersFile = new File(plugin.getDataFolder(), "players.yml");
        FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);
        Player player = event.getPlayer();


            // Verifica si el ítem es una cabeza de jugador (SKULL_ITEM con short 3)
            if (event.getItem() != null && event.getItem().getType() == Material.SKULL_ITEM) {

                ItemStack item = event.getItem();
                SkullMeta meta = (SkullMeta) item.getItemMeta();

                // Verifica que el nombre del ítem sea el correcto
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GREEN + "§lPick Player") && meta.getOwner().equals(player.getName())) {
                    if (plugin.getGm().getGameByPlayer(player) != null && playersConfig.contains("jugadores." + player.getUniqueId().toString())) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                    // Ejecuta el comando deseado
                    player.performCommand("pgui");
                } else {
                        player.sendMessage(plugin.plName + plugin.getLang().get(player, "messages.notCaptainPick"));
                    }
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();

        // Verifica si el ítem es la cabeza de jugador
        if (item.getType() == Material.SKULL_ITEM ) {
            SkullMeta meta = (SkullMeta) item.getItemMeta();
            if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GREEN + "§lPick Player")) {
                event.setCancelled(true); // Cancela el evento para evitar que el ítem sea tirado
            }
        }
    }
}
