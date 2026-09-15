package io.github.Leonardo0013YT.UltraCTW.listeners;

import com.nametagedit.plugin.NametagEdit;
import com.sk89q.worldedit.blocks.BlockType;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.helpers.PlayerHelper;
import me.clip.placeholderapi.libs.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class WoolDropListener implements Listener {

private UltraCTW plugin;
public WoolDropListener(UltraCTW plugin){
    this.plugin = plugin;
}

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();

            // Repara la armadura después del daño
            for (ItemStack armorPiece : player.getInventory().getArmorContents()) {
                if (armorPiece != null && armorPiece.getType().getMaxDurability() > 0) {
                    armorPiece.setDurability((short) 0);
                }
            }
        }
    }

    @EventHandler(priority =  EventPriority.HIGHEST)
    public void onItemDamage(PlayerItemDamageEvent e){
    e.setCancelled(true);
    }

    @EventHandler(priority =  EventPriority.HIGHEST)
    public void onPlaceWool(BlockPlaceEvent e){
        Player p = e.getPlayer();
        if (plugin.getGm().getGameByPlayer(p) != null){


        Block placedBlock = e.getBlock(); // Bloque que se colocó
        Block blockBelow = placedBlock.getLocation().subtract(0, 1, 0).getBlock(); // Bloque debajo
        if(placedBlock.getType() == Material.WOOL){
            if(blockBelow.getType() != Material.DIAMOND_BLOCK || blockBelow.getType() != Material.ENDER_PORTAL){
                    e.setCancelled(true);
                }
            }
        }
    }

    //LIMPIAR INV
@EventHandler(priority =  EventPriority.HIGHEST)
  public void onJoin(PlayerJoinEvent e) {
       Player p = e.getPlayer();
       p.getInventory().clear();
       p.setAllowFlight(false);
       p.setFlying(false);
    ItemStack item = createCommandItem();
    ItemStack edit = createKitEditItem();
    ItemStack stats = createStatsItem();
    ItemStack color = createColorItem();
    ItemStack cosmetic = createCosmeticItem();

    // Dar el ítem al jugador en el slot 5 (el índice comienza en 0)
    p.getInventory().setItem(0, stats);  // El slot 5 es el índice 4 (0 basado)
    p.getInventory().setItem(2, cosmetic);  // El slot 5 es el índice 4 (0 basado)
    p.getInventory().setItem(4, item);  // El slot 5 es el índice 4 (0 basado)
    p.getInventory().setItem(6, color);  // El slot 5 es el índice 4 (0 basado)
    p.getInventory().setItem(8, edit);  // El slot 5 es el índice 4 (0 basado)
   // updateHealthTag(p);
  }


