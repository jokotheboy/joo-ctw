package io.github.Leonardo0013YT.UltraCTW.utils;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.game.GameFlag;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.team.FlagTeam;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.xseries.XMaterial;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.text.DecimalFormat;
import java.util.*;

public class Utils {

    private static DecimalFormat df = new DecimalFormat("##.#");
    private static UltraCTW plugin = UltraCTW.get();
    private static ItemStack[] gifs = {NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNmNlZjlhYTE0ZTg4NDc3M2VhYzEzNGE0ZWU4OTcyMDYzZjQ2NmRlNjc4MzYzY2Y3YjFhMjFhODViNyJ9fX0="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWI2NzMwZGU3ZTViOTQxZWZjNmU4Y2JhZjU3NTVmOTQyMWEyMGRlODcxNzU5NjgyY2Q4ODhjYzRhODEyODIifX19"),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZDA4Y2U3ZGViYTU2YjcyNmE4MzJiNjExMTVjYTE2MzM2MTM1OWMzMDQzNGY3ZDVlM2MzZmFhNmZlNDA1MiJ9fX0="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTBjNzVhMDViMzQ0ZWEwNDM4NjM5NzRjMTgwYmE4MTdhZWE2ODY3OGNiZWE1ZTRiYTM5NWY3NGQ0ODAzZDFkIn19fQ=="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzU0MTlmY2U1MDZhNDk1MzQzYTFkMzY4YTcxZDIyNDEzZjA4YzZkNjdjYjk1MWQ2NTZjZDAzZjgwYjRkM2QzIn19fQ=="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWUzYThmZDA4NTI5Nzc0NDRkOWZkNzc5N2NhYzA3YjhkMzk0OGFkZGM0M2YwYmI1Y2UyNWFlNzJkOTVkYyJ9fX0="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYTNlNThlYTdmMzExM2NhZWNkMmIzYTZmMjdhZjUzYjljYzljZmVkN2IwNDNiYTMzNGI1MTY4ZjEzOTFkOSJ9fX0="),
            NBTEditor.getHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjU2MTJkYzdiODZkNzFhZmMxMTk3MzAxYzE1ZmQ5NzllOWYzOWU3YjFmNDFkOGYxZWJkZjgxMTU1NzZlMmUifX19")};

    public static String format(double value) {
        return df.format(value);
    }

    public static String getProgressBar(int current, int max) {
        float percent = (float) current / max;
        double por = percent * 100;
        return new DecimalFormat("####.#").format(por);
    }

    public static boolean isScrimEnabled(){
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        return scrimConfig.getBoolean("enabled");
    }

    public static boolean isRankedEnabled(){
        File rankedFile = new File(plugin.getDataFolder(), "ranked.yml");
        FileConfiguration rankedConfig = YamlConfiguration.loadConfiguration(rankedFile);
        return rankedConfig.getBoolean("enabled");
    }

    public static boolean isSaveStats(){
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        return scrimConfig.getBoolean("saveStats");
    }

    public static boolean isTournamentEnable(){
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        return scrimConfig.getBoolean("tourney-enabled");
    }

    public static boolean isDraftEnable(){
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        return scrimConfig.getBoolean("draft-enabled");
    }

    public static String getMode(){
        String mode="NORMAL";
        if(isScrimEnabled()){
                mode = "FRIENDLY-SCRIM";
                if(isSaveStats()){
                    mode = "SCRIM";
                }
            }

        if(isDraftEnable()){
            mode = "DRAFT";
        }

        if(isTournamentEnable()){
                mode = "TOURNAMENT";
        }
        if(isRankedEnabled()){
            mode = "RANKED";
        }
        return mode;
    }

