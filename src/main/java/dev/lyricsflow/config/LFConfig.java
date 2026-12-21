package dev.lyricsflow.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LFConfig {
    public int configVersion = 23;
    public boolean enabled = true;
    public int titleTheme = 0;
    /** true: LyricsFlow ana menüsü yerine normal Minecraft ana menüsü. */
    public boolean vanillaTitle = false;
    /** LyricsFlow kullananların sekme listesinde ve isminin üstünde rozet. */
    public boolean userBadges = true;
    public boolean uiSounds = true;
    public float uiVolume = 0.6F;
    public int soundStyle = 0;
    public boolean songChime = false;
    public LFConfig.Source source = LFConfig.Source.SPOTIFY;
    public int syncOffsetMs = 0;
    public Map<String, Integer> songOffsets = new HashMap<>();
    public boolean showLyrics = true;
    public boolean lyricsOn = true;
    public LFConfig.LyricsStyle lyricsStyle = LFConfig.LyricsStyle.FLOATING;
    public boolean skyWords = false;
    public int airMode = 0;
    public boolean followView = false;
    public boolean viewLock = false;
    public boolean showUnderground = false;
    public boolean musicNotes = true;
    public boolean randomPosition = true;
    public boolean sentenceMode = false;
    public boolean allCaps = true;
    public boolean skyFollow = true;
    public float floatHeight = 0.0F;
    public int skyColor = 0;
    public int plainSkyColor = 0;
    public int customTop = -16777216;
    public int customHorizon = -16777216;
    public int customAurora1 = -1;
    public int customAurora2 = -1;
    public boolean customAurora = true;
    public boolean customStars = false;
    public boolean customMoon = false;
    public boolean customShooting = true;
    public int customWeather = 0;
    public boolean weatherRain = false;
    public boolean weatherSnow = false;
    public boolean weatherEmbers = false;
    public float lyricsScale = 0.8F;
    public float lyricsDistance = 1.0F;
    public float skyDistance = 150.0F;
    public int textShadow = 1;
    public int shadowColor = 0;
    public boolean varySizes = true;
    public boolean arcLayout = true;
    public int maxLines = 2;
    public String font = "righteous";
    public LFConfig.TextStyle textStyle = LFConfig.TextStyle.NEON;
    public String theme = "lavender";
    public boolean customTheme = false;
    public int singleColor = 0;
    public int customMain = -7178;
    public int customA = -42296;
    public int customB = -9447169;
    public boolean twoColor = true;
    public float twoColorStrength = 0.6F;
    public int twoColorColor = 0;
    public boolean glow = true;
    public boolean autoPerf = true;
    public int targetFps = 60;
    public int quality = 1;
    public int profile = 0;
    public boolean fpsBoost = false;
    public String boostBefore = "";
    public boolean fxSkyColor = true;
    public boolean fxWeather = true;
    public boolean fxAurora = true;
    public boolean fxStars = true;
    public String lastSky = "";
    public float textOpacity = 1.0F;
    public LFConfig.EnterAnim enterAnim = LFConfig.EnterAnim.WORD;
    public LFConfig.ExitAnim exitAnim = LFConfig.ExitAnim.FLOAT_UP;
    public float animSpeed = 1.0F;
    public boolean beatGlow = false;
    public boolean stars = true;
    public float starDensity = 0.6F;
    public boolean motes = false;
    public float moteDensity = 0.5F;
    public boolean streaks = true;
    public String skyPreset = "off";
    public int accentColor = 0;
    public int menuColor = 0;
    public int barColor = 0;
    public int starColor = 0;
    public int moteColor = 0;
    public int streakColor = 0;
    public float streakDensity = 0.5F;
    public boolean showTopBar = true;
    public boolean chroma = false;
    public boolean skyAlways = true;
    public int chromaColor = 0;
    public boolean customHotbar = false;
    public int hotbarColor = 0;
    public int hotbarBarColor = 0;
    public boolean customCrosshair = false;
    public int crosshairStyle = 0;
    public int crosshairSize = 6;
    public int crosshairThickness = 2;
    public int crosshairGap = 0;
    public int crosshairColor = -1;
    public boolean crosshairDot = false;
    public boolean crosshairOutline = false;
    public boolean crosshairRainbow = false;
    public boolean riptideRain = false;
    public boolean hudKeys = false;
    public boolean hudCps = false;
    public boolean hudPlayer = false;
    public boolean hudPlayerLyrics = true;
    public float keysX = -1.0F;
    public float keysY = -1.0F;
    public float cpsX = -1.0F;
    public float cpsY = -1.0F;
    public float playerX = -1.0F;
    public float playerY = -1.0F;
    public float keysScale = 1.0F;
    public float cpsScale = 1.0F;
    public float playerScale = 1.0F;
    public int hudColorMode = 0;
    public boolean hudRound = true;
    public String cosmetic = "none";
    public String[] cosmeticMore = new String[]{"none", "none", "none", "none"};
    /** Mini karakter: 0 omuzda, 1 yanında yürür. Taraf: 0 sağ, 1 sol. Kendi yazdığın oyuncu adı. */
    /** Bıçak görünümleri: silah türü başına biçim (0 yok) ve renk. */
    public boolean knifeOn = true;
    public int[] knifeShape = new int[6];
    public int[] knifeFinish = new int[6];
    public float knifeSize = 1.0F;
    public float knifeTilt = 0.0F;
    public boolean knifeDraw = true;
    /** Emote: kamera 0 önden, 1 arkadan, 2 değiştirme. */
    public boolean emoteOn = true;
    public int emoteCamera = 0;
    public int buddyMode = 0;
    public int buddySide = 0;
    public float buddySize = 1.0F;
    public String buddyName = "";
    public LFConfig.TopBarStyle topBarStyle = LFConfig.TopBarStyle.KARAOKE;
    public boolean clock = false;
    public boolean ping = false;
    public boolean fps = false;
    public String topBarFont = "outfit";
    public float topBarScale = 1.0F;
    public float topBarX = 0.5F;
    public float topBarY = 0.02F;
    public float screenLyricsX = 0.5F;
    public float screenLyricsY = 0.32F;
    public boolean showOnlyWhenPlaying = true;
    public boolean hideWhenStopped = false;
    public boolean dimWhenIdle = true;
    public boolean mediaKeys = true;
    /** Menü tuşu K'dan Sağ Shift'e bir kez taşındı mı. */
    public boolean menuKeyMoved = false;
    /** Menü tuşu Sağ Shift'ten yeniden K'ya taşındı mı (bir kez). */
    public boolean menuKeyBackToK = false;
    /** Bir kez: emote N'ye, pelerin tuşu boş; zoom ve silah inceleme kapalı. */
    public boolean keysV2 = false;
    /** Emote tuşunun oynattığı hareket (Emotes.IDS sırası). */
    public int emoteId = 0;
    /** Zırh HUD'u. */
    public boolean hudArmor = false;
    public int armorX = -224, armorY = -22, armorBox = 22, armorSpacing = 2;
    public boolean armorVertical = false, armorPoints = false, armorWarn = true;
    public float armorWarnAt = 0.2F;
    /** Menü teması, ortam efektleri ve açılış animasyonu (0 kayma, 1 büyüme, 2 soluklaşma). */
    public int menuTheme = 0;
    public boolean menuFx = true, menuClickFx = true;
    public int menuOpenAnim = 0;
    public boolean hideInScreenshots = true;
    /** Silah inceleme: tuşla eldeki eşyaya hareket yaptırır. */
    public boolean inspectOn = false;
    public int inspectStyle = 0;
    public int inspectHands = 0;
    public int inspectPlay = 0;
    public float inspectSpeed = 1.0F;
    public float inspectSize = 1.0F;
    /** Prizma aurası: birinci şahısta eller ve tutulan eşya akan desenle boyanır. */
    public boolean prismOn = false;
    public int prismStyle = 0;
    public int prismColorA = -8657921;
    public int prismColorB = -2065409;
    public float prismSpeed = 1.0F;
    public float prismBrightness = 0.9F;
    public float prismStrength = 0.85F;
    public float prismGlow = 0.35F;
    public boolean prismBody = true;
    /** Peri: omzunun yanında uçan küçük sen. */
    public boolean fairyOn = false;
    public float fairySize = 0.35F;
    public boolean fairySparkles = true;
    public boolean fairyTricks = true;
    /** Klavye ve fare sesleri. */
    public boolean keysSoundOn = false;
    public int keysSound = 0;
    public float keysVolume = 0.6F;
    public boolean keysKeyboard = true;
    public boolean keysMouse = true;
    public boolean keysRelease = true;
    /** Giydiğin zırhı yalnızca kendi ekranında gizler. */
    public boolean noArmor = false;
    public boolean noArmorElytra = true;
    public boolean fovOn = false;
    public int fov = 90;
    public boolean handFovOn = false;
    public int handFov = 70;
    /** Eski sabit oran seçimi (yalnızca taşıma için okunur). */
    public int aspect = 0;
    /** Görüntü oranı: açık/kapalı, serbest oran (genişlik/yükseklik) ve ellerin de uzaması. */
    public boolean aspectOn = false;
    public float aspectRatio = 1.33F;
    public boolean aspectHands = false;
    /** Zoom: tuş modu (0 basılı tut, 1 aç/kapa), yakınlık, yumuşak geçiş, teker, hassasiyet, sinematik kamera. */
    public boolean zoomOn = false;
    public int zoomMode = 0;
    public float zoomLevel = 4.0F;
    public boolean zoomSmooth = true;
    public boolean zoomScroll = true;
    public boolean zoomSens = true;
    public boolean zoomCinematic = false;
    /** Ayar menüsünün boyutu (orta tuş + teker ile de değişir). */
    public float menuScale = 1.15F;
    public boolean viewmodelOn = false;
    public float vmScaleRight = 1.0F;
    public float vmScaleLeft = 1.0F;
    public boolean quickAdjust = true;
    public boolean freelookOn = false;
    public int freelookMode = 0;
    public int freelookView = 0;
    public int quickTarget = 0;
    public float vmX = 0.0F;
    public float vmY = 0.0F;
    public float vmZ = 0.0F;
    public float vmRotX = 0.0F;
    public float vmRotY = 0.0F;
    public float vmRotZ = 0.0F;
    public boolean vmNoEquip = false;
    public boolean vmHideArm = false;
    /** Görsel: tam aydınlık, hasar sallantısı yok, alçak ateş, ateş rengi, totem animasyonu ve parçacıkları. */
    public boolean fullBright = false;
    public boolean noHurtCam = false;
    public boolean lowFire = false;
    public float lowFireAmount = 0.5F;
    public int fireColor = 0;
    public float totemScale = 1.0F;
    public int totemStyle = 0;
    public int totemColor = -11870592;
    public float totemAmount = 1.0F;
    /** Hava: yağmuru gizle, yağmur rengi (0 = doğal), gerçekçi yağmur. */
    public boolean hideRain = false;
    public int rainColor = 0;
    public boolean realisticRain = false;
    public Map<String, String> profiles = new LinkedHashMap<>();

    public boolean lyricsShown() {
        return this.lyricsOn && this.showLyrics;
    }

    public String slot(int i) {
        if (i == 0) {
            return this.cosmetic == null ? "none" : this.cosmetic;
        }

        if (this.cosmeticMore == null || this.cosmeticMore.length < 4) {
            this.cosmeticMore = new String[]{"none", "none", "none", "none"};
        }

        String s = this.cosmeticMore[i - 1];
        return s == null ? "none" : s;
    }

    public void setSlot(int i, String id) {
        if (id == null) {
            id = "none";
        }

        for (int k = 0; k < 5; k++) {
            if (k != i && !"none".equals(id) && id.equals(this.slot(k))) {
                this.put(k, "none");
            }
        }

        this.put(i, id);
    }

    private void put(int i, String id) {
        this.slot(0);
        this.slot(1);
        if (i == 0) {
            this.cosmetic = id;
        } else {
            this.cosmeticMore[i - 1] = id;
        }
    }

    public List<String> worn() {
        List<String> out = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            String s = this.slot(i);
            if (!"none".equals(s) && !out.contains(s)) {
                out.add(s);
            }
        }

        return out;
    }

    public enum EnterAnim {
        WORD,
        FADE,
        RISE,
        NEON;
    }

    public enum ExitAnim {
        FLOAT_UP,
        DRIFT,
        FADE;
    }

    public enum LyricsStyle {
        SKY,
        FLOATING,
        SCREEN,
        WALL;
    }

    public enum Source {
        SPOTIFY,
        YOUTUBE,
        ANY,
        YTMUSIC,
        SOUNDCLOUD;
    }

    public enum TextStyle {
        NEON,
        CLEAN;
    }

    public enum TopBarStyle {
        KARAOKE,
        SIMPLE;
    }
}
