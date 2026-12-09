package io.github.Leonardo0013YT.UltraCTW.managers;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.bukkit.entity.Player;
import org.json.JSONObject;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RankedSkinCard {
    static final String FILE_NAME = "equipos-ranked.png";
    private static final String STEVE = "1a4af718455d4aab528e7a61f86fa25e6a369d1768dcb13f7df319a713eb810b";
    private static final Pattern TEXTURE = Pattern.compile("https?://textures\\.minecraft\\.net/texture/([a-fA-F0-9]{32,64})");
    private static final int COLUMNS = 8, CELL_WIDTH = 108, CELL_HEIGHT = 76;
    private final Map<String, BufferedImage> faces = Collections.synchronizedMap(
            new LinkedHashMap<String, BufferedImage>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
                    return size() > 128;
                }
            });

    static final class Avatar {
        final String name;
        final String texture;

        Avatar(String name, Player player) {
            this.name = name;
            this.texture = skinTexture(player);
        }
    }

    // Read the Bukkit profile on the server thread before generating the image asynchronously.
    private static String skinTexture(Player player) {
        if (player == null) return STEVE;
        try {
            GameProfile profile = (GameProfile) player.getClass().getMethod("getProfile").invoke(player);
            for (Property property : profile.getProperties().get("textures")) {
                String decoded = new String(Base64.getDecoder().decode(property.getValue()), StandardCharsets.UTF_8);
                String url = new JSONObject(decoded).getJSONObject("textures").getJSONObject("SKIN").getString("url");
                Matcher matcher = TEXTURE.matcher(url);
                if (matcher.matches()) return matcher.group(1);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Profiles without a usable skin use Steve.
        }
        return STEVE;
    }

    byte[] render(Map<String, List<Avatar>> teams) throws IOException {
        if (teams.isEmpty()) return null;
        int columns = 1;
        int height = 12;
        for (List<Avatar> avatars : teams.values()) {
            columns = Math.max(columns, Math.min(avatars.size(), COLUMNS));
            height += 36 + ((avatars.size() + COLUMNS - 1) / COLUMNS) * CELL_HEIGHT;
        }
        BufferedImage card = new BufferedImage(Math.max(260, columns * CELL_WIDTH + 24), height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = card.createGraphics();
        long deadline = System.nanoTime() + 6_000_000_000L;
        BufferedImage steve = face(STEVE, deadline);
        try {
            graphics.setColor(new Color(0x24262B));
            graphics.fillRect(0, 0, card.getWidth(), height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int y = 12;
            for (Map.Entry<String, List<Avatar>> team : teams.entrySet()) {
                graphics.setColor(Color.WHITE);
                graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                drawLabel(graphics, team.getKey(), 12, y + 19, card.getWidth() - 24);
                y += 30;
                List<Avatar> avatars = team.getValue();
                for (int index = 0; index < avatars.size(); index++) {
                    Avatar avatar = avatars.get(index);
                    int x = 12 + (index % COLUMNS) * CELL_WIDTH;
                    int row = y + (index / COLUMNS) * CELL_HEIGHT;
                    BufferedImage face = STEVE.equals(avatar.texture) ? steve : face(avatar.texture, deadline);
                    if (face == null) face = steve;
                    if (face == null) {
                        graphics.setColor(new Color(0x536075));
                        graphics.fillRect(x + 30, row, 48, 48);
                        graphics.setColor(Color.WHITE);
                        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
                        graphics.drawString("?", x + 48, row + 32);
                    } else {
                        graphics.drawImage(face, x + 30, row, 48, 48, null);
                    }
                    graphics.setColor(Color.WHITE);
                    graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
                    drawLabel(graphics, avatar.name, x + 3, row + 64, CELL_WIDTH - 6);
                }
                y += 6 + ((avatars.size() + COLUMNS - 1) / COLUMNS) * CELL_HEIGHT;
            }
        } finally {
            graphics.dispose();
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(card, "png", output);
        return output.toByteArray();
    }

    private void drawLabel(Graphics2D graphics, String label, int x, int y, int width) {
        int length = label.length();
        while (length > 0 && graphics.getFontMetrics().stringWidth(label.substring(0, length)) > width - 8) length--;
        graphics.drawString(length == label.length() ? label : label.substring(0, length) + "…", x, y);
    }

    private BufferedImage face(String texture, long deadline) {
        BufferedImage cached = faces.get(texture);
        if (cached != null) return cached;
        if (System.nanoTime() >= deadline) return null;
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL("https://textures.minecraft.net/texture/" + texture).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(1200);
            connection.setReadTimeout(1200);
            if (connection.getResponseCode() != 200) return null;
            try (InputStream input = connection.getInputStream()) {
                BufferedImage skin = ImageIO.read(input);
                if (skin == null || skin.getWidth() != 64 || (skin.getHeight() != 32 && skin.getHeight() != 64)) return null;
                BufferedImage face = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = face.createGraphics();
                try {
                    graphics.drawImage(skin.getSubimage(8, 8, 8, 8), 0, 0, null);
                    graphics.drawImage(skin.getSubimage(40, 8, 8, 8), 0, 0, null);
                } finally {
                    graphics.dispose();
                }
                faces.put(texture, face);
                return face;
            }
        } catch (IOException ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
