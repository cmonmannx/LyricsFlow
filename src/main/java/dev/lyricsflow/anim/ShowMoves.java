package dev.lyricsflow.anim;

import java.util.List;

/**
 * Menü karakterinin "gösteri" hareketleri: kodla tarif edilen, efektli uzun hareketler
 * (efektleri {@code app.cosmetic.MenuShow} çizer). Kanallar ve eksenler {@link MenuPose} ile aynıdır.
 */
final class ShowMoves {
    static final List<String> NAMES = List.of("backflip", "power_up", "arrow", "sword", "levitate");
    private static final float PI = (float)Math.PI;
    /** Takla dönerken gövdenin ortası yerinde kalsın diye: gövde ortasının yüksekliği. */
    private static final float MID = 0.85F;

    private ShowMoves() {
    }

    static float seconds(String name) {
        return switch (name) {
            case "backflip" -> 3.0F;
            case "power_up" -> 5.2F;
            case "arrow" -> 5.2F;
            case "sword" -> 6.0F;
            default -> 6.5F;
        };
    }

    static float sm(float a, float b, float t) {
        float x = Math.max(0.0F, Math.min(1.0F, (t - a) / (b - a)));
        return x * x * (3.0F - 2.0F * x);
    }

    /** a→b arasında açılır, c→d arasında kapanır. */
    static float pulse(float a, float b, float c, float d, float t) {
        return sm(a, b, t) * (1.0F - sm(c, d, t));
    }

    private static void to(float[] o, int ch, float target, float w) {
        o[ch] += (target - o[ch]) * w;
    }

    private static void arms(float[] o, float rx, float rz, float w) {
        to(o, MenuPose.RAX, rx, w);
        to(o, MenuPose.LAX, rx, w);
        to(o, MenuPose.RAZ, -rz, w);
        to(o, MenuPose.LAZ, rz, w);
    }

    private static void legs(float[] o, float rx, float rz, float w) {
        to(o, MenuPose.RLX, rx, w);
        to(o, MenuPose.LLX, rx, w);
        to(o, MenuPose.RLZ, -rz, w);
        to(o, MenuPose.LLZ, rz, w);
    }

    /** `o` dinlenme pozuyla dolu gelir. */
    static void pose(String name, float t, float[] o) {
        switch (name) {
            case "backflip" -> backflip(t, o);
            case "power_up" -> powerUp(t, o);
            case "arrow" -> arrow(t, o);
            case "sword" -> sword(t, o);
            default -> levitate(t, o);
        }
    }

    private static void backflip(float t, float[] o) {
        // çömel
        float crouch = pulse(0.0F, 0.35F, 0.46F, 0.56F, t);
        to(o, MenuPose.PY, -0.1F, crouch);
        to(o, MenuPose.TX, 0.4F, crouch);
        to(o, MenuPose.HX, 0.15F, crouch);
        legs(o, -0.5F, 0.0F, crouch);
        arms(o, 0.95F, 0.15F, crouch);
        // sıçra ve arkaya dön
        float u = Math.max(0.0F, Math.min(1.0F, (t - 0.5F) / 0.8F));
        float a = -2.0F * PI * sm(0.52F, 1.26F, t);
        float jump = 1.25F * 4.0F * u * (1.0F - u);
        o[MenuPose.RX] = a;
        o[MenuPose.PY] += jump + MID * (1.0F - (float)Math.cos(a));
        o[MenuPose.PZ] = -MID * (float)Math.sin(a);
        float launch = pulse(0.48F, 0.58F, 0.68F, 0.8F, t);
        arms(o, -2.7F, 0.2F, launch);
        float tuck = pulse(0.62F, 0.8F, 1.05F, 1.24F, t);
        legs(o, -1.35F, 0.0F, tuck);
        arms(o, -1.1F, -0.1F, tuck);
        to(o, MenuPose.HX, 0.3F, tuck);
        // yere in
        float land = pulse(1.24F, 1.32F, 1.5F, 1.85F, t);
        to(o, MenuPose.PY, o[MenuPose.PY] - 0.12F, land);
        to(o, MenuPose.TX, 0.32F, land);
        legs(o, -0.42F, 0.12F, land);
        arms(o, 0.2F, 0.95F, land);
        // kollar havada bitiş
        float fin = pulse(1.75F, 2.05F, 2.6F, 2.95F, t);
        arms(o, -0.15F, 2.45F, fin);
        to(o, MenuPose.HX, -0.22F, fin);
        to(o, MenuPose.TX, -0.1F, fin);
        to(o, MenuPose.PY, o[MenuPose.PY] + 0.03F, fin);
    }

