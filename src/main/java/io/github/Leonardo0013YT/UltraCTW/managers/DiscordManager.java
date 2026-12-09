package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import lombok.Getter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Category;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.TextChannel;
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
import org.json.JSONArray;
import org.json.JSONObject;

import javax.security.auth.login.LoginException;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class DiscordManager extends ListenerAdapter {
    private final RankedSkinCard skinCards = new RankedSkinCard();

    private final UltraCTW plugin;
    private JDA jda;
    private final Set<String> temporaryVoiceChannels = ConcurrentHashMap.newKeySet();
    private final Set<String> placingVoiceMembers = ConcurrentHashMap.newKeySet();
    private final Set<String> deletingVoiceChannels = ConcurrentHashMap.newKeySet();
    private volatile Object teamVoiceMatch;
    private final Map<String, UUID> linkCodes = new ConcurrentHashMap<>();
    private final Map<String, Long> linkCodeExpiry = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public DiscordManager(UltraCTW plugin) {
        this.plugin = plugin;
        temporaryVoiceChannels.addAll(YamlConfiguration.loadConfiguration(temporaryVoiceFile()).getStringList("channels"));
    }

    private File temporaryVoiceFile() {
        return new File(plugin.getDataFolder(), "ranked-voice-channels.yml");
    }

    private synchronized void trackVoiceChannel(String id, boolean tracked) {
        boolean changed = tracked ? temporaryVoiceChannels.add(id) : temporaryVoiceChannels.remove(id);
        if (!changed) return;
        YamlConfiguration data = new YamlConfiguration();
        data.set("channels", new ArrayList<>(temporaryVoiceChannels));
        try {
            data.save(temporaryVoiceFile());
        } catch (IOException error) {
            plugin.getLogger().warning("[Ranked] No se pudo guardar la lista de canales temporales.");
        }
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
        endTeamVoiceMatch();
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
                    for (String id : temporaryVoiceChannels) {
                        VoiceChannel channel = guild.getVoiceChannelById(id);
                        if (channel != null) deleteEmptyTeamChannel(channel);
                    }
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
        deleteEmptyTeamChannel(event.getChannelLeft());
        handleVoiceLeave(event.getChannelLeft() != null ? event.getChannelLeft().getId() : null, event.getMember());
        handleVoiceJoin(event.getChannelJoined() != null ? event.getChannelJoined().getId() : null, event.getMember());
    }

    @Override
    public void onGuildVoiceLeave(GuildVoiceLeaveEvent event) {
        deleteEmptyTeamChannel(event.getChannelLeft());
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
            if (plugin.getRankedManager().getQueue().contains(uuid)) {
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
        sendAnnouncements(Collections.emptyList(), Collections.singletonList(message), null);
    }

    public void sendMatchAnnouncement(String title, boolean finished, String map, String description,
                                      Map<String, List<String>> sections, Map<String, List<RankedSkinCard.Avatar>> avatars) {
        if (!isEnabled()) return;
        String image = matchImage(rankedConfig(), map);
        List<MessageEmbed.Field> fields = new ArrayList<>();
        List<String> text = new ArrayList<>();
        text.add("**" + title + "**");
        text.add(description);
        sections.forEach((heading, rows) -> {
            text.add("**" + heading + "**");
            text.addAll(rows);
            List<String> values = splitAnnouncement(rows, 1024);
            for (int index = 0; index < values.size(); index++) {
                String name = index == 0 ? heading : heading + " (cont.)";
                if (name.length() > 256) name = name.substring(0, 256);
                fields.add(new MessageEmbed.Field(name, values.get(index), !"Capitanes".equals(heading)));
            }
        });
        List<MessageEmbed> embeds = new ArrayList<>();
        for (int offset = 0; offset < Math.max(1, fields.size()); offset += 4) {
            EmbedBuilder embed = new EmbedBuilder()
                    .setTitle(offset == 0 ? title : title + " (cont.)")
                    .setColor(finished ? 0xE74C3C : 0x2ECC71)
                    .setDescription(description.length() > 700 ? description.substring(0, 700) : description);
            if (offset == 0 && image != null) embed.setThumbnail(image);
            for (int index = offset; index < Math.min(offset + 4, fields.size()); index++) {
                embed.addField(fields.get(index));
            }
            embeds.add(embed.build());
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            byte[] card = null;
            try {
                card = skinCards.render(avatars);
            } catch (IOException | RuntimeException | LinkageError ignored) {
                // A rendering failure should not prevent the match announcement.
            }
            sendAnnouncements(embeds, text, card);
        });
    }

    private void sendAnnouncements(List<MessageEmbed> embeds, List<String> lines, byte[] card) {
        FileConfiguration cfg = rankedConfig();
        if (!cfg.getBoolean("discord.enabled", false)) return;
        String channelId = cfg.getString("discord.announcementsChannelId", "");
        if (isBlank(channelId) || channelId.equals("TEXT_CHANNEL_ID")) return;
        List<String> messages = splitAnnouncement(lines, 1900);
        TextChannel channel = jda == null ? null : jda.getTextChannelById(channelId);
        if (channel != null) {
            if (!embeds.isEmpty() && channel.getGuild().getSelfMember().hasPermission(channel, Permission.MESSAGE_EMBED_LINKS)) {
                boolean canAttach = channel.getGuild().getSelfMember().hasPermission(channel, Permission.MESSAGE_ATTACH_FILES);
                for (int index = 0; index < embeds.size(); index++) {
                    MessageEmbed embed = embeds.get(index);
                    if (index == 0 && canAttach && card != null) {
                        channel.sendMessageEmbeds(withSkinCard(embed)).addFile(card, RankedSkinCard.FILE_NAME)
                                .queue(null, failure -> channel.sendMessageEmbeds(embed).queue());
                    } else {
                        channel.sendMessageEmbeds(embed).queue();
                    }
                }
            } else {
                for (String message : messages) channel.sendMessage(message).allowedMentions(Collections.emptyList()).queue();
            }
            return;
        }
        String token = cfg.getString("discord.botToken", "");
        if (isBlank(token) || "PUT_YOUR_BOT_TOKEN_HERE".equals(token)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            if (!embeds.isEmpty()) {
                for (int index = 0; index < embeds.size(); index++) {
                    MessageEmbed original = embeds.get(index);
                    boolean attach = index == 0 && card != null;
                    JSONObject embed = new JSONObject((attach ? withSkinCard(original) : original).toData().toString());
                    JSONObject payload = announcementPayload().put("embeds", new JSONArray().put(embed));
                    int status = sendChannelMessage(token, channelId, payload, attach ? card : null);
                    if (attach && (status == 400 || status == 403 || status == 413)) {
                        payload.put("embeds", new JSONArray().put(new JSONObject(original.toData().toString())));
                        status = sendChannelMessage(token, channelId, payload, null);
                    }
                    if (index == 0 && (status == 403 || status == 400)) break;
                    if (index == embeds.size() - 1) return;
                }
            }
            for (String message : messages) sendChannelMessage(token, channelId, textPayload(message), null);
        });
    }

    private MessageEmbed withSkinCard(MessageEmbed embed) {
        return new EmbedBuilder(embed).setImage("attachment://" + RankedSkinCard.FILE_NAME).build();
    }

    private List<String> splitAnnouncement(List<String> lines, int limit) {
        List<String> messages = new ArrayList<>();
        StringBuilder chunk = new StringBuilder();
        for (String line : lines) {
            if (chunk.length() > 0 && chunk.length() + line.length() + 1 > limit) {
                messages.add(chunk.toString());
                chunk.setLength(0);
            }
            if (chunk.length() > 0) chunk.append('\n');
            chunk.append(line.length() > limit ? line.substring(0, limit - 1) + "\u2026" : line);
        }
        if (chunk.length() > 0) messages.add(chunk.toString());
        return messages;
    }

    private String matchImage(FileConfiguration cfg, String map) {
        org.bukkit.configuration.ConfigurationSection images = cfg.getConfigurationSection("discord.mapImages");
        String configured = images == null ? null : images.getString(map);
        String image = validImageUrl(configured);
        return image == null ? validImageUrl(cfg.getString("discord.defaultMapImage")) : image;
    }

    private String validImageUrl(String value) {
        if (isBlank(value)) return null;
        try {
            URI url = URI.create(value.trim());
            if (url.getHost() != null && ("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme()))
                    && url.getUserInfo() == null && url.toASCIIString().length() <= 2000) {
                return url.toASCIIString();
            }
        } catch (IllegalArgumentException ignored) {
            // Invalid image URLs are omitted from the embed.
        }
        return null;
    }

    private JSONObject announcementPayload() {
        return new JSONObject().put("allowed_mentions", new JSONObject().put("parse", new JSONArray()));
    }

    private JSONObject textPayload(String message) {
        return announcementPayload().put("content", message);
    }

    public void moveToWaitingRoom(UUID uuid) {
        moveToChannel(uuid, "discord.waitingRoomChannelId");
    }

    public void startTeamVoiceMatch(Map<Team, List<UUID>> teams) {
        JDA client = jda;
        if (client == null) return;
        FileConfiguration config = rankedConfig();
        String guildId = config.getString("discord.guildId", "");
        if (!config.getBoolean("discord.enabled", false) || !guildId.matches("[0-9]+")) return;
        Guild guild = client.getGuildById(guildId);
        if (guild == null) return;

        String categoryId = config.getString("discord.teamVoiceCategoryId", "");
        Category category = categoryId.matches("[0-9]+") ? guild.getCategoryById(categoryId) : null;
        if (category == null) {
            String queueId = config.getString("discord.queueChannelId", "");
            VoiceChannel queue = queueId.matches("[0-9]+") ? guild.getVoiceChannelById(queueId) : null;
            if (queue != null) category = queue.getParent();
        }

        Object match = new Object();
        teamVoiceMatch = match;
        for (Map.Entry<Team, List<UUID>> entry : teams.entrySet()) {
            String name = "Ranked · " + org.bukkit.ChatColor.stripColor(entry.getKey().getName()).trim();
            if (name.length() > 100) name = name.substring(0, 100);
            List<String> discordIds = new ArrayList<>();
            for (UUID uuid : entry.getValue()) {
                String id = plugin.getDb().getDiscordLink(uuid);
                if (id != null && id.matches("[0-9]+")) discordIds.add(id);
            }
            try {
                guild.createVoiceChannel(name, category)
                        .queue(channel -> placeTeamMembers(channel, discordIds, match),
                                error -> plugin.getLogger().warning("[Ranked] Discord no pudo crear un canal de equipo: " + error.getMessage()));
            } catch (RuntimeException error) {
                plugin.getLogger().warning("[Ranked] Discord no pudo crear un canal de equipo: " + error.getMessage());
            }
        }
    }

    public void endTeamVoiceMatch() {
        teamVoiceMatch = null;
    }

    private void placeTeamMembers(VoiceChannel channel, List<String> discordIds, Object match) {
        String id = channel.getId();
        placingVoiceMembers.add(id);
        trackVoiceChannel(id, true);
        List<CompletableFuture<?>> moves = new ArrayList<>();
        for (String discordId : discordIds) {
            if (teamVoiceMatch != match) break;
            Member member = channel.getGuild().getMemberById(discordId);
            if (member == null || member.getVoiceState() == null || !member.getVoiceState().inVoiceChannel()) continue;
            try {
                moves.add(channel.getGuild().moveVoiceMember(member, channel).submit());
            } catch (RuntimeException error) {
                plugin.getLogger().warning("[Ranked] Discord no pudo mover a un jugador al canal de su equipo.");
            }
        }
        CompletableFuture.allOf(moves.toArray(new CompletableFuture<?>[0])).whenComplete((result, error) -> {
            if (error != null) plugin.getLogger().warning("[Ranked] Discord no pudo completar todos los movimientos de voz.");
            if (!plugin.isEnabled()) {
                placingVoiceMembers.remove(id);
                return;
            }
            // Allow the gateway cache to receive the initial voice updates before checking for emptiness.
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                placingVoiceMembers.remove(id);
                deleteEmptyTeamChannel(channel);
            }, 60L);
        });
    }

    private void deleteEmptyTeamChannel(VoiceChannel channel) {
        if (channel == null) return;
        String id = channel.getId();
        if (!temporaryVoiceChannels.contains(id) || placingVoiceMembers.contains(id)
                || !channel.getMembers().isEmpty() || !deletingVoiceChannels.add(id)) return;
        try {
            channel.delete().queue(result -> {
                trackVoiceChannel(id, false);
                deletingVoiceChannels.remove(id);
            }, error -> {
                deletingVoiceChannels.remove(id);
                plugin.getLogger().warning("[Ranked] Discord no pudo eliminar un canal temporal vacío.");
            });
        } catch (RuntimeException error) {
            deletingVoiceChannels.remove(id);
            plugin.getLogger().warning("[Ranked] Discord no pudo eliminar un canal temporal vacío.");
        }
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

    private int sendChannelMessage(String token, String channelId, JSONObject payload, byte[] card) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL("https://discord.com/api/v10/channels/" + channelId + "/messages").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bot " + token);
            String boundary = "ranked-" + UUID.randomUUID();
            conn.setRequestProperty("Content-Type", card == null ? "application/json" : "multipart/form-data; boundary=" + boundary);
            try (OutputStream os = conn.getOutputStream()) {
                if (card == null) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                } else {
                    String header = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"payload_json\"\r\n"
                            + "Content-Type: application/json\r\n\r\n" + payload
                            + "\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"files[0]\"; filename=\""
                            + RankedSkinCard.FILE_NAME + "\"\r\nContent-Type: image/png\r\n\r\n";
                    os.write(header.getBytes(StandardCharsets.UTF_8));
                    os.write(card);
                    os.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                }
            }
            int code = conn.getResponseCode();
            if (code >= 400 && conn.getErrorStream() != null) conn.getErrorStream().close();
            else if (conn.getInputStream() != null) conn.getInputStream().close();
            conn.disconnect();
            return code;
        } catch (Exception ignored) {
            return -1;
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
