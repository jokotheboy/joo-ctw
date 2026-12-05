package io.github.Leonardo0013YT.UltraCTW.managers;

import org.apache.commons.codec.binary.Base64;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.*;
import java.sql.*;
import java.util.HashMap;
import java.util.UUID;

public class LayoutManager {

    private Connection connection;
    private final HashMap<UUID, ItemStack[]> kitCache = new HashMap<>();

    public LayoutManager() {
        connectDatabase();
        createTable();
    }

    private void connectDatabase() {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:kits.db");
            System.out.println("Connected to SQLite database successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createTable() {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS kits (uuid TEXT PRIMARY KEY, inventory TEXT)");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void saveKit(Player player) throws IOException {
        saveKit(player.getUniqueId(), player.getInventory().getContents());
    }

    public void saveKit(UUID uuid, ItemStack[] contents) throws IOException {
        String inventoryData = serializeItemStackArray(contents);

        try (PreparedStatement ps = connection.prepareStatement("REPLACE INTO kits (uuid, inventory) VALUES (?, ?)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, inventoryData);
            ps.executeUpdate();

            kitCache.remove(uuid); // limpia cache para cargar kit nuevo
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void giveSavedKit(Player player) {
        UUID uuid = player.getUniqueId();

        try {
            ItemStack[] kit = kitCache.get(uuid);

            if (kit == null) {
                String inventoryData = loadKit(uuid.toString());

                if (inventoryData == null) {
                    player.sendMessage(ChatColor.RED + "You dont have a custom layout");
                    return;
                }

                kit = deserializeItemStackArray(inventoryData);
                kitCache.put(uuid, kit);
            }

            player.getInventory().clear();
            player.getInventory().setContents(cloneItems(kit));

        } catch (IOException | ClassNotFoundException e) {
            player.sendMessage(ChatColor.RED + "Error on load the kit.");
            e.printStackTrace();
        }
    }

    public ItemStack[] getSavedKit(UUID uuid) {
        try {
            ItemStack[] kit = kitCache.get(uuid);
            if (kit == null) {
                String inventoryData = loadKit(uuid.toString());
                if (inventoryData == null) return null;
                kit = deserializeItemStackArray(inventoryData);
                kitCache.put(uuid, kit);
            }
            return cloneItems(kit);
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return null;
        }
    }

    private String loadKit(String uuid) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT inventory FROM kits WHERE uuid = ?")) {
            ps.setString(1, uuid);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getString("inventory");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }

    private String serializeItemStackArray(ItemStack[] items) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        BukkitObjectOutputStream outputStream = new BukkitObjectOutputStream(byteArrayOutputStream);

        outputStream.writeInt(items.length);

        for (ItemStack item : items) {
            outputStream.writeObject(item);
        }

        outputStream.close();
        return Base64.encodeBase64String(byteArrayOutputStream.toByteArray());
    }

    private ItemStack[] deserializeItemStackArray(String data) throws IOException, ClassNotFoundException {
        byte[] bytes = Base64.decodeBase64(data);
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bytes);
        BukkitObjectInputStream inputStream = new BukkitObjectInputStream(byteArrayInputStream);

        ItemStack[] items = new ItemStack[inputStream.readInt()];

        for (int i = 0; i < items.length; i++) {
            items[i] = (ItemStack) inputStream.readObject();
        }

        inputStream.close();
        return items;
    }

    private ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];

        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }

        return copy;
    }
}