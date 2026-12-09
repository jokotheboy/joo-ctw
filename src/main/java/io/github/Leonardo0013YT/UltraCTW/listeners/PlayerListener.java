package io.github.Leonardo0013YT.UltraCTW.listeners;

import com.nametagedit.plugin.NametagEdit;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.api.events.CTWNPCInteractEvent;
import io.github.Leonardo0013YT.UltraCTW.api.events.PlayerLoadEvent;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.trails.Trail;
import io.github.Leonardo0013YT.UltraCTW.enums.NPCType;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.game.GameFlag;
import io.github.Leonardo0013YT.UltraCTW.game.GamePlayer;
import io.github.Leonardo0013YT.UltraCTW.helpers.PlayerHelper;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.interfaces.NPC;
import io.github.Leonardo0013YT.UltraCTW.objects.ObjectPotion;
import io.github.Leonardo0013YT.UltraCTW.objects.Squared;
import io.github.Leonardo0013YT.UltraCTW.team.FlagTeam;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.utils.NBTEditor;
import io.github.Leonardo0013YT.UltraCTW.utils.Tagged;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import io.github.Leonardo0013YT.UltraCTW.xseries.XMaterial;
import io.github.Leonardo0013YT.UltraCTW.xseries.XSound;
import io.github.gonalez.znpcs.user.ZUser;
import net.minecraft.server.v1_8_R3.EntityArrow;
import net.minecraft.server.v1_8_R3.IChatBaseComponent;
import net.minecraft.server.v1_8_R3.PacketPlayOutChat;
import org.apache.commons.codec.binary.Base64;
import org.bukkit.*;
import org.bukkit.Color;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftArrow;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.util.io.BukkitObjectInputStream;

import java.awt.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class PlayerListener implements Listener {
    private final UltraCTW plugin;

    public PlayerListener(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoinFirsTime(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!p.hasPlayedBefore()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv tp " + p.getName() + " " + plugin.getCm().getLobbyWorld());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.getDb().loadPlayer(p);
        Bukkit.getOnlinePlayers().stream()
                .filter(pl -> check(p, pl))
                .forEach(pl -> pl.hidePlayer(p));


        World world = e.getPlayer().getWorld();
        if (plugin.getCm().isLobbyWorld(world)) {
            String joinMessage = plugin.getLang().get("messages.lobbyJoin")
                    .replace("<player>", PlayerHelper.getRank(p) + ChatColor.GREEN + p.getName());
            for (Player py : world.getPlayers()) {
                py.sendMessage(joinMessage);
            }
            p.sendMessage(joinMessage);
        }
        NametagEdit.getApi().setNametag(p, PlayerHelper.getRank(p), "");
        //esto
        givePlayerItems(p);
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent e) {
        if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isKickOnStarted() && plugin.getGm().getSelectedGame() != null) {
            Game game = plugin.getGm().getSelectedGame();
            if (game.isState(State.GAME) || game.isState(State.FINISH) || game.isState(State.RESTARTING)) {
                e.setResult(PlayerLoginEvent.Result.KICK_FULL);
                e.setKickMessage(plugin.getLang().get("messages.kickCTW"));
            }
        }
    }

    @EventHandler
    public void onLoad(PlayerLoadEvent e) {
        Player p = e.getPlayer();
        plugin.getLvl().checkUpgrade(p);
        Utils.updateSB(p);
        if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isBungeeModeAutoJoin() && plugin.getGm().getSelectedGame() != null) {
            Game game = plugin.getGm().getSelectedGame();
            plugin.getGm().addPlayerGame(p, game.getId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        remove(e.getPlayer());
    }

    @EventHandler
    public void onKick(PlayerKickEvent e) {
        remove(e.getPlayer());
    }

    //NOGUARDARDB
    private void remove(Player p) {
        plugin.getLvl().remove(p);
        plugin.getTgm().removeTag(p);
        plugin.getStm().removeStreak(p);
        plugin.getSb().remove(p);
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("enabled");
        if (scrimEnabled) {
            plugin.getDb().savePlayer(p.getUniqueId(), false);
        }
        plugin.getGm().removePlayerGame(p, true);
        NametagEdit.getApi().clearNametag(p);
    }

    @EventHandler
    public void onTNT(EntityExplodeEvent e) {
        String name = e.getLocation().getWorld().getName();
        if (plugin.getGm().getGameNames().containsKey(name)) {
            e.blockList().clear();
        }
    }

    @EventHandler
    public void onInteractEntity(CTWNPCInteractEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
        NPC npc = e.getNpc();
        if (npc == null) {
            return;
        }
        if (g != null) {
            if (npc.getNpcType().equals(NPCType.KITS)) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createKitSelectorMenu(p);
            } else if (npc.getNpcType().equals(NPCType.SHOP)) {
                plugin.getGem().createShopMenu(p);
            }
        }
        if (gf != null) {
            if (npc.getNpcType().equals(NPCType.KITS)) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createKitSelectorMenu(p);
            } else if (npc.getNpcType().equals(NPCType.SHOP)) {
                plugin.getGem().createShopMenu(p);
            } else if (npc.getNpcType().equals(NPCType.UPGRADES)) {
                plugin.getFgm().createMainUpgradeMenu(p);
            } else if (npc.getNpcType().equals(NPCType.BUFF)) {
                plugin.getFgm().createMainBuffDebuffMenu(p);
            }
        }
    }
