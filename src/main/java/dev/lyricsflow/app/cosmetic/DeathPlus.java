package dev.lyricsflow.app.cosmetic;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Yeni ölüm animasyonları: 12 meteor, 13 UFO, 14 toza dönüşme, 15 hortum, 16 havai fişek, 17 örs, 18 ruh.
 * DeathMore'un sahnesini (C), figürünü (Fig) ve parçacıklarını kullanır.
 */
final class DeathPlus {
    static final int FIRST = 12;
    static final float[] END = {5.6F, 6.4F, 5.4F, 6.0F, 5.8F, 5.4F, 6.4F};
    static final int FULL = 15728880;
    static final float PI = (float)Math.PI;
    private static final float[] Q = new float[12];

    private DeathPlus() {
    }

    static float end(int kind) {
        return END[Math.max(0, Math.min(END.length - 1, kind - FIRST))];
    }

    static void draw(DeathMore.C c) {
        switch (c.f.kind) {
            case 12 -> meteor(c);
            case 13 -> ufo(c);
            case 14 -> dust(c);
            case 15 -> tornado(c);
            case 16 -> firework(c);
            case 17 -> anvil(c);
            default -> soul(c);
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    static float sin(float a) {
        return (float)Math.sin(a);
    }

    static float cos(float a) {
        return (float)Math.cos(a);
    }

    /** Kesik koni (dış yüzü aydınlanır). r0 ya da r1 sıfır olabilir. */
    static void frustum(VertexConsumer v, Matrix4f m, float y0, float r0, float y1, float r1, int seg, int col, int light) {
        for (int i = 0; i < seg; i++) {
            float a0 = i * 2.0F * PI / seg;
            float a1 = (i + 1) * 2.0F * PI / seg;
            float c0 = cos(a0);
            float s0 = sin(a0);
            float c1 = cos(a1);
            float s1 = sin(a1);
            if (r1 > 1.0E-4F) {
                DeathFx.tri(v, m, c0 * r0, y0, s0 * r0, c0 * r1, y1, s0 * r1, c1 * r1, y1, s1 * r1, col, light);
            }

            if (r0 > 1.0E-4F) {
                DeathFx.tri(v, m, c0 * r0, y0, s0 * r0, c1 * r1, y1, s1 * r1, c1 * r0, y0, s1 * r0, col, light);
            }
        }
    }

    /** Saydam ışık konisi: üstte a0, altta a1 saydamlık. */
    static void cone(VertexConsumer gb, Matrix4f m, float y0, float r0, float y1, float r1, int rgb, float a0, float a1, int seg) {
        if (a0 <= 0.003F && a1 <= 0.003F) {
            return;
        }

        int k0 = DeathFx.argb(rgb, a0);
        int k1 = DeathFx.argb(rgb, a1);
        for (int i = 0; i < seg; i++) {
            float b0 = i * 2.0F * PI / seg;
            float b1 = (i + 1) * 2.0F * PI / seg;
            Q[0] = cos(b0) * r0;
            Q[1] = y0;
            Q[2] = sin(b0) * r0;
            Q[3] = cos(b1) * r0;
            Q[4] = y0;
            Q[5] = sin(b1) * r0;
            Q[6] = cos(b1) * r1;
            Q[7] = y1;
            Q[8] = sin(b1) * r1;
            Q[9] = cos(b0) * r1;
            Q[10] = y1;
            Q[11] = sin(b0) * r1;
            DeathFx.gquad(gb, m, Q, k0, k0, k1, k1);
        }
    }

    static DeathMore.P spark(DeathMore.C c, float x, float y, float z, float vx, float vy, float vz, float size, int col, float glow) {
        DeathMore.S s = c.s;
        DeathMore.P p = new DeathMore.P();
        p.x = x;
        p.y = y;
        p.z = z;
        p.vx = vx;
        p.vy = vy;
        p.vz = vz;
        p.s = size;
        p.col = col;
        p.glow = glow;
        p.rel = c.t;
        p.seed = s.r.nextFloat();
        p.wx = (s.r.nextFloat() - 0.5F) * 12.0F;
        p.wz = (s.r.nextFloat() - 0.5F) * 12.0F;
        s.ps.add(p);
        return p;
    }

    /** Yerden dışarı saçılan toprak/taş parçaları. */
    static void debris(DeathMore.C c, int n, float speed, float up, float size, boolean hot) {
        DeathMore.S s = c.s;
        for (int i = 0; i < n; i++) {
            double a = s.r.nextDouble() * Math.PI * 2.0;
            float sp = speed * (0.25F + s.r.nextFloat());
            int kd = i % 3;
            int col = kd == 0 ? c.f.groundCol : (kd == 1 ? c.f.dirtCol : (hot ? 16747038 : DeathFx.mix(c.f.dirtCol, 0, 0.35F)));
            spark(
                c,
                (float)Math.cos(a) * 0.4F,
                0.08F + s.r.nextFloat() * 0.4F,
                (float)Math.sin(a) * 0.4F,
                (float)Math.cos(a) * sp,
                up * (0.3F + s.r.nextFloat()),
                (float)Math.sin(a) * sp,
                size * (0.5F + s.r.nextFloat()),
                col,
                hot && kd == 2 ? 1.0F : 0.0F
            );
        }
    }

    /** Vücudu altı parçaya ayırıp verilen noktadan savurur. */
    static void scatterAt(DeathMore.C c, float ox, float oy, float oz, float speed, float up, int tint) {
        DeathMore.S s = c.s;
        for (int i = 0; i < 6; i++) {
            DeathMore.P p = new DeathMore.P();
            p.part = i;
            p.x = ox + DeathMore.STAND[i][0];
            p.y = Math.max(0.3F, oy + DeathMore.STAND[i][1] - 1.0F);
            p.z = oz + DeathMore.STAND[i][2];
            double a = s.r.nextDouble() * Math.PI * 2.0;
            p.vx = (float)Math.cos(a) * speed * (0.5F + s.r.nextFloat());
            p.vz = (float)Math.sin(a) * speed * (0.5F + s.r.nextFloat());
            p.vy = up * (0.7F + s.r.nextFloat() * 0.6F);
            p.wx = (s.r.nextFloat() - 0.5F) * 14.0F;
            p.wz = (s.r.nextFloat() - 0.5F) * 14.0F;
            p.col = tint;
            s.ps.add(p);
        }
    }

    // ------------------------------------------------------------------ 12: meteor

    static void meteor(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float hit = 1.35F;
        float end = end(12);
        float fade = 1.0F - DeathFx.sm(end - 1.4F, end - 0.3F, t);
        if (s.once(0, true)) {
            c.sound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.5F);
            c.sound(SoundEvents.ELYTRA_FLYING, 0.6F, 1.7F);
        }

        if (t < hit) {
            float k = t / hit;
            float kk = k * k;
            // hedef halkası
            float r = 0.3F + 1.6F * (1.0F - k);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.014F, 0.0F, r - 0.09F, r, 16739125, 0.0F, 16739125, 0.75F * k, 30);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.012F, 0.0F, 0.0F, 1.3F, 16733440, (0.1F + 0.08F * sin(t * 30.0F)) * k, 16733440, 0.0F, 30);
            // göktaşı ve ateş kuyruğu
            float mx = 6.5F * (1.0F - kk);
            float my = 0.5F + 15.0F * (1.0F - kk);
            float mz = -4.0F * (1.0F - kk);
            float dx = 0.386F;
            float dy = 0.891F;
            float dz = -0.238F;
            DeathHard.gline(c.glow(), c.m, mx, my, mz, mx + dx * 4.2F, my + dy * 4.2F, mz + dz * 4.2F, 0.75F, 16731146, 0.5F);
            DeathHard.gline(c.glow(), c.m, mx, my, mz, mx + dx * 2.6F, my + dy * 2.6F, mz + dz * 2.6F, 0.42F, 16765803, 0.75F);
            DeathHard.gline(c.glow(), c.m, mx, my, mz, mx + dx * 1.1F, my + dy * 1.1F, mz + dz * 1.1F, 0.22F, 16777215, 0.9F);
            Matrix4f rm = new Matrix4f(c.m).translate(mx, my, mz).rotateXYZ(t * 7.0F, t * 5.0F, t * 3.0F);
            DeathFx.cube(c.white(), rm, -0.26F, -0.26F, -0.26F, 0.26F, 0.26F, 0.26F, 0xFF2A1410, FULL);
            Matrix4f rm2 = new Matrix4f(rm).rotateXYZ(0.8F, 0.6F, 0.3F);
            DeathFx.cube(c.white(), rm2, -0.22F, -0.22F, -0.22F, 0.22F, 0.22F, 0.22F, 0xFFFF7A1E, FULL);
            DeathNew.box(c.glow(), rm, -0.36F, -0.36F, -0.36F, 0.36F, 0.36F, 0.36F, 16747038, 0.45F);
            int n = (int)(c.dt * 80.0F + s.r.nextFloat());
            for (int i = 0; i < n; i++) {
                DeathMore.P p = spark(
                    c,
                    mx + (s.r.nextFloat() - 0.5F) * 0.4F,
                    my + (s.r.nextFloat() - 0.5F) * 0.4F,
                    mz + (s.r.nextFloat() - 0.5F) * 0.4F,
                    (s.r.nextFloat() - 0.5F) * 1.6F,
                    (s.r.nextFloat() - 0.2F) * 1.6F,
                    (s.r.nextFloat() - 0.5F) * 1.6F,
                    0.04F + s.r.nextFloat() * 0.05F,
                    i % 2 == 0 ? 16747038 : 16765803,
                    1.0F
                );
                p.grav = 3.0F;
                p.drag = 1.5F;
            }

            if (!c.fp) {
                float see = DeathFx.sm(0.25F, 0.6F, t);
                float cover = DeathFx.sm(0.7F, 1.1F, t);
                DeathMore.Fig fig = new DeathMore.Fig();
                fig.headX = -0.7F * see + 1.1F * cover;
                fig.armRX = -2.7F * cover;
                fig.armLX = -2.7F * cover;
                fig.armRZ = -0.3F * cover;
                fig.armLZ = -0.3F * cover;
                Matrix4f hm = DeathNew.hip(c, 0.703F - 0.1F * cover).translate(sin(t * 40.0F) * 0.015F * cover, 0.0F, 0.0F);
                fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 16752800, 0.5F * kk)), c.light);
            }
        } else {
            float b = t - hit;
            if (s.once(1, true)) {
                c.sound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.7F);
                c.sound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.4F, 0.8F);
                c.sound(SoundEvents.DEEPSLATE_BREAK, 1.6F, 0.6F);
                DeathNew.scatter(c, 4.2F, 4.6F, 6967368);
                debris(c, 150, 5.5F, 6.5F, 0.11F, true);
            }

            // parlama ve şok dalgaları
            float fl = (float)Math.exp(-b * 5.0F);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.03F, 0.0F, 0.0F, 4.0F, 16777215, 0.9F * fl, 16747038, 0.0F, 30);
            for (int i = 0; i < 2; i++) {
                float bb = b - i * 0.12F;
                if (bb > 0.0F) {
                    float rr = 0.3F + bb * (7.0F - i * 2.0F);
                    DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F + i * 0.004F, 0.0F, rr - 0.3F, rr, 16765803, 0.0F, 16777215, 0.8F * (1.0F - DeathFx.cl(bb / 0.8F)), 36);
                }
            }

            DeathFx.ringAround(c.glow(), c.m, 0.0F, 0.6F, 0.0F, 0.0F, 1.0F, 0.0F, 0.4F + b * 5.0F, 0.5F, 16747038, 0.6F * (1.0F - DeathFx.cl(b / 0.6F)));
            // yanık çukur
            float sink = DeathFx.sm(end - 1.3F, end - 0.3F, t);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.011F, 0.0F, 0.0F, 1.25F, 1313800, 0.85F * fade, 1313800, 0.55F * fade, 30);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.0105F, 0.0F, 1.25F, 1.9F, 1313800, 0.55F * fade, 1313800, 0.0F, 30);
            // çukurun kenarına fırlayan taşlar
            float pop = DeathFx.eo(DeathFx.cl(b / 0.25F));
            for (int i = 0; i < 14; i++) {
                float a = i / 14.0F * 6.283F + DeathFx.hashF(i * 3 + 1) * 0.3F;
                float r = 1.05F + DeathFx.hashF(i * 3 + 2) * 0.35F;
                float h = (0.1F + DeathFx.hashF(i * 3 + 3) * 0.16F) * pop;
                Matrix4f rm = new Matrix4f(c.m).translate(cos(a) * r, h * 0.6F - sink * 0.5F, sin(a) * r).rotateXYZ(DeathFx.hashF(i) * 3.0F, a, DeathFx.hashF(i + 7) * 2.0F);
                DeathFx.cube(c.white(), rm, -h, -h, -h, h, h, h, 0xFF000000 | (i % 2 == 0 ? c.f.dirtCol : DeathFx.mix(c.f.dirtCol, 0, 0.45F)), c.light);
            }

            // kor gibi parlayan çatlaklar
            float heat = (float)Math.exp(-b * 0.55F) * fade;
            for (int i = 0; i < 9; i++) {
                float a = i / 9.0F * 6.283F + DeathFx.hashF(i * 5 + 40) * 0.5F;
                float px = 0.0F;
                float pz = 0.0F;
                for (int j = 0; j < 3; j++) {
                    float len = 0.35F + DeathFx.hashF(i * 5 + j + 41) * 0.3F;
                    float a2 = a + (DeathFx.hashF(i * 7 + j + 50) - 0.5F) * 0.9F;
                    float nx = px + cos(a2) * len;
                    float nz = pz + sin(a2) * len;
                    DeathFx.strip(c.glow(), c.m, px, pz, nx, nz, 0.016F, 0.07F - j * 0.015F, j == 0 ? 16765803 : 16739125, 0.9F * heat * (1.0F - j * 0.25F));
                    px = nx;
                    pz = nz;
                }
            }

            // yere gömülü göktaşı
            Matrix4f rk = new Matrix4f(c.m).translate(0.0F, 0.08F - sink * 0.6F, 0.0F).rotateXYZ(0.5F, 0.8F, 0.3F);
            DeathFx.cube(c.white(), rk, -0.27F, -0.27F, -0.27F, 0.27F, 0.27F, 0.27F, DeathFx.mix(16742430, 2757648, DeathFx.sm(0.0F, 2.5F, b)), b < 2.0F ? FULL : c.light);
            DeathNew.box(c.glow(), rk, -0.33F, -0.33F, -0.33F, 0.33F, 0.33F, 0.33F, 16747038, 0.4F * heat);
            // duman
            for (int i = 0; i < 9; i++) {
                float k = (b * 0.35F + i / 9.0F) % 1.0F;
                float sz = 0.15F + k * 0.4F;
                float a = (1.0F - k) * 0.3F * DeathFx.sm(0.0F, 0.15F, k) * heat;
                if (a > 0.004F) {
                    Matrix4f sm = new Matrix4f(c.m).translate(sin(i * 2.4F + k * 3.0F) * 0.25F * k, 0.2F + k * 3.2F, cos(i * 1.7F + k * 2.0F) * 0.25F * k).rotateY(i + k * 2.0F);
                    DeathNew.box(c.glow(), sm, -sz, -sz, -sz, sz, sz, sz, 2105376, a);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 13: UFO

    static void saucer(DeathMore.C c, Matrix4f m, float t) {
        VertexConsumer w = c.white();
        frustum(w, m, -0.14F, 0.45F, 0.0F, 1.25F, 20, 0xFF7E8898, c.light);
        frustum(w, m, 0.0F, 1.25F, 0.07F, 1.25F, 20, 0xFF4A5260, c.light);
        frustum(w, m, 0.07F, 1.25F, 0.24F, 0.55F, 20, 0xFFB4BECC, c.light);
        frustum(w, m, 0.24F, 0.5F, 0.46F, 0.36F, 14, 0xFF7FE8FF, FULL);
        frustum(w, m, 0.46F, 0.36F, 0.56F, 0.0F, 14, 0xFFB8F4FF, FULL);
        for (int i = 0; i < 10; i++) {
            float a = i / 10.0F * 6.283F;
            boolean on = ((int)(t * 8.0F) + i) % 3 == 0;
            float x = cos(a) * 1.18F;
            float z = sin(a) * 1.18F;
            DeathFx.cube(w, m, x - 0.05F, 0.02F, z - 0.05F, x + 0.05F, 0.11F, z + 0.05F, on ? 0xFFFFF27A : 0xFF3BE86A, FULL);
        }

        DeathFx.disc(c.glow(), m, 0.0F, -0.142F, 0.0F, 0.0F, 0.45F, 10354614, 0.95F, 10354614, 0.95F, 16);
    }

    static void ufo(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float end = end(13);
        float H = 3.7F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.BEACON_ACTIVATE, 1.2F, 1.5F);
            c.sound(SoundEvents.ELYTRA_FLYING, 0.4F, 0.6F);
        }

        if (s.once(1, t > 0.9F)) {
            c.sound(SoundEvents.BEACON_POWER_SELECT, 1.4F, 0.6F);
            c.sound(SoundEvents.BEACON_AMBIENT, 1.6F, 1.4F);
        }

        if (s.once(2, t > 3.35F)) {
            c.sound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.7F);
            c.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 0.6F);
        }

        if (s.once(3, t > 4.0F)) {
            c.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6F, 0.6F);
            c.sound(SoundEvents.BEACON_DEACTIVATE, 1.2F, 1.3F);
        }

        float arrive = DeathFx.eo(DeathFx.cl(t / 0.9F));
        float leave = Math.max(0.0F, t - 4.0F);
        float away = DeathFx.cl(leave * 3.0F);
        float sx = (1.0F - arrive) * -5.0F + leave * leave * 14.0F;
        float sy = H + (1.0F - arrive) * 9.0F + 0.06F * sin(t * 3.0F) + leave * leave * leave * 45.0F;
        float sz = (1.0F - arrive) * 3.0F;
        if (sy < 45.0F) {
            Matrix4f um = new Matrix4f(c.m)
                .translate(sx, sy, sz)
                .rotateZ(0.12F * sin(t * 2.1F) * (1.0F - away) - away * 0.5F)
                .rotateX(0.08F * cos(t * 1.7F))
                .rotateY(t * 1.6F);
            saucer(c, um, t);
            if (leave > 0.05F) {
                float l0 = Math.max(0.0F, leave - 0.12F);
                DeathHard.gline(c.glow(), c.m, l0 * l0 * 14.0F, H + l0 * l0 * l0 * 45.0F, 0.0F, sx, sy, sz, 0.5F, 10354614, 0.5F);
            }
        }

        float beam = DeathFx.sm(0.9F, 1.1F, t) * (1.0F - DeathFx.sm(3.6F, 3.8F, t));
        if (beam > 0.01F) {
            float top = H - 0.14F;
            cone(c.glow(), c.m, top, 0.45F, 0.02F, 1.2F, 8257450, 0.34F * beam, 0.1F * beam, 20);
            cone(c.glow(), c.m, top, 0.25F, 0.02F, 0.7F, 13303773, 0.2F * beam, 0.05F * beam, 16);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.015F, 0.0F, 0.0F, 1.2F, 8257450, 0.4F * beam, 8257450, 0.12F * beam, 30);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.017F, 0.0F, 1.12F, 1.2F, 16777215, 0.5F * beam, 16777215, 0.5F * beam, 30);
            for (int i = 0; i < 4; i++) {
                float k = (t * 0.55F + i / 4.0F) % 1.0F;
                float y = 0.05F + k * (top - 0.1F);
                float r = 1.2F - 0.75F * (y / top);
                DeathFx.ringAround(c.glow(), c.m, 0.0F, y, 0.0F, 0.0F, 1.0F, 0.0F, r, 0.05F, 16777215, 0.45F * beam * sin(k * PI));
            }

            // ışının içinde yükselen toz
            for (int i = 0; i < 34; i++) {
                float k = (t * (0.3F + DeathFx.hashF(i * 4 + 1) * 0.4F) + DeathFx.hashF(i * 4 + 2)) % 1.0F;
                float y = k * top;
                float r = (1.2F - 0.75F * k) * (0.2F + 0.75F * DeathFx.hashF(i * 4 + 3));
                float a = DeathFx.hashF(i * 4 + 4) * 6.283F + t * 1.5F;
                float hs = (0.02F + 0.02F * DeathFx.hashF(i * 4 + 5)) * beam;
                float x = cos(a) * r;
                float z = sin(a) * r;
                DeathFx.cube(c.white(), c.m, x - hs, y - hs, z - hs, x + hs, y + hs, z + hs, i % 2 == 0 ? 0xFFCFFFE0 : 0xFF000000 | c.f.dirtCol, FULL);
            }
        }

        // figür: yukarı bakar, sonra ışında gevşeyip yükselir ve küçülerek gemiye girer
        if (!c.fp && t < 3.35F) {
            float see = DeathFx.sm(0.2F, 0.7F, t);
            float lift = DeathFx.sm(1.25F, 3.3F, t);
            float limp = DeathFx.sm(1.1F, 1.5F, t);
            float shrink = 1.0F - 0.8F * DeathFx.sm(2.9F, 3.35F, t);
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.headX = -0.75F * see * (1.0F - limp) - 0.4F * limp;
            fig.armRZ = 0.5F * limp;
            fig.armLZ = 0.5F * limp;
            fig.armRX = 0.25F * limp + 0.1F * sin(t * 2.3F);
            fig.armLX = 0.25F * limp - 0.1F * sin(t * 2.3F);
            fig.legRX = 0.3F * limp * sin(t * 2.6F);
            fig.legLX = -0.3F * limp * sin(t * 2.6F + 1.0F);
            Matrix4f hm = DeathNew.hip(c, 0.703F + (H - 1.3F) * lift).rotateY(limp * (t - 1.1F) * 1.4F).rotateX(-0.3F * limp).scale(shrink);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 10354614, 0.45F * beam)), beam > 0.5F ? FULL : c.light);
        }

        // yerde kalan yanık halka
        if (t > 3.7F) {
            float a = DeathFx.sm(3.7F, 4.0F, t) * (1.0F - DeathFx.sm(end - 1.2F, end - 0.2F, t));
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.011F, 0.0F, 0.95F, 1.2F, 1315860, 0.6F * a, 1315860, 0.6F * a, 30);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.0105F, 0.0F, 0.0F, 0.95F, 1315860, 0.16F * a, 1315860, 0.16F * a, 30);
        }
    }

    // ------------------------------------------------------------------ 14: toza dönüşme

    static final float[] DUST_AT = {2.45F, 1.95F, 0.85F, 1.25F, 1.55F, 1.75F};
    static final int[] DUST_COL = {9076596, 7234908, 11050126, 5525578, 12761258};

    static void dust(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        if (s.once(0, true)) {
            c.sound(SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.6F);
        }

        float look = DeathFx.sm(0.1F, 0.7F, t);
        float up = DeathFx.sm(1.5F, 2.3F, t);
        DeathMore.Fig fig = new DeathMore.Fig();
        fig.armRX = -1.15F * look;
        fig.armRZ = -0.25F * look;
        fig.armLX = -1.0F * DeathFx.sm(0.95F, 1.25F, t);
        fig.headX = 0.45F * look * (1.0F - up) - 0.4F * up;
        Matrix4f[] o = fig.mats(DeathNew.hip(c, 0.703F));
        Matrix4f[] lo = fig.mats(new Matrix4f().translate(0.0F, 0.703F, 0.0F));
        boolean show = !c.fp;
        Vector3f q = new Vector3f();
        for (int i = 0; i < 6; i++) {
            float k = DeathFx.cl((t - DUST_AT[i]) / 0.5F);
            if (s.once(1 + i, t > DUST_AT[i])) {
                c.sound(SoundEvents.SAND_BREAK, 0.9F, 0.7F + 0.1F * i);
                int n = i == 0 ? 110 : (i == 1 ? 130 : 70);
                int[] pt = DeathMore.PT[i];
                for (int j = 0; j < n; j++) {
                    q.set((s.r.nextFloat() - 0.5F) * pt[0] * 0.05859375F, (s.r.nextFloat() - 0.5F) * pt[1] * 0.05859375F, (s.r.nextFloat() - 0.5F) * pt[2] * 0.05859375F);
                    lo[i].transformPosition(q);
                    DeathMore.P p = spark(
                        c,
                        q.x,
                        q.y,
                        q.z,
                        0.9F + s.r.nextFloat() * 1.6F,
                        0.2F + s.r.nextFloat() * 1.0F,
                        (s.r.nextFloat() - 0.5F) * 0.8F,
                        0.035F + s.r.nextFloat() * 0.045F,
                        DUST_COL[s.r.nextInt(DUST_COL.length)],
                        0.0F
                    );
                    p.grav = 1.1F;
                    p.drag = 1.4F;
                    p.rel = t + s.r.nextFloat() * 0.5F;
                }
            }

            if (show && k < 1.0F) {
                Matrix4f pm = k > 0.0F ? new Matrix4f(o[i]).scale(1.0F - k * 0.85F, 1.0F - k, 1.0F - k * 0.85F) : o[i];
                DeathMore.part(c.skin(), pm, i, c.skinTint(DeathFx.mix(16777215, 9079434, k)), c.light);
            }
        }

        // rüzgâr çizgileri
        float wind = DeathFx.sm(0.7F, 1.0F, t) * (1.0F - DeathFx.sm(3.2F, 3.8F, t));
        for (int i = 0; i < 7; i++) {
            float k = (t * 0.6F + DeathFx.hashF(i * 3 + 1)) % 1.0F;
            float y = 0.3F + DeathFx.hashF(i * 3 + 2) * 1.6F;
            float x = -1.5F + k * 4.0F;
            float z = (DeathFx.hashF(i * 3 + 3) - 0.5F) * 1.4F;
            DeathHard.gline(c.glow(), c.m, x, y, z, x + 0.7F, y + 0.04F, z, 0.02F, 16777215, sin(k * PI) * 0.16F * wind);
        }
    }

    // ------------------------------------------------------------------ 15: hortum

    static float funnelR(float y) {
        return 0.22F + 0.36F * (float)Math.pow(Math.max(0.0F, y), 1.15);
    }

    static float swayX(float y, float t) {
        return sin(t * 2.0F + y * 0.9F) * 0.1F * y;
    }

    static float swayZ(float y, float t) {
        return cos(t * 1.6F + y * 0.7F) * 0.1F * y;
    }

    static void tornado(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float fling = 3.2F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.ELYTRA_FLYING, 1.0F, 0.5F);
            c.sound(SoundEvents.BREEZE_IDLE_AIR, 1.4F, 0.6F);
        }

        if (s.once(1, t > 1.3F)) {
            c.sound(SoundEvents.ELYTRA_FLYING, 1.0F, 0.65F);
            c.sound(SoundEvents.BREEZE_WHIRL, 1.4F, 0.7F);
        }

        if (s.once(2, t > 2.5F)) {
            c.sound(SoundEvents.ELYTRA_FLYING, 1.0F, 0.8F);
        }

        float on = DeathFx.eo(DeathFx.cl(t / 0.8F)) * (1.0F - DeathFx.sm(3.7F, 4.5F, t));
        float ht = 4.6F * on;
        if (on > 0.01F) {
            for (int i = 0; i < 16; i++) {
                float y = (i + 0.5F) / 16.0F * ht;
                float r = funnelR(y) * (0.6F + 0.4F * on);
                float cx = swayX(y, t);
                float cz = swayZ(y, t);
                DeathFx.ringAround(c.glow(), c.m, cx, y, cz, 0.0F, 1.0F, 0.0F, r, 0.22F + y * 0.05F, 13684944, 0.2F * on);
                DeathFx.ringAround(c.glow(), c.m, cx, y + 0.1F, cz, 0.12F * sin(t * 3.0F + i), 1.0F, 0.12F * cos(t * 2.3F + i), r * 0.82F, 0.1F, 16777215, 0.16F * on);
            }

            // savrulan toprak, taş ve yapraklar
            for (int i = 0; i < 110; i++) {
                float y = (DeathFx.hashF(i * 5 + 1) + t * (0.12F + 0.2F * DeathFx.hashF(i * 5 + 2))) % 1.0F * ht;
                float r = funnelR(y) * (0.75F + 0.5F * DeathFx.hashF(i * 5 + 3));
                float a = DeathFx.hashF(i * 5 + 4) * 6.283F + t * (9.0F / (0.6F + r));
                float hs = (0.025F + 0.045F * DeathFx.hashF(i * 5 + 5)) * on;
                int kd = i % 4;
                int col = kd == 0 ? c.f.groundCol : (kd == 1 ? c.f.dirtCol : (kd == 2 ? 9079434 : 5208634));
                Matrix4f pm = new Matrix4f(c.m).translate(swayX(y, t) + cos(a) * r, y + 0.05F, swayZ(y, t) + sin(a) * r).rotateXYZ(t * 5.0F + i, t * 3.0F, i);
                DeathFx.cube(c.white(), pm, -hs, -hs, -hs, hs, hs, hs, 0xFF000000 | col, c.light);
            }

            DeathFx.disc(c.glow(), c.m, 0.0F, 0.013F, 0.0F, 0.2F, 1.5F, 12103320, 0.35F * on, 12103320, 0.0F, 30);
        }

        // figür: önce direnir, sonra hortuma kapılıp dönerek yükselir
        float lift = DeathFx.sm(0.6F, 3.0F, t);
        float fy = 0.703F + lift * lift * 2.7F;
        float fa = t * t * 1.6F;
        float fx = cos(fa) * 0.75F * lift + swayX(fy, t);
        float fz = sin(fa) * 0.75F * lift + swayZ(fy, t);
        if (!c.fp && t < fling) {
            float fl = sin(t * 11.0F) * 0.6F * lift;
            float brace = DeathFx.sm(0.1F, 0.6F, t);
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.armRX = -1.4F * lift + fl;
            fig.armLX = -1.4F * lift - fl;
            fig.armRZ = 0.6F * brace;
            fig.armLZ = 0.6F * brace;
            fig.legRX = fl * 0.8F;
            fig.legLX = -fl * 0.8F;
            fig.headX = -0.3F * lift;
            Matrix4f hm = DeathNew.hip(c, fy).translate(fx, 0.0F, fz).rotateY(-fa).rotateX(lift * 1.1F + sin(t * 4.0F) * 0.3F * lift).rotateZ(lift * t * 2.0F);
            fig.draw(c.skin(), hm, c.skinTint(16777215), c.light);
        }

        if (s.once(4, t > fling)) {
            c.sound(SoundEvents.WIND_CHARGE_BURST.value(), 2.0F, 0.7F);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.5F);
            if (!c.fp) {
                scatterAt(c, fx, fy, fz, 6.0F, 3.0F, 16777215);
            }

            debris(c, 60, 3.0F, 3.0F, 0.07F, false);
        }
    }

    // ------------------------------------------------------------------ 16: havai fişek

    static final int[][] FW = {{16731501, 16765286}, {5101823, 16777215}, {10182117, 15817653}, {8191851, 16773754}};

    static void shell(DeathMore.C c, float cx, float cy, float cz, float b, int n, float rad, int col1, int col2, int seed) {
        float life = 1.0F - DeathFx.sm(1.3F, 2.4F, b);
        if (life <= 0.01F) {
            return;
        }

        float b0 = Math.max(0.0F, b - 0.09F);
        float d = 1.0F - (float)Math.exp(-b * 2.8F);
        float d0 = 1.0F - (float)Math.exp(-b0 * 2.8F);
        float sag = 0.9F * b * b;
        float sag0 = 0.9F * b0 * b0;
        // iki geçiş: önce bütün izler, sonra bütün kıvılcımlar (tampon her seferinde değişmesin)
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer vc = pass == 0 ? c.glow() : c.white();
            for (int i = 0; i < n; i++) {
                float u = 1.0F - 2.0F * (i + 0.5F) / n;
                float rr = (float)Math.sqrt(1.0F - u * u);
                float ph = i * 2.399963F;
                float sp = rad * (0.85F + 0.3F * DeathFx.hashF(seed + i));
                float dx = rr * cos(ph) * sp;
                float dy = u * sp;
                float dz = rr * sin(ph) * sp;
                float x = cx + dx * d;
                float y = cy + dy * d - sag;
                float z = cz + dz * d;
                int col = i % 3 == 0 ? col2 : col1;
                float tw = b > 0.9F ? 0.5F + 0.5F * sin(b * 30.0F + i * 1.7F) : 1.0F;
                if (pass == 0) {
                    DeathHard.gline(vc, c.m, cx + dx * d0, cy + dy * d0 - sag0, cz + dz * d0, x, y, z, 0.05F, col, 0.7F * life * tw);
                } else {
                    float hs = 0.035F * life * (0.6F + 0.4F * tw);
                    DeathFx.cube(vc, c.m, x - hs, y - hs, z - hs, x + hs, y + hs, z + hs, DeathFx.mix(col, 16777215, 0.4F), FULL);
                }
            }
        }
    }

    static void firework(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float go = 0.85F;
        float boom = 1.95F;
        float acc = 11.0F;
        float fly = Math.max(0.0F, Math.min(t, boom) - go);
        float fy = 0.5F * acc * fly * fly;
        if (s.once(0, true)) {
            c.sound(SoundEvents.TNT_PRIMED, 1.0F, 1.4F);
            s.boltAt = s.r.nextInt(FW.length);
        }

        if (s.once(1, t > go)) {
            c.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 2.0F, 0.9F);
        }

        if (t < boom) {
            float wx = sin(fly * 14.0F) * 0.12F * fly;
            float wz = cos(fly * 11.0F) * 0.1F * fly;
            Matrix4f rm = new Matrix4f(c.m).translate(wx, fy, wz - 0.24F);
            DeathFx.cube(c.white(), rm, -0.09F, 0.75F, -0.09F, 0.09F, 1.55F, 0.09F, 0xFFD8343A, c.light);
            DeathFx.cube(c.white(), rm, -0.095F, 1.05F, -0.095F, 0.095F, 1.15F, 0.095F, 0xFFF4F4F4, c.light);
            frustum(c.white(), new Matrix4f(rm).translate(0.0F, 1.55F, 0.0F), 0.0F, 0.13F, 0.28F, 0.0F, 8, 0xFFFFD166, c.light);
            DeathFx.cube(c.white(), rm, -0.012F, 0.1F, -0.012F, 0.012F, 0.75F, 0.012F, 0xFF8A6A3A, c.light);
            float ex = wx;
            float ey = fy + 0.74F;
            float ez = wz - 0.24F;
            if (t < go) {
                float hs = 0.03F + 0.02F * sin(t * 50.0F);
                DeathFx.cube(c.white(), c.m, ex - hs, ey - hs, ez - hs, ex + hs, ey + hs, ez + hs, 0xFFFFE27A, FULL);
                if (s.r.nextFloat() < c.dt * 40.0F) {
                    spark(c, ex, ey, ez, (s.r.nextFloat() - 0.5F) * 1.5F, s.r.nextFloat() * 1.5F, (s.r.nextFloat() - 0.5F) * 1.5F, 0.03F, 16769658, 1.0F);
                }
            } else {
                DeathHard.gline(c.glow(), c.m, ex, ey, ez, ex, ey - 1.3F, ez, 0.22F, 16747038, 0.7F);
                DeathHard.gline(c.glow(), c.m, ex, ey, ez, ex, ey - 0.7F, ez, 0.12F, 16773754, 0.9F);
                int n = (int)(c.dt * 90.0F + s.r.nextFloat());
                for (int i = 0; i < n; i++) {
                    DeathMore.P p = spark(
                        c, ex, ey - 0.2F, ez, (s.r.nextFloat() - 0.5F) * 1.2F, -1.0F - s.r.nextFloat() * 2.0F, (s.r.nextFloat() - 0.5F) * 1.2F, 0.03F + s.r.nextFloat() * 0.03F,
                        i % 2 == 0 ? 16769658 : 16747038, 1.0F
                    );
                    p.grav = 5.0F;
                }
            }

            if (!c.fp) {
                float panic = DeathFx.sm(0.15F, 0.5F, t) * (t < go ? 1.0F : 0.0F);
                float air = DeathFx.cl(fly / 0.2F);
                float fl = sin(t * 18.0F) * 0.5F;
                DeathMore.Fig fig = new DeathMore.Fig();
                fig.headX = 0.45F * air - 0.2F * panic;
                fig.armRX = (-0.7F + fl) * panic + 0.25F * air;
                fig.armLX = (-0.7F - fl) * panic + 0.25F * air;
                fig.armRZ = 0.25F * air;
                fig.armLZ = 0.25F * air;
                fig.legRX = 0.35F * air * sin(t * 9.0F);
                fig.legLX = -0.35F * air * sin(t * 9.0F);
                Matrix4f hm = DeathNew.hip(c, 0.703F + fy).translate(wx, 0.0F, wz).rotateY(fly * fly * 5.0F);
                fig.draw(c.skin(), hm, c.skinTint(16777215), c.light);
            }
        } else {
            float b = t - boom;
            int[] pal = FW[Math.max(0, Math.min(FW.length - 1, (int)s.boltAt))];
            if (s.once(2, true)) {
                c.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3.0F, 1.0F);
                c.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 2.0F, 0.8F);
            }

            if (s.once(3, b > 0.3F)) {
                c.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 2.5F, 1.2F);
                c.sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 3.0F, 1.0F);
            }

            if (s.once(4, b > 0.55F)) {
                c.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 2.5F, 1.0F);
            }

            float cy = fy + 1.0F;
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.015F, 0.0F, 0.0F, 5.0F, pal[0], 0.3F * (float)Math.exp(-b * 2.5F), pal[0], 0.0F, 30);
            shell(c, 0.0F, cy, 0.0F, b, 130, 3.3F, pal[0], pal[1], 11);
            if (b > 0.3F) {
                shell(c, 0.7F, cy + 0.7F, -0.5F, b - 0.3F, 70, 2.0F, pal[1], 16777215, 301);
            }

            if (b > 0.55F) {
                shell(c, -0.8F, cy - 0.5F, 0.6F, b - 0.55F, 70, 2.2F, 16777215, pal[0], 601);
            }
        }
    }

    // ------------------------------------------------------------------ 17: örs

    static void anvilMesh(DeathMore.C c, Matrix4f m) {
        VertexConsumer w = c.white();
        DeathFx.cube(w, m, -0.46F, 0.0F, -0.46F, 0.46F, 0.22F, 0.46F, 0xFF3A3A42, c.light);
        DeathFx.cube(w, m, -0.32F, 0.22F, -0.3F, 0.32F, 0.3F, 0.3F, 0xFF2C2C33, c.light);
        DeathFx.cube(w, m, -0.18F, 0.3F, -0.22F, 0.18F, 0.62F, 0.22F, 0xFF3A3A42, c.light);
        DeathFx.cube(w, m, -0.62F, 0.62F, -0.36F, 0.62F, 1.0F, 0.36F, 0xFF50505A, c.light);
        DeathFx.cube(w, m, -0.62F, 1.0F, -0.36F, 0.62F, 1.03F, 0.36F, 0xFF6A6A76, c.light);
    }

    static void anvil(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float end = end(17);
        float hit = 0.95F;
        float flat = 0.09F;
        float b = t - hit;
        if (s.once(0, true)) {
            c.sound(SoundEvents.ARROW_SHOOT, 1.4F, 0.4F);
        }

        float sink = DeathFx.sm(end - 1.3F, end - 0.2F, t);
        float k = DeathFx.cl(t / hit);
        float bounce = b > 0.0F ? 0.22F * Math.abs(sin(b * 9.0F)) * (float)Math.exp(-b * 5.0F) : 0.0F;
        float ay = t < hit ? flat + 13.0F * (1.0F - k * k) : flat + bounce - sink * 1.5F;
        float sy = Math.min(1.0F, ay / 1.88F);
        if (b > 0.0F) {
            sy = flat / 1.88F;
        }

        // büyüyen gölge
        if (t < hit) {
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.012F, 0.0F, 0.0F, 0.25F + 0.6F * k, 0, 0.55F * k, 0, 0.3F * k, 24);
        }

        if (!c.fp) {
            float see = DeathFx.sm(0.3F, 0.55F, t);
            float cover = DeathFx.sm(0.6F, 0.85F, t);
            float wide = 1.0F + (1.0F - sy) * 0.7F;
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.headX = -0.8F * see * (b > 0.0F ? 0.0F : 1.0F);
            fig.armRX = b > 0.0F ? 0.0F : -2.6F * cover;
            fig.armLX = fig.armRX;
            fig.armRZ = b > 0.0F ? 1.35F : 0.0F;
            fig.armLZ = fig.armRZ;
            Matrix4f hm = new Matrix4f(c.m).translate(0.0F, -sink * 0.3F, 0.0F).scale(wide, sy, wide).translate(0.0F, 0.703F, 0.0F);
            fig.draw(c.skin(), hm, c.skinTint(16777215), c.light);
        }

        anvilMesh(c, new Matrix4f(c.m).translate(0.0F, ay, 0.0F).rotateY(0.5F).rotateZ(b > 0.0F ? 0.0F : (1.0F - k) * 0.5F));
        if (b > 0.0F) {
            if (s.once(1, true)) {
                c.sound(SoundEvents.ANVIL_LAND, 2.0F, 0.75F);
                c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.5F);
                debris(c, 80, 4.0F, 2.4F, 0.08F, false);
            }

            float fade = 1.0F - sink;
            float rr = 0.5F + b * 4.0F;
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, 0.0F, rr - 0.35F, rr, 13616820, 0.0F, 13616820, 0.5F * (1.0F - DeathFx.cl(b / 0.6F)), 30);
            // yerdeki çatlaklar
            for (int i = 0; i < 8; i++) {
                float a = i / 8.0F * 6.283F + DeathFx.hashF(i * 5 + 60) * 0.5F;
                float px = cos(a) * 0.5F;
                float pz = sin(a) * 0.5F;
                for (int j = 0; j < 3; j++) {
                    float len = 0.3F + DeathFx.hashF(i * 5 + j + 61) * 0.3F;
                    float a2 = a + (DeathFx.hashF(i * 7 + j + 70) - 0.5F) * 0.9F;
                    float nx = px + cos(a2) * len;
                    float nz = pz + sin(a2) * len;
                    DeathFx.strip(c.glow(), c.m, px, pz, nx, nz, 0.013F, 0.06F - j * 0.014F, 986895, 0.75F * fade * DeathFx.cl(b / 0.1F));
                    px = nx;
                    pz = nz;
                }
            }

            // başının üstünde dönen yıldızlar
            float st = DeathFx.sm(0.15F, 0.4F, b) * (1.0F - DeathFx.sm(2.4F, 2.9F, b));
            if (st > 0.01F) {
                for (int pass = 0; pass < 2; pass++) {
                    for (int i = 0; i < 5; i++) {
                        float a = b * 4.5F + i * 1.2566F;
                        float x = cos(a) * 0.55F;
                        float z = sin(a) * 0.55F;
                        float y = ay + 1.3F + 0.05F * sin(b * 6.0F + i);
                        if (pass == 0) {
                            float hs = 0.06F * st;
                            Matrix4f sm = new Matrix4f(c.m).translate(x, y, z).rotateY(-a).rotateZ(0.785F + b * 3.0F);
                            DeathFx.cube(c.white(), sm, -hs, -hs, -hs * 0.4F, hs, hs, hs * 0.4F, 0xFFFFE066, FULL);
                        } else {
                            DeathHard.gline(c.glow(), c.m, x, y, z, cos(a - 0.5F) * 0.55F, y, sin(a - 0.5F) * 0.55F, 0.04F, 16769126, 0.4F * st);
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ 18: ruh

    static void ghostPart(VertexConsumer gb, Matrix4f m, int i, int rgb, float a) {
        float w = DeathMore.PT[i][0] * 0.05859375F / 2.0F;
        float h = DeathMore.PT[i][1] * 0.05859375F / 2.0F;
        float d = DeathMore.PT[i][2] * 0.05859375F / 2.0F;
        DeathNew.box(gb, m, -w, -h, -d, w, h, d, rgb, a);
    }

    static void soul(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float end = end(18);
        if (s.once(0, true)) {
            c.sound(SoundEvents.PLAYER_HURT, 0.8F, 0.7F);
        }

        if (s.once(1, t > 1.25F)) {
            c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.8F);
            c.sound(SoundEvents.SOUL_ESCAPE.value(), 2.0F, 0.9F);
        }

        if (s.once(2, t > 2.4F)) {
            c.sound(SoundEvents.BEACON_POWER_SELECT, 0.9F, 1.6F);
        }

        if (s.once(3, t > 4.3F)) {
            c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.4F);
            c.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 0.5F);
        }

        // beden: dizlerinin üstüne çöker, yüzüstü yere düşer ve solar
        float kn = DeathFx.sm(0.0F, 0.6F, t);
        float fl = DeathFx.cl((t - 0.6F) / 0.55F);
        fl *= fl;
        float sinkB = DeathFx.sm(end - 1.4F, end - 0.3F, t);
        if (!c.fp) {
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.armRX = DeathFx.lerp(-1.2F * kn, -2.8F, fl);
            fig.armLX = fig.armRX;
            fig.armRZ = -0.5F * kn * (1.0F - fl);
            fig.armLZ = fig.armRZ;
            fig.headX = 0.5F * kn * (1.0F - fl);
            Matrix4f hm = DeathNew.hip(c, DeathFx.lerp(0.703F - 0.12F * kn, 0.14F, fl) - sinkB * 0.4F).rotateX(1.5F * fl);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 9410470, 0.7F * DeathFx.sm(1.0F, 2.2F, t))), c.light);
        }

        // gökten inen ışık
        float beam = DeathFx.sm(1.1F, 1.7F, t) * (1.0F - DeathFx.sm(end - 1.6F, end - 0.5F, t));
        cone(c.glow(), c.m, 9.0F, 0.75F, 0.02F, 0.95F, 16774358, 0.0F, 0.2F * beam, 18);
        cone(c.glow(), c.m, 9.0F, 0.4F, 0.02F, 0.5F, 16777215, 0.0F, 0.14F * beam, 14);
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.014F, 0.0F, 0.0F, 1.3F, 16774358, 0.3F * beam, 16774358, 0.0F, 30);
        for (int i = 0; i < 36; i++) {
            float k = (t * (0.18F + 0.25F * DeathFx.hashF(i * 4 + 1)) + DeathFx.hashF(i * 4 + 2)) % 1.0F;
            float y = k * 5.5F;
            float a = DeathFx.hashF(i * 4 + 3) * 6.283F + t * 0.8F;
            float r = 0.15F + 0.7F * DeathFx.hashF(i * 4 + 4);
            float hs = (0.018F + 0.02F * DeathFx.hashF(i * 4 + 5)) * beam * sin(k * PI);
            if (hs > 0.004F) {
                float x = cos(a) * r;
                float z = sin(a) * r;
                DeathFx.cube(c.white(), c.m, x - hs, y - hs, z - hs, x + hs, y + hs, z + hs, 0xFFFFF6DC, FULL);
            }
        }

        // ruh: bedenden doğrulup ışığın içinde yükselir
        float gt = t - 1.25F;
        if (gt > 0.0F) {
            float rise = DeathFx.cl(gt / 3.5F);
            float re = rise * rise * (3.0F - 2.0F * rise);
            float up = DeathFx.sm(0.0F, 0.9F, gt);
            float ga = DeathFx.sm(0.0F, 0.35F, gt) * (1.0F - DeathFx.sm(0.72F, 1.0F, rise)) * 0.55F;
            if (ga > 0.004F) {
                DeathMore.Fig gf = new DeathMore.Fig();
                gf.armRZ = 0.45F + 0.1F * sin(t * 2.0F);
                gf.armLZ = gf.armRZ;
                gf.armRX = -0.3F;
                gf.armLX = -0.3F;
                gf.headX = -0.45F * up;
                Matrix4f gm = DeathNew.hip(c, 0.65F + re * 5.0F)
                    .translate(sin(t * 1.7F) * 0.14F * re, 0.0F, 0.3F * (1.0F - up))
                    .rotateX(1.5F * (1.0F - up))
                    .rotateY(sin(t * 0.9F) * 0.4F * re);
                Matrix4f[] o = gf.mats(gm);
                for (int i = 0; i < 4; i++) {
                    ghostPart(c.glow(), o[i], i, 12577279, ga);
                }

                for (int j = 0; j < 5; j++) {
                    float k = j / 5.0F;
                    float w = 0.22F * (1.0F - k * 0.8F);
                    Matrix4f tm = new Matrix4f(gm).translate(sin(t * 3.2F + j * 0.9F) * 0.05F * j, -0.08F - j * 0.17F, 0.0F);
                    DeathNew.box(c.glow(), tm, -w, -0.09F, -w * 0.55F, w, 0.09F, w * 0.55F, 12577279, ga * (1.0F - k * 0.6F));
                }

                DeathFx.ringAround(c.glow(), o[0], 0.0F, 0.42F, 0.0F, 0.0F, 1.0F, 0.0F, 0.2F, 0.045F, 16769658, Math.min(1.0F, ga * 2.2F));
            }
        }
    }
}