    private static void powerUp(float t, float[] o) {
        float stance = pulse(0.0F, 0.4F, 4.5F, 5.1F, t);
        legs(o, 0.0F, 0.26F, stance);
        to(o, MenuPose.PY, -0.05F, stance);
        // güç topla: öne eğil, yumruklar yanda, titre
        float c = pulse(0.2F, 0.7F, 2.02F, 2.16F, t);
        float ramp = sm(0.3F, 2.0F, t);
        to(o, MenuPose.TX, 0.3F, c);
        to(o, MenuPose.HX, 0.32F, c);
        arms(o, -0.55F, 0.5F, c);
        float shake = (float)Math.sin(t * 52.0F) * 0.035F * c * ramp;
        o[MenuPose.PX] += shake * 0.5F;
        o[MenuPose.TZ] += shake;
        o[MenuPose.RAX] += shake * 2.0F;
        o[MenuPose.LAX] -= shake * 2.0F;
        // boşal: göğüs açık, baş geride, havada asılı
        float r = pulse(2.1F, 2.26F, 4.3F, 4.9F, t);
        to(o, MenuPose.TX, -0.26F, r);
        to(o, MenuPose.HX, -0.45F, r);
        arms(o, 0.4F, 1.05F, r);
        legs(o, 0.16F, 0.2F, r);
        to(o, MenuPose.PY, 0.42F + (float)Math.sin(t * 2.6F) * 0.04F, r);
        float trem = (float)Math.sin(t * 38.0F) * 0.02F * r;
        o[MenuPose.RAZ] += trem;
        o[MenuPose.LAZ] -= trem;
    }

    /** Ok yakalama: sağından gelen oku havada yakalar, evirip çevirir, geldiği yöne fırlatır. */
    static final float ARROW_CATCH = 1.0F;
    static final float ARROW_THROW = 2.95F;

