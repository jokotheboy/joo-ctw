package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.configuration.file.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

public class SettingsMenuCMD implements CommandExecutor, Listener {

    private final UltraCTW plugin;
    private final String MENU_TITLE = ChatColor.DARK_PURPLE + "Seleccionar modo";

    public SettingsMenuCMD(UltraCTW plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be executed by a player.");
            return true;
        }

        Player p = (Player) sender;

        if (!p.isOp() && !p.hasPermission("ctw.host")) {
            p.sendMessage(plugin.plName + "§cNo tienes permiso.");
            return true;
        }

        openMenu(p);
        return true;
    }

    private void openMenu(Player p) {
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(scrimFile);

        boolean scrim = config.getBoolean("enabled");
        boolean draft = config.getBoolean("draft-enabled");
        boolean tourney = config.getBoolean("tourney-enabled");
        boolean stats = Utils.isSaveStats();

        Inventory inv = Bukkit.createInventory(null, 45, MENU_TITLE);

        fillInventory(inv);

        inv.setItem(11, item(Material.ENDER_PEARL,
                "§aModo Normal " + (!scrim && !draft && !tourney ? "§7[§aACTIVO§7]" : ""),
                !scrim && !draft && !tourney,
                "§7Desactiva todos los modos."));

        inv.setItem(13, item(Material.DIAMOND_SWORD,
                "§dModo Scrim " + (scrim && !draft && !tourney ? "§7[§aACTIVO§7]" : ""),
                scrim && !draft && !tourney,
                "§7Activa solo el modo scrim."));

        inv.setItem(15, item(Material.BOOK,
                "§eModo Draft " + (scrim && draft && !tourney ? "§7[§aACTIVO§7]" : ""),
                scrim && draft && !tourney,
                "§7Activa scrim y draft.",
                "§7Desactiva torneo."));

        inv.setItem(31, item(Material.GOLD_SWORD,
                "§bModo Torneo " + (scrim && tourney && !draft ? "§7[§aACTIVO§7]" : ""),
                scrim && tourney && !draft,
                "§7Activa scrim y torneo.",
                "§7Desactiva draft."));

        inv.setItem(29, item(Material.SIGN,
                "§6Stats " + (stats ? "§7[§aACTIVO§7]" : "§7[§cINACTIVO§7]"),
                stats,
                "§7Guardar estadísticas de la partida.",
                "§7Estado: " + (stats ? "§aEncendido" : "§cApagado")));

        inv.setItem(33, item(Material.BARRIER,
                "§cCerrar",
                false,
                "§7Cerrar menú."));

        p.openInventory(inv);
    }

    private void fillInventory(Inventory inv) {
        ItemStack white = glass((short) 0, " ");
        ItemStack lightBlue = glass((short) 3, " ");

        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, i % 2 == 0 ? white : lightBlue);
        }
    }

    private ItemStack glass(short color, String name) {
        ItemStack item = new ItemStack(Material.STAINED_GLASS_PANE, 1, color);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {

        if (!e.getView().getTitle().equals(MENU_TITLE)) return;

        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player)) return;
        if (e.getCurrentItem() == null || !e.getCurrentItem().hasItemMeta()) return;

        Player p = (Player) e.getWhoClicked();
        String name = e.getCurrentItem().getItemMeta().getDisplayName();

        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(scrimFile);

        if (name.contains("Normal")) {
            config.set("enabled", false);
            config.set("draft-enabled", false);
            config.set("tourney-enabled", false);
            save(config, scrimFile);
            p.sendMessage(plugin.plName + "§aModo normal activado.");
        }

        else if (name.contains("Scrim")) {
            config.set("enabled", true);
            config.set("draft-enabled", false);
            config.set("tourney-enabled", false);
            save(config, scrimFile);
            p.sendMessage(plugin.plName + "§dModo scrim activado.");
        }

        else if (name.contains("Draft")) {
            config.set("enabled", true);
            config.set("draft-enabled", true);
            config.set("tourney-enabled", false);
            save(config, scrimFile);
            p.sendMessage(plugin.plName + "§eModo draft activado.");
        }

        else if (name.contains("Torneo")) {
            config.set("enabled", true);
            config.set("draft-enabled", false);
            config.set("tourney-enabled", true);
            save(config, scrimFile);
            p.sendMessage(plugin.plName + "§bModo torneo activado.");
        }

        else if (name.contains("Stats")) {
            boolean current = config.getBoolean("saveStats");

            config.set("saveStats", !current);
            save(config, scrimFile);

            p.sendMessage(plugin.plName +
                    (current
                            ? "§cGuardado de stats desactivado."
                            : "§aGuardado de stats activado."));
        }

        else if (name.contains("Cerrar")) {
            p.closeInventory();
            return;
        }

        config.set("scrimTime", Utils.getScrimTime());
        save(config, scrimFile);

        Bukkit.getScheduler().runTaskLater(plugin, () -> openMenu(p), 1L);
    }

    private ItemStack item(Material material, String name, boolean active, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));

        if (active) {
            meta.addEnchant(Enchantment.DURABILITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        item.setItemMeta(meta);
        return item;
    }

    private void save(FileConfiguration config, File file) {
        try {
            config.save(file);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}