package dev.lyricsflow.app.sky;

import dev.lyricsflow.app.Core;
import dev.lyricsflow.app.config.Config;
import dev.lyricsflow.app.hud.Gfx;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public enum SkyPreset {
    SYNTHWAVE(721956, 5905006, 0.9F, 0.8F, false, 16732120, 4973567, SkyPreset.Weather.NONE, 0, true, 16759024),
    AURORA(133652, 731699, 0.85F, 1.0F, true, 4652976, 10124543, SkyPreset.Weather.NONE, 0, true, 10289108),
    NEBULA(459546, 1968698, 0.85F, 1.0F, false, 16736184, 7240959, SkyPreset.Weather.NONE, 0, true, 15780095),
    BLACK_HOLE(65541, 722456, 0.9F, 1.4F, false, 16757850, 16734766, SkyPreset.Weather.NONE, 0, false, 16766632),
    COSMOS(197132, 1182252, 0.9F, 1.7F, false, 11824127, 6015231, SkyPreset.Weather.NONE, 0, true, 14207231),
    NEON_CITY(329750, 2756170, 0.85F, 0.3F, false, 16727464, 3073791, SkyPreset.Weather.RAIN, 0, false, 16751320),
    GOLDEN_HOUR(2761552, 16751196, 0.7F, 0.15F, false, 16761466, 16743052, SkyPreset.Weather.FIREFLIES, 0, false, 16769208),
    COTTON_CANDY(5214453, 16763108, 0.85F, 0.0F, false, 16777215, 16766700, SkyPreset.Weather.NONE, 0, false, 16777215),
    SAKURA(3807820, 16757721, 0.6F, 0.3F, false, 16762598, 13144319, SkyPreset.Weather.PETALS, 0, false, 16762598),
    FROST(662064, 6264008, 0.75F, 0.8F, true, 12120319, 15137023, SkyPreset.Weather.SNOW, 15398655, false, 14677247),
    MIDNIGHT(131850, 1055290, 0.85F, 1.8F, false, 0, 0, SkyPreset.Weather.NONE, 15920861, true, 13161215),
    DEEP_SEA(136734, 739930, 0.8F, 0.3F, false, 6025958, 12124150, SkyPreset.Weather.NONE, 0, false, 11075572),
    BLOOD_MOON(1377030, 4852242, 0.85F, 0.6F, false, 16734794, 3803664, SkyPreset.Weather.EMBERS, 16726843, false, 16747146),
    STORM(921880, 3028034, 0.8F, 0.0F, false, 0, 0, SkyPreset.Weather.THUNDER, 0, false, 13161712),
    CUSTOM(656920, 2758216, 0.85F, 1.2F, true, 10719743, 16777215, SkyPreset.Weather.BLIZZARD, 0, true, 13219327),
    INFERNO(1704962, 8002566, 0.85F, 0.2F, false, 16747038, 16769658, SkyPreset.Weather.EMBERS, 0, false, 16757867),
    MATRIX(2052, 138252, 0.9F, 0.0F, false, 4652922, 14221280, SkyPreset.Weather.NONE, 0, false, 8191898),
    PRISM(459796, 1708086, 0.9F, 1.2F, false, 11824127, 4973567, SkyPreset.Weather.NONE, 0, true, 15126783),
    PULSAR(131852, 660528, 0.9F, 1.6F, false, 4973567, 11824127, SkyPreset.Weather.NONE, 0, true, 12580095),
    AQUARELL(15124712, 16770258, 0.8F, 0.0F, false, 16752329, 10475775, SkyPreset.Weather.PETALS, 0, false, 16777215),
    POLAR(1551, 670280, 0.9F, 0.0F, false, 3076288, 4951295, SkyPreset.Weather.NONE, 0, true, 10289128),
    GALAXY(131088, 1378360, 0.9F, 0.0F, false, 11824127, 6015231, SkyPreset.Weather.NONE, 0, true, 14207231),
    OCEAN(340843, 2932966, 0.9F, 0.0F, false, 6025958, 12124150, SkyPreset.Weather.NONE, 0, false, 12124159),
    ICE(662096, 6261990, 0.9F, 0.0F, false, 12120319, 15137023, SkyPreset.Weather.SNOW, 0, false, 14677247),
    PURPLE(656160, 4199518, 0.9F, 0.0F, false, 11824127, 14725375, SkyPreset.Weather.NONE, 0, true, 14729471),
    SUNSET(3021401, 16741158, 0.9F, 0.0F, false, 16757867, 16739950, SkyPreset.Weather.FIREFLIES, 0, false, 16765088),
    CHERRY(2034227, 9188224, 0.9F, 0.0F, false, 16762598, 13144319, SkyPreset.Weather.PETALS, 0, false, 16762598),
    CRIMSON(655362, 4195077, 0.9F, 0.0F, false, 16726826, 16747114, SkyPreset.Weather.EMBERS, 0, false, 16747146),
    THUNDER(198676, 1320010, 0.9F, 0.0F, false, 9416959, 13161727, SkyPreset.Weather.RAIN, 0, false, 13161712),
    RIFT(197388, 1706798, 0.9F, 1.2F, false, 11816191, 5042431, SkyPreset.Weather.NONE, 0, true, 15255807),
    SUPERNOVA(263698, 1055290, 0.9F, 1.4F, false, 16742988, 5032191, SkyPreset.Weather.NONE, 0, true, 16767168),
    WARP(132370, 662592, 0.9F, 0.6F, false, 9419007, 16777215, SkyPreset.Weather.NONE, 0, false, 13623551),
    SILK(135182, 735802, 0.9F, 0.9F, false, 3997616, 8019199, SkyPreset.Weather.FIREFLIES, 0, false, 13172712),
    ECLIPSE(330270, 8010268, 0.85F, 1.0F, false, 16769704, 16747069, SkyPreset.Weather.NONE, 0, true, 16771272),
    VORTEX(328719, 1707578, 0.9F, 1.3F, false, 10771711, 5036287, SkyPreset.Weather.NONE, 0, true, 14731519),
    PLASMA(132110, 924218, 0.9F, 1.0F, false, 6080767, 12606719, SkyPreset.Weather.NONE, 0, false, 13167871),
    KALEIDO(525332, 2363456, 0.9F, 0.6F, false, 16735416, 6094816, SkyPreset.Weather.NONE, 0, false, 16765168),
    HOLOGRID(68112, 340026, 0.9F, 0.4F, false, 2945279, 16727208, SkyPreset.Weather.NONE, 0, false, 12122367),
    TWIN_SUNS(1706538, 12737082, 0.85F, 0.3F, false, 16758896, 16739994, SkyPreset.Weather.NONE, 0, false, 16769224),
    CRYSTAL(395802, 1847376, 0.9F, 1.0F, false, 8186111, 13147391, SkyPreset.Weather.NONE, 0, false, 14218495),
    FIREWORKS(197644, 1448500, 0.9F, 1.0F, false, 16743004, 6076671, SkyPreset.Weather.NONE, 0, false, 16771272),
    SATURN(263694, 1712696, 0.9F, 1.4F, false, 15911306, 9071800, SkyPreset.Weather.NONE, 0, true, 16771264),
    BIOLUME(67602, 405568, 0.85F, 0.6F, false, 3997648, 6065407, SkyPreset.Weather.NONE, 0, false, 12648432),
    METEOR(131850, 1120816, 0.9F, 1.8F, false, 16763024, 9222399, SkyPreset.Weather.NONE, 0, true, 15788287),
    EARTHRISE(0x02030A, 0x0A1630, 0.9F, 1.5F, false, 0x4AA3FF, 0x5FD68A, SkyPreset.Weather.NONE, 0, true, 0xBFE0FF),
    RAINBOW(0x2E6FD9, 0xBFE3FF, 0.85F, 0.0F, false, 0xFFFFFF, 0xC9D6E8, SkyPreset.Weather.NONE, 0, false, 0xFFFFFF),
    STAR_TRAILS(0x02040C, 0x101C38, 0.9F, 0.3F, false, 0xBFD8FF, 0xFFD9A8, SkyPreset.Weather.NONE, 0, false, 0xDCE8FF),
    MOONS(0x0A0718, 0x3A1F4D, 0.9F, 1.2F, false, 0xFFC9A0, 0x9FD4FF, SkyPreset.Weather.FIREFLIES, 0, true, 0xFFE2CC),
    COMET(0x030512, 0x0E1A3A, 0.9F, 1.6F, false, 0x9FE8FF, 0xFFE2B0, SkyPreset.Weather.NONE, 0, false, 0xD6F4FF),
    TUNNEL(0x05020F, 0x1A0838, 0.9F, 0.0F, false, 0xFF3CC7, 0x39D8FF, SkyPreset.Weather.NONE, 0, false, 0xFFB8F0),
    DREAM(0x2A1458, 0xFF9EC4, 0.85F, 0.2F, false, 0xFFB86B, 0x7C6BFF, SkyPreset.Weather.NONE, 0, false, 0xFFE6F2),
    CONSTELLATION(0x020510, 0x0B1B3D, 0.9F, 0.9F, false, 0x8FD0FF, 0xFFE9A8, SkyPreset.Weather.NONE, 0, true, 0xCFE6FF),
    RED_GIANT(0x0A0204, 0x3D0A06, 0.9F, 0.5F, false, 0xFF5A1F, 0xFFC24A, SkyPreset.Weather.EMBERS, 0, false, 0xFFD0A0),
    PIXEL(0x1B2A6B, 0xFF8F6B, 0.9F, 0.0F, false, 0xFFE08A, 0xFFFFFF, SkyPreset.Weather.NONE, 0, false, 0xFFF0C0),
    OPAL(0x0A0A14, 0x1A1830, 0.9F, 0.4F, false, 0x7CFFD8, 0xFF8AD8, SkyPreset.Weather.NONE, 0, false, 0xE8E0FF),
    SUNDOG(0x2B5FB0, 0xDDEEFF, 0.85F, 0.0F, false, 0xFFFFFF, 0xFFD9A0, SkyPreset.Weather.SNOW, 0, false, 0xFFFFFF);

    public static final int PAINTED = 20;
    public int top;
    public int horizon;
    public float strength;
    public float stars;
    public boolean aurora;
    public int aurora1;
    public int aurora2;
    public SkyPreset.Weather weather;
    public int moon;
    public boolean shootingStars;
    public int lyricColor;

    public boolean painted() {
        return this.ordinal() >= 20 && this.ordinal() <= THUNDER.ordinal();
    }

    SkyPreset(
        int top,
        int horizon,
        float strength,
        float stars,
        boolean aurora,
        int aurora1,
        int aurora2,
        SkyPreset.Weather weather,
        int moon,
        boolean shootingStars,
        int lyricColor
    ) {
        this.top = top;
        this.horizon = horizon;
        this.strength = strength;
        this.stars = stars;
        this.aurora = aurora;
        this.aurora1 = aurora1;
        this.aurora2 = aurora2;
        this.weather = weather;
        this.moon = moon;
        this.shootingStars = shootingStars;
        this.lyricColor = lyricColor;
    }

    public boolean clouds() {
        return this == COTTON_CANDY;
    }

    public String key() {
        return "lyricsflow.sky." + this.name().toLowerCase(Locale.ROOT);
    }

    public String[] features() {
        List<String> f = new ArrayList<>();
        switch (this) {
            case SYNTHWAVE:
                f.add("lyricsflow.feat.synth");
            case AURORA:
            case SAKURA:
            case FROST:
            case MIDNIGHT:
            case BLOOD_MOON:
            case STORM:
            case CUSTOM:
            case POLAR:
            case GALAXY:
            case OCEAN:
            case ICE:
            case PURPLE:
            case SUNSET:
            case CHERRY:
            case CRIMSON:
            case THUNDER:
            default:
                break;
            case NEBULA:
                f.add("lyricsflow.feat.nebula");
                break;
            case BLACK_HOLE:
                f.add("lyricsflow.feat.blackhole");
                break;
            case COSMOS:
                f.add("lyricsflow.feat.galaxy");
                break;
            case NEON_CITY:
                f.add("lyricsflow.feat.beams");
                break;
            case GOLDEN_HOUR:
            case COTTON_CANDY:
                f.add("lyricsflow.feat.clouds");
                break;
            case DEEP_SEA:
                f.add("lyricsflow.feat.lagoon");
                break;
            case INFERNO:
                f.add("lyricsflow.feat.lava");
                break;
            case MATRIX:
                f.add("lyricsflow.feat.code");
                break;
            case PRISM:
            case PULSAR:
                f.add("lyricsflow.feat.beams");
                break;
            case AQUARELL:
                f.add("lyricsflow.feat.paint");
                break;
            case RIFT:
                f.add("lyricsflow.feat.rift");
                break;
            case SUPERNOVA:
                f.add("lyricsflow.feat.supernova");
                break;
            case WARP:
                f.add("lyricsflow.feat.warp");
                break;
            case SILK:
                f.add("lyricsflow.feat.silk");
                break;
            case ECLIPSE:
                f.add("lyricsflow.feat.eclipse");
                break;
            case VORTEX:
                f.add("lyricsflow.feat.vortex");
                break;
            case PLASMA:
                f.add("lyricsflow.feat.plasma");
                break;
            case KALEIDO:
                f.add("lyricsflow.feat.kaleido");
                break;
            case HOLOGRID:
                f.add("lyricsflow.feat.holo");
                break;
            case TWIN_SUNS:
                f.add("lyricsflow.feat.twinsuns");
                break;
            case CRYSTAL:
                f.add("lyricsflow.feat.crystal");
                break;
            case FIREWORKS:
                f.add("lyricsflow.feat.fireworks");
                break;
            case SATURN:
                f.add("lyricsflow.feat.planet");
                break;
            case BIOLUME:
                f.add("lyricsflow.feat.biolume");
                break;
            case METEOR:
                f.add("lyricsflow.feat.meteors");
                break;
            case EARTHRISE:
                f.add("lyricsflow.feat.earth");
                break;
            case RAINBOW:
                f.add("lyricsflow.feat.rainbow");
                break;
            case STAR_TRAILS:
                f.add("lyricsflow.feat.trails");
                break;
            case MOONS:
                f.add("lyricsflow.feat.moons");
                break;
            case COMET:
                f.add("lyricsflow.feat.comet");
                break;
            case TUNNEL:
                f.add("lyricsflow.feat.tunnel");
                break;
            case DREAM:
                f.add("lyricsflow.feat.blobs");
                break;
            case CONSTELLATION:
                f.add("lyricsflow.feat.lines");
                break;
            case RED_GIANT:
                f.add("lyricsflow.feat.giant");
                break;
            case PIXEL:
                f.add("lyricsflow.feat.pixel");
                break;
            case OPAL:
                f.add("lyricsflow.feat.opal");
                break;
            case SUNDOG:
                f.add("lyricsflow.feat.halo");
        }

        if (this.aurora) {
            f.add("lyricsflow.feat.aurora");
        }

        if (this.stars >= 1.0F) {
            f.add("lyricsflow.feat.stars");
        }

        if (this.shootingStars) {
            f.add("lyricsflow.feat.shooting");
        }

        if (this.moon != 0) {
            f.add("lyricsflow.feat.moon");
        }

        if (this.weather != SkyPreset.Weather.NONE) {
            f.add("lyricsflow.feat." + this.weather.name().toLowerCase(Locale.ROOT));
        }

        return f.toArray(new String[0]);
    }

    public static SkyPreset[] order() {
        return new SkyPreset[]{
            EARTHRISE,
            RAINBOW,
            STAR_TRAILS,
            MOONS,
            COMET,
            TUNNEL,
            DREAM,
            CONSTELLATION,
            RED_GIANT,
            PIXEL,
            OPAL,
            SUNDOG,
            VORTEX,
            PLASMA,
            KALEIDO,
            HOLOGRID,
            TWIN_SUNS,
            CRYSTAL,
            FIREWORKS,
            SATURN,
            BIOLUME,
            METEOR,
            RIFT,
            SUPERNOVA,
            WARP,
            SILK,
            ECLIPSE,
            INFERNO,
            MATRIX,
            PRISM,
            PULSAR,
            AQUARELL,
            SYNTHWAVE,
            AURORA,
            NEBULA,
            BLACK_HOLE,
            COSMOS,
            NEON_CITY,
            GOLDEN_HOUR,
            COTTON_CANDY,
            SAKURA,
            FROST,
            MIDNIGHT,
            DEEP_SEA,
            BLOOD_MOON,
            STORM,
            CUSTOM
        };
    }

    public static SkyPreset get(int i) {
        SkyPreset[] v = values();
        SkyPreset p = i >= 0 && i < v.length ? v[i] : null;
        if (p == CUSTOM) {
            applyCustom();
        }

        return p;
    }

    public static void shuffle() {
        Config c = Core.cfg();
        SkyPreset[] all = values();
        SkyPreset[] list = order();

        int n;
        do {
            n = list[ThreadLocalRandom.current().nextInt(list.length)].ordinal();
        } while ((all[n] == CUSTOM || n == c.sky) && list.length > 2);

        c.sky = n;
        c.lastSky = n;
        Core.saveConfig();
    }

    public static void applyCustom() {
        Config c = Core.cfg();
        CUSTOM.top = c.customTop;
        CUSTOM.horizon = c.customHorizon;
        CUSTOM.aurora = c.customAurora;
        CUSTOM.aurora1 = c.customAurora1;
        CUSTOM.aurora2 = c.customAurora2;
        CUSTOM.stars = c.customStars ? 1.3F : 0.0F;
        CUSTOM.moon = c.customMoon ? 15920861 : 0;
        CUSTOM.shootingStars = c.customShooting;
        SkyPreset.Weather[] w = SkyPreset.Weather.values();
        CUSTOM.weather = w[Math.floorMod(c.customWeather, w.length)];
        CUSTOM.lyricColor = Gfx.lerpColor(c.customAurora1, 16777215, 0.35F);
    }

    public enum Weather {
        NONE,
        SNOW,
        BLIZZARD,
        RAIN,
        THUNDER,
        PETALS,
        EMBERS,
        FIREFLIES;
    }
}