    private static void arrow(float t, float[] o) {
        // fark eder: başını sağına çevirir, hafif çömelir
        float alert = pulse(0.05F, 0.4F, 1.3F, 1.6F, t);
        to(o, MenuPose.HY, -0.75F, alert);
        to(o, MenuPose.TY, -0.25F, alert);
        to(o, MenuPose.PY, -0.04F, alert);
        legs(o, 0.0F, 0.2F, pulse(0.05F, 0.4F, 4.6F, 5.1F, t));
        to(o, MenuPose.LAZ, 0.35F, alert);
        // kolunu yana uzatır ve yakalar; ok çarpınca kol ve gövde geri savrulur
        float reach = pulse(0.45F, 0.92F, 1.3F, 1.6F, t);
        to(o, MenuPose.RAZ, -1.35F, reach);
        to(o, MenuPose.RAX, -0.35F, reach);
        float hit = t > ARROW_CATCH ? (float)Math.exp(-(t - ARROW_CATCH) * 7.0F) : 0.0F;
        o[MenuPose.RAZ] += 0.45F * hit;
        o[MenuPose.RAX] += 0.2F * hit;
        o[MenuPose.TY] += 0.25F * hit;
        o[MenuPose.PX] += 0.07F * sm(ARROW_CATCH, ARROW_CATCH + 0.15F, t) * (1.0F - sm(1.4F, 2.0F, t));
        // inceler: oku önüne getirir, bakar, parmaklarında çevirir
        float look = pulse(1.3F, 1.6F, 2.2F, 2.4F, t);
        to(o, MenuPose.RAX, -1.15F, look);
        to(o, MenuPose.RAZ, -0.12F, look);
        to(o, MenuPose.RAY, 0.35F, look);
        to(o, MenuPose.HX, 0.28F, look);
        to(o, MenuPose.HY, -0.12F, look);
        to(o, MenuPose.LAX, 0.25F, look);
        to(o, MenuPose.LAZ, 0.55F, look);
        // gerilir: sağına döner, kol yukarı ve geriye, gövde geride
        float turn = sm(2.2F, 2.6F, t) * (1.0F - sm(3.3F, 3.9F, t));
        o[MenuPose.RY] = -1.1F * turn;
        float wind = pulse(2.25F, 2.7F, 2.88F, 2.97F, t);
        to(o, MenuPose.RAX, -3.45F, wind);
        to(o, MenuPose.RAZ, -0.3F, wind);
        to(o, MenuPose.RAY, 0.0F, wind);
        to(o, MenuPose.LAX, -1.45F, wind);
        to(o, MenuPose.LAZ, 0.1F, wind);
        to(o, MenuPose.TX, -0.22F, wind);
        to(o, MenuPose.TY, 0.35F, wind);
        to(o, MenuPose.HX, -0.05F, wind);
        to(o, MenuPose.HY, -0.1F, wind);
        to(o, MenuPose.LLX, -0.45F, wind);
        to(o, MenuPose.RLX, 0.35F, wind);
        // fırlatır: kol öne savrulur, gövde döner, adım atar
        float th = pulse(2.88F, 2.95F, 3.35F, 3.9F, t);
        float sw = sm(2.88F, 3.08F, t);
        to(o, MenuPose.RAX, -3.45F + 2.75F * sw, th);
        to(o, MenuPose.RAZ, -0.3F + 0.15F * sw, th);
        to(o, MenuPose.LAX, -0.6F + 0.4F * sw, th);
        to(o, MenuPose.LAZ, 0.35F, th);
        to(o, MenuPose.TX, -0.22F + 0.6F * sw, th);
        to(o, MenuPose.TY, 0.35F - 0.75F * sw, th);
        to(o, MenuPose.HX, 0.1F * sw, th);
        to(o, MenuPose.LLX, -0.55F, th);
        to(o, MenuPose.RLX, 0.5F * sw, th);
        to(o, MenuPose.PY, -0.08F * sw, th);
        // bitiş: elleri birbirine vurup silkeler
        float dust = pulse(4.3F, 4.45F, 4.85F, 5.15F, t);
        float clap = (float)Math.abs(Math.sin((t - 4.3F) * 18.0F));
        to(o, MenuPose.RAX, -0.95F, dust);
        to(o, MenuPose.LAX, -0.95F, dust);
        to(o, MenuPose.RAZ, 0.25F - 0.2F * clap, dust);
        to(o, MenuPose.LAZ, -0.25F + 0.2F * clap, dust);
        to(o, MenuPose.HX, 0.18F, dust);
    }

