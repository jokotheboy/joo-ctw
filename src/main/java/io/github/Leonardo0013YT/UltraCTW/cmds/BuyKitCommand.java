package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.TiendaManager;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;

public class BuyKitCommand implements CommandExecutor {

    private final UltraCTW plugin;
    private final TiendaManager tienda;

    public BuyKitCommand(UltraCTW plugin) {
        this.plugin = plugin;
        this.tienda = plugin.getTiendaManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length != 1) {
            player.sendMessage(ChatColor.RED + "Invalid kit.");
            return true;
        }

        String kitId = args[0];

        // Comprobar que realmente sea un kit
        if (!tienda.esKit(kitId)) {
            player.sendMessage(ChatColor.RED + "This kit doesn't exist.");
            return true;
        }

        // Comprobar que el jugador esté en una partida
        if (plugin.getGm().getGameByPlayer(player) == null) {
            player.sendMessage(ChatColor.RED + "You are not in a game.");
            return true;
        }

        Map<String, ItemStack> kitItems = tienda.getKitItems(kitId);

        if (kitItems == null || kitItems.isEmpty()) {
            player.sendMessage(ChatColor.RED + "This kit is not available.");
            return true;
        }

        int precio = tienda.getPrecio(kitId);

        double coins = plugin.getGm()
                .getGameByPlayer(player)
                .getGamePlayer(player)
                .getCoins();

        // No tiene suficiente dinero
        if (coins < precio) {
            player.sendMessage(ChatColor.RED + "You don't have enough gold.");
            return true;
        }

        // Descontar dinero de la partida
        plugin.getGm()
                .getGameByPlayer(player)
                .getGamePlayer(player)
                .setCoins(coins - precio);

        // SCRIMS
        if (Utils.isScrimEnabled()) {
            plugin.getDb()
                    .getCTWPlayer(player)
                    .setCoins(
                            plugin.getDb()
                                    .getCTWPlayer(player)
                                    .getCoins() - precio
                    );
        }

        // Dar kit
        PlayerInventory inv = player.getInventory();

        for (Map.Entry<String, ItemStack> entry : kitItems.entrySet()) {

            String slotName = entry.getKey().toLowerCase();
            ItemStack item = entry.getValue().clone();

            switch (slotName) {

                case "helmet":
                case "head":
                    inv.setHelmet(item);
                    break;

                case "chestplate":
                case "chest":
                    inv.setChestplate(item);
                    break;

                case "leggings":
                case "legs":
                    inv.setLeggings(item);
                    break;

                case "boots":
                    inv.setBoots(item);
                    break;

                default:
                    inv.addItem(item);
                    break;
            }
        }

        String kitName = tienda.getDisplayName(kitId);

        player.sendMessage(
                ChatColor.GREEN + "You bought "
                        + kitName
                        + ChatColor.GREEN + " for "
                        + ChatColor.GOLD + "$" + precio
        );

        return true;
    }
}