//AGREGUE CUANDO ENTRAR AL LOBBY
@EventHandler(priority =  EventPriority.HIGHEST)
  public void onPlayerJoinLobby(PlayerChangedWorldEvent e){
    Player p = e.getPlayer();

    if(p.getWorld().getName().equalsIgnoreCase("lobby-ctw")){
        p.getInventory().clear();
        p.setAllowFlight(true);
        p.setFlying(true);
        ItemStack item = createCommandItem();
        ItemStack edit = createKitEditItem();
        ItemStack stats = createStatsItem();
        ItemStack color = createColorItem();
        ItemStack cosmetic = createCosmeticItem();
        // Dar el ítem al jugador en el slot 5 (el índice comienza en 0)
        p.getInventory().setItem(0, stats);  // El slot 5 es el índice 4 (0 basado)
        p.getInventory().setItem(2, cosmetic);  // El slot 5 es el índice 4 (0 basado)
        p.getInventory().setItem(4, item);  // El slot 5 es el índice 4 (0 basado)
        p.getInventory().setItem(6, color);  // El slot 5 es el índice 4 (0 basado)
        p.getInventory().setItem(8, edit);  // El slot 5 es el índice 4 (0 basado)
        NametagEdit.getApi().setNametag(p, PlayerHelper.getRank(p), "");
    }
  }

  //PONER BLOQUE EN LOBBY
    @EventHandler(priority =  EventPriority.HIGHEST)
    public void placeBlockLobby(BlockPlaceEvent e){
        Player p = e.getPlayer();
        if(p.getLocation().getWorld().getName().equalsIgnoreCase("Lobby-CTW") && !p.isOp()){
            e.setCancelled(true);
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&c You can't put blocks here!"));
        }
    }
    //DROPEAR ITEM EN LOBBY
    @EventHandler(priority =  EventPriority.HIGHEST)
    public void dropItemLobby(PlayerDropItemEvent e){
        Player p = e.getPlayer();
        if(p.getLocation().getWorld().getName().equalsIgnoreCase("Lobby-CTW") && !p.isOp()){
            e.setCancelled(true);
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&c You can't drop items here!"));
        }
    }

    //RECIBIR DAÑO EN LOBBY
    @EventHandler(priority =  EventPriority.HIGHEST)
    public void damageLobby(EntityDamageEvent event){
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();

            // Verifica si el jugador está en el mundo deseado
            if (player.getWorld().getName().equalsIgnoreCase("Lobby-CTW")) {
                    event.setCancelled(true);
            }
/*
            if (plugin.getGm().getGameByPlayer(player) != null) {
                if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
                if (!(event.getEntity() instanceof Player)) return;

                // Verificar cuánta distancia cayó
                double fallDistance = player.getFallDistance();

                if (fallDistance < 9) {
                    // No recibe daño si cayó menos de 9 bloques
                    event.setCancelled(true);
                } else {
                    // Cálculo personalizado: 1.5 corazones = 3 puntos de daño base
                    double customDamage = 3.5 + (fallDistance - 10) * 0.5; // puedes ajustar el multiplicador
                    event.setDamage(customDamage);
                }
            }
*/
        }
    }

    //NO BAJAR HAMBRE EN LOBBY
    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        // Verifica que la entidad sea un jugador
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();

            // Verifica si el jugador está en el mundo deseado
            if (player.getWorld().getName().equalsIgnoreCase("Lobby-CTW")) {
                event.setCancelled(true); // Cancela el cambio en el nivel de hambre
            }
        }
    }


    //NO ROMPER BLOQUES EN LOBBY
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
    Player p = event.getPlayer();
    if(p.getLocation().getWorld().getName().equalsIgnoreCase("Lobby-CTW") && !p.isOp()){
        event.setCancelled(true);
        p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&c You can't break here!"));
    }

    }

    //SALIR
    @EventHandler(priority =  EventPriority.HIGHEST)
    public void onLeave(PlayerQuitEvent e){
            Player p = e.getPlayer();
            p.getInventory().clear();
    }

    //NO DEJAR TIRAR ITEM LANA
    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        // Verifica si el jugador está intentando tirar lana
        if (event.getItemDrop().getItemStack().getType() == Material.WOOL) {
            event.setCancelled(true); // Cancela el dropeo
            event.getPlayer().sendMessage("§cYou can't drop the wool"); // Mensaje opcional
        }
    }

    //NO ROMPER LANAS
    @EventHandler
    public void onWoolBreak(BlockBreakEvent event) {
        Block brokenBlock = event.getBlock(); // Bloque que se rompió
        Block blockBelow = brokenBlock.getLocation().add(0, -1, 0).getBlock(); // Bloque debajo
        if(event.getBlock().getType() == Material.WOOL){
        if(blockBelow.getType() == Material.DIAMOND_BLOCK || blockBelow.getType() == Material.ENDER_PORTAL){
            event.setCancelled(true);
            event.getPlayer().sendMessage("Don't do that");
            }else{
            event.getBlock().setType(Material.AIR);
            event.getBlock().getDrops().clear();
        }
        }
    }

    // Evento que detecta el clic en el ítem
    @EventHandler
    public void onPlayerUseItem(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if(plugin.getGm().getGameByPlayer(player) == null && player.getLocation().getWorld().getName().equalsIgnoreCase("lobby-ctw")){

//EVENTO ENTRAR PAPEL
        if (event.getItem() != null && event.getItem().getType() == Material.PAPER) {
            ItemStack item = event.getItem();
            ItemMeta meta = item.getItemMeta();

            // Verifica que el nombre del ítem sea el correcto
            if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.AQUA + "§lLet's Play!")) {
                event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                // Ejecuta el comando deseado
                player.performCommand("join");
            }
        }

