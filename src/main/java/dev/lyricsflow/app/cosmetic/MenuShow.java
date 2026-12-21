package dev.lyricsflow.app.cosmetic;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lyricsflow.anim.MenuPose;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Menü karakterinin gösteri hareketlerinin efektleri (ışık, eşya, kıvılcım, ses).
 * Hareketin kendisi {@code anim.ShowMoves} içinde; burası o an oynayan hareketi ve
 * karakterin pozunu {@link MenuPose}'dan okuyup efektleri ele, gövdeye ve yere oturtur.
 *
 * Çerçeve: x karakterin solu, y yukarı, z karakterin önü (kameraya doğru); birim blok.
 */
public final class MenuShow {
    private static final int FULL = 15728880;
    private static final float P = 0.05859375F;
    private static final float HIP = 0.703F;
    private static final int GOLD = 0xFFC83A;
    private static final int WHITE = 0xFFFFFF;
    private static final int CYAN = 0x6BE8FF;
    private static final int VIOLET = 0xB56BFF;

    private static String name;
    private static float key;
    private static long bits;
    private static double ox;
    private static double oy;
    private static double oz;
    private static float yaw;
    private static Minecraft mc;
    private static MultiBufferSource buf;
    private static Matrix4f M;
    private static int light;
    private static float t;
    /** Kılıcın ve taklanın izi: {zaman, ax, ay, az, bx, by, bz}. */
    private static final ArrayDeque<float[]> trail = new ArrayDeque<>();
    private static final ArrayDeque<float[]> trail2 = new ArrayDeque<>();
    private static final float[][] mark = new float[4][3];

    private MenuShow() {
    }

