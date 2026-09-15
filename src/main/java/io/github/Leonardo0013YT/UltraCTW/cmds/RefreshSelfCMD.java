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

public class RefreshSelfCMD implements CommandExecutor {

    private UltraCTW plugin;

    public RefreshSelfCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be executed by a player.");
            return true;
        }

        Player p = (Player) sender;
        UUID currentUUID = p.getUniqueId();
        String name = p.getName();

        String url = "jdbc:mysql://103.195.100.73:3306/s41665_scrims2s";
        String user = "u41665_EAWmsuAfBS";
        String password = "MNT1Brl3vAP@lr+@C1j=NDhh";

        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            String selectSQL = "SELECT UUID FROM UltraCTW_PD WHERE name = ?";
            PreparedStatement selectStmt = connection.prepareStatement(selectSQL);
            selectStmt.setString(1, name);
            ResultSet rs = selectStmt.executeQuery();

            UUID oldUUID = null;
            boolean foundDuplicate = false;

            while (rs.next()) {
                UUID resultUUID = UUID.fromString(rs.getString("UUID"));
                if (!resultUUID.equals(currentUUID)) {
                    oldUUID = resultUUID;
                    foundDuplicate = true;
                    break;
                }
            }

            if (!foundDuplicate) {
                p.sendMessage(ChatColor.YELLOW + "No duplicate statistics found for your account.");
                return true;
            }

            // Merge old UUID stats into current UUID
            String updateSQL = "UPDATE UltraCTW_PD SET " +
                    "Kills = Kills + (SELECT Kills FROM (SELECT Kills FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Wins = Wins + (SELECT Wins FROM (SELECT Wins FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Captured = Captured + (SELECT Captured FROM (SELECT Captured FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Defenses = Defenses + (SELECT Defenses FROM (SELECT Defenses FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Deaths = Deaths + (SELECT Deaths FROM (SELECT Deaths FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Played = Played + (SELECT Played FROM (SELECT Played FROM UltraCTW_PD WHERE UUID = ?) AS tmp), " +
                    "Data = (SELECT Data FROM (SELECT Data FROM UltraCTW_PD WHERE UUID = ?) AS tmp) " +
                    "WHERE UUID = ?";

            try (PreparedStatement updateStmt = connection.prepareStatement(updateSQL)) {
                updateStmt.setString(1, oldUUID.toString());
                updateStmt.setString(2, oldUUID.toString());
                updateStmt.setString(3, oldUUID.toString());
                updateStmt.setString(4, oldUUID.toString());
                updateStmt.setString(5, oldUUID.toString());
                updateStmt.setString(6, oldUUID.toString());
                updateStmt.setString(7, oldUUID.toString());
                updateStmt.setString(8, currentUUID.toString());

                updateStmt.executeUpdate();
            }

            // Delete old UUID record
            String deleteSQL = "DELETE FROM UltraCTW_PD WHERE UUID = ?";
            try (PreparedStatement deleteStmt = connection.prepareStatement(deleteSQL)) {
                deleteStmt.setString(1, oldUUID.toString());
                deleteStmt.executeUpdate();
            }

            // Update memory stats and kick player
            getDataAndUpdate(currentUUID.toString());

            p.sendMessage(ChatColor.GREEN + "Your stats have been successfully merged.");
        } catch (SQLException e) {
            e.printStackTrace();
            p.sendMessage(ChatColor.RED + "An error occurred while trying to merge your stats.");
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
                    p.kickPlayer(ChatColor.GREEN + "Please rejoin... your stats have been updated.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
