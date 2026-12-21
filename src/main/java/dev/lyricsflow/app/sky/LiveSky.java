package dev.lyricsflow.app.sky;

import dev.lyricsflow.app.config.Config;
import java.util.Random;

public final class LiveSky {
    public static final LiveSky MAIN = new LiveSky();
    private SkyPreset P;
    private float tr;
    private float tg;
    private float tb;
    private float hr;
    private float hg;
    private float hb;
    private float ar1;
    private float ag1;
    private float ab1;
    private float ar2;
    private float ag2;
    private float ab2;
    private double T;
    private float pattern = 1.0F;
    private float lively = 0.6F;
    private float breath = 1.0F;
    private float auroraOn = 1.0F;
    private double sunX;
    private double sunY;
    private double sunZ;
    private LiveSky.Body body;
    private float R;
    private float G;
    private float B;
    private static final double[][] PILLAR = new double[16][];

    public static LiveSky.Body body(SkyPreset p) {
        return switch (p) {
            case SYNTHWAVE -> new LiveSky.Body(180.0, 12.0, 12.0, 16765803, 3);
            case GOLDEN_HOUR -> new LiveSky.Body(200.0, 4.0, 3.6, 16761466, 0);
            case COTTON_CANDY -> new LiveSky.Body(120.0, 38.0, 2.4, 16774368, 0);
            case SAKURA -> new LiveSky.Body(60.0, 9.0, 2.6, 16769774, 0);
            case COSMOS -> new LiveSky.Body(60.0, 28.0, 5.0, 12166911, 1);
            case BLACK_HOLE -> new LiveSky.Body(165.0, 24.0, 5.2, 16757850, 2);
            case BLOOD_MOON -> new LiveSky.Body(200.0, 22.0, 4.4, 16728120, 1);
            case FROST -> new LiveSky.Body(210.0, 30.0, 2.6, p.moon, 1);
            case RAINBOW -> new LiveSky.Body(20.0, 20.0, 2.4, 16774872, 0);
            case SUNDOG -> new LiveSky.Body(200.0, 16.0, 2.2, 16775400, 0);
            default -> p.moon != 0 ? new LiveSky.Body(200.0, 26.0, 2.4, p.moon, 1) : null;
        };
    }

    public static boolean synthGap(double v, double t) {
        if (v > 0.45) {
            return false;
        }

        double s = -v * 6.0 + t * 0.12;
        s -= Math.floor(s);
        return s < 0.06 + 0.46 * Math.max(0.0, Math.min(1.0, (0.45 - v) / 1.45));
    }

    public void prepare(SkyPreset p, int a1, int a2, double t, Config c) {
        this.P = p;
        this.tr = r(p.top);
        this.tg = g(p.top);
        this.tb = b(p.top);
        this.hr = r(p.horizon);
        this.hg = g(p.horizon);
        this.hb = b(p.horizon);
        this.ar1 = r(a1);
        this.ag1 = g(a1);
        this.ab1 = b(a1);
        this.ar2 = r(a2);
        this.ag2 = g(a2);
        this.ab2 = b(a2);
        this.T = t * 2.2;
        if (c != null) {
            this.pattern = Math.max(0.2F, Math.min(1.5F, c.skyPattern));
            this.lively = Math.max(0.0F, Math.min(1.0F, c.skyLively));
            this.breath = c.skyBreath <= 0.01F ? 1.0F : 0.85F + 0.15F * (float)Math.sin(t * 0.45 * Math.max(0.2F, c.skyBreath));
            this.auroraOn = c.fxAurora ? 1.0F : 0.0F;
        }

        this.body = body(p);
        if (this.body != null) {
            double a = Math.toRadians(this.body.az());
            double e = Math.toRadians(this.body.el());
            this.sunX = -Math.sin(a) * Math.cos(e);
            this.sunY = Math.sin(e);
            this.sunZ = Math.cos(a) * Math.cos(e);
        }
    }

    public static int synthColor(double v) {
        float k = (float)Math.max(0.0, Math.min(1.0, (v + 1.0) / 2.0));
        int lo = 16727450;
        int mid = 16747100;
        int hi = 16769658;
        return k < 0.5F ? mix(lo, mid, k * 2.0F) : mix(mid, hi, (k - 0.5F) * 2.0F);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
        int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static float r(int c) {
        return (c >> 16 & 0xFF) / 255.0F;
    }

    private static float g(int c) {
        return (c >> 8 & 0xFF) / 255.0F;
    }

    private static float b(int c) {
        return (c & 0xFF) / 255.0F;
    }

    private void add(float r, float g, float b, float k) {
        this.R += r * k;
        this.G += g * k;
        this.B += b * k;
    }

    private void over(float r, float g, float b, float k) {
        k = Math.max(0.0F, Math.min(1.0F, k));
        this.R = this.R + (r - this.R) * k;
        this.G = this.G + (g - this.G) * k;
        this.B = this.B + (b - this.B) * k;
    }

    public int color(double x, double y, double z, float elDeg) {
        SkyPreset p = this.P;
        double az = Math.toDegrees(Math.atan2(-x, z));
        if (az < 0.0) {
            az += 360.0;
        }

        double t = this.T;
        float k = (float)Math.pow(clamp(elDeg / 72.0F), 0.55);
        this.R = this.hr + (this.tr - this.hr) * k;
        this.G = this.hg + (this.tg - this.hg) * k;
        this.B = this.hb + (this.tb - this.hb) * k;
        if (elDeg < 0.0F) {
            float d = clamp(-elDeg / 6.0F) * 0.55F;
            this.R *= 1.0F - d;
            this.G *= 1.0F - d;
            this.B *= 1.0F - d;
        }

        float lowGlow = (float)Math.exp(-Math.max(0.0F, elDeg) / 9.0);
        switch (p) {
            case SYNTHWAVE:
                this.synth(elDeg);
                break;
            case GOLDEN_HOUR:
                this.add(1.0F, 0.55F, 0.28F, 0.5F * lowGlow);
                this.clouds(x, y, z, 0.54F, 0.85F, 16761994, 5909598, 0.02);
                break;
            case COTTON_CANDY:
                this.add(1.0F, 0.8F, 0.92F, 0.14F * lowGlow);
                this.clouds(x, y, z, 0.6F, 0.92F, 16777215, 15907032, 0.025);
                break;
            case SAKURA:
                this.add(1.0F, 0.61F, 0.8F, 0.4F * lowGlow);
                this.clouds(x, y, z, 0.57F, 0.6F, 16771314, 13144248, 0.02);
                break;
            case COSMOS:
                this.galaxyBand(x, y, z);
                this.add(this.ar2, this.ag2, this.ab2, 0.08F * lowGlow);
                break;
            case BLACK_HOLE:
                this.milkyWay(x, y, z, 0.22F);
                this.accretion(az, elDeg);
                break;
            case BLOOD_MOON:
                this.add(1.0F, 0.23F, 0.16F, 0.25F * lowGlow);
                this.clouds(x, y, z, 0.6F, 0.75F, 12070970, 1704968, 0.03);
                break;
            case FROST:
                this.iceBands(az, elDeg);
                this.curtains(az, elDeg, 0.45F);
                this.milkyWay(x, y, z, 0.2F);
                break;
            case AURORA:
            case CUSTOM:
                this.milkyWay(x, y, z, 0.16F);
                this.curtains(az, elDeg, 1.0F);
                this.add(this.ar1, this.ag1, this.ab1, 0.06F * lowGlow);
                break;
            case NEBULA:
                this.swirl(x, y, z);
                this.add(this.ar1, this.ag1, this.ab1, 0.1F * lowGlow);
                break;
            case NEON_CITY:
                this.cityGlow(az, elDeg);
                this.clouds(x, y, z, 0.62F, 0.55F, 6958202, 789022, 0.03);
                break;
            case MIDNIGHT:
                this.milkyWay(x, y, z, 0.5F);
                this.add(0.16F, 0.23F, 0.56F, 0.18F * lowGlow);
                break;
            case DEEP_SEA:
                this.caustics(x, y, z, elDeg);
                this.add(this.ar2, this.ag2, this.ab2, 0.16F * lowGlow);
                break;
            case STORM:
                this.clouds(x, y, z, 0.3F, 0.97F, 5923960, 1185311, 0.11);
                break;
            case INFERNO:
                this.lava(x, y, z, elDeg);
                this.add(1.0F, 0.35F, 0.08F, 0.35F * lowGlow);
                break;
            case MATRIX:
                this.code(az, elDeg);
                break;
            case PRISM:
                this.prism(az, elDeg);
                break;
            case PULSAR:
                this.milkyWay(x, y, z, 0.25F);
                this.pulsar(x, y, z);
                break;
            case AQUARELL:
                this.paint(x, y, z, elDeg);
                break;
            case RIFT:
                this.milkyWay(x, y, z, 0.2F);
                this.rift(x, y, z);
                break;
            case SUPERNOVA:
                this.supernova(x, y, z);
                this.add(this.ar2, this.ag2, this.ab2, 0.06F * lowGlow);
                break;
            case WARP:
                this.warp(x, y, z);
                break;
            case SILK:
                this.silk(az, elDeg);
                this.add(this.ar1, this.ag1, this.ab1, 0.12F * lowGlow);
                break;
            case ECLIPSE:
                this.eclipse(x, y, z, elDeg);
                break;
            case VORTEX:
                this.milkyWay(x, y, z, 0.18F);
                this.vortex(x, y, z, az, elDeg);
                break;
            case PLASMA:
                this.milkyWay(x, y, z, 0.2F);
                this.plasma(x, y, z);
                break;
            case KALEIDO:
                this.kaleido(az, elDeg);
                break;
            case HOLOGRID:
                this.holoGrid(az, elDeg);
                break;
            case TWIN_SUNS:
                this.twinSuns(x, y, z, elDeg);
                break;
            case CRYSTAL:
                this.crystal(x, y, z);
                this.add(this.ar1, this.ag1, this.ab1, 0.08F * lowGlow);
                break;
            case FIREWORKS:
                this.milkyWay(x, y, z, 0.15F);
                this.fireworks(x, y, z);
                break;
            case SATURN:
                this.milkyWay(x, y, z, 0.3F);
                this.saturn(x, y, z);
                break;
            case BIOLUME:
                this.biolume(az, elDeg);
                break;
            case METEOR:
                this.milkyWay(x, y, z, 0.35F);
                this.meteors(x, y, z);
                break;
            case EARTHRISE:
                this.milkyWay(x, y, z, 0.4F);
                this.earthrise(x, y, z);
                break;
            case RAINBOW:
                this.clouds(x, y, z, 0.57F, 0.9F, 16777215, 13227752, 0.02);
                this.rainbow(x, y, z, elDeg);
                break;
            case STAR_TRAILS:
                this.starTrails(x, y, z);
                this.add(0.2F, 0.3F, 0.6F, 0.2F * lowGlow);
                break;
            case MOONS:
                this.milkyWay(x, y, z, 0.25F);
                this.add(this.hr, this.hg, this.hb, 0.35F * lowGlow);
                this.moon3(x, y, z, 215.0, 26.0, 9.0, this.ar1, this.ag1, this.ab1, 0.9);
                this.moon3(x, y, z, 186.0, 41.0, 4.4, this.ar2, this.ag2, this.ab2, -1.1);
                this.moon3(x, y, z, 243.0, 15.0, 2.3, 1.0F, 0.72F, 0.85F, 0.3);
                break;
            case COMET:
                this.milkyWay(x, y, z, 0.3F);
                this.comet(x, y, z);
                break;
            case TUNNEL:
                this.tunnel(az, elDeg);
                break;
            case DREAM:
                this.dream(x, y, z);
                break;
            case CONSTELLATION:
                this.milkyWay(x, y, z, 0.3F);
                this.constellation(az, elDeg);
                break;
            case RED_GIANT:
                this.redGiant(x, y, z);
                break;
            case PIXEL:
                this.pixel(x, y, z);
                break;
            case OPAL:
                this.opal(x, y, z);
                break;
            case SUNDOG:
                this.clouds(x, y, z, 0.62F, 0.45F, 16777215, 14542069, 0.012);
                this.sundog(az, elDeg, x, y, z);
        }

        if (this.body != null) {
            this.bodyGlow(x, y, z, az, elDeg);
        }

        int ri = Math.round(soft(this.R) * 255.0F);
        int gi = Math.round(soft(this.G) * 255.0F);
        int bi = Math.round(soft(this.B) * 255.0F);
        return ri << 16 | gi << 8 | bi;
    }

    private static float soft(float v) {
        if (v <= 0.8F) {
            return Math.max(0.0F, v);
        }

        float o = v - 0.8F;
        return 0.8F + 0.2F * (o / (o + 0.2F));
    }

    private void synth(float el) {
        float glow = (float)Math.exp(-Math.max(0.0F, el) / 9.0);
        this.add(this.ar1, this.ag1, this.ab1, 0.5F * glow);
        double line = Math.exp(-Math.pow((el - 0.7) / 0.6, 2.0));
        float pulse = 0.75F + 0.25F * (float)Math.sin(this.T * 1.6);
        this.add(this.ar2, this.ag2, this.ab2, (float)(line * 0.85 * pulse));
        this.add(this.ar2, this.ag2, this.ab2, 0.08F * (float)Math.exp(-Math.max(0.0F, el) / 3.0));
        if (el > 20.0F) {
            double sl = 0.5 + 0.5 * Math.sin(el * 1.3 - this.T * 0.5);
            this.add(this.ar1, this.ag1, this.ab1, (float)(0.03 * sl * smooth(20.0, 40.0, el) * this.pattern));
        }
    }

    private void curtains(double az, float el, float strength) {
        if (!(this.auroraOn <= 0.0F) && !(el < -2.0F)) {
            double azr = Math.toRadians(az);
            double t = this.T * (0.3 + this.lively * 0.45);

            for (int k = 0; k < 2; k++) {
                double base = 17 + k * 11 + 7.0 * Math.sin(azr * 2.0 + t * 0.22 + k * 1.7) + 3.0 * Math.sin(azr * 5.0 - t * 0.35 + k);
                double h = el - base;
                double vert = h < 0.0 ? Math.exp(-h * h / 3.0) : Math.exp(-h / (15.0 + 6 * k));
                if (!(vert < 0.01)) {
                    double fold = 0.55 + 0.45 * Math.sin(azr * 9.0 + 2.5 * Math.sin(azr * 2.0 + t * 0.45) + t * 0.7 + k * 3);
                    double where = smooth(0.25, 0.65, noise(Math.cos(azr) * 0.6876 + k * 5, Math.sin(azr) * 0.6876 + t * 0.04, k + 0.3));
                    float in = (float)(vert * (0.35 + 0.65 * fold) * (0.25 + 0.75 * where) * (k == 0 ? 1.0 : 0.6) * strength * this.pattern * this.breath);
                    float m = clamp((float)(h / 18.0));
                    this.add(this.ar1 + (this.ar2 - this.ar1) * m, this.ag1 + (this.ag2 - this.ag1) * m, this.ab1 + (this.ab2 - this.ab1) * m, in * 0.85F);
                }
            }
        }
    }

    private void swirl(double x, double y, double z) {
        double t = this.T * 0.012 * (0.5 + this.lively);
        double ca = Math.cos(t);
        double sa = Math.sin(t);
        double rx = x * ca - z * sa;
        double rz = x * sa + z * ca;
        double w1 = fbm(rx * 1.2 + 3.0, y * 1.2, rz * 1.2, 2);
        double w2 = fbm(rx * 1.2, y * 1.2 + 7.0, rz * 1.2 + 1.0, 2);
        double n = fbm(rx * 1.8 + w1 * 2.2, y * 1.8 + w2 * 2.2, rz * 1.8 - w1 * 1.5 + t * 2.0, 3);
        double cloud = smooth(0.36, 0.78, n);
        double core = smooth(0.58, 0.86, n);
        if (!(cloud < 0.01)) {
            float mm = (float)smooth(0.3, 0.7, w1);
            float k = (float)(cloud * 0.6 * this.pattern * this.breath);
            this.add(this.ar2 + (this.ar1 - this.ar2) * mm, this.ag2 + (this.ag1 - this.ag2) * mm, this.ab2 + (this.ab1 - this.ab2) * mm, k);
            this.add(1.0F, 0.92F, 1.0F, (float)(core * 0.22 * this.pattern));
        }
    }

    private void accretion(double az, float el) {
        LiveSky.Body bd = this.body;
        if (bd != null) {
            double du = ((az - bd.az()) % 360.0 + 540.0) % 360.0 - 180.0;
            du *= Math.cos(Math.toRadians(el));
            double dv = el - bd.el();
            double R = bd.radius();
            double flat = 0.2;
            double rr = Math.sqrt(du * du + Math.pow(dv / flat, 2.0));
            double dist = Math.sqrt(du * du + dv * dv);
            if (dist > R) {
                this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-(dist - R) / (R * 0.9)) * 0.35 * this.pattern));
            }

