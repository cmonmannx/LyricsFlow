package dev.lyricsflow.fx;

import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;

/** Görsel ayarlar: tam aydınlık, hasar kamerası, alçak/renkli ateş, totem animasyonu ve totem parçacıkları. */
public final class Visuals {
    /** Ateş renk seçenekleri (0 = doğal renk). */
    public static final int[] FIRE_COLORS = new int[]{0xFF3B30, 0xFF2D95, 0xFFE14A, 0x3BFF6A, 0x2EE6FF, 0x3D7BFF, 0xB04BFF};
    /** Soğuk renkler ruh ateşinin üstüne boyanır (turuncunun üstüne mavi çamur gibi görünür). */
    public static final net.minecraft.client.resources.model.Material SOUL_FIRE_0 = net.minecraft.client.renderer.Sheets.BLOCKS_MAPPER.defaultNamespaceApply("soul_fire_0");
    public static final net.minecraft.client.resources.model.Material SOUL_FIRE_1 = net.minecraft.client.renderer.Sheets.BLOCKS_MAPPER.defaultNamespaceApply("soul_fire_1");
    /** Totem parçacığı biçimleri. */
    public static final String[] TOTEM_STYLES = new String[]{"vanilla", "color", "rainbow", "flame", "soul", "hearts", "sparkle", "cherry", "none"};
    public static final int STYLE_VANILLA = 0;
    public static final int STYLE_COLOR = 1;
    public static final int STYLE_RAINBOW = 2;
    public static final int STYLE_NONE = 8;

    private Visuals() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean fullBright() {
        return c().fullBright;
    }

    public static boolean noHurtCam() {
        return c().noHurtCam;
    }

    /** Ekrandaki ateşin ne kadar aşağı ineceği (blok cinsinden, 0 = yerinde). */
    public static float fireDrop() {
        return c().lowFire ? 0.5F * Mth.clamp(c().lowFireAmount, 0.0F, 1.0F) : 0.0F;
    }

    /** Yerdeki ateşin boy oranı (1 = normal). */
    public static float fireBlockScale() {
        return c().lowFire ? 1.0F - 0.85F * Mth.clamp(c().lowFireAmount, 0.0F, 1.0F) : 1.0F;
    }

    private static long refreshAt = -1L;

    /** Yerdeki ateşi etkileyen bir ayar değişti: kısa bir beklemeden sonra dünya yeniden çizilir (kaydırırken her adımda değil). */
    public static void fireChanged() {
        refreshAt = System.currentTimeMillis() + 250L;
    }

    public static void tick(Minecraft mc) {
        rainTick(mc);
        if (refreshAt > 0L && System.currentTimeMillis() >= refreshAt) {
            refreshAt = -1L;
            fireColorChanged();
        }
    }

    /** Ateş rengi (RGB) ya da 0: doğal renk. */
    public static int fireTint() {
        return c().fireColor & 0xFFFFFF;
    }

    /** Seçili renk soğuk mu (mavi kırmızıdan baskın): o zaman ruh ateşi dokusu kullanılır. */
    public static boolean coolFire() {
        int t = fireTint();
        return t != 0 && (t & 255) > (t >> 16 & 255);
    }

    /** Ateş malzemesi: soğuk renkte ruh ateşi. */
    public static net.minecraft.client.resources.model.Material fireMaterial(net.minecraft.client.resources.model.Material m) {
        if (!coolFire()) {
            return m;
        } else if (m == net.minecraft.client.resources.model.ModelBakery.FIRE_0) {
            return SOUL_FIRE_0;
        } else {
            return m == net.minecraft.client.resources.model.ModelBakery.FIRE_1 ? SOUL_FIRE_1 : m;
        }
    }

