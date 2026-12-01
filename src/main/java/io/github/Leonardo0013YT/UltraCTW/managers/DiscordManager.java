package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import lombok.Getter;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.VoiceChannel;
import net.dv8tion.jda.api.events.ReadyEvent;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceJoinEvent;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceLeaveEvent;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceMoveEvent;
import net.dv8tion.jda.api.events.interaction.SlashCommandEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import javax.security.auth.login.LoginException;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class DiscordManager extends ListenerAdapter {

    private final UltraCTW plugin;
    private JDA jda;
    private final Map<String, UUID> linkCodes = new ConcurrentHashMap<>();
    private final Map<String, Long> linkCodeExpiry = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public DiscordManager(UltraCTW plugin) {
        this.plugin = plugin;
    }

    private File rankedFile() {
        return new File(plugin.getDataFolder(), "ranked.yml");
    }

    private FileConfiguration rankedConfig() {
        return YamlConfiguration.loadConfiguration(rankedFile());
    }

    public boolean isEnabled() {
        return rankedConfig().getBoolean("discord.enabled", false);
    }

    public void start() {
        shutdown();
        if (!isEnabled()) return;
        FileConfiguration cfg = rankedConfig();
        String token = cfg.getString("discord.botToken", "");
        if (isBlank(token) || "PUT_YOUR_BOT_TOKEN_HERE".equals(token)) {
            plugin.sendLogMessage("§c[Ranked] Discord botToken no configurado.");
            return;
        }
        try {
            jda = JDABuilder.createDefault(token)
                    .enableIntents(GatewayIntent.GUILD_VOICE_STATES, GatewayIntent.GUILD_MEMBERS)
                    .addEventListeners(this)
                    .build();
            plugin.sendLogMessage("§a[Ranked] Discord bot iniciado.");
        } catch (LoginException e) {
            plugin.sendLogMessage("§c[Ranked] No se pudo iniciar el bot de Discord: " + e.getMessage());
        } catch (Exception e) {
            plugin.sendLogMessage("§c[Ranked] Error iniciando Discord: " + e.getMessage());
        }
    }

    public void shutdown() {
        if (jda != null) {
            try {
                jda.shutdownNow();
            } catch (Exception ignored) {
            }
            jda = null;
        }
    }

    @Override
    public void onReady(ReadyEvent event) {
        try {
            FileConfiguration cfg = rankedConfig();
            String guildId = cfg.getString("discord.guildId", "");
            if (!isBlank(guildId) && !"GUILD_ID".equals(guildId)) {
                Guild guild = event.getJDA().getGuildById(guildId);
                if (guild != null) {
                    guild.upsertCommand("link", "Vincula tu cuenta de Minecraft con Discord")
                            .addOption(OptionType.STRING, "codigo", "Código generado en Minecraft con /link", true)
                            .queue();
                }
            } else {
                event.getJDA().upsertCommand("link", "Vincula tu cuenta de Minecraft con Discord")
                        .addOption(OptionType.STRING, "codigo", "Código generado en Minecraft con /link", true)
                        .queue();
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onSlashCommand(SlashCommandEvent event) {
        if (!"link".equalsIgnoreCase(event.getName())) return;
        String code = event.getOption("codigo") != null ? event.getOption("codigo").getAsString() : null;
        if (isBlank(code)) {
            event.reply("Debes ingresar un código. Usa `/link <codigo>`").setEphemeral(true).queue();
            return;
        }
        code = code.trim().toUpperCase();
        UUID uuid = consumeLinkCode(code);
        if (uuid == null) {
            event.reply("Código inválido o expirado. Genera uno nuevo en Minecraft con `/link`.").setEphemeral(true).queue();
            return;
        }
        linkPlayer(uuid, event.getUser().getId());
        String mcName = Bukkit.getOfflinePlayer(uuid).getName();
        event.reply("✅ Cuenta vinculada correctamente con Minecraft: **" + (mcName != null ? mcName : uuid.toString()) + "**").setEphemeral(true).queue();
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) {
            p.sendMessage(plugin.getLang().get(p, "ranked.discordLinked").replace("<discord>", event.getUser().getAsTag()));
        }
    }

    public String createLinkCode(UUID uuid) {
        cleanupExpiredCodes();
        String code;
        do {
            int n = 100000 + random.nextInt(900000);
            code = String.valueOf(n);
        } while (linkCodes.containsKey(code));
        linkCodes.put(code, uuid);
        linkCodeExpiry.put(code, System.currentTimeMillis() + 10 * 60 * 1000L);
        return code;
    }

    private UUID consumeLinkCode(String code) {
        cleanupExpiredCodes();
        Long exp = linkCodeExpiry.get(code);
        if (exp == null || exp < System.currentTimeMillis()) {
            linkCodes.remove(code);
            linkCodeExpiry.remove(code);
            return null;
        }
        linkCodeExpiry.remove(code);
        return linkCodes.remove(code);
    }

    private void cleanupExpiredCodes() {
        long now = System.currentTimeMillis();
        for (String k : linkCodeExpiry.keySet().toArray(new String[0])) {
            Long exp = linkCodeExpiry.get(k);
            if (exp == null || exp < now) {
                linkCodeExpiry.remove(k);
                linkCodes.remove(k);
            }
        }
    }

    @Override
    public void onGuildVoiceJoin(GuildVoiceJoinEvent event) {
        handleVoiceJoin(event.getChannelJoined() != null ? event.getChannelJoined().getId() : null, event.getMember());
    }

    @Override
    public void onGuildVoiceMove(GuildVoiceMoveEvent event) {
        handleVoiceLeave(event.getChannelLeft() != null ? event.getChannelLeft().getId() : null, event.getMember());
        handleVoiceJoin(event.getChannelJoined() != null ? event.getChannelJoined().getId() : null, event.getMember());
    }

    @Override
    public void onGuildVoiceLeave(GuildVoiceLeaveEvent event) {
        handleVoiceLeave(event.getChannelLeft() != null ? event.getChannelLeft().getId() : null, event.getMember());
    }

    private void handleVoiceLeave(String leftChannelId, Member member) {
        if (leftChannelId == null || member == null || member.getUser().isBot()) return;
        FileConfiguration cfg = rankedConfig();
        String queueChannelId = cfg.getString("discord.queueChannelId", "");
        if (isBlank(queueChannelId) || !queueChannelId.equals(leftChannelId)) return;
        UUID uuid = getLinkedUUID(member.getId());
        if (uuid == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) return;
            if (plugin.getRankedManager() == null) return;
            if (plugin.getRankedManager().isInQueue(uuid)) {
                plugin.getRankedManager().leaveQueue(p);
            }
        });
    }

    private void handleVoiceJoin(String joinedChannelId, Member member) {
        if (joinedChannelId == null || member == null || member.getUser().isBot()) return;
        FileConfiguration cfg = rankedConfig();
        String queueChannelId = cfg.getString("discord.queueChannelId", "");
        if (isBlank(queueChannelId) || !queueChannelId.equals(joinedChannelId)) return;
        UUID uuid = getLinkedUUID(member.getId());
        if (uuid == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) return;
            if (plugin.getRankedManager() == null) return;
            if (!plugin.getRankedManager().isInQueue(uuid)) {
                plugin.getRankedManager().joinQueue(p);
            }
        });
    }

    public UUID getLinkedUUID(String discordId) {
        if (plugin.getDb() == null || discordId == null) return null;
        return plugin.getDb().getUUIDByDiscordLink(discordId);
    }

    public void linkPlayer(UUID uuid, String discordId) {
        if (plugin.getDb() == null || uuid == null || discordId == null) return;
        plugin.getDb().setDiscordLink(uuid, discordId);
    }

    public void sendQueueJoin(String playerName, int current, int max) {
        sendAnnouncement("**Ranked Queue:** " + playerName + " se unió a la cola (" + current + "/" + max + ").");
    }

    public void sendAnnouncement(String message) {
        if (!isEnabled()) return;
        FileConfiguration cfg = rankedConfig();
        String channelId = cfg.getString("discord.announcementsChannelId", "");
        if (isBlank(channelId) || channelId.equals("TEXT_CHANNEL_ID")) return;
        if (jda != null) {
            try {
                net.dv8tion.jda.api.entities.TextChannel ch = jda.getTextChannelById(channelId);
                if (ch != null) {
                    ch.sendMessage(message).queue();
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        String token = cfg.getString("discord.botToken", "");
        if (!isBlank(token) && !"PUT_YOUR_BOT_TOKEN_HERE".equals(token)) {
            sendChannelMessage(token, channelId, message);
        }
    }

    public void moveToWaitingRoom(UUID uuid) {
        moveToChannel(uuid, "discord.waitingRoomChannelId");
    }

    public void moveToQueueChannel(UUID uuid) {
        moveToChannel(uuid, "discord.queueChannelId");
    }

    private void moveToChannel(UUID uuid, String channelPath) {
        if (!isEnabled()) return;
        FileConfiguration cfg = rankedConfig();
        String guildId = cfg.getString("discord.guildId", "");
        String channelId = cfg.getString(channelPath, "");
        String discordId = plugin.getDb() != null ? plugin.getDb().getDiscordLink(uuid) : null;
        if (isBlank(guildId) || "GUILD_ID".equals(guildId)) return;
        if (isBlank(channelId) || channelId.contains("CHANNEL_ID")) return;
        if (isBlank(discordId)) return;

        if (jda != null) {
            try {
                Guild guild = jda.getGuildById(guildId);
                VoiceChannel vc = jda.getVoiceChannelById(channelId);
                if (guild != null && vc != null) {
                    guild.moveVoiceMember(guild.retrieveMemberById(discordId).complete(), vc).queue();
                    return;
                }
            } catch (Exception ignored) {
            }
        }

        String token = cfg.getString("discord.botToken", "");
        if (!isBlank(token) && !"PUT_YOUR_BOT_TOKEN_HERE".equals(token)) {
            patchGuildMemberChannel(token, guildId, discordId, channelId);
        }
    }

    private void sendChannelMessage(String token, String channelId, String content) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://discord.com/api/v10/channels/" + channelId + "/messages").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bot " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            String json = "{\"content\":\"" + escapeJson(content) + "\"}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            if (code >= 400 && conn.getErrorStream() != null) conn.getErrorStream().close();
            else if (conn.getInputStream() != null) conn.getInputStream().close();
            conn.disconnect();
        } catch (Exception ignored) {
        }
    }

    private void patchGuildMemberChannel(String token, String guildId, String discordId, String channelId) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://discord.com/api/v10/guilds/" + guildId + "/members/" + discordId).openConnection();
            conn.setRequestMethod("PATCH");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bot " + token);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            String json = "{\"channel_id\":\"" + escapeJson(channelId) + "\"}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            if (code >= 400 && conn.getErrorStream() != null) conn.getErrorStream().close();
            else if (conn.getInputStream() != null) conn.getInputStream().close();
            conn.disconnect();
        } catch (Exception ignored) {
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}