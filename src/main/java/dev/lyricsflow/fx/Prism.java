package dev.lyricsflow.fx;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.BufferUtils;

/**
 * Prizma aurası (Anubis Titans'tan): birinci şahısta eller ve tutulan eşya ayrı bir hedefe çizilir,
 * sonra seçilen desenle yeniden boyanıp ekrana eklenir. Üçüncü şahıs karakter için bkz. PrismBody.
 */
public final class Prism {
    /** Desenler; sıra prism_aura.fsh içindeki numaralarla aynı. */
    public static final String[] STYLES = {
        "rainbow", "icy", "fire", "galaxy", "ocean", "toxic", "sunset", "neon", "aurora", "lava",
        "holo", "candy", "gold", "matrix", "checker", "two", "single", "rings", "plasma", "tiger"
    };
    private static final RenderPipeline AURA = RenderPipeline.builder()
        .withLocation(LyricsFlow.id("pipeline/prism_aura"))
        .withVertexShader("core/screenquad")
        .withFragmentShader(LyricsFlow.id("core/prism_aura"))
        .withSampler("CaptureSampler")
        .withSampler("HaloSampler")
        .withUniform("PrismConfig", UniformType.UNIFORM_BUFFER)
        .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
        .withColorWrite(true, false)
        .withDepthWrite(false)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
        .build();
    private static final RenderPipeline SPREAD = RenderPipeline.builder()
        .withLocation(LyricsFlow.id("pipeline/prism_spread"))
        .withVertexShader("core/screenquad")
        .withFragmentShader(LyricsFlow.id("core/prism_spread"))
        .withSampler("InSampler")
        .withUniform("PrismSpread", UniformType.UNIFORM_BUFFER)
        .withoutBlend()
        .withDepthWrite(false)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
        .build();
    private static final long START = System.nanoTime();
    private static final int USAGE = GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST;

    private static Boolean valid;
    private static boolean capturing;
    private static TextureTarget hand;
    private static TextureTarget across;
    private static TextureTarget down;
    private static GpuBuffer config;
    private static GpuBuffer acrossConfig;
    private static GpuBuffer downConfig;
    private static ByteBuffer data;
    private static ByteBuffer spreadData;

    private Prism() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    private static boolean ready(GpuDevice device) {
        if (valid == null) {
            try {
                valid = device.precompilePipeline(AURA).isValid() && device.precompilePipeline(SPREAD).isValid();
            } catch (RuntimeException e) {
                valid = false;
            }

            if (!valid) {
                LyricsFlow.LOG.warn("[LyricsFlow] Prizma aurası shader'ı derlenemedi; eller normal çizilecek");
            }
        }

        return valid;
    }

    /** Ellerin çizimini kendi hedefimize yönlendirir. Yönlendirdiyse true. */
    public static boolean begin() {
        if (!c().prismOn || capturing || RenderSystem.outputColorTextureOverride != null || RenderSystem.outputDepthTextureOverride != null) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (mc.level == null || mc.gameRenderer.isPanoramicMode() || main.getColorTexture() == null || main.width <= 0 || main.height <= 0) {
            return false;
        }

        GpuDevice device = RenderSystem.getDevice();
        if (!ready(device)) {
            return false;
        }

        if (hand == null) {
            hand = new TextureTarget("LyricsFlow prism", main.width, main.height, true);
            config = device.createBuffer(() -> "LyricsFlow prism config", USAGE, 48L);
            acrossConfig = device.createBuffer(() -> "LyricsFlow prism across", USAGE, 16L);
            downConfig = device.createBuffer(() -> "LyricsFlow prism down", USAGE, 16L);
            data = BufferUtils.createByteBuffer(48);
            spreadData = BufferUtils.createByteBuffer(16);
        } else if (hand.width != main.width || hand.height != main.height) {
            hand.resize(main.width, main.height);
        }

        device.createCommandEncoder().clearColorAndDepthTextures(hand.getColorTexture(), 0, hand.getDepthTexture(), 1.0);
        RenderSystem.outputColorTextureOverride = hand.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = hand.getDepthTextureView();
        capturing = true;
        return true;
    }

    /** Yönlendirmeyi kapatır; çizim tamamlandıysa deseni ekrana ekler. */
    public static void end(boolean drawn) {
        if (!capturing) {
            return;
        }

        capturing = false;
        RenderSystem.outputColorTextureOverride = null;
        RenderSystem.outputDepthTextureOverride = null;
        if (drawn) {
            compose();
        }
    }

    private static void compose() {
        LFConfig cfg = c();
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        float scale = Math.max(1.0F, main.height / 1080.0F);
        GpuTextureView halo = spread(encoder, hand.getColorTextureView(), hand.width, hand.height, 9.0F * scale);
        float time = (float)((System.nanoTime() - START) * 1.0E-9 % 3600.0);
        int a = cfg.prismColorA;
        int b = cfg.prismColorB;
        data.putFloat(0, time);
        data.putFloat(4, Mth.clamp(cfg.prismBrightness, 0.2F, 1.5F));
        data.putFloat(8, Mth.clamp(cfg.prismGlow, 0.0F, 1.0F));
        data.putFloat(12, Mth.clamp(cfg.prismStrength, 0.2F, 1.0F));
        data.putFloat(16, (a >> 16 & 0xFF) / 255.0F);
        data.putFloat(20, (a >> 8 & 0xFF) / 255.0F);
        data.putFloat(24, (a & 0xFF) / 255.0F);
        data.putFloat(28, Mth.clamp(cfg.prismStyle, 0, STYLES.length - 1));
        data.putFloat(32, (b >> 16 & 0xFF) / 255.0F);
        data.putFloat(36, (b >> 8 & 0xFF) / 255.0F);
        data.putFloat(40, (b & 0xFF) / 255.0F);
        data.putFloat(44, Mth.clamp(cfg.prismSpeed, 0.0F, 3.0F));
        encoder.writeToBuffer(config.slice(), data);
        try (RenderPass pass = encoder.createRenderPass(() -> "LyricsFlow prism", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(AURA);
            pass.setUniform("PrismConfig", config.slice());
            pass.bindTexture("CaptureSampler", hand.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture("HaloSampler", halo, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }

    private static GpuTextureView spread(CommandEncoder encoder, GpuTextureView source, int width, int height, float reachPx) {
        int w = Math.max(1, (width + 1) / 2);
        int h = Math.max(1, (height + 1) / 2);
        if (across == null) {
            across = new TextureTarget("LyricsFlow prism across", w, h, false);
            down = new TextureTarget("LyricsFlow prism down", w, h, false);
        } else if (across.width != w || across.height != h) {
            across.resize(w, h);
            down.resize(w, h);
        }

        float step = Math.max(0.75F, reachPx / 6.0F);
        run(encoder, source, across, acrossConfig, step / width, 0.0F);
        run(encoder, across.getColorTextureView(), down, downConfig, 0.0F, step / height);
        return down.getColorTextureView();
    }

    private static void run(CommandEncoder encoder, GpuTextureView from, TextureTarget into, GpuBuffer buf, float du, float dv) {
        spreadData.putFloat(0, du);
        spreadData.putFloat(4, dv);
        encoder.writeToBuffer(buf.slice(), spreadData);
        try (RenderPass pass = encoder.createRenderPass(() -> "LyricsFlow prism spread", into.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(SPREAD);
            pass.setUniform("PrismSpread", buf.slice());
            pass.bindTexture("InSampler", from, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }
}
