package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.*;
import java.util.UUID;

public class RefreshCMD implements CommandExecutor {

    private UltraCTW plugin;

    public RefreshCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be executed by a player.");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /refresh <UUID_OLD> <UUID_NEW>");
            return true;
        }

        Player p = (Player) sender;
        String UUID_OLD = args[0];
        String UUID_NEW = args[1];

        String url = "jdbc:mysql://103.195.100.73:3306/s41665_scrims2s";
        String user = "u41665_EAWmsuAfBS";
        String password = "MNT1Brl3vAP@lr+@C1j=NDhh";

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            String updateSQL = "UPDATE UltraCTW_PD SET Kills = Kills + (SELECT Kills FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Data = (SELECT Data FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Wins = Wins + (SELECT Wins FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Captured = Captured + (SELECT Captured FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Defenses = Defenses + (SELECT Defenses FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Deaths = Deaths + (SELECT Deaths FROM UltraCTW_PD WHERE UUID = ?), " +
                    "Played = Played + (SELECT Played FROM UltraCTW_PD WHERE UUID = ?) " +
                    "WHERE UUID = ?";

            try (PreparedStatement statement1 = connection.prepareStatement(updateSQL)) {
                for (int i = 1; i <= 7; i++) {
                    statement1.setString(i, UUID_OLD);
                }
                statement1.setString(8, UUID_NEW);

                int rowsAffected = statement1.executeUpdate();
                if (rowsAffected > 0) {
                    getDataAndUpdate(UUID_NEW);
                }
            }

            String deleteSQL = "DELETE FROM UltraCTW_PD WHERE UUID = ?";
            try (PreparedStatement statement2 = connection.prepareStatement(deleteSQL)) {
                statement2.setString(1, UUID_OLD);
                statement2.executeUpdate();
            }

            p.sendMessage(ChatColor.GREEN + "Stats merged and old record deleted successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
            p.sendMessage(ChatColor.RED + "An error occurred while trying to merge the data.");
        }

        return true;
    }

    public void getDataAndUpdate(String UUIDNew) {
        UUID uuid = UUID.fromString(UUIDNew);
        Player p = Bukkit.getPlayer(uuid);
        CTWPlayer sk = plugin.getDb().getCTWPlayer(p);

        String url = "jdbc:mysql://199.127.63.47:3306/s40842_scrims";
        String user = "u40842_vPas3oJsmD";
        String password = ".rQf.UwWV=jkv1VBU0I1RkTM";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement("SELECT Kills, Wins, Captured, Defenses, Deaths, Played FROM UltraCTW_PD WHERE UUID = ?")) {

            statement.setString(1, UUIDNew);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    sk.setKills(resultSet.getInt("Kills"));
                    sk.setWins(resultSet.getInt("Wins"));
                    sk.setWoolCaptured(resultSet.getInt("Captured"));
                    sk.setDefenses(resultSet.getInt("Defenses"));
                    sk.setDeaths(resultSet.getInt("Deaths"));
                    sk.setPlayed(resultSet.getInt("Played"));
                    plugin.getDb().savePlayerUpdate(uuid, false);
                    p.kickPlayer(ChatColor.GREEN + "Rejoin... Your stats have been updated.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
