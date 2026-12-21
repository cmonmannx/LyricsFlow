package dev.lyricsflow.app.cosmetic;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;

/**
 * Yeni ölüm animasyonları: 7 kara delik, 8 kılıç yağmuru, 9 buz kırılması, 10 mezar, 11 bitcoin.
 * DeathMore'un sahnesini (C), figürünü (Fig) ve parçacıklarını kullanır.
 */
final class DeathNew {
    static final int FIRST = 7;
    static final float[] END = {5.4F, 5.6F, 5.6F, 6.4F, 6.4F};
    static final int FULL = 15728880;

    private DeathNew() {
    }

    static float end(int kind) {
        return END[Math.max(0, Math.min(END.length - 1, kind - FIRST))];
    }

    static void draw(DeathMore.C c) {
        switch (c.f.kind) {
            case 7 -> hole(c);
            case 8 -> swords(c);
            case 9 -> ice(c);
            case 10 -> grave(c);
            default -> bitcoin(c);
        }
    }

    static Matrix4f hip(DeathMore.C c, float y) {
        return new Matrix4f(c.m).translate(0.0F, y, 0.0F);
    }

    /** Vücudu altı parçaya ayırıp savurur. */
    static void scatter(DeathMore.C c, float speed, float up, int tint) {
        DeathMore.S s = c.s;
        for (int i = 0; i < 6; i++) {
            DeathMore.P p = new DeathMore.P();
            p.part = i;
            p.x = DeathMore.STAND[i][0];
            p.y = DeathMore.STAND[i][1];
            p.z = DeathMore.STAND[i][2];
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

    // ------------------------------------------------------------------ 7: kara delik

    static void hole(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float hy = 2.7F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.BEACON_ACTIVATE, 1.4F, 0.5F);
            c.sound(SoundEvents.PORTAL_TRIGGER, 0.5F, 1.6F);
        }

        if (s.once(1, t > 0.7F)) {
            c.sound(SoundEvents.ENDERMAN_SCREAM, 0.7F, 0.6F);
        }

        if (s.once(2, t > 2.55F)) {
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.6F);
            c.sound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F);
            c.sound(SoundEvents.BEACON_DEACTIVATE, 1.4F, 0.7F);
        }

        float grow = DeathFx.eo(DeathFx.cl(t / 0.6F));
        float collapse = DeathFx.sm(2.3F, 2.6F, t);
        float rad = 0.42F * grow * (1.0F - collapse) * (1.0F + 0.05F * (float)Math.sin(t * 17.0F));
        // yerdeki gölge ve çekim halkaları
        float pullA = grow * (1.0F - DeathFx.sm(2.4F, 3.0F, t));
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.012F, 0.0F, 0.0F, 1.9F, 657941, 0.75F * pullA, 657941, 0.0F, 30);
        for (int i = 0; i < 3; i++) {
            float k = (t * 0.9F + i / 3.0F) % 1.0F;
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.016F, 0.0F, 2.2F * (1.0F - k), 2.2F * (1.0F - k) + 0.07F, 9520895, 0.0F, 9520895, 0.5F * pullA * k, 30);
        }

        if (rad > 0.01F) {
            // yığılma diski: üç eğik, dönen parlak halka
            for (int i = 0; i < 3; i++) {
                float a = t * (2.2F + i * 0.9F) + i * 2.1F;
                float dx = (float)Math.sin(a) * 0.5F;
                float dz = (float)Math.cos(a) * 0.5F;
                int col = i == 0 ? 16755520 : (i == 1 ? 12277247 : 6336255);
                DeathFx.ringAround(c.glow(), c.m, 0.0F, hy, 0.0F, dx, 1.0F, dz, rad * (1.9F + i * 0.55F), rad * 0.5F, col, 0.8F);
            }

            // çekirdek: kapkara küp, iki eksende döner
            Matrix4f core = new Matrix4f(c.m).translate(0.0F, hy, 0.0F).rotateY(t * 3.0F).rotateX(t * 2.1F);
            DeathFx.cube(c.white(), core, -rad, -rad, -rad, rad, rad, rad, 0xFF050308, 0);
            Matrix4f core2 = new Matrix4f(c.m).translate(0.0F, hy, 0.0F).rotateY(-t * 2.3F + 0.8F).rotateZ(t * 1.7F);
            DeathFx.cube(c.white(), core2, -rad * 0.92F, -rad * 0.92F, -rad * 0.92F, rad * 0.92F, rad * 0.92F, rad * 0.92F, 0xFF0B0612, 0);
        }

        // yerden kopan parçalar sarmal çizerek deliğe girer
        for (int i = 0; i < 90; i++) {
            float st = 0.25F + DeathFx.hashF(i * 5 + 1) * 1.9F;
            float k = (t - st) / 0.85F;
            if (k > 0.0F && k < 1.0F) {
                float kk = k * k;
                float r0 = 0.5F + DeathFx.hashF(i * 5 + 2) * 1.6F;
                float a = DeathFx.hashF(i * 5 + 3) * 6.283F + kk * 7.0F;
                float r = r0 * (1.0F - kk);
                float y = 0.05F + (hy - 0.05F) * DeathFx.eo(k);
                float sz = (0.035F + DeathFx.hashF(i * 5 + 4) * 0.06F) * (1.0F - kk * 0.7F);
                int col = i % 3 == 0 ? c.f.groundCol : (i % 3 == 1 ? c.f.dirtCol : 9520895);
                Matrix4f pm = new Matrix4f(c.m).translate((float)Math.cos(a) * r, y, (float)Math.sin(a) * r).rotateXYZ(k * 9.0F, i, k * 6.0F);
                DeathFx.cube(c.white(), pm, -sz, -sz, -sz, sz, sz, sz, 0xFF000000 | col, i % 3 == 2 ? FULL : c.light);
            }
        }

        // figür: havalanır, döner, uzayıp incelerek yutulur
        if (!c.fp && t < 2.35F) {
            float lift = DeathFx.sm(0.45F, 2.2F, t);
            float eat = DeathFx.sm(1.35F, 2.3F, t);
            float y = 0.703F + lift * lift * (hy - 1.0F);
            float sx = 1.0F - 0.85F * eat;
            float sy = (1.0F + 1.1F * DeathFx.sm(1.0F, 1.8F, t)) * (1.0F - eat * 0.9F);
            DeathMore.Fig fig = new DeathMore.Fig();
            float flail = (float)Math.sin(t * 13.0F) * 0.5F * (1.0F - eat);
            fig.armRX = -2.7F * lift + flail;
            fig.armLX = -2.7F * lift - flail;
            fig.legRX = 0.5F * flail;
            fig.legLX = -0.5F * flail;
            fig.headX = -0.5F * lift;
            Matrix4f hm = hip(c, y).rotateY(lift * lift * 16.0F).scale(sx, sy, sx);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 5252976, eat)), c.light);
        }

        // çöküş: parlama, şok halkası, düşen kıvılcımlar
        float boom = t - 2.55F;
        if (boom > 0.0F) {
            float fl = (float)Math.exp(-boom * 4.0F);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, 0.0F, 0.0F, 3.0F, 14531327, 0.8F * fl, 9520895, 0.0F, 30);
            float rr = 0.3F + boom * 3.2F;
            float ra = 1.0F - DeathFx.cl(boom / 0.7F);
            DeathFx.ringAround(c.glow(), c.m, 0.0F, hy, 0.0F, 0.0F, 1.0F, 0.0F, rr, 0.22F, 14531327, 0.85F * ra);
            DeathFx.ringAround(c.glow(), c.m, 0.0F, hy, 0.0F, 0.0F, 1.0F, 0.0F, rr * 0.6F, 0.14F, 16755520, 0.7F * ra);
            for (int i = 0; i < 46; i++) {
                float a = DeathFx.hashF(i * 3 + 9) * 6.283F;
                float sp = 1.0F + DeathFx.hashF(i * 3 + 10) * 3.2F;
                float vy = (DeathFx.hashF(i * 3 + 11) - 0.3F) * 4.0F;
                float d = 1.0F - (float)Math.exp(-boom * 1.6F);
                float y = Math.max(0.03F, hy + vy * d - 2.4F * boom * boom);
                float life = 1.0F - DeathFx.sm(1.6F, 2.6F, boom);
                float sz = 0.03F * life;
                if (sz > 0.004F) {
                    Matrix4f pm = new Matrix4f(c.m).translate((float)Math.cos(a) * sp * d, y, (float)Math.sin(a) * sp * d);
                    DeathFx.cube(c.white(), pm, -sz, -sz, -sz, sz, sz, sz, 0xFF000000 | (i % 2 == 0 ? 14531327 : 16755520), FULL);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 8: kılıç yağmuru

    static final float[][] SW = {
        // x, z, vuruş yüksekliği, eğim X, eğim Z
        {0.05F, 0.02F, 1.25F, 0.12F, -0.1F},
        {-0.2F, -0.05F, 0.95F, -0.2F, 0.3F},
        {0.22F, 0.05F, 0.8F, 0.25F, -0.35F},
        {-0.05F, 0.12F, 1.5F, -0.3F, 0.05F},
        {0.7F, -0.5F, 0.0F, 0.2F, -0.25F},
        {-0.8F, 0.4F, 0.0F, -0.15F, 0.3F},
        {0.35F, 0.85F, 0.0F, 0.3F, 0.1F},
        {-0.5F, -0.8F, 0.0F, -0.25F, -0.2F}
    };

    static float swAt(int i) {
        return 0.3F + i * 0.17F;
    }

    static void sword(DeathMore.C c, float x, float y, float z, float rx, float rz, float scale, float glow) {
        Matrix4f m = new Matrix4f(c.m).translate(x, y, z).rotateX(rx).rotateZ(rz).scale(scale);
        int li = glow > 0.5F ? FULL : c.light;
        // uç aşağıda (y=0), kabza yukarıda
        DeathFx.cube(c.white(), m, -0.05F, 0.12F, -0.012F, 0.05F, 1.15F, 0.012F, 0xFFC9D4E6, li);
        DeathFx.cube(c.white(), m, -0.012F, 0.1F, -0.016F, 0.012F, 1.15F, 0.016F, 0xFFEFF5FF, FULL);
        DeathFx.tri(c.white(), m, -0.05F, 0.12F, 0.0F, 0.05F, 0.12F, 0.0F, 0.0F, 0.0F, 0.0F, 0xFFC9D4E6, li);
        DeathFx.tri(c.white(), m, 0.05F, 0.12F, 0.0F, -0.05F, 0.12F, 0.0F, 0.0F, 0.0F, 0.0F, 0xFFC9D4E6, li);
        DeathFx.cube(c.white(), m, -0.17F, 1.15F, -0.03F, 0.17F, 1.21F, 0.03F, 0xFFE0B23C, li);
        DeathFx.cube(c.white(), m, -0.2F, 1.13F, -0.025F, -0.15F, 1.23F, 0.025F, 0xFFB88416, li);
        DeathFx.cube(c.white(), m, 0.15F, 1.13F, -0.025F, 0.2F, 1.23F, 0.025F, 0xFFB88416, li);
        DeathFx.cube(c.white(), m, -0.025F, 1.21F, -0.025F, 0.025F, 1.47F, 0.025F, 0xFF4A2F1E, li);
        DeathFx.cube(c.white(), m, -0.045F, 1.47F, -0.045F, 0.045F, 1.55F, 0.045F, 0xFFE0B23C, li);
        DeathFx.cube(c.white(), m, -0.018F, 1.165F, -0.034F, 0.018F, 1.195F, 0.034F, 0xFF8FE4FF, FULL);
    }

    static void swords(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float burstAt = 2.55F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.6F);
        }
        float fade = 1.0F - DeathFx.sm(end(8) - 1.4F, end(8) - 0.3F, t);
        // gökte açılan altın mühür
        float seal = DeathFx.sm(0.0F, 0.3F, t) * (1.0F - DeathFx.sm(1.9F, 2.4F, t));
        if (seal > 0.01F) {
            for (int i = 0; i < 3; i++) {
                DeathFx.ringAround(c.glow(), c.m, 0.0F, 7.5F, 0.0F, 0.0F, 1.0F, 0.0F, 1.2F + i * 0.8F + 0.1F * (float)Math.sin(t * 5.0F + i), 0.12F, 16766336, 0.8F * seal);
            }

            DeathFx.disc(c.glow(), c.m, 0.0F, 0.014F, 0.0F, 0.0F, 1.6F, 16766336, 0.22F * seal, 16766336, 0.0F, 28);
        }

        int hits = 0;
        for (int i = 0; i < SW.length; i++) {
            float[] q = SW[i];
            float at = swAt(i);
            float k = (t - (at - 0.22F)) / 0.22F;
            if (k <= 0.0F) {
                continue;
            }

            boolean body = q[2] > 0.0F;
            float land = body && t > burstAt ? 0.0F : q[2];
            if (k >= 1.0F) {
                hits += body ? 1 : 0;
                if (s.once(8 + i, true)) {
                    c.sound(body ? SoundEvents.TRIDENT_HIT : SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 0.8F + i * 0.06F);
                    if (body) {
                        c.sound(SoundEvents.PLAYER_HURT, 0.9F, 0.8F + i * 0.05F);
                        DeathMore.burst(s, q[0], q[2], q[1], 26, 2.4F);
                        DeathMore.squirt(s, q[0], q[2], q[1], -q[4] * 2.0F, 0.5F, q[3] * 2.0F, 14);
                    } else {
                        DeathMore.dirt(s, q[0], q[1], 10, 0.5F);
                    }
                }
            }

            float kk = Math.min(1.0F, k);
            // vücuttaki kılıçlar patlamadan sonra yere düşer
            float drop = body ? DeathFx.sm(burstAt, burstAt + 0.35F, t) : 0.0F;
            float tipY = k < 1.0F ? q[2] + (1.0F - kk * kk) * 9.0F : q[2] * (1.0F - drop * drop) - (body ? 0.0F : 0.3F) - (body ? 0.3F * drop : 0.0F);
            float away = DeathFx.sm(end(8) - 1.9F, end(8) - 1.0F, t);
            float sc = 1.0F - away;
            if (sc > 0.02F) {
                float wob = k >= 1.0F ? (float)Math.exp(-(t - at) * 7.0F) * (float)Math.sin((t - at) * 40.0F) * 0.12F : 0.0F;
                sword(c, q[0], tipY + away * 0.6F, q[1], q[3] + wob, q[4] + wob * 0.6F, sc, k < 1.0F || away > 0.0F ? 1.0F : 0.0F);
                if (k < 1.0F) {
                    DeathHard.gline(c.glow(), c.m, q[0], tipY + 0.4F, q[1], q[0], tipY + 4.5F, q[1], 0.16F, 16772240, 0.55F);
                    DeathHard.gline(c.glow(), c.m, q[0], tipY + 0.4F, q[1], q[0], tipY + 2.5F, q[1], 0.06F, 16777215, 0.9F);
                } else if (away > 0.0F && away < 1.0F) {
                    DeathHard.gline(c.glow(), c.m, q[0], tipY, q[1], q[0], tipY + 3.0F * away, q[1], 0.1F, 16772240, 0.7F * (1.0F - away));
                }

                float hitFlash = (float)Math.exp(-Math.max(0.0F, t - at) * 9.0F);
                if (k >= 1.0F && hitFlash > 0.03F) {
                    DeathFx.ringAround(c.glow(), c.m, q[0], Math.max(0.03F, q[2]), q[1], 0.0F, 1.0F, 0.0F, 0.2F + (1.0F - hitFlash) * 0.9F, 0.14F, 16772240, 0.8F * hitFlash);
                }
            }
        }

        if (s.once(1, t > burstAt)) {
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.5F);
            c.sound(SoundEvents.PLAYER_DEATH, 1.0F, 0.8F);
            DeathMore.burst(s, 0.0F, 1.0F, 0.0F, 110, 4.2F);
            DeathMore.pool(s, 0.0F, 0.0F, 1.05F, t);
            scatter(c, 2.4F, 4.2F, 16777215);
        }

        if (!c.fp && t < burstAt) {
            // her vuruşta sarsılır, dizleri çözülür, kılıçlara asılı kalır
            float sag = DeathFx.cl(hits / 4.0F);
            float jolt = 0.0F;
            for (int i = 0; i < 4; i++) {
                float d = t - swAt(i);
                if (d > 0.0F) {
                    jolt += (float)Math.exp(-d * 9.0F);
                }
            }

            DeathMore.Fig fig = new DeathMore.Fig();
            fig.headX = 0.5F * sag - 0.5F * jolt;
            fig.armRX = -0.25F * sag;
            fig.armLX = -0.15F * sag;
            fig.armRZ = 0.25F * sag + 0.7F * jolt;
            fig.armLZ = 0.25F * sag + 0.7F * jolt;
            fig.legRX = -0.45F * sag;
            fig.legLX = -0.3F * sag;
            Matrix4f hm = hip(c, 0.703F - 0.1F * sag).rotateX(0.16F * sag + 0.1F * jolt);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 16742520, 0.35F * jolt)), c.light);
        }

        if (fade < 1.0F && t > burstAt) {
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.013F, 0.0F, 0.0F, 1.3F, 16766336, 0.12F * fade, 16766336, 0.0F, 24);
        }
    }

    // ------------------------------------------------------------------ 9: buz kırılması

    static void box(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float a) {
        int cTop = DeathFx.argb(DeathFx.mix(rgb, 16777215, 0.5F), a * 1.2F);
        int cBot = DeathFx.argb(rgb, a);
        DeathFx.gquad(vc, m, new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, cBot, cBot, cTop, cTop);
        DeathFx.gquad(vc, m, new float[]{x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, cBot, cBot, cTop, cTop);
        DeathFx.gquad(vc, m, new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, cBot, cBot, cTop, cTop);
        DeathFx.gquad(vc, m, new float[]{x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, cBot, cBot, cTop, cTop);
        DeathFx.gquad(vc, m, new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, cTop, cTop, cTop, cTop);
    }

    static void spike(VertexConsumer vc, Matrix4f m, float x, float z, float h, float r, float lean, float ang, int col) {
        float tx = x + (float)Math.cos(ang) * lean;
        float tz = z + (float)Math.sin(ang) * lean;
        for (int i = 0; i < 4; i++) {
            double a0 = ang + i * Math.PI / 2.0;
            double a1 = ang + (i + 1) * Math.PI / 2.0;
            int cc = i % 2 == 0 ? col : 0xFF000000 | DeathFx.mix(col & 16777215, 16777215, 0.35F);
            DeathFx.tri(
                vc, m, x + (float)Math.cos(a0) * r, 0.0F, z + (float)Math.sin(a0) * r, x + (float)Math.cos(a1) * r, 0.0F, z + (float)Math.sin(a1) * r, tx, h, tz, cc, FULL
            );
        }
    }

    static void ice(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float crackAt = 2.05F;
        float breakAt = 2.6F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 0.8F);
            c.sound(SoundEvents.POWDER_SNOW_STEP, 1.5F, 0.6F);
        }

        if (s.once(1, t > 1.1F)) {
            c.sound(SoundEvents.GLASS_PLACE, 1.4F, 0.6F);
        }

        if (s.once(2, t > crackAt)) {
            c.sound(SoundEvents.GLASS_HIT, 1.6F, 0.7F);
        }

        if (s.once(3, t > crackAt + 0.28F)) {
            c.sound(SoundEvents.GLASS_HIT, 1.6F, 0.9F);
        }
        float fade = 1.0F - DeathFx.sm(end(9) - 1.5F, end(9) - 0.3F, t);
        float frost = DeathFx.eo(DeathFx.cl(t / 1.3F));
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.013F, 0.0F, 0.0F, 2.3F * frost, 13626879, 0.42F * fade, 13626879, 0.0F, 30);
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.015F, 0.0F, 2.3F * frost - 0.12F, 2.3F * frost, 16777215, 0.0F, 16777215, 0.5F * fade * (1.0F - frost), 30);

        // yerden büyüyen buz dikenleri
        float sink = DeathFx.sm(end(9) - 1.6F, end(9) - 0.4F, t);
        for (int i = 0; i < 16; i++) {
            float a = i / 16.0F * 6.283F + DeathFx.hashF(i * 4 + 1) * 0.3F;
            float r = 0.55F + DeathFx.hashF(i * 4 + 2) * 1.2F;
            float at = 0.15F + r * 0.45F;
            float k = DeathFx.eo(DeathFx.cl((t - at) / 0.3F)) * (1.0F - sink);
            if (k > 0.01F) {
                float h = (0.35F + DeathFx.hashF(i * 4 + 3) * 0.9F) * k;
                spike(c.white(), c.m, (float)Math.cos(a) * r, (float)Math.sin(a) * r, h, 0.09F + 0.05F * DeathFx.hashF(i * 4 + 4), 0.25F * h, a, 0xFFA8DBFF);
            }
        }

        if (s.once(4, t > breakAt)) {
            c.sound(SoundEvents.GLASS_BREAK, 2.0F, 0.7F);
            c.sound(SoundEvents.GLASS_BREAK, 2.0F, 1.1F);
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.8F);
            scatter(c, 3.0F, 3.4F, 11394047);
            for (int i = 0; i < 190; i++) {
                DeathMore.P p = new DeathMore.P();
                p.x = (s.r.nextFloat() - 0.5F) * 0.9F;
                p.y = 0.1F + s.r.nextFloat() * 2.0F;
                p.z = (s.r.nextFloat() - 0.5F) * 0.9F;
                double a = Math.atan2(p.z, p.x) + (s.r.nextFloat() - 0.5F);
                float sp = 1.0F + s.r.nextFloat() * 4.5F;
                p.vx = (float)Math.cos(a) * sp;
                p.vz = (float)Math.sin(a) * sp;
                p.vy = 0.5F + s.r.nextFloat() * 4.0F;
                p.s = 0.04F + s.r.nextFloat() * 0.1F;
                p.col = new int[]{11066111, 13626879, 16777215, 8440319}[s.r.nextInt(4)];
                p.wx = (s.r.nextFloat() - 0.5F) * 14.0F;
                p.wz = (s.r.nextFloat() - 0.5F) * 14.0F;
                p.grav = 9.0F;
                p.rel = t;
                p.seed = s.r.nextFloat();
                p.glow = 0.0F;
                s.ps.add(p);
            }
        }

        if (t < breakAt) {
            if (!c.fp) {
                // aşağıdan yukarı donar: titrer, sonra kaskatı kesilir
                float front = DeathFx.sm(0.1F, 1.25F, t) * 2.1F;
                float stiff = DeathFx.sm(0.9F, 1.3F, t);
                float shiver = (float)Math.sin(t * 55.0F) * 0.05F * (1.0F - stiff);
                DeathMore.Fig fig = new DeathMore.Fig();
                fig.armRX = (-0.9F + shiver) * DeathFx.sm(0.0F, 0.5F, t);
                fig.armLX = (-0.9F - shiver) * DeathFx.sm(0.0F, 0.5F, t);
                fig.armRZ = -0.35F * DeathFx.sm(0.0F, 0.5F, t);
                fig.armLZ = -0.35F * DeathFx.sm(0.0F, 0.5F, t);
                fig.headX = 0.2F * DeathFx.sm(0.0F, 0.6F, t) + shiver;
                Matrix4f[] pm = fig.mats(hip(c, 0.703F).translate(shiver * 0.3F, 0.0F, 0.0F));
                VertexConsumer v = c.skin();
                for (int i = 0; i < 6; i++) {
                    float k = DeathFx.cl((front - (DeathMore.STAND[i][1] - 0.35F)) / 0.6F);
                    DeathMore.part(v, pm[i], i, c.skinTint(DeathFx.mix(16777215, 9426431, 0.85F * k)), c.light);
                }
            }

            // buz kalıbı: aşağıdan yukarı yükselir
            float rise = DeathFx.eo(DeathFx.cl((t - 0.95F) / 0.75F));
            if (rise > 0.01F) {
                float top = 2.2F * rise;
                float pulse = 0.2F + 0.05F * (float)Math.sin(t * 6.0F);
                box(c.glow(), c.m, -0.52F, 0.0F, -0.4F, 0.52F, top, 0.4F, 10343935, pulse);
                box(c.glow(), c.m, -0.45F, 0.0F, -0.33F, 0.45F, top * 0.96F, 0.33F, 14216959, pulse * 0.5F);
                // kenar parlamaları
                float[][] e = {{-0.52F, -0.4F}, {0.52F, -0.4F}, {0.52F, 0.4F}, {-0.52F, 0.4F}};
                for (int i = 0; i < 4; i++) {
                    DeathHard.gline(c.glow(), c.m, e[i][0], 0.0F, e[i][1], e[i][0], top, e[i][1], 0.035F, 16777215, 0.55F);
                    float[] n = e[(i + 1) % 4];
                    DeathHard.gline(c.glow(), c.m, e[i][0], top, e[i][1], n[0], top, n[1], 0.035F, 16777215, 0.55F);
                }

                // çatlaklar
                float cr = DeathFx.cl((t - crackAt) / (breakAt - crackAt));
                if (cr > 0.0F) {
                    for (int i = 0; i < 9; i++) {
                        if (cr < i / 11.0F) {
                            continue;
                        }

                        float y = 0.25F + DeathFx.hashF(i * 6 + 1) * 1.7F;
                        float x = (DeathFx.hashF(i * 6 + 2) - 0.5F) * 0.8F;
                        for (int sgn = -1; sgn <= 1; sgn += 2) {
                            float px = x;
                            float py = y;
                            for (int j = 0; j < 4; j++) {
                                float nx = px + (DeathFx.hashF(i * 6 + j * 3 + sgn) - 0.5F) * 0.42F;
                                float ny = py + (DeathFx.hashF(i * 7 + j * 5 + sgn) - 0.5F) * 0.5F;
                                nx = Math.max(-0.5F, Math.min(0.5F, nx));
                                ny = Math.max(0.03F, Math.min(top, ny));
                                DeathHard.gline(c.glow(), c.m, px, py, sgn * 0.405F, nx, ny, sgn * 0.405F, 0.03F, 16777215, 0.95F);
                                px = nx;
                                py = ny;
                            }
                        }
                    }
                }
            }
        } else {
            float fl = (float)Math.exp(-(t - breakAt) * 5.0F);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, 0.0F, 0.0F, 3.0F, 16777215, 0.7F * fl, 11066111, 0.0F, 30);
            DeathFx.ringAround(c.glow(), c.m, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.4F + (t - breakAt) * 6.0F, 0.4F, 14216959, 0.8F * (1.0F - DeathFx.cl((t - breakAt) / 0.7F)));
        }
    }

    // ------------------------------------------------------------------ 10: mezar

    static final float[][] ARMS = {
        // açı, uzaklık, tutunduğu yükseklik
        {0.5F, 0.62F, 0.55F}, {2.2F, 0.6F, 0.95F}, {3.7F, 0.66F, 0.5F}, {5.2F, 0.58F, 1.15F}, {1.3F, 0.72F, 0.3F}
    };

    static void boneArm(DeathMore.C c, float ang, float dist, float reach, float grip, float sinkY) {
        // omuz yerde; ön kol figüre doğru eğilir, parmaklar kapanır
        Matrix4f m = new Matrix4f(c.m)
            .translate((float)Math.cos(ang) * dist, sinkY, (float)Math.sin(ang) * dist)
            .rotateY(-ang + (float)Math.PI / 2.0F);
        int bone = 0xFFE9E4D0;
        int dark = 0xFFBDB59A;
        float lean = 0.5F + 0.35F * grip;
        Matrix4f up = new Matrix4f(m).rotateX(-lean * 0.55F);
        float h1 = reach * 0.55F;
        DeathFx.cube(c.white(), up, -0.045F, -0.4F, -0.045F, 0.045F, h1, 0.045F, bone, c.light);
        DeathFx.cube(c.white(), up, -0.06F, h1 - 0.03F, -0.06F, 0.06F, h1 + 0.05F, 0.06F, dark, c.light);
        Matrix4f fore = new Matrix4f(up).translate(0.0F, h1, 0.0F).rotateX(-lean * 0.9F);
        float h2 = reach * 0.5F;
        DeathFx.cube(c.white(), fore, -0.05F, 0.0F, -0.02F, -0.01F, h2, 0.02F, bone, c.light);
        DeathFx.cube(c.white(), fore, 0.01F, 0.0F, -0.02F, 0.05F, h2, 0.02F, bone, c.light);
        Matrix4f hand = new Matrix4f(fore).translate(0.0F, h2, 0.0F).rotateX(-0.4F * grip);
        DeathFx.cube(c.white(), hand, -0.07F, 0.0F, -0.025F, 0.07F, 0.1F, 0.025F, dark, c.light);
        for (int i = 0; i < 4; i++) {
            float fx = -0.06F + i * 0.04F;
            Matrix4f f1 = new Matrix4f(hand).translate(fx, 0.1F, 0.0F).rotateX(-0.3F - 1.0F * grip);
            DeathFx.cube(c.white(), f1, -0.013F, 0.0F, -0.013F, 0.013F, 0.09F, 0.013F, bone, c.light);
            Matrix4f f2 = new Matrix4f(f1).translate(0.0F, 0.09F, 0.0F).rotateX(-0.3F - 1.1F * grip);
            DeathFx.cube(c.white(), f2, -0.011F, 0.0F, -0.011F, 0.011F, 0.07F, 0.011F, bone, c.light);
        }

        Matrix4f th = new Matrix4f(hand).translate(0.08F, 0.03F, 0.0F).rotateZ(-0.7F).rotateX(-0.6F * grip);
        DeathFx.cube(c.white(), th, -0.013F, 0.0F, -0.013F, 0.013F, 0.08F, 0.013F, bone, c.light);
    }

    static void grave(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float dragAt = 1.35F;
        float goneAt = 2.9F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.ROOTED_DIRT_BREAK, 1.5F, 0.6F);
            c.sound(SoundEvents.SOUL_ESCAPE.value(), 1.5F, 0.7F);
            DeathMore.dirt(s, 0.0F, 0.0F, 26, 0.9F);
        }
        float fade = 1.0F - DeathFx.sm(end(10) - 1.2F, end(10) - 0.2F, t);
        float open = DeathFx.eo(DeathFx.cl(t / 0.5F)) * (1.0F - DeathFx.sm(goneAt, goneAt + 0.5F, t));
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.014F, 0.0F, 0.0F, 0.95F * open, 1050632, 0.95F, 1050632, 0.85F, 28);
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.013F, 0.0F, 0.9F * open, 1.5F * open, 1050632, 0.7F, 1050632, 0.0F, 28);
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.016F, 0.0F, 0.0F, 0.9F * open, 6750105, 0.22F * (0.6F + 0.4F * (float)Math.sin(t * 5.0F)), 6750105, 0.0F, 28);

        for (int i = 0; i < ARMS.length; i++) {
            float at = 0.3F + i * 0.13F;
            if (s.once(4 + i, t > at)) {
                c.sound(SoundEvents.SKELETON_STEP, 1.2F, 0.6F + i * 0.1F);
                DeathMore.dirt(s, (float)Math.cos(ARMS[i][0]) * ARMS[i][1], (float)Math.sin(ARMS[i][0]) * ARMS[i][1], 6, 0.25F);
            }

            float rise = DeathFx.eo(DeathFx.cl((t - at) / 0.4F));
            float grip = DeathFx.sm(at + 0.3F, at + 0.6F, t);
            float pull = DeathFx.sm(dragAt, goneAt, t);
            if (rise > 0.01F && pull < 0.999F) {
                float reach = (0.55F + ARMS[i][2]) * rise;
                boneArm(c, ARMS[i][0], ARMS[i][1] * (1.0F - 0.25F * pull), reach, grip, -pull * 1.7F + (float)Math.sin(t * 9.0F + i) * 0.015F);
            }
        }

        if (s.once(1, t > dragAt)) {
            c.sound(SoundEvents.PLAYER_HURT, 1.0F, 0.7F);
            c.sound(SoundEvents.GRAVEL_BREAK, 1.4F, 0.6F);
        }

        if (s.once(2, t > dragAt + 0.7F)) {
            c.sound(SoundEvents.GRAVEL_BREAK, 1.4F, 0.5F);
            DeathMore.dirt(s, 0.0F, 0.0F, 18, 0.7F);
        }

        if (!c.fp && t < goneAt) {
            float pull = DeathFx.sm(dragAt, goneAt, t);
            float grab = DeathFx.sm(0.5F, 1.1F, t);
            // çekilirken duraklaya duraklaya iner, kolları yukarı uzanır
            float step = pull + 0.04F * (float)Math.sin(pull * 22.0F) * (1.0F - pull);
            float flail = (float)Math.sin(t * 15.0F) * 0.45F * grab;
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.armRX = -2.9F * pull - 0.5F * grab + flail;
            fig.armLX = -2.9F * pull - 0.5F * grab - flail;
            fig.armRZ = 0.3F * grab;
            fig.armLZ = 0.3F * grab;
            fig.headX = -0.6F * grab;
            Matrix4f hm = hip(c, 0.703F - step * 2.25F).rotateZ(0.06F * flail).rotateX(-0.1F * grab);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(16777215, 9211020, 0.4F * pull)), c.light);
        }

        if (s.once(3, t > goneAt)) {
            c.sound(SoundEvents.ROOTED_DIRT_PLACE, 1.6F, 0.6F);
            c.sound(SoundEvents.STONE_PLACE, 1.4F, 0.6F);
            DeathMore.dirt(s, 0.0F, 0.0F, 34, 1.0F);
        }

        // toprak yığını ve mezar taşı
        float up = DeathFx.eo(DeathFx.cl((t - goneAt) / 0.55F));
        float down = DeathFx.sm(end(10) - 1.3F, end(10) - 0.2F, t);
        if (up > 0.01F) {
            float my = -0.2F * (1.0F - up) - 0.3F * down;
            int soil = 0xFF000000 | c.f.dirtCol;
            int soil2 = 0xFF000000 | DeathFx.mix(c.f.dirtCol, 0, 0.25F);
            DeathFx.cube(c.white(), c.m, -0.42F, my, -0.2F, 0.42F, my + 0.1F, 1.0F, soil2, c.light);
            DeathFx.cube(c.white(), c.m, -0.34F, my + 0.1F, -0.12F, 0.34F, my + 0.17F, 0.92F, soil, c.light);
            DeathFx.cube(c.white(), c.m, -0.22F, my + 0.17F, 0.0F, 0.22F, my + 0.22F, 0.8F, soil2, c.light);
            float sy = -1.3F * (1.0F - up) - 1.4F * down;
            Matrix4f sm = new Matrix4f(c.m).translate(0.0F, sy, -0.35F).rotateZ(0.05F).rotateX(-0.05F);
            int st = 0xFF8C9096;
            int stD = 0xFF6F7379;
            int stL = 0xFFA4A8AE;
            DeathFx.cube(c.white(), sm, -0.36F, 0.0F, -0.08F, 0.36F, 0.95F, 0.08F, st, c.light);
            DeathFx.cube(c.white(), sm, -0.3F, 0.95F, -0.08F, 0.3F, 1.07F, 0.08F, st, c.light);
            DeathFx.cube(c.white(), sm, -0.2F, 1.07F, -0.08F, 0.2F, 1.15F, 0.08F, stL, c.light);
            DeathFx.cube(c.white(), sm, -0.42F, 0.0F, -0.12F, 0.42F, 0.1F, 0.12F, stD, c.light);
            // yosun
            DeathFx.cube(c.white(), sm, -0.36F, 0.1F, 0.08F, -0.2F, 0.22F, 0.09F, 0xFF5E7F3A, c.light);
            DeathFx.cube(c.white(), sm, 0.22F, 0.1F, 0.08F, 0.36F, 0.16F, 0.09F, 0xFF4E6E30, c.light);
            // taşa kazınmış çizgiler
            for (int i = 0; i < 3; i++) {
                float ly = 0.22F + i * 0.085F;
                DeathFx.cube(c.white(), sm, -0.2F + i * 0.03F, ly, 0.08F, 0.2F - i * 0.05F, ly + 0.03F, 0.088F, 0xFF4B4E53, c.light);
            }

            // oyuncunun yüzü taşın üstünde portre gibi
            if (!c.fp) {
                Matrix4f hm = new Matrix4f(sm).translate(0.0F, 0.72F, 0.085F).scale(0.62F, 0.62F, 0.04F);
                DeathMore.part(c.skin(), hm, 0, c.skinTint(11382189), c.light);
            }

            // ruh: mezardan yükselen soluk ışık
            float soul = DeathFx.sm(goneAt + 0.5F, goneAt + 0.9F, t) * (1.0F - DeathFx.sm(goneAt + 1.6F, goneAt + 2.3F, t));
            if (soul > 0.01F) {
                float yy = 0.4F + (t - goneAt - 0.5F) * 1.3F;
                for (int i = 0; i < 3; i++) {
                    float a = t * 3.0F + i * 2.1F;
                    float x = (float)Math.cos(a) * 0.18F;
                    float z = 0.4F + (float)Math.sin(a) * 0.18F;
                    DeathHard.gline(c.glow(), c.m, x, yy - 0.5F, z, x, yy, z, 0.07F, 10092543, 0.55F * soul);
                }

                DeathFx.ringAround(c.glow(), c.m, 0.0F, yy, 0.4F, 0.0F, 1.0F, 0.0F, 0.28F, 0.1F, 10092543, 0.7F * soul);
            }
        }

        if (fade < 0.02F) {
            s.ps.clear();
        }
    }

    // ------------------------------------------------------------------ 11: bitcoin

    static final float COIN_R = 1.7F;
    static final float COIN_T = 0.3F;
    static final int ORANGE = 0xF7931A;
    static final int ORANGE_D = 0xC86F0C;
    static final int ORANGE_L = 0xFFB54D;
    /** ₿ işareti; satır 0 en üstte. */
    static final String[] GLYPH = {
        "...X.X...",
        "XXXXXXX..",
        ".XX...XX.",
        ".XX...XX.",
        ".XX..XX..",
        ".XXXXXX..",
        ".XX...XX.",
        ".XX....XX",
        ".XX...XX.",
        "XXXXXXX..",
        "...X.X..."
    };

    /** Bitcoin: merkezi orijinde, yüzü +z'ye bakan, kenarı R, kalınlığı T olan para. */
    static void coin(DeathMore.C c, Matrix4f m, float shine) {
        int seg = 40;
        float r = COIN_R;
        float h = COIN_T / 2.0F;
        int face = 0xFF000000 | ORANGE;
        int light = c.light;
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2.0 / seg;
            double a1 = (i + 1) * Math.PI * 2.0 / seg;
            float x0 = (float)Math.cos(a0) * r;
            float y0 = (float)Math.sin(a0) * r;
            float x1 = (float)Math.cos(a1) * r;
            float y1 = (float)Math.sin(a1) * r;
            DeathFx.tri(c.white(), m, 0.0F, 0.0F, h, x0, y0, h, x1, y1, h, face, light);
            DeathFx.tri(c.white(), m, 0.0F, 0.0F, -h, x1, y1, -h, x0, y0, -h, face, light);
            // tırtıklı kenar: açık ve koyu şeritler
            int rim = 0xFF000000 | (i % 2 == 0 ? ORANGE_D : DeathFx.mix(ORANGE_D, ORANGE_L, 0.45F));
            DeathFx.tri(c.white(), m, x0, y0, h, x0, y0, -h, x1, y1, -h, rim, light);
            DeathFx.tri(c.white(), m, x0, y0, h, x1, y1, -h, x1, y1, h, rim, light);
            // yüzdeki kabartma halka
            float ri = r * 0.82F;
            float ro = r * 0.9F;
            int ring = 0xFF000000 | ORANGE_L;
            for (int sd = -1; sd <= 1; sd += 2) {
                float z = sd * (h + 0.012F);
                float ax = (float)Math.cos(a0);
                float ay = (float)Math.sin(a0);
                float bx = (float)Math.cos(a1);
                float by = (float)Math.sin(a1);
                if (sd > 0) {
                    DeathFx.tri(c.white(), m, ax * ri, ay * ri, z, ax * ro, ay * ro, z, bx * ro, by * ro, z, ring, light);
                    DeathFx.tri(c.white(), m, ax * ri, ay * ri, z, bx * ro, by * ro, z, bx * ri, by * ri, z, ring, light);
                } else {
                    DeathFx.tri(c.white(), m, ax * ri, ay * ri, z, bx * ro, by * ro, z, ax * ro, ay * ro, z, ring, light);
                    DeathFx.tri(c.white(), m, ax * ri, ay * ri, z, bx * ri, by * ri, z, bx * ro, by * ro, z, ring, light);
                }
            }
        }

        // ₿: iki yüzde kabartma beyaz pikseller (arkada ayna görüntüsü, arkadan da düz okunur)
        float px = 0.16F;
        int rows = GLYPH.length;
        int cols = GLYPH[0].length();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (GLYPH[row].charAt(col) != 'X') {
                    continue;
                }

                float x = (col - (cols - 1) / 2.0F) * px;
                float y = ((rows - 1) / 2.0F - row) * px;
                DeathFx.cube(c.white(), m, x - px / 2.0F, y - px / 2.0F, h, x + px / 2.0F, y + px / 2.0F, h + 0.05F, 0xFFFFFFFF, light);
                DeathFx.cube(c.white(), m, -x - px / 2.0F, y - px / 2.0F, -h - 0.05F, -x + px / 2.0F, y + px / 2.0F, -h, 0xFFFFFFFF, light);
            }
        }

        // yüzde kayan parıltı: daireyle kırpılmış eğik bir ışık şeridi
        if (shine > 0.01F) {
            float u = -r + ((c.t * 0.9F) % 1.6F) / 1.6F * 2.6F * r;
            float w = 0.16F;
            float uA = Math.max(-r * 0.98F, Math.min(r * 0.98F, u - w));
            float uB = Math.max(-r * 0.98F, Math.min(r * 0.98F, u + w));
            float hA = (float)Math.sqrt(Math.max(0.0F, r * r - uA * uA)) * 0.97F;
            float hB = (float)Math.sqrt(Math.max(0.0F, r * r - uB * uB)) * 0.97F;
            int cm = DeathFx.argb(0xFFFFFF, 0.32F * shine);
            int ce = DeathFx.argb(0xFFFFFF, 0.0F);
            for (int sd = -1; sd <= 1; sd += 2) {
                float z = sd * (h + 0.058F);
                DeathFx.gquad(c.glow(), m, new float[]{uA, -hA, z, uB, -hB, z, uB, hB, z, uA, hA, z}, cm, cm, ce, ce);
            }
        }
    }

    /** Ön alt kenar etrafında devrilme açısı (0 dik, π/2 yatık); zaman çizelgesi. */
    static final float FALL_AT = 1.25F;
    static final float TIP_AT = 2.35F;
    static final float CRUSH_AT = 3.05F;
    static final float SINK_AT = 5.15F;

    static float tilt(float t) {
        if (t < FALL_AT) {
            return 0.0F;
        }

        if (t < TIP_AT) {
            // inişte titrer, sonra öne eğilmeye başlar
            float d = t - FALL_AT;
            float wob = (float)Math.sin(d * 17.0F) * 0.09F * (float)Math.exp(-d * 3.2F);
            return wob + 0.08F * DeathFx.sm(TIP_AT - 0.5F, TIP_AT, t);
        }

        if (t < CRUSH_AT) {
            float k = (t - TIP_AT) / (CRUSH_AT - TIP_AT);
            return 0.08F + ((float)Math.PI / 2.0F - 0.08F) * k * k;
        }

        // yere çarpınca bir kez seker
        float d = t - CRUSH_AT;
        return (float)Math.PI / 2.0F - 0.16F * Math.abs((float)Math.sin(d * 11.0F)) * (float)Math.exp(-d * 6.0F);
    }

    static void bitcoin(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float r = COIN_R;
        float hT = COIN_T / 2.0F;
        float zp = -r;
        float z0 = zp - hT;
        if (s.once(0, true)) {
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, 0.9F, 0.55F);
            c.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 0.5F);
        }

        if (s.once(1, t > 0.55F)) {
            c.sound(SoundEvents.PHANTOM_SWOOP, 1.2F, 0.5F);
        }

        float fade = 1.0F - DeathFx.sm(end(11) - 0.9F, end(11) - 0.1F, t);
        // düşecek yerin gölgesi büyür
        float near = DeathFx.sm(0.1F, FALL_AT, t);
        float shadowR = 0.35F + 1.0F * near;
        if (t < CRUSH_AT) {
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.013F, z0, 0.0F, shadowR, 0x000000, 0.25F + 0.4F * near, 0x000000, 0.0F, 26);
        }

        // para: düşüş, iniş, devrilme, batış
        Matrix4f cm;
        float shine = 1.0F;
        if (t < FALL_AT) {
            float k = t / FALL_AT;
            float y = r + 15.0F * (1.0F - k * k);
            float spin = (1.0F - k) * (1.0F - k) * 22.0F;
            cm = new Matrix4f(c.m).translate(0.0F, y, z0).rotateY(spin);
            // düşüş izi
            for (int i = 0; i < 5; i++) {
                float x = -r * 0.9F + i * r * 0.45F;
                DeathHard.gline(c.glow(), c.m, x, y + r * 0.6F, z0, x, y + r * 0.6F + 3.5F * k, z0, 0.12F, ORANGE_L, 0.35F * k);
            }
        } else {
            float sink = DeathFx.sm(SINK_AT, end(11) - 0.25F, t) * (COIN_T + 0.12F);
            cm = new Matrix4f(c.m).translate(0.0F, -sink, zp).rotateX(tilt(t)).translate(0.0F, r, -hT);
        }

        coin(c, cm, shine * fade);

        // iniş: arkasına dik saplanır
        if (s.once(2, t > FALL_AT)) {
            c.sound(SoundEvents.ANVIL_LAND, 1.2F, 0.5F);
            c.sound(SoundEvents.BELL_BLOCK, 1.5F, 0.6F);
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 0.6F);
            DeathMore.dirt(s, -0.7F, z0, 16, 0.6F);
            DeathMore.dirt(s, 0.7F, z0, 16, 0.6F);
            DeathMore.dirt(s, 0.0F, z0, 10, 0.5F);
        }

        float land = t - FALL_AT;
        if (land > 0.0F && land < 1.0F) {
            float k = land / 1.0F;
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, z0, 0.0F, 2.6F, ORANGE_L, 0.5F * (float)Math.exp(-land * 6.0F), ORANGE, 0.0F, 30);
            DeathFx.ringAround(c.glow(), c.m, 0.0F, 0.03F, z0, 0.0F, 1.0F, 0.0F, 0.4F + DeathFx.eo(k) * 2.6F, 0.12F + 0.2F * (1.0F - k), 0xFFE2B0, 0.8F * (1.0F - k));
        }

        // devrilme
        if (s.once(3, t > TIP_AT - 0.45F)) {
            c.sound(SoundEvents.WOOD_BREAK, 1.2F, 0.5F);
            c.sound(SoundEvents.PLAYER_HURT, 0.6F, 1.3F);
        }

        if (s.once(4, t > TIP_AT + 0.25F)) {
            c.sound(SoundEvents.PHANTOM_SWOOP, 1.0F, 0.7F);
        }

        // ezilme
        if (s.once(5, t > CRUSH_AT)) {
            c.sound(SoundEvents.ANVIL_LAND, 1.4F, 0.4F);
            c.sound(SoundEvents.BELL_BLOCK, 1.5F, 0.45F);
            c.sound(SoundEvents.SLIME_SQUISH, 1.4F, 0.5F);
            c.sound(SoundEvents.PLAYER_DEATH, 1.0F, 0.8F);
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 0.7F);
            DeathMore.dirt(s, 0.0F, 0.0F, 40, 1.4F);
            // paranın altından dört yana fışkıran kan
            for (int i = 0; i < 8; i++) {
                float a = i * 0.785F + 0.3F;
                float dx = (float)Math.cos(a);
                float dz = (float)Math.sin(a);
                DeathMore.squirt(s, dx * r * 0.95F, 0.12F, dz * r * 0.95F, dx * 1.6F, 0.7F, dz * 1.6F, 9);
            }

            DeathMore.pool(s, 0.0F, 0.0F, 2.3F, t);
            // saçılan küçük altın paralar
            for (int i = 0; i < 46; i++) {
                DeathMore.P p = new DeathMore.P();
                double a = s.r.nextDouble() * Math.PI * 2.0;
                float d = r * (0.6F + s.r.nextFloat() * 0.4F);
                p.x = (float)Math.cos(a) * d;
                p.y = 0.15F + s.r.nextFloat() * 0.2F;
                p.z = (float)Math.sin(a) * d;
                float sp = 1.5F + s.r.nextFloat() * 3.2F;
                p.vx = (float)Math.cos(a) * sp;
                p.vz = (float)Math.sin(a) * sp;
                p.vy = 2.5F + s.r.nextFloat() * 4.0F;
                p.s = 0.05F + s.r.nextFloat() * 0.04F;
                p.col = s.r.nextInt(3) == 0 ? ORANGE_L : (s.r.nextBoolean() ? ORANGE : 0xFFD24A);
                p.wx = (s.r.nextFloat() - 0.5F) * 18.0F;
                p.wz = (s.r.nextFloat() - 0.5F) * 18.0F;
                p.grav = 10.0F;
                p.rel = t;
                p.seed = s.r.nextFloat();
                p.glow = 0.0F;
                s.ps.add(p);
            }
        }

        for (int i = 0; i < 6; i++) {
            if (s.once(8 + i, t > CRUSH_AT + 0.35F + i * 0.13F)) {
                c.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F, 0.8F + i * 0.12F);
            }
        }

        float crush = t - CRUSH_AT;
        if (crush > 0.0F) {
            float k = DeathFx.cl(crush / 0.9F);
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, 0.0F, 0.0F, 3.4F, 0xFFFFFF, 0.55F * (float)Math.exp(-crush * 6.0F), ORANGE_L, 0.0F, 30);
            DeathFx.ringAround(c.glow(), c.m, 0.0F, 0.04F, 0.0F, 0.0F, 1.0F, 0.0F, r + 0.2F + DeathFx.eo(k) * 2.4F, 0.15F + 0.25F * (1.0F - k), ORANGE_L, 0.85F * (1.0F - k));
            // yere yatan paranın etrafında altın ışıltı
            float glint = DeathFx.sm(CRUSH_AT + 0.3F, CRUSH_AT + 0.8F, t) * (1.0F - DeathFx.sm(SINK_AT, SINK_AT + 0.6F, t));
            if (glint > 0.01F) {
                for (int i = 0; i < 10; i++) {
                    float ph = (t * 0.7F + DeathFx.hashF(i * 7 + 3)) % 1.0F;
                    float a = DeathFx.hashF(i * 7 + 1) * 6.283F;
                    float rr = r * (0.3F + 0.7F * DeathFx.hashF(i * 7 + 2));
                    float x = (float)Math.cos(a) * rr;
                    float z = (float)Math.sin(a) * rr;
                    float y = COIN_T + 0.08F + ph * 0.5F;
                    float sz = 0.09F * (float)Math.sin(ph * Math.PI) * glint;
                    DeathHard.gline(c.glow(), c.m, x - sz, y, z, x + sz, y, z, 0.025F, 0xFFFFFF, 0.9F * glint);
                    DeathHard.gline(c.glow(), c.m, x, y - sz, z, x, y + sz, z, 0.025F, 0xFFFFFF, 0.9F * glint);
                }
            }
        }

        // figür: düşen paraya bakar, iniş sesinde irkilir, devrilirken kollarıyla korunur, ezilir
        if (!c.fp && t < CRUSH_AT + 0.05F) {
            float th = tilt(t);
            // paranın alt yüzü figürün olduğu z=0'da ne yükseklikte
            float under = th < 0.02F ? 99.0F : r * (float)Math.cos(th) / (float)Math.sin(th);
            float sy = Math.max(0.04F, Math.min(1.0F, under / 1.95F));
            if (t > TIP_AT + 0.45F) {
                sy = Math.min(sy, Math.max(0.04F, 1.0F - (t - TIP_AT - 0.45F) / (CRUSH_AT - TIP_AT - 0.45F)));
            }
            float look = DeathFx.sm(0.2F, 0.8F, t);
            float flinch = land > 0.0F ? (float)Math.exp(-land * 5.0F) : 0.0F;
            float guard = DeathFx.sm(TIP_AT - 0.1F, TIP_AT + 0.35F, t);
            float shake = (float)Math.sin(t * 40.0F) * 0.06F * DeathFx.sm(FALL_AT, FALL_AT + 0.3F, t) * (1.0F - guard);
            DeathMore.Fig fig = new DeathMore.Fig();
            fig.headX = -0.55F * look * (1.0F - guard) + 0.35F * flinch + 0.3F * guard + shake;
            fig.armRX = -0.4F * look - 0.6F * flinch - 2.3F * guard + shake;
            fig.armLX = -0.4F * look - 0.6F * flinch - 2.3F * guard - shake;
            fig.armRZ = 0.35F * flinch + 0.25F * guard;
            fig.armLZ = 0.35F * flinch + 0.25F * guard;
            fig.legRX = -0.35F * guard;
            fig.legLX = 0.2F * guard;
            fig.sx = 1.0F + (1.0F - sy) * 0.6F;
            fig.sz = 1.0F + (1.0F - sy) * 0.6F;
            Matrix4f hm = new Matrix4f(c.m).translate(0.0F, 0.0F, 0.12F * flinch).scale(1.0F + (1.0F - sy) * 0.35F, sy, 1.0F + (1.0F - sy) * 0.35F)
                .translate(0.0F, 0.703F - 0.12F * guard, 0.0F).rotateX(-0.12F * flinch + 0.15F * guard);
            fig.draw(c.skin(), hm, c.skinTint(DeathFx.mix(0xFFFFFF, 0xFF8080, (1.0F - sy) * 0.6F)), c.light);
            if (sy < 0.8F && s.once(6, true)) {
                DeathMore.burst(s, 0.0F, 1.4F * sy + 0.3F, 0.0F, 40, 2.6F);
            }
        }

        // paranın kenarından dışarı taşan, seğiren el
        if (!c.fp && t > CRUSH_AT && t < SINK_AT + 0.3F) {
            float twitch = (float)Math.max(0.0, Math.sin(t * 13.0F)) * 0.35F * (1.0F - DeathFx.sm(CRUSH_AT + 0.8F, SINK_AT, t));
            Matrix4f am = new Matrix4f(c.m).translate(0.55F, 0.07F, r - 0.25F).rotateY(0.5F).rotateX((float)Math.PI / 2.0F - twitch).translate(0.0F, -0.234F, 0.0F);
            DeathMore.part(c.skin(), am, 3, c.skinTint(0xF0D0D0), c.light);
        }
    }
}