    /** Yerdeki ateş bloklarının rengi (ateş modellerindeki renk dizini 0); seçili değilse beyaz = doğal renk. */
    public static void init() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(Visuals::tick);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, index) -> {
            int t = fireTint();
            return t != 0 ? t : 0xFFFFFF;
        }, net.minecraft.world.level.block.Blocks.FIRE);
    }

    /** Ateş rengi değişince yerdeki ateşler yeniden çizilsin. */
    public static void fireColorChanged() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.levelRenderer != null) {
            mc.levelRenderer.allChanged();
        }
    }

    /** Yağmur renk seçenekleri (0 = doğal). */
    public static final int[] RAIN_COLORS = new int[]{0x4FA8FF, 0x9BE7FF, 0xB04BFF, 0xFF2D95, 0xFF3B30, 0xFFE14A, 0x3BFF6A, 0xFFFFFF};

    public static boolean hideRain() {
        return c().hideRain;
    }

    public static boolean realisticRain() {
        return c().realisticRain && !c().hideRain;
    }

    /** Yağmur sütununun rengi (vanilla beyaz+saydamlık); gerçekçi yağmurda daha saydam. */
    public static int rainColumnColor(int argb) {
        int tint = c().rainColor & 0xFFFFFF;
        int alpha = argb >>> 24;
        if (realisticRain()) {
            alpha = Math.round(alpha * 0.6F);
        }

        return alpha << 24 | (tint != 0 ? tint : argb & 0xFFFFFF);
    }

    /** Gerçekçi yağmur: yağmur sütunları daha hızlı akar. */
    public static float rainSpeed() {
        return realisticRain() ? 1.7F : 1.0F;
    }

    /** Gerçekçi yağmur: havada düşen damlalar ve yerde daha çok sıçrama. */
    private static void rainTick(Minecraft mc) {
        if (!realisticRain() || mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }

        net.minecraft.client.multiplayer.ClientLevel level = mc.level;
        float rain = level.getRainLevel(1.0F);
        if (rain < 0.2F || mc.options.particles().get() == net.minecraft.server.level.ParticleStatus.MINIMAL) {
            return;
        }

        net.minecraft.util.RandomSource r = level.getRandom();
        net.minecraft.world.phys.Vec3 cam = mc.gameRenderer.getMainCamera().position();
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        int drops = Math.round(28 * rain);
        int splashes = Math.round(40 * rain);
        for (int i = 0; i < drops + splashes; i++) {
            double x = cam.x + (r.nextDouble() - 0.5) * 24.0;
            double z = cam.z + (r.nextDouble() - 0.5) * 24.0;
            pos.set(x, cam.y, z);
            int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
            if (Math.abs(ground - cam.y) > 24.0) {
                continue;
            }

            pos.setY(ground);
            if (level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel()) != net.minecraft.world.level.biome.Biome.Precipitation.RAIN) {
                continue;
            }

            if (i < drops) {
                double y = Math.max(ground + 0.5, cam.y + (r.nextDouble() * 9.0 - 2.0));
                level.addParticle(net.minecraft.core.particles.ParticleTypes.FALLING_WATER, x, y, z, 0.0, 0.0, 0.0);
            } else {
                level.addParticle(net.minecraft.core.particles.ParticleTypes.RAIN, x, ground + 0.05, z, 0.0, 0.0, 0.0);
            }
        }
    }

    public static float totemScale() {
        return Mth.clamp(c().totemScale, 0.0F, 2.0F);
    }

    public static int totemStyle() {
        int s = c().totemStyle;
        return s >= 0 && s < TOTEM_STYLES.length ? s : 0;
    }

    /** Totem patlamasında yayılacak parçacık (vanilla parçacığı rengi ayrıca boyanır). */
    public static ParticleOptions totemParticle(ParticleOptions vanilla) {
        return switch (totemStyle()) {
            case 3 -> ParticleTypes.FLAME;
            case 4 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 5 -> ParticleTypes.HEART;
            case 6 -> ParticleTypes.END_ROD;
            case 7 -> ParticleTypes.CHERRY_LEAVES;
            default -> vanilla;
        };
    }

    /** Kalp ve kiraz parçacıkları hıza uymuyor; onları varlığın çevresine kendimiz saçarız. */
    public static boolean totemBurst() {
        int s = totemStyle();
        return s == 5 || s == 7;
    }

    public static void burst(net.minecraft.world.entity.Entity e, int count) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        net.minecraft.util.RandomSource r = e.getRandom();
        boolean hearts = totemStyle() == 5;
        int n = Math.max(4, Math.round((hearts ? 18 : 45) * Mth.clamp(c().totemAmount, 0.1F, 4.0F)));
        double cx = e.getX();
        double cy = e.getY() + e.getBbHeight() * 0.5;
        double cz = e.getZ();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = 0.6 + r.nextDouble() * (hearts ? 1.0 : 1.6);
            double x = cx + Math.cos(a) * d;
            double z = cz + Math.sin(a) * d;
            double y = hearts ? cy + (r.nextDouble() - 0.4) * 1.8 : e.getY() + e.getBbHeight() + 0.3 + r.nextDouble() * 1.4;
            mc.level.addParticle(hearts ? ParticleTypes.HEART : ParticleTypes.CHERRY_LEAVES, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    public static int totemCount(int vanilla) {
        return Math.max(1, Math.round(vanilla * Mth.clamp(c().totemAmount, 0.1F, 4.0F)));
    }

    /** Totem parçacığının rengi (r,g,b 0..1) ya da null: dokunma. */
    public static float[] totemParticleColor(float rnd1, float rnd2) {
        int style = totemStyle();
        if (style == STYLE_COLOR) {
            int col = c().totemColor & 0xFFFFFF;
            float shade = 0.8F + rnd1 * 0.2F;
            return new float[]{(col >> 16 & 255) / 255.0F * shade, (col >> 8 & 255) / 255.0F * shade, (col & 255) / 255.0F * shade};
        } else if (style == STYLE_RAINBOW) {
            int col = Mth.hsvToRgb(rnd2, 0.75F, 1.0F);
            return new float[]{(col >> 16 & 255) / 255.0F, (col >> 8 & 255) / 255.0F, (col & 255) / 255.0F};
        }

        return null;
    }
}
