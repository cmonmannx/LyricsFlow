package dev.lyricsflow.render;

import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;

public final class Fonts {
    public static final float SIZE = 16.0F;
    public static final List<Fonts.LyricFont> LYRICS = List.of(
        new Fonts.LyricFont("righteous", "Righteous"),
        new Fonts.LyricFont("poppins", "Poppins"),
        new Fonts.LyricFont("lobster", "Lobster"),
        new Fonts.LyricFont("caveatbrush", "Caveat Brush"),
        new Fonts.LyricFont("bebas", "Bebas Neue"),
        new Fonts.LyricFont("fredoka", "Fredoka"),
        new Fonts.LyricFont("comfortaa", "Comfortaa"),
        new Fonts.LyricFont("lyricsflow_script", "LyricsFlow Script"),
        new Fonts.LyricFont("kaushan", "Kaushan Script"),
        new Fonts.LyricFont("pacifico", "Pacifico"),
        new Fonts.LyricFont("yellowtail", "Yellowtail"),
        new Fonts.LyricFont("damion", "Damion"),
        new Fonts.LyricFont("marck", "Marck Script"),
        new Fonts.LyricFont("courgette", "Courgette"),
        new Fonts.LyricFont("norican", "Norican"),
        new Fonts.LyricFont("grandhotel", "Grand Hotel"),
        new Fonts.LyricFont("yesteryear", "Yesteryear"),
        new Fonts.LyricFont("quicksand", "Quicksand"),
        new Fonts.LyricFont("outfit_bold", "Outfit Bold"),
        new Fonts.LyricFont("minecraft", "Minecraft")
    );
    public static final List<Fonts.LyricFont> UI = List.of(
        new Fonts.LyricFont("outfit", "Outfit"),
        new Fonts.LyricFont("syne", "Syne"),
        new Fonts.LyricFont("quicksand", "Quicksand"),
        new Fonts.LyricFont("minecraft", "Minecraft")
    );
    public static final String UI_REGULAR = "outfit";
    public static final String UI_BOLD = "outfit_bold";
    private static final Map<String, MutableComponent> TEXT_CACHE = new HashMap<>();
    private static final Map<String, Float> WIDTH_CACHE = new HashMap<>();
    private static final Map<String, Float> SHIFT = Map.ofEntries(
        Map.entry("alexbrush", 0.35F),
        Map.entry("allura", 0.285F),
        Map.entry("courgette", 0.379F),
        Map.entry("damion", 0.326F),
        Map.entry("dancing", 0.326F),
        Map.entry("grandhotel", 0.348F),
        Map.entry("greatvibes", 0.354F),
        Map.entry("kaushan", 0.367F),
        Map.entry("lyricsflow_script", 0.367F),
        Map.entry("marck", 0.315F),
        Map.entry("norican", 0.35F),
        Map.entry("outfit", 0.357F),
        Map.entry("outfit_bold", 0.36F),
        Map.entry("poppins", 0.378F),
        Map.entry("pacifico", 0.399F),
        Map.entry("parisienne", 0.337F),
        Map.entry("quicksand", 0.37F),
        Map.entry("sacramento", 0.325F),
        Map.entry("syne", 0.349F),
        Map.entry("yellowtail", 0.354F),
        Map.entry("yesteryear", 0.329F)
    );
    private static final Map<String, float[]> CAPX = Map.ofEntries(
        Map.entry("alexbrush", new float[]{0.735F, 0.416F}),
        Map.entry("allura", new float[]{0.589F, 0.301F}),
        Map.entry("courgette", new float[]{0.759F, 0.505F}),
        Map.entry("damion", new float[]{0.705F, 0.35F}),
        Map.entry("dancing", new float[]{0.721F, 0.332F}),
        Map.entry("grandhotel", new float[]{0.75F, 0.393F}),
        Map.entry("greatvibes", new float[]{0.807F, 0.357F}),
        Map.entry("kaushan", new float[]{0.742F, 0.475F}),
        Map.entry("lyricsflow_script", new float[]{0.742F, 0.475F}),
        Map.entry("marck", new float[]{0.637F, 0.372F}),
        Map.entry("norican", new float[]{0.74F, 0.41F}),
        Map.entry("outfit", new float[]{0.7F, 0.48F}),
        Map.entry("outfit_bold", new float[]{0.706F, 0.486F}),
        Map.entry("pacifico", new float[]{0.877F, 0.47F}),
        Map.entry("parisienne", new float[]{0.745F, 0.353F}),
        Map.entry("poppins", new float[]{0.702F, 0.558F}),
        Map.entry("quicksand", new float[]{0.7F, 0.529F}),
        Map.entry("sacramento", new float[]{0.744F, 0.306F}),
        Map.entry("syne", new float[]{0.648F, 0.498F}),
        Map.entry("yellowtail", new float[]{0.721F, 0.444F}),
        Map.entry("yesteryear", new float[]{0.772F, 0.295F}),
        Map.entry("lobster", new float[]{0.75F, 0.557F}),
        Map.entry("caveatbrush", new float[]{0.66F, 0.412F}),
        Map.entry("righteous", new float[]{0.7F, 0.526F}),
        Map.entry("bebas", new float[]{0.7F, 0.7F}),
        Map.entry("fredoka", new float[]{0.69F, 0.499F}),
        Map.entry("comfortaa", new float[]{0.781F, 0.547F})
    );

