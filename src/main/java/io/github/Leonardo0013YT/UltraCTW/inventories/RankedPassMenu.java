package io.github.Leonardo0013YT.UltraCTW.inventories;

import io.github.Leonardo0013YT.UltraCTW.managers.RankedProgress;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class RankedPassMenu implements InventoryHolder {
    public static final int LEVELS_PER_PAGE = 25;
    private static final int PREVIOUS = 45;
    private static final int PROGRESS = 49;
    private static final int NEXT = 53;

    private final Inventory inventory;
    private final String season;
    private final int page;
    private final int maxLevel;

    public RankedPassMenu(String season, int page, int maxLevel, long currentLevel, long xpIntoLevel, long xpPerLevel) {
        this.season = season;
        this.page = page;
        this.maxLevel = maxLevel;
        inventory = Bukkit.createInventory(this, 54, "Pase Ranked");
        List<String> progress = new ArrayList<>();
        progress.add(ChatColor.GRAY + "Nivel " + currentLevel + "/" + maxLevel);
        progress.add(ChatColor.GRAY + (currentLevel == maxLevel ? "Pase completado"
                : xpIntoLevel + "/" + xpPerLevel + " XP para el siguiente nivel"));
        progress.add(ChatColor.GRAY + "Página " + (page + 1) + "/" + (lastPage(maxLevel) + 1));
        inventory.setItem(PROGRESS, item(Material.BOOK, ChatColor.AQUA + "Temporada " + season, progress));
        if (page > 0) inventory.setItem(PREVIOUS, item(Material.ARROW, ChatColor.YELLOW + "Página anterior", null));
        if (page < lastPage(maxLevel)) {
            inventory.setItem(NEXT, item(Material.ARROW, ChatColor.YELLOW + "Página siguiente", null));
        }
    }

    public static int lastPage(int maxLevel) {
        return (maxLevel - 1) / LEVELS_PER_PAGE;
    }

    public void addLevel(int level, List<String> rewards, boolean unlocked, boolean claimed) {
        Material icon = Material.IRON_FENCE;
        ChatColor color = ChatColor.GRAY;
        String status = "Bloqueado";
        if (claimed) {
            icon = Material.MINECART;
            color = ChatColor.GREEN;
            status = "Reclamada";
        } else if (unlocked) {
            icon = rewards.isEmpty() ? Material.PAPER : Material.CHEST;
            color = ChatColor.YELLOW;
            status = rewards.isEmpty() ? "Completado" : "Clic para reclamar";
        }
        List<String> lore = new ArrayList<>();
        for (String reward : rewards) lore.add(ChatColor.WHITE + reward);
        if (rewards.isEmpty()) lore.add(ChatColor.GRAY + "Sin recompensa");
        lore.add(color + status);
        int index = (level - 1) % LEVELS_PER_PAGE;
        inventory.setItem((index / 5) * 9 + 2 + index % 5,
                item(icon, color + "Nivel " + level, lore));
    }

    public void click(Player player, int slot, RankedProgress progress) {
        if (slot == PREVIOUS && page > 0) {
            progress.openPass(player, page - 1);
        } else if (slot == NEXT && page < lastPage(maxLevel)) {
            progress.openPass(player, page + 1);
        } else if (slot >= 0 && slot < 45 && slot % 9 >= 2 && slot % 9 <= 6) {
            int level = page * LEVELS_PER_PAGE + (slot / 9) * 5 + slot % 9 - 1;
            if (level <= maxLevel) progress.claimFromMenu(player, season, page, level);
        }
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