    public static int getScrimTime(){
    //Tiempo default de Scrim (300 segundos - 5 minutos)
        int setScrimTime = 300;
        if(Utils.getMode().equalsIgnoreCase("TOURNAMENT")){
            setScrimTime = 1;
        }

        return setScrimTime;
    }
;    public static String getProgressBar(int current, int max, int totalBars) {
        UltraCTW plugin = UltraCTW.get();
        float percent = (float) current / max;
        int progressBars = (int) (totalBars * percent);
        int leftOver = (totalBars - progressBars);
        StringBuilder sb = new StringBuilder();
        StringBuilder in = new StringBuilder();
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < progressBars; i++) {
            in.append(plugin.getLang().get(null, "progressBar.symbol"));
        }
        for (int i = 0; i < leftOver; i++) {
            out.append(plugin.getLang().get(null, "progressBar.symbol"));
        }
        sb.append(plugin.getLang().get(null, "progressBar.in"));
        sb.append(in.toString());
        sb.append(plugin.getLang().get(null, "progressBar.out"));
        sb.append(out.toString());
        double por = percent * 100;
        String p = new DecimalFormat("####.#").format(por);
        return plugin.getLang().get(null, "progressBar.finish").replaceAll("<progress>", sb.toString()).replaceAll("<percent>", p);
    }

    public static String convertTime(int timeInSeconds) {
        int hours = timeInSeconds / 3600;
        int secondsLeft = timeInSeconds - hours * 3600;
        int minutes = secondsLeft / 60;
        int seconds = secondsLeft - minutes * 60;
        String formattedTime = "";
        if (hours > 0) {
            if (hours < 10)
                formattedTime += "0";
            formattedTime += hours + ":";
        }
        if (minutes < 10)
            formattedTime += "0";
        formattedTime += minutes + ":";
        if (seconds < 10)
            formattedTime += "0";
        formattedTime += seconds;
        return formattedTime;
    }


    public static String getWoolsString(Team team) {
        if (team == null) return "";
        StringBuilder wools = new StringBuilder();
        for (ChatColor c : team.getColors()) {
            boolean inInProgress = team.isInProgress(c);
            boolean isCaptured = team.isCaptured(c);
            if (isCaptured) {
                wools.append(c).append(plugin.getLang().get("scoreboards.wools.captured")).append(ChatColor.YELLOW+"(Captured)").append("\n");
            } else if (inInProgress) {
               //ESTE //wools.append(c).append(plugin.getLang().get("scoreboards.wools.inProcess")).append(ChatColor.YELLOW+"(Robada) - ").append(ChatColor.WHITE+checkNearbyPlayer(team, c)).append(ChatColor.WHITE+" ⚠\n");
                //wools.append(c).append(plugin.getLang().get("scoreboards.wools.inProcess").replace("%distance%", ChatColor.WHITE+"("+checkNearbyPlayer(team, c)+") - ")).append("\n");
                wools.append(c)
                        .append(plugin.getLang().get("scoreboards.wools.inProcess"))
                        .append(ChatColor.WHITE + checkNearbyPlayer(team, c)) // Ahora devuelve "Jugador 5m"
                        .append(ChatColor.WHITE + " ⚠\n");

            } else {
                wools.append(c).append(plugin.getLang().get("scoreboards.wools.noCaptured")).append(ChatColor.GRAY+"(Safe)").append("\n");
            }
        }
        return wools.toString();
    }
    
    public static String checkNearbyPlayer(Team team, ChatColor color) {
        int minDistance = Integer.MAX_VALUE;
        String closestPlayer = "N/A";

        for (Player member : team.getMembers()) {
            for (ItemStack item : member.getInventory().getContents()) {
                if (item == null || item.getType().equals(Material.AIR)) continue;
                if (!item.getType().equals(Material.WOOL)) continue;

                String varColor = NBTEditor.getString(item, "TEAM", "WOOL", "CAPTURE");
                if (varColor == null) continue;

                ChatColor c = ChatColor.valueOf(varColor);
                if (c.equals(color)) {
                    Location varLoc = team.getWoolsLoc().get(c);
                    int distance = calculateDistance(member.getLocation(), varLoc);

                    if (distance < minDistance) {
                        minDistance = distance;
                        closestPlayer = member.getName();
                    }
                }
            }
        }

        return minDistance == Integer.MAX_VALUE ? "0m" : ChatColor.YELLOW+"(" +closestPlayer +")" +ChatColor.WHITE+ " " + minDistance + "m";
    }

