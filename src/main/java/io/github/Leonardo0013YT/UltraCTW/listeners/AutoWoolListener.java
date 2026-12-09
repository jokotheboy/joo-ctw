package io.github.Leonardo0013YT.UltraCTW.listeners;

import com.nametagedit.plugin.NametagEdit;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.game.GamePlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.utils.NBTEditor;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import io.github.Leonardo0013YT.UltraCTW.xseries.XMaterial;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static io.github.Leonardo0013YT.UltraCTW.utils.Utils.calculateDistance;

public class AutoWoolListener implements Listener {

    private UltraCTW plugin;
    public AutoWoolListener(UltraCTW plugin){
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Game game = plugin.getGm().getGameByPlayer(player);
        if (game == null) return;

        Team team = game.getTeamPlayer(player);
        if (team == null) return;

        // Verificar y colocar lana automáticamente si está dentro del rango
        checkAndAutoPlaceWool(player, team, game, plugin);
    }


    public void checkAndAutoPlaceWool(Player player, Team team, Game game, UltraCTW plugin) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType().equals(Material.AIR)) continue;
            if (!item.getType().equals(Material.WOOL)) continue;

            // Obtener el color de la lana
            String varColor = NBTEditor.getString(item, "TEAM", "WOOL", "CAPTURE");
            if (varColor == null) continue;

            ChatColor c = ChatColor.valueOf(varColor);
            Location monumentLoc = team.getWoolsLoc().get(c);
            if (monumentLoc == null) continue;

            // Calcular distancia
            int distance = calculateDistance(player.getLocation(), monumentLoc);
            // Si está a 5m o menos, colocar la lana automáticamente
            if (distance <= 4 && monumentLoc.getBlock().getType() == Material.AIR) {
                for(Player pt : game.getTeamPlayer(player).getMembers()){
                    pt.getInventory().removeItem(item);
                }
                player.getInventory().removeItem(item); // Remover lana del inventario

                Block block = monumentLoc.getBlock();
                block.setType(Material.WOOL);
                block.setData(item.getData().getData()); // Establecer el color correcto de lana

                // Obtener datos del jugador
                CTWPlayer ctw = plugin.getDb().getCTWPlayer(player);
                GamePlayer gp = game.getGamePlayer(player);

                // Sumar estadísticas
                gp.addCoins(plugin.getCm().getCoinsCapture());
                gp.addCaptured();
                String cs = String.valueOf(plugin.getCm().getGCoinsCapture());
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&a&lCAPTURED! &8+&6"+cs+" coins"));

                ctw.setXp(ctw.getXp() + plugin.getCm().getXpCapture());
                if(Utils.isScrimEnabled() && Utils.isSaveStats()){
                    ctw.addCoins(plugin.getCm().getGCoinsCapture());
                    ctw.addWoolCaptured();
                }

                // Mensajes y títulos
                team.sendMessage(plugin.getLang().get("messages.placeTeam").replaceAll("<player>", c + player.getName()).replaceAll("<place>", c + plugin.getLang().get("scoreboards.wools.captured")));


                if (!team.getCaptured().contains(c)) {
                    plugin.getRankedManager().rewardAction(game, player,
                            io.github.Leonardo0013YT.UltraCTW.managers.RankedProgress.Action.CAPTURE);
                }
                team.getCaptured().add(c); // Marcar la lana como capturada

                team.sendTitle(plugin.getLang().get("titles.captured.title").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured"))
                                .replaceAll("<color>", c + "")
                                .replaceAll("<player>", c+ player.getName()),

                        plugin.getLang().get("titles.captured.subtitle").replaceAll("<player>", c+player.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 30, 10);



                // Mensajes para otros equipos
                game.getTeams().values().stream()
                        .filter(t -> t.getId() != team.getId())
                        .forEach(t -> {
                            t.sendMessage(plugin.getLang().get("messages.capturedWool").replaceAll("<player>", c +player.getName()).replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")));


                            t.sendTitle(plugin.getLang().get("titles.otherCaptured.title").replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured"))
                                            .replaceAll("<player>", c+player.getName())
                                            .replaceAll("<name>", team.getName())
                                            .replaceAll("<color>", c+ ""),

                                    plugin.getLang().get("titles.otherCaptured.subtitle")
                                            .replaceAll("<player>", c+player.getName())
                                            .replaceAll("<wool>", c + plugin.getLang().get("scoreboards.wools.captured")), 0, 30, 10);
                        });

                // Sonido de captura
                team.playSound(plugin.getCm().getCaptured(), 1.0f, 1.0f);

                // Verificar si el equipo ganó
                if (team.checkWools()) {
                    game.win(team);
                }
                //AGREGUE ESTO, SI NO SIRVE, ELIMINAR NADA MPAS.
                removeFromProgress(team, XMaterial.matchXMaterial(item));
            }
        }
    }
