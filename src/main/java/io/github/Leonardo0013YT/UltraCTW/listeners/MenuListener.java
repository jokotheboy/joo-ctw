package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.inventories.RankedPassMenu;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.RankedManager;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.killeffects.UltraKillEffect;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.killsounds.KillSound;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.kits.Kit;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.kits.KitLevel;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.shopkeepers.ShopKeeper;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.taunts.Taunt;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.trails.Trail;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.windances.UltraWinDance;
import io.github.Leonardo0013YT.UltraCTW.cosmetics.wineffects.UltraWinEffect;
import io.github.Leonardo0013YT.UltraCTW.game.GameFlag;
import io.github.Leonardo0013YT.UltraCTW.game.GamePlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.shop.Shop;
import io.github.Leonardo0013YT.UltraCTW.shop.ShopItem;
import io.github.Leonardo0013YT.UltraCTW.team.FlagTeam;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.upgrades.Upgrade;
import io.github.Leonardo0013YT.UltraCTW.upgrades.UpgradeLevel;
import io.github.Leonardo0013YT.UltraCTW.utils.NBTEditor;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import io.github.Leonardo0013YT.UltraCTW.xseries.XSound;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.concurrent.atomic.AtomicBoolean;

public class MenuListener implements Listener {

    private UltraCTW plugin;

