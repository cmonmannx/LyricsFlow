package dev.lyricsflow.app.sky;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.lyricsflow.app.Core;
import dev.lyricsflow.app.config.Config;
import dev.lyricsflow.app.config.Storage;
import dev.lyricsflow.util.Device;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;

public final class SkyImage {
    public static final String RECOMMENDED = "4096 x 2048";
    private static final Identifier ID = Identifier.fromNamespaceAndPath("lyricsflow", "sky_picture");
    private static final RenderPipeline PIC_PIPE = RenderPipeline.builder()
        .withLocation(Identifier.fromNamespaceAndPath("lyricsflow", "pipeline/sky_picture"))
        .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
        .withUniform("Projection", UniformType.UNIFORM_BUFFER)
        .withVertexShader(Identifier.fromNamespaceAndPath("minecraft", "core/position_tex_color"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("minecraft", "core/position_tex_color"))
        .withSampler("Sampler0")
        .withBlend(BlendFunction.TRANSLUCENT)
        .withDepthWrite(false)
        .withCull(false)
        .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS)
        .build();
    private static RenderType picType;
    private static int picState;
    private static final int MAX_W = 4096;
    private static final int MAX_H = 2048;
    private static String loadedName;
    private static boolean ready;
    private static String error = "";
    private static int imgW;
    private static int imgH;
    private static final Map<String, Identifier> THUMBS = new ConcurrentHashMap<>();
    private static final Map<String, int[]> DECODED = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
    private static final ExecutorService THUMB_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LyricsFlow sky previews");
        t.setDaemon(true);
        return t;
    });
    private static final int TW = 160;
    private static final int TH = 80;
    private static List<String> cached = List.of();
    private static long cachedAt;

    private static RenderType type() {
        if (picState == 0) {
            try {
                picState = RenderSystem.getDevice().precompilePipeline(PIC_PIPE).isValid() ? 1 : -1;
                if (picState == 1) {
                    picType = RenderType.create("lyricsflow_sky_picture", RenderSetup.builder(PIC_PIPE).withTexture("Sampler0", ID).createRenderSetup());
                }
            } catch (Throwable e) {
                picState = -1;
                Core.LOG.warn("[LyricsFlow] sky-picture pipeline unavailable, using the old sky draw", e);
            }
        }

        return picState == 1 ? picType : null;
    }

    private SkyImage() {
    }

    public static Path dir() {
        return Storage.dir().resolve("sky");
    }

    public static List<String> files() {
        try {
            Files.createDirectories(dir());

            try (Stream<Path> s = Files.list(dir())) {
                return s.filter(x$0 -> Files.isRegularFile(x$0)).map(p -> p.getFileName().toString()).filter(n -> {
                    String l = n.toLowerCase(Locale.ROOT);
                    return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg");
                }).sorted().toList();
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    public static String error() {
        return error;
    }

    public static String size() {
        return ready ? imgW + " x " + imgH : "";
    }

    public static Identifier thumb(String name) {
        Identifier id = THUMBS.get(name);
        if (id != null) {
            return id;
        }

        int[] px = DECODED.remove(name);
        if (px == null) {
            if (LOADING.add(name)) {
                THUMB_EXEC.execute(() -> {
                    try {
                        int[] wh = new int[2];
                        int[] all = decode(name, wh);
                        if (all == null) {
                            return;
                        }

                        DECODED.put(name, resample(all, wh[0], wh[1], 160, 80));
                    } catch (Throwable var3x) {
                    }
                });
            }

            return null;
        } else {
            NativeImage ni = new NativeImage(160, 80, false);

            for (int y = 0; y < 80; y++) {
                for (int x = 0; x < 160; x++) {
                    ni.setPixel(x, y, px[y * 160 + x]);
                }
            }

            id = Identifier.fromNamespaceAndPath("lyricsflow", "sky_thumb/" + Integer.toHexString(name.hashCode()));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "lyricsflow sky preview", ni));
            THUMBS.put(name, id);
            return id;
        }
    }

    public static void reload() {
        for (Identifier id : THUMBS.values()) {
            Minecraft.getInstance().getTextureManager().release(id);
        }

        THUMBS.clear();
        LOADING.clear();
        cachedAt = 0L;
        loadedName = null;
        ready = false;
    }

    public static void openFolder() {
        try {
            Files.createDirectories(dir());
            Util.getPlatform().openPath(dir());
        } catch (Exception var1) {
        }
    }

    private static String chosen() {
        Config c = Core.cfg();
        long now = System.currentTimeMillis();
        if (now - cachedAt > 3000L) {
            cached = files();
            cachedAt = now;
        }

        List<String> all = cached;
        if (all.isEmpty()) {
            return null;
        } else {
            return c.skyImageFile != null && all.contains(c.skyImageFile) ? c.skyImageFile : all.get(0);
        }
    }

    public static boolean active() {
        Config c = Core.cfg();
        if (!c.skyImage) {
            return false;
        }

        String name = chosen();
        if (name == null) {
            error = "none";
            return false;
        }

        if (!name.equals(loadedName)) {
            load(name);
        }

        return ready;
    }

    private static void load(String name) {
        loadedName = name;
        ready = false;
        error = "";

        try {
            int[] wh = new int[2];
            int[] px = decode(name, wh);
            if (px == null) {
                error = "format";
                return;
            }

            int w = wh[0];
            int h = wh[1];
            int tw = Device.MOBILE ? Math.min(1024, w) : Math.max(2048, Math.min(4096, w));
            int th = tw / 2;
            int[] out = resample(px, w, h, tw, th);
            int[] var12 = null;
            NativeImage ni = new NativeImage(tw, th, false);

            for (int y = 0; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    ni.setPixel(x, y, out[y * tw + x]);
                }
            }

            Minecraft.getInstance().getTextureManager().register(ID, new DynamicTexture(() -> "lyricsflow sky picture", ni));
            imgW = w;
            imgH = h;
            ready = true;
        } catch (Throwable e) {
            error = "read";
            Core.LOG.warn("[LyricsFlow] Could not load the sky picture {}", name, e);
        }
    }

    static void draw(MultiBufferSource buffers, Matrix4f base, double dist, float alpha, float brightness) {
        if (ready && !(alpha < 0.01F)) {
            RenderType skybox = type();
            boolean clean = skybox != null;
            VertexConsumer vc = buffers.getBuffer(clean ? skybox : RenderTypes.text(ID));
            int b = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, brightness)));
            int col = Math.round(255.0F * Math.min(1.0F, alpha)) << 24 | b << 16 | b << 8 | b;
            int na = 64;
            int ne = 32;

            for (int j = 0; j < ne; j++) {
                double e0 = -90.0 + 180.0 * j / ne;
                double e1 = -90.0 + 180.0 * (j + 1) / ne;
                float v0 = (float)(0.5 - e0 / 180.0);
                float v1 = (float)(0.5 - e1 / 180.0);

                for (int i = 0; i < na; i++) {
                    double a0 = 360.0 * i / na;
                    double a1 = 360.0 * (i + 1) / na;
                    float u0 = (float)i / na;
                    float u1 = (float)(i + 1) / na;
                    float[] p00 = p(a0, e0, dist);
                    float[] p10 = p(a1, e0, dist);
                    float[] p11 = p(a1, e1, dist);
                    float[] p01 = p(a0, e1, dist);
                    v(vc, base, p01, u0, v1, col);
                    v(vc, base, p11, u1, v1, col);
                    v(vc, base, p10, u1, v0, col);
                    v(vc, base, p00, u0, v0, col);
                    if (!clean) {
                        v(vc, base, p00, u0, v0, col);
                        v(vc, base, p10, u1, v0, col);
                        v(vc, base, p11, u1, v1, col);
                        v(vc, base, p01, u0, v1, col);
                    }
                }
            }
        }
    }

    private static float[] p(double azDeg, double elDeg, double d) {
        double a = Math.toRadians(azDeg);
        double e = Math.toRadians(elDeg);
        double ce = Math.cos(e);
        return new float[]{(float)(-Math.sin(a) * ce * d), (float)(Math.sin(e) * d), (float)(Math.cos(a) * ce * d)};
    }

    private static void v(VertexConsumer vc, Matrix4f m, float[] p, float u, float v, int col) {
        vc.addVertex(m, p[0], p[1], p[2]).setColor(col).setUv(u, v).setLight(15728880);
    }

    private static int[] decode(String name, int[] wh) {
        try {
            BufferedImage src = ImageIO.read(dir().resolve(name).toFile());
            if (src != null) {
                wh[0] = src.getWidth();
                wh[1] = src.getHeight();
                return src.getRGB(0, 0, wh[0], wh[1], null, 0, wh[0]);
            }
        } catch (Throwable var11) {
        }

        try (
            InputStream in = Files.newInputStream(dir().resolve(name));
            NativeImage n = NativeImage.read(in);
        ) {
            int w = n.getWidth();
            int h = n.getHeight();
            int[] px = new int[w * h];

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    px[y * w + x] = n.getPixel(x, y);
                }
            }

            wh[0] = w;
            wh[1] = h;
            return px;
        } catch (Throwable e) {
            return null;
        }
    }

    private static int[] resample(int[] px, int w, int h, int tw, int th) {
        int[] out = new int[tw * th];
        int step = Math.max(1, Math.min(w / tw, h / th));

        for (int y = 0; y < th; y++) {
            double sy = Math.max(0.0, (y + 0.5) * h / th - 0.5);

            for (int x = 0; x < tw; x++) {
                double sx = Math.max(0.0, (x + 0.5) * w / tw - 0.5);
                if (step < 3) {
                    int x0 = Math.min(w - 1, (int)sx);
                    int x1 = Math.min(w - 1, x0 + 1);
                    int y0 = Math.min(h - 1, (int)sy);
                    int y1 = Math.min(h - 1, y0 + 1);
                    double fx = sx - x0;
                    double fy = sy - y0;
                    out[y * tw + x] = 0xFF000000 | mix(mix(px[y0 * w + x0], px[y0 * w + x1], fx), mix(px[y1 * w + x0], px[y1 * w + x1], fx), fy);
                } else {
                    int x0 = Math.min(w - step, Math.max(0, (int)sx - step / 2));
                    int y0 = Math.min(h - step, Math.max(0, (int)sy - step / 2));
                    long r = 0L;
                    long g = 0L;
                    long b = 0L;

                    for (int yy = 0; yy < step; yy++) {
                        for (int xx = 0; xx < step; xx++) {
                            int c = px[(y0 + yy) * w + x0 + xx];
                            r += c >> 16 & 0xFF;
                            g += c >> 8 & 0xFF;
                            b += c & 0xFF;
                        }
                    }

                    int n = step * step;
                    out[y * tw + x] = 0xFF000000 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
                }
            }
        }

        return out;
    }

    private static int mix(int a, int b, double t) {
        int r = 0;

        for (int sh = 0; sh <= 16; sh += 8) {
            int ca = a >> sh & 0xFF;
            int cb = b >> sh & 0xFF;
            r |= ((int)Math.round(ca + (cb - ca) * t) & 0xFF) << sh;
        }

        return r;
    }
}