//hasta aca
    public static int calculateDistance(Location loc1, Location loc2) {
        double distanciaX = loc2.getX() - loc1.getX();
        double distanciaY = loc2.getY() - loc1.getY();
        double distanciaZ = loc2.getZ() - loc1.getZ();

        double distancia = Math.sqrt(distanciaX * distanciaX + distanciaY * distanciaY + distanciaZ * distanciaZ);
        return (int) distancia;
    }
    //End Nearby player

    public static String getFlagIcon(ChatColor color) {
        return color + plugin.getLang().get("scoreboards.wools.captured");
    }

    public static void setCleanPlayer(Player p) {
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        for (PotionEffect e : p.getActivePotionEffects()) {
            p.removePotionEffect(e.getType());
        }
        p.setFlying(false);
        p.setAllowFlight(false);
        p.setLevel(0);
        p.setExp(0);
        p.setNoDamageTicks(0);
        p.setFireTicks(0);
        p.setWalkSpeed(0.2f);
        p.setFlySpeed(0.1f);
        p.setFoodLevel(20);
        p.setMaxHealth(20.0D);
        p.setHealth(20.0D);
        p.setGameMode(GameMode.SURVIVAL);
    }

    public static void updateSB() {
        if (plugin.getCm().getMainLobby() == null) return;
        plugin.getCm().getMainLobby().getWorld().getPlayers().forEach(p -> plugin.getSb().update(p));
    }

    public static void updateSB(GameFlag game) {
        game.getCached().forEach(p -> plugin.getSb().update(p));
    }

    public static void updateSB(Game game) {
        game.getCached().forEach(p -> plugin.getSb().update(p));
    }

    public static void updateSB(Player p) {
        plugin.getSb().update(p);
    }

    public static String parseBoolean(boolean bool) {
        return (bool) ? plugin.getLang().get(null, "activated") : plugin.getLang().get(null, "deactivated");
    }

    public static boolean existsFile(String schematic) {
        File file = new File(Bukkit.getWorldContainer() + "/plugins/WorldEdit/schematics", schematic);
        return file.exists();
    }

    public static String getFormatedLocation(Location loc) {
        if (loc == null) {
            return "§cNot set!";
        }
        return loc.getWorld().getName() + ", " + df.format(loc.getX()) + ", " + df.format(loc.getY()) + ", " + df.format(loc.getZ());
    }

    public static Location getStringLocation(String location) {
        if (location == null) return null;
        String[] l = location.split(";");
        if (l.length < 6) return null;
        World world = Bukkit.getWorld(l[0]);
        double x = Double.parseDouble(l[1]);
        double y = Double.parseDouble(l[2]);
        double z = Double.parseDouble(l[3]);
        float yaw = Float.parseFloat(l[4]);
        float pitch = Float.parseFloat(l[5]);
        return new Location(world, x, y, z, yaw, pitch);
    }

    public static Team getMinorPlayersTeam(Game game) {
        Team t = null;
        int menor = 100000;
        for (Team tt : game.getTeams().values()) {
            if (tt.getTeamSize() <= menor) {
                t = tt;
                menor = tt.getTeamSize();
            }
        }
        return t;
    }

    public static FlagTeam getMinorPlayersTeam(GameFlag game) {
        FlagTeam t = null;
        int menor = 100000;
        for (FlagTeam tt : game.getTeams().values()) {
            if (tt.getTeamSize() <= menor) {
                t = tt;
                menor = tt.getTeamSize();
            }
        }
        return t;
    }

    public static Team getMajorPlayersTeam(Game game) {
        Team t = null;
        int mayor = 0;
        for (Team tt : game.getTeams().values()) {
            if (tt.getTeamSize() >= mayor) {
                t = tt;
                mayor = tt.getTeamSize();
            }
        }
        return t;
    }

    public static FlagTeam getMajorPlayersTeam(GameFlag game) {
        FlagTeam t = null;
        int mayor = 0;
        for (FlagTeam tt : game.getTeams().values()) {
            if (tt.getTeamSize() >= mayor) {
                t = tt;
                mayor = tt.getTeamSize();
            }
        }
        return t;
    }

    public static String getLocationString(Location loc) {
        return loc.getWorld().getName() + ";" + loc.getX() + ";" + loc.getY() + ";" + loc.getZ() + ";" + loc.getYaw() + ";" + loc.getPitch();
    }

    public static Color getColorByChatColor(ChatColor color) {
        if (color.equals(ChatColor.AQUA)) {
            return Color.AQUA;
        }
        if (color.equals(ChatColor.DARK_BLUE)) {
            return Color.NAVY;
        }
        if (color.equals(ChatColor.BLACK)) {
            return Color.BLACK;
        }
        if (color.equals(ChatColor.BLUE)) {
            return Color.BLUE;
        }
        if (color.equals(ChatColor.DARK_AQUA)) {
            return Color.TEAL;
        }
        if (color.equals(ChatColor.RED) || color.equals(ChatColor.DARK_RED)) {
            return Color.RED;
        }
        if (color.equals(ChatColor.DARK_GRAY) || color.equals(ChatColor.GRAY)) {
            return Color.GRAY;
        }
        if (color.equals(ChatColor.DARK_GREEN)) {
            return Color.GREEN;
        }
        if (color.equals(ChatColor.GREEN)) {
            return Color.LIME;
        }
        if (color.equals(ChatColor.LIGHT_PURPLE)) {
            return Color.FUCHSIA;
        }
        if (color.equals(ChatColor.DARK_PURPLE)) {
            return Color.PURPLE;
        }
        if (color.equals(ChatColor.WHITE)) {
            return Color.WHITE;
        }
        if (color.equals(ChatColor.YELLOW)) {
            return Color.YELLOW;
        }
        return null;
    }

    public static DyeColor getDyeColorByChatColor(ChatColor color) {
        if (color.equals(ChatColor.AQUA)) {
            return DyeColor.LIGHT_BLUE;
        }
        if (color.equals(ChatColor.DARK_BLUE)) {
            return DyeColor.BLUE;
        }
        if (color.equals(ChatColor.BLACK)) {
            return DyeColor.BLACK;
        }
        if (color.equals(ChatColor.BLUE)) {
            return DyeColor.BLUE;
        }
        if (color.equals(ChatColor.DARK_AQUA)) {
            return DyeColor.CYAN;
        }
        if (color.equals(ChatColor.RED) || color.equals(ChatColor.DARK_RED)) {
            return DyeColor.RED;
        }
        if (color.equals(ChatColor.DARK_GRAY) || color.equals(ChatColor.GRAY)) {
            return DyeColor.GRAY;
        }
        if (color.equals(ChatColor.DARK_GREEN)) {
            return DyeColor.GREEN;
        }
        if (color.equals(ChatColor.GREEN)) {
            return DyeColor.LIME;
        }
        if (color.equals(ChatColor.LIGHT_PURPLE)) {
            return DyeColor.PINK;
        }
        if (color.equals(ChatColor.DARK_PURPLE)) {
            return DyeColor.PURPLE;
        }
        if (color.equals(ChatColor.WHITE)) {
            return DyeColor.WHITE;
        }
        if (color.equals(ChatColor.YELLOW)) {
            return DyeColor.YELLOW;
        }
        return null;
    }

    public static XMaterial getXMaterialByColor(ChatColor color) {
        if (color.equals(ChatColor.AQUA)) {
            return XMaterial.LIGHT_BLUE_WOOL;
        }
        if (color.equals(ChatColor.BLACK)) {
            return XMaterial.BLACK_WOOL;
        }
        if (color.equals(ChatColor.BLUE)) {
            return XMaterial.BLUE_WOOL;
        }
        if (color.equals(ChatColor.DARK_AQUA)) {
            return XMaterial.CYAN_WOOL;
        }
        if (color.equals(ChatColor.RED)) {
            return XMaterial.RED_WOOL;
        }
        if (color.equals(ChatColor.GOLD)) {
            return XMaterial.ORANGE_WOOL;
        }
        if (color.equals(ChatColor.DARK_GRAY)) {
            return XMaterial.GRAY_WOOL;
        }
        if (color.equals(ChatColor.GRAY)) {
            return XMaterial.LIGHT_GRAY_WOOL;
        }
        if (color.equals(ChatColor.DARK_GREEN)) {
            return XMaterial.GREEN_WOOL;
        }
        if (color.equals(ChatColor.GREEN)) {
            return XMaterial.LIME_WOOL;
        }
        if (color.equals(ChatColor.LIGHT_PURPLE)) {
            return XMaterial.PINK_WOOL;
        }
        if (color.equals(ChatColor.DARK_PURPLE)) {
            return XMaterial.PURPLE_WOOL;
        }
        if (color.equals(ChatColor.WHITE)) {
            return XMaterial.WHITE_WOOL;
        }
        if (color.equals(ChatColor.YELLOW)) {
            return XMaterial.YELLOW_WOOL;
        }
        return XMaterial.AIR;
    }

    public static ChatColor getColorByXMaterial(XMaterial material) {
        if (material.equals(XMaterial.LIGHT_BLUE_WOOL)) {
            return ChatColor.AQUA;
        }
        if (material.equals(XMaterial.BLACK_WOOL)) {
            return ChatColor.BLACK;
        }
        if (material.equals(XMaterial.BLUE_WOOL)) {
            return ChatColor.BLUE;
        }
        if (material.equals(XMaterial.CYAN_WOOL)) {
            return ChatColor.DARK_AQUA;
        }
        if (material.equals(XMaterial.RED_WOOL)) {
            return ChatColor.RED;
        }
        if (material.equals(XMaterial.ORANGE_WOOL)) {
            return ChatColor.GOLD;
        }
        if (material.equals(XMaterial.GRAY_WOOL)) {
            return ChatColor.DARK_GRAY;
        }
        if (material.equals(XMaterial.LIGHT_GRAY_WOOL)) {
            return ChatColor.GRAY;
        }
        if (material.equals(XMaterial.GREEN_WOOL)) {
            return ChatColor.DARK_GREEN;
        }
        if (material.equals(XMaterial.LIME_WOOL)) {
            return ChatColor.GREEN;
        }
        if (material.equals(XMaterial.PINK_WOOL)) {
            return ChatColor.LIGHT_PURPLE;
        }
        if (material.equals(XMaterial.PURPLE_WOOL)) {
            return ChatColor.DARK_PURPLE;
        }
        if (material.equals(XMaterial.WHITE_WOOL)) {
            return ChatColor.WHITE;
        }
        if (material.equals(XMaterial.YELLOW_WOOL)) {
            return ChatColor.YELLOW;
        }
        return ChatColor.WHITE;
    }



    public static ItemStack[] getGifs() {
        return gifs;
    }
}