package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class KitCMD implements CommandExecutor {

    public static final String TITLE = "Kit Layout";
    private final UltraCTW plugin;

    public KitCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        Player p = (Player) sender;
        if (plugin.getGm().getGameByPlayer(p) != null) {
            p.sendMessage(plugin.plName + ChatColor.RED + "You can't edit your kit while in a game.");
            return true;
        }

        openKitMenu(p);
        return true;
    }

    public void openKitMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);

        // Load saved kit (36 slots: 0-8 hotbar, 9-35 main inventory)
        ItemStack[] saved = plugin.getLayoutManager().getSavedKit(p.getUniqueId());
        if (saved != null) {
            // Main inventory (saved 9-35) -> GUI 0-26
            for (int i = 9; i <= 35 && i < saved.length; i++) {
                inv.setItem(i - 9, cloneOrNull(saved[i]));
            }
            // Hotbar (saved 0-8) -> GUI 27-35
            for (int i = 0; i <= 8 && i < saved.length; i++) {
                inv.setItem(27 + i, cloneOrNull(saved[i]));
            }
        } else {
            // Default layout
            inv.setItem(27, new ItemStack(Material.STONE_SWORD, 1));
            inv.setItem(28, new ItemStack(Material.BOW, 1));
            inv.setItem(29, new ItemStack(Material.WATER_BUCKET, 1));
            inv.setItem(30, new ItemStack(Material.IRON_PICKAXE, 1));
            inv.setItem(31, new ItemStack(Material.GOLDEN_APPLE, 1));
            inv.setItem(32, new ItemStack(Material.IRON_AXE, 1));
            inv.setItem(33, new ItemStack(Material.WOOD, 64));
            inv.setItem(34, new ItemStack(Material.WOOD, 64));
            inv.setItem(35, new ItemStack(Material.WOOD, 64));
            inv.setItem(0, new ItemStack(Material.ARROW, 32));
        }

        // Separator: green stained glass panes (slots 36-44)
        ItemStack pane = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 5);
        ItemMeta paneMeta = pane.getItemMeta();
        paneMeta.setDisplayName(ChatColor.GREEN + " ");
        pane.setItemMeta(paneMeta);
        for (int i = 36; i <= 44; i++) {
            inv.setItem(i, pane.clone());
        }

        // Action buttons
        inv.setItem(46, makeButton(Material.ARROW, ChatColor.RED + "" + ChatColor.BOLD + "Volver",
                ChatColor.GRAY + "Volver al menu"));
        inv.setItem(48, makeButton(Material.EMERALD, ChatColor.GREEN + "" + ChatColor.BOLD + "Guardar kit",
                ChatColor.GRAY + "Guarda tu inventario y hotbar"));
        inv.setItem(49, makeButton(Material.BOOK, ChatColor.AQUA + "" + ChatColor.BOLD + "Entrar a partida",
                ChatColor.GRAY + "Entra a una partida"));
        inv.setItem(50, makeButton(Material.REDSTONE, ChatColor.RED + "" + ChatColor.BOLD + "Cancelar",
                ChatColor.GRAY + "Cierra el menu sin guardar"));

        p.openInventory(inv);
    }

    public static ItemStack[] extractKitContents(Inventory inv) {
        ItemStack[] contents = new ItemStack[36];
        // Hotbar GUI 27-35 -> contents 0-8
        for (int i = 0; i <= 8; i++) {
            contents[i] = cloneOrNull(inv.getItem(27 + i));
        }
        // Main GUI 0-26 -> contents 9-35
        for (int i = 9; i <= 35; i++) {
            contents[i] = cloneOrNull(inv.getItem(i - 9));
        }
        return contents;
    }

    private static ItemStack cloneOrNull(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;
        return item.clone();
    }

    private ItemStack makeButton(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null && lore.length > 0) {
            meta.setLore(Arrays.asList(lore));
        }
        item.setItemMeta(meta);
        return item;
    }
}
