package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.TiendaManager;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;

public class ShopListener implements Listener {

    private final TiendaManager tienda;
    private final UltraCTW plugin;

    public ShopListener(UltraCTW plugin, TiendaManager tienda) {
        this.plugin = plugin;
        this.tienda = tienda;
    }

    @EventHandler
    public void alClic(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;

        Player jugador = (Player) e.getWhoClicked();

        if (tienda.esMenu(e.getView().getTitle())) {
            e.setCancelled(true);

            int slot = e.getRawSlot();
            String id = tienda.obtenerIdPorSlot(slot);
            if (id == null) return;

            if (id.equalsIgnoreCase("close_menu")) {
                jugador.closeInventory();
                jugador.sendMessage(ChatColor.GREEN + "Closed.");
                return;
            }

            if (id.equalsIgnoreCase("money_display")) {
                jugador.sendMessage(ChatColor.YELLOW + "Your game balance: $" + plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).getCoins());
                jugador.closeInventory();
                return;
            }

            int precio = tienda.getPrecio(id);

            Map<String, ItemStack> kitItems = tienda.getKitItems(id);

            if (kitItems != null) {
                if (plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).getCoins() >= precio) {
                    jugador.sendMessage(ChatColor.GREEN + "You bought the kit: " + ChatColor.YELLOW + id + ChatColor.GREEN + " by $" + precio);
                    plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).setCoins(plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).getCoins() - precio);
                    if(Utils.isScrimEnabled()){
                        plugin.getDb().getCTWPlayer(jugador).setCoins(plugin.getDb().getCTWPlayer(jugador).getCoins() - precio);
                    }
                    PlayerInventory inv = jugador.getInventory();

                    // ❌ Comentado: No se elimina equipo anterior
                    // eliminarItemSiExiste(inv, Material.BOW);
                    // eliminarItemSiExiste(inv, Material.IRON_SWORD);
                    // eliminarItemSiExiste(inv, Material.DIAMOND_PICKAXE);
                    // eliminarItemSiExiste(inv, Material.IRON_AXE);
                    // eliminarItemSiExiste(inv, Material.IRON_HELMET);
                    // eliminarItemSiExiste(inv, Material.IRON_CHESTPLATE);
                    // eliminarItemSiExiste(inv, Material.IRON_LEGGINGS);
                    // eliminarItemSiExiste(inv, Material.IRON_BOOTS);

                    for (Map.Entry<String, ItemStack> entry : kitItems.entrySet()) {
                        String slotName = entry.getKey().toLowerCase();
                        ItemStack item = entry.getValue();

                        if (tienda.config.contains("menu.items." + id + ".kit." + slotName + ".cantidad")) {
                            int c = tienda.config.getInt("menu.items." + id + ".kit." + slotName + ".cantidad");
                            item.setAmount(c);
                        }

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
                    jugador.closeInventory();
                    tienda.abrirMenu(jugador);
                } else {
                    jugador.sendMessage(ChatColor.RED + "You don't have enough gold.");
                }
            } else {
                ItemStack item = tienda.getItem(id);
                if (item == null) {
                    jugador.sendMessage(ChatColor.RED + "Error obtaining the item.");
                    return;
                }
                int cantidad = item.getAmount();

                if (plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).getCoins() >= precio) {
                    jugador.sendMessage(ChatColor.GREEN + "You bought " + cantidad + "x " + item.getType().name() + " by $" + precio);
                    plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).setCoins(plugin.getGm().getGameByPlayer(jugador).getGamePlayer(jugador).getCoins() - precio);
                    if(Utils.isScrimEnabled()){
                        plugin.getDb().getCTWPlayer(jugador).setCoins(plugin.getDb().getCTWPlayer(jugador).getCoins() - precio);
                    }
                    jugador.getInventory().addItem(item);
                } else {
                    jugador.sendMessage(ChatColor.RED + "You don't have enough gold.");
                }
            }
        }
    }
}