            if (!(rr < R * 1.1) && !(rr > R * 6.5)) {
                double band = smooth(R * 1.1, R * 1.35, rr) * (1.0 - smooth(R * 3.0, R * 6.5, rr));
                double ang = Math.atan2(dv / flat, du);
                double a2 = ang - this.T * 0.3;
                double streak = 0.5 + 0.5 * noise(Math.cos(a2) * 3.0, Math.sin(a2) * 3.0 + rr * 0.3, 4.2);
                double doppler = 1.0 + 0.75 * (-du / rr);
                float in = (float)(band * streak * doppler * this.pattern);
                float hot = clamp((float)(1.0 - (rr - R * 1.1) / (R * 3.0)));
                this.add(
                    this.ar2 + (1.0F - this.ar2) * hot * 0.7F,
                    this.ag2 + (this.ag1 - this.ag2) * hot + (1.0F - this.ag1) * hot * 0.3F,
                    this.ab2 + (this.ab1 - this.ab2) * hot,
                    in * 1.1F
                );
            }
        }
    }

    private void galaxyBand(double x, double y, double z) {
        double t = this.T * 0.004;
        double nx = 0.36 * Math.cos(t) - 0.73 * Math.sin(t);
        double ny = 0.58;
        double nz = 0.36 * Math.sin(t) + 0.73 * Math.cos(t);
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double d = (x * nx + y * ny + z * nz) / l;
        double band = Math.exp(-d * d / 0.04);
        if (!(band < 0.01)) {
            double core = Math.exp(-d * d / 0.005);
            double tint = fbm(x * 2.2 + 5.0, y * 2.2, z * 2.2, 2);
            this.add(this.ar1, this.ag1, this.ab1, (float)(band * smooth(0.45, 0.75, tint) * 0.22 * this.pattern));
            double n = fbm(x * 5.0 + 2.0, y * 5.0, z * 5.0 - 1.0, 3);
            double dust = Math.exp(-d * d / 0.0025) * smooth(0.45, 0.7, fbm(x * 11.0, y * 11.0 + 3.0, z * 11.0, 2));
            float in = (float)(band * (0.4 + 0.8 * n) * (1.0 - 0.7 * dust) * this.pattern);
            float m = (float)smooth(0.3, 0.8, n);
            this.add(this.ar2 + (this.ar1 - this.ar2) * m, this.ag2 + (this.ag1 - this.ag2) * m, this.ab2 + (this.ab1 - this.ab2) * m, in * 0.45F);
            this.add(1.0F, 0.9F, 0.8F, (float)(core * (1.0 - 0.7 * dust) * 0.35 * this.pattern));
        }
    }

    private void cityGlow(double az, float el) {
        float low = (float)Math.exp(-Math.max(0.0F, el) / 10.0);
        this.add(this.ar1, this.ag1, this.ab1, 0.42F * low);
        this.add(this.ar2, this.ag2, this.ab2, 0.22F * (float)Math.exp(-Math.max(0.0F, el) / 3.5));
        double azc = Math.toRadians(az);
        double city = smooth(0.4, 0.8, noise(Math.cos(azc) * 2.865, 0.5 + Math.sin(azc) * 2.865, 1.3));
        this.add(this.ar1, this.ag1, this.ab1, (float)(0.22 * city * Math.exp(-Math.max(0.0F, el) / 5.0)));
        if (!(el < -1.0F)) {
            for (int i = 0; i < 3; i++) {
                double center = 60 + i * 120 + 28.0 * Math.sin(this.T * 0.25 + i * 2.1);
                double tilt = 18.0 * Math.sin(this.T * 0.18 + i);
                double daz = ((az - center - tilt * el / 60.0) % 360.0 + 540.0) % 360.0 - 180.0;
                double w = 1.8 + el * 0.06;
                double beam = Math.exp(-(daz * daz) / (w * w)) * Math.exp(-Math.max(0.0F, el) / 50.0) * smooth(-1.0, 3.0, el);
                if (!(beam < 0.005)) {
                    float br = (float)(beam * 0.5 * this.pattern);
                    if (i == 1) {
                        this.add(this.ar2, this.ag2, this.ab2, br);
                    } else if (i == 0) {
                        this.add(this.ar1, this.ag1, this.ab1, br);
                    } else {
                        this.add(0.9F, 0.9F, 1.0F, br * 0.8F);
                    }
                }
            }
        }
    }

    private void iceBands(double az, float el) {
        if (!(el < 2.0F)) {
            double azi = Math.toRadians(az);
            double n = noise(Math.cos(azi) * 1.719, this.T * 0.05 + Math.sin(azi) * 1.719, 2.2);
            double band = Math.pow(0.5 + 0.5 * Math.sin(el * 0.35 + n * 3.0 - this.T * 0.15), 6.0);
            this.add(this.ar1, this.ag1, this.ab1, (float)(0.16 * band * smooth(5.0, 25.0, el) * this.pattern));
        }
    }

    private void lava(double x, double y, double z, float el) {
        double t = this.T * 0.03 * (0.6 + this.lively);
        double w = fbm(x * 1.6 + 3.0, y * 1.6 - t, z * 1.6, 2);
        double n = fbm(x * 2.4 + w * 1.6 + t, y * 2.4 - t * 0.7, z * 2.4 - w * 1.2, 3);
        double vein = Math.pow(1.0 - Math.abs(2.0 * n - 1.0), 6.0);
        double pulse = 0.75 + 0.25 * Math.sin(this.T * 1.3 + n * 12.0);
        float k = (float)(vein * pulse * this.pattern * this.breath * (0.4 + 0.6 * smooth(-2.0, 20.0, el)));
        this.add(this.ar1, this.ag1, this.ab1, k * 1.1F);
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.pow(vein, 3.0) * 0.8 * this.pattern));
        this.add(0.5F, 0.06F, 0.02F, (float)(smooth(0.45, 0.8, n) * 0.18));
    }

    private void code(double az, float el) {
        if (!(el < -2.0F)) {
            double colW = 4.0;
            double col = Math.floor(az / colW);
            double h1 = hash3((int)col, 7, 3);
            double h2 = hash3((int)col, 11, 5);
            double speed = 0.25 + h1 * 0.5 * (0.5 + this.lively);
            double head = 90.0 - (this.T * speed * 0.35 + h2) % 1.0 * 110.0;
            double d = head - el;
            double cell = Math.floor(el / 3.0);
            double flick = hash3((int)col, (int)cell, (int)Math.floor(this.T * 3.0 + h1 * 7.0)) > 0.25 ? 1.0 : 0.35;
            double edge = Math.abs(az / colW - col - 0.5) < 0.38 ? 1.0 : 0.2;
            if (d < 0.0) {
                double trail = Math.exp(d / 14.0) * flick * edge;
                this.add(this.ar1, this.ag1, this.ab1, (float)(trail * 0.75 * this.pattern));
            }

            if (Math.abs(d) < 2.2) {
                this.add(this.ar2, this.ag2, this.ab2, (float)((1.0 - Math.abs(d) / 2.2) * edge * this.pattern));
            }

            this.add(this.ar1, this.ag1, this.ab1, (float)(0.05 * flick * edge * (0.5 + 0.5 * Math.sin(this.T + col))));
        }
    }

    private void prism(double az, float el) {
        double azr = Math.toRadians(az);
        double t = this.T * (0.15 + this.lively * 0.2);
        double beams = Math.pow(0.5 + 0.5 * Math.sin(azr * 7.0 + t + el * 0.035), 14.0);
        double beams2 = Math.pow(0.5 + 0.5 * Math.sin(azr * 11.0 - t * 1.3 + el * 0.02 + 1.0), 18.0);
        double fall = smooth(0.0, 75.0, el);
        double hue = (az / 360.0 + this.T * 0.02) % 1.0;
        int c = hsv(hue, 0.6, 1.0);
        int c2 = hsv((hue + 0.33) % 1.0, 0.6, 1.0);
        this.add(r(c), g(c), b(c), (float)(beams * fall * 0.5 * this.pattern * this.breath));
        this.add(r(c2), g(c2), b(c2), (float)(beams2 * fall * 0.35 * this.pattern));
        double top = Math.exp(-(90.0F - el) / 18.0);
        this.add(1.0F, 0.95F, 1.0F, (float)(top * 0.25 * this.pattern));
    }

    private void pulsar(double x, double y, double z) {
        double a = Math.toRadians(30.0);
        double e = Math.toRadians(50.0);
        double px = -Math.sin(a) * Math.cos(e);
        double py = Math.sin(e);
        double pz = Math.cos(a) * Math.cos(e);
        double dot = x * px + y * py + z * pz;
        double ang = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang / 1.2) * 0.9 + Math.exp(-ang / 6.0) * 0.25));
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-ang / 14.0) * 0.2));
        double t = this.T * (0.5 + this.lively * 0.6);
        double ux = -Math.sin(a + (Math.PI / 2));
        double uz = Math.cos(a + (Math.PI / 2));
        double vx = py * uz;
        double vy = pz * ux - px * uz;
        double vz = -py * ux;
        double nx = Math.cos(t) * ux + Math.sin(t) * vx;
        double ny = Math.sin(t) * vy;
        double nz = Math.cos(t) * uz + Math.sin(t) * vz;
        double band = x * nx + y * ny + z * nz;
        double beam = Math.exp(-band * band / 0.0025) * Math.exp(-ang / 55.0);
        this.add(this.ar1, this.ag1, this.ab1, (float)(beam * 0.7 * this.pattern));
        double ringR = this.T * 0.25 % 1.0 * 70.0;
        double ring = Math.exp(-Math.pow((ang - ringR) / 2.0, 2.0)) * (1.0 - ringR / 70.0);
        this.add(this.ar2, this.ag2, this.ab2, (float)(ring * 0.45 * this.pattern * this.breath));
    }

    private static double[] sdir(double azDeg, double elDeg) {
        double a = Math.toRadians(azDeg);
        double e = Math.toRadians(elDeg);
        return new double[]{-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)};
    }

    private static double around(double x, double y, double z, double[] c) {
        double ux = c[2];
        double uz = -c[0];
        double ul = Math.sqrt(ux * ux + uz * uz) + 1.0E-9;
        ux /= ul;
        uz /= ul;
        double vx = c[1] * uz;
        double vy = c[2] * ux - c[0] * uz;
        double vz = -c[1] * ux;
        return Math.atan2(x * vx + y * vy + z * vz, x * ux + z * uz);
    }

    private static double angDeg(double x, double y, double z, double[] c) {
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, x * c[0] + y * c[1] + z * c[2]))));
    }

    private float mixc(float a, float b, double k) {
        return (float)(a + (b - a) * Math.max(0.0, Math.min(1.0, k)));
    }

    private void addMix(double k, float in) {
        this.add(this.mixc(this.ar1, this.ar2, k), this.mixc(this.ag1, this.ag2, k), this.mixc(this.ab1, this.ab2, k), in);
    }

    private void rift(double x, double y, double z) {
        double d = -x * 0.513 + y * 0.42 - z * 0.747;
        double t = this.T * 0.05 * (0.5 + this.lively);
        double wob = (fbm(x * 3.0 + t, y * 3.0 - t, z * 3.0, 3) - 0.5) * 0.16 + (noise(x * 14.0, y * 14.0 + this.T * 0.4, z * 14.0) - 0.5) * 0.03;
        double dd = d + wob;
        double along = fbm(x * 5.0 - t * 3.0, y * 5.0, z * 5.0 + t * 2.0, 2);
        double open = 0.6 + 0.4 * Math.sin(this.T * 0.7 + along * 6.0);
        double core = Math.exp(-dd * dd / (1.8E-4 * open));
        double edge = Math.exp(-dd * dd / 0.0025);
        double glow = Math.exp(-Math.abs(dd) / 0.09);
        this.addMix(smooth(0.35, 0.65, along), (float)(edge * 0.9 * this.pattern * this.breath));
        this.add(1.0F, 1.0F, 1.0F, (float)(core * 1.2 * this.pattern));
        this.add(this.ar1, this.ag1, this.ab1, (float)(glow * 0.22 * this.pattern));
        this.addMix(0.5, (float)(Math.exp(-Math.abs(dd) / 0.35) * 0.12 * this.pattern));
        double w = fbm(x * 2.2 + dd * 6.0, y * 2.2 - t * 2.0, z * 2.2 + t, 3);
        double wisp = Math.pow(1.0 - Math.abs(2.0 * w - 1.0), 8.0) * Math.exp(-Math.abs(dd) / 0.25);
        this.addMix(1.0 - w, (float)(wisp * 0.45 * this.pattern));
    }

    private void supernova(double x, double y, double z) {
        double[] c = sdir(200.0, 30.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c);
        double flick = 0.85 + 0.15 * Math.sin(this.T * 3.0);
        this.add(1.0F, 1.0F, 1.0F, (float)((Math.exp(-ang / 0.9) * 1.3 + Math.exp(-ang / 4.0) * 0.45) * flick));
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-ang / 12.0) * 0.35 * this.breath));
        double rays = Math.pow(0.5 + 0.5 * Math.sin(th * 13.0 + noise(th * 3.0, this.T * 0.2, 1.0) * 4.0), 10.0) * Math.exp(-ang / 18.0);
        this.add(this.mixc(1.0F, this.ar1, 0.4), this.mixc(0.9F, this.ag1, 0.4), this.mixc(0.8F, this.ab1, 0.4), (float)(rays * 0.6 * this.pattern));

        for (int i = 0; i < 2; i++) {
            double R = (this.T * 0.07 + i * 0.5) % 1.0 * 85.0;
            double rd = (ang - R) / (1.5 + R * 0.05);
            double ring = Math.exp(-rd * rd) * (1.0 - R / 85.0);
            this.addMix(1.0 - i, (float)(ring * 0.55 * this.pattern));
        }

        double n = fbm(x * 3.0 + 2.0, y * 3.0 + this.T * 0.01, z * 3.0, 4);
        double fil = Math.pow(1.0 - Math.abs(2.0 * n - 1.0), 6.0) * Math.exp(-ang / 45.0);
        this.addMix(fbm(x * 1.5, y * 1.5, z * 1.5 + 5.0, 2), (float)(fil * 0.7 * this.pattern));
    }

    private void warp(double x, double y, double z) {
        double[] c = sdir(0.0, 12.0);
        double ang = Math.acos(Math.max(-1.0, Math.min(1.0, x * c[0] + y * c[1] + z * c[2])));
        double th = around(x, y, z, c);
        double lanes = 140.0;
        double lf = (th / (Math.PI * 2) + 0.5) * lanes;
        double lane = Math.floor(lf);
        double h = hash3((int)lane, 3, 9);
        double h2 = hash3((int)lane, 5, 1);
        double speed = (0.25 + h * 0.6) * (0.6 + this.lively);
        double r = ang / Math.PI;
        double head = (this.T * speed * 0.18 + h2) % 1.0;
        double s = head * head;
        double dr = s - r;
        double len = 0.04 + 0.12 * s;
        double streak = dr >= 0.0 ? (dr <= len * 4.0 ? Math.exp(-dr / len) : 0.0) : Math.exp(dr / 0.004);
        double width = 1.0 - Math.abs(lf - lane - 0.5) * 2.0;
        streak *= Math.pow(width, 3.0) * (h2 >= 0.45 ? 1.0 : 0.0) * smooth(0.0, 0.05, r);
        this.addMix(h, (float)(streak * 1.1 * this.pattern));
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-ang * 8.0) * 0.6 * this.breath + Math.exp(-ang * 2.0) * 0.12));
        this.add(1.0F, 1.0F, 1.0F, (float)Math.exp(-ang * 40.0) * 0.9F);
    }

    private void silk(double az, float el) {
        if (!(el < -4.0F)) {
            double azr = Math.toRadians(az);
            double t = this.T * (0.12 + this.lively * 0.15);

            for (int k = 0; k < 3; k++) {
                double c = 22.0 + k * 16.0 + 9.0 * Math.sin(azr * 2.0 + t + k * 2.1) + 5.0 * Math.sin(azr * 5.0 - t * 1.4 + k);
                double w = 4.0 + 2.5 * Math.sin(azr * 3.0 + t * 0.7 + k);
                double h = (el - c) / w;
                double band = Math.exp(-h * h);
                if (!(band < 0.01)) {
                    double fold = 0.55 + 0.45 * Math.sin(azr * 18.0 + 3.0 * Math.sin(azr * 3.0 + t) + t * 2.0 + k);
                    double sheen = Math.pow(Math.max(0.0, 1.0 - Math.abs(h)), 6.0);
                    this.addMix(0.5 + 0.5 * Math.sin(azr * 2.0 + k * 2.0 + t * 0.3), (float)(band * (0.35 + 0.65 * fold) * 0.6 * this.pattern * this.breath));
                    this.add(1.0F, 1.0F, 1.0F, (float)(sheen * fold * 0.25 * this.pattern));
                }
            }
        }
    }

    private void eclipse(double x, double y, double z, float el) {
        double[] c = sdir(160.0, 26.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c);
        double R = 4.6;
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-Math.max(0.0F, el) / 7.0) * 0.55));
        double stream = 0.55 + 0.45 * noise(th * 2.5, this.T * 0.05, 3.0);
        double rays = Math.pow(0.5 + 0.5 * Math.sin(th * 9.0 + noise(th, this.T * 0.1, 7.0) * 5.0), 4.0);
        double out = Math.max(0.0, ang - R);
        double corona = Math.exp(-out / (2.2 + 4.0 * rays * stream)) * (0.8 + 0.4 * rays);
        this.add(this.ar1, this.ag1, this.ab1, (float)(corona * 1.1 * this.pattern * this.breath));
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-out / 0.5) * 0.9));
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / 9.0) * 0.4 * this.breath + Math.exp(-out / 1.6) * 0.5));
        double disc = smooth(R, R - 0.15, ang);
        this.over(0.01F, 0.008F, 0.012F, (float)disc);
    }

    private static double gmod(double a, double b) {
        return a - b * Math.floor(a / b);
    }

    private void addC(int c, double k) {
        this.add(r(c), g(c), b(c), (float)k);
    }

    private void addMixWhite(float toward, double inten) {
        this.add(this.mixc(1.0F, this.ar1, toward), this.mixc(1.0F, this.ag1, toward), this.mixc(1.0F, this.ab1, toward), (float)inten);
    }

    private void vortex(double x, double y, double z, double az, float el) {
        if (!(el < -10.0F)) {
            double r = (90.0 - el) / 90.0;
            double th = Math.toRadians(az);
            double t = this.T * 0.08 * (0.5 + this.lively);
            double sp = th * 3.0 + Math.log(r + 0.03) * 6.0 - t * 3.0;
            double band = Math.pow(0.5 + 0.5 * Math.cos(sp), 3.0);
            double n = fbm(x * 3.0 + t, y * 3.0, z * 3.0 - t, 3);
            double dens = band * (0.6 + 0.8 * n) * Math.exp(-r * 1.6);
            this.addMix(n, (float)(dens * 0.9 * this.pattern * this.breath));
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-r * 4.0) * 0.25));
            double rr = (r - 0.08) / 0.025;
            this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-rr * rr) * 0.8 * this.pattern));
            this.over(0.0F, 0.0F, 0.0F, (float)(1.0 - smooth(0.035, 0.07, r)));
        }
    }

    private void plasma(double x, double y, double z) {
        double[] c = sdir(30.0, 20.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c);
        double bolts = 0.0;

        for (int i = 0; i < 6; i++) {
            double base = i * 1.0472 + 0.6 * Math.sin(this.T * 0.3 + i * 1.7);
            double wig = (noise(ang * 0.3 + i * 13.0, this.T * 0.9, i) - 0.5) * 0.9 + (noise(ang * 1.4, this.T * 1.7, i + 5.0) - 0.5) * 0.25;
            double dth = Math.abs(gmod(th - base - wig * Math.min(ang / 25.0, 1.2) + 3.14159265, 6.2831853) - 3.14159265);
            double w = (0.012 + 9.0E-4 * ang) * 25.0 / Math.max(ang, 4.0);
            double reach = Math.exp(-ang / (16.0 + 7.0 * Math.sin(this.T * 0.8 + i))) * (1.0 - smooth(30.0, 45.0, ang));
            bolts += Math.exp(-dth * dth / (w * w)) * reach;
        }

        this.addMixWhite(0.35F, bolts * 0.9 * this.pattern);
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-ang / 6.0) * 0.6 * this.breath));
        this.add(1.0F, 1.0F, 1.0F, (float)Math.exp(-ang / 1.5));
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-ang / 25.0) * 0.18));
    }

    private void kaleido(double az, float el) {
        if (!(el < -8.0F)) {
            double r = (90.0 - el) / 90.0;
            double th = Math.toRadians(az);
            double seg = 0.7853981625;
            double a = gmod(th + this.T * 0.02, seg);
            a = Math.abs(a - seg * 0.5);
            double px = Math.cos(a) * r * 4.0;
            double py = Math.sin(a) * r * 4.0;
            double n = fbm(px + this.T * 0.05, py - this.T * 0.03, r * 2.0, 3);
            double rings = 0.5 + 0.5 * Math.sin(r * 28.0 - this.T * 0.6 + n * 6.0);
            int col = hsv(n * 1.5 + r * 0.5 + this.T * 0.01, 0.85, 1.0);
            double k = rings * rings * (0.35 + 0.65 * n);
            double petal = Math.pow(0.5 + 0.5 * Math.cos(a * 16.0 + r * 9.0 - this.T * 0.3), 6.0) * Math.exp(-r * 1.2);
            float in = (float)((k * 0.8 + petal * 0.45) * this.pattern * this.breath * smooth(1.15, 0.7, r));
            this.add(
                this.mixc(r(col), this.mixc(this.ar1, this.ar2, n), 0.3),
                this.mixc(g(col), this.mixc(this.ag1, this.ag2, n), 0.3),
                this.mixc(b(col), this.mixc(this.ab1, this.ab2, n), 0.3),
                in
            );
            this.add(1.0F, 1.0F, 1.0F, (float)(Math.pow(rings, 24.0) * 0.25 * this.pattern));
        }
    }

    private static double[] hexCell(double px, double py) {
        double ax = gmod(px, 1.0) - 0.5;
        double ay = gmod(py, 1.7320508) - 0.8660254;
        double bx = gmod(px - 0.5, 1.0) - 0.5;
        double by = gmod(py - 0.8660254, 1.7320508) - 0.8660254;
        return ax * ax + ay * ay < bx * bx + by * by ? new double[]{ax, ay} : new double[]{bx, by};
    }

    private static double hexEdge(double gx, double gy) {
        gx = Math.abs(gx);
        gy = Math.abs(gy);
        return Math.max(gx * 0.5 + gy * 0.8660254, gx);
    }

    private void holoGrid(double az, float el) {
        if (!(el < -2.0F)) {
            double px = az / 360.0 * 60.0;
            double py = el / 90.0 * 16.0;
            double[] gc = hexCell(px, py);
            double e = hexEdge(gc[0], gc[1]);
            double le = (0.5 - e) / 0.025;
            double line = Math.exp(-le * le);
            double fade = smooth(-2.0, 8.0, el) * (0.4 + 0.6 * smooth(80.0, 30.0, el));
            double idx = px - gc[0];
            double idy = py - gc[1];
            double h = hash3((int)Math.floor(idx * 2.0), (int)Math.floor(idy * 2.0), 7);
            double bl = h * 7.0 + this.T * 0.05 * (0.3 + h);
            double blink = smooth(0.85, 1.0, bl - Math.floor(bl));
            double sc = (el - gmod(this.T * 4.0, 110.0) + 10.0) / 2.5;
            double scan = Math.exp(-sc * sc);
            this.add(this.ar1, this.ag1, this.ab1, (float)(line * 0.55 * fade * this.pattern * (0.7 + 0.3 * this.breath)));
            this.add(this.ar2, this.ag2, this.ab2, (float)(blink * 0.35 * fade * this.pattern));
            this.add(1.0F, 1.0F, 1.0F, (float)(scan * (0.25 + line * 0.8) * fade));
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-Math.max(0.0F, el) / 8.0) * 0.25));
        }
    }

    private void twinSuns(double x, double y, double z, float el) {
        double[] c1 = sdir(200.0, 9.0);
        double[] c2 = sdir(222.0, 4.5);
        double a1 = angDeg(x, y, z, c1);
        double a2 = angDeg(x, y, z, c2);
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-Math.max(0.0F, el) / 10.0) * 0.5 * this.breath));
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-a1 / 14.0) * 0.45 + Math.exp(-a1 / 3.0) * 0.6));
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-a2 / 12.0) * 0.4 + Math.exp(-a2 / 2.5) * 0.6));
        this.over(this.mixc(1.0F, this.ar1, 0.25), this.mixc(1.0F, this.ag1, 0.25), this.mixc(1.0F, this.ab1, 0.25), (float)(1.0 - smooth(2.6, 3.0, a1)));
        this.over(this.mixc(1.0F, this.ar2, 0.3), this.mixc(1.0F, this.ag2, 0.3), this.mixc(1.0F, this.ab2, 0.3), (float)(1.0 - smooth(1.7, 2.0, a2)));
        double haze = fbm(x * 2.0 + this.T * 0.01, y * 6.0, z * 2.0, 3);
        this.add(
            this.mixc(this.ar1, this.ar2, 0.5),
            this.mixc(this.ag1, this.ag2, 0.5),
            this.mixc(this.ab1, this.ab2, 0.5),
            (float)(haze * haze * haze * Math.exp(-Math.max(0.0F, el) / 18.0) * 0.35 * this.pattern)
        );
    }

    private void crystal(double x, double y, double z) {
        double px = x * 4.0;
        double py = y * 4.0 + this.T * 0.01;
        double pz = z * 4.0;
        int ix = (int)Math.floor(px);
        int iy = (int)Math.floor(py);
        int iz = (int)Math.floor(pz);
        double f1 = 8.0;
        double f2 = 8.0;
        double id = 0.0;

        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = -1; k <= 1; k++) {
                    int cx = ix + i;
                    int cy = iy + j;
                    int cz = iz + k;
                    double dx = cx + hash3(cx, cy, cz) - px;
                    double dy = cy + hash3(cx + 31, cy, cz) - py;
                    double dz = cz + hash3(cx, cy + 57, cz) - pz;
                    double dd = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dd < f1) {
                        f2 = f1;
                        f1 = dd;
                        id = hash3(cx, cy + 11, cz + 5);
                    } else if (dd < f2) {
                        f2 = dd;
                    }
                }
            }
        }

        double edge = f2 - f1;
        double facet = 0.5 + 0.5 * Math.sin(id * 40.0 + this.T * 0.4);
        this.addMix(id, (float)((0.12 + 0.28 * facet) * this.pattern * this.breath));
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-edge / 0.035) * 0.55 * this.pattern));
        this.addC(hsv(id + f1 * 0.3 + this.T * 0.02, 0.6, 1.0), Math.exp(-edge / 0.12) * 0.18 * this.pattern);
    }

    private void fireworks(double x, double y, double z) {
        double t = this.T * 0.45 * (0.6 + this.lively * 0.6);

        for (int i = 0; i < 7; i++) {
            double per = 3.0 + i * 0.55;
            double u = (t + i * 1.3) / per;
            int n = (int)Math.floor(u);
            double ph = u - Math.floor(u);
            double[] c = sdir(hash3(n, i, 1) * 360.0, 20.0 + hash3(n, i, 2) * 45.0);
            double ang = angDeg(x, y, z, c);
            if (!(ang > 28.0)) {
                double R = Math.sqrt(ph) * 17.0;
                double sr = (ang - R) / (0.6 + R * 0.06);
                double shell = Math.exp(-sr * sr);
                double spark = Math.pow(0.5 + 0.5 * Math.cos(around(x, y, z, c) * 24.0 + hash3(n, i, 4) * 10.0), 16.0);
                double fade = (1.0 - ph) * (1.0 - ph) * smooth(0.0, 0.05, ph);
                this.addC(hsv(hash3(n, i, 3), 0.8, 1.0), shell * (0.25 + spark * 1.2) * fade * this.pattern);
                this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang / 1.2) * (1.0 - smooth(0.0, 0.12, ph)) * 1.2));
            }
        }
    }

    private void saturn(double x, double y, double z) {
        double[] c = sdir(70.0, 30.0);
        double ang = angDeg(x, y, z, c);
        if (!(ang > 45.0)) {
            double th = around(x, y, z, c);
            double lx = ang * Math.cos(th);
            double ly = ang * Math.sin(th);
            double Rp = 13.0;
            double a = Math.toRadians(-18.0);
            double rx = lx * Math.cos(a) + ly * Math.sin(a);
            double ry0 = -lx * Math.sin(a) + ly * Math.cos(a);
            double ry = ry0 / 0.3;
            double rr = Math.sqrt(rx * rx + ry * ry) / Rp;
            double ringA = smooth(1.3, 1.38, rr)
                * smooth(2.2, 2.08, rr)
                * (0.55 + 0.45 * Math.sin(rr * 40.0))
                * (1.0 - 0.7 * smooth(1.62, 1.66, rr) * smooth(1.74, 1.7, rr));
            float rcr = this.mixc(this.ar1, 1.0F, 0.35);
            float rcg = this.mixc(this.ag1, 1.0F, 0.35);
            float rcb = this.mixc(this.ab1, 1.0F, 0.35);
            this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-Math.max(0.0, ang - Rp) / 2.5) * 0.35 * this.breath));
            if (ry0 > 0.0) {
                this.add(rcr, rcg, rcb, (float)(ringA * 0.55 * this.pattern));
            }

            if (ang < Rp) {
                double nx = lx / Rp;
                double ny = ly / Rp;
                double nz = Math.sqrt(Math.max(0.0, 1.0 - nx * nx - ny * ny));
                double ll = Math.sqrt(0.9950000000000001);
                double lit = Math.max(0.0, (-nx * 0.55 + ny * 0.45 + nz * 0.7) / ll);
                double band = 0.5 + 0.5 * Math.sin(ny * 16.0 + (noise(nx * 4.0, ny * 22.0, this.T * 0.02) - 0.5) * 3.0);
                double sh = 0.08 + 0.92 * lit;
                this.over(
                    (float)(this.mixc(this.ar2 * 0.55F, this.ar1, band) * sh),
                    (float)(this.mixc(this.ag2 * 0.55F, this.ag1, band) * sh),
                    (float)(this.mixc(this.ab2 * 0.55F, this.ab1, band) * sh),
                    (float)(1.0 - smooth(Rp - 0.25, Rp, ang))
                );
            }

            if (ry0 <= 0.0) {
                this.add(rcr, rcg, rcb, (float)(ringA * 0.7 * this.pattern));
            }
        }
    }

    private void biolume(double az, float el) {
        if (!(el < -5.0F)) {
            double t = this.T * 0.03 * (0.5 + this.lively);

            for (int L = 0; L < 2; L++) {
                double sc = 14.0 + L * 10.0;
                double px = az / 360.0 * sc;
                double py = el / 90.0 * sc * 0.25 - t * (0.6 + L * 0.5);
                double ipx = Math.floor(px);
                double ipy = Math.floor(py);
                double fpx = px - ipx;
                double fpy = py - ipy;

                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        int cx = (int)gmod(ipx + i, sc);
                        int cy = (int)(ipy + j);
                        double h = hash3(cx, cy, 3 + L);
                        if (!(h < 0.55)) {
                            double ox = hash3(cx, cy, 11 + L);
                            double oy = hash3(cx, cy, 21 + L);
                            double qx = i + ox - fpx;
                            double qy = j + oy - fpy;
                            double dd = Math.sqrt(qx * qx + qy * qy);
                            double pulse = 0.6 + 0.4 * Math.sin(this.T * 0.8 * (0.5 + h) + h * 40.0);
                            double glow = Math.exp(-dd * dd / 0.012) * 1.2 + Math.exp(-dd / 0.16) * 0.4;
                            this.addMix(ox, (float)(glow * pulse * (0.9 - L * 0.35) * this.pattern));
                        }
                    }
                }
            }

            this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-Math.max(0.0F, el) / 10.0) * 0.18));
        }
    }

    private void meteors(double x, double y, double z) {
        double[] c = sdir(300.0, 62.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c);
        double lf = (th / 6.2831853 + 0.5) * 240.0;
        double lane = Math.floor(lf);
        int li = (int)lane;
        double w = Math.max(0.0, 1.0 - Math.abs(lf - lane - 0.5) * 2.0);
        double h = hash3(li, 7, 3);
        double h2 = hash3(li, 2, 8);
        double h3 = hash3(li, 9, 1);
        double per = 4.0 + h * 7.0;
        double u = (this.T * 0.3 * (0.6 + this.lively) + h2 * per) / per;
        double ph = u - Math.floor(u);
        double on = (hash3(li, (int)Math.floor(u), 5) >= 0.3 ? 1.0 : 0.0) * (ph < 0.16 ? 1.0 : 0.0);
        double p2 = ph / 0.16;
        double fade = smooth(0.0, 0.08, p2) * (1.0 - smooth(0.7, 1.0, p2)) * on;
        double head = 8.0 + h3 * 30.0 + p2 * 70.0;
        double dr = head - ang;
        double len = 6.0 + h * 10.0;
        double streak = dr >= 0.0 ? (dr <= len * 4.0 ? Math.exp(-dr / len) : 0.0) : Math.exp(dr / 0.4);
        double wf = w * w;
        this.addMixWhite((float)(0.3 + 0.4 * h3), streak * wf * fade * 2.6 * this.pattern);
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-dr * dr * 2.0) * wf * fade * 1.4));
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-ang / 30.0) * 0.08));
    }

    private void earthrise(double x, double y, double z) {
        double[] c = sdir(150.0, 15.0);
        double ang = angDeg(x, y, z, c);
        if (!(ang > 60.0)) {
            double Rp = 24.0;
            double o = Math.max(0.0, ang - Rp);
            this.add(this.ar1, this.ag1, this.ab1, (float)((Math.exp(-o / 1.2) * 0.5 + Math.exp(-o / 6.0) * 0.22) * this.breath));
            if (ang < Rp) {
                double th = around(x, y, z, c);
                double nx = ang * Math.cos(th) / Rp;
                double ny = ang * Math.sin(th) / Rp;
                double nz = Math.sqrt(Math.max(0.0, 1.0 - nx * nx - ny * ny));
                double rot = this.T * 0.004 * (0.5 + this.lively);
                double sx = nx * Math.cos(rot) + nz * Math.sin(rot);
                double sz = -nx * Math.sin(rot) + nz * Math.cos(rot);
                double land = smooth(0.5, 0.55, fbm(sx * 2.4 + 3.0, ny * 2.4, sz * 2.4, 4));
                double cloud = smooth(0.5, 0.74, fbm(sx * 3.6 + rot * 3.0, ny * 5.5 + 9.0, sz * 3.6, 3));
                double lit = smooth(-0.05, 0.4, -nx * 0.6 + ny * 0.5 + nz * 0.62);
                double ice = smooth(0.8, 0.9, Math.abs(ny));
                double w = Math.max(cloud * 0.85, ice);
                double rim = Math.pow(1.0 - nz, 2.5) * 0.7;
                float pr = this.mixc(this.mixc(this.mixc(this.ar1 * 0.3F, this.ar2 * 0.7F, land), 1.0F, w), this.ar1, rim);
                float pg = this.mixc(this.mixc(this.mixc(this.ag1 * 0.4F, this.ag2 * 0.7F, land), 1.0F, w), this.ag1, rim);
                float pb = this.mixc(this.mixc(this.mixc(this.ab1 * 0.75F, this.ab2 * 0.45F, land), 1.0F, w), this.ab1, rim);
                double sh = 0.03 + 0.97 * lit;
                double city = (1.0 - lit) * land * (1.0 - cloud) * smooth(0.7, 0.8, noise(sx * 38.0, ny * 38.0, sz * 38.0));
                this.over(
                    (float)(pr * sh + city * 0.9), (float)(pg * sh + city * 0.7), (float)(pb * sh + city * 0.35), (float)(1.0 - smooth(Rp - 0.25, Rp, ang))
                );
            }
        }
    }

    private void rainbow(double x, double y, double z, float el) {
        double[] c = sdir(200.0, -20.0);
        double ang = angDeg(x, y, z, c);
        double low = smooth(-1.0, 9.0, el) * this.breath;
        double k = (ang - 39.5) / 3.6;
        if (k > -0.4 && k < 1.4) {
            double band = smooth(-0.3, 0.12, k) * smooth(1.3, 0.88, k);
            int col = hsv(0.8 * (1.0 - clamp(k)), 0.8, 1.0);
            this.over(r(col), g(col), b(col), (float)(band * 0.5 * low * this.pattern));
        }

        double k2 = (ang - 50.0) / 4.6;
        if (k2 > -0.4 && k2 < 1.4) {
            double band = smooth(-0.3, 0.12, k2) * smooth(1.3, 0.88, k2);
            int col = hsv(0.8 * clamp(k2), 0.7, 1.0);
            this.over(r(col), g(col), b(col), (float)(band * 0.17 * low * this.pattern));
        }

        this.over(1.0F, 1.0F, 1.0F, (float)((1.0 - smooth(30.0, 39.5, ang)) * 0.07 * low));
    }

    private void starTrails(double x, double y, double z) {
        double[] c = sdir(0.0, 44.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c) - this.T * 0.01 * (0.4 + this.lively);

        for (int L = 0; L < 3; L++) {
            double rf = ang * (1.3 + L * 0.9) + L * 0.37;
            double ri = Math.floor(rf);
            int ii = (int)ri;
            double h = hash3(ii, 17 + L, 5);
            if (!(h < 0.4)) {
                double h2 = hash3(ii, 3, 29 + L);
                double h3 = hash3(ii, 41, 7 + L);
                double len = 0.7 + 1.1 * h3;
                double a = gmod(th - h2 * 6.2831853, 6.2831853);
                if (!(a > len)) {
                    double dd = rf - ri - 0.5;
                    double line = Math.exp(-dd * dd / 0.018);
                    double ends = smooth(0.0, 0.05, a) * smooth(len, len - 0.05, a) * (0.3 + 0.7 * a / len);
                    double in = line * ends * (0.35 + 0.65 * h) * this.pattern;
                    this.addMix(h3, (float)(in * 0.55));
                    this.add(1.0F, 1.0F, 1.0F, (float)(in * 0.35));
                }
            }
        }

        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang / 0.5) * 1.2));
        this.addMix(0.0, (float)(Math.exp(-ang / 5.0) * 0.15 * this.breath));
    }

    private void moon3(double x, double y, double z, double az0, double el0, double rad, float cr, float cg, float cb, double phase) {
        double[] c = sdir(az0, el0);
        double ang = angDeg(x, y, z, c);
        if (!(ang > rad * 6.0)) {
            this.add(cr, cg, cb, (float)(Math.exp(-Math.max(0.0, ang - rad) / (rad * 0.6)) * 0.3 * this.breath));
            if (ang < rad) {
                double th = around(x, y, z, c);
                double nx = ang * Math.cos(th) / rad;
                double ny = ang * Math.sin(th) / rad;
                double nz = Math.sqrt(Math.max(0.0, 1.0 - nx * nx - ny * ny));
                double lit = smooth(-0.05, 0.3, nx * Math.sin(phase) + ny * 0.3 + nz * Math.cos(phase));
                double mare = smooth(0.45, 0.7, fbm(nx * 3.0 + az0, ny * 3.0, nz * 3.0, 3));
                double crater = smooth(0.62, 0.7, noise(nx * 9.0 + el0, ny * 9.0, nz * 9.0));
                double sh = (0.05 + 0.95 * lit) * (1.0 - 0.35 * mare) * (1.0 - 0.18 * crater) * (0.7 + 0.3 * nz);
                this.over((float)(cr * sh), (float)(cg * sh), (float)(cb * sh), (float)(1.0 - smooth(rad - 0.2, rad, ang)));
            }
        }
    }

    private void comet(double x, double y, double z) {
        double[] c = sdir(130.0, 34.0);
        double ang = angDeg(x, y, z, c);
        if (!(ang > 75.0)) {
            double th = around(x, y, z, c);
            double lx = ang * Math.cos(th);
            double ly = ang * Math.sin(th);
            double a = Math.toRadians(52.0);
            double u = lx * Math.cos(a) + ly * Math.sin(a);
            double v = -lx * Math.sin(a) + ly * Math.cos(a);
            if (u > 0.0) {
                double w = 0.8 + u * 0.075;
                double flick = 0.7 + 0.3 * noise(u * 0.35 - this.T * 0.6, v * 2.0, 3.0);
                double streak = 0.75 + 0.25 * Math.sin(v / w * 9.0 + noise(u * 0.2, 1.0, this.T * 0.2) * 6.0);
                this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-v * v / (w * w)) * Math.exp(-u / 26.0) * flick * streak * 1.35 * this.pattern));
            }

            double b = Math.toRadians(82.0);
            double u2 = lx * Math.cos(b) + ly * Math.sin(b);
            double v2 = -lx * Math.sin(b) + ly * Math.cos(b) + u2 * u2 * 0.012;
            if (u2 > 0.0) {
                double w2 = 1.4 + u2 * 0.26;
                double n = 0.55 + 0.45 * fbm(u2 * 0.15 - this.T * 0.05, v2 * 0.4, 7.0, 2);
                this.add(
                    this.ar2, this.ag2, this.ab2, (float)(Math.exp(-v2 * v2 / (w2 * w2)) * Math.exp(-u2 / 20.0) * n * 1.1 * this.pattern * this.breath)
                );
            }

            this.add(this.mixc(this.ar1, 1.0F, 0.4), this.mixc(this.ag1, 1.0F, 0.4), this.mixc(this.ab1, 1.0F, 0.4), (float)(Math.exp(-ang / 2.4) * 1.1));
            this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang * ang / 0.6) * 1.6));
        }
    }

    private void tunnel(double az, float el) {
        if (!(el < -10.0F)) {
            double zen = Math.toRadians(Math.max(1.2, Math.min(89.0, 90.0 - el)));
            double s = Math.sin(zen);
            double h = Math.cos(zen) / s;
            double t = this.T * 0.22 * (0.35 + this.lively);
            double rf = h * 1.6 + t;
            double ri = Math.floor(rf);
            double dr = rf - ri - 0.5;
            double seg = az / 360.0 * 16.0;
            double si = Math.floor(seg);
            double ds = seg - si - 0.5;
            double fog = Math.exp(-h / 9.0) * smooth(-10.0, 3.0, el);
            double w1 = Math.min(0.35, 0.012 / (s * s));
            double w2 = Math.min(0.4, 0.02 / s);
            double line = Math.exp(-dr * dr / (w1 * w1)) + Math.exp(-ds * ds / (w2 * w2)) * 0.6;
            double hp = hash3((int)ri, (int)si, 3);
            double panel = hp > 0.8 ? 0.22 + 0.18 * Math.sin(this.T * 1.3 + hp * 50.0) : 0.0;
            double k = 0.5 + 0.5 * Math.sin(ri * 0.9);
            this.addMix(k, (float)((line * 0.85 + panel) * fog * this.pattern * this.breath));
            this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-dr * dr / (w1 * w1 * 0.15)) * 0.35 * fog * this.pattern));
            double zz = Math.toRadians(90.0 - el);
            this.addMix(0.5, (float)(Math.exp(-zz * zz / 0.05) * 0.9));
            this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-zz * zz / 0.004) * 0.9));
        }
    }

    private void dream(double x, double y, double z) {
        double t = this.T * 0.018 * (0.4 + this.lively);
        double f1 = fbm(x * 1.7 + t, y * 1.7 - t * 1.6, z * 1.7 + 4.0, 2);
        double f2 = fbm(x * 2.3 - t * 1.2 + 9.0, y * 2.3 + t * 1.1, z * 2.3, 2);
        double in1 = smooth(0.56, 0.75, f1) * 0.45;
        this.over(
            this.mixc(this.ar2, 1.0F, in1),
            this.mixc(this.ag2, 1.0F, in1),
            this.mixc(this.ab2, 1.0F, in1),
            (float)(smooth(0.535, 0.56, f1) * 0.8 * this.pattern)
        );
        double e1 = (f1 - 0.548) / 0.012;
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-e1 * e1) * 0.18));
        double in2 = smooth(0.59, 0.78, f2) * 0.5;
        this.over(
            this.mixc(this.ar1, 1.0F, in2),
            this.mixc(this.ag1, 1.0F, in2),
            this.mixc(this.ab1, 1.0F, in2),
            (float)(smooth(0.565, 0.59, f2) * 0.85 * this.pattern)
        );
        double e2 = (f2 - 0.578) / 0.012;
        this.add(1.0F, 0.95F, 0.9F, (float)(Math.exp(-e2 * e2) * 0.2 * this.breath));
    }

    private static double segLine(double px, double py, double ax, double ay, double bx, double by) {
        double vx = bx - ax;
        double vy = by - ay;
        double k = Math.max(0.0, Math.min(1.0, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy + 1.0E-9)));
        double dx = px - ax - vx * k;
        double dy = py - ay - vy * k;
        return Math.exp(-(dx * dx + dy * dy) / 1.2E-4);
    }

    private void constellation(double az, float el) {
        if (!(el < -4.0F) && !(el > 80.0F)) {
            double sc = 18.0;
            double px = az / 360.0 * sc;
            double py = el / 20.0;
            double ipx = Math.floor(px);
            double ipy = Math.floor(py);
            double fx = px - ipx;
            double fy = py - ipy;
            double lines = 0.0;
            double nodes = 0.0;

            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    int cx = (int)gmod(ipx + i, sc);
                    int cy = (int)(ipy + j);
                    int nx = (int)gmod(ipx + i + 1.0, sc);
                    double ax = i + 0.2 + 0.6 * hash3(cx, cy, 61);
                    double ay = j + 0.2 + 0.6 * hash3(cx, cy, 67);
                    double hb = hash3(cx, cy, 71);
                    double tw = 0.7 + 0.3 * Math.sin(this.T * 0.9 * (0.5 + hb) + hb * 30.0);
                    double dx = fx - ax;
                    double dy = fy - ay;
                    double d2 = dx * dx + dy * dy;
                    nodes += (Math.exp(-d2 / 9.0E-4) * 1.4 + Math.exp(-Math.sqrt(d2) / 0.05) * 0.25) * tw * (0.5 + 0.5 * hb);
                    if (hb > 0.35) {
                        lines += segLine(fx, fy, ax, ay, i + 1.2 + 0.6 * hash3(nx, cy, 61), j + 0.2 + 0.6 * hash3(nx, cy, 67));
                    }

                    if (hash3(cx, cy, 73) > 0.55) {
                        lines += segLine(fx, fy, ax, ay, i + 0.2 + 0.6 * hash3(cx, cy + 1, 61), j + 1.2 + 0.6 * hash3(cx, cy + 1, 67));
                    }
                }
            }

            double fade = smooth(-4.0, 4.0, el) * smooth(80.0, 62.0, el) * this.pattern;
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.min(1.0, lines) * 0.4 * fade * this.breath));
            this.add(this.mixc(this.ar2, 1.0F, 0.4), this.mixc(this.ag2, 1.0F, 0.4), this.mixc(this.ab2, 1.0F, 0.4), (float)(nodes * fade));
        }
    }

    private void redGiant(double x, double y, double z) {
        double[] c = sdir(190.0, 4.0);
        double ang = angDeg(x, y, z, c);
        double th = around(x, y, z, c);
        double Rp = 32.0;
        double t = this.T * 0.02 * (0.5 + this.lively);
        double out = Math.max(0.0, ang - Rp);
        double st = noise(Math.cos(th) * 4.0, Math.sin(th) * 4.0 + this.T * 0.05, 2.0);
        double streams = 0.6 + 0.8 * st * st;
        this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / 3.0) * 0.9 * this.breath + Math.exp(-out / 14.0) * 0.35 * streams * this.pattern));
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-out / 1.2) * 0.5));
        if (ang < Rp) {
            double nx = ang * Math.cos(th) / Rp;
            double ny = ang * Math.sin(th) / Rp;
            double nz = Math.sqrt(Math.max(0.0, 1.0 - nx * nx - ny * ny));
            double gr = fbm(nx * 5.0 + t, ny * 5.0 - t * 0.7, nz * 5.0 + t * 0.5, 4);
            double cell = fbm(nx * 14.0 - t * 2.0, ny * 14.0, nz * 14.0 + t, 2);
            double heat = clamp(0.25 + 0.9 * gr + 0.3 * (cell - 0.5));
            double limb = 0.35 + 0.65 * Math.pow(nz, 0.6);
            double spot = 1.0 - 0.55 * smooth(0.27, 0.2, fbm(nx * 2.2 + 5.0, ny * 2.2 + t * 0.3, nz * 2.2, 2));
            double hot = smooth(0.8, 1.0, heat) * 0.2;
            double sh = limb * spot;
            this.over(
                (float)(this.mixc(this.ar1 * 0.5F, this.ar2 * 0.9F, heat) * sh + hot),
                (float)(this.mixc(this.ag1 * 0.5F, this.ag2 * 0.9F, heat) * sh + hot),
                (float)(this.mixc(this.ab1 * 0.5F, this.ab2 * 0.9F, heat) * sh + hot),
                (float)(1.0 - smooth(Rp - 0.4, Rp, ang))
            );
        }
    }

    private void pixel(double x, double y, double z) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        int face;
        double u;
        double v;
        if (ax >= ay && ax >= az) {
            face = x > 0.0 ? 0 : 1;
            u = z / ax;
            v = y / ax;
        } else if (ay >= az) {
            face = y > 0.0 ? 2 : 3;
            u = x / ay;
            v = z / ay;
        } else {
            face = z > 0.0 ? 4 : 5;
            u = x / az;
            v = y / az;
        }

        double N = 22.0;
        double qu = Math.max(0.0, Math.min(N - 1.0, Math.floor((u * 0.5 + 0.5) * N)));
        double qv = Math.max(0.0, Math.min(N - 1.0, Math.floor((v * 0.5 + 0.5) * N)));
        double cu = (qu + 0.5) / N * 2.0 - 1.0;
        double cv = (qv + 0.5) / N * 2.0 - 1.0;
        double dx;
        double dy;
        double dz;
        if (face < 2) {
            dx = face == 0 ? 1.0 : -1.0;
            dy = cv;
            dz = cu;
        } else if (face < 4) {
            dx = cu;
            dy = face == 2 ? 1.0 : -1.0;
            dz = cv;
        } else {
            dx = cu;
            dy = cv;
            dz = face == 4 ? 1.0 : -1.0;
        }

        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= l;
        dy /= l;
        dz /= l;
        double e = Math.toDegrees(Math.asin(dy));
        double a = Math.toDegrees(Math.atan2(-dx, dz));
        int iu = (int)qu;
        int iv = (int)qv;
        double dith = (iu & 1) == (iv & 1) ? 0.25 : 0.75;
        double k = Math.pow(clamp(e / 70.0), 0.6);
        double band = clamp(Math.floor(k * 7.0 + dith) / 7.0);
        double cr = this.hr + (this.tr - this.hr) * band;
        double cg = this.hg + (this.tg - this.hg) * band;
        double cb = this.hb + (this.tb - this.hb) * band;
        if (e < 0.0) {
            cr *= 0.55;
            cg *= 0.55;
            cb *= 0.55;
        }

        double da = (((a - 180.0) % 360.0 + 540.0) % 360.0 - 180.0) * Math.cos(Math.toRadians(e));
        double de = e - 13.0;
        double ch = Math.max(Math.abs(da), Math.abs(de));
        if (ch < 8.0) {
            double wk = ch < 4.0 ? 0.55 : 0.0;
            cr = this.ar1 + (1.0 - this.ar1) * wk;
            cg = this.ag1 + (1.0 - this.ag1) * wk;
            cb = this.ab1 + (1.0 - this.ab1) * wk;
        } else {
            if (ch < 13.0 && dith < 0.5) {
                cr += (this.ar1 - cr) * 0.45;
                cg += (this.ag1 - cg) * 0.45;
                cb += (this.ab1 - cb) * 0.45;
            }

            if (e > 9.0 && e < 36.0) {
                double t = this.T * 0.006 * (0.4 + this.lively);
                double n = fbm(dx * 2.6 + t, dy * 8.0, dz * 2.6 - t * 0.6, 2);
                double ck = n > 0.62 ? 0.95 : (n > 0.59 ? 0.5 : 0.0);
                ck *= Math.min(1.0, this.pattern);
                cr += (this.ar2 - cr) * ck;
                cg += (this.ag2 - cg) * ck;
                cb += (this.ab2 - cb) * ck;
            }

            if (k > 0.5 && hash3(iu, iv, face + 90) > 0.93) {
                double tw = (0.6 + 0.4 * Math.sin(this.T * 1.1 + iu * 3.1 + iv * 1.7)) * (k - 0.3);
                cr += tw;
                cg += tw;
                cb += tw;
            }
        }

        this.over((float)cr, (float)cg, (float)cb, 1.0F);
    }

    private void opal(double x, double y, double z) {
        double t = this.T * 0.012 * (0.4 + this.lively);
        double wx = fbm(x * 1.4 + t, y * 1.4, z * 1.4 - t, 2) - 0.5;
        double f = fbm(x * 2.4 + wx * 2.2 - t, y * 2.4 + wx * 1.6, z * 2.4 + t * 0.7, 3);
        int col = hsv(f * 2.6 + this.T * 0.004, 0.6, 1.0);
        float film = (float)(0.55 + 0.45 * Math.sin(f * 46.0));
        this.over(r(col) * film, g(col) * film, b(col) * film, (float)((0.35 + 0.4 * smooth(0.3, 0.7, f)) * this.pattern * this.breath));
        double sheen = Math.pow(fbm(x * 5.0 - t * 2.0, y * 5.0 + 7.0, z * 5.0, 2), 6.0);
        this.add(1.0F, 1.0F, 1.0F, (float)(sheen * 2.2));
    }

    private void sundog(double az, float el, double x, double y, double z) {
        double[] c = sdir(200.0, 16.0);
        double ang = angDeg(x, y, z, c);
        double de = el - 16.0;
        double da = Math.abs((((az - 200.0) % 360.0 + 540.0) % 360.0 - 180.0) * Math.cos(Math.toRadians(el)));
        double h = ang - 22.0;
        double ring = h < 0.0 ? Math.exp(h / 0.35) : Math.exp(-h / 2.4);
        double mi = smooth(-0.6, 1.2, h);
        this.over(this.mixc(this.ar2, 0.9F, mi), this.mixc(this.ag2, 0.97F, mi), this.mixc(this.ab2, 1.0F, mi), (float)(ring * 0.42 * this.pattern));
        double dog = Math.exp(-(da - 23.0) * (da - 23.0) / 3.0) * Math.exp(-de * de / 5.0);
        double tail = da > 23.0 ? Math.exp(-(da - 23.0) / 9.0) * Math.exp(-de * de / 2.5) * 0.45 : 0.0;
        this.over(1.0F, this.mixc(1.0F, this.ag2, 0.5), this.mixc(1.0F, this.ab2, 0.5), (float)((dog * 0.9 + tail) * this.pattern * this.breath));
        this.over(1.0F, 1.0F, 1.0F, (float)(Math.exp(-de * de / 0.5) * 0.1 * smooth(-2.0, 2.0, el)));
        this.over(1.0F, 0.97F, 0.9F, (float)(Math.exp(-da * da / 2.0) * Math.exp(-Math.abs(de) / 11.0) * 0.4));
        this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang / 9.0) * 0.15));
    }

    /** Büyük gök cisimleri: arkalarındaki yıldızlar çizilmesin diye (yön + açının kosinüsü). */
    public static double[] occluder(SkyPreset p) {
        double[] c;
        double rad;
        switch (p) {
            case EARTHRISE:
                c = sdir(150.0, 15.0);
                rad = 24.0;
                break;
            case RED_GIANT:
                c = sdir(190.0, 4.0);
                rad = 32.0;
                break;
            case SATURN:
                c = sdir(70.0, 30.0);
                rad = 13.0;
                break;
            case MOONS:
                c = sdir(215.0, 26.0);
                rad = 9.0;
                break;
            default:
                return null;
        }

        return new double[]{c[0], c[1], c[2], Math.cos(Math.toRadians(rad))};
    }

    private void paint(double x, double y, double z, float el) {
        double t = this.T * 0.02 * (0.5 + this.lively);
        int[] cols = new int[]{16752329, 10475775, 16765850, 12186312, 13215487};

        for (int k = 0; k < 3; k++) {
            double n = fbm(x * 1.3 + k * 7 + t, y * 1.3 - t * 0.6, z * 1.3 + k * 3, 3);
            double blob = smooth(0.44, 0.62, n);
            if (!(blob < 0.01)) {
                double rim = Math.exp(-Math.pow((n - 0.5) / 0.05, 2.0));
                int c = cols[(k * 2 + (int)Math.floor(n * 5.0)) % cols.length];
                this.over(r(c), g(c), b(c), (float)(blob * 0.65 * this.pattern));
                this.R *= 1.0F - 0.12F * (float)rim;
                this.G *= 1.0F - 0.12F * (float)rim;
                this.B *= 1.0F - 0.12F * (float)rim;
            }
        }
    }

    private static int hsv(double h, double s, double v) {
        double hh = (h % 1.0 + 1.0) % 1.0 * 6.0;
        double f = hh - Math.floor(hh);
        double p = v * (1.0 - s);
        double q = v * (1.0 - s * f);
        double u = v * (1.0 - s * (1.0 - f));
        double rr;
        double gg;
        double bb;
        switch ((int)Math.floor(hh)) {
            case 0:
                rr = v;
                gg = u;
                bb = p;
                break;
            case 1:
                rr = q;
                gg = v;
                bb = p;
                break;
            case 2:
                rr = p;
                gg = v;
                bb = u;
                break;
            case 3:
                rr = p;
                gg = q;
                bb = v;
                break;
            case 4:
                rr = u;
                gg = p;
                bb = v;
                break;
            default:
                rr = v;
                gg = p;
                bb = q;
        }

        return (int)Math.round(rr * 255.0) << 16 | (int)Math.round(gg * 255.0) << 8 | (int)Math.round(bb * 255.0);
    }

    private void aurora(double az, float el, float strength) {
        if (!(this.auroraOn <= 0.0F) && !(el < -2.0F)) {
            double azr = Math.toRadians(az);
            double t = this.T * (0.6 + this.lively * 0.8);

            for (int k = 0; k < 2; k++) {
                double base = 22 + k * 9
                    + 10.0 * Math.sin(azr * 2.0 + t * 0.3 + k * 2.1)
                    + 5.0 * Math.sin(azr * 5.0 - t * 0.55 + k)
                    + 2.5 * Math.sin(azr * 11.0 + t * 1.1);
                double h = el - base;
                double vert = h < 0.0 ? Math.exp(-h * h / 5.0) : Math.exp(-h / (13.0 + 5 * k));
                if (!(vert < 0.01)) {
                    double rays = noise(az * 0.2 + k * 41 + t * 0.35, t * 0.9, k * 7.3);
                    rays = 0.35 + 1.1 * rays * rays;
                    double band = smooth(0.28, 0.72, noise(az * 0.018 + k * 3, t * 0.06, 1.7 + k));
                    double pulse = 0.65 + 0.9 * Math.pow(0.5 + 0.5 * Math.sin(azr * 3.0 - t * 1.4 + k * 2), 3.0);
                    float in = (float)(vert * rays * pulse * (0.25 + 0.75 * band) * (k == 0 ? 1.0 : 0.6) * strength * this.pattern * this.breath);
                    float m = clamp((float)(h / 20.0));
                    this.add(this.ar1 + (this.ar2 - this.ar1) * m, this.ag1 + (this.ag2 - this.ag1) * m, this.ab1 + (this.ab2 - this.ab1) * m, in * 0.9F);
                }
            }
        }
    }

    private void milkyWay(double x, double y, double z, float strength) {
        double nx = 0.36;
        double ny = 0.58;
        double nz = 0.73;
        double d = x * nx + y * ny + z * nz;
        double band = Math.exp(-d * d / 0.03);
        if (!(band < 0.01)) {
            double n = fbm(x * 4.0 + this.T * 0.03, y * 4.0 - this.T * 0.02, z * 4.0 + this.T * 0.015, 3);
            double dust = Math.exp(-d * d / 0.0035) * smooth(0.42, 0.7, fbm(x * 9.0, y * 9.0 + 3.0, z * 9.0, 2));
            float in = (float)(band * (0.35 + 0.9 * n) * (1.0 - 0.75 * dust) * strength * this.pattern);
            float m = (float)n;
            this.add(0.62F + 0.38F * m, 0.7F + 0.2F * m, 1.0F - 0.18F * m, in * 0.55F);
        }
    }

    private void nebula(double x, double y, double z, float strength, double scale) {
        double t = this.T * (0.035 + this.lively * 0.05);
        double wx = noise(x * 1.3 + t * 0.7, y * 1.3, z * 1.3 - t * 0.5) - 0.5;
        double wy = noise(x * 1.3 + 7.0, y * 1.3 + t * 0.6, z * 1.3 + 3.0) - 0.5;
        double n = fbm(x * scale + t + wx * 1.4, y * scale - t * 0.6 + wy * 1.4, z * scale + t * 0.4 - wx, 3);
        double cloud = smooth(0.42, 0.85, n);
        if (!(cloud < 0.01)) {
            double m = fbm(x * scale * 1.7 - t, y * scale * 1.7, z * scale * 1.7 + 5.0, 2);
            float in = (float)(cloud * strength * this.pattern * this.breath);
            float mm = (float)smooth(0.3, 0.75, m);
            this.add(this.ar1 + (this.ar2 - this.ar1) * mm, this.ag1 + (this.ag2 - this.ag1) * mm, this.ab1 + (this.ab2 - this.ab1) * mm, in * 0.6F);
        }
    }

    private void pillars(double az, float el) {
        if (!(el < -2.0F)) {
            double t = this.T * (0.5 + this.lively);
            float sum = 0.0F;

            for (double[] q : PILLAR) {
                double da = Math.abs(((az - q[0] - 6.0 * Math.sin(t * 0.2 * q[3] + q[2])) % 360.0 + 540.0) % 360.0 - 180.0);
                if (!(da > q[1] * 4.0)) {
                    double w = Math.exp(-da * da / (q[1] * q[1]));
                    double height = 18.0 + 22.0 * (0.5 + 0.5 * Math.sin(t * 0.5 * q[3] + q[2]));
                    double vert = Math.exp(-Math.max(0.0F, el) / height) * smooth(-2.0, 1.0, el);
                    sum += (float)(w * vert * (0.75 + 0.25 * Math.sin(t * 2.2 * q[3] + q[2] * 3.0)));
                }
            }

            if (!(sum <= 0.003F)) {
                float m = clamp(el / 35.0F);
                this.add(
                    this.ar1 + (this.ar2 - this.ar1) * m,
                    this.ag1 + (this.ag2 - this.ag1) * m,
                    this.ab1 + (this.ab2 - this.ab1) * m,
                    sum * 0.85F * this.pattern * this.breath
                );
            }
        }
    }

    private void caustics(double x, double y, double z, float el) {
        double t = this.T * (0.45 + this.lively * 0.5);
        double s = 3.2;
        double n1 = noise(x * s + t, y * s + t * 0.7, z * s - t * 0.4);
        double n2 = noise(x * s * 1.6 - t * 0.8, y * s * 1.6 + 4.0, z * s * 1.6 + t * 0.5);
        double w1 = 1.0 - Math.abs(2.0 * n1 - 1.0);
        double w2 = 1.0 - Math.abs(2.0 * n2 - 1.0);
        double c = Math.pow(w1, 7.0) + 0.7 * Math.pow(w2, 9.0);
        float high = smooth01((el - 5.0F) / 50.0F);
        this.add(this.ar1, this.ag1, this.ab1, (float)(c * 0.5 * high * this.pattern * this.breath));
        double az = Math.atan2(-x, z) + t * 0.05;
        double sh = noise(Math.cos(az) * 3.0, 2.5 + Math.sin(az) * 3.0, 7.0);
        this.add(this.ar2, this.ag2, this.ab2, (float)(Math.pow(sh, 4.0) * 0.35 * high * this.pattern));
    }

    private void clouds(double x, double y, double z, float thr, float opacity, int light, int dark, double speed) {
        if (!(y < 0.01)) {
            double s = 1.0 / (y + 0.12);
            double px = x * s;
            double pz = z * s;
            double t = this.T * speed * (1.2 + 1.5 * this.lively);
            double n = fbm(px * 0.85 + t, pz * 0.85 + t * 0.35, t * 0.6, 4);
            double cov = smooth(thr, thr + 0.22, n) * smooth(0.0, 0.14, y);
            if (!(cov < 0.01)) {
                double lit = smooth(0.35, 0.95, n + 0.15 * y);
                if (this.body != null && this.body.kind() == 0) {
                    lit = Math.min(1.0, lit + 0.35 * Math.max(0.0, x * this.sunX + y * this.sunY + z * this.sunZ));
                }

                float lr = r(light);
                float lg = g(light);
                float lb = b(light);
                float dr = r(dark);
                float dg = g(dark);
                float db = b(dark);
                float l = (float)lit;
                this.over(dr + (lr - dr) * l, dg + (lg - dg) * l, db + (lb - db) * l, (float)cov * opacity);
            }
        }
    }

    private void bodyGlow(double x, double y, double z, double az, float el) {
        double dot = x * this.sunX + y * this.sunY + z * this.sunZ;
        double ang = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
        LiveSky.Body bd = this.body;
        float cr = r(bd.color());
        float cg = g(bd.color());
        float cb = b(bd.color());
        double rad = bd.radius();
        if (bd.kind() == 0) {
            this.add(cr, cg, cb, (float)(Math.exp(-ang / 14.0) * 0.55 + Math.exp(-ang / 4.0) * 0.45));
            if (this.P == SkyPreset.GOLDEN_HOUR || this.P == SkyPreset.SAKURA) {
                double around = Math.atan2(el - bd.el(), ((az - bd.az()) % 360.0 + 540.0) % 360.0 - 180.0);
                double ray = Math.pow(
                    0.5 + 0.5 * Math.sin(around * 11.0 + this.T * 0.3 + noise(Math.cos(around) * 2.0, this.T * 0.25 + Math.sin(around) * 2.0, 3.0) * 3.0), 5.0
                );
                this.add(cr, cg, cb, (float)(ray * Math.exp(-ang / 26.0) * 0.28 * smooth(rad, rad * 2.5, ang) * this.pattern));
            }
        } else if (bd.kind() == 1) {
            this.add(cr, cg, cb, (float)(Math.exp(-ang / 5.0) * 0.32 + Math.exp(-ang / 22.0) * 0.14));
        } else if (bd.kind() == 3) {
            double out = Math.max(0.0, ang - rad);
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / 10.0) * 0.45 + Math.exp(-out / 3.0) * 0.35));
        } else {
            if (ang < rad) {
                this.over(0.008F, 0.004F, 0.02F, 1.0F);
                return;
            }

            double around = Math.atan2(el - bd.el(), ((az - bd.az()) % 360.0 + 540.0) % 360.0 - 180.0);
            double fl = 0.6 + 0.5 * noise(Math.cos(around) * 3.0, this.T * 0.9 + Math.sin(around) * 3.0, 5.0);
            double a5 = around + this.T * 0.02;
            double streams = 0.5 + 1.0 * Math.pow(noise(Math.cos(a5) * 5.0 + 9.0, this.T * 0.35 + Math.sin(a5) * 5.0, 2.0), 2.0) * 2.0;
            double out = ang - rad;
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / 1.6) * 1.2 * fl));
            this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-out / 7.0) * 0.45 * streams * this.pattern));
        }
    }

    public int[] view(SkyPreset p, int a1, int a2, double t, int w, int h, float yaw, float pitch, float fovDeg) {
        this.prepare(p, a1, a2, t, null);
        int[] out = new int[w * h];
        double f = h / 2.0 / Math.tan(Math.toRadians(fovDeg / 2.0F));
        double ya = Math.toRadians(yaw);
        double pi = Math.toRadians(pitch);
        double fx0 = -Math.sin(ya) * Math.cos(pi);
        double fy0 = -Math.sin(pi);
        double fz0 = Math.cos(ya) * Math.cos(pi);
        double rx = -Math.cos(ya);
        double ry = 0.0;
        double rz = -Math.sin(ya);
        double ux = ry * fz0 - rz * fy0;
        double uy = rz * fx0 - rx * fz0;
        double uz = rx * fy0 - ry * fx0;
        Random rr = new Random(p.name().hashCode());
        double ph0 = rr.nextDouble() * 10.0;

        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                double sx = xx + 0.5 - w / 2.0;
                double sy = -(yy + 0.5 - h / 2.0);
                double dx = fx0 * f + rx * sx + ux * sy;
                double dy = fy0 * f + ry * sx + uy * sy;
                double dz = fz0 * f + rz * sx + uz * sy;
                double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= l;
                dy /= l;
                dz /= l;
                float el = (float)Math.toDegrees(Math.asin(dy));
                int c = this.color(dx, dy, dz, el);
                float cr = r(c);
                float cg = g(c);
                float cb = b(c);
                if (p.stars > 0.0F && el > 3.0F) {
                    double hs = hash3((int)Math.floor(dx * 260.0), (int)Math.floor(dy * 260.0), (int)Math.floor(dz * 260.0));
                    if (hs > 1.0 - 0.0045 * p.stars) {
                        float st = (float)((hs - (1.0 - 0.0045 * p.stars)) / (0.0045 * p.stars)) * 0.9F;
                        cr = Math.min(1.0F, cr + st);
                        cg = Math.min(1.0F, cg + st);
                        cb = Math.min(1.0F, cb + st);
                    }
                }

                LiveSky.Body bd = this.body;
                if (bd != null) {
                    double ang = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dx * this.sunX + dy * this.sunY + dz * this.sunZ))));
                    double edge = clamp((float)((bd.radius() - ang) / 0.5 + 0.5));
                    if (bd.kind() == 3) {
                        double v = (el - bd.el()) / bd.radius();
                        if (edge > 0.0 && !synthGap(v, this.T / 2.2)) {
                            int sc = synthColor(v);
                            cr = (float)(cr + (r(sc) - cr) * edge);
                            cg = (float)(cg + (g(sc) - cg) * edge);
                            cb = (float)(cb + (b(sc) - cb) * edge);
                        }
                    } else if (bd.kind() == 2) {
                        double ring = Math.exp(-Math.pow((ang - bd.radius()) / 0.35, 2.0));
                        cr = (float)Math.min(1.0, cr * (1.0 - edge) + ring);
                        cg = (float)Math.min(1.0, cg * (1.0 - edge) + ring * 0.92);
                        cb = (float)Math.min(1.0, cb * (1.0 - edge) + ring * 0.8);
                    } else if (edge > 0.0) {
                        float br = bd.kind() == 0 ? 1.0F : 0.92F;
                        cr = (float)(cr + (Math.min(1.0F, r(bd.color()) * 0.3F + 0.7F * br) - cr) * edge);
                        cg = (float)(cg + (Math.min(1.0F, g(bd.color()) * 0.6F + 0.4F * br) - cg) * edge);
                        cb = (float)(cb + (Math.min(1.0F, b(bd.color()) * 0.6F + 0.4F * br) - cb) * edge);
                    }
                }

                double az = Math.atan2(-dx, dz);
                double hill = 1.5 + 2.2 * Math.sin(az * 3.0 + ph0) + 1.2 * Math.sin(az * 7.0 + ph0 * 2.0);
                double tree = Math.max(0.0, Math.sin(az * 95.0 + ph0)) * Math.max(0.0, Math.sin(az * 37.0 + ph0 * 3.0)) * 4.5;
                if (el < hill + tree) {
                    cr = 0.024F;
                    cg = 0.016F;
                    cb = 0.04F;
                }

                float dk = Math.max(0.0F, (yy - h * 0.6F) / (h * 0.4F));
                dk = dk * dk * 0.55F;
                cr *= 1.0F - dk;
                cg *= 1.0F - dk;
                cb *= 1.0F - dk;
                out[yy * w + xx] = 0xFF000000 | Math.round(clamp(cr) * 255.0F) << 16 | Math.round(clamp(cg) * 255.0F) << 8 | Math.round(clamp(cb) * 255.0F);
            }
        }

        return out;
    }

    private static double hash3(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 16777215) / 1.6777215E7;
    }

    static double noise(double x, double y, double z) {
        int ix = (int)Math.floor(x);
        int iy = (int)Math.floor(y);
        int iz = (int)Math.floor(z);
        double fx = x - ix;
        double fy = y - iy;
        double fz = z - iz;
        double ux = fx * fx * (3.0 - 2.0 * fx);
        double uy = fy * fy * (3.0 - 2.0 * fy);
        double uz = fz * fz * (3.0 - 2.0 * fz);
        double a = hash3(ix, iy, iz);
        double b = hash3(ix + 1, iy, iz);
        double c = hash3(ix, iy + 1, iz);
        double d = hash3(ix + 1, iy + 1, iz);
        double e = hash3(ix, iy, iz + 1);
        double f = hash3(ix + 1, iy, iz + 1);
        double g = hash3(ix, iy + 1, iz + 1);
        double h = hash3(ix + 1, iy + 1, iz + 1);
        double x00 = a + (b - a) * ux;
        double x10 = c + (d - c) * ux;
        double x01 = e + (f - e) * ux;
        double x11 = g + (h - g) * ux;
        double y0 = x00 + (x10 - x00) * uy;
        double y1 = x01 + (x11 - x01) * uy;
        return y0 + (y1 - y0) * uz;
    }

    static double fbm(double x, double y, double z, int oct) {
        double sum = 0.0;
        double amp = 0.5;
        double norm = 0.0;

        for (int i = 0; i < oct; i++) {
            sum += noise(x, y, z) * amp;
            norm += amp;
            x = x * 2.03 + 17.1;
            y = y * 2.03 - 9.7;
            z = z * 2.03 + 3.3;
            amp *= 0.5;
        }

        return sum / norm;
    }

    private static double smooth(double a, double b, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static float smooth01(float x) {
        float t = clamp(x);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float clamp(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    static {
        Random r = new Random(77L);

        for (int i = 0; i < PILLAR.length; i++) {
            PILLAR[i] = new double[]{r.nextDouble() * 360.0, 1.2 + r.nextDouble() * 2.2, r.nextDouble() * 6.28, 0.6 + r.nextDouble() * 0.8};
        }
    }

    public record Body(double az, double el, double radius, int color, int kind) {
        public static final int SUN = 0;
        public static final int MOON = 1;
        public static final int ECLIPSE = 2;
        public static final int SYNTH = 3;
    }
}