/*
    private void removeFromProgress(Player p, ItemStack item, Team team, XMaterial xMaterial) {
        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
            if (!p.getInventory().containsAtLeast(item, 1)) {
                ChatColor c = Utils.getColorByXMaterial(xMaterial);
                if (team.getInProgress().containsKey(c)) {
                    team.getInProgress().get(c).remove(p.getUniqueId());
                }
            }
        }, 1L);
    }
*/


    /*
    private void removeFromProgress(Team team, XMaterial xMaterial) {
        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {
            ChatColor c = Utils.getColorByXMaterial(xMaterial);
                team.getInProgress().get(c).clear();
        }, 1L);
    }
*/



    private void removeFromProgress(Team team, XMaterial xMaterial) {

        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> {

            ChatColor c = Utils.getColorByXMaterial(xMaterial);

            if (!team.getInProgress().containsKey(c)) return;

            List<UUID> players = new ArrayList<>(team.getInProgress().get(c));

            for (UUID uuid : players) {

                Player player = Bukkit.getPlayer(uuid);

                if (player == null || !player.isOnline()) continue;

                // Quitar esta lana del progreso
                team.getInProgress().get(c).remove(uuid);

                // Buscar otras lanas restantes
                List<ChatColor> remaining = new ArrayList<>(team.getInProgress().keySet().stream()
                        .filter(color -> team.getInProgress().get(color).contains(uuid))
                        .collect(Collectors.toList()));

                // Si ya no tiene lanas -> quitar casco

                // Actualizar casco
                if (remaining.isEmpty()) {

                    setCapturedHelmet(player,
                            plugin.getGm().getGameByPlayer(player)
                                    .getTeamPlayer(player)
                                    .getColor());

                } else {

                    ChatColor next = remaining.get(0);

                    setWoolHelmet(player, getWoolData(next));
                }

// ACTUALIZAR NAMETAG
                String prefix = NametagEdit.getApi().getNametag(player).getPrefix();

                StringBuilder suffixBuilder = new StringBuilder();

                for (ChatColor color : remaining) {
                    suffixBuilder.append(color).append("⬛");
                }

                NametagEdit.getApi().setNametag(player, prefix, suffixBuilder.toString());





                /*
                if (remaining.isEmpty()) {

                    setCapturedHelmet(player, plugin.getGm().getGameByPlayer(player).getTeamPlayer(player).getColor());

                } else {

                    // Poner la otra lana restante
                    ChatColor next = remaining.get(0);

                    setWoolHelmet(player, getWoolData(next));
                }
                */
            }

        }, 1L);
    }





    private void setWoolHelmet(Player p, short data) {

        ItemStack helmet = new ItemStack(Material.WOOL, 1, data);

        ItemMeta meta = helmet.getItemMeta();
        //meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        helmet.setItemMeta(meta);

        p.getInventory().setHelmet(helmet);
    }

    private short getWoolData(ChatColor color) {

        switch (color) {
            case BLACK: return 15;
            case DARK_BLUE: return 11;
            case DARK_GREEN: return 13;
            case DARK_AQUA: return 9;
            case DARK_RED: return 14;
            case DARK_PURPLE: return 10;
            case GOLD: return 1;
            case GRAY: return 7;
            case DARK_GRAY: return 8;
            case BLUE: return 11;
            case GREEN: return 5;
            case AQUA: return 6;
            case RED: return 14;
            case LIGHT_PURPLE: return 6;
            case YELLOW: return 4;
            case WHITE: return 0;
            default: return 0;
        }
    }

    private void setCapturedHelmet(Player p, ChatColor color) {

        ItemStack helmet = new ItemStack(Material.LEATHER_HELMET);
        Color helmetColor;

        LeatherArmorMeta meta = (LeatherArmorMeta) helmet.getItemMeta();
        if(p.hasPermission("ctw.vip")){
        switch (color){
            case RED:
                helmetColor = Color.ORANGE;
                break;
            case BLUE:
                helmetColor = Color.PURPLE;
                break;
            default:
                helmetColor = Color.GRAY;
                break;
        }
        }else{
            switch (color){
                case RED:
                    helmetColor = Color.fromRGB(224,123,0) ;
                    break;
                case BLUE:
                    helmetColor = Color.fromRGB(144,0,224) ;
                    break;
                default:
                    helmetColor = Color.GRAY;
                    break;
            }
        }
        meta.setColor(helmetColor);

        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        helmet.setItemMeta(meta);

        p.getInventory().setHelmet(helmet);
    }
}
