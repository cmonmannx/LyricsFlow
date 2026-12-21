package dev.lyricsflow.app.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lyricsflow.app.Core;
import dev.lyricsflow.app.config.Storage;
import dev.lyricsflow.app.sky.LiveSky;
import dev.lyricsflow.app.sky.SkyPainter;
import dev.lyricsflow.app.sky.SkyPreset;
import dev.lyricsflow.app.sky.SkyTextures;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class SkyThumbs {
    public static final int TW = 288;
    public static final int TH = 162;
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Core-Thumbs");
        t.setDaemon(true);
        t.setPriority(1);
        return t;
    });
    private static final Map<String, String> SHOWN = new HashMap<>();
    private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
    private static final ConcurrentLinkedQueue<SkyThumbs.Done> DONE = new ConcurrentLinkedQueue<>();
    private static final int CACHE_VER = 14;
    private static long lastUpload = 0L;

    private SkyThumbs() {
    }

    private static float[] look(String kind) {
        return switch (kind) {
            case "SYNTHWAVE" -> new float[]{180.0F, 11.0F};
            case "BLACK_HOLE" -> new float[]{165.0F, 22.0F};
            case "MIDNIGHT", "BLOOD_MOON" -> new float[]{200.0F, 22.0F};
            case "GOLDEN_HOUR" -> new float[]{200.0F, 12.0F};
            case "COSMOS" -> new float[]{60.0F, 28.0F};
            case "DEEP_SEA" -> new float[]{40.0F, 32.0F};
            case "SAKURA" -> new float[]{60.0F, 12.0F};
            case "COTTON_CANDY" -> new float[]{120.0F, 26.0F};
            case "NEBULA" -> new float[]{40.0F, 26.0F};
            case "NEON_CITY" -> new float[]{60.0F, 16.0F};
            case "FROST" -> new float[]{210.0F, 24.0F};
            case "PULSAR" -> new float[]{30.0F, 34.0F};
            case "PRISM", "MATRIX", "INFERNO", "AQUARELL" -> new float[]{60.0F, 24.0F};
            case "RIFT" -> new float[]{40.0F, 30.0F};
            case "SUPERNOVA" -> new float[]{200.0F, 28.0F};
            case "WARP" -> new float[]{0.0F, 14.0F};
            case "SILK" -> new float[]{60.0F, 30.0F};
            case "ECLIPSE" -> new float[]{160.0F, 22.0F};
            case "VORTEX" -> new float[]{0.0F, 55.0F};
            case "PLASMA" -> new float[]{30.0F, 22.0F};
            case "KALEIDO" -> new float[]{0.0F, 60.0F};
            case "HOLOGRID" -> new float[]{60.0F, 25.0F};
            case "TWIN_SUNS" -> new float[]{210.0F, 10.0F};
            case "CRYSTAL" -> new float[]{60.0F, 30.0F};
            case "FIREWORKS" -> new float[]{120.0F, 35.0F};
            case "SATURN" -> new float[]{70.0F, 30.0F};
            case "BIOLUME" -> new float[]{60.0F, 25.0F};
            case "METEOR" -> new float[]{300.0F, 45.0F};
            case "EARTHRISE" -> new float[]{150.0F, 18.0F};
            case "RAINBOW" -> new float[]{200.0F, 18.0F};
            case "STAR_TRAILS" -> new float[]{0.0F, 40.0F};
            case "MOONS" -> new float[]{210.0F, 26.0F};
            case "COMET" -> new float[]{140.0F, 42.0F};
            case "TUNNEL" -> new float[]{0.0F, 62.0F};
            case "DREAM" -> new float[]{60.0F, 25.0F};
            case "CONSTELLATION" -> new float[]{60.0F, 30.0F};
            case "RED_GIANT" -> new float[]{190.0F, 14.0F};
            case "PIXEL" -> new float[]{180.0F, 16.0F};
            case "OPAL" -> new float[]{60.0F, 30.0F};
            case "SUNDOG" -> new float[]{200.0F, 18.0F};
            default -> new float[]{150.0F, 20.0F};
        };
    }

    public static boolean draw(GuiGraphics g, SkyPreset p, int x, int y, int w, int h, float alpha) {
        if (p.painted()) {
            Identifier img = Identifier.fromNamespaceAndPath("lyricsflow", "textures/gui/skythumbs/" + p.name().toLowerCase(Locale.ROOT) + ".png");
            g.blit(RenderPipelines.GUI_TEXTURED, img, x, y, 0.0F, 0.0F, w, h, w, h, Gfx.argb(16777215, alpha));
            return true;
        }

        upload();
        SkyPainter.Spec s = SkyTextures.spec(p);
        String key = SkyTextures.key(s);
        String shown = SHOWN.get(p.name());
        if (!key.equals(shown)) {
            request(p, s, key);
        }

        if (shown == null) {
            return false;
        }

        Identifier id = id(p);
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, w, h, w, h, Gfx.argb(16777215, alpha));
        return true;
    }

    public static Identifier texture(SkyPreset p) {
        upload();
        SkyPainter.Spec s = SkyTextures.spec(p);
        String key = SkyTextures.key(s);
        String shown = SHOWN.get(p.name());
        if (!key.equals(shown)) {
            request(p, s, key);
        }

        return shown == null ? null : id(p);
    }

    private static Path cacheFile(String key) {
        try {
            return Storage.dir().resolve("thumbs").resolve("v12_" + Integer.toHexString(key.hashCode()) + "_288.png");
        } catch (Throwable var2) {
            return null;
        }
    }

    private static Identifier id(SkyPreset p) {
        return Identifier.fromNamespaceAndPath("lyricsflow", "thumb/" + p.name().toLowerCase(Locale.ROOT));
    }

    private static void request(SkyPreset p, SkyPainter.Spec s, String key) {
        if (QUEUED.add(key)) {
            EXEC.execute(() -> {
                try {
                    Path file = cacheFile(key);
                    if (file != null && Files.isRegularFile(file)) {
                        DONE.add(new SkyThumbs.Done(p.name(), key, NativeImage.read(Files.readAllBytes(file))));
                        return;
                    }

                    float[] lk = look(s.kind());
                    int[] px = new LiveSky().view(p, s.a1(), s.a2(), 12.0, 288, 162, lk[0], -lk[1], 78.0F);
                    BufferedImage img = new BufferedImage(288, 162, 2);
                    img.setRGB(0, 0, 288, 162, px, 0, 288);
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    ImageIO.write(img, "png", out);
                    byte[] png = out.toByteArray();
                    if (file != null) {
                        try {
                            Files.createDirectories(file.getParent());
                            Files.write(file, png);
                        } catch (Exception var10) {
                        }
                    }

                    DONE.add(new SkyThumbs.Done(p.name(), key, NativeImage.read(png)));
                } catch (Throwable var11) {
                    Core.LOG.debug("Himmel-Vorschau fehlgeschlagen", var11);
                }
            });
        }
    }

    private static void upload() {
        long frame = System.nanoTime() / 5000000L;
        if (frame != lastUpload) {
            SkyThumbs.Done d = DONE.poll();
            if (d != null) {
                lastUpload = frame;

                try {
                    SkyPreset p = SkyPreset.valueOf(d.name());
                    Minecraft.getInstance().getTextureManager().register(id(p), new DynamicTexture(() -> "lyricsflow_thumb_" + d.name(), d.img()));
                    SHOWN.put(d.name(), d.key());
                } catch (Throwable var4) {
                    d.img().close();
                }

                QUEUED.remove(d.key());
            }
        }
    }

    private record Done(String name, String key, NativeImage img) {
    }
}