/*
    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (plugin.getCm().getMainLobby() != null) {
            World w = plugin.getCm().getMainLobby().getWorld();
            if (w == null) return;
            if (p.getWorld().getName().equals(w.getName())) {
                e.getRecipients().clear();
                e.getRecipients().addAll(w.getPlayers());
                String msg = formatMainLobby(p, e.getMessage());
                msg = msg.replaceAll("%", "%%");
                e.setFormat(msg);
            }
        }
        if (g == null) return;
        e.getRecipients().clear();
        String msg;
        if (g.getInLobby().contains(p)) {
            msg = formatLobby(p, e.getMessage());
            e.getRecipients().addAll(g.getInLobby());
        } else {
            Team t = g.getTeamPlayer(p);
            if (t == null) {
                msg = formatLobby(p, e.getMessage());
                //e.getRecipients().addAll(g.getCached());
                e.getRecipients().addAll(g.getCached());
            } else {
                if (ChatColor.stripColor(e.getMessage()).startsWith("!")) {
                    msg = formatGame(p, t, e.getMessage());
                    e.getRecipients().addAll(g.getCached());
                } else {
                    msg = formatTeam(p, t, e.getMessage());
                    e.getRecipients().addAll(t.getMembers());
                }
            }
        }
        msg = msg.replaceAll("%", "%%");
        e.setFormat(msg);
    }
*/

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);

        // Jugador fuera de partida → chat estilo main lobby
        // Si el jugador no está en una partida, aplicar formato de lobby
        if (g == null) {
            e.getRecipients().clear();
            e.getRecipients().addAll(p.getWorld().getPlayers());

            String msg = formatMainLobby(p, e.getMessage());
            msg = msg.replaceAll("%", "%%");
            e.setFormat(msg);
            return;
        }

        // Jugador está en partida
        e.getRecipients().clear();
        String msg;
        // Si está en el lobby de la partida
        if (g.getInLobby().contains(p)) {
            msg = formatLobby(p, e.getMessage());
            e.getRecipients().addAll(g.getInLobby());
        } else {
            Team t = g.getTeamPlayer(p);

            if (t == null) {
                // Jugador es espectador
                if (ChatColor.stripColor(e.getMessage()).startsWith("!")) {
                    // Espectador hablando global
                    msg = formatSpectatorG(p, e.getMessage());
                    e.getRecipients().addAll(g.getCached());
                } else {
                    // Solo entre espectadores
                    msg = formatSpectator(p, e.getMessage());
                    for (Player online : g.getCached()) {
                        if (g.getTeamPlayer(online) == null) {
                            e.getRecipients().add(online);
                        }
                    }
                }
            } else {
                // Jugador con team
                if (ChatColor.stripColor(e.getMessage()).startsWith("!")) {
                    msg = formatGame(p, t, e.getMessage());
                    e.getRecipients().addAll(g.getCached());
                } else {
                    msg = formatTeam(p, t, e.getMessage());
                    e.getRecipients().addAll(t.getMembers());
                }
            }
        }

        msg = msg.replaceAll("%", "%%");
        e.setFormat(msg);
    }


    private String formatMainLobby(Player p, String msg) {
        return plugin.getLang().get(p, "chat.mainLobby").replaceAll("<rank>", PlayerHelper.getRank(p)).replaceAll("<player>", p.getName()).replaceAll("<msg>", msg);
    }

    private String formatLobby(Player p, String msg) {
        return plugin.getLang().get(p, "chat.lobby").replaceAll("<rank>", PlayerHelper.getRank(p)).replaceAll("<player>", p.getName()).replaceAll("<msg>", msg);
    }

    private String formatSpectatorG(Player p, String msg) {
        return ChatColor.translateAlternateColorCodes('&', "&6[GLOBAL] &f" + p.getName() + ": &7" + msg.replaceFirst("!", ""));
    }

    private String formatSpectator(Player p, String msg) {
        return ChatColor.translateAlternateColorCodes('&', "&8[SPEC]" + PlayerHelper.getRank(p) + "&f" + p.getName() + ": &7" + msg);
    }

    private String formatTeam(Player p, Team team, String msg) {
        ChatColor c = team.getColor();
        return plugin.getLang().get(p, "chat.team").replaceAll("<rank>", PlayerHelper.getRank(p)).replaceAll("<team>", team.getName()).replaceAll("<player>", c + p.getName()).replaceAll("<msg>", msg);
    }

    private String formatGame(Player p, Team team, String msg) {
        ChatColor c = team.getColor();
        return plugin.getLang().get(p, "chat.global").replaceAll("<rank>", PlayerHelper.getRank(p)).replaceAll("<team>", team.getName()).replaceAll("<player>", c + p.getName()).replaceAll("<msg>", msg.replaceFirst("!", ""));
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        Team team = g.getTeamPlayer(p);
        if (team == null || g.isState(State.WAITING) || g.isState(State.STARTING) || g.isState(State.FINISH) || g.isState(State.RESTARTING)) {
            e.setCancelled(true);
            return;
        }
        Squared s1 = g.getPlayerSquared(e.getBlock().getLocation());
        Squared s2 = team.getPlayerSquared(e.getBlock().getLocation());
        Block b = e.getBlock();
        Location l = b.getLocation();
        if (g.getWools().containsKey(l)) {
            e.setCancelled(true);
            b.setType(Material.AIR);
            ItemStack i = g.getWools().get(l);
            l.getWorld().dropItemNaturally(l, i);
            g.getWools().remove(l);
            return;
        }
        if (plugin.getCm().getBreakBypass().contains(l.getBlock().getType().name())) {
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            ctw.setBroken(ctw.getBroken() + 1);
            return;
        }
        if (s1 != null) {
            if (e.getBlock().getType() == Material.WEB) {
                e.getBlock().setType(Material.AIR);
                e.getBlock().getDrops().clear();
                return;
            }
            e.setCancelled(s1.isNoBreak());
            p.sendMessage(plugin.getLang().get("messages.noBreak"));
            return;
        }
        if (s2 != null) {
            if (e.getBlock().getType() == Material.WEB) {
                return;
            }
            e.setCancelled(s2.isNoBreak());
            p.sendMessage(plugin.getLang().get("messages.noBreak"));
            return;
        }
        if (!g.getPlaced().contains(l)) {
            if (!plugin.getCm().isTotalBreak()) {
                p.sendMessage(plugin.getLang().get("messages.onlyBreakPlaced"));
                e.setCancelled(true);
                return;
            }
        } else {
            g.getPlaced().remove(l);
        }
        CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
        ctw.setBroken(ctw.getBroken() + 1);


    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            Game g = plugin.getGm().getGameByPlayer(p);
            if (g != null) {
                if (plugin.getCm().isHungerCTW()) {
                    if (g.isState(State.WAITING) || g.isState(State.STARTING) || g.isState(State.FINISH) || g.isState(State.RESTARTING)) {
                        e.setCancelled(true);
                    }
                } else {
                    e.setCancelled(true);
                }
            }
            GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
            if (gf != null) {
                if (plugin.getCm().isHungerFlag()) {
                    if (gf.isState(State.WAITING) || gf.isState(State.STARTING) || gf.isState(State.FINISH) || gf.isState(State.RESTARTING)) {
                        e.setCancelled(true);
                    }
                } else {
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        Team team = g.getTeamPlayer(p);
        if (team == null || g.isState(State.WAITING) || g.isState(State.STARTING)) {
            e.setCancelled(true);
            return;
        }
        Location l = e.getBlockPlaced().getLocation();
        if (team.getSpawn().getBlockY() + plugin.getCm().getLimitOfYSpawn() < l.getBlockY()) {
            e.setCancelled(true);
            e.setBuild(false);
            p.sendMessage(plugin.getLang().get("messages.limit"));
            return;
        }
        ItemStack item = p.getItemInHand();
        if (team.getWools().containsKey(l)) {
            if (item == null || item.getType().equals(Material.AIR)) return;
            String co = NBTEditor.getString(item, "TEAM", "WOOL", "CAPTURE");
            if (co == null) {
                e.setCancelled(true);
                return;
            }
            ChatColor c = ChatColor.valueOf(co);
            ChatColor to = team.getWools().get(l);
            if (!to.equals(c)) {
                e.setCancelled(true);
                p.sendMessage(plugin.getLang().get("messages.incorrectPlace").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));
                return;
            }
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            GamePlayer gp = g.getGamePlayer(p);
            gp.addCoins(plugin.getCm().getCoinsCapture());
            ctw.setXp(ctw.getXp() + plugin.getCm().getXpCapture());
            if (Utils.isScrimEnabled()) {
                ctw.addCoins(plugin.getCm().getGCoinsCapture());
                ctw.addWoolCaptured();
            }


            team.sendMessage(plugin.getLang().get("messages.placeTeam").replaceAll("<player>", c + p.getName()).replaceAll("<place>", c + plugin.getLang().get("scoreboards.wools.captured")));
            if (!e.isCancelled() && !team.getCaptured().contains(c)) {
                if (plugin.getRankedManager().isRankedGame(g)) g.addCaptured(p);
                plugin.getRankedManager().rewardAction(g, p,
                        io.github.Leonardo0013YT.UltraCTW.managers.RankedProgress.Action.CAPTURE);
            }
            team.getCaptured().add(c); //clave pa agregar

            team.sendTitle(plugin.getLang().get("titles.captured.title").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured"))
                            .replaceAll("<color>", c + "")
                            .replaceAll("<player>", c + p.getName()),

                    plugin.getLang().get("titles.captured.subtitle").replaceAll("<player>", c + p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 30, 10);


            g.getTeams().values().stream().filter(t -> t.getId() != team.getId()).forEach(t -> {


                t.sendMessage(plugin.getLang().get("messages.capturedWool").replaceAll("<player>", c + p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));


                t.sendTitle(plugin.getLang().get("titles.otherCaptured.title").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured"))
                                .replaceAll("<player>", c + p.getName())
                                .replaceAll("<name>", team.getName())
                                .replaceAll("<color>", c + ""),

                        plugin.getLang().get("titles.otherCaptured.subtitle")
                                .replaceAll("<player>", c + p.getName())
                                .replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 30, 10);
            });
            team.playSound(plugin.getCm().getCaptured(), 1.0f, 1.0f);
            if (team.checkWools()) {
                g.win(team);
            }
            return;
        } else {
            if (item != null) {
                String co = NBTEditor.getString(item, "TEAM", "WOOL", "CAPTURE");
                if (co != null) {
                    ItemStack i = item.clone();
                    i.setAmount(1);
                    g.getWools().put(e.getBlockPlaced().getLocation(), i);
                    removeFromProgress(p, item, team, XMaterial.matchXMaterial(i));
                }
            }
        }
        Squared s1 = g.getPlayerSquared(l);
        Squared s2 = team.getPlayerSquared(l);
        if (s1 != null) {
            e.setCancelled(s1.isNoBreak());
            p.sendMessage(plugin.getLang().get("messages.noPlace"));
            return;
        }
        if (s2 != null) {
            e.setCancelled(s2.isNoBreak());
            p.sendMessage(plugin.getLang().get("messages.noPlace"));
            return;
        }
        if (e.getBlockPlaced().getType().equals(Material.HOPPER) && g.isNearby(l)) {
            e.setCancelled(true);
            p.sendMessage(plugin.getLang().get("messages.noPlaceHopper"));
            return;
        }
        if (!plugin.getCm().getBreakBypass().contains(l.getBlock().getType().name()) && !plugin.getCm().isTotalBreak()) {
            g.getPlaced().add(l);
        }
        CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
        ctw.setPlaced(ctw.getPlaced() + 1);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        Team team = g.getTeamPlayer(p);
        if (team == null || g.isState(State.WAITING) || g.isState(State.STARTING)) {
            if (g.getLobbyProtection() != null) {
                Squared s = g.getLobbyProtection();
                if (!s.isInCuboid(p)) {
                    p.teleport(g.getLobby());
                }
            }
            return;
        }
        Squared s2 = team.getPlayerSquared(e.getTo());
        if (s2 != null) {
            e.setCancelled(s2.isNoEntry());
            p.teleport(e.getFrom());
            p.setVelocity(p.getVelocity().multiply(-1));
            p.sendMessage(plugin.getLang().get("messages.noEntry"));
            return;
        }
        Location to = e.getTo();
        Location from = e.getFrom();
        if (to.getBlockX() != from.getBlockX() || to.getBlockY() != from.getBlockY() || to.getBlockZ() != from.getBlockZ()) {
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            ctw.setWalked(ctw.getWalked() + 1);
        }
        if (to.getBlockY() < 10) {
            if (plugin.getCm().isInstaKillOnVoidCTW()) {
                p.damage(1000);
            }
        }
    }

    @EventHandler
    public void onItemDespawn(ItemDespawnEvent e) {
        Item i = e.getEntity();
        if (i.hasMetadata("DROPPED")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        ItemStack item = e.getItemDrop().getItemStack();
        if (NBTEditor.contains(item, "FLAG", "PICKAXE", "DEFAULT")) {
            e.setCancelled(true);
            return;
        }
        if (plugin.getCm().getNoDrop().contains(item.getType().name())) {
            e.setCancelled(true);
            return;
        }
        if (item.equals(plugin.getIm().getPoints()) || item.equals(plugin.getIm().getLobby()) || item.equals(plugin.getIm().getTeams()) || item.equals(plugin.getIm().getLeave()) || item.equals(plugin.getIm().getSetup())) {
            e.setCancelled(true);
            return;
        }
        String co = NBTEditor.getString(item, "TEAM", "WOOL", "CAPTURE");
        if (co == null) return;
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        Team team = g.getTeamPlayer(p);
        if (team == null) return;
        e.getItemDrop().setMetadata("DROPPED", new FixedMetadataValue(UltraCTW.get(), co));
        removeFromProgress(p, item, team, XMaterial.matchXMaterial(item));
    }

    private void removeFromProgress(Player p, ItemStack item, Team team, XMaterial xMaterial) {
        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
            if (!p.getInventory().containsAtLeast(item, 1)) {
                ChatColor c = Utils.getColorByXMaterial(xMaterial);
                if (team.getInProgress().containsKey(c)) {
                    team.getInProgress().get(c).remove(p.getUniqueId());
                }
            }
        }, 1L);
    }

    @EventHandler
    public void onPickUp(PlayerPickupItemEvent e) {
        Player p = e.getPlayer();
        //CLAVE PARA NO DEJAR PONER LANAS NI QUE DROPEE EN EL PISO (HACER LUEGO)
        Item i = e.getItem();
        ChatColor c = null;
        if (i.hasMetadata("DROPPED")) {
            c = ChatColor.valueOf(i.getMetadata("DROPPED").get(0).asString());
        } else if (NBTEditor.contains(i.getItemStack(), "TEAM", "WOOL", "CAPTURE")) {
            c = ChatColor.valueOf(NBTEditor.getString(i.getItemStack(), "TEAM", "WOOL", "CAPTURE"));
        }
        if (c == null) return;
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        if (g.isState(State.FINISH) || g.isState(State.RESTARTING)) {
            e.setCancelled(true);
            return;
        }
        Team team = g.getTeamPlayer(p);
        if (team == null) return;
        if (!team.getColors().contains(c)) {
            e.setCancelled(true);
            p.sendMessage(plugin.getLang().get("messages.noYourWool"));
            e.getItem().remove();
            return;
        }
        if (team.getCaptured().contains(c)) {
            return;
        }
        ArrayList<Team> others = g.getTeams().values().stream().filter(t -> t.getId() != team.getId()).collect(Collectors.toCollection(ArrayList::new));
        team.getDropped().remove(c);
        team.getInProgress().putIfAbsent(c, new ArrayList<>());
        if (!team.getInProgress().get(c).contains(p.getUniqueId())) {
            team.getInProgress().get(c).add(p.getUniqueId());
            team.sendMessage(plugin.getLang().get("messages.teampick").replaceAll("<player>", p.getName()).replaceAll("<color>", c + "").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));
            ChatColor finalC = c;
            others.forEach(t -> t.sendMessage(plugin.getLang().get("messages.otherpick").replaceAll("<player>", p.getName()).replaceAll("<color>", finalC + "").replaceAll("<wool>", finalC + plugin.getLang().get("scoreboards.wools.captured"))));
            team.playSound(plugin.getCm().getPickUpTeam(), 1.0f, 1.0f);
            others.forEach(t -> t.playSound(plugin.getCm().getPickUpOthers(), 1.0f, 1.0f));
            if (Utils.isScrimEnabled()) {
                plugin.getDb().getCTWPlayer(p).addCoins(20);
            }
            plugin.getGm().getGameByPlayer(p).getGamePlayer(p).addCoins(20);
            p.sendMessage(plugin.getLang().get(p, "messages.woolPickupReward"));
            ItemStack[] armorContents = p.getInventory().getArmorContents(); // Obtener la armadura actual
            armorContents[2] = new ItemStack(Material.DIAMOND_CHESTPLATE); // Reemplazar solo la pechera (índice 2)
            armorContents[2].addEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL, 1);
            //armorContents[0] = new ItemStack(Material.DIAMOND_BOOTS); // Reemplazar solo la pechera (índice 0)
            p.getInventory().setArmorContents(armorContents); // Aplicar la armadura}
            p.setHealth(20);
            p.getInventory().remove(Material.GOLDEN_APPLE);
            p.getInventory().remove(Material.RED_ROSE);
            p.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 16));
            p.getInventory().addItem(new ItemStack(Material.WOOD, 64));
            p.getInventory().addItem(new ItemStack(Material.WOOD, 64));
            p.getInventory().addItem(new ItemStack(Material.WOOD, 64));
            //EDITADO PARA HYPIXEL p.setHealth(p.getMaxHealth());
            // Creamos una flor personalizada para el jugador
            ItemStack customFlower = createCustomFlower();
            // Aca doy flower al jugador
            p.getInventory().addItem(customFlower);

            //ESTO HE AÑADIDO
            String oldPrefix = NametagEdit.getApi().getNametag(p).getPrefix();
            String oldSuffix = NametagEdit.getApi().getNametag(p).getSuffix();
            NametagEdit.getApi().setNametag(p, oldPrefix, finalC + " ⬛" + oldSuffix);
            //


            // Obtener todas las lanas que lleva el jugador
            List<ChatColor> wools = new ArrayList<>(team.getInProgress().keySet().stream()
                    .filter(color -> team.getInProgress().get(color).contains(p.getUniqueId()))
                    .collect(Collectors.toList()));

            if (wools.size() == 1) {

                // Solo una lana
                setWoolHelmet(p, getWoolData(wools.get(0)));

            } else if (wools.size() >= 2) {

                // Alternar entre ambas lanas
                new BukkitRunnable() {

                    int index = 0;

                    @Override
                    public void run() {

                        if (!p.isOnline()) {
                            cancel();
                            return;
                        }

                        // Si ya no tiene lanas dejar de alternar
                        List<ChatColor> current = new ArrayList<>(team.getInProgress().keySet().stream()
                                .filter(color -> team.getInProgress().get(color).contains(p.getUniqueId()))
                                .collect(Collectors.toList()));

                        if (current.size() < 2) {
                            cancel();

                            if (current.size() == 1) {
                                setWoolHelmet(p, getWoolData(current.get(0)));
                            }

                            return;
                        }

                        ChatColor color = current.get(index % current.size());

                        setWoolHelmet(p, getWoolData(color));

                        index++;
                    }

                }.runTaskTimer(plugin, 0L, 20L); // cambia cada segundo
            }
            //TORNEO
            //enchantBow(p, 1);

            String woolTitle = plugin.getLang().get("titles.woolStolen.title")
                    .replace("<color>", finalC.toString())
                    .replace("<player>", p.getName());
            String woolSubtitle = plugin.getLang().get("titles.woolStolen.subtitle")
                    .replace("<color>", finalC.toString())
                    .replace("<player>", p.getName());
            g.sendGameTitle(woolTitle, woolSubtitle, 0, 50, 0);
        }
    }

    //REDUCIR DAÑO DEL ARCO
    @EventHandler
    public void onArrowHit(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player && event.getDamager() instanceof Arrow) {
            event.setDamage(event.getDamage() * 0.70); //
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            Game g = plugin.getGm().getGameByPlayer(p);
            if (g != null) {
                Team team = g.getTeamPlayer(p);
                if (team == null || g.isState(State.WAITING) || g.isState(State.STARTING)) {
                    e.setCancelled(true);
                    return;
                }
                return;
            }
            GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
            if (gf != null) {
                FlagTeam team = gf.getTeamPlayer(p);
                if (team == null || gf.isState(State.WAITING) || gf.isState(State.STARTING)) {
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onDamageByEntity(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            if (e.getDamager() instanceof Player) {
                Player d = (Player) e.getDamager();
                if (checkDamage(e, p, d)) return;
            }
            if (e.getDamager() instanceof Projectile && ((Projectile) e.getDamager()).getShooter() instanceof Player) {
                Player d = (Player) ((Projectile) e.getDamager()).getShooter();
                if (checkDamage(e, p, d)) return;
                FlagListener.addStats(e, p, d, plugin);
            }
        }
    }

    private boolean checkDamage(EntityDamageByEntityEvent e, Player p, Player d) {
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return true;
        if (plugin.getRankedManager().isRankedRace(g)) {
            e.setCancelled(true);
            return true;
        }
        Team tp = g.getTeamPlayer(p);
        Team td = g.getTeamPlayer(d);
        if (tp == null || td == null) {
            e.setCancelled(true);
            return true;
        }
        if (tp.equals(td)) {
            e.setCancelled(true);
            return true;
        }
        double damage = e.getFinalDamage();
        CTWPlayer cd = plugin.getDb().getCTWPlayer(d);
        if (cd != null) cd.addDamageDealt(damage);
        io.github.Leonardo0013YT.UltraCTW.game.GamePlayer gpd = g.getGamePlayer(d);
        if (gpd != null) gpd.addDamageDealt(damage);
        plugin.getTgm().setTag(d, p, damage);
        return false;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        Player d = p.getKiller();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        // Guardar los ítems antes de que sean eliminados
        ItemStack[] invBD = p.getInventory().getContents().clone();
        if (plugin.getCm().isDCMDEnabled()) {
            plugin.getCm().getDeathCommands().forEach(c -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replaceAll("<player>", p.getName())));
        }
        e.getDrops().clear();
        e.setDroppedExp(0);
        e.setDeathMessage(null);
        if (d != null) {
            CTWPlayer sk = plugin.getDb().getCTWPlayer(d);
            if (sk != null) {
                if (plugin.getCm().isKCMDEnabled()) {
                    plugin.getCm().getKillCommands().forEach(c -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replaceAll("<player>", d.getName())));
                }
                if (p.getLastDamageCause() == null || p.getLastDamageCause().getCause() == null) {
                    EntityDamageEvent.DamageCause cause = EntityDamageEvent.DamageCause.CONTACT;
                    plugin.getTm().execute(p, cause, g, sk.getTaunt());
                } else {
                    EntityDamageEvent.DamageCause cause = p.getLastDamageCause().getCause();
                    plugin.getTm().execute(p, cause, g, sk.getTaunt());
                }
                plugin.getKem().execute(g, d, p, p.getLocation(), sk.getKillEffect());
                plugin.getKsm().execute(d, p, sk.getKillSound());

                //GAP
                ItemStack gap = new ItemStack(Material.GOLDEN_APPLE, 1);

                d.getInventory().addItem(gap);
            } else {
                executeTauntDefault(p, g);
            }
        } else {
            executeTauntDefault(p, g);
        }
        plugin.getTgm().executeRewards(p, p.getMaxHealth());
        new BukkitRunnable() {
            @Override
            public void run() {
                p.spigot().respawn();
                Team tp = g.getTeamPlayer(p);
                g.addDeath(p);
                if (d != null) {
                    d.playSound(d.getLocation(), Sound.ORB_PICKUP, 1.0f, 1.0f);
                }
                //ACA ME QUEDE
                if (hasWool(invBD) && d != null) {
                    g.addDefense(d);
                    d.sendMessage(plugin.getLang().get(d, "messages.woolDefense"));
                    plugin.getDb().getCTWPlayer(d).addCoins(40);
                    plugin.getGm().getGameByPlayer(p).getGamePlayer(p).addCoins(40);
                    d.sendMessage(plugin.getLang().get(d, "messages.woolDefenseReward"));
                    ItemStack arrow = new ItemStack(Material.ARROW, 10);
                    d.getInventory().addItem(arrow);
                } else {
                    if (d != null) {
                        ItemStack arrow = new ItemStack(Material.ARROW, 8);
                        d.getInventory().addItem(arrow);
                    }
                }
                respawn(tp, g, p);

                for (io.github.gonalez.znpcs.npc.NPC npc : io.github.gonalez.znpcs.npc.NPC.all()) {
                    if (npc.getNpcPojo().getId() >= 500) {
                        npc.getViewers().remove(new ZUser(p.getUniqueId()));
                        npc.delete(new ZUser(p.getUniqueId()));
                        npc.getViewers().add(new ZUser(p.getUniqueId())); // fuerza que el NPC se muestre al jugador
                        npc.spawn(new ZUser(p.getUniqueId()));
                    }
                }

            }
        }.runTaskLater(plugin, 3L);
    }

    public static boolean hasWool(ItemStack[] inv) {
        for (ItemStack item : inv) {
            if (item != null && item.getType() == Material.WOOL) {
                return true; // Tiene al menos una lana en su inventario
            }
        }
        return false; // No tiene lanas
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Game g = plugin.getGm().getGameByPlayer(p);
        if (g == null) return;
        e.setRespawnLocation(g.getTeamPlayer(p).getSpawn());

    }

    private void executeTauntDefault(Player p, Game g) {
        if (p.getLastDamageCause() == null || p.getLastDamageCause().getCause() == null) {
            EntityDamageEvent.DamageCause cause = EntityDamageEvent.DamageCause.CONTACT;
            plugin.getTm().execute(p, cause, g, 0);
        } else {
            EntityDamageEvent.DamageCause cause = p.getLastDamageCause().getCause();
            plugin.getTm().execute(p, cause, g, 0);
        }
    }


    @EventHandler
    public void onArrowHitLife(EntityDamageByEntityEvent event) {
        // Verificar si la entidad dañada es un jugador
        if (event.getEntity() instanceof Player) {
            Player jugador = (Player) event.getEntity();
            Game game = plugin.getGm().getGameByPlayer(jugador);
            if (game != null && !plugin.getRankedManager().isRankedRace(game)) {

                ChatColor tc = plugin.getGm().getGameByPlayer(jugador).getTeamPlayer(jugador).getColor();
                // Verificar si el atacante es una flecha y si fue disparada por un jugador
                if (event.getDamager() instanceof Arrow) {
                    Arrow flecha = (Arrow) event.getDamager();
                    Entity shooter = (Entity) flecha.getShooter();

                    if (shooter instanceof Player) {
                        Player atacante = (Player) shooter;
                        Team tp = plugin.getGm().getGameByPlayer(jugador).getTeamPlayer(jugador);
                        Team ta = plugin.getGm().getGameByPlayer(atacante).getTeamPlayer(atacante);
                        if (!tp.equals(ta)) {


                            // Obtener la vida restante del jugador dañado
                            double vidaRestante = jugador.getHealth() - event.getFinalDamage();
                            if (vidaRestante < 0) vidaRestante = 0; // Evitar valores negativos

                            // Enviar el action bar al atacante con la vida restante del enemigo
                            enviarActionBar(atacante, tc + jugador.getName() + ": " + ChatColor.YELLOW + (int) vidaRestante + ChatColor.RED + " ❤");

                            String mensaje = tc + jugador.getName() + "&e has: &f" + (int) vidaRestante + "&c❤";
                            atacante.sendMessage(ChatColor.translateAlternateColorCodes('&', mensaje));
                        }
                    }
                }
            }
        }
    }

    public void enviarActionBar(Player jugador, String mensaje) {
        IChatBaseComponent actionBarMessage = IChatBaseComponent.ChatSerializer.a("{\"text\": \"" + mensaje + "\"}");
        PacketPlayOutChat packet = new PacketPlayOutChat(actionBarMessage, (byte) 2);
        ((CraftPlayer) jugador).getHandle().playerConnection.sendPacket(packet);
    }


    @EventHandler
    public void onLaunch(ProjectileLaunchEvent e) {
        if (e.getEntity().getShooter() instanceof Player) {
            Player p = (Player) e.getEntity().getShooter();
            Game g = plugin.getGm().getGameByPlayer(p);
            if (g == null) {
                return;
            }
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            if (ctw == null) return;
            ctw.setShots(ctw.getShots() + 1);
            if (e.getEntity() instanceof org.bukkit.entity.Arrow) {
                ctw.addArrowShots(1);
                if (g.getGamePlayer(p) != null) g.getGamePlayer(p).addArrowShot();
            }
            Projectile proj = e.getEntity();
            Trail trail = plugin.getTlm().getTrails().get(ctw.getTrail());
            if (trail == null) {
                return;
            }
            plugin.getTlm().spawnTrail(proj, trail);
        }
    }

    @EventHandler
    public void onHealth(EntityRegainHealthEvent e) {
        if (e.getEntity() instanceof Player) {
            Player p = (Player) e.getEntity();
            if (!plugin.getTgm().hasTag(p)) return;
            Tagged tag = plugin.getTgm().getTagged(p);
            tag.removeDamage(e.getAmount());
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (p.getItemInHand() == null || p.getItemInHand().getType().equals(Material.AIR)) {
            return;
        }
        ItemStack item = p.getItemInHand();
        if ((item.getType().equals(Material.LAVA_BUCKET) || item.getType().equals(Material.WATER_BUCKET))) {
            Game game = plugin.getGm().getGameByPlayer(p);
            if (game != null) {
                Squared s = game.getPlayerSquared(p);
                if (s != null && s.isNoBreak()) {
                    e.setCancelled(true);
                    return;
                }
            }
        }

        // Verifica si la acción es física (placa de presión) y si el jugador tiene el ítem de equipos
        if (e.getAction() == Action.PHYSICAL && item.equals(plugin.getIm().getTeams())) {
            // Cancela el evento para que no se ejecute la lógica de abrir el menú
            e.setCancelled(true);
        }

        if (item.equals(plugin.getIm().getTeams())) {
            if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
                p.sendMessage(plugin.getLang().get(p, "ranked.teamJoinBlocked"));
                return;
            }
            Game game = plugin.getGm().getGameByPlayer(p);
            GameFlag gamef = plugin.getGm().getGameFlagByPlayer(p);
            if (game != null) {
                plugin.getGem().createTeamsMenu(p, game);
            } else if (gamef != null) {
                plugin.getGem().createTeamsMenu(p, gamef);
            }
        }
        if (item.equals(plugin.getIm().getLobby())) {
            p.chat(plugin.getCm().getItemLobbyCMD());
        }
        if (item.equals(plugin.getIm().getLeave())) {
            plugin.getGm().removePlayerGame(p, true);
            if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isSendLobbyOnQuit()) {
                plugin.sendToServer(p, plugin.getCm().getBungeeModeLobbyServer());
            }
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        Location from = e.getFrom();
        Location to = e.getTo();
        if (to.getWorld().getName().equals(from.getWorld().getName())) {
            return;
        }
        Player p = e.getPlayer();
        from.getWorld().getPlayers().forEach(pl -> pl.hidePlayer(p));
        from.getWorld().getPlayers().forEach(p::hidePlayer);
        for (Player pl : to.getWorld().getPlayers()) {
            pl.showPlayer(p);
        }
        for (Player pl : to.getWorld().getPlayers()) {
            p.showPlayer(pl);
        }
    }

    @EventHandler
    public void onCMD(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        Game game = plugin.getGm().getGameByPlayer(p);
        if (game == null) {
            return;
        }
        if (p.hasPermission("ultractw.mod")) {
            return;
        }
        for (String cmd : plugin.getCm().getWhitelistedCMD()) {
            if (e.getMessage().startsWith(cmd)) {
                return;
            }
        }
        e.setCancelled(true);
        p.sendMessage(plugin.getLang().get(p, "messages.noIngame"));
    }

    private boolean check(Player p1, Player p2) {
        return !p1.getWorld().getName().equals(p2.getWorld().getName());
    }

    private void respawn(Team team, Game g, Player p) {
        p.getWorld().playSound(p.getLocation(), XSound.ENTITY_PLAYER_HURT.parseSound(), 1.0F, 1.0F);
        p.closeInventory();
        p.getInventory().clear();
        p.setNoDamageTicks(40);
        p.setFallDistance(0);
        p.setLevel(0);
        p.setExp(0);
        p.setHealth(p.getMaxHealth());
        p.teleport(team.getSpawn());
        p.setFoodLevel(20);
        plugin.getKm().giveDefaultKit(p, g, team);

        //DAR INV SI TIENE
        plugin.getLayoutManager().giveSavedKit(p);
        //DAR INV SI TIENE

        if (p.hasPermission("ctw.vip")) {
            changeArmorColor(p, plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor());
        }

        NametagEdit.getApi().setNametag(p, team.getColor() + "", "");
        for (ChatColor c : team.getColors()) {
            if (team.getInProgress().get(c).isEmpty()) continue;
            //team.getInProgress().get(c).remove(p.getUniqueId());
            /*if (team.getInProgress().get(c).isEmpty()) {
                g.sendGameMessage(plugin.getLang().get("messages.lost").replaceAll("<player>", p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));
                team.sendTitle(plugin.getLang().get("titles.dropped.title"), plugin.getLang().get("titles.dropped.subtitle").replaceAll("<player>", p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 20, 0);
                g.sendGameSound(Sound.PIG_DEATH);
            }
            */

            //añadido
            if (team.getInProgress().get(c).contains(p.getUniqueId())) {
                g.sendGameMessage(plugin.getLang().get("messages.lost").replaceAll("<player>", p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));
                team.sendTitle(plugin.getLang().get("titles.dropped.title"), plugin.getLang().get("titles.dropped.subtitle").replaceAll("<player>", p.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 20, 0);
                g.sendGameSound(Sound.PIG_DEATH);
            }
            team.getInProgress().get(c).remove(p.getUniqueId());
        }
        p.setFireTicks(0);
        for (PotionEffect ef : p.getActivePotionEffects()) {
            p.removePotionEffect(ef.getType());
        }
        p.updateInventory();
        /*DAR EFECTO HASTE AL INICIAR
        if(g.getTime() <= 300){
            int duration = 5 * 60 * 20; // 5 minutos en ticks (1 segundo = 20 ticks)
            int durationInSecs = duration / 20;
            int time = g.getTime();
            int lastDuration = (durationInSecs - time)*20;
            int level = 1; // Nivel I (para nivel II usa 1, para III usa 2, etc.)
            p.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, lastDuration, level, true));
            p.sendMessage(ChatColor.GREEN + "Has recibido Prisa minera por 5 minutos!");
        }
        DAR EFECTO HASTE AL INICIAR*/
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        int scrimTimeP = scrimConfig.getInt("scrimTime");
        if (scrimTimeP != 0) {
            if (g.getTime() <= scrimTimeP) {
                int duration = scrimTimeP * 20; // tiempo minutos en ticks (1 segundo = 20 ticks)
                int durationInSecs = duration / 20;
                int time = g.getTime();
                int lastDuration = (durationInSecs - time) * 20;
                int level = 1; // Nivel I (para nivel II usa 1, para III usa 2, etc.)
                p.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, lastDuration, level, true));
                p.sendMessage(ChatColor.GREEN + "You got Haste for the Preparation Period");
            }
        }
        p.setGameMode(GameMode.SURVIVAL);
    }

    private void givePlayerItems(Player p) {
        if (plugin.getCm().isItemLobbyEnabled()) {
            p.getInventory().setItem(plugin.getCm().getItemLobbySlot(), plugin.getIm().getLobby());
        }
    }

    private ItemStack createCustomFlower() {
        // Creamos un ItemStack de una flor, por ejemplo, una Dandelion
        ItemStack flower = new ItemStack(Material.RED_ROSE);

        // Obtenemos el ItemMeta para agregar nombre y lore
        ItemMeta meta = flower.getItemMeta();
        if (meta != null) {
            // Establecemos un nombre personalizado
            meta.setDisplayName("§eLucky Flower");

            // Agregamos lore personalizado
            List<String> lore = new ArrayList<>();
            lore.add("§7A present from me - Joo.");
            lore.add("§7I hope you can capture the wool!.");
            meta.setLore(lore);

            // Aplicamos el ItemMeta al ItemStack
            flower.setItemMeta(meta);
        }

        return flower;
    }

    public void enchantBow(Player player, int powerLevel) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.BOW) {
                item.addEnchantment(Enchantment.ARROW_DAMAGE, powerLevel);
                return; // Sale del loop después de encantar el primer arco encontrado
            }
        }
        player.sendMessage("§cYou dont have a bow to enchant!");
    }

    //COLOR ARMOR
    public void changeArmorColor(Player player, ChatColor tc) {
        Color colorArmadura;
        switch (tc) {
            case RED:
                colorArmadura = Color.fromRGB(224, 123, 0);
                break;
            case BLUE:
                colorArmadura = Color.fromRGB(144, 0, 224);
                break;
            default:
                colorArmadura = Color.GRAY;
                break;
        }

        player.getInventory().setHelmet(createArmor(colorArmadura, Material.LEATHER_HELMET));
        player.getInventory().setChestplate(createArmor(colorArmadura, Material.LEATHER_CHESTPLATE));
        player.getInventory().setLeggings(createArmor(colorArmadura, Material.LEATHER_LEGGINGS));
        player.getInventory().setBoots(createArmor(colorArmadura, Material.LEATHER_BOOTS));
    }

    private ItemStack createArmor(Color color, Material tipo) {
        ItemStack item = new ItemStack(tipo);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(color);
        item.setItemMeta(meta);
        return item;
    }


    //END COLOR ARMOR

    private void setWoolHelmet(Player p, short data) {

        ItemStack helmet = new ItemStack(Material.WOOL, 1, data);

        ItemMeta meta = helmet.getItemMeta();
        //meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        helmet.setItemMeta(meta);

        p.getInventory().setHelmet(helmet);
    }

    private short getWoolData(ChatColor color) {

        switch (color) {
            case BLACK:
                return 15;
            case DARK_BLUE:
                return 11;
            case DARK_GREEN:
                return 13;
            case DARK_AQUA:
                return 9;
            case DARK_RED:
                return 14;
            case DARK_PURPLE:
                return 10;
            case GOLD:
                return 1;
            case GRAY:
                return 7;
            case DARK_GRAY:
                return 8;
            case BLUE:
                return 11;
            case GREEN:
                return 5;
            case AQUA:
                return 6;
            case RED:
                return 14;
            case LIGHT_PURPLE:
                return 6;
            case YELLOW:
                return 4;
            case WHITE:
                return 0;
            default:
                return 0;
        }
    }
}
