package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.RankedManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class RankedListener implements Listener {

    private final UltraCTW plugin;

    public RankedListener(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (plugin.getRankedManager() == null) return;
        if (plugin.getRankedManager().isInQueue(p.getUniqueId())) {
            if (e.getTo() != null && e.getTo().getY() < 0) {
                io.github.Leonardo0013YT.UltraCTW.interfaces.Game g = plugin.getGm().getGameByPlayer(p);
                if (g != null) {
                    io.github.Leonardo0013YT.UltraCTW.team.Team t = g.getTeamPlayer(p);
                    Location spawn = (t != null && t.getSpawn() != null) ? t.getSpawn() : g.getSpectator();
                    if (spawn != null) {
                        p.teleport(spawn);
                        p.setFallDistance(0);
                        return;
                    }
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (plugin.getRankedManager() == null) return;
        if (!plugin.getRankedManager().isInQueue(p.getUniqueId())) return;
        RankedManager rm = plugin.getRankedManager();
        RankedManager.RankedPhase ph = rm.getPhase();
        // Keep players in active match phases for reconnect
        if (ph == RankedManager.RankedPhase.PICKING || ph == RankedManager.RankedPhase.CAPTAIN_VOTE
                || ph == RankedManager.RankedPhase.ARENA_VETO || ph == RankedManager.RankedPhase.PREPARATION
                || ph == RankedManager.RankedPhase.PLAYING) {
            if (rm.isInMatch(p.getUniqueId())) return;
        }
        plugin.getRankedManager().leaveQueue(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (plugin.getRankedManager() == null) return;
        RankedManager rm = plugin.getRankedManager();
        if (!rm.isInMatch(p.getUniqueId())) return;
        RankedManager.RankedPhase ph = rm.getPhase();
        if (ph == RankedManager.RankedPhase.PICKING || ph == RankedManager.RankedPhase.CAPTAIN_VOTE
                || ph == RankedManager.RankedPhase.ARENA_VETO || ph == RankedManager.RankedPhase.PREPARATION
                || ph == RankedManager.RankedPhase.PLAYING) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!p.isOnline()) return;
                p.sendMessage(plugin.getLang().get(p, "ranked.rejoinCommandHint"));
                try { p.playSound(p.getLocation(), org.bukkit.Sound.valueOf("NOTE_PLING"), 1f, 1.5f); } catch (Throwable ignored) {}
            }, 40L);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player)) return;
        Player p = (Player) e.getPlayer();
        if (plugin.getRankedManager() == null) return;
        if (!plugin.getRankedManager().isArenaVetoPhase()) return;
        if (!e.getView().getTitle().equals(plugin.getRankedManager().getVetoTitle())) return;
        java.util.UUID current = plugin.getRankedManager().getCurrentVetoCaptain();
        if (current == null || !current.equals(p.getUniqueId())) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && plugin.getRankedManager().isArenaVetoPhase()) {
                java.util.UUID cur = plugin.getRankedManager().getCurrentVetoCaptain();
                if (cur != null && cur.equals(p.getUniqueId()) && !p.getOpenInventory().getTitle().equals(plugin.getRankedManager().getVetoTitle())) {
                    plugin.getRankedManager().openVetoGui(p);
                }
            }
        }, 1L);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();

        // Click on ranked box sign to pick the player inside that box.
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && plugin.getRankedManager() != null) {
            org.bukkit.block.Block b = e.getClickedBlock();
            if (b.getState() instanceof org.bukkit.block.Sign) {
                java.util.UUID target = plugin.getRankedManager().getBoxedPlayerBySign(b.getLocation());
                if (target != null) {
                    e.setCancelled(true);
                    plugin.getRankedManager().handleBoxSignPick(p, b.getLocation());
                    return;
                }
            }
        }

        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
        String name = ChatColor.stripColor(item.getItemMeta().getDisplayName());
        if (plugin.getRankedManager() == null) return;
        if (name.equalsIgnoreCase("Veto de Arenas")) {
            e.setCancelled(true);
            if (plugin.getRankedManager().isCaptain(p) && plugin.getRankedManager().isArenaVetoPhase()) {
                plugin.getRankedManager().openVetoGui(p);
            } else {
                p.sendMessage(plugin.getLang().get(p, "ranked.notYourVetoTurn"));
            }
        } else if (name.equalsIgnoreCase("Pickear Jugadores")) {
            e.setCancelled(true);
            if (plugin.getRankedManager().isCaptain(p) && plugin.getRankedManager().isPickingPhase()) {
                plugin.getRankedManager().openPickGui(p);
            } else {
                p.sendMessage(plugin.getLang().get(p, "ranked.noPickNow"));
            }
        }
    }
}
