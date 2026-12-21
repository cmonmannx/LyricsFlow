package dev.lyricsflow.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.util.Http;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Mini karakterler: oyuncunun omzunda oturan ya da yanında yürüyen küçük oyuncu figürleri.
 * Skin, Minecraft kullanıcı adından Mojang'dan indirilir (diskte önbelleklenir); hazır adlar ve
 * kullanıcının yazdığı ad desteklenir.
 */
public final class Buddies {
    /** Kozmetik kimliği → Minecraft kullanıcı adı. */
    public static final String[][] PRESETS = {
        {"buddy_dream", "Dream"},
        {"buddy_technoblade", "Technoblade"},
        {"buddy_tommyinnit", "TommyInnit"},
        {"buddy_georgenotfound", "GeorgeNotFound"},
        {"buddy_sapnap", "Sapnap"},
        {"buddy_notch", "Notch"},
        {"buddy_herobrine", "MHF_Herobrine"},
        {"buddy_steve", "MHF_Steve"}
    };
    public static final String CUSTOM = "buddy_custom";
    public static final String LEGACY = "kuz3y_wqq";
    private static final Identifier KUZ3Y = LyricsFlow.id("textures/cosmetic/kuz3y_wqq.png");
    /** lazzyq: kuz3y gibi hazır skinli; her zaman sol omuzda oturur. */
    public static final String LAZZYQ_ID = "lazzyq";
    private static final Identifier LAZZYQ = LyricsFlow.id("textures/cosmetic/lazzyq.png");
    private static final float BASE = 0.32F;
    private static final long CACHE_MS = 3L * 24L * 3600L * 1000L;

    /** side: +1 sağ, -1 sol. size: 1 = normal. */
    public record Spec(String name, boolean walk, int side, float size) {
    }

    public static final class Skin {
        Identifier tex;
        boolean slim;
        /** 0 yeni, 1 yükleniyor, 2 hazır. */
        int state;
        int tries;
        long nextTry;

        public Identifier tex() {
            return this.state == 2 ? this.tex : null;
        }

        public boolean slim() {
            return this.slim;
        }
    }

    private static final class Walker {
        double x;
        double y;
        double z;
        float yaw;
        double phase;
        float speed;
        long lastNs;
        boolean init;
        double waveAt = -100.0;
        double gx;
        double gy;
        double gz;
        double gFrom;
        long groundNs;
    }

    private static final Map<String, Skin> SKINS = new HashMap<>();
    private static final Map<Long, Walker> WALKERS = new HashMap<>();
    private static final Map<Long, PlayerModel> SEATED = new HashMap<>();
    private static PlayerModel wide;
    private static PlayerModel slim;

    private Buddies() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean isBuddy(String id) {
        return id != null && (id.equals(LEGACY) || id.equals(LAZZYQ_ID) || id.startsWith("buddy_") || id.startsWith("bud_"));
    }

