package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.apache.commons.codec.binary.Base64;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KitCMD implements CommandExecutor {

    private Connection connection;
    private UltraCTW plugin;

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
        if (plugin.getGm().getGameByPlayer(p) == null) {

            String uuid = p.getUniqueId().toString();

            if (args.length > 0) {
                if (args[0].equalsIgnoreCase("edit")) {
                    p.getInventory().clear();
                    p.getInventory().addItem(new ItemStack(Material.STONE_SWORD, 1), new ItemStack(Material.BOW, 1),
                            new ItemStack(Material.WATER_BUCKET, 1), new ItemStack(Material.IRON_PICKAXE, 1),
                            new ItemStack(Material.GOLDEN_APPLE, 1), new ItemStack(Material.IRON_AXE, 1),
                            new ItemStack(Material.WOOD, 64), new ItemStack(Material.WOOD, 64),
                            new ItemStack(Material.WOOD, 64), new ItemStack(Material.ARROW, 32));
                    p.sendMessage(ChatColor.GREEN + "You are editing your kit. Use /kit save to save it.");
                } else if (args[0].equalsIgnoreCase("save")) {
                    if (canEdit(p)) {
                        try {
                            plugin.getLayoutManager().saveKit(p);
                            p.sendMessage(ChatColor.GREEN + "Your kit has been saved successfully to the database.");
                        } catch (IOException e) {
                            p.sendMessage(ChatColor.RED + "Error while saving the kit.");
                            e.printStackTrace();
                        }
                        p.getInventory().clear();
                        ItemStack item = createCommandItem();
                        ItemStack edit = createKitEditItem();
                        ItemStack stats = createStatsItem();
                        ItemStack color = createColorItem();
                        ItemStack cosmetic = createCosmeticItem();

                        p.getInventory().setItem(0, stats);
                        p.getInventory().setItem(2, cosmetic);
                        p.getInventory().setItem(4, item);
                        p.getInventory().setItem(6, color);
                        p.getInventory().setItem(8, edit);
                    } else {
                        p.sendMessage(ChatColor.RED + "You are not editing your kit to save it.");
                    }
                } else {
                    p.sendMessage(ChatColor.RED + "Usage: /kit edit | /kit save");
                }
            }
        } else {
            p.sendMessage(plugin.plName + ChatColor.RED + "You can't edit your kit while in a game.");
        }

        return true;
    }


    private boolean canEdit(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.STONE_SWORD) {
                return true;
            }
        }
        return false;
    }

    public ItemStack createCommandItem() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + "§lLet's Play!");
            List<String> lore = new ArrayList<>();
            lore.add("§fClick to join §b§lCTW");
            lore.add("§fWhat are you waiting for? Join now!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createKitEditItem() {
        ItemStack item = new ItemStack(Material.CHEST);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.YELLOW + "§lEdit Kit");
            List<String> lore = new ArrayList<>();
            lore.add("§eClick to edit your §b§lCTW hotbar");
            lore.add("§fCustomize it!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createStatsItem() {
        ItemStack item = new ItemStack(Material.SIGN);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "§lStats");
            List<String> lore = new ArrayList<>();
            lore.add("§eClick to view your §b§lCTW stats");
            lore.add("§fCheck them out!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createColorItem() {
        ItemStack item = new ItemStack(Material.SLIME_BALL);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GREEN + "§lChat Color");
            List<String> lore = new ArrayList<>();
            lore.add("§eClick to change your chat color");
            lore.add("§bMake it yours!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createCosmeticItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "§lCosmetics");
            List<String> lore = new ArrayList<>();
            lore.add("§eClick to customize your cosmetics");
            lore.add("§eAvailable for §lMIPIN rank!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

}
