package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.RankedManager;
import io.github.Leonardo0013YT.UltraCTW.listeners.MenuListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RankedCMD implements CommandExecutor {

    private static final String MULTIPLIER_USAGE = "/ranked multiplier <jugador conectado> <x2> [30m|30d|2mo]";
    private static final Pattern MULTIPLIER_DURATION = Pattern.compile("([1-9][0-9]*)(m|min|d|mo|mes|meses)");
    private final UltraCTW plugin;

    public RankedCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        RankedManager rm = plugin.getRankedManager();
        if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
            rm.showPlayerList(sender);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("multiplier")) {
            setMultiplier(sender, rm, args);
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        Player p = (Player) sender;
        if (args.length == 0) {
            sendHelp(p);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "join":
            case "queue":
                rm.joinQueue(p);
                break;
            case "leave":
                rm.leaveQueue(p);
                break;
            case "rejoin":
                rm.handleRejoinCommand(p);
                break;
            case "vote":
                if (args.length < 2) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.usageVote"));
                    return true;
                }
                rm.voteCaptain(p, args[1]);
                break;
            case "pick":
                if (args.length < 2) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.usagePick"));
                    return true;
                }
                rm.handlePick(p, args[1]);
                break;
            case "enable":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                rm.setEnabled(true);
                p.sendMessage(plugin.getLang().get(p, "ranked.enabled"));
                break;
            case "disable":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                rm.setEnabled(false);
                p.sendMessage(plugin.getLang().get(p, "ranked.disabledSet"));
                break;
            case "status":
                p.sendMessage(plugin.getLang().get(p, "ranked.status")
                        .replace("<phase>", rm.getPhase().name())
                        .replace("<current>", String.valueOf(rm.getQueue().size()))
                        .replace("<max>", String.valueOf(rm.getRequiredPlayers())));
                break;
            case "setpicklobby":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                {
                    org.bukkit.configuration.file.FileConfiguration cfg = rm.getConfig();
                    cfg.set("pickLobby.enabled", true);
                    cfg.set("pickLobby.spawn", io.github.Leonardo0013YT.UltraCTW.utils.Utils.getLocationString(p.getLocation()));
                    rm.saveConfig(cfg);
                    p.sendMessage(plugin.getLang().get(p, "ranked.setPickLobby"));
                }
                break;
            case "addbox":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                {
                    org.bukkit.configuration.file.FileConfiguration cfg = rm.getConfig();
                    java.util.List<String> boxes = cfg.getStringList("pickLobby.boxes");
                    boxes.add(io.github.Leonardo0013YT.UltraCTW.utils.Utils.getLocationString(p.getLocation()));
                    cfg.set("pickLobby.boxes", boxes);
                    cfg.set("pickLobby.enabled", true);
                    rm.saveConfig(cfg);
                    p.sendMessage(plugin.getLang().get(p, "ranked.addPickBox").replace("<count>", String.valueOf(boxes.size())));
                }
                break;
            case "clearboxes":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                {
                    org.bukkit.configuration.file.FileConfiguration cfg = rm.getConfig();
                    cfg.set("pickLobby.boxes", new java.util.ArrayList<String>());
                    rm.saveConfig(cfg);
                    p.sendMessage(plugin.getLang().get(p, "ranked.clearPickBoxes"));
                }
                break;
            case "setteamsize":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.usageSetTeamSize"));
                    return true;
                }
                try {
                    int size = Integer.parseInt(args[1]);
                    if (size < 1) {
                        p.sendMessage(plugin.getLang().get(p, "ranked.usageSetTeamSize"));
                        return true;
                    }
                    org.bukkit.configuration.file.FileConfiguration cfg = rm.getConfig();
                    cfg.set("teamSize", size);
                    rm.saveConfig(cfg);
                    p.sendMessage(plugin.getLang().get(p, "ranked.setTeamSize").replace("<size>", String.valueOf(size)));
                } catch (NumberFormatException ex) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.usageSetTeamSize"));
                }
                break;
            case "season":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                if (args.length >= 2) {
                    String season = args[1].toUpperCase();
                    rm.setSeason(season);
                    p.sendMessage(plugin.getLang().get(p, "ranked.seasonSet").replace("<season>", season));
                    return true;
                }
                openSeasonMenu(p, rm);
                break;
            case "settings":
            case "admin":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                openAdminMenu(p);
                break;
            case "menu":
            case "box":
            case "boxes":
                MenuListener.openRankedBoxes(plugin, p);
                break;
            case "coins":
                rm.getProgress().showBalance(p);
                break;
            case "pass":
            case "battlepass":
                rm.getProgress().openPass(p);
                break;
            case "claim":
                try {
                    if (args.length != 2) throw new NumberFormatException();
                    rm.getProgress().claim(p, Integer.parseInt(args[1]));
                } catch (NumberFormatException error) {
                    p.sendMessage(ChatColor.RED + "/ranked claim <nivel>");
                }
                break;
            case "buy":
                if (args.length == 2) {
                    rm.getProgress().buy(p, args[1]);
                } else {
                    p.sendMessage(ChatColor.RED + "/ranked buy <id-de-caja>");
                }
                break;
            case "settopelo":
            case "setelo":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                rm.setTopEloLocation(p.getLocation());
                p.sendMessage(plugin.getLang().get(p, "ranked.setTopElo"));
                break;
            case "revert":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.revertUsage"));
                    return true;
                }
                try {
                    int matchId = Integer.parseInt(args[1]);
                    boolean ok = plugin.getDb().revertRankedMatch(matchId);
                    if (ok) {
                        p.sendMessage(plugin.getLang().get(p, "ranked.revertOk").replace("<id>", String.valueOf(matchId)));
                    } else {
                        p.sendMessage(plugin.getLang().get(p, "ranked.revertFail").replace("<id>", String.valueOf(matchId)));
                    }
                } catch (NumberFormatException ex) {
                    p.sendMessage(plugin.getLang().get(p, "ranked.revertUsage"));
                }
                break;
            case "testmode":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage("§cUso: /ranked testmode <enable|disable>");
                    return true;
                }
                if (args[1].equalsIgnoreCase("enable") || args[1].equalsIgnoreCase("on")) {
                    rm.setTestMode(true);
                    p.sendMessage("§a[Ranked] TestMode activado. Puedes iniciar ranked con 1 jugador para probar cajas.");
                    rm.checkQueueStartPublic();
                } else if (args[1].equalsIgnoreCase("disable") || args[1].equalsIgnoreCase("off")) {
                    rm.setTestMode(false);
                    p.sendMessage("§c[Ranked] TestMode desactivado.");
                } else {
                    p.sendMessage("§cUso: /ranked testmode <enable|disable>");
                }
                break;
            case "stop":
                if (!p.hasPermission("ctw.admin")) {
                    p.sendMessage(plugin.getLang().get(p, "messages.noPermission"));
                    return true;
                }
                rm.forceStop();
                p.sendMessage("§a[Ranked] Ranked detenida, cajas limpiadas y jugadores enviados al lobby. Ya puedes iniciar otra ranked.");
                break;
            default:
                sendHelp(p);
                break;
        }
        return true;
    }

    private void setMultiplier(CommandSender sender, RankedManager ranked, String[] args) {
        if (!sender.hasPermission("ctw.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para cambiar multiplicadores.");
            return;
        }
        if (args.length < 3 || args.length > 4) {
            sender.sendMessage(ChatColor.RED + MULTIPLIER_USAGE);
            return;
        }
        int multiplier;
        long expiresAt;
        try {
            String value = args[2].toLowerCase(Locale.ROOT);
            multiplier = Integer.parseInt(value.startsWith("x") ? value.substring(1) : value);
            if (multiplier < 1 || (multiplier == 1 && args.length == 4)) throw new IllegalArgumentException();
            expiresAt = args.length == 4 ? multiplierExpiry(args[3], ZonedDateTime.now(ZoneOffset.UTC)) : 0;
        } catch (IllegalArgumentException | DateTimeException | ArithmeticException ignored) {
            sender.sendMessage(ChatColor.RED + MULTIPLIER_USAGE);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Ese jugador no est? conectado.");
            return;
        }
        if (ranked.getProgress().setMultiplier(target, multiplier, expiresAt)) {
            String expiry = expiresAt > 0 ? " hasta " + Instant.ofEpochMilli(expiresAt) : "";
            sender.sendMessage(ChatColor.GREEN + target.getName() + " tiene multiplicador ranked x" + multiplier + expiry + ".");
        } else if (!sender.equals(target)) {
            sender.sendMessage(ChatColor.RED + "No se pudo guardar el multiplicador.");
        }
    }

    private static long multiplierExpiry(String duration, ZonedDateTime start) {
        Matcher match = MULTIPLIER_DURATION.matcher(duration.toLowerCase(Locale.ROOT));
        if (!match.matches()) throw new IllegalArgumentException();
        long amount = Long.parseLong(match.group(1));
        switch (match.group(2)) {
            case "m":
            case "min":
                return start.plusMinutes(amount).toInstant().toEpochMilli();
            case "d":
                return start.plusDays(amount).toInstant().toEpochMilli();
            default:
                return start.plusMonths(amount).toInstant().toEpochMilli();
        }
    }

    private void sendHelp(Player p) {
        p.sendMessage(plugin.getLang().get(p, "ranked.help"));
        p.sendMessage(ChatColor.YELLOW + "/ranked coins, /ranked boxes, /ranked pass, /ranked claim <nivel>");
        p.sendMessage(ChatColor.YELLOW + "/ranked list " + ChatColor.GRAY + "· Participantes de ranked");
        if (p.hasPermission("ctw.admin")) {
            p.sendMessage(ChatColor.YELLOW + MULTIPLIER_USAGE);
        }
    }

    private void openAdminMenu(Player p) {
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 27, "Ranked Admin");
        inv.setItem(10, named(org.bukkit.Material.BOOK, "&eHistorial de Partidas", "&7Ver partidas ranked y revertir/deshacer"));
        inv.setItem(12, named(org.bukkit.Material.REDSTONE_COMPARATOR, "&eConfiguracion Ranked", "&7TeamSize, lobby, pick lobby, boxes"));
        inv.setItem(14, named(org.bukkit.Material.MAP, "&eArenas Ranked", "&7Activar/desactivar ranked-mode en arenas"));
        inv.setItem(16, named(org.bukkit.Material.PAPER, "&eTemporada", "&7Cambiar temporada ranked"));
        p.openInventory(inv);
    }

    private org.bukkit.inventory.ItemStack named(org.bukkit.Material mat, String name, String lore1) {
        org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(mat);
        org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(org.bukkit.ChatColor.translateAlternateColorCodes('&', name));
        java.util.List<String> lore = new java.util.ArrayList<>();
        lore.add(org.bukkit.ChatColor.translateAlternateColorCodes('&', lore1));
        meta.setLore(lore);
        it.setItemMeta(meta);
        return it;
    }

    private void openSeasonMenu(Player p, RankedManager rm) {
        org.bukkit.inventory.Inventory inv = org.bukkit.Bukkit.createInventory(null, 27, "Ranked Season");
        String current = rm.getSeason();
        for (int i = 1; i <= 10; i++) {
            String s = "S" + i;
            org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(org.bukkit.Material.PAPER);
            org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
            meta.setDisplayName((s.equalsIgnoreCase(current) ? org.bukkit.ChatColor.GREEN : org.bukkit.ChatColor.YELLOW) + s);
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add(s.equalsIgnoreCase(current) ? org.bukkit.ChatColor.GREEN + "Temporada actual" : org.bukkit.ChatColor.GRAY + "Click para seleccionar");
            meta.setLore(lore);
            it.setItemMeta(meta);
            inv.addItem(it);
        }
        p.openInventory(inv);
    }
}
