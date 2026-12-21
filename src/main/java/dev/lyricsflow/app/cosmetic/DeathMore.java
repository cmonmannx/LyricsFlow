package dev.lyricsflow.app.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class DeathMore {
    static final int FIRST = 4;
    static final float[] END = new float[]{5.6F, 6.2F, 5.4F};
    static final int FULL = 15728880;
    static final int[] BLOOD = new int[]{9044739, 10815496, 7209474, 11866642, 5898240};
    static final int[] ASH = new int[]{2762790, 3814963, 4933187, 6182995, 1973275};
    static final int[][] PT = new int[][]{
        {8, 8, 8, 0, 0, 32, 0},
        {8, 12, 4, 16, 16, 16, 32},
        {4, 12, 4, 40, 16, 40, 32},
        {4, 12, 4, 32, 48, 48, 48},
        {4, 12, 4, 0, 16, 0, 32},
        {4, 12, 4, 16, 48, 0, 48}
    };
    static final float[] INFL = new float[]{0.5F, 0.25F, 0.25F, 0.25F, 0.25F, 0.25F};
    static final int HEAD = 0;
    static final int BODY = 1;
    static final int RARM = 2;
    static final int LARM = 3;
    static final int RLEG = 4;
    static final int LLEG = 5;
    static final float PX = 0.05859375F;
    static final float[][] STAND = new float[][]{
        {0.0F, 1.64F, 0.0F}, {0.0F, 1.055F, 0.0F}, {-0.3516F, 1.055F, 0.0F}, {0.3516F, 1.055F, 0.0F}, {-0.1172F, 0.3516F, 0.0F}, {0.1172F, 0.3516F, 0.0F}
    };
    static final int SKIN = 14920066;
    static final int SKIN_D = 13209194;
    static final int SKIN_L = 15778724;
    static final int KNUCK = 14260344;
    static final int NAIL_C = 16047311;
    static final int NAIL_TIP = 16774382;
    static final int VEIN = 12095615;
    static final int SLEEVE = 2828339;
    static final int CUFF = 1841698;
    static final Identifier CHEST_TEX = Identifier.withDefaultNamespace("textures/entity/chest/normal.png");
    private static ChestModel chestModel;

    private DeathMore() {
    }

    static float end(int kind) {
        if (kind >= DeathPlus.FIRST) {
            return DeathPlus.end(kind);
        }

        if (kind >= DeathNew.FIRST) {
            return DeathNew.end(kind);
        }

        return END[Math.max(0, Math.min(END.length - 1, kind - 4))];
    }

    static Object create(DeathFx.Fx f, Random r) {
        return new DeathMore.S(f.kind, r);
    }

    static void draw(Minecraft mc, MultiBufferSource buffers, Matrix4f base, Vec3 cam, DeathFx.Fx f, float t) {
        if (f.extra instanceof DeathMore.S s && Accessories.whiteTex()) {
            DeathMore.C c = new DeathMore.C();
            c.mc = mc;
            c.buf = buffers;
            c.f = f;
            c.s = s;
            c.t = t;
            c.m = new Matrix4f(base).translate((float)(f.ox - cam.x), (float)(f.oy - cam.y), (float)(f.oz - cam.z)).rotateY(-f.yaw);
            c.light = DeathFx.light(mc, f.ox, f.oy + 1.0, f.oz);
            c.fp = f.self && mc.options.getCameraType().isFirstPerson();
            float dt = s.lastT < 0.0F ? 0.0F : t - s.lastT;
            if (dt < 0.0F || dt > 0.25F) {
                dt = 0.0F;
            }

            s.lastT = t;
            c.dt = dt;
            if (f.kind >= DeathPlus.FIRST) {
                DeathPlus.draw(c);
            } else if (f.kind >= DeathNew.FIRST) {
                DeathNew.draw(c);
            } else {
                switch (f.kind) {
                    case 4:
                        ash(c);
                        break;
                    case 5:
                        hand(c);
                        break;
                    default:
                        chest(c);
                }
            }

            particles(c, end(f.kind) - 1.5F);
        }
    }

    static void ash(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        if (s.once(0, true)) {
            if (c.mc.level != null) try {
                LightningBolt lb = EntityType.LIGHTNING_BOLT.create(c.mc.level, EntitySpawnReason.TRIGGERED);
                if (lb != null) {
                    lb.setId(-1000000 - s.r.nextInt(1000000));
                    lb.setVisualOnly(true);
                    lb.setPos(c.f.ox, c.f.oy, c.f.oz);
                    c.mc.level.addEntity(lb);
                }
            } catch (Throwable var20) {
            }

            c.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 0.9F);
            c.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 0.8F);
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.2F);

            for (int i = 0; i < 300; i++) {
                int part = pickPart(s.r);
                DeathMore.P p = inPart(s.r, part);
                p.s = 0.035F + s.r.nextFloat() * 0.05F;
                p.col = ASH[s.r.nextInt(ASH.length)];
                p.rel = 1.15F + (2.0F - p.y) / 2.1F * 1.4F + s.r.nextFloat() * 0.12F;
                p.vx = (s.r.nextFloat() - 0.5F) * 0.9F + 0.25F;
                p.vy = 0.2F + s.r.nextFloat() * 0.7F;
                p.vz = (s.r.nextFloat() - 0.5F) * 0.9F;
                p.grav = 3.2F;
                p.drag = 2.2F;
                p.glow = s.r.nextFloat() < 0.35F ? 1.0F : 0.0F;
                s.ps.add(p);
            }
        }

        if (s.once(5, t > 0.35F)) {
            c.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 1.1F);
        }

        if (s.once(1, t > 1.15F)) {
            c.sound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
        }

        if (s.once(2, t > 1.6F)) {
            c.sound(SoundEvents.SAND_BREAK, 1.0F, 0.6F);
            c.sound(SoundEvents.SOUL_SAND_BREAK, 1.0F, 0.5F);
        }

        float fade = 1.0F - DeathFx.sm(end(4) - 1.5F, end(4) - 0.2F, t);
        DeathFx.disc(c.glow(), c.m, 0.0F, 0.012F, 0.0F, 0.0F, 1.05F, 1314828, 0.8F * DeathFx.sm(0.0F, 0.3F, t) * fade, 1314828, 0.0F, 26);
        float flash = (float)Math.exp(-t * 5.0F);
        if (flash > 0.02F) {
            DeathFx.disc(c.glow(), c.m, 0.0F, 0.02F, 0.0F, 0.0F, 2.4F, 14543103, 0.85F * flash, 10467583, 0.0F, 28);
        }

        float heap = DeathFx.sm(1.6F, 2.8F, t) * fade;
        if (heap > 0.01F) {
            DeathFx.disc(c.glow(), c.m, 0.05F, 0.018F, 0.0F, 0.0F, 0.55F, 2762533, 0.9F * heap, 2762533, 0.0F, 22);
        }

        if (t < 0.85F && (t < 0.16F || t > 0.22F && t < 0.4F || t > 0.5F && t < 0.62F || t > 0.7F && t < 0.78F)) {
            if (s.bolt == null || t - s.boltAt > 0.06F) {
                s.bolt = bolt(s.r);
                s.boltAt = t;
            }

            drawBolt(c, s.bolt);
        }

        if (!c.fp && t < 2.75F) {
            float shock = DeathFx.sm(0.0F, 0.08F, t) * (1.0F - DeathFx.sm(0.9F, 1.2F, t));
            float jit = (float)Math.sin(t * 90.0F) * 0.06F * shock;
            float burn = DeathFx.sm(0.05F, 1.0F, t);
            int tint = DeathFx.mix(16777215, 3025447, burn);
            float front = 2.05F - DeathFx.sm(1.15F, 2.55F, t) * 2.15F;
            DeathMore.Fig g = new DeathMore.Fig();
            g.armRZ = 0.45F * shock + jit;
            g.armLZ = 0.45F * shock - jit;
            g.headX = -0.35F * shock;
            VertexConsumer v = c.skin();
            Matrix4f[] pm = g.mats(new Matrix4f(c.m).translate(0.0F, 0.703F, 0.0F));

            for (int i = 0; i < 6; i++) {
                float h = PT[i][1] * 0.05859375F;
                float cy = STAND[i][1];
                float k = DeathFx.cl((front - (cy - h / 2.0F)) / h);
                if (!(k <= 0.01F)) {
                    Matrix4f mm = new Matrix4f(pm[i]).translate(0.0F, -(1.0F - k) * h / 2.0F, 0.0F).scale(1.0F, k, 1.0F);
                    part(v, mm, i, c.skinTint(tint), c.light);
                }
            }

            if (burn > 0.3F) {
                VertexConsumer w = c.white();

                for (int i = 0; i < 14; i++) {
                    float hy = 0.15F + DeathFx.hashF(i * 7 + 1) * 1.7F;
                    if (!(hy > front)) {
                        float hx = (DeathFx.hashF(i * 7 + 2) - 0.5F) * 0.42F;
                        float pulse = 0.6F + 0.4F * (float)Math.sin(t * 9.0F + i);
                        int col = 0xFF000000 | DeathFx.mix(16734740, 16760896, pulse);
                        DeathFx.cube(w, c.m, hx - 0.012F, hy - 0.06F, 0.118F, hx + 0.012F, hy + 0.06F, 0.128F, col, 15728880);
                    }
                }
            }
        }
    }

    static float[][] bolt(Random r) {
        int n = 16;
        float[][] p = new float[n + 1][3];
        float x = (r.nextFloat() - 0.5F) * 6.0F;
        float z = (r.nextFloat() - 0.5F) * 6.0F;

        for (int i = 0; i <= n; i++) {
            float k = (float)i / n;
            float jx = i == n ? 0.0F : (r.nextFloat() - 0.5F) * 1.3F * (1.0F - k * 0.6F);
            float jz = i == n ? 0.0F : (r.nextFloat() - 0.5F) * 1.3F * (1.0F - k * 0.6F);
            p[i][0] = x * (1.0F - k) + jx;
            p[i][1] = 34.0F * (1.0F - k) + 1.2F * k;
            p[i][2] = z * (1.0F - k) + jz;
        }

        return p;
    }

    static void drawBolt(DeathMore.C c, float[][] p) {
        VertexConsumer g = c.glow();

        for (int i = 0; i + 1 < p.length; i++) {
            DeathHard.gline(g, c.m, p[i][0], p[i][1], p[i][2], p[i + 1][0], p[i + 1][1], p[i + 1][2], 1.1F, 8363263, 0.25F);
            DeathHard.gline(g, c.m, p[i][0], p[i][1], p[i][2], p[i + 1][0], p[i + 1][1], p[i + 1][2], 0.32F, 14542591, 0.85F);
            DeathHard.gline(g, c.m, p[i][0], p[i][1], p[i][2], p[i + 1][0], p[i + 1][1], p[i + 1][2], 0.1F, 16777215, 1.0F);
        }

        VertexConsumer v = c.buf.getBuffer(RenderTypes.lightning());

        for (int i = 0; i + 1 < p.length; i++) {
            for (int layer = 0; layer < 3; layer++) {
                float w = new float[]{0.42F, 0.2F, 0.07F}[layer];
                int col = new int[]{1077570815, 1887414527, -252380929}[layer];
                beam(v, c.m, p[i], p[i + 1], w, col);
            }
        }
    }

    static void beam(VertexConsumer v, Matrix4f m, float[] a, float[] b, float w, int argb) {
        float h = w / 2.0F;
        v.addVertex(m, a[0] - h, a[1], a[2]).setColor(argb);
        v.addVertex(m, a[0] + h, a[1], a[2]).setColor(argb);
        v.addVertex(m, b[0] + h, b[1], b[2]).setColor(argb);
        v.addVertex(m, b[0] - h, b[1], b[2]).setColor(argb);
        v.addVertex(m, a[0], a[1], a[2] - h).setColor(argb);
        v.addVertex(m, a[0], a[1], a[2] + h).setColor(argb);
        v.addVertex(m, b[0], b[1], b[2] + h).setColor(argb);
        v.addVertex(m, b[0], b[1], b[2] - h).setColor(argb);
    }

    static float handY(float t) {
        if (t < 1.8F) {
            return DeathFx.lerp(26.0F, 4.0F, DeathFx.eo(DeathFx.cl(t / 1.8F)));
        } else if (t < 2.1F) {
            return DeathFx.lerp(4.0F, 4.9F, DeathFx.sm(1.8F, 2.1F, t));
        } else if (t < 2.24F) {
            return DeathFx.lerp(4.9F, 0.12F, DeathFx.ei((t - 2.1F) / 0.14F));
        } else if (t < 3.4F) {
            return 0.12F - 0.035F * DeathFx.sm(2.24F, 2.6F, t);
        } else {
            return t < 4.4F ? DeathFx.lerp(0.085F, 2.4F, DeathFx.sm(3.4F, 4.4F, t)) : 2.4F + 30.0F * DeathFx.ei(DeathFx.cl((t - 4.4F) / 1.3F));
        }
    }

    static void hand(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float hy = handY(t);
        boolean hit = t >= 2.24F;
        float press = hit ? 1.0F - DeathFx.sm(3.4F, 3.9F, t) : 0.0F;
        if (s.once(0, t > 0.05F)) {
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.0F, 0.45F);
        }

        if (s.once(1, t > 1.8F)) {
            c.sound(SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.6F);
        }

        if (s.once(2, hit)) {
            c.sound(SoundEvents.ANVIL_LAND, 1.0F, 0.45F);
            c.sound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.5F);
            c.sound(SoundEvents.BONE_BLOCK_BREAK, 1.0F, 0.5F);
            c.sound(SoundEvents.SLIME_BLOCK_BREAK, 1.0F, 0.5F);
            c.sound(SoundEvents.PLAYER_HURT, 1.0F, 0.6F);

            for (int i = 0; i < 230; i++) {
                double a = s.r.nextDouble() * Math.PI * 2.0;
                DeathMore.P p = blood(s, (float)Math.cos(a) * 0.25F, 0.12F, 0.2F + (float)Math.sin(a) * 0.25F);
                float sp = 3.0F + s.r.nextFloat() * 5.0F;
                p.vx = (float)Math.cos(a) * sp;
                p.vz = (float)Math.sin(a) * sp;
                p.vy = 0.6F + s.r.nextFloat() * 2.6F;
                p.s *= 1.15F;
                s.ps.add(p);
            }

            dirt(s, 0.0F, 0.2F, 46, 1.9F);
            pool(s, 0.0F, 0.2F, 1.75F, 2.25F);
        }

        if (hit && t < 3.4F && s.r.nextFloat() < c.dt * 14.0F) {
            double a = s.r.nextDouble() * Math.PI * 2.0;
            squirt(s, (float)Math.cos(a) * 0.85F, 0.1F, (float)Math.sin(a) * 0.85F, (float)Math.cos(a) * 1.4F, 0.0F, (float)Math.sin(a) * 1.4F, 5);
        }

        if (s.once(3, t > 3.4F)) {
            c.sound(SoundEvents.HONEY_BLOCK_BREAK, 1.0F, 0.5F);
        }

        if (s.once(4, t > 4.4F)) {
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.6F, 0.7F);
        }

        float fade = 1.0F - DeathFx.sm(end(5) - 1.2F, end(5) - 0.1F, t);
        VertexConsumer g = c.glow();
        float near = DeathFx.cl(1.0F - hy / 22.0F);
        DeathFx.disc(g, c.m, 0.0F, 0.014F, 0.2F, 0.0F, 1.0F + 1.3F * near, 0, 0.6F * near * near, 0, 0.0F, 28);
        if (hit) {
            float k = DeathFx.eo(DeathFx.cl((t - 2.24F) / 0.25F)) * fade;
            DeathFx.disc(g, c.m, 0.0F, 0.013F, 0.2F, 0.0F, 2.2F * k, 1708556, 0.55F * k, 1708556, 0.0F, 30);
        }

        if (!c.fp) {
            DeathMore.Fig fg = new DeathMore.Fig();
            float sq = DeathFx.cl((hy - 0.02F) / 1.95F);
            float fear = DeathFx.sm(0.4F, 1.2F, t);
            fg.headX = -0.9F * fear * (sq > 0.9F ? 1.0F : sq);
            float push = DeathFx.sm(1.4F, 1.9F, t);
            fg.armRX = DeathFx.lerp(-0.6F * fear, -3.0F, push);
            fg.armLX = fg.armRX;
            fg.armRZ = 0.25F * (1.0F - push);
            fg.armLZ = fg.armRZ;
            float shake = (float)Math.sin(t * 40.0F) * 0.04F * push * (hit ? 0.0F : 1.0F);
            fg.armRX += shake;
            fg.armLX -= shake;
            float back = -0.25F * DeathFx.sm(0.6F, 1.4F, t);
            float sy = hit ? 0.07F : Math.min(1.0F, sq);
            float sp = 1.0F + (1.0F - sy) * 0.95F;
            Matrix4f feet = new Matrix4f(c.m).translate(0.0F, 0.0F, back).scale(sp, Math.max(0.06F, sy), sp);
            int tint = c.skinTint(DeathFx.mix(16777215, 12595248, hit ? 0.55F : (1.0F - sy) * 0.6F));
            fg.draw(c.skin(), new Matrix4f(feet).translate(0.0F, 0.703F, 0.0F), tint, c.light);
        }

        if (hy < 31.0F) {
            float tremble = hit ? press * 0.018F * (float)Math.sin(t * 57.0F) : 0.0F;
            float grind = hit ? press * 0.06F * (float)Math.sin(t * 9.0F) : 0.0F;
            if (t < 2.1F) {
                DeathFx.sm(1.8F, 2.1F, t);
            } else {
                float spread = 1.0F - 0.6F * press;
            }

            if (t < 2.1F) {
                float curl = 0.55F - 0.4F * DeathFx.sm(1.8F, 2.1F, t);
            } else if (hit) {
                float curl = 0.12F + 0.25F * press;
            } else {
                float curl = 0.15F;
            }

            int hl = DeathFx.light(c.mc, c.f.ox, c.f.oy + 1.0 + Math.min(hy, 6.0F), c.f.oz);
            float K = 7.0F;
            float len = 12.0F * K * 0.05859375F;
            Matrix4f am = new Matrix4f(c.m).translate(tremble, hy + len / 2.0F, 0.0F).rotateY(grind).scale(K);
            VertexConsumer sk = c.skin();
            int tint = c.skinTint(16777215);
            DeathFx.skinBox(sk, am, 4.0F, 12.0F, 4.0F, 0.0F, 40, 16, tint, hl);
            DeathFx.skinBox(sk, am, 4.0F, 12.0F, 4.0F, 0.25F, 40, 32, tint, hl);
            if (hit) {
                VertexConsumer w = c.white();
                float hw = 2.0F * K * 0.05859375F;

                for (int i = 0; i < 12; i++) {
                    float bx = (DeathFx.hashF(i * 5 + 1) - 0.5F) * hw * 1.6F;
                    float bz = (DeathFx.hashF(i * 5 + 2) - 0.5F) * hw * 1.6F;
                    float r = 0.07F + DeathFx.hashF(i * 5 + 3) * 0.16F;
                    DeathFx.cube(w, c.m, tremble + bx - r, hy - 0.035F, bz - r, tremble + bx + r, hy - 0.015F, bz + r, 0xFF000000 | BLOOD[i % BLOOD.length], hl);
                    if (i < 6) {
                        float sy = hy + DeathFx.hashF(i * 7 + 4) * 0.8F;
                        DeathFx.cube(
                            w,
                            c.m,
                            tremble + hw + 0.005F,
                            sy,
                            bz - r * 0.5F,
                            tremble + hw + 0.02F,
                            sy + r * 1.5F,
                            bz + r * 0.5F,
                            0xFF000000 | BLOOD[i % BLOOD.length],
                            hl
                        );
                    }
                }
            }
        }
    }

    static void drawHand(VertexConsumer w, Matrix4f m, float spread, float curl, float t, int li, boolean bloody) {
        int sk = -1857150;
        int sd = -3568022;
        int sl = -998492;
        int kn = -2516872;
        DeathFx.cube(w, m, -0.85F, 0.03F, -0.92F, 0.85F, 0.4F, 0.9F, sk, li);
        DeathFx.cube(w, m, -0.8F, 0.0F, -0.96F, 0.8F, 0.43F, 0.94F, sk, li);
        DeathFx.cube(w, m, -0.96F, -0.03F, -0.86F, -0.44F, 0.3F, 0.12F, sl, li);
        DeathFx.cube(w, m, 0.46F, -0.025F, -0.82F, 0.88F, 0.26F, 0.34F, sl, li);
        DeathFx.cube(w, m, -0.7F, -0.02F, 0.5F, 0.74F, 0.12F, 0.92F, sl, li);
        float[] fx = new float[]{-0.58F, -0.2F, 0.2F, 0.58F};

        for (int i = 0; i < 4; i++) {
            DeathFx.cube(w, m, fx[i] - 0.05F, 0.42F, -0.7F + i * 0.05F, fx[i] + 0.05F, 0.455F, 0.86F, sd, li);
        }

        int vc = -4681601;
        DeathFx.cube(w, m, -0.36F, 0.43F, -0.9F, -0.31F, 0.448F, -0.2F, vc, li);
        DeathFx.cube(w, m, -0.31F, 0.43F, -0.25F, -0.08F, 0.448F, -0.2F, vc, li);
        DeathFx.cube(w, m, 0.3F, 0.43F, -0.9F, 0.35F, 0.448F, -0.1F, vc, li);
        DeathFx.cube(w, m, -0.66F, 0.06F, -1.42F, 0.66F, 0.48F, -0.85F, sk, li);
        DeathFx.cube(w, m, -0.72F, 0.12F, -1.12F, -0.6F, 0.36F, -0.94F, sd, li);
        DeathFx.cube(w, m, -0.62F, 0.3F, -1.48F, 0.62F, 2.3F, -0.78F, sk, li);
        DeathFx.cube(w, m, -0.78F, 2.2F, -1.64F, 0.78F, 2.55F, -0.62F, -14935518, li);
        DeathFx.cube(w, m, -0.74F, 2.5F, -1.6F, 0.74F, 42.0F, -0.66F, -13948877, li);
        float[] len = new float[]{0.92F, 1.0F, 0.95F, 0.78F};
        float[] wid = new float[]{0.33F, 0.35F, 0.32F, 0.27F};

        for (int i = 0; i < 4; i++) {
            float twitch = 0.04F * (float)Math.sin(t * 2.3F + i * 1.7F);
            Matrix4f fm = new Matrix4f(m).translate(fx[i], 0.2F, 0.9F).rotateY((i - 1.5F) * 0.1F * spread).rotateX(curl * 0.4F + twitch);
            float[] seg = new float[]{0.6F * len[i], 0.42F * len[i], 0.33F * len[i]};
            float fw = wid[i];
            float fh = 0.32F;

            for (int j = 0; j < 3; j++) {
                float hw = fw / 2.0F;
                float hh = fh / 2.0F;
                DeathFx.cube(w, fm, -hw * 1.07F, -hh * 1.05F, -0.04F, hw * 1.07F, hh * 1.1F, 0.07F, kn, li);
                DeathFx.cube(w, fm, -hw, -hh, 0.0F, hw, hh, seg[j], sk, li);
                DeathFx.cube(w, fm, -hw * 0.8F, -hh - 0.008F, seg[j] - 0.03F, hw * 0.8F, -hh, seg[j], sd, li);
                if (j == 2) {
                    DeathFx.cube(w, fm, -hw * 0.72F, hh - 0.01F, seg[j] * 0.42F, hw * 0.72F, hh + 0.025F, seg[j] + 0.012F, -729905, li);
                    DeathFx.cube(w, fm, -hw * 0.66F, hh, seg[j] - 0.01F, hw * 0.66F, hh + 0.027F, seg[j] + 0.03F, -2834, li);
                    DeathFx.cube(w, fm, -hw * 0.82F, -hh * 0.82F, seg[j], hw * 0.82F, hh * 0.82F, seg[j] + 0.05F, sk, li);
                }

                fm.translate(0.0F, 0.0F, seg[j]).rotateX(curl * (j == 0 ? 0.55F : 0.45F) + twitch * 0.5F);
                fw *= 0.93F;
                fh *= 0.92F;
            }
        }

        Matrix4f tm = new Matrix4f(m).translate(-0.8F, 0.16F, -0.25F).rotateY(-0.85F + 0.25F * (1.0F - spread)).rotateX(curl * 0.3F + 0.12F);
        float[] tl = new float[]{0.48F, 0.38F, 0.32F};
        float tw = 0.42F;
        float th = 0.36F;

        for (int j = 0; j < 3; j++) {
            float hw = tw / 2.0F;
            float hh = th / 2.0F;
            DeathFx.cube(w, tm, -hw * 1.06F, -hh * 1.05F, -0.04F, hw * 1.06F, hh * 1.08F, 0.07F, kn, li);
            DeathFx.cube(w, tm, -hw, -hh, 0.0F, hw, hh, tl[j], j == 0 ? sl : sk, li);
            if (j == 2) {
                DeathFx.cube(w, tm, -hw * 0.7F, hh - 0.01F, tl[j] * 0.4F, hw * 0.7F, hh + 0.025F, tl[j] + 0.012F, -729905, li);
                DeathFx.cube(w, tm, -hw * 0.8F, -hh * 0.8F, tl[j], hw * 0.8F, hh * 0.8F, tl[j] + 0.05F, sk, li);
            }

            tm.translate(0.0F, 0.0F, tl[j]).rotateX(curl * 0.35F).rotateY(0.25F);
            tw *= 0.92F;
            th *= 0.92F;
        }

        if (bloody) {
            for (int i = 0; i < 16; i++) {
                float bx = (DeathFx.hashF(i * 5 + 1) - 0.5F) * 1.4F;
                float bz = (DeathFx.hashF(i * 5 + 2) - 0.5F) * 1.5F;
                float r = 0.08F + DeathFx.hashF(i * 5 + 3) * 0.2F;
                DeathFx.cube(w, m, bx - r, -0.04F, bz - r * 0.8F, bx + r, -0.02F, bz + r * 0.8F, 0xFF000000 | BLOOD[i % BLOOD.length], li);
            }
        }
    }

    static void chest(DeathMore.C c) {
        DeathMore.S s = c.s;
        float t = c.t;
        float rise = DeathFx.eo(DeathFx.cl(t / 0.6F));
        float sink = DeathFx.ei(DeathFx.cl((t - 3.0F) / 0.85F));
        float cy = -0.95F * (1.0F - rise) - 1.05F * sink;
        float cz = 1.3F;
        float open;
        if (t < 1.25F) {
            open = 0.0F;
        } else if (t < 1.37F) {
            open = DeathFx.eo((t - 1.25F) / 0.12F);
        } else if (t < 2.1F) {
            open = 1.0F;
        } else if (t < 2.18F) {
            open = 1.0F - DeathFx.ei((t - 2.1F) / 0.08F);
        } else if (t < 2.9F) {
            open = 0.18F * Math.max(0.0F, (float)Math.sin((t - 2.18F) * 9.0F)) * (1.0F - DeathFx.sm(2.5F, 2.9F, t));
        } else {
            open = 0.0F;
        }

        boolean cutOff = t >= 2.18F;
        if (s.once(0, true)) {
            c.sound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.8F);
            dirt(s, 0.0F, cz, 26, 0.9F);
        }

        if (s.once(1, t > 1.25F)) {
            c.sound(SoundEvents.CHEST_OPEN, 1.0F, 0.7F);
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.5F, 1.6F);
        }

        if (s.once(2, t > 1.6F)) {
            c.sound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.5F);
        }

        if (s.once(3, t > 2.1F)) {
            c.sound(SoundEvents.CHEST_CLOSE, 1.0F, 0.55F);
        }

        if (s.once(4, cutOff)) {
            c.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.6F, 1.2F);
            c.sound(SoundEvents.SLIME_BLOCK_BREAK, 1.0F, 0.6F);
            c.sound(SoundEvents.PLAYER_HURT, 1.0F, 0.7F);

            for (int i = 0; i < 2; i++) {
                DeathMore.P p = new DeathMore.P();
                p.part = i == 0 ? 4 : 5;
                p.x = i == 0 ? -0.12F : 0.12F;
                p.y = 1.0F;
                p.z = cz;
                p.rx = (float) Math.PI;
                p.vx = (i == 0 ? -1.0F : 1.0F) * (0.8F + s.r.nextFloat() * 0.5F);
                p.vy = 3.0F + s.r.nextFloat() * 0.8F;
                p.vz = -1.6F - s.r.nextFloat() * 0.6F;
                p.wx = -6.0F + s.r.nextFloat() * 3.0F;
                p.wz = (i == 0 ? 1.0F : -1.0F) * (4.0F + s.r.nextFloat() * 4.0F);
                p.col = 16777215;
                s.ps.add(p);
            }

            burst(s, 0.0F, 0.7F, cz - 0.3F, 110, 3.0F);
            pool(s, 0.0F, cz - 0.7F, 0.7F, 2.2F);
        }

        if (s.once(5, t > 3.0F)) {
            c.sound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.6F);
            dirt(s, 0.0F, cz, 30, 0.8F);
        }

        if (t > 2.2F && t < 3.0F && s.r.nextFloat() < c.dt * 30.0F) {
            squirt(s, (s.r.nextFloat() - 0.5F) * 0.8F, 0.62F + cy, cz - 0.45F, 0.0F, 0.0F, -0.5F, 2);
        }

        if (!c.fp && !cutOff) {
            DeathMore.Fig g = new DeathMore.Fig();
            float walk = DeathFx.sm(0.6F, 1.2F, t);
            float pz = 0.42F * walk;
            boolean walking = t > 0.6F && t < 1.2F;
            float stride = walking ? (float)Math.sin(t * 11.0F) * 0.55F : 0.0F;
            g.legRX = stride;
            g.legLX = -stride;
            float reach = DeathFx.sm(1.05F, 1.3F, t);
            g.armRX = -stride * 0.6F - 1.3F * reach;
            g.armLX = stride * 0.6F - 1.3F * reach;
            g.headX = 0.4F * DeathFx.sm(0.15F, 0.5F, t);
            float lean = DeathFx.sm(1.4F, 1.6F, t) * 0.35F;
            float pull = DeathFx.ei(DeathFx.cl((t - 1.6F) / 0.45F));
            float hyy = 0.703F;
            float hz = pz;
            float pitch = lean;
            if (pull > 0.0F) {
                float u = 1.0F - pull;
                float[] p0 = new float[]{0.703F, pz};
                float[] p1 = new float[]{1.7F, cz - 0.2F};
                float[] p2 = new float[]{0.62F + cy, cz};
                hyy = u * u * p0[0] + 2.0F * u * pull * p1[0] + pull * pull * p2[0];
                hz = u * u * p0[1] + 2.0F * u * pull * p1[1] + pull * pull * p2[1];
                pitch = lean + ((float) Math.PI - lean) * DeathFx.eo(pull);
                g.armRX = -2.9F * pull - 1.3F * (1.0F - pull);
                g.armLX = g.armRX;
                g.legRX = 0.35F * (float)Math.sin(t * 30.0F) * pull;
                g.legLX = -g.legRX;
            }

            Matrix4f hip = new Matrix4f(c.m).translate(0.0F, hyy, hz).rotateX(pitch);
            g.draw(c.skin(), hip, c.skinTint(16777215), c.light);
        }

        if (sink < 0.999F) {
            float shake = t > 2.18F && t < 2.9F ? 0.05F * (float)Math.sin(t * 46.0F) * (1.0F - DeathFx.sm(2.2F, 2.9F, t)) : 0.0F;
            Matrix4f cm = new Matrix4f(c.m).translate(0.0F, cy, cz).rotateY((float) Math.PI + shake);
            int li = DeathFx.light(c.mc, c.f.ox, c.f.oy + 0.8, c.f.oz);

            try {
                if (chestModel == null) {
                    chestModel = new ChestModel(ChestModel.createSingleBodyLayer().bakeRoot());
                }

                chestModel.setupAnim(open);
                PoseStack ps = new PoseStack();
                ps.last().pose().set(new Matrix4f(cm).translate(-0.5F, 0.0F, -0.5F));
                ps.last().normal().set(new Matrix3f(cm).normal());
                chestModel.renderToBuffer(ps, c.buf.getBuffer(RenderTypes.entityCutoutNoCull(CHEST_TEX)), li, OverlayTexture.NO_OVERLAY);
            } catch (Throwable e) {
                VertexConsumer w = c.white();
                DeathFx.cube(w, cm, -0.44F, 0.0F, -0.44F, 0.44F, 0.62F, 0.44F, -6658766, li);
            }

            if (open > 0.02F || t > 1.25F && t < 2.2F) {
                VertexConsumer w = c.white();
                DeathFx.cube(w, cm, -0.375F, 0.627F, -0.375F, 0.375F, 0.633F, 0.375F, -16777216, 0);
                DeathFx.disc(c.glow(), cm, 0.0F, 0.64F, 0.0F, 0.0F, 0.4F, 2755130, 0.5F * open, 0, 0.0F, 16);
            }
        }
    }

    static void part(VertexConsumer v, Matrix4f m, int i, int tint, int light) {
        int[] p = PT[i];
        DeathFx.skinBox(v, m, p[0], p[1], p[2], 0.0F, p[3], p[4], tint, light);
        DeathFx.skinBox(v, m, p[0], p[1], p[2], INFL[i], p[5], p[6], tint, light);
    }

    static int pickPart(Random r) {
        float k = r.nextFloat();
        return k < 0.2F ? 0 : (k < 0.5F ? 1 : (k < 0.62F ? 2 : (k < 0.74F ? 3 : (k < 0.87F ? 4 : 5))));
    }

    static DeathMore.P inPart(Random r, int i) {
        DeathMore.P p = new DeathMore.P();
        p.x = STAND[i][0] + (r.nextFloat() - 0.5F) * PT[i][0] * 0.05859375F;
        p.y = STAND[i][1] + (r.nextFloat() - 0.5F) * PT[i][1] * 0.05859375F;
        p.z = STAND[i][2] + (r.nextFloat() - 0.5F) * PT[i][2] * 0.05859375F;
        p.rx = r.nextFloat() * 6.0F;
        p.ry = r.nextFloat() * 6.0F;
        p.wx = (r.nextFloat() - 0.5F) * 6.0F;
        p.wy = (r.nextFloat() - 0.5F) * 6.0F;
        p.seed = r.nextFloat();
        return p;
    }

    static DeathMore.P blood(DeathMore.S s, float x, float y, float z) {
        DeathMore.P p = new DeathMore.P();
        p.x = x;
        p.y = y;
        p.z = z;
        p.s = 0.03F + s.r.nextFloat() * 0.06F;
        p.col = BLOOD[s.r.nextInt(BLOOD.length)];
        p.blood = true;
        p.grav = 12.0F;
        p.rel = s.lastT;
        p.seed = s.r.nextFloat();
        p.wx = (s.r.nextFloat() - 0.5F) * 10.0F;
        p.wz = (s.r.nextFloat() - 0.5F) * 10.0F;
        return p;
    }

    static void burst(DeathMore.S s, float x, float y, float z, int n, float speed) {
        for (int i = 0; i < n; i++) {
            DeathMore.P p = blood(s, x + (s.r.nextFloat() - 0.5F) * 0.3F, y + (s.r.nextFloat() - 0.5F) * 0.3F, z + (s.r.nextFloat() - 0.5F) * 0.3F);
            double a = s.r.nextDouble() * Math.PI * 2.0;
            float sp = speed * (0.3F + s.r.nextFloat());
            p.vx = (float)Math.cos(a) * sp;
            p.vz = (float)Math.sin(a) * sp;
            p.vy = 1.0F + s.r.nextFloat() * speed * 1.2F;
            s.ps.add(p);
        }
    }

    static void squirt(DeathMore.S s, float x, float y, float z, float dx, float dy, float dz, int n) {
        for (int i = 0; i < n; i++) {
            DeathMore.P p = blood(s, x, y, z);
            p.vx = dx * (1.0F + s.r.nextFloat() * 2.0F) + (s.r.nextFloat() - 0.5F) * 1.2F;
            p.vy = dy + 0.8F + s.r.nextFloat() * 2.2F;
            p.vz = dz * (1.0F + s.r.nextFloat() * 2.0F) + (s.r.nextFloat() - 0.5F) * 1.2F;
            s.ps.add(p);
        }
    }

    static void dirt(DeathMore.S s, float x, float z, int n, float spread) {
        for (int i = 0; i < n; i++) {
            DeathMore.P p = new DeathMore.P();
            double a = s.r.nextDouble() * Math.PI * 2.0;
            float rr = spread * (0.4F + s.r.nextFloat() * 0.6F);
            p.x = x + (float)Math.cos(a) * rr * 0.6F;
            p.z = z + (float)Math.sin(a) * rr * 0.6F;
            p.y = 0.05F;
            p.vx = (float)Math.cos(a) * (1.0F + s.r.nextFloat() * 1.5F);
            p.vz = (float)Math.sin(a) * (1.0F + s.r.nextFloat() * 1.5F);
            p.vy = 2.0F + s.r.nextFloat() * 2.5F;
            p.s = 0.06F + s.r.nextFloat() * 0.08F;
            p.col = s.r.nextBoolean() ? 7031342 : 8806460;
            p.wx = (s.r.nextFloat() - 0.5F) * 12.0F;
            p.wz = (s.r.nextFloat() - 0.5F) * 12.0F;
            p.rel = s.lastT;
            p.seed = s.r.nextFloat();
            s.ps.add(p);
        }
    }

    static void pool(DeathMore.S s, float x, float z, float rad, float at) {
        s.pools.add(new float[]{x, z, rad, at, s.r.nextInt(1000)});
    }

    static void particles(DeathMore.C c, float fadeAt) {
        DeathMore.S s = c.s;
        float t = c.t;
        float dt = c.dt;
        if (!s.pools.isEmpty()) {
            VertexConsumer g = c.glow();
            float a = 1.0F - DeathFx.sm(fadeAt, fadeAt + 1.3F, t);

            for (float[] p : s.pools) {
                float k = DeathFx.eo(DeathFx.cl((t - p[3]) / 1.4F));
                DeathHard.poolDisc(g, c.m, p[0], p[1], p[2], k, a, (int)p[4]);
            }
        }

        if (!s.ps.isEmpty()) {
            VertexConsumer w = c.white();
            int extraPools = 0;

            for (DeathMore.P p : s.ps) {
                if (p.alive && p.part < 0 && !(t < p.rel)) {
                    step(p, dt);
                    if (p.landed && p.blood && !p.splat) {
                        p.splat = true;
                        if (s.pools.size() < 26 && s.r.nextFloat() < 0.18F) {
                            pool(s, p.x, p.z, 0.08F + s.r.nextFloat() * 0.14F, t);
                            extraPools++;
                        }
                    }

                    float shrink = 1.0F - DeathFx.sm(fadeAt + p.seed * 0.7F, fadeAt + p.seed * 0.7F + 0.8F, t);
                    float sz = p.s * shrink;
                    if (!(sz < 0.004F)) {
                        int col = p.col;
                        int li = c.light;
                        if (p.glow > 0.0F) {
                            float hot = 1.0F - DeathFx.sm(0.0F, 0.6F, t - p.rel);
                            if (hot > 0.0F) {
                                col = DeathFx.mix(col, 16738842, hot);
                                li = 15728880;
                            }
                        }

                        Matrix4f pm = new Matrix4f(c.m).translate(p.x, p.y, p.z);
                        if (p.landed && p.blood) {
                            float h = sz * 0.8F;
                            DeathFx.cube(w, pm, -h, -p.y + 0.004F, -h, h, -p.y + 0.012F, h, 0xFF000000 | col, li);
                        } else {
                            pm.rotateXYZ(p.rx, p.ry, p.rz);
                            float h = sz / 2.0F;
                            DeathFx.cube(w, pm, -h, -h, -h, h, h, h, 0xFF000000 | col, li);
                        }
                    }
                }
            }

            boolean any = false;

            for (DeathMore.P p : s.ps) {
                if (p.part >= 0 && p.alive) {
                    any = true;
                    break;
                }
            }

            if (any && !c.fp) {
                VertexConsumer v = c.skin();

                for (DeathMore.P p : s.ps) {
                    if (p.part >= 0 && p.alive) {
                        float half = p.part == 0 ? 0.24F : 0.12F;
                        stepPart(p, dt, half);
                        float sink = DeathFx.sm(fadeAt + 0.2F, fadeAt + 1.4F, t) * 0.5F;
                        Matrix4f pm = new Matrix4f(c.m).translate(p.x, p.y - sink, p.z).rotateXYZ(p.rx, p.ry, p.rz);
                        part(v, pm, p.part, c.skinTint(DeathFx.mix(p.col, 16777215, 0.0F)), c.light);
                    }
                }

                VertexConsumer w2 = c.white();

                for (DeathMore.P p : s.ps) {
                    if (p.part >= 0 && p.alive && p.part != 0) {
                        float sink = DeathFx.sm(fadeAt + 0.2F, fadeAt + 1.4F, t) * 0.5F;
                        Matrix4f pm = new Matrix4f(c.m).translate(p.x, p.y - sink, p.z).rotateXYZ(p.rx, p.ry, p.rz);
                        float hy = PT[p.part][1] * 0.05859375F / 2.0F;
                        DeathFx.cube(w2, pm, -0.115F, hy, -0.115F, 0.115F, hy + 0.02F, 0.115F, -8780539, c.light);
                    }
                }
            }
        }
    }

    static void step(DeathMore.P p, float dt) {
        if (!p.landed && !(dt <= 0.0F)) {
            p.vy = p.vy - p.grav * dt;
            float d = (float)Math.exp(-p.drag * dt);
            p.vx *= d;
            p.vz *= d;
            if (p.drag > 1.0F) {
                p.vy = Math.max(p.vy, -1.4F);
            }

            p.x = p.x + p.vx * dt;
            p.y = p.y + p.vy * dt;
            p.z = p.z + p.vz * dt;
            p.rx = p.rx + p.wx * dt;
            p.ry = p.ry + p.wy * dt;
            p.rz = p.rz + p.wz * dt;
            float floor = p.s / 2.0F;
            if (p.y <= floor && p.vy < 0.0F) {
                p.y = floor;
                p.landed = true;
                p.vx = p.vy = p.vz = 0.0F;
            }
        }
    }

    static void stepPart(DeathMore.P p, float dt, float half) {
        if (!p.landed && !(dt <= 0.0F)) {
            p.vy -= 11.0F * dt;
            p.x = p.x + p.vx * dt;
            p.y = p.y + p.vy * dt;
            p.z = p.z + p.vz * dt;
            p.rx = p.rx + p.wx * dt;
            p.ry = p.ry + p.wy * dt;
            p.rz = p.rz + p.wz * dt;
            if (p.y <= half && p.vy < 0.0F) {
                if (p.vy < -3.0F) {
                    p.vy = -p.vy * 0.25F;
                    p.vx *= 0.4F;
                    p.vz *= 0.4F;
                    p.wx *= 0.3F;
                    p.wz *= 0.3F;
                    p.y = half;
                } else {
                    p.y = half;
                    p.landed = true;
                    p.rx = (float) (Math.PI / 2);
                    p.rz = 0.0F;
                }
            }
        }
    }

    static int mul(int a, int b) {
        int r = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
        int g = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
        int bb = (a & 0xFF) * (b & 0xFF) / 255;
        return r << 16 | g << 8 | bb;
    }

    static final class C {
        Minecraft mc;
        MultiBufferSource buf;
        Matrix4f m;
        DeathFx.Fx f;
        DeathMore.S s;
        float t;
        float dt;
        int light;
        boolean fp;

        VertexConsumer white() {
            return this.buf.getBuffer(RenderTypes.entityCutoutNoCull(Accessories.WHITE));
        }

        VertexConsumer skin() {
            return this.buf.getBuffer(RenderTypes.entityCutoutNoCull(this.f.skin != null ? this.f.skin : Accessories.WHITE));
        }

        int skinTint(int rgb) {
            return this.f.skin != null ? 0xFF000000 | rgb : 0xFF000000 | DeathMore.mul(rgb, 9079434);
        }

        VertexConsumer glow() {
            return this.buf.getBuffer(RenderTypes.debugQuads());
        }

        void sound(SoundEvent e, float vol, float pitch) {
            try {
                if (this.mc.level == null) {
                    this.mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(e, pitch, Math.min(1.0F, vol) * 0.6F));
                } else {
                    this.mc.level.playLocalSound(this.f.ox, this.f.oy + 1.0, this.f.oz, e, SoundSource.PLAYERS, vol, pitch, false);
                }
            } catch (Throwable var5) {
            }
        }
    }

    static final class Fig {
        float headX;
        float armRX;
        float armRZ;
        float armLX;
        float armLZ;
        float legRX;
        float legLX;
        float sx = 1.0F;
        float sz = 1.0F;
        int only = 63;

        Matrix4f[] mats(Matrix4f hip) {
            return new Matrix4f[]{
                new Matrix4f(hip).translate(0.0F, 0.703F, 0.0F).rotateX(this.headX).translate(0.0F, 0.234F, 0.0F),
                new Matrix4f(hip).translate(0.0F, 0.3516F, 0.0F).scale(this.sx, 1.0F, this.sz),
                new Matrix4f(hip).translate(-0.3516F * this.sx, 0.586F, 0.0F).rotateX(this.armRX).rotateZ(-this.armRZ).translate(0.0F, -0.234F, 0.0F),
                new Matrix4f(hip).translate(0.3516F * this.sx, 0.586F, 0.0F).rotateX(this.armLX).rotateZ(this.armLZ).translate(0.0F, -0.234F, 0.0F),
                new Matrix4f(hip).translate(-0.1172F, 0.0F, 0.0F).rotateX(this.legRX).translate(0.0F, -0.3516F, 0.0F),
                new Matrix4f(hip).translate(0.1172F, 0.0F, 0.0F).rotateX(this.legLX).translate(0.0F, -0.3516F, 0.0F)
            };
        }

        void draw(VertexConsumer v, Matrix4f hip, int tint, int light) {
            Matrix4f[] o = this.mats(hip);

            for (int i = 0; i < 6; i++) {
                if ((this.only & 1 << i) != 0) {
                    DeathMore.part(v, o[i], i, tint, light);
                }
            }
        }
    }

    static final class P {
        float x;
        float y;
        float z;
        float vx;
        float vy;
        float vz;
        float s;
        float rx;
        float ry;
        float rz;
        float wx;
        float wy;
        float wz;
        int col;
        int part = -1;
        float rel;
        float grav = 11.0F;
        float drag = 0.2F;
        float seed;
        float glow;
        boolean landed;
        boolean blood;
        boolean splat;
        boolean alive = true;
    }

    static final class S {
        final int kind;
        final Random r;
        float lastT = -1.0F;
        long once;
        final List<DeathMore.P> ps = new ArrayList<>();
        final List<float[]> pools = new ArrayList<>();
        float[][] bolt;
        float boltAt = -1.0F;
        float[] trail = new float[0];

        S(int kind, Random r) {
            this.kind = kind;
            this.r = r;
        }

        boolean once(int bit, boolean when) {
            if (when && (this.once & 1L << bit) == 0L) {
                this.once |= 1L << bit;
                return true;
            } else {
                return false;
            }
        }
    }
}