    public MenuListener(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMenu(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof RankedPassMenu) {
            e.setCancelled(true);
            if (!(e.getWhoClicked() instanceof Player)
                    || e.getClick() != org.bukkit.event.inventory.ClickType.LEFT) return;
            Player player = (Player) e.getWhoClicked();
            RankedPassMenu menu = (RankedPassMenu) e.getView().getTopInventory().getHolder();
            int slot = e.getRawSlot();
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.getOpenInventory().getTopInventory().getHolder() == menu) {
                    menu.click(player, slot, plugin.getRankedManager().getProgress());
                }
            });
            return;
        }
        if (e.getView().getTopInventory().getHolder() instanceof RankedBoxesMenu) {
            e.setCancelled(true);
            clickRankedBoxes(e, (RankedBoxesMenu) e.getView().getTopInventory().getHolder());
            return;
        }
        if (e.getSlotType().equals(InventoryType.SlotType.OUTSIDE) || e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
            return;
        }
        ItemStack item = e.getCurrentItem();
        if (item.equals(plugin.getIm().getPoints()) || item.equals(plugin.getIm().getLobby()) || item.equals(plugin.getIm().getTeams()) || item.equals(plugin.getIm().getLeave()) || item.equals(plugin.getIm().getSetup())) {
            e.setCancelled(true);
            return;
        }
        Player p = (Player) e.getWhoClicked();
        if (plugin.getRankedManager() != null && e.getView().getTitle().equals(plugin.getRankedManager().getVetoTitle())) {
            e.setCancelled(true);
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
            String mapName = ChatColor.stripColor(item.getItemMeta().getDisplayName());
            plugin.getRankedManager().handleVetoClick(p, mapName);
            return;
        }
        if (plugin.getRankedManager() != null && e.getView().getTitle().equals(plugin.getRankedManager().getPickTitle())) {
            e.setCancelled(true);
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
            String target = ChatColor.stripColor(item.getItemMeta().getDisplayName());
            plugin.getRankedManager().handlePickGuiClick(p, target);
            return;
        }
        if (e.getView().getTitle().equals("Ranked Season")) {
            e.setCancelled(true);
            if (!p.hasPermission("ctw.admin")) return;
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
            String season = ChatColor.stripColor(item.getItemMeta().getDisplayName()).trim().toUpperCase();
            if (plugin.getRankedManager() != null) {
                plugin.getRankedManager().setSeason(season);
                p.sendMessage(plugin.getLang().get(p, "ranked.seasonSet").replace("<season>", season));
            }
            p.closeInventory();
            return;
        }
        if (e.getView().getTitle().equals("Ranked Admin")) {
            e.setCancelled(true);
            if (!p.hasPermission("ctw.admin")) return;
            String dn = item.hasItemMeta() && item.getItemMeta().hasDisplayName() ? ChatColor.stripColor(item.getItemMeta().getDisplayName()) : "";
            if (dn.equalsIgnoreCase("Historial de Partidas")) { openRankedHistory(p); return; }
            if (dn.equalsIgnoreCase("Configuracion Ranked")) { openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("Arenas Ranked")) { openRankedArenas(p); return; }
            if (dn.equalsIgnoreCase("Temporada")) { openRankedSeason(p); return; }
            return;
        }
        if (e.getView().getTitle().equals("Ranked History")) {
            e.setCancelled(true);
            if (!p.hasPermission("ctw.admin")) return;
            if (!item.hasItemMeta() || !item.getItemMeta().hasLore()) return;
            int matchId = -1;
            for (String l : item.getItemMeta().getLore()) {
                String s = ChatColor.stripColor(l);
                if (s.startsWith("ID: ")) { try { matchId = Integer.parseInt(s.substring(4).trim()); } catch (Exception ignored) {} }
            }
            if (matchId <= 0) return;
            boolean reverted = ChatColor.stripColor(item.getItemMeta().getDisplayName()).toLowerCase().contains("revertida");
            boolean ok;
            if (reverted) ok = plugin.getDb().unrevertRankedMatch(matchId);
            else ok = plugin.getDb().revertRankedMatch(matchId);
            p.sendMessage(ok ? ChatColor.GREEN + "Match #" + matchId + " actualizado." : ChatColor.RED + "No se pudo cambiar el estado del match #" + matchId);
            openRankedHistory(p);
            return;
        }
        if (e.getView().getTitle().equals("Ranked Settings")) {
            e.setCancelled(true);
            if (!p.hasPermission("ctw.admin")) return;
            String dn = item.hasItemMeta() && item.getItemMeta().hasDisplayName() ? ChatColor.stripColor(item.getItemMeta().getDisplayName()) : "";
            RankedManager rm = plugin.getRankedManager();
            if (rm == null) return;
            org.bukkit.configuration.file.FileConfiguration cfg = rm.getConfig();
            if (dn.equalsIgnoreCase("TeamSize +1")) { cfg.set("teamSize", rm.getTeamSize() + 1); rm.saveConfig(cfg); openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("TeamSize -1")) { cfg.set("teamSize", Math.max(1, rm.getTeamSize() - 1)); rm.saveConfig(cfg); openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("Set Ranked Lobby")) { cfg.set("pickLobby.spawn", io.github.Leonardo0013YT.UltraCTW.utils.Utils.getLocationString(p.getLocation())); cfg.set("pickLobby.enabled", true); rm.saveConfig(cfg); p.sendMessage(ChatColor.GREEN+"Ranked lobby seteado."); openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("Add Pick Box")) { java.util.List<String> boxes = cfg.getStringList("pickLobby.boxes"); boxes.add(io.github.Leonardo0013YT.UltraCTW.utils.Utils.getLocationString(p.getLocation())); cfg.set("pickLobby.boxes", boxes); cfg.set("pickLobby.enabled", true); rm.saveConfig(cfg); p.sendMessage(ChatColor.GREEN+"Box agregada (#"+boxes.size()+")."); openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("Clear Pick Boxes")) { cfg.set("pickLobby.boxes", new java.util.ArrayList<String>()); rm.saveConfig(cfg); p.sendMessage(ChatColor.GREEN+"Boxes limpiadas."); openRankedSettings(p); return; }
            if (dn.equalsIgnoreCase("Set Top ELO")) { rm.setTopEloLocation(p.getLocation()); p.sendMessage(ChatColor.GREEN+"Top ELO seteado."); p.closeInventory(); return; }
            return;
        }
        if (e.getView().getTitle().equals("Ranked Arenas")) {
            e.setCancelled(true);
            if (!p.hasPermission("ctw.admin")) return;
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
            String arena = ChatColor.stripColor(item.getItemMeta().getDisplayName());
            io.github.Leonardo0013YT.UltraCTW.config.Settings arenas = new io.github.Leonardo0013YT.UltraCTW.config.Settings(plugin, "arenas", true, true);
            boolean cur = arenas.getConfig().getBoolean("arenas." + arena + ".ranked-mode");
            arenas.set("arenas." + arena + ".ranked-mode", !cur);
            arenas.save();
            openRankedArenas(p);
            return;
        }
        if (e.getView().getTitle().equals(io.github.Leonardo0013YT.UltraCTW.cmds.JoinCMD.MENU_TITLE)) {
            e.setCancelled(true);
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
            String dn = ChatColor.stripColor(item.getItemMeta().getDisplayName());
            if (dn.equalsIgnoreCase("Ranked Menu")) {
                openRankedBoxes(plugin, p);
                return;
            }
            if (dn.equalsIgnoreCase("Kit Edit")) {
                new io.github.Leonardo0013YT.UltraCTW.cmds.KitCMD(plugin).openKitMenu(p);
                return;
            }
            if (dn.equalsIgnoreCase("Entrar a la Arena")) {
                p.closeInventory();
                new io.github.Leonardo0013YT.UltraCTW.cmds.JoinCMD(plugin).doJoin(p);
                return;
            }
            if (dn.equalsIgnoreCase("Cerrar")) {
                p.closeInventory();
                return;
            }
            return;
        }
        if (e.getView().getTitle().equals(plugin.getLang().get("menus.buffItems.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            String key = NBTEditor.getString(item, "BUFF", "FLAG", "MENU");
            if (key == null || !plugin.getUm().getShops().containsKey(key)) return;
            String sKey = NBTEditor.getString(item, "SHOP", "FLAG", "MENU");
            Shop shop = plugin.getUm().getShops().get(key);
            if (!shop.getItems().containsKey(sKey)) return;
            ShopItem si = shop.getItems().get(sKey);
            GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
            GamePlayer gp = gf.getGamePlayer(p);
            if (si.getPrice() > gp.getCoins()) {
                p.sendMessage(plugin.getLang().get("messages.noCoins"));
                return;
            }
            FlagTeam ft = gf.getTeamPlayer(p);
            if (ft == null) return;
            si.execute(gf, ft);
            if (si.isYourTeam()) {
                ft.sendMessage(plugin.getLang().get("messages.buyedTeam").replace("<player>", p.getName()).replace("<enchant>", si.getName()));
            } else {
                ft.sendMessage(plugin.getLang().get("messages.buyedOtherTeam").replace("<player>", p.getName()).replace("<enchant>", si.getName()));
            }
        }
        if (e.getView().getTitle().equals(plugin.getLang().get("menus.buffDebuff.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            String key = NBTEditor.getString(item, "BUFF", "FLAG", "MENU");
            if (key == null || !plugin.getUm().getShops().containsKey(key)) return;
            GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
            GamePlayer gp = gf.getGamePlayer(p);
            plugin.getFgm().createShopItemsMenu(p, plugin.getUm().getShops().get(key), gp);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get("menus.upgrades.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            String key = NBTEditor.getString(item, "UPGRADE", "FLAG", "MENU");
            if (key == null || !plugin.getUm().getUpgrades().containsKey(key)) return;
            Upgrade upgrade = plugin.getUm().getUpgrade(key);
            GameFlag gf = plugin.getGm().getGameFlagByPlayer(p);
            GamePlayer gp = gf.getGamePlayer(p);
            UpgradeLevel next;
            FlagTeam ft = gf.getTeamPlayer(p);
            if (key.equalsIgnoreCase("youpickaxe")) {
                next = upgrade.getNextLevel(gp.getPiUpgrade());
                gp.setPickaxeKey(key);
            } else {
                next = upgrade.getNextLevel(ft.getUpgradeHaste());
                gp.setTeamHaste(key);
            }
            if (next == null) {
                p.sendMessage(plugin.getLang().get("messages.maxImprovement"));
                return;
            }
            if (next.getPrice() < gp.getCoins()) {
                AtomicBoolean hand = new AtomicBoolean(true);
                upgrade.apply(r -> {
                    if (!r) {
                        p.sendMessage(plugin.getLang().get("messages.needItemHand"));
                        hand.set(false);
                    }
                }, p, ft, next);
                if (!hand.get()) return;
                gp.removeCoins(next.getPrice());
                if (key.equalsIgnoreCase("youpickaxe")) {
                    gp.setPiUpgrade(gp.getPiUpgrade() + 1);
                } else if (key.equalsIgnoreCase("teampickaxe")) {
                    ft.setUpgradeHaste(ft.getUpgradeHaste() + 1);
                }
                p.playSound(p.getLocation(), XSound.BLOCK_NOTE_BLOCK_PLING.parseSound(), 1.0f, 1.0f);
                p.sendMessage(plugin.getLang().get("messages.buyed").replace("<enchant>", next.getName()));
                plugin.getFgm().createMainUpgradeMenu(p);
            } else {
                p.playSound(p.getLocation(), XSound.ENTITY_ENDERMAN_TELEPORT.parseSound(), 1.0f, 1.0f);
                p.sendMessage(plugin.getLang().get("messages.noCoins"));
            }
        }
        if (e.getView().getTitle().equals(plugin.getLang().get("menus.shop.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            int id = NBTEditor.getInt(item, "SHOP", "ID", "BUY");
            io.github.Leonardo0013YT.UltraCTW.objects.ShopItem si = plugin.getShm().getItems().get(id);
            if (si == null) return;
            plugin.getShm().buy(p, si, si.getItem().getItemMeta().getDisplayName());
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.kitlevels.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (display.equals(plugin.getLang().get(p, "menus.kitlevels.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            Kit k = plugin.getKm().getKitByItem(p, item);
            if (k == null) {
                return;
            }
            KitLevel kl = plugin.getKm().getKitLevelByItem(k, p, item);
            if (kl == null) {
                return;
            }
            plugin.getShm().buy(p, kl, k.getName());
            p.closeInventory();
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.kitflaglevels.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (display.equals(plugin.getLang().get(p, "menus.kitflaglevels.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            Kit k = plugin.getKm().getKitByItem(p, item);
            if (k == null) {
                return;
            }
            KitLevel kl = plugin.getKm().getKitLevelByItem(k, p, item);
            if (kl == null) {
                return;
            }
            if (p.hasPermission(kl.getAutoGivePermission())) {
                sw.setKit(k.getId());
                sw.setKitLevel(kl.getLevel());
                p.sendMessage(plugin.getLang().get(p, "messages.select").replaceAll("<kit>", k.getName()));
                plugin.getUim().createKitSelectorMenu(p);
                return;
            }
            if (!sw.hasKitLevel(k.getId(), kl.getLevel())) {
                if (kl.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, kl, k.getName());
                }
            } else {
                sw.setKit(k.getId());
                sw.setKitLevel(kl.getLevel());
                p.sendMessage(plugin.getLang().get(p, "messages.select").replaceAll("<kit>", k.getName()));
            }
            p.closeInventory();
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.kitflagselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (e.getClick().equals(ClickType.LEFT)) {
                if (display.equals(plugin.getLang().get(p, "menus.kitflagselector.close.nameItem"))) {
                    if (e.getClick().equals(ClickType.RIGHT)) {
                        p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                        return;
                    }
                    p.closeInventory();
                    return;
                }
            }
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createKitFlagSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createKitFlagSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.kitflagselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.kitflagselector.deselect.nameItem"))) {
                p.sendMessage(plugin.getLang().get(p, "messages.deselect"));
                plugin.getUim().createKitFlagSelectorMenu(p);
                return;
            }
            Kit k = plugin.getKm().getKitByItem(p, item);
            if (k == null) {
                return;
            }
            plugin.getUim().createFlagKitLevelSelectorMenu(p, k);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.kitselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (e.getClick().equals(ClickType.LEFT)) {
                if (display.equals(plugin.getLang().get(p, "menus.kitselector.close.nameItem"))) {
                    if (e.getClick().equals(ClickType.RIGHT)) {
                        p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                        return;
                    }
                    p.closeInventory();
                    return;
                }
            }
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createKitSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createKitSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.kitselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.kitselector.deselect.nameItem"))) {
                p.sendMessage(plugin.getLang().get(p, "messages.deselect"));
                plugin.getUim().createKitSelectorMenu(p);
                return;
            }
            Kit k = plugin.getKm().getKitByItem(p, item);
            if (k == null) {
                return;
            }
            plugin.getUim().createKitLevelSelectorMenu(p, k);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get("menus.teams.title"))) {
            e.setCancelled(true);
            if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
                return;
            }
            Game game = plugin.getGm().getGameByPlayer(p);
            GameFlag gamef = plugin.getGm().getGameFlagByPlayer(p);
            String d = item.getItemMeta().getDisplayName();
            if (d.equals(plugin.getLang().get("menus.teams.random.nameItem"))) {
                if (game != null) {
                    game.addPlayerRandomTeam(p);
                } else {
                    gamef.addPlayerRandomTeam(p);
                }
                p.closeInventory();
                return;
            }
            String co = NBTEditor.getString(item, "SELECTOR", "TEAM", "COLOR");
            if (co == null) return;
            if (!p.hasPermission("ctw.teams.select")) {
                p.sendMessage(plugin.getLang().get("messages.noSelector"));
                return;
            }
            ChatColor c = ChatColor.valueOf(co);
            if (game != null) {
                if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.teamJoinBlocked"));
                    p.closeInventory();
                    return;
                }
                Team team = game.getTeams().get(c);
                Team mayo = Utils.getMajorPlayersTeam(game);
                if (team.getTeamSize() > mayo.getTeamSize()) {
                    p.sendMessage(plugin.getLang().get("messages.teamMajorPlayers"));
                    return;
                }
                game.addPlayerTeam(p, team);
                p.sendMessage(plugin.getLang().get("messages.joinTeam").replaceAll("<team>", team.getName()));
            } else {
                if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.teamJoinBlocked"));
                    p.closeInventory();
                    return;
                }
                FlagTeam team = gamef.getTeams().get(c);
                FlagTeam mayo = Utils.getMajorPlayersTeam(gamef);
                if (team.getTeamSize() > mayo.getTeamSize()) {
                    p.sendMessage(plugin.getLang().get("messages.teamMajorPlayers"));
                    return;
                }
                gamef.addPlayerTeam(p, team);
                p.sendMessage(plugin.getLang().get("messages.joinTeam").replaceAll("<team>", team.getName()));
            }
            p.closeInventory();
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.lobby.title"))) {
            if (plugin.getSm().isSetupInventory(p)) {
                return;
            }
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (display.equals(plugin.getLang().get(p, "menus.lobby.shopkeepers.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createShopKeeperSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.trails.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createTrailsSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.taunts.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createTauntsSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.wineffects.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createWinEffectSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.killeffects.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createKillEffectSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.windances.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createWinDanceSelectorMenu(p);
            }
            if (display.equals(plugin.getLang().get(p, "menus.lobby.killsound.nameItem"))) {
                plugin.getUim().getPages().put(p, 1);
                plugin.getUim().createKillSoundSelectorMenu(p);
            }
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.shopkeeperselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createShopKeeperSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createShopKeeperSelectorMenu(p);
                return;
            }
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.shopkeeperselector.shopkeeper.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.shopkeeperselector.deselect.nameItem"))) {
                if (sw.getShopKeeper() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setShopKeeper(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectShopKeeper"));
                plugin.getUim().createShopKeeperSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.shopkeeperselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            ShopKeeper k = plugin.getSkm().getShopKeeperByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setShopKeeper(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectShopKeeper").replaceAll("<shopkeeper>", k.getName()));
                plugin.getUim().createShopKeeperSelectorMenu(p);
                return;
            }
            if (!sw.getShopkeepers().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setShopKeeper(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectShopKeeper").replaceAll("<shopkeeper>", k.getName()));
            }
            plugin.getUim().createShopKeeperSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.trailsselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createTrailsSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createTrailsSelectorMenu(p);
                return;
            }
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.trailsselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.trailsselector.deselect.nameItem"))) {
                if (sw.getTrail() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setTrail(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectTrail"));
                plugin.getUim().createTrailsSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.trailsselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            Trail k = plugin.getTlm().getTrailByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setTrail(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectTrail").replaceAll("<trail>", k.getName()));
                plugin.getUim().createTrailsSelectorMenu(p);
                return;
            }
            if (!sw.getTrails().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setTrail(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectTrail").replaceAll("<trail>", k.getName()));
            }
            plugin.getUim().createTrailsSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.tauntsselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createTauntsSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createTauntsSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.tauntsselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.tauntsselector.deselect.nameItem"))) {
                if (sw.getTaunt() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setTaunt(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectTaunt"));
                plugin.getUim().createTauntsSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.tauntsselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            Taunt k = plugin.getTm().getTauntByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setTaunt(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectTaunt").replaceAll("<taunt>", k.getName()));
                plugin.getUim().createTauntsSelectorMenu(p);
                return;
            }
            if (!sw.getTaunts().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setTaunt(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectTaunt").replaceAll("<taunt>", k.getName()));
            }
            plugin.getUim().createTauntsSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.killsoundsselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createKillSoundSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createKillSoundSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killsoundsselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killsoundsselector.deselect.nameItem"))) {
                if (sw.getKillSound() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setKillSound(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselect"));
                plugin.getUim().createKillSoundSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killsoundsselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            KillSound k = plugin.getKsm().getKillSoundByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setKillSound(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectKillSound").replaceAll("<killsound>", k.getName()));
                plugin.getUim().createKillSoundSelectorMenu(p);
                return;
            }
            if (!sw.getKillsounds().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setKillSound(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectKillSound").replaceAll("<killsound>", k.getName()));
            }
            plugin.getUim().createKillSoundSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.wineffectsselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createWinEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createWinEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.wineffectsselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.wineffectsselector.deselect.nameItem"))) {
                if (sw.getWinEffect() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setWinEffect(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectWinEffect"));
                plugin.getUim().createWinEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.wineffectsselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            UltraWinEffect k = plugin.getWem().getWinEffectByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setWinEffect(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectWinEffect").replaceAll("<wineffect>", k.getName()));
                plugin.getUim().createWinEffectSelectorMenu(p);
                return;
            }
            if (!sw.getWineffects().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setWinEffect(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectWinEffect").replaceAll("<wineffect>", k.getName()));
            }
            plugin.getUim().createWinEffectSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.killeffectsselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createKillEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createKillEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killeffectsselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killeffectsselector.deselect.nameItem"))) {
                if (sw.getKillEffect() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setKillEffect(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectKillEffect"));
                plugin.getUim().createKillEffectSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.killeffectsselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            UltraKillEffect k = plugin.getKem().getKillEffectByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setKillEffect(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectKillEffect").replaceAll("<killeffect>", k.getName()));
                plugin.getUim().createKillEffectSelectorMenu(p);
                return;
            }
            if (!sw.getKilleffects().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setKillEffect(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectKillEffect").replaceAll("<killeffect>", k.getName()));
            }
            plugin.getUim().createKillEffectSelectorMenu(p);
        }
        if (e.getView().getTitle().equals(plugin.getLang().get(p, "menus.windancesselector.title"))) {
            e.setCancelled(true);
            if (e.getCurrentItem() == null || e.getCurrentItem().getType().equals(Material.AIR)) {
                return;
            }
            if (!item.hasItemMeta()) {
                return;
            }
            if (!item.getItemMeta().hasDisplayName()) {
                return;
            }
            ItemMeta im = item.getItemMeta();
            String display = im.getDisplayName();
            CTWPlayer sw = plugin.getDb().getCTWPlayer(p);
            if (display.equals(plugin.getLang().get(p, "menus.next.nameItem"))) {
                plugin.getUim().addPage(p);
                plugin.getUim().createWinDanceSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.last.nameItem"))) {
                plugin.getUim().removePage(p);
                plugin.getUim().createWinDanceSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.windancesselector.kit.nameItem"))) {
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.windancesselector.deselect.nameItem"))) {
                if (sw.getWinDance() == 999999) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noSelect"));
                    return;
                }
                sw.setWinDance(999999);
                p.sendMessage(plugin.getLang().get(p, "messages.deselectWinDance"));
                plugin.getUim().createWinDanceSelectorMenu(p);
                return;
            }
            if (display.equals(plugin.getLang().get(p, "menus.windancesselector.close.nameItem"))) {
                if (e.getClick().equals(ClickType.RIGHT)) {
                    p.sendMessage(plugin.getLang().get(p, "messages.closeWithClick"));
                    return;
                }
                p.closeInventory();
                return;
            }
            UltraWinDance k = plugin.getWdm().getWinDanceByItem(p, item);
            if (k == null) {
                return;
            }
            if (p.hasPermission(k.getAutoGivePermission())) {
                sw.setWinDance(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectWinDance").replaceAll("<windance>", k.getName()));
                plugin.getUim().createWinDanceSelectorMenu(p);
                return;
            }
            if (!sw.getWindances().contains(k.getId())) {
                if (k.needPermToBuy() && !p.hasPermission(k.getPermission())) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermit"));
                } else {
                    plugin.getShm().buy(p, k, k.getName());
                }
            } else {
                sw.setWinDance(k.getId());
                p.sendMessage(plugin.getLang().get(p, "messages.selectWinDance").replaceAll("<windance>", k.getName()));
            }
            plugin.getUim().createWinDanceSelectorMenu(p);
        }
    }


    private void openRankedSeason(Player p) {
        RankedManager rm = plugin.getRankedManager();
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 27, "Ranked Season");
        String current = rm != null ? rm.getSeason() : "S1";
        for (int i = 1; i <= 10; i++) {
            String s = "S" + i;
            org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(org.bukkit.Material.PAPER);
            org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
            meta.setDisplayName((s.equalsIgnoreCase(current) ? ChatColor.GREEN : ChatColor.YELLOW) + s);
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add(s.equalsIgnoreCase(current) ? ChatColor.GREEN + "Temporada actual" : ChatColor.GRAY + "Click para seleccionar");
            meta.setLore(lore);
            it.setItemMeta(meta);
            inv.addItem(it);
        }
        p.openInventory(inv);
    }

    private void openRankedHistory(Player p) {
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 54, "Ranked History");
        java.util.List<String> matches = plugin.getDb().getRecentMatches(45);
        for (String row : matches) {
            String[] parts = row.split("\\|", -1);
            if (parts.length < 9) continue;
            String id = parts[0], map = parts[1], t1 = parts[2], t2 = parts[3], winner = parts[4], season = parts[5], reverted = parts[6], date = parts[7], mode = parts[8];
            boolean rev = "true".equalsIgnoreCase(reverted);
            org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(rev ? org.bukkit.Material.REDSTONE_BLOCK : org.bukkit.Material.EMERALD_BLOCK);
            org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
            meta.setDisplayName((rev ? ChatColor.RED : ChatColor.GREEN) + "Match #" + id + (rev ? " (Revertida)" : ""));
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add(ChatColor.GRAY + "ID: " + id);
            lore.add(ChatColor.YELLOW + "Mapa: " + ChatColor.WHITE + map);
            lore.add(ChatColor.YELLOW + "Equipos: " + ChatColor.WHITE + t1 + " vs " + t2);
            lore.add(ChatColor.YELLOW + "Ganador: " + ChatColor.WHITE + winner);
            lore.add(ChatColor.YELLOW + "Season: " + ChatColor.WHITE + season);
            lore.add(ChatColor.YELLOW + "Modo: " + ChatColor.WHITE + mode);
            lore.add(ChatColor.YELLOW + "Fecha: " + ChatColor.WHITE + date);
            lore.add(rev ? ChatColor.GREEN + "Click para DESHACER revert" : ChatColor.RED + "Click para REVERTIR");
            meta.setLore(lore);
            it.setItemMeta(meta);
            inv.addItem(it);
        }
        p.openInventory(inv);
    }

    private void openRankedSettings(Player p) {
        RankedManager rm = plugin.getRankedManager();
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 27, "Ranked Settings");
        int ts = rm != null ? rm.getTeamSize() : 5;
        inv.setItem(10, settingsItem(org.bukkit.Material.ARROW, "&aTeamSize +1", "&7Actual: &e" + ts));
        inv.setItem(11, settingsItem(org.bukkit.Material.ARROW, "&cTeamSize -1", "&7Actual: &e" + ts));
        inv.setItem(13, settingsItem(org.bukkit.Material.BEACON, "&eSet Ranked Lobby", "&7Setea pickLobby.spawn en tu ubicacion"));
        inv.setItem(14, settingsItem(org.bukkit.Material.CHEST, "&eAdd Pick Box", "&7Agrega box en tu ubicacion"));
        inv.setItem(15, settingsItem(org.bukkit.Material.TNT, "&cClear Pick Boxes", "&7Elimina todas las boxes"));
        inv.setItem(16, settingsItem(org.bukkit.Material.ARMOR_STAND, "&eSet Top ELO", "&7Setea top ELO armorstand en tu ubicacion"));
        p.openInventory(inv);
    }

    private org.bukkit.inventory.ItemStack settingsItem(org.bukkit.Material mat, String name, String lore1) {
        org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(mat);
        org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(ChatColor.translateAlternateColorCodes('&', lore1));
        meta.setLore(lore);
        it.setItemMeta(meta);
        return it;
    }

    private void openRankedArenas(Player p) {
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 54, "Ranked Arenas");
        io.github.Leonardo0013YT.UltraCTW.config.Settings arenas = new io.github.Leonardo0013YT.UltraCTW.config.Settings(plugin, "arenas", true, true);
        for (io.github.Leonardo0013YT.UltraCTW.interfaces.Game g : plugin.getGm().getGames().values()) {
            String name = g.getName();
            boolean ranked = arenas.getConfig().getBoolean("arenas." + name + ".ranked-mode");
            org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(ranked ? org.bukkit.Material.EMERALD : org.bukkit.Material.COAL);
            org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
            meta.setDisplayName(ChatColor.YELLOW + name);
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add(ranked ? ChatColor.GREEN + "ranked-mode: true" : ChatColor.RED + "ranked-mode: false");
            lore.add(ChatColor.GRAY + "Click para alternar");
            meta.setLore(lore);
            it.setItemMeta(meta);
            inv.addItem(it);
        }
        p.openInventory(inv);
    }

    private static final class RankedBoxesMenu implements org.bukkit.inventory.InventoryHolder {
        private static final int DEFAULT_BOX = 4;
        private static final int[] BOX_SLOTS = {
                11, 12, 13, 14, 15,
                20, 21, 22, 23, 24,
                29, 30, 31, 32, 33,
                38, 39, 40, 41, 42
        };
        private static final int PREVIOUS = 45;
        private static final int BACK = 47;
        private static final int CLOSE = 49;
        private static final int PASS = 51;
        private static final int NEXT = 53;

        private final int page;
        private final java.util.List<String> ids;
        private final org.bukkit.inventory.Inventory inventory;
        private final boolean hasNext;

        private RankedBoxesMenu(int page, java.util.List<String> ids, boolean hasNext) {
            this.page = page;
            this.ids = ids;
            this.hasNext = hasNext;
            inventory = org.bukkit.Bukkit.createInventory(this, 54, "Ranked Boxes");
        }

        @Override
        public org.bukkit.inventory.Inventory getInventory() {
            return inventory;
        }
    }

    @EventHandler
    public void onRankedMenuDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        org.bukkit.inventory.InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof RankedBoxesMenu || holder instanceof RankedPassMenu) {
            event.setCancelled(true);
        }
    }

    private void clickRankedBoxes(InventoryClickEvent event, RankedBoxesMenu menu) {
        int slot = event.getRawSlot();
        if (!(event.getWhoClicked() instanceof Player) || slot < 0 || slot >= 54) return;
        if (event.getClick() != org.bukkit.event.inventory.ClickType.LEFT) return;
        Player player = (Player) event.getWhoClicked();
        // Bukkit requires inventory changes to run after the click transaction.
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.getOpenInventory().getTopInventory().getHolder() != menu) return;
            if (slot == RankedBoxesMenu.DEFAULT_BOX && menu.page == 0) {
                plugin.getRankedManager().selectDefaultBox(player);
                openRankedBoxes(plugin, player, 0);
                return;
            }
            if (slot == RankedBoxesMenu.CLOSE) {
                player.closeInventory();
                return;
            }
            if (slot == RankedBoxesMenu.BACK) {
                new io.github.Leonardo0013YT.UltraCTW.cmds.JoinCMD(plugin).openJoinMenu(player);
                return;
            }
            if (slot == RankedBoxesMenu.PASS) {
                plugin.getRankedManager().getProgress().openPass(player);
                return;
            }
            if (slot == RankedBoxesMenu.PREVIOUS && menu.page > 0) {
                openRankedBoxes(plugin, player, menu.page - 1);
                return;
            }
            if (slot == RankedBoxesMenu.NEXT && menu.hasNext) {
                openRankedBoxes(plugin, player, menu.page + 1);
                return;
            }
            for (int index = 0; index < menu.ids.size(); index++) {
                if (slot != RankedBoxesMenu.BOX_SLOTS[index]) continue;
                String id = menu.ids.get(index);
                RankedManager ranked = plugin.getRankedManager();
                org.bukkit.configuration.ConfigurationSection box = ranked.getBoxDefinition(id);
                if (box != null && (ranked.canUseBox(player, box, ranked.getProgress().ownedBoxes(player))
                        || (ranked.canBuyBox(box) && ranked.getProgress().buy(player, id)))) {
                    ranked.selectBox(player, id);
                } else if (box != null && !ranked.canBuyBox(box)) {
                    player.sendMessage(ChatColor.RED + (box.getBoolean("pass-only")
                            ? "Desbloquea esta caja en /ranked pass." : "Primero debes desbloquear esta caja."));
                }
                openRankedBoxes(plugin, player, menu.page);
                return;
            }
        });
    }

    public static void openRankedBoxes(UltraCTW plugin, Player player) {
        openRankedBoxes(plugin, player, 0);
    }

    private static void openRankedBoxes(UltraCTW plugin, Player player, int page) {
        RankedManager ranked = plugin.getRankedManager();
        org.bukkit.configuration.file.FileConfiguration config = ranked.getRankedBoxesConfig();
        org.bukkit.configuration.ConfigurationSection definitions = config.getConfigurationSection("definitions");
        java.util.List<String> ids = new java.util.ArrayList<>();
        if (definitions != null) {
            for (String id : definitions.getKeys(false)) {
                if (definitions.isConfigurationSection(id)) ids.add(id);
            }
        }
        int pageSize = RankedBoxesMenu.BOX_SLOTS.length;
        int lastPage = Math.max(0, (ids.size() - 1) / pageSize);
        int currentPage = Math.min(page, lastPage);
        int from = currentPage * pageSize;
        int to = Math.min(from + pageSize, ids.size());
        RankedBoxesMenu menu = new RankedBoxesMenu(currentPage, ids.subList(from, to), to < ids.size());
        ItemStack border = rankedBoxItem(Material.STAINED_GLASS_PANE, " ", "");
        border.setDurability((short) 13);
        for (int slot = 0; slot < menu.inventory.getSize(); slot++) {
            if (slot < 9 || slot >= 45 || slot % 9 <= 1 || slot % 9 >= 7) {
                menu.inventory.setItem(slot, border);
            }
        }
        java.util.List<String> owned = ranked.getProgress().ownedBoxes(player);
        String selected = config.getString("players." + player.getUniqueId());
        Material shopIcon = rankedBoxMaterial(config.getString("menu-icons.purchasable"), Material.GOLD_INGOT);
        Material passIcon = rankedBoxMaterial(config.getString("menu-icons.pass-only"), Material.ENDER_CHEST);
        Material lockedIcon = rankedBoxMaterial(config.getString("menu-icons.locked"), Material.BARRIER);
        if (currentPage == 0) {
            boolean usingDefault = selected == null || selected.isEmpty();
            Material defaultIcon = rankedBoxMaterial(config.getString("menu-icons.default"), Material.CHEST);
            menu.inventory.setItem(RankedBoxesMenu.DEFAULT_BOX, rankedBoxItem(defaultIcon,
                    ChatColor.GREEN + "Caja predeterminada",
                    usingDefault ? "Seleccionada" : "Clic izquierdo para seleccionar"));
        }
        for (int slot = 0; slot < menu.ids.size(); slot++) {
            String id = menu.ids.get(slot);
            org.bukkit.configuration.ConfigurationSection box = definitions.getConfigurationSection(id);
            boolean accessible = ranked.canUseBox(player, box, owned);
            Material material = rankedBoxMaterial(box.getString("item"), Material.CHEST);
            String name = ChatColor.translateAlternateColorCodes('&', box.getString("name", id));
            String action = accessible ? "Clic izquierdo para seleccionar" : "Caja bloqueada";
            if (!accessible && ranked.canBuyBox(box)) {
                material = shopIcon;
                action = "Clic izquierdo para comprar y equipar por " + box.getLong("price") + " coins ranked";
            } else if (!accessible && box.getBoolean("pass-only")) {
                material = passIcon;
                action = "Desbloquea esta caja en /ranked pass";
            } else if (!accessible) {
                material = lockedIcon;
            }
            if (accessible && id.equals(selected)) action = "Seleccionada";
            menu.inventory.setItem(RankedBoxesMenu.BOX_SLOTS[slot], rankedBoxItem(material,
                    (accessible ? ChatColor.GREEN : ChatColor.YELLOW) + name, action));
        }
        String pageInfo = "Página " + (currentPage + 1) + "/" + (lastPage + 1);
        menu.inventory.setItem(RankedBoxesMenu.BACK, rankedBoxItem(Material.ARROW, ChatColor.YELLOW + "Volver", ""));
        menu.inventory.setItem(RankedBoxesMenu.CLOSE, rankedBoxItem(Material.BARRIER, ChatColor.RED + "Cerrar", pageInfo));
        menu.inventory.setItem(RankedBoxesMenu.PASS, rankedBoxItem(Material.BOOK, ChatColor.AQUA + "Pase ranked", ""));
        if (currentPage > 0) menu.inventory.setItem(RankedBoxesMenu.PREVIOUS, rankedBoxItem(Material.ARROW, "Anterior", ""));
        if (menu.hasNext) menu.inventory.setItem(RankedBoxesMenu.NEXT, rankedBoxItem(Material.ARROW, "Siguiente", ""));
        player.openInventory(menu.inventory);
    }

    private static Material rankedBoxMaterial(String name, Material fallback) {
        Material material = name == null ? null : Material.matchMaterial(name);
        return material == null || material == Material.AIR ? fallback : material;
    }

    private static ItemStack rankedBoxItem(Material material, String name, String lore) {
        ItemStack item = new ItemStack(material);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (!lore.isEmpty()) meta.setLore(java.util.Collections.singletonList(ChatColor.GRAY + lore));
        item.setItemMeta(meta);
        return item;
    }
}
