package dev.lyricsflow.fx;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Prizma aurası "tüm vücut": üçüncü şahısta kendi karakterimiz, eldeki eşyayla aynı desen
 * shader'ıyla (prism_body.fsh) çizilir. Ayarlar küçük bir dokuyla (Sampler3) shader'a gider.
 */
public final class PrismBody {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(LyricsFlow.id("pipeline/prism_body"))
        .withFragmentShader(LyricsFlow.id("core/prism_body"))
        .withSampler("Sampler1")
        .withSampler("Sampler3")
        .withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withShaderDefine("PER_FACE_LIGHTING")
        .withCull(false)
        .build();
    private static final Identifier PARAMS = LyricsFlow.id("prism_body_params");
    private static final Map<Identifier, RenderType> TYPES = new HashMap<>();
    private static DynamicTexture params;
    private static int lastHash;
    private static Boolean valid;

    private PrismBody() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean active() {
        LFConfig cfg = c();
        return cfg.prismOn && cfg.prismBody;
    }

    /** Kendi karakterimizin derisi için desenli çizim türü; shader derlenemezse null. */
    public static RenderType type(Identifier skin) {
        if (valid == null) {
            try {
                valid = com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid();
            } catch (RuntimeException e) {
                valid = false;
            }

            if (!valid) {
                LyricsFlow.LOG.warn("[LyricsFlow] Prizma gövde shader'ı derlenemedi; karakter normal çizilecek");
            }
        }

        if (!valid) {
            return null;
        }

        update();
        return TYPES.computeIfAbsent(skin, id -> RenderType.create(
            "lyricsflow_prism_body",
            RenderSetup.builder(PIPELINE)
                .withTexture("Sampler0", id)
                .withTexture("Sampler3", PARAMS)
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .createRenderSetup()
        ));
    }

    /** Ayar dokusunu yalnızca bir şey değiştiğinde yeniden yükler. */
    private static void update() {
        LFConfig cfg = c();
        int style = Mth.clamp(cfg.prismStyle, 0, Prism.STYLES.length - 1);
        int speed = Math.round(Mth.clamp(cfg.prismSpeed, 0.0F, 3.0F) / 3.0F * 255.0F);
        int strength = Math.round(Mth.clamp(cfg.prismStrength, 0.2F, 1.0F) * 255.0F);
        int bright = Math.round(Mth.clamp(cfg.prismBrightness, 0.2F, 1.5F) / 1.5F * 255.0F);
        int hash = ((style * 31 + speed) * 31 + strength) * 31 + bright;
        hash = (hash * 31 + cfg.prismColorA) * 31 + cfg.prismColorB;
        if (params == null) {
            params = new DynamicTexture(() -> "LyricsFlow prism body", 4, 1, false);
            Minecraft.getInstance().getTextureManager().register(PARAMS, params);
            lastHash = ~hash;
        }

        if (hash == lastHash) {
            return;
        }

        lastHash = hash;
        NativeImage img = params.getPixels();
        img.setPixel(0, 0, bright << 24 | style << 16 | speed << 8 | strength);
        img.setPixel(1, 0, 0xFF000000 | cfg.prismColorA & 0xFFFFFF);
        img.setPixel(2, 0, 0xFF000000 | cfg.prismColorB & 0xFFFFFF);
        img.setPixel(3, 0, 0xFFFFFFFF);
        params.upload();
    }
}