    public static List<Fonts.LyricFont> lyricsAll() {
        List<Fonts.LyricFont> l = new ArrayList<>(LYRICS);
        l.addAll(CustomFonts.list());
        return l;
    }

    private Fonts() {
    }

    public static Fonts.LyricFont lyric(String id) {
        for (Fonts.LyricFont f : lyricsAll()) {
            if (f.id.equals(id)) {
                return f;
            }
        }

        return LYRICS.get(0);
    }

    public static Style style(String id) {
        if (id != null && !id.equals("minecraft")) {
            Identifier fid = LyricsFlow.id(id);
            return Style.EMPTY.withFont(new Resource(fid));
        } else {
            return Style.EMPTY;
        }
    }

    public static MutableComponent text(String s, String fontId) {
        String key = fontId + "\u0000" + s;
        MutableComponent c = TEXT_CACHE.get(key);
        if (c == null) {
            if (TEXT_CACHE.size() > 3000) {
                TEXT_CACHE.clear();
            }

            c = Component.literal(s).withStyle(style(fontId));
            TEXT_CACHE.put(key, c);
        }

        return c;
    }

    public static float unitWidth(String s, String fontId, Font font) {
        if (net.minecraft.client.Minecraft.getInstance().getOverlay() != null) {
            // Fontlar hâlâ yükleniyor: şimdi ölçülen genişlik geçici (yer tutucu harf), saklanmaz;
            // yoksa başlık ekranındaki yazılar dar sanılıp üst üste biner.
            WIDTH_CACHE.clear();
            return font.getSplitter().stringWidth(text(s, fontId)) / height(fontId);
        }

        String key = fontId + "\u0000" + s;
        Float w = WIDTH_CACHE.get(key);
        if (w == null) {
            if (WIDTH_CACHE.size() > 3000) {
                WIDTH_CACHE.clear();
            }

            w = font.getSplitter().stringWidth(text(s, fontId)) / height(fontId);
            WIDTH_CACHE.put(key, w);
        }

        return w;
    }

    private static final float[] UI_OV = new float[]{0.75F, 1.0F, 1.25F, 1.5F, 2.0F, 2.5F, 3.0F};
    private static final String[][] UI_VARIANTS = new String[2][UI_OV.length];

    static {
        for (int i = 0; i < UI_OV.length; i++) {
            UI_VARIANTS[0][i] = "outfit_r" + i;
            UI_VARIANTS[1][i] = "outfit_bold_r" + i;
        }
    }

    /** Ekranda çizilecek piksel boyuna en yakın keskinlikteki Outfit'i seçer (outfit_rN / outfit_bold_rN). */
    public static String uiVariant(String id, float screenPx) {
        int k = UI_REGULAR.equals(id) ? 0 : (UI_BOLD.equals(id) ? 1 : -1);
        if (k < 0) {
            return id;
        }

        for (int i = 0; i < UI_OV.length; i++) {
            if (SIZE * UI_OV[i] >= screenPx * 0.98F) {
                return UI_VARIANTS[k][i];
            }
        }

        return id;
    }

    public static void clearCaches() {
        TEXT_CACHE.clear();
        WIDTH_CACHE.clear();
    }

    public static boolean needsUnicodeFallback(String s) {
        if (s == null) {
            return false;
        }

        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 12288 && ch <= 12543
                || ch >= 13312 && ch <= '鿿'
                || ch >= '가' && ch <= '힣'
                || ch >= 4352 && ch <= 4607
                || ch >= '豈' && ch <= '\ufaff'
                || ch >= '\uff00' && ch <= '\uffef') {
                return true;
            }
        }

        return false;
    }

    public static String effectiveFont(String s, String fontId) {
        return needsUnicodeFallback(s) ? "minecraft" : fontId;
    }

    public static boolean isRtl(String s) {
        if (s == null) {
            return false;
        }

        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 1424 && ch <= 2303 || ch >= 'יִ' && ch <= '﷿' || ch >= 'ﹰ' && ch <= '\ufeff') {
                return true;
            }
        }

        return false;
    }

    public static float yShift(String id) {
        return yShift(id, false);
    }

    public static float yShift(String id, boolean caps) {
        if ("outfit_display".equals(id)) {
            id = "outfit_bold";
        }

        if (id != null && !id.equals("minecraft")) {
            float[] cx = CAPX.get(id);
            if (cx != null) {
                return caps ? 0.0625F + cx[0] / 2.0F : 0.0625F + (cx[0] + cx[1]) / 4.0F;
            }

            Float f = SHIFT.get(id);
            if (f == null) {
                f = CustomFonts.shift(id);
            }

            return f == null ? 0.35F : f;
        } else {
            return 0.0F;
        }
    }

    public static boolean capsOnly(String s) {
        if (s != null && ConfigManager.get().allCaps) {
            for (int i = 0; i < s.length(); i++) {
                if (Character.isLowerCase(s.charAt(i))) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public static float height(String id) {
        return id != null && !id.equals("minecraft") ? 16.0F : 9.0F;
    }

    public record LyricFont(String id, String name) {
    }
}