    public static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{2,16}");
    }

    /** Kendi kozmetik yuvasındaki kimliğin kullanıcı adı; yoksa null. */
    public static String nameOf(String id) {
        if (LEGACY.equals(id)) {
            return LEGACY;
        }

        if (LAZZYQ_ID.equals(id)) {
            return LAZZYQ_ID;
        }

        if (CUSTOM.equals(id)) {
            String n = c().buddyName == null ? "" : c().buddyName.trim();
            return validName(n) ? n : null;
        }

        for (String[] p : PRESETS) {
            if (p[0].equals(id)) {
                return p[1];
            }
        }

        return null;
    }

    /** Bir kozmetik kimliğini (kendi yuvandaki ya da başkasından gelen) mini karakter ayarına çevirir. */
    public static Spec spec(String id, boolean own) {
        if (id == null) {
            return null;
        }

        if (id.startsWith("bud_")) {
            // ağdan gelen biçim: bud_<w|s><r|l><yüzde>_<ad>
            int cut = id.indexOf('_', 4);
            if (cut < 6 || cut + 1 >= id.length()) {
                return null;
            }

            String o = id.substring(4, cut);
            String name = id.substring(cut + 1);
            if (!validName(name)) {
                return null;
            }

            try {
                float size = Mth.clamp(Integer.parseInt(o.substring(2)) / 100.0F, 0.6F, 1.6F);
                return new Spec(name, o.charAt(0) == 'w', o.charAt(1) == 'l' ? -1 : 1, size);
            } catch (RuntimeException e) {
                return null;
            }
        }

        String name = nameOf(id);
        if (name == null) {
            return null;
        }

        if (LAZZYQ_ID.equals(id)) {
            return new Spec(LAZZYQ_ID, false, -1, 1.0F);
        }

        if (!own) {
            return new Spec(name, false, 1, 1.0F);
        }

        LFConfig cfg = c();
        return new Spec(name, cfg.buddyMode == 1, cfg.buddySide == 1 ? -1 : 1, Mth.clamp(cfg.buddySize, 0.6F, 1.6F));
    }

    /** Kendi kimliğini diğer oyunculara gidecek biçime çevirir (yalnızca [a-z0-9_]). */
    public static String wire(String id) {
        if (!isBuddy(id) || LAZZYQ_ID.equals(id)) {
            return id;
        }

        Spec s = spec(id, true);
        if (s == null) {
            return null;
        }

        if (LEGACY.equals(id) && !s.walk() && s.side() == 1 && Math.abs(s.size() - 1.0F) < 0.01F) {
            // eski sürümler de görebilsin
            return LEGACY;
        }

        return "bud_" + (s.walk() ? 'w' : 's') + (s.side() < 0 ? 'l' : 'r') + Math.round(s.size() * 100.0F) + "_" + s.name().toLowerCase(Locale.ROOT);
    }

    // ---- skin ----

    public static Skin skin(String name) {
        if (name == null) {
            return null;
        }

        String key = name.toLowerCase(Locale.ROOT);
        Skin s = SKINS.get(key);
        if (s == null) {
            if (SKINS.size() > 48) {
                return null;
            }

            s = new Skin();
            SKINS.put(key, s);
            if (LEGACY.equals(key)) {
                s.tex = KUZ3Y;
                s.slim = true;
                s.state = 2;
                return s;
            }

            if (LAZZYQ_ID.equals(key)) {
                s.tex = LAZZYQ;
                s.slim = true;
                s.state = 2;
                return s;
            }
        }

        if (s.state == 0 && s.tries < 4 && System.currentTimeMillis() >= s.nextTry) {
            s.state = 1;
            s.tries++;
            Skin target = s;
            Thread th = new Thread(() -> load(key, target), "LyricsFlow skin");
            th.setDaemon(true);
            th.start();
        }

        return s;
    }

    /** Menü küçük resmi için: skin hazırsa dokusu, değilse null (yüklemeyi başlatır). */
    public static Identifier thumb(String id) {
        if (CUSTOM.equals(id) && nameOf(id) == null) {
            // "Senin seçimin": ad yazılmadıysa kendi skinin
            return ownSkin();
        }

        Skin s = skin(nameOf(id));
        return s == null ? null : s.tex();
    }

    private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> ownLookup;

    /** Kendi skinin (oyundaysan oyuncunun, değilse hesabın; yüklenmediyse varsayılan). */
    public static Identifier ownSkin() {
        Minecraft mc = Minecraft.getInstance();
        try {
            if (mc.player != null) {
                return mc.player.getSkin().body().texturePath();
            }

            if (ownLookup == null) {
                ownLookup = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
            }

            net.minecraft.world.entity.player.PlayerSkin s = ownLookup.get();
            if (s != null) {
                return s.body().texturePath();
            }
        } catch (Throwable ignored) {
        }

        return net.minecraft.client.resources.DefaultPlayerSkin.getDefaultTexture();
    }

    private static Path cacheDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("lyricsflow").resolve("skins");
    }

    private static void load(String key, Skin target) {
        Path png = cacheDir().resolve(key + ".png");
        Path slimMark = cacheDir().resolve(key + ".slim");
        byte[] data = null;
        boolean isSlim = false;
        boolean stale = false;
        try {
            if (Files.isRegularFile(png)) {
                stale = System.currentTimeMillis() - Files.getLastModifiedTime(png).toMillis() > CACHE_MS;
                if (!stale) {
                    data = Files.readAllBytes(png);
                    isSlim = Files.exists(slimMark);
                }
            }
        } catch (Exception ignored) {
        }

        if (data == null) {
            try {
                Http.Response r = Http.get("https://api.mojang.com/users/profiles/minecraft/" + Http.enc(key), null);
                if (r.code() != 200) {
                    throw new IllegalStateException("profile " + r.code());
                }

                String id = JsonParser.parseString(r.body()).getAsJsonObject().get("id").getAsString();
                Http.Response s = Http.get("https://sessionserver.mojang.com/session/minecraft/profile/" + id, null);
                if (s.code() != 200) {
                    throw new IllegalStateException("session " + s.code());
                }

                String b64 = JsonParser.parseString(s.body()).getAsJsonObject().getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
                JsonObject skin = JsonParser.parseString(new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("textures")
                    .getAsJsonObject("SKIN");
                String url = skin.get("url").getAsString().replace("http://", "https://");
                if (!url.startsWith("https://textures.minecraft.net/")) {
                    throw new IllegalStateException("skin host");
                }

                isSlim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
                data = Http.getBytes(url);
                if (data == null || data.length > 200000) {
                    throw new IllegalStateException("skin download");
                }

                try {
                    Files.createDirectories(cacheDir());
                    Files.write(png, data);
                    if (isSlim) {
                        Files.write(slimMark, new byte[0]);
                    } else {
                        Files.deleteIfExists(slimMark);
                    }
                } catch (Exception ignored) {
                }
            } catch (Throwable e) {
                // indirilemedi: eski önbellek varsa onu kullan
                try {
                    if (stale) {
                        data = Files.readAllBytes(png);
                        isSlim = Files.exists(slimMark);
                    }
                } catch (Exception ignored) {
                }

                if (data == null) {
                    LyricsFlow.LOG.warn("[LyricsFlow] Could not load the skin of {}: {}", key, e.toString());
                    target.nextTry = System.currentTimeMillis() + 30000L;
                    target.state = 0;
                    return;
                }
            }
        }

        try {
            NativeImage img = legacy(NativeImage.read(data));
            if (img.getWidth() != 64 || img.getHeight() != 64) {
                img.close();
                throw new IllegalStateException("skin size");
            }

            boolean slimFinal = isSlim;
            Minecraft.getInstance().execute(() -> {
                Identifier id = LyricsFlow.id("cosmetic/buddy/" + key);
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "lyricsflow buddy " + key, img));
                target.tex = id;
                target.slim = slimFinal;
                target.state = 2;
            });
        } catch (Throwable e) {
            LyricsFlow.LOG.warn("[LyricsFlow] Bad skin for {}: {}", key, e.toString());
            target.nextTry = System.currentTimeMillis() + 60000L;
            target.state = 0;
        }
    }

    /** Eski 64x32 skinleri oyunun yaptığı gibi 64x64'e çevirir (sol kol ve bacak sağın aynası, şapka katmanı saydam). */
    private static NativeImage legacy(NativeImage in) {
        if (in.getWidth() != 64 || in.getHeight() != 32 && in.getHeight() != 64) {
            return in;
        }

        NativeImage img = in;
        boolean old = in.getHeight() == 32;
        if (old) {
            img = new NativeImage(64, 64, true);
            img.copyFrom(in);
            in.close();
            img.fillRect(0, 32, 64, 32, 0);
            img.copyRect(4, 16, 16, 32, 4, 4, true, false);
            img.copyRect(8, 16, 16, 32, 4, 4, true, false);
            img.copyRect(0, 20, 24, 32, 4, 12, true, false);
            img.copyRect(4, 20, 16, 32, 4, 12, true, false);
            img.copyRect(8, 20, 8, 32, 4, 12, true, false);
            img.copyRect(12, 20, 16, 32, 4, 12, true, false);
            img.copyRect(44, 16, -8, 32, 4, 4, true, false);
            img.copyRect(48, 16, -8, 32, 4, 4, true, false);
            img.copyRect(40, 20, 0, 32, 4, 12, true, false);
            img.copyRect(44, 20, -8, 32, 4, 12, true, false);
            img.copyRect(48, 20, -16, 32, 4, 12, true, false);
            img.copyRect(52, 20, -8, 32, 4, 12, true, false);
            // şapka katmanı tümüyle doluysa (eski skinlerde siyah) saydam say
            boolean solid = true;
            for (int x = 32; x < 64 && solid; x++) {
                for (int y = 0; y < 32; y++) {
                    if ((img.getPixel(x, y) >>> 24) < 128) {
                        solid = false;
                        break;
                    }
                }
            }

            if (solid) {
                for (int x = 32; x < 64; x++) {
                    for (int y = 0; y < 32; y++) {
                        img.setPixel(x, y, img.getPixel(x, y) & 16777215);
                    }
                }
            }
        }

        opaque(img, 0, 0, 32, 16);
        opaque(img, 0, 16, 64, 32);
        opaque(img, 16, 48, 48, 64);
        return img;
    }

    private static void opaque(NativeImage img, int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                img.setPixel(x, y, img.getPixel(x, y) | 0xFF000000);
            }
        }
    }

    // ---- modeller ----

    private static PlayerModel shared(boolean isSlim) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (isSlim) {
                if (slim == null) {
                    slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
                }

                return slim;
            }

            if (wide == null) {
                wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            }

            return wide;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Omuzda oturan figürün modeli; çizim ertelendiği için her figüre ayrı model gerekir. */
    static PlayerModel seated(int entityId, int index, boolean isSlim, double t, float headPitch) {
        PlayerModel model;
        try {
            if (SEATED.size() > 96) {
                SEATED.clear();
            }

            long key = (long)entityId << 4 | (long)(index & 7) << 1 | (isSlim ? 1L : 0L);
            model = SEATED.computeIfAbsent(
                key,
                k -> new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(isSlim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), isSlim)
            );
        } catch (Throwable e) {
            return null;
        }

        double ph = t + index * 1.7;
        model.resetPose();
        model.setAllVisible(true);
        model.rightLeg.xRot = -1.35F;
        model.rightLeg.yRot = 0.18F;
        model.leftLeg.xRot = -1.35F;
        model.leftLeg.yRot = -0.18F;
        model.rightArm.xRot = -0.15F;
        model.rightArm.zRot = 2.55F + 0.38F * (float)Math.sin(ph * 7.0);
        model.leftArm.xRot = -0.55F;
        model.leftArm.zRot = -0.12F;
        model.head.yRot = 0.0F;
        model.head.xRot = (float)Math.toRadians(Mth.clamp(headPitch, -60.0F, 60.0F));
        model.head.zRot = -0.04F * (float)Math.sin(ph * 7.0);
        return model;
    }

    public static float seatScale(Spec s) {
        return BASE * s.size();
    }

    // ---- yürüyen figürler (dünya) ----

    private static final double[][] SLOTS = {{0.8, 0.6}, {-0.8, 0.6}, {0.0, -0.9}, {1.3, -0.4}, {-1.3, -0.4}};

    public static void renderWorld(PoseStack ps, MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || buffers == null || ps == null || !c().enabled) {
            return;
        }

        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (WALKERS.size() > 80) {
            WALKERS.clear();
        }

        for (Player pl : mc.level.players()) {
            if (pl.isInvisible() || pl.isSpectator() || !pl.isAlive() || pl.distanceToSqr(cam) > 48.0 * 48.0) {
                continue;
            }

            List<String> worn = Cosmetics.wornBy(pl);
            if (worn.isEmpty()) {
                continue;
            }

            int index = 0;
            for (String id : worn) {
                if (!isBuddy(id)) {
                    continue;
                }

                Spec spec = spec(id, pl == mc.player);
                if (spec == null || !spec.walk()) {
                    continue;
                }

                try {
                    walker(mc, ps, buffers, cam, pt, pl, spec, index);
                } catch (Throwable e) {
                    LyricsFlow.LOG.debug("[LyricsFlow] buddy failed", e);
                }

                index++;
            }
        }
    }

    private static void walker(Minecraft mc, PoseStack ps, MultiBufferSource buffers, Vec3 cam, float pt, Player pl, Spec spec, int index) {
        Skin skin = skin(spec.name());
        if (skin == null || skin.tex() == null) {
            return;
        }

        PlayerModel model = shared(skin.slim());
        if (model == null) {
            return;
        }

        Walker w = WALKERS.computeIfAbsent((long)pl.getId() << 3 | index & 7, k -> new Walker());
        long now = System.nanoTime();
        float dt = w.lastNs == 0L ? 0.0F : Math.min(0.1F, (now - w.lastNs) / 1.0E9F);
        boolean stale = w.lastNs != 0L && now - w.lastNs > 500_000_000L;
        w.lastNs = now;
        Vec3 p = pl.getPosition(pt);
        float ownerYaw = Mth.rotLerp(pt, pl.yRotO, pl.getYRot());
        double yr = Math.toRadians(ownerYaw);
        double fx = -Math.sin(yr);
        double fz = Math.cos(yr);
        double rx = -Math.cos(yr);
        double rz = -Math.sin(yr);
        double[] slot = SLOTS[Math.min(index, SLOTS.length - 1)];
        double side = slot[0] * spec.side();
        double tx = p.x + rx * side + fx * slot[1];
        double tz = p.z + rz * side + fz * slot[1];
        // zemin taraması pahalı: hedef belirgin kaymadıkça ya da 0,12 sn geçmedikçe eski sonucu kullan
        double gdx = tx - w.gx;
        double gdz = tz - w.gz;
        if (w.groundNs == 0L || now - w.groundNs > 120_000_000L || gdx * gdx + gdz * gdz > 0.09 || Math.abs(p.y - w.gFrom) > 0.2) {
            w.gy = ground(mc, pl, tx, p.y, tz);
            w.gx = tx;
            w.gz = tz;
            w.gFrom = p.y;
            w.groundNs = now;
        }

        double ty = w.gy;
        double far = (tx - w.x) * (tx - w.x) + (tz - w.z) * (tz - w.z);
        if (!w.init || stale || far > 64.0 || Math.abs(ty - w.y) > 6.0) {
            w.x = tx;
            w.y = ty;
            w.z = tz;
            w.yaw = ownerYaw;
            w.speed = 0.0F;
            w.init = true;
        }

        double ox = w.x;
        double oz = w.z;
        // sahibinden uzaklaştıkça hızlanır: yürürken geride sürüklenmez, dururken yavaşça yerine geçer
        float chase = 3.2F + (float)Math.min(6.0, Math.sqrt(far) * 2.4);
        float k = 1.0F - (float)Math.exp(-dt * chase);
        w.x += (tx - w.x) * k;
        w.z += (tz - w.z) * k;
        w.y += (ty - w.y) * (1.0F - (float)Math.exp(-dt * 12.0F));
        double mvx = w.x - ox;
        double mvz = w.z - oz;
        float inst = dt > 0.0F ? (float)(Math.sqrt(mvx * mvx + mvz * mvz) / dt) : 0.0F;
        w.speed += (inst - w.speed) * (1.0F - (float)Math.exp(-dt * 10.0F));
        float size = spec.size() * 1.15F;
        boolean moving = w.speed > 0.25F;
        float wantYaw = moving ? (float)Math.toDegrees(Math.atan2(-mvx, mvz)) : ownerYaw;
        w.yaw = Mth.rotLerp(1.0F - (float)Math.exp(-dt * (moving ? 12.0F : 4.0F)), w.yaw, wantYaw);
        w.phase += w.speed * dt * 5.2 / size;
        float amp = Mth.clamp(w.speed / 2.6F, 0.0F, 1.0F);
        double t = now / 1.0E9 % 3600.0 + index * 2.3 + (pl.getId() & 15);
        model.resetPose();
        model.setAllVisible(true);
        float swing = (float)Math.cos(w.phase) * 1.1F * amp;
        model.rightLeg.xRot = swing;
        model.leftLeg.xRot = -swing;
        model.rightArm.xRot = -swing * 0.85F;
        model.leftArm.xRot = swing * 0.85F;
        float idle = 1.0F - amp;
        model.rightArm.zRot = 0.06F + 0.03F * (float)Math.sin(t * 1.7) * idle;
        model.leftArm.zRot = -0.06F - 0.03F * (float)Math.sin(t * 1.7) * idle;
        // dururken ara sıra el sallar
        if (idle > 0.9F) {
            if (t - w.waveAt > 9.0 + (pl.getId() + index * 3 & 7)) {
                w.waveAt = t;
            }

            double wt = t - w.waveAt;
            if (wt >= 0.0 && wt < 1.6) {
                float e = (float)Math.sin(Math.min(1.0, wt / 0.25) * Math.PI / 2.0) * (float)Math.min(1.0, (1.6 - wt) / 0.25);
                model.rightArm.zRot = Mth.lerp(e, model.rightArm.zRot, 2.5F + 0.35F * (float)Math.sin(wt * 14.0));
                model.rightArm.xRot = Mth.lerp(e, model.rightArm.xRot, -0.15F);
            }
        }

        // başı sahibine çevirir ve yukarı bakar
        float toOwner = (float)Math.toDegrees(Math.atan2(-(p.x - w.x), p.z - w.z));
        float look = Mth.clamp(Mth.wrapDegrees(toOwner - w.yaw), -70.0F, 70.0F) * idle;
        model.head.yRot = (float)Math.toRadians(look) + 0.12F * (float)Math.sin(t * 0.8) * idle;
        model.head.xRot = -0.55F * idle + 0.05F * (float)Math.sin(t * 1.3);
        float bob = Math.abs((float)Math.sin(w.phase)) * 0.035F * amp * size;
        float s = BASE * size;
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(w.x, w.y + 0.4, w.z));
        ps.pushPose();
        ps.translate(w.x - cam.x, w.y - cam.y + bob, w.z - cam.z);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - w.yaw));
        ps.scale(-s, -s, s);
        ps.translate(0.0F, -1.501F, 0.0F);
        RenderType type = RenderTypes.entityTranslucent(skin.tex());
        model.renderToBuffer(ps, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        if (buffers instanceof BufferSource bs) {
            bs.endBatch(type);
        }
    }

    /** Figürün basacağı zemin: sahibinin biraz üstünden aşağı doğru bakılır; bulunamazsa sahibinin ayak hizası. */
    private static double ground(Minecraft mc, Player pl, double x, double y, double z) {
        try {
            Vec3 from = new Vec3(x, y + 1.1, z);
            Vec3 to = new Vec3(x, y - 3.0, z);
            BlockHitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pl));
            if (hit.getType() == HitResult.Type.BLOCK) {
                return hit.getLocation().y;
            }
        } catch (Throwable ignored) {
        }

        return pl.getPose() == Pose.SWIMMING || pl.isFallFlying() ? y : y;
    }

    /** Oyuncunun taktığı mini karakter kimlikleri (çizim sırasıyla). */
    public static List<String> of(List<String> worn) {
        List<String> out = new ArrayList<>();
        for (String id : worn) {
            if (isBuddy(id)) {
                out.add(id);
            }
        }

        return out;
    }
}
