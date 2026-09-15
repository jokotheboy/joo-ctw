package io.github.Leonardo0013YT.UltraCTW.cmds;

import org.apache.commons.codec.binary.Base64;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public class KetCMD implements CommandExecutor {

    private UltraCTW plugin;

    public KetCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {


        Player p = (Player) sender;
        Boolean editing = false;
        if(args.length > 0){
            String uuid = p.getUniqueId().toString();
            if(args[0].equalsIgnoreCase("edit")){

                p.getInventory().clear();
                ItemStack sword = new ItemStack(Material.IRON_SWORD, 1);
                ItemStack bow = new ItemStack(Material.BOW, 1);
                ItemStack water = new ItemStack(Material.WATER_BUCKET, 1);
                ItemStack pickaxe = new ItemStack(Material.IRON_PICKAXE, 1);
                ItemStack axe = new ItemStack(Material.IRON_AXE, 1);
                ItemStack arrows = new ItemStack(Material.ARROW, 32);
                ItemStack blocks1 = new ItemStack(Material.WOOD, 64);
                ItemStack blocks2 = new ItemStack(Material.WOOD, 64);
                ItemStack blocks3 = new ItemStack(Material.WOOD, 64);

                p.getInventory().addItem(sword, bow, water, pickaxe, axe, arrows, blocks1, blocks2, blocks3);

                // Enviar un mensaje al jugador
                p.sendMessage(ChatColor.YELLOW+"Estas editando tu kit");
                p.sendMessage(ChatColor.WHITE+"Para guardar el kit usa:"+ChatColor.GREEN+"/kit save");
                p.sendMessage(ChatColor.WHITE+"Para cancelar usa:"+ChatColor.RED+"/kit cancel");

            }else if(args[0].equalsIgnoreCase("save")){
                // Obtener inventario y armadura
                ItemStack[] contents = p.getInventory().getContents();

                try {
                    // Serializar los ítems a Base64
                    String inventoryData = serializeItemStackArray(contents);

                    // Guardar en el archivo YAML
                    File kitsFile = new File(plugin.getDataFolder(), "kets.yml");
                    FileConfiguration kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);

                    kitsConfig.set("kits." + uuid + ".inventory", inventoryData);

                    kitsConfig.save(kitsFile);
                    p.sendMessage(ChatColor.GREEN + "Tu inventario ha sido guardado correctamente.");
                } catch (IOException e) {
                    p.sendMessage(ChatColor.RED + "Error al guardar el inventario.");
                    e.printStackTrace();
                }
                p.getInventory().clear();

            }else if(args[0].equalsIgnoreCase("cancel")){
            p.sendMessage(ChatColor.RED+"Kit cancelado");
                p.getInventory().clear();



            }else if(args[0].equalsIgnoreCase("load")){

                File kitsFile = new File(plugin.getDataFolder(), "kets.yml");
                if (!kitsFile.exists()) {
                    p.sendMessage(ChatColor.RED + "No hay kits guardados.");
                    return true;
                }

                FileConfiguration kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);

                if (!kitsConfig.contains("kits." + uuid)) {
                    p.sendMessage(ChatColor.RED + "No se encontró un kit guardado para ti.");
                    return true;
                }

                try {
                    // Obtener los datos en Base64 y convertirlos a ItemStack[]
                    String inventoryData = kitsConfig.getString("kits." + uuid + ".inventory");

                    ItemStack[] contents = deserializeItemStackArray(inventoryData);

                    // Limpiar inventario y equipar
                    p.getInventory().clear();
                    p.getInventory().setContents(contents);

                    p.sendMessage(ChatColor.GREEN + "Tu inventario ha sido cargado correctamente.");
                } catch (IOException | ClassNotFoundException e) {
                    p.sendMessage(ChatColor.RED + "Error al cargar el inventario.");
                    e.printStackTrace();
                }

            }
            }

        return false;
    }

    private String serializeItemStackArray(ItemStack[] items) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        BukkitObjectOutputStream bukkitObjectOutputStream = new BukkitObjectOutputStream(byteArrayOutputStream);

        bukkitObjectOutputStream.writeInt(items.length);
        for (ItemStack item : items) {
            bukkitObjectOutputStream.writeObject(item);
        }

        bukkitObjectOutputStream.close();
        return Base64.encodeBase64String(byteArrayOutputStream.toByteArray()); // Usa Apache Base64
    }

    private ItemStack[] deserializeItemStackArray(String data) throws IOException, ClassNotFoundException {
        byte[] bytes = Base64.decodeBase64(data); // Usa Apache Base64
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bytes);
        BukkitObjectInputStream bukkitObjectInputStream = new BukkitObjectInputStream(byteArrayInputStream);

        ItemStack[] items = new ItemStack[bukkitObjectInputStream.readInt()];
        for (int i = 0; i < items.length; i++) {
            items[i] = (ItemStack) bukkitObjectInputStream.readObject();
        }

        bukkitObjectInputStream.close();
        return items;
    }


}
