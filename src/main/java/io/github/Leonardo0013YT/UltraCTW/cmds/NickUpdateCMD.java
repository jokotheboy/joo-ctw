package io.github.Leonardo0013YT.UltraCTW.cmds;

import com.mysql.jdbc.PreparedStatement;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;

public class NickUpdateCMD implements CommandExecutor {
    private static final String URL = "jdbc:mysql://103.195.100.73:3306/s41665_scrims2s";
    private static final String USER = "u41665_EAWmsuAfBS";
    private static final String PASSWORD = "MNT1Brl3vAP@lr+@C1j=NDhh";

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;

            // Get the player's UUID and current nickname
            String uuid = player.getUniqueId().toString();
            String currentNickname = player.getName();

            // Connect to the database and execute the query
            try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {

                String query = "SELECT Name FROM UltraCTW_PD WHERE UUID = ?";
                PreparedStatement statement = (PreparedStatement) connection.prepareStatement(query);
                statement.setString(1, uuid);

                ResultSet resultSet = statement.executeQuery();
                if (resultSet.next()) {
                    String savedNickname = resultSet.getString("Name");

                    // If the saved nickname is different from the current one, update it
                    if (!currentNickname.equals(savedNickname)) {
                        String updateQuery = "UPDATE UltraCTW_PD SET Name = ? WHERE UUID = ?";
                        PreparedStatement updateStatement = (PreparedStatement) connection.prepareStatement(updateQuery);
                        updateStatement.setString(1, currentNickname);
                        updateStatement.setString(2, uuid);
                        updateStatement.executeUpdate();
                        player.sendMessage(ChatColor.GREEN + "Your nickname has been updated in the database.");
                    } else {
                        player.sendMessage(ChatColor.YELLOW + "Your nickname is already up to date.");
                    }
                } else {
                    player.sendMessage(ChatColor.RED + "No data found for your UUID in the database.");
                }
            } catch (SQLException e) {
                e.printStackTrace();
                player.sendMessage(ChatColor.RED + "There was an error trying to update your nickname.");
            }
        }
        return true;
    }
}
