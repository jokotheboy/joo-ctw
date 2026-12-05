package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.cmds.KitCMD;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;

public class KitMenuListener implements Listener {

    private final UltraCTW plugin;

    public KitMenuListener(UltraCTW plugin) {
        this.plugin = plugin;
    }

    private boolean isKitMenu(Inventory inv) {
        return inv != null && KitCMD.TITLE.equals(inv.getTitle());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (!isKitMenu(e.getView().getTopInventory())) return;

        Player p = (Player) e.getWhoClicked();
        Inventory top = e.getView().getTopInventory();
        int raw = e.getRawSlot();
        int topSize = top.getSize();
        boolean topClick = raw >= 0 && raw < topSize;

        // Prevent dropping items out of the menu.
        if (raw == -999 || e.getClick() == ClickType.DROP || e.getClick() == ClickType.CONTROL_DROP) {
            e.setCancelled(true);
            return;
        }

        // Block double click to avoid pulling blocked items.
        if (e.getClick() == ClickType.DOUBLE_CLICK) {
            e.setCancelled(true);
            return;
        }

        // Handle action buttons / separators in top inventory
        if (topClick) {
            if (raw >= 36) {
                e.setCancelled(true);
                if (raw == 46) {
                    p.closeInventory();
                    new io.github.Leonardo0013YT.UltraCTW.cmds.JoinCMD(plugin).openJoinMenu(p);
                } else if (raw == 48) {
                    saveKit(p, top);
                } else if (raw == 49) {
                    p.closeInventory();
                    p.performCommand("join play");
                } else if (raw == 50) {
                    p.closeInventory();
                    p.sendMessage(ChatColor.YELLOW + "Kit: cambios cancelados.");
                }
                return;
            }

            // Editable zone 0-35.
            // Block shift-click to prevent items leaking to real player inventory.
            if (e.isShiftClick()) {
                e.setCancelled(true);
                return;
            }
            // Block number-key swaps to prevent swapping menu items into real inventory.
            if (e.getClick() == ClickType.NUMBER_KEY) {
                e.setCancelled(true);
                return;
            }
            // Block drop keys from GUI.
            if (e.getClick() == ClickType.DROP || e.getClick() == ClickType.CONTROL_DROP) {
                e.setCancelled(true);
                return;
            }
            // Allow normal left/right/middle click pickups/placements within editable area.
            return;
        }

        // Bottom inventory click (player inventory)
        // Prevent shift-click from injecting into blocked top slots.
        if (e.isShiftClick()) {
            e.setCancelled(true);
            ItemStack current = e.getCurrentItem();
            if (current == null || current.getType() == Material.AIR) return;

            // Try to place into editable area (0-35) only.
            if (moveToEditableArea(top, current)) {
                e.setCurrentItem(null);
            }
            return;
        }

        // Normal clicks in bottom inventory are allowed (player manages their own inv while menu open? no, this is GUI)
        // But we must not let them drop/take in weird ways; default is fine as it affects player inv only.
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (!isKitMenu(e.getView().getTopInventory())) return;

        int topSize = e.getView().getTopInventory().getSize();
        for (int raw : e.getRawSlots()) {
            if (raw >= 0 && raw < topSize) {
                // Any drag touching non-editable top slots is cancelled.
                if (raw >= 36) {
                    e.setCancelled(true);
                    return;
                }
            }
        }
        // Drags inside 0-35 (and/or bottom inventory) are allowed.
    }

    private void saveKit(Player p, Inventory top) {
        ItemStack[] contents = KitCMD.extractKitContents(top);
        try {
            plugin.getLayoutManager().saveKit(p.getUniqueId(), contents);
            p.sendMessage(ChatColor.GREEN + "Tu kit se ha guardado correctamente.");
        } catch (IOException ex) {
            p.sendMessage(ChatColor.RED + "Error al guardar tu kit.");
            ex.printStackTrace();
        }
    }

    /**
     * Move an item into editable slots 0-35 of the kit GUI, merging where possible.
     * Returns true if fully moved.
     */
    private boolean moveToEditableArea(Inventory top, ItemStack moving) {
        ItemStack toMove = moving.clone();

        // First pass: merge with existing similar stacks
        for (int slot = 0; slot <= 35; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing == null || existing.getType() == Material.AIR) continue;
            if (!existing.isSimilar(toMove)) continue;
            int max = existing.getMaxStackSize();
            int space = max - existing.getAmount();
            if (space <= 0) continue;
            int take = Math.min(space, toMove.getAmount());
            existing.setAmount(existing.getAmount() + take);
            toMove.setAmount(toMove.getAmount() - take);
            if (toMove.getAmount() <= 0) {
                return true;
            }
        }

        // Second pass: empty slots
        for (int slot = 0; slot <= 35; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing == null || existing.getType() == Material.AIR) {
                top.setItem(slot, toMove.clone());
                toMove.setAmount(0);
                return true;
            }
        }

        // Partial move: if we reduced amount, reflect it
        if (toMove.getAmount() != moving.getAmount()) {
            moving.setAmount(toMove.getAmount());
            return false;
        }
        return false;
    }
}