    private static void sword(float t, float[] o) {
        // gökten inen kılıcı yakala
        float reach = pulse(0.0F, 0.4F, 0.75F, 0.95F, t);
        to(o, MenuPose.RAX, -2.85F, reach);
        to(o, MenuPose.RAZ, -0.25F, reach);
        to(o, MenuPose.HX, -0.4F, reach);
        float guard = pulse(0.6F, 0.9F, 5.2F, 5.8F, t);
        legs(o, 0.0F, 0.2F, guard);
        to(o, MenuPose.LAZ, 0.45F, guard);
        to(o, MenuPose.LAX, 0.2F, guard);
        to(o, MenuPose.RAX, -0.5F, guard);
        // 1: yukarıdan çapraz
        float w1 = pulse(0.8F, 0.95F, 1.4F, 1.5F, t);
        float s1 = sm(0.98F, 1.14F, t);
        to(o, MenuPose.RAX, -2.7F + 2.3F * s1, w1);
        to(o, MenuPose.RAZ, -0.6F + 1.25F * s1, w1);
        to(o, MenuPose.TY, 0.5F - 1.0F * s1, w1);
        to(o, MenuPose.TX, 0.3F * s1, w1);
        to(o, MenuPose.RLX, -0.35F * s1, w1);
        // 2: yatay ters vuruş
        float w2 = pulse(1.4F, 1.52F, 2.05F, 2.18F, t);
        float s2 = sm(1.58F, 1.74F, t);
        to(o, MenuPose.RAX, -1.45F, w2);
        to(o, MenuPose.RAZ, 0.8F - 1.9F * s2, w2);
        to(o, MenuPose.TY, -0.75F + 1.5F * s2, w2);
        to(o, MenuPose.TX, 0.12F, w2);
        to(o, MenuPose.LLX, -0.3F * s2, w2);
        // 3: dönerek vuruş
        float w3 = pulse(2.1F, 2.22F, 3.0F, 3.2F, t);
        float s3 = sm(2.2F, 2.95F, t);
        o[MenuPose.RY] = -2.0F * PI * s3;
        to(o, MenuPose.RAX, -0.25F, w3);
        to(o, MenuPose.RAZ, -1.45F, w3);
        to(o, MenuPose.LAZ, 1.1F, w3);
        to(o, MenuPose.PY, 0.12F * (float)Math.sin(s3 * PI), w3);
        // 4: sıçra, iki elle yere sapla
        float up = pulse(3.2F, 3.5F, 3.9F, 4.0F, t);
        float u = Math.max(0.0F, Math.min(1.0F, (t - 3.4F) / 0.6F));
        o[MenuPose.PY] += 0.7F * 4.0F * u * (1.0F - u);
        arms(o, -2.9F, 0.12F, up);
        to(o, MenuPose.TX, -0.25F, up);
        to(o, MenuPose.HX, -0.2F, up);
        legs(o, -0.3F, 0.1F, up);
        float slam = pulse(3.94F, 4.02F, 5.15F, 5.6F, t);
        arms(o, -1.0F, -0.22F, slam);
        to(o, MenuPose.TX, 0.55F, slam);
        to(o, MenuPose.HX, -0.25F, slam);
        to(o, MenuPose.PY, -0.14F, slam);
        to(o, MenuPose.RLX, -0.6F, slam);
        to(o, MenuPose.LLX, 0.35F, slam);
    }

    private static void levitate(float t, float[] o) {
        float w = pulse(0.2F, 1.1F, 5.35F, 6.15F, t);
        float sit = pulse(0.5F, 1.2F, 5.3F, 6.0F, t);
        o[MenuPose.PY] = (0.78F + (float)Math.sin(t * 1.7F) * 0.06F) * w;
        // bağdaş: bacaklar öne ve içe
        to(o, MenuPose.RLX, -1.42F, sit);
        to(o, MenuPose.LLX, -1.42F, sit);
        to(o, MenuPose.RLZ, 0.36F, sit);
        to(o, MenuPose.LLZ, -0.36F, sit);
        // eller dizlerin üstünde
        arms(o, -0.62F, 0.55F, sit);
        to(o, MenuPose.RAY, -0.4F, sit);
        to(o, MenuPose.LAY, 0.4F, sit);
        to(o, MenuPose.TX, -0.04F, sit);
        float peak = pulse(2.9F, 3.3F, 4.3F, 4.9F, t);
        to(o, MenuPose.HX, 0.12F - 0.42F * peak, sit);
        arms(o, -0.5F, 1.2F, peak * sit);
        o[MenuPose.RY] = -2.0F * PI * sm(1.0F, 5.4F, t);
    }
}