//EVENTO EDITAR KIT COFRE
            if (event.getItem() != null && event.getItem().getType() == Material.CHEST) {
                ItemStack item = event.getItem();
                ItemMeta meta = item.getItemMeta();

                // Verifica que el nombre del ítem sea el correcto
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.YELLOW + "§lLayout Editor")) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                    // Ejecuta el comando deseado
                    player.performCommand("kit edit");
                }
            }

            //EVENTO STATS SIGN
            if (event.getItem() != null && event.getItem().getType() == Material.SIGN) {
                ItemStack item = event.getItem();
                ItemMeta meta = item.getItemMeta();

                // Verifica que el nombre del ítem sea el correcto
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GOLD+ "§lStats")) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                    // Ejecuta el comando deseado
                    player.performCommand("stats");
                }
            }

            //EVENTO CHAT COLOR SLIME
            if (event.getItem() != null && event.getItem().getType() == Material.SLIME_BALL) {
                ItemStack item = event.getItem();
                ItemMeta meta = item.getItemMeta();

                // Verifica que el nombre del ítem sea el correcto
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GREEN + "§lChat Color")) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                    // Ejecuta el comando deseado
                    player.performCommand("chatcolor gui");
                }
            }

            //EVENTO COSMETICS NETHER STAR
            if (event.getItem() != null && event.getItem().getType() == Material.NETHER_STAR) {
                ItemStack item = event.getItem();
                ItemMeta meta = item.getItemMeta();

                // Verifica que el nombre del ítem sea el correcto
                if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.LIGHT_PURPLE + "§lCosmetics")) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)

                    // Ejecuta el comando deseado
                    player.performCommand("gmenu main");
                }
            }
        }
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity damaged = event.getEntity();

        // Verificar si el daño es entre jugadores y ocurre en el mundo específico
        if (damager instanceof Player && damaged instanceof Player) {
            World world = damaged.getWorld();
            if (world.getName().equalsIgnoreCase("Lobby-CTW")) {
                event.setCancelled(true); // Cancelar el daño (desactiva el PvP)
            }
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Arrow) {
            World world = event.getEntity().getWorld();
            if (world.getName().equalsIgnoreCase("Lobby-CTW")) {
                event.setCancelled(true);
            }
        }
    }


    @EventHandler
    public void onPlayerStep(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if(player.getLocation().getWorld().getName().equals("Lobby-CTW")) {


        if (event.getAction() == Action.PHYSICAL) {
            Block block = event.getClickedBlock();

            if (block != null && block.getType() == Material.STONE_PLATE) {
                player.performCommand("join");
            }
        }
        }
    }

/*
    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            Bukkit.getScheduler().runTaskLater(plugin, () -> updateHealthTag(player), 1L);
        }
    }

    private void updateHealthTag(Player player) {
        double health = player.getHealth();
        String formattedHealth = ChatColor.RED + "❤ " + ChatColor.WHITE + (int) health;

        NametagEdit.getApi().setSuffix(player, " " + formattedHealth);
    }

*/
    public ItemStack createCommandItem() {
        ItemStack item = new ItemStack(Material.PAPER); // Puede ser cualquier material
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {

            meta.setDisplayName(ChatColor.AQUA + "§lLet's Play!");
            // Agregamos lore personalizado

            List<String> lore = new ArrayList<>();
            lore.add("§fClick to join a match §b§lCTW");
            lore.add("§fJoin now!");
            meta.setLore(lore);

            item.setItemMeta(meta);

        }
        return item;
    }

    public ItemStack createKitEditItem() {
        ItemStack item = new ItemStack(Material.CHEST); // Puede ser cualquier material
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {

            meta.setDisplayName(ChatColor.YELLOW + "§lLayout Editor");
            // Agregamos lore personalizado

            List<String> lore = new ArrayList<>();
            lore.add("§eClick to edit your Layout §b§lCTW");
            lore.add("§fSave it &a/kit save!");
            meta.setLore(lore);

            item.setItemMeta(meta);

        }
        return item;
    }

    public ItemStack createStatsItem() {
        ItemStack item = new ItemStack(Material.SIGN); // Puede ser cualquier material
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {

            meta.setDisplayName(ChatColor.GOLD + "§lStats");
            // Agregamos lore personalizado

            List<String> lore = new ArrayList<>();
            lore.add("§eClick to get the stats §b§lCTW");
            lore.add("§fCheck it!");
            meta.setLore(lore);

            item.setItemMeta(meta);

        }
        return item;
    }

    public ItemStack createColorItem() {
        ItemStack item = new ItemStack(Material.SLIME_BALL); // Puede ser cualquier material
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {

            meta.setDisplayName(ChatColor.GREEN + "§lChat Color");
            // Agregamos lore personalizado

            List<String> lore = new ArrayList<>();
            lore.add("§eClick to change the chat color");
            lore.add("§bCustomize it!");
            meta.setLore(lore);
            item.setItemMeta(meta);

        }
        return item;
    }

    public ItemStack createCosmeticItem() {
        ItemStack item = new ItemStack(Material.NETHER_STAR); // Puede ser cualquier material
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {

            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "§lCosmetics");
            // Agregamos lore personalizado

            List<String> lore = new ArrayList<>();
            lore.add("§eClick para customize your cosmetics");
            lore.add("§eAllow for Rank Users");
            meta.setLore(lore);
            item.setItemMeta(meta);

        }
        return item;
    }

}