    public static void render(Minecraft client, MultiBufferSource buffers, Matrix4f base, Vec3 cam) {
        String n = MenuPose.current();
        LocalPlayer p = client.player;
        if (n == null || p == null || client.level == null || !MenuPose.isShow(n) || !Accessories.whiteTex()) {
            name = null;
            return;
        }

        float k = MenuPose.startedAt();
        if (!n.equals(name) || k != key) {
            name = n;
            key = k;
            bits = 0L;
            trail.clear();
            trail2.clear();
            Vec3 pos = p.position();
            ox = pos.x;
            oy = pos.y;
            oz = pos.z;
            yaw = (float)Math.toRadians(p.yBodyRot);
        }

        mc = client;
        buf = buffers;
        t = MenuPose.since();
        if (t < 0.0F) {
            return;
        }

        M = new Matrix4f(base).translate((float)(ox - cam.x), (float)(oy - cam.y), (float)(oz - cam.z)).rotateY(-yaw);
        light = DeathFx.light(client, ox, oy + 1.0, oz);
        switch (n) {
            case "backflip" -> backflip();
            case "power_up" -> powerUp();
            case "arrow" -> arrow();
            case "sword" -> sword();
            default -> levitate();
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private static VertexConsumer g() {
        return buf.getBuffer(RenderTypes.debugQuads());
    }

    private static VertexConsumer w() {
        return buf.getBuffer(RenderTypes.entityCutoutNoCull(Accessories.WHITE));
    }

    private static boolean once(int bit, boolean cond) {
        if (cond && (bits & 1L << bit) == 0L) {
            bits |= 1L << bit;
            return true;
        }

        return false;
    }

    private static void snd(SoundEvent e, float vol, float pitch) {
        try {
            mc.level.playLocalSound(ox, oy + 1.0, oz, e, SoundSource.PLAYERS, vol, pitch, false);
        } catch (Throwable ignored) {
        }
    }

    private static float sm(float a, float b, float x) {
        return DeathFx.sm(a, b, x);
    }

    private static float pulse(float a, float b, float c, float d, float x) {
        return sm(a, b, x) * (1.0F - sm(c, d, x));
    }

    private static float h(int i) {
        return DeathFx.hashF(i);
    }

    private static float ch(int c) {
        return MenuPose.ch(c);
    }

    private static int hsv(float hue, float s, float v) {
        float hh = (hue - (float)Math.floor(hue)) * 6.0F;
        int i = (int)hh;
        float f = hh - i;
        float p = v * (1.0F - s);
        float q = v * (1.0F - s * f);
        float u = v * (1.0F - s * (1.0F - f));
        float r = switch (i) {
            case 0 -> v;
            case 1 -> q;
            case 2, 3 -> p;
            case 4 -> u;
            default -> v;
        };
        float gg = switch (i) {
            case 0 -> u;
            case 1, 2 -> v;
            case 3 -> q;
            default -> p;
        };
        float b = switch (i) {
            case 0, 1 -> p;
            case 2 -> u;
            case 3, 4 -> v;
            default -> q;
        };
        return (int)(r * 255.0F) << 16 | (int)(gg * 255.0F) << 8 | (int)(b * 255.0F);
    }

    // karakterin iskeleti (çerçeve içinde)
    private static Matrix4f root() {
        return new Matrix4f()
            .translate(ch(MenuPose.PX), ch(MenuPose.PY), ch(MenuPose.PZ))
            .rotateXYZ(ch(MenuPose.RX), ch(MenuPose.RY), ch(MenuPose.RZ));
    }

    private static Matrix4f torso() {
        return root().translate(0.0F, HIP, 0.0F).rotateXYZ(ch(MenuPose.TX), ch(MenuPose.TY), ch(MenuPose.TZ));
    }

    /** Kolun omuz eklemi; el bu çerçevede (∓P, -10P, 0). */
    private static Matrix4f arm(boolean right) {
        return right
            ? torso().translate(-5.0F * P, 10.0F * P, 0.0F).rotateXYZ(ch(MenuPose.RAX), ch(MenuPose.RAY), ch(MenuPose.RAZ))
            : torso().translate(5.0F * P, 10.0F * P, 0.0F).rotateXYZ(ch(MenuPose.LAX), ch(MenuPose.LAY), ch(MenuPose.LAZ));
    }

    private static Matrix4f handM(boolean right) {
        return arm(right).translate(right ? -P : P, -10.0F * P, 0.0F);
    }

    private static Vector3f hand(boolean right) {
        return handM(right).transformPosition(new Vector3f());
    }

    private static Matrix4f world(Matrix4f local) {
        return new Matrix4f(M).mul(local);
    }

    private static void cubeAt(float x, float y, float z, float s, float rx, float ry, int rgb, int li) {
        if (s > 0.003F) {
            Matrix4f m = new Matrix4f(M).translate(x, y, z).rotateXYZ(rx, ry, 0.0F);
            DeathFx.cube(w(), m, -s, -s, -s, s, s, s, 0xFF000000 | rgb, li);
        }
    }

    private static void line(float ax, float ay, float az, float bx, float by, float bz, float wd, int rgb, float a) {
        DeathHard.gline(g(), M, ax, ay, az, bx, by, bz, wd, rgb, a);
    }

    private static void ring(float x, float y, float z, float r, float wd, int rgb, float a) {
        if (a > 0.004F && r > 0.0F) {
            DeathFx.ringAround(g(), M, x, y, z, 0.0F, 1.0F, 0.0F, r, Math.min(wd, r), rgb, a);
        }
    }

    private static void glowDisc(float x, float z, float r, int rgb, float a) {
        if (a > 0.004F) {
            DeathFx.disc(g(), M, x, 0.014F, z, 0.0F, r, rgb, a, rgb, 0.0F, 28);
        }
    }

    /** Yere vuran halka: büyür ve söner. */
    private static void shock(float x, float y, float z, float since, float life, float r0, float r1, int rgb) {
        if (since > 0.0F && since < life) {
            float k = since / life;
            float e = DeathFx.eo(k);
            ring(x, y, z, r0 + (r1 - r0) * e, 0.05F + 0.16F * (1.0F - k), rgb, 0.9F * (1.0F - k));
        }
    }

    /** Bir noktadan saçılan parlak kıvılcımlar (analitik: kare başına durum tutmaz). */
    private static void sparks(float x, float y, float z, float since, int count, int seed, float speed, float life, float grav, int colA, int colB) {
        if (since <= 0.0F || since >= life) {
            return;
        }

        float d = 1.0F - (float)Math.exp(-since * 2.4F);
        float fade = 1.0F - sm(life * 0.55F, life, since);
        for (int i = 0; i < count; i++) {
            float a = h(seed + i * 3) * 6.2832F;
            float el = (h(seed + i * 3 + 1) - 0.25F) * 2.2F;
            float sp = speed * (0.35F + h(seed + i * 3 + 2) * 0.65F);
            float ce = (float)Math.cos(el);
            float px = x + (float)Math.cos(a) * ce * sp * d;
            float py = Math.max(0.03F, y + (float)Math.sin(el) * sp * d - grav * since * since * 0.5F);
            float pz = z + (float)Math.sin(a) * ce * sp * d;
            cubeAt(px, py, pz, (0.018F + 0.02F * h(seed + i)) * fade, since * 7.0F + i, i, i % 2 == 0 ? colA : colB, FULL);
        }
    }

    /** Yerdeki çatlaklar: merkezden dışarı kırık çizgiler. */
    private static void cracks(float cx, float cz, int n, float len, float grow, float a, int rgb, int seed) {
        if (a <= 0.01F || grow <= 0.01F) {
            return;
        }

        for (int i = 0; i < n; i++) {
            float ang = i * 6.2832F / n + (h(seed + i) - 0.5F) * 0.5F;
            float px = cx;
            float pz = cz;
            int segs = 5;
            for (int j = 0; j < segs; j++) {
                float k = (j + 1.0F) / segs;
                if (k > grow + 0.2F) {
                    break;
                }

                float rr = len * Math.min(k, grow) * (0.7F + 0.5F * h(seed + i * 7));
                float aa = ang + (h(seed + i * 11 + j) - 0.5F) * 0.7F;
                float nx = cx + (float)Math.cos(aa) * rr;
                float nz = cz + (float)Math.sin(aa) * rr;
                float wd = 0.07F * (1.0F - k * 0.6F);
                line(px, 0.02F, pz, nx, 0.02F, nz, wd * 2.6F, rgb, a * 0.3F);
                line(px, 0.02F, pz, nx, 0.02F, nz, wd, DeathFx.mix(rgb, WHITE, 0.6F), a);
                px = nx;
                pz = nz;
            }
        }
    }

    /** Ayağın altındaki bloktan kopan gerçek blok parçacıkları. */
    private static void dust(float x, float z, int count, float speed) {
        try {
            double wx = ox + Math.cos(yaw) * x - Math.sin(yaw) * z;
            double wz = oz + Math.sin(yaw) * x + Math.cos(yaw) * z;
            BlockState st = mc.level.getBlockState(BlockPos.containing(wx, oy - 0.2, wz));
            if (st.isAir()) {
                return;
            }

            BlockParticleOption opt = new BlockParticleOption(ParticleTypes.BLOCK, st);
            for (int i = 0; i < count; i++) {
                double a = Math.random() * Math.PI * 2.0;
                double r = Math.random() * 0.35;
                mc.level.addParticle(opt, wx + Math.cos(a) * r, oy + 0.08, wz + Math.sin(a) * r, Math.cos(a) * speed, 0.1 + Math.random() * speed, Math.sin(a) * speed);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void remember(int slot, Vector3f v) {
        mark[slot][0] = v.x;
        mark[slot][1] = v.y;
        mark[slot][2] = v.z;
    }

    /** İki nokta arasındaki şeridin izi: kaydeder, eskileri atar, soluk şerit çizer. */
    private static void ribbon(Vector3f a, Vector3f b, boolean record, float life, int rgb, float alpha) {
        ribbon(trail, a, b, record, life, rgb, alpha);
    }

    private static void ribbon(ArrayDeque<float[]> trail, Vector3f a, Vector3f b, boolean record, float life, int rgb, float alpha) {
        if (record) {
            trail.addLast(new float[]{t, a.x, a.y, a.z, b.x, b.y, b.z});
        }

        while (!trail.isEmpty() && (t - trail.peekFirst()[0] > life || trail.peekFirst()[0] > t)) {
            trail.removeFirst();
        }

        float[] prev = null;
        for (float[] cur : trail) {
            if (prev != null && cur[0] - prev[0] < 0.12F) {
                float a0 = alpha * (1.0F - (t - prev[0]) / life);
                float a1 = alpha * (1.0F - (t - cur[0]) / life);
                int c0 = DeathFx.argb(rgb, Math.max(0.0F, a0) * 0.15F);
                int c1 = DeathFx.argb(DeathFx.mix(rgb, WHITE, 0.5F), Math.max(0.0F, a0));
                int c2 = DeathFx.argb(DeathFx.mix(rgb, WHITE, 0.5F), Math.max(0.0F, a1));
                int c3 = DeathFx.argb(rgb, Math.max(0.0F, a1) * 0.15F);
                DeathFx.gquad(g(), M, new float[]{prev[1], prev[2], prev[3], prev[4], prev[5], prev[6], cur[4], cur[5], cur[6], cur[1], cur[2], cur[3]}, c0, c1, c2, c3);
            }

            prev = cur;
        }
    }

    /** Kafanın çerçevesi (boyun ortası); yüz +z'ye bakar. */
    private static Matrix4f head() {
        return torso().translate(0.0F, 12.0F * P, 0.0F).rotateXYZ(ch(MenuPose.HX), ch(MenuPose.HY), ch(MenuPose.HZ));
    }

    /** Parlayan gözler (yüzün hemen önünde). */
    private static void eyes(int rgb, float a) {
        if (a <= 0.01F) {
            return;
        }

        Matrix4f m = world(head());
        float z = 4.0F * P + 0.012F;
        for (int sd = -1; sd <= 1; sd += 2) {
            float cx = sd * 2.0F * P;
            float cy = 3.5F * P;
            int core = DeathFx.argb(DeathFx.mix(rgb, WHITE, 0.6F), a);
            DeathFx.gquad(g(), m, new float[]{cx - P, cy - 0.5F * P, z, cx + P, cy - 0.5F * P, z, cx + P, cy + 0.5F * P, z, cx - P, cy + 0.5F * P, z}, core, core, core, core);
            int in = DeathFx.argb(rgb, 0.55F * a);
            int out = DeathFx.argb(rgb, 0.0F);
            float hw = 2.6F * P;
            float hh = 1.4F * P;
            DeathFx.gquad(g(), m, new float[]{cx - hw, cy, z + 0.004F, cx, cy - hh, z + 0.004F, cx + hw, cy, z + 0.004F, cx, cy + hh, z + 0.004F}, out, out, out, out);
            DeathFx.gquad(g(), m, new float[]{cx - hw, cy, z + 0.004F, cx, cy - hh, z + 0.004F, cx, cy, z + 0.004F, cx, cy + hh, z + 0.004F}, out, out, in, out);
            DeathFx.gquad(g(), m, new float[]{cx, cy, z + 0.004F, cx, cy - hh, z + 0.004F, cx + hw, cy, z + 0.004F, cx, cy + hh, z + 0.004F}, in, out, out, out);
        }
    }

    /** Yerden yükselen alev dili: iki çapraz, uca doğru incelip sönen yüzey. */
    private static void tongue(float x, float y, float z, float hgt, float w, float sway, int rgb, float a) {
        if (a <= 0.01F || hgt <= 0.01F) {
            return;
        }

        int base = DeathFx.argb(rgb, a);
        int mid = DeathFx.argb(DeathFx.mix(rgb, WHITE, 0.35F), a * 0.6F);
        int tip = DeathFx.argb(WHITE, 0.0F);
        float tx = x + sway * hgt;
        float mx = x + sway * hgt * 0.45F;
        for (int k = 0; k < 2; k++) {
            float ax = k == 0 ? w : 0.0F;
            float az = k == 0 ? 0.0F : w;
            DeathFx.gquad(g(), M, new float[]{x - ax, y, z - az, x + ax, y, z + az, mx + ax * 0.6F, y + hgt * 0.5F, z + az * 0.6F, mx - ax * 0.6F, y + hgt * 0.5F, z - az * 0.6F}, base, base, mid, mid);
            DeathFx.gquad(g(), M, new float[]{mx - ax * 0.6F, y + hgt * 0.5F, z - az * 0.6F, mx + ax * 0.6F, y + hgt * 0.5F, z + az * 0.6F, tx, y + hgt, z, tx, y + hgt, z}, mid, mid, tip, tip);
        }
    }

    // ------------------------------------------------------------------ ters takla

    private static void backflip() {
        if (once(0, t > 0.05F)) {
            snd(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 0.7F);
        }

        // gerilirken ayağın altında toplanan halka
        float wind = pulse(0.0F, 0.3F, 0.46F, 0.56F, t);
        ring(0.0F, 0.02F, 0.0F, 1.5F - 0.9F * wind, 0.1F, GOLD, 0.7F * wind);
        glowDisc(0.0F, 0.0F, 0.9F, GOLD, 0.25F * wind);
        if (once(1, t > 0.5F)) {
            snd(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 0.75F);
            snd(SoundEvents.ENDER_DRAGON_FLAP, 0.5F, 1.5F);
            dust(0.0F, 0.0F, 14, 0.12F);
        }

        shock(0.0F, 0.03F, 0.0F, t - 0.5F, 0.45F, 0.2F, 1.3F, WHITE);
        // havadayken baş ve ayakların çizdiği ışık izi
        Matrix4f r = root();
        Vector3f head = r.transformPosition(new Vector3f(0.0F, 1.85F, 0.0F));
        Vector3f chest = r.transformPosition(new Vector3f(0.0F, 1.25F, 0.0F));
        boolean air = t > 0.5F && t < 1.3F;
        ribbon(chest, head, air, 0.32F, GOLD, 0.75F);
        Vector3f knee = r.transformPosition(new Vector3f(0.0F, 0.45F, 0.0F));
        Vector3f foot = r.transformPosition(new Vector3f(0.0F, 0.02F, 0.0F));
        ribbon(trail2, foot, knee, air, 0.26F, WHITE, 0.5F);
        // kalkışta ayağın altından açılan rüzgâr halkaları
        for (int i = 0; i < 3; i++) {
            float d = t - 0.5F - i * 0.07F;
            if (d > 0.0F && d < 0.55F) {
                float k = d / 0.55F;
                DeathFx.ringAround(g(), M, 0.0F, 0.15F + i * 0.28F + k * 0.25F, 0.0F, 0.0F, 1.0F, 0.0F, 0.35F + DeathFx.eo(k) * (1.0F + i * 0.3F), 0.06F, WHITE, 0.6F * (1.0F - k));
            }
        }

        if (air) {
            Vector3f feet = r.transformPosition(new Vector3f(0.0F, 0.0F, 0.0F));
            sparks(feet.x, feet.y, feet.z, 0.12F, 5, (int)(t * 60.0F), 0.5F, 0.4F, 0.0F, GOLD, WHITE);
        }

        if (once(2, t > 1.27F)) {
            snd(SoundEvents.PLAYER_BIG_FALL, 1.0F, 0.8F);
            snd(SoundEvents.GENERIC_EXPLODE.value(), 0.3F, 1.8F);
            dust(0.0F, 0.0F, 34, 0.28F);
        }

        float land = t - 1.27F;
        if (land > 0.0F) {
            glowDisc(0.0F, 0.0F, 2.2F, WHITE, 0.6F * (float)Math.exp(-land * 6.0F));
            shock(0.0F, 0.03F, 0.0F, land, 0.6F, 0.3F, 2.3F, GOLD);
            shock(0.0F, 0.03F, 0.0F, land - 0.08F, 0.6F, 0.2F, 1.5F, WHITE);
            cracks(0.0F, 0.0F, 7, 1.5F, DeathFx.cl(land / 0.15F), 1.0F - sm(0.7F, 1.6F, land), GOLD, 31);
        }

        // bitiş: ellerden saçılan kıvılcımlar
        if (once(3, t > 1.98F)) {
            snd(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.7F, 1.3F);
            remember(0, hand(true));
            remember(1, hand(false));
        }

        if (t > 1.98F) {
            sparks(mark[0][0], mark[0][1], mark[0][2], t - 1.98F, 26, 5, 1.6F, 0.95F, 3.0F, GOLD, WHITE);
            sparks(mark[1][0], mark[1][1], mark[1][2], t - 1.98F, 26, 97, 1.6F, 0.95F, 3.0F, GOLD, WHITE);
            shock(0.0F, 1.9F, 0.0F, t - 1.98F, 0.5F, 0.3F, 1.6F, GOLD);
        }
    }

    // ------------------------------------------------------------------ güç toplama

    private static void powerUp() {
        float c = pulse(0.2F, 0.7F, 2.02F, 2.16F, t);
        float r = pulse(2.12F, 2.22F, 4.3F, 4.9F, t);
        float ramp = sm(0.3F, 2.0F, t);
        float py = ch(MenuPose.PY);
        float cy = py + 1.05F;
        if (once(0, t > 0.15F)) {
            snd(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.4F);
        }

        for (int i = 0; i < 4; i++) {
            if (once(8 + i, t > 0.4F + i * 0.42F)) {
                snd(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.7F, 0.8F + i * 0.2F);
            }
        }

        float glow = Math.max(c * ramp, r);
        cracks(0.0F, 0.0F, 8, 1.7F, Math.max(ramp * c, r), glow * (0.7F + 0.3F * (float)Math.sin(t * 20.0F)), 0xFF8A1E, 17);
        glowDisc(0.0F, 0.0F, 1.3F + 0.5F * r, GOLD, 0.3F * glow * (0.75F + 0.25F * (float)Math.sin(t * 14.0F)));
        ring(0.0F, 0.02F, 0.0F, 1.6F - 1.0F * ((t * 1.6F) % 1.0F), 0.07F, GOLD, 0.55F * c * ((t * 1.6F) % 1.0F));
        // göğse doğru toplanan ışık taneleri
        for (int i = 0; i < 64; i++) {
            float st = 0.35F + h(i * 5 + 1) * 1.45F;
            float k = (t - st) / 0.6F;
            if (k > 0.0F && k < 1.0F) {
                float kk = k * k;
                float r0 = 1.1F + h(i * 5 + 2) * 1.3F;
                float a = h(i * 5 + 3) * 6.2832F + kk * 3.0F;
                float y0 = h(i * 5 + 4) * 2.2F;
                float rr = r0 * (1.0F - kk);
                float x = (float)Math.cos(a) * rr;
                float z = (float)Math.sin(a) * rr;
                float y = y0 + (cy - y0) * kk;
                float x1 = (float)Math.cos(a - 0.25F) * rr * 1.12F;
                float z1 = (float)Math.sin(a - 0.25F) * rr * 1.12F;
                line(x, y, z, x1, y0 + (cy - y0) * kk * 0.86F, z1, 0.03F, GOLD, 0.7F * (1.0F - kk));
                cubeAt(x, y, z, 0.022F * (1.0F - kk * 0.5F), k * 8.0F, i, i % 3 == 0 ? WHITE : GOLD, FULL);
            }
        }

        if (once(1, t > 2.15F)) {
            snd(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.5F);
            snd(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3F, 1.7F);
            dust(0.0F, 0.0F, 36, 0.3F);
        }

        float boom = t - 2.15F;
        if (boom > 0.0F) {
            glowDisc(0.0F, 0.0F, 3.0F, WHITE, 0.75F * (float)Math.exp(-boom * 5.0F));
            shock(0.0F, 0.03F, 0.0F, boom, 0.7F, 0.3F, 3.0F, GOLD);
            shock(0.0F, cy, 0.0F, boom - 0.05F, 0.6F, 0.2F, 2.2F, WHITE);
            sparks(0.0F, cy, 0.0F, boom, 40, 211, 3.2F, 1.1F, 2.5F, GOLD, WHITE);
        }

        if (r > 0.01F) {
            // gövdeyi saran alev aurası: titreşen alev dilleri
            for (int i = 0; i < 16; i++) {
                float a = i * 0.3927F + t * 0.35F;
                float rad = 0.36F + 0.08F * h(i * 9);
                float flick = 0.75F + 0.25F * (float)Math.sin(t * (9.0F + h(i) * 6.0F) + i * 1.7F);
                float hgt = (1.2F + 0.9F * h(i * 5 + 1)) * flick;
                float sway = (float)Math.sin(t * 3.5F + i) * 0.12F;
                tongue((float)Math.cos(a) * rad, py, (float)Math.sin(a) * rad, hgt, 0.13F, sway, i % 3 == 0 ? 0xFFF3B0 : GOLD, 0.42F * r);
            }

            // yükselen ince ışık halkaları
            for (int i = 0; i < 3; i++) {
                float k = (t * 0.9F + i / 3.0F) % 1.0F;
                ring(0.0F, py + 0.05F + k * 2.3F, 0.0F, 0.55F * (1.0F - k * 0.6F), 0.04F, DeathFx.mix(GOLD, WHITE, k), 0.45F * r * (float)Math.sin(k * Math.PI));
            }

            // aurada yukarı akan kıvılcımlar
            for (int i = 0; i < 22; i++) {
                float k = (t * (0.8F + h(i) * 0.7F) + h(i * 3 + 7)) % 1.0F;
                float a = h(i * 11) * 6.2832F + t * 1.2F;
                float rad = 0.3F + 0.35F * h(i * 9 + 4);
                cubeAt((float)Math.cos(a) * rad, py + 0.2F + k * 2.4F, (float)Math.sin(a) * rad, 0.022F * (float)Math.sin(k * Math.PI), t * 5.0F + i, i, i % 2 == 0 ? WHITE : GOLD, FULL);
            }

            // gövdeden yere atlayan kıvılcım yayları
            int seed = (int)(t * 16.0F) * 13;
            for (int i = 0; i < 3; i++) {
                float a = h(seed + i * 5) * 6.2832F;
                float er = 0.9F + h(seed + i * 5 + 1) * 0.9F;
                float px = (float)Math.cos(a) * 0.3F;
                float pyy = cy + (h(seed + i * 5 + 2) - 0.5F) * 0.9F;
                float pz = (float)Math.sin(a) * 0.3F;
                for (int j = 1; j <= 5; j++) {
                    float k = j / 5.0F;
                    float nx = (float)Math.cos(a) * (0.3F + (er - 0.3F) * k) + (h(seed + i * 17 + j) - 0.5F) * 0.3F * (1.0F - k);
                    float ny = (cy - 0.2F) * (1.0F - k) * (1.0F - k) + 0.02F + (h(seed + i * 23 + j) - 0.5F) * 0.25F * (1.0F - k);
                    float nz = (float)Math.sin(a) * (0.3F + (er - 0.3F) * k) + (h(seed + i * 29 + j) - 0.5F) * 0.3F * (1.0F - k);
                    line(px, pyy, pz, nx, ny, nz, 0.14F, GOLD, 0.3F * r);
                    line(px, pyy, pz, nx, ny, nz, 0.04F, WHITE, 0.95F * r);
                    px = nx;
                    pyy = ny;
                    pz = nz;
                }
            }
        }

        // yerden kalkan taşlar
        float lift = DeathFx.eo(sm(2.15F, 2.7F, t)) * (1.0F - sm(4.35F, 4.75F, t) * sm(4.35F, 4.75F, t));
        if (lift > 0.005F) {
            for (int i = 0; i < 14; i++) {
                float a = h(i * 4 + 50) * 6.2832F + t * 0.25F;
                float rad = 0.8F + h(i * 4 + 51) * 0.6F;
                float y = lift * (0.25F + h(i * 4 + 52) * 1.5F) + (float)Math.sin(t * 2.0F + i) * 0.05F * lift;
                int col = i % 2 == 0 ? 0x6E6A66 : 0x4E4A47;
                cubeAt((float)Math.cos(a) * rad, y + 0.03F, (float)Math.sin(a) * rad, 0.02F + 0.03F * h(i * 4 + 53), t * (0.6F + h(i)) + i, t * 0.8F + i, col, light);
            }
        }

        eyes(0xFFE07A, Math.max(c * ramp * 0.6F, r));
        if (once(2, t > 4.35F)) {
            snd(SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.3F);
        }

        if (once(3, t > 4.85F)) {
            dust(0.0F, 0.0F, 12, 0.12F);
        }
    }

    // ------------------------------------------------------------------ ok yakalama

    private static final float A_SHOT = 0.35F;
    private static final float A_CATCH = 1.0F;
    private static final float A_THROW = 2.95F;
    private static final Vector3f A_FROM = new Vector3f(-9.0F, 1.7F, 1.6F);
    private static final Vector3f A_DIR = new Vector3f(-1.0F, 0.1F, 0.12F).normalize();
    private static final ArrayDeque<float[]> flight = new ArrayDeque<>();

    /** Ok: ortası orijinde, ucu +y'de. */
    private static void arrowModel(Matrix4f m, float glow) {
        m = new Matrix4f(m).scale(1.45F);
        int li = glow > 0.5F ? FULL : light;
        DeathFx.cube(w(), m, -0.014F, -0.42F, -0.014F, 0.014F, 0.36F, 0.014F, 0xFF8A5A2B, li);
        DeathFx.cube(w(), m, -0.03F, 0.33F, -0.022F, 0.03F, 0.38F, 0.022F, 0xFF5B5B5F, li);
        DeathFx.tri(w(), m, -0.05F, 0.38F, 0.0F, 0.05F, 0.38F, 0.0F, 0.0F, 0.52F, 0.0F, 0xFFB9BDC4, li);
        DeathFx.tri(w(), m, 0.0F, 0.38F, -0.05F, 0.0F, 0.38F, 0.05F, 0.0F, 0.52F, 0.0F, 0xFF9DA1A8, li);
        // tüyler
        for (int k = 0; k < 2; k++) {
            float ax = k == 0 ? 0.075F : 0.0F;
            float az = k == 0 ? 0.0F : 0.075F;
            int col = k == 0 ? 0xFFF2F2F2 : 0xFFD8323C;
            DeathFx.tri(w(), m, 0.0F, -0.4F, 0.0F, ax, -0.42F, az, 0.0F, -0.22F, 0.0F, col, li);
            DeathFx.tri(w(), m, 0.0F, -0.4F, 0.0F, -ax, -0.42F, -az, 0.0F, -0.22F, 0.0F, col, li);
        }

        if (glow > 0.01F) {
            DeathHard.gline(g(), m, 0.0F, -0.45F, 0.0F, 0.0F, 0.55F, 0.0F, 0.16F, 0xFFD27A, 0.35F * glow);
            DeathHard.gline(g(), m, 0.0F, -0.4F, 0.0F, 0.0F, 0.5F, 0.0F, 0.05F, WHITE, 0.8F * glow);
        }
    }

    private static Quaternionf toward(Vector3f d) {
        return new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, d.x, d.y, d.z);
    }

    /** Uçan okun arkasındaki ışık izi ve hava halkaları. */
    private static void streak(Vector3f p, Vector3f d, float len, float a, float since, float ringsEvery) {
        Vector3f tail = new Vector3f(p).sub(new Vector3f(d).mul(len));
        line(tail.x, tail.y, tail.z, p.x, p.y, p.z, 0.22F, 0xFFC86B, 0.3F * a);
        line(tail.x, tail.y, tail.z, p.x, p.y, p.z, 0.06F, WHITE, 0.85F * a);
        for (int i = 0; i < 6; i++) {
            float back = (since % ringsEvery) + i * ringsEvery;
            float k = back / (ringsEvery * 6.0F);
            Vector3f q = new Vector3f(p).sub(new Vector3f(d).mul(back * 9.0F));
            DeathFx.ringAround(g(), M, q.x, q.y, q.z, d.x, d.y, d.z, 0.08F + 0.35F * k, 0.04F, WHITE, 0.45F * a * (1.0F - k));
        }
    }

    private static void arrow() {
        Vector3f hp = hand(true);
        if (once(0, t > A_SHOT)) {
            snd(SoundEvents.ARROW_SHOOT, 0.6F, 0.7F);
        }

        // uçuş: sağdan gelir, eli bulur
        if (t >= A_SHOT && t < A_CATCH) {
            float k = (t - A_SHOT) / (A_CATCH - A_SHOT);
            Vector3f p = new Vector3f(A_FROM).lerp(hp, k);
            Vector3f d = new Vector3f(hp).sub(A_FROM).normalize();
            arrowModel(new Matrix4f(M).translate(p).rotate(toward(d)), 1.0F);
            streak(p, d, 1.8F, 1.0F, t, 0.06F);
            // elin çevresinde daralan odak halkası (beklenti)
            float focus = sm(0.55F, 0.95F, k);
            DeathFx.ringAround(g(), M, hp.x, hp.y, hp.z, d.x, d.y, d.z, 0.8F - 0.65F * focus, 0.03F, WHITE, 0.55F * focus);
        }

        // yakalama
        if (once(1, t >= A_CATCH)) {
            snd(SoundEvents.SHIELD_BLOCK.value(), 1.0F, 1.5F);
            snd(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9F, 1.2F);
            snd(SoundEvents.TRIDENT_HIT, 0.7F, 1.6F);
            remember(0, hp);
            dust(0.0F, 0.0F, 12, 0.14F);
        }

        float caught = t - A_CATCH;
        if (caught > 0.0F && caught < 0.7F) {
            Vector3f d = new Vector3f(mark[0][0], mark[0][1], mark[0][2]).sub(A_FROM).normalize();
            float k = caught / 0.7F;
            DeathFx.ringAround(g(), M, mark[0][0], mark[0][1], mark[0][2], d.x, d.y, d.z, 0.1F + DeathFx.eo(k) * 1.1F, 0.12F * (1.0F - k) + 0.02F, WHITE, 0.9F * (1.0F - k));
            DeathFx.ringAround(g(), M, mark[0][0], mark[0][1], mark[0][2], d.x, d.y, d.z, 0.05F + DeathFx.eo(k) * 0.7F, 0.08F, 0xFFC86B, 0.7F * (1.0F - k));
            sparks(mark[0][0], mark[0][1], mark[0][2], caught, 20, 77, 1.3F, 0.6F, 2.0F, 0xFFC86B, WHITE);
            // yakalanan okun hızı: elin ötesine uzanan hız çizgileri
            for (int i = 0; i < 5; i++) {
                float off = (h(i * 3 + 1) - 0.5F) * 0.35F;
                float off2 = (h(i * 3 + 2) - 0.5F) * 0.35F;
                Vector3f a0 = new Vector3f(mark[0][0], mark[0][1] + off, mark[0][2] + off2).add(new Vector3f(d).mul(0.2F + k * 0.6F));
                Vector3f a1 = new Vector3f(a0).add(new Vector3f(d).mul(0.6F * (1.0F - k)));
                line(a0.x, a0.y, a0.z, a1.x, a1.y, a1.z, 0.03F, WHITE, 0.7F * (1.0F - k));
            }
        }

        // elde: önce uçuş yönünde, sonra yumruktan ileri bakar, parmaklarda döner; atışta hedefe bakar
        if (t >= A_CATCH && t < A_THROW) {
            Matrix4f hm = handM(true);
            Quaternionf qh = hm.getNormalizedRotation(new Quaternionf());
            float twirl = 4.0F * (float)Math.PI * DeathFx.sm(1.45F, 2.1F, t);
            Quaternionf held = new Quaternionf(qh).rotateX(twirl).rotateX((float)Math.PI / 2.0F);
            Vector3f inDir = new Vector3f(mark[0][0], mark[0][1], mark[0][2]).sub(A_FROM).normalize();
            Quaternionf q = toward(inDir).slerp(held, sm(A_CATCH + 0.15F, A_CATCH + 0.45F, t));
            q = q.slerp(toward(A_DIR), sm(2.35F, 2.75F, t));
            float charge = sm(2.3F, 2.9F, t);
            arrowModel(new Matrix4f(M).translate(hp).rotate(q), charge);
            if (charge > 0.01F) {
                // güç toplarken oka doğru sarmal çizen kıvılcımlar
                for (int i = 0; i < 14; i++) {
                    float kk = (t * 2.2F + h(i * 5)) % 1.0F;
                    float a = h(i * 5 + 1) * 6.2832F + kk * 6.0F;
                    float rr = 0.7F * (1.0F - kk);
                    cubeAt(hp.x + (float)Math.cos(a) * rr, hp.y + (float)Math.sin(a) * rr * 0.6F, hp.z + (float)Math.sin(a) * rr, 0.02F * charge, kk * 9.0F, i, i % 2 == 0 ? WHITE : 0xFFC86B, FULL);
                }

                DeathFx.ringAround(g(), M, hp.x, hp.y, hp.z, A_DIR.x, A_DIR.y, A_DIR.z, 0.25F + 0.05F * (float)Math.sin(t * 30.0F), 0.04F, 0xFFC86B, 0.6F * charge);
            }

            if (t > 1.45F && t < 2.1F && once(2, true)) {
                snd(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 0.8F, 1.4F);
            }

            if (once(3, t > 2.3F)) {
                snd(SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.9F);
            }
        }

        // fırlatma
        if (once(4, t >= A_THROW)) {
            snd(SoundEvents.TRIDENT_THROW.value(), 1.0F, 1.3F);
            snd(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 0.8F);
            snd(SoundEvents.ARROW_SHOOT, 1.0F, 0.6F);
            remember(1, hp);
            dust(0.0F, 0.1F, 22, 0.2F);
        }

        float flown = t - A_THROW;
        if (flown > 0.0F) {
            if (flown < 1.0F) {
                Vector3f p = new Vector3f(mark[1][0], mark[1][1], mark[1][2]).add(new Vector3f(A_DIR).mul(flown * 18.0F));
                arrowModel(new Matrix4f(M).translate(p).rotate(toward(A_DIR)), 1.0F);
                streak(p, A_DIR, Math.min(3.5F, flown * 18.0F), 1.0F - sm(0.6F, 1.0F, flown), t, 0.05F);
            }

            float k = DeathFx.cl(flown / 0.5F);
            if (k < 1.0F) {
                DeathFx.ringAround(g(), M, mark[1][0], mark[1][1], mark[1][2], A_DIR.x, A_DIR.y, A_DIR.z, 0.15F + DeathFx.eo(k) * 1.2F, 0.1F * (1.0F - k) + 0.02F, WHITE, 0.85F * (1.0F - k));
                shock(0.0F, 0.03F, 0.0F, flown, 0.55F, 0.2F, 1.6F, 0xFFC86B);
            }

            // ileride bir yere saplanır: uzaktan "ding"
            if (once(5, flown > 0.55F)) {
                snd(SoundEvents.ARROW_HIT_PLAYER, 0.6F, 1.0F);
            }
        }

        if (once(6, t > 4.35F)) {
            snd(SoundEvents.WOOL_HIT, 0.8F, 1.6F);
        }

        float dusting = t - 4.35F;
        if (dusting > 0.0F && dusting < 0.8F) {
            Vector3f a = hand(true).add(hand(false)).mul(0.5F);
            sparks(a.x, a.y, a.z, dusting, 10, 401, 0.5F, 0.8F, 1.2F, 0xD9C7A8, WHITE);
        }
    }

    // ------------------------------------------------------------------ kılıç gösterisi

    private static void blade(Matrix4f m, float power) {
        DeathFx.cube(w(), m, -0.022F, -0.14F, -0.022F, 0.022F, 0.1F, 0.022F, 0xFF2B2440, light);
        DeathFx.cube(w(), m, -0.035F, -0.19F, -0.035F, 0.035F, -0.14F, 0.035F, 0xFFE0B23C, light);
        DeathFx.cube(w(), m, -0.16F, 0.1F, -0.03F, 0.16F, 0.15F, 0.03F, 0xFFE0B23C, light);
        DeathFx.cube(w(), m, -0.03F, 0.105F, -0.036F, 0.03F, 0.145F, 0.036F, 0xFF6BE8FF, FULL);
        DeathFx.cube(w(), m, -0.045F, 0.15F, -0.012F, 0.045F, 1.12F, 0.012F, 0xFFDDF7FF, FULL);
        DeathFx.tri(w(), m, -0.045F, 1.12F, 0.0F, 0.045F, 1.12F, 0.0F, 0.0F, 1.26F, 0.0F, 0xFFDDF7FF, FULL);
        DeathFx.tri(w(), m, 0.045F, 1.12F, 0.0F, -0.045F, 1.12F, 0.0F, 0.0F, 1.26F, 0.0F, 0xFFDDF7FF, FULL);
        DeathNew.box(g(), m, -0.07F, 0.15F, -0.035F, 0.07F, 1.2F, 0.035F, CYAN, 0.16F * power);
        DeathHard.gline(g(), m, 0.0F, 0.15F, 0.0F, 0.0F, 1.25F, 0.0F, 0.15F, CYAN, 0.12F * power);
    }

    /** Öne doğru uçan hilal biçimli enerji dalgası; `tilt` hilalin yatıklığı. */
    private static void wave(float since, float tilt, float y) {
        if (since <= 0.0F || since >= 0.55F) {
            return;
        }

        float k = since / 0.55F;
        float dist = 0.7F + since * 8.0F;
        float rad = 0.9F + k * 0.7F;
        float ux = (float)Math.cos(tilt);
        float uy = (float)Math.sin(tilt);
        float a = 1.0F - k;
        float px = 0.0F;
        float py = 0.0F;
        float pz = 0.0F;
        for (int i = 0; i <= 12; i++) {
            float th = -1.15F + i * 2.3F / 12.0F;
            float s = (float)Math.sin(th) * rad;
            float x = ux * s;
            float yy = y + uy * s;
            float z = dist + ((float)Math.cos(th) - 1.0F) * rad;
            if (i > 0) {
                float edge = (float)Math.cos(th * 1.3F);
                line(px, py, pz, x, yy, z, 0.34F * edge * a, CYAN, 0.35F * a);
                line(px, py, pz, x, yy, z, 0.1F * edge * a, WHITE, 0.95F * a);
            }

            px = x;
            py = yy;
            pz = z;
        }
    }

    private static void sword() {
        float catchAt = 0.58F;
        float slamAt = 4.0F;
        float gone = sm(5.2F, 5.65F, t);
        // son vuruştan önce kılıç elde ters döner: ucu aşağı bakar
        Matrix4f hm = handM(true).rotateX(1.4F + 2.3F * sm(3.2F, 3.5F, t));
        Vector3f hp = hm.transformPosition(new Vector3f());
        if (once(0, t > 0.02F)) {
            snd(SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.7F);
        }

        if (t < catchAt) {
            // gökten ele inen kılıç
            float k = t / catchAt;
            float y = hp.y + 0.2F + (1.0F - k * k) * 7.0F;
            Matrix4f m = new Matrix4f(M).translate(hp.x, y + 1.1F, hp.z).rotateZ((float)Math.PI).rotateY(t * 14.0F);
            blade(m, 1.0F);
            line(hp.x, y + 1.0F, hp.z, hp.x, y + 6.0F, hp.z, 0.2F, CYAN, 0.5F);
            line(hp.x, y + 1.0F, hp.z, hp.x, y + 4.0F, hp.z, 0.06F, WHITE, 0.9F);
            glowDisc(0.0F, 0.0F, 1.1F, CYAN, 0.25F * k);
            return;
        }

        if (once(1, true)) {
            snd(SoundEvents.TRIDENT_RETURN, 1.0F, 1.2F);
            snd(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.4F);
        }

        float since = t - catchAt;
        if (since < 0.5F) {
            DeathFx.ringAround(g(), M, hp.x, hp.y, hp.z, 0.0F, 1.0F, 0.0F, 0.15F + since * 2.6F, 0.14F, CYAN, 0.9F * (1.0F - since / 0.5F));
            sparks(hp.x, hp.y, hp.z, since, 18, 41, 1.3F, 0.5F, 1.0F, CYAN, WHITE);
        }

        float sc = 1.0F - gone;
        if (sc > 0.02F) {
            Matrix4f wm = world(new Matrix4f(hm).scale(sc));
            float hot = Math.max(pulse(0.95F, 1.0F, 1.2F, 1.4F, t), Math.max(pulse(1.55F, 1.6F, 1.8F, 2.0F, t), Math.max(pulse(2.2F, 2.3F, 2.9F, 3.1F, t), sm(3.3F, 3.9F, t))));
            blade(wm, 0.6F + 0.6F * hot);
            Vector3f a = hm.transformPosition(new Vector3f(0.0F, 0.2F, 0.0F));
            Vector3f b = hm.transformPosition(new Vector3f(0.0F, 1.25F, 0.0F));
            ribbon(a, b, true, 0.2F, CYAN, 0.5F * Math.min(1.0F, 0.1F + hot) * sc);
        }

        // vuruşlar
        float[] at = {0.98F, 1.58F, 2.2F};
        for (int i = 0; i < 3; i++) {
            if (once(4 + i, t > at[i])) {
                snd(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.9F + i * 0.15F);
                snd(SoundEvents.TRIDENT_THROW.value(), 0.6F, 1.3F + i * 0.1F);
            }
        }

        wave(t - 1.12F, -0.85F, 1.15F);
        wave(t - 1.72F, 0.12F, 1.2F);
        if (once(7, t > 2.5F)) {
            snd(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6F, 1.4F);
        }

        shock(0.0F, 1.1F, 0.0F, t - 2.45F, 0.6F, 0.9F, 3.2F, CYAN);
        shock(0.0F, 1.1F, 0.0F, t - 2.6F, 0.5F, 0.7F, 2.4F, WHITE);
        if (once(8, t > 3.4F)) {
            snd(SoundEvents.ENDER_DRAGON_FLAP, 0.6F, 1.4F);
        }

        // yere saplama: öne doğru açılan ışıklı yarık ve dikenler
        float slam = t - slamAt;
        if (once(9, slam > 0.0F)) {
            snd(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.3F);
            snd(SoundEvents.ANVIL_LAND, 0.5F, 0.6F);
            snd(SoundEvents.TRIDENT_THUNDER.value(), 0.25F, 1.5F);
            Vector3f tip = hm.transformPosition(new Vector3f(0.0F, 1.25F, 0.0F));
            mark[2][0] = tip.x;
            mark[2][2] = Math.max(0.3F, tip.z);
            dust(mark[2][0], mark[2][2], 40, 0.3F);
        }

        if (slam > 0.0F) {
            float sx = mark[2][0];
            float sz = mark[2][2];
            float out = 1.0F - sm(1.1F, 1.7F, slam);
            float reach = DeathFx.eo(DeathFx.cl(slam / 0.4F));
            glowDisc(sx, sz, 2.6F, WHITE, 0.7F * (float)Math.exp(-slam * 6.0F));
            shock(sx, 0.03F, sz, slam, 0.65F, 0.3F, 2.6F, CYAN);
            shock(sx, 0.03F, sz, slam - 0.08F, 0.6F, 0.2F, 1.7F, WHITE);
            cracks(sx, sz, 6, 1.2F, DeathFx.cl(slam / 0.2F), out, CYAN, 77);
            float px = sx;
            float pz = sz;
            int segs = 12;
            for (int i = 1; i <= segs; i++) {
                float k = (float)i / segs;
                if (k > reach) {
                    break;
                }

                float nx = sx + (h(900 + i) - 0.5F) * 0.5F;
                float nz = sz + k * 1.9F;
                line(px, 0.02F, pz, nx, 0.02F, nz, 0.3F, CYAN, 0.3F * out);
                line(px, 0.02F, pz, nx, 0.02F, nz, 0.09F, WHITE, 0.95F * out);
                float born = slamAt + k * 0.4F;
                float grow = DeathFx.eo(DeathFx.cl((t - born) / 0.18F)) * (1.0F - sm(1.0F, 1.6F, slam));
                if (grow > 0.02F && i % 2 == 0) {
                    float hh = (0.35F + h(950 + i) * 0.55F) * grow;
                    DeathNew.spike(w(), M, nx, nz, hh, 0.09F + 0.05F * h(960 + i), 0.2F * hh, h(970 + i) * 6.28F, 0xFF9FEFFF);
                    DeathNew.spike(w(), M, nx + 0.22F, nz + 0.12F, hh * 0.55F, 0.06F, 0.1F, h(980 + i) * 6.28F, 0xFFDDF7FF);
                    line(nx, 0.0F, nz, nx, hh * 1.3F, nz, 0.08F, CYAN, 0.2F * grow);
                }

                px = nx;
                pz = nz;
            }
        }

        eyes(CYAN, 0.9F * pulse(3.3F, 3.6F, 5.0F, 5.5F, t));
        if (sc > 0.02F && t > catchAt) {
            Vector3f tip = hm.transformPosition(new Vector3f(0.0F, 1.25F, 0.0F));
            float tw = 0.07F + 0.03F * (float)Math.sin(t * 25.0F);
            line(tip.x - tw, tip.y, tip.z, tip.x + tw, tip.y, tip.z, 0.02F, WHITE, 0.9F * sc);
            line(tip.x, tip.y - tw, tip.z, tip.x, tip.y + tw, tip.z, 0.02F, WHITE, 0.9F * sc);
        }

        if (once(10, t > 5.2F)) {
            snd(SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 1.2F);
            remember(0, hm.transformPosition(new Vector3f(0.0F, 0.6F, 0.0F)));
        }

        if (t > 5.2F) {
            sparks(mark[0][0], mark[0][1], mark[0][2], t - 5.2F, 34, 611, 1.5F, 0.8F, -1.5F, CYAN, WHITE);
        }
    }

    // ------------------------------------------------------------------ havada meditasyon

    private static void levitate() {
        float a = sm(0.0F, 0.8F, t) * (1.0F - sm(5.7F, 6.4F, t));
        float py = ch(MenuPose.PY);
        float cy = py + 1.0F;
        if (once(0, t > 0.05F)) {
            snd(SoundEvents.BEACON_ACTIVATE, 0.7F, 1.6F);
            snd(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 0.8F);
        }

        for (int i = 0; i < 4; i++) {
            if (once(8 + i, t > 1.0F + i * 0.75F)) {
                snd(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.8F + i * 0.2F);
            }
        }

        // yerdeki büyü çemberi
        float grow = DeathFx.eo(DeathFx.cl(t / 0.7F));
        float rot = t * 0.5F;
        glowDisc(0.0F, 0.0F, 1.5F * grow, VIOLET, 0.22F * a);
        ring(0.0F, 0.02F, 0.0F, 1.32F * grow, 0.07F, VIOLET, 0.9F * a);
        ring(0.0F, 0.02F, 0.0F, 1.12F * grow, 0.025F, CYAN, 0.8F * a);
        ring(0.0F, 0.02F, 0.0F, 0.62F * grow, 0.04F, VIOLET, 0.8F * a);
        for (int i = 0; i < 6; i++) {
            float a0 = rot + i * 1.0472F;
            float a1 = rot + (i + 2) * 1.0472F;
            line((float)Math.cos(a0) * 1.1F * grow, 0.022F, (float)Math.sin(a0) * 1.1F * grow, (float)Math.cos(a1) * 1.1F * grow, 0.022F, (float)Math.sin(a1) * 1.1F * grow, 0.035F, CYAN, 0.85F * a);
        }

        for (int i = 0; i < 3; i++) {
            float a0 = -rot * 1.6F + i * 2.0944F;
            float a1 = -rot * 1.6F + (i + 1) * 2.0944F;
            line((float)Math.cos(a0) * 0.6F * grow, 0.024F, (float)Math.sin(a0) * 0.6F * grow, (float)Math.cos(a1) * 0.6F * grow, 0.024F, (float)Math.sin(a1) * 0.6F * grow, 0.03F, WHITE, 0.8F * a);
        }

        for (int i = 0; i < 12; i++) {
            float aa = -rot * 0.7F + i * 0.5236F;
            float r0 = 1.15F * grow;
            float r1 = (i % 3 == 0 ? 1.45F : 1.3F) * grow;
            line((float)Math.cos(aa) * r0, 0.022F, (float)Math.sin(aa) * r0, (float)Math.cos(aa) * r1, 0.022F, (float)Math.sin(aa) * r1, 0.03F, VIOLET, 0.8F * a);
        }

        // ışık sütunu ve yükselen tanecikler
        for (int i = 0; i < 26; i++) {
            float k = (t * (0.28F + h(i * 3) * 0.2F) + h(i * 3 + 1)) % 1.0F;
            float aa = h(i * 3 + 2) * 6.2832F + t * 0.4F;
            float rad = 0.25F + h(i * 5 + 9) * 1.0F;
            float y = k * 3.2F;
            float x = (float)Math.cos(aa) * rad;
            float z = (float)Math.sin(aa) * rad;
            line(x, y, z, x, y + 0.16F, z, 0.03F, i % 2 == 0 ? CYAN : VIOLET, 0.8F * a * (float)Math.sin(k * Math.PI));
        }

        // çevrede dönen kristaller: yerden kalkar, sonda içe çöker
        float up = sm(0.5F, 1.4F, t);
        float in = sm(5.25F, 5.6F, t);
        float peak = pulse(2.9F, 3.3F, 4.3F, 4.9F, t);
        if (in < 0.999F) {
            for (int i = 0; i < 9; i++) {
                int orbit = i % 3;
                float sp = 1.3F + orbit * 0.35F + peak * 1.2F;
                float tiltX = orbit == 0 ? 0.0F : (orbit == 1 ? 0.6F : -0.6F);
                float tiltZ = orbit == 2 ? 0.35F : 0.0F;
                float rad = (0.85F + orbit * 0.08F) * (1.0F - in);
                for (int tail = 0; tail < 2; tail++) {
                    float ang = t * sp + i * 2.0944F / 1.0F + orbit * 0.7F - tail * 0.22F;
                    Vector3f v = new Vector3f((float)Math.cos(ang) * rad, 0.0F, (float)Math.sin(ang) * rad).rotateX(tiltX).rotateZ(tiltZ);
                    float gx = (float)Math.cos(i * 0.698F) * 1.2F;
                    float gz = (float)Math.sin(i * 0.698F) * 1.2F;
                    float x = gx + (v.x - gx) * up;
                    float y = 0.06F + (cy + v.y - 0.06F) * up;
                    float z = gz + (v.z - gz) * up;
                    if (tail == 0) {
                        float s = 0.038F * (1.0F - in) * (0.4F + 0.6F * sm(0.3F, 0.7F, t));
                        Matrix4f m = new Matrix4f(M).translate(x, y, z).rotateXYZ(t * 2.0F + i, t * 1.4F, 0.6F);
                        DeathFx.cube(w(), m, -s, -s * 1.7F, -s, s, s * 1.7F, s, 0xFF000000 | (orbit == 1 ? CYAN : VIOLET), FULL);
                        DeathFx.cube(w(), m, -s * 0.5F, -s * 2.1F, -s * 0.5F, s * 0.5F, s * 2.1F, s * 0.5F, 0xFFFFFFFF, FULL);
                        mark[0][0] = x;
                        mark[0][1] = y;
                        mark[0][2] = z;
                    } else {
                        line(mark[0][0], mark[0][1], mark[0][2], x, y, z, 0.07F, orbit == 1 ? CYAN : VIOLET, 0.5F * up * a);
                    }
                }
            }
        }

        // gövdeyi saran sakin mor aura
        for (int i = 0; i < 10; i++) {
            float aa = i * 0.628F - t * 0.4F;
            float flick = 0.8F + 0.2F * (float)Math.sin(t * 4.0F + i * 1.3F);
            tongue((float)Math.cos(aa) * 0.42F, py - 0.05F, (float)Math.sin(aa) * 0.42F, 1.5F * flick * a, 0.12F, (float)Math.sin(t * 1.5F + i) * 0.08F, i % 2 == 0 ? VIOLET : CYAN, 0.22F * a);
        }

        // karakterin çevresinde dikey dönen rün levhaları
        for (int i = 0; i < 5; i++) {
            float aa = t * 0.6F + i * 1.2566F;
            float rr = 0.92F;
            float x = (float)Math.cos(aa) * rr;
            float z = (float)Math.sin(aa) * rr;
            float y = cy + 0.25F + (float)Math.sin(t * 1.3F + i) * 0.12F;
            Matrix4f rm = new Matrix4f(M).translate(x, y, z).rotateY(-aa + (float)Math.PI / 2.0F);
            float sz = 0.11F * sm(0.8F, 1.4F, t) * (1.0F - in);
            if (sz > 0.01F) {
                int col = i % 2 == 0 ? CYAN : VIOLET;
                float al = 0.85F * a;
                DeathHard.gline(g(), rm, -sz, -sz, 0.0F, sz, -sz, 0.0F, 0.02F, col, al);
                DeathHard.gline(g(), rm, sz, -sz, 0.0F, sz, sz, 0.0F, 0.02F, col, al);
                DeathHard.gline(g(), rm, sz, sz, 0.0F, -sz, sz, 0.0F, 0.02F, col, al);
                DeathHard.gline(g(), rm, -sz, sz, 0.0F, -sz, -sz, 0.0F, 0.02F, col, al);
                // içteki işaret: her levhada farklı
                float q = sz * 0.6F;
                switch (i % 3) {
                    case 0 -> {
                        DeathHard.gline(g(), rm, -q, -q, 0.0F, q, q, 0.0F, 0.018F, WHITE, al);
                        DeathHard.gline(g(), rm, 0.0F, -q, 0.0F, 0.0F, q, 0.0F, 0.018F, WHITE, al);
                    }
                    case 1 -> {
                        DeathHard.gline(g(), rm, -q, q, 0.0F, 0.0F, -q, 0.0F, 0.018F, WHITE, al);
                        DeathHard.gline(g(), rm, 0.0F, -q, 0.0F, q, q, 0.0F, 0.018F, WHITE, al);
                        DeathHard.gline(g(), rm, -q * 0.5F, 0.0F, 0.0F, q * 0.5F, 0.0F, 0.0F, 0.018F, WHITE, al);
                    }
                    default -> {
                        DeathHard.gline(g(), rm, -q, 0.0F, 0.0F, q, 0.0F, 0.0F, 0.018F, WHITE, al);
                        DeathHard.gline(g(), rm, -q, q, 0.0F, -q, -q, 0.0F, 0.018F, WHITE, al);
                        DeathHard.gline(g(), rm, q, q, 0.0F, q, -q, 0.0F, 0.018F, WHITE, al);
                    }
                }

                DeathNew.box(g(), rm, -sz, -sz, -0.005F, sz, sz, 0.005F, col, 0.12F * a);
            }
        }

        eyes(CYAN, Math.max(0.35F * a * sm(1.0F, 1.5F, t), peak));

        // doruk: göğüsten yayılan halka
        if (once(1, t > 3.1F)) {
            snd(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.4F);
            snd(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F);
        }

        shock(0.0F, cy, 0.0F, t - 3.1F, 0.9F, 0.3F, 2.8F, CYAN);
        shock(0.0F, cy, 0.0F, t - 3.3F, 0.9F, 0.3F, 2.2F, VIOLET);
        if (peak > 0.01F) {
            ring(0.0F, cy + 0.95F, 0.0F, 0.3F + 0.03F * (float)Math.sin(t * 9.0F), 0.05F, WHITE, 0.8F * peak);
            glowDisc(0.0F, 0.0F, 1.6F, CYAN, 0.2F * peak);
        }

        // bitiş: kristaller içe çöker, parlar, yere iner
        if (once(2, t > 5.58F)) {
            snd(SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.9F);
            snd(SoundEvents.BEACON_DEACTIVATE, 0.7F, 1.5F);
            remember(1, new Vector3f(0.0F, cy, 0.0F));
        }

        float end = t - 5.58F;
        if (end > 0.0F) {
            glowDisc(0.0F, 0.0F, 2.4F, WHITE, 0.55F * (float)Math.exp(-end * 5.0F));
            shock(0.0F, mark[1][1], 0.0F, end, 0.6F, 0.2F, 2.4F, VIOLET);
            sparks(0.0F, mark[1][1], 0.0F, end, 40, 811, 2.2F, 0.85F, 2.0F, VIOLET, CYAN);
        }

        if (once(3, t > 6.1F)) {
            dust(0.0F, 0.0F, 12, 0.1F);
        }
    }
}
