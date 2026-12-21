package dev.lyricsflow.gui;

import dev.lyricsflow.Keys;
import dev.lyricsflow.app.Core;
import dev.lyricsflow.app.config.Config;
import dev.lyricsflow.app.cosmetic.DeathFx;
import dev.lyricsflow.app.sky.SkyImage;
import dev.lyricsflow.app.sky.SkyPreset;
import dev.lyricsflow.app.sky.WorldSky;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.media.AppVolume;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.media.SpotifyWeb;
import dev.lyricsflow.media.Track;
import dev.lyricsflow.perf.AutoPerf;
import dev.lyricsflow.perf.FpsBoost;
import dev.lyricsflow.perf.Profiles;
import dev.lyricsflow.render.Chroma;
import dev.lyricsflow.render.Cosmetics;
import dev.lyricsflow.render.ExtraHud;
import dev.lyricsflow.render.Fonts;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.render.Themes;
import dev.lyricsflow.render.WorldLyrics;
import dev.lyricsflow.util.Anim;
import dev.lyricsflow.util.Col;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Util;

final class Pages {
    private static int skyPage;
    private static final int[] DARK = argb(new int[]{131848, 460058, 656920, 1378328, 201240, 1053982, 1839672, 2758216, 4068404, 668480, 1784412, 4852242});
    private static final int[] BRIGHT = argb(
        new int[]{10719743, 13127912, 15757496, 15756906, 16296026, 16310384, 5957792, 3856584, 8046840, 5929200, 15263984, 16777215}
    );
    private static final int[] PLAIN_PALETTE = new int[]{-2084816, -1013212, -863174, -12793766, -12793640, -12948240, -7451928, -1021264, -855310, -16119286};
    private static final int[] SKY_PALETTE = new int[]{
        -16777216, -16053473, -15592914, -14020560, -16045520, -15459284, -14017974, -11916694, -10870704, -15050134, -14005622, -9826280
    };
    private static final int[] AURORA_PALETTE = new int[]{
        -5726977, -3649304, -1019720, -1021334, -481190, -466832, -10819424, -12920632, -8730376, -10848016, -1513232, -1
    };
    private static int cosSlot;
    private static String pasteStatus;
    private static final int[] TARGETS = new int[]{0, 60, 90, 120, 144, 240};

    private Pages() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    private static String pct(double v) {
        return Math.round(v * 100.0) + "%";
    }

    private static String px(double v) {
        return Math.round(v) + " px";
    }

    private static String ms(double v) {
        long m = Math.round(v);
        return m == 0L ? "0 ms" : (m > 0L ? "+" : "") + String.format(Locale.ROOT, "%.2f s", m / 1000.0);
    }

    private static String mult(double v) {
        return String.format(Locale.ROOT, "%.2fx", v);
    }

    private static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.forLanguageTag("tr")).replace('ı', 'i').replace('İ', 'i');
    }

    /** Aramada oyun dili ne olursa olsun hem Türkçe hem İngilizce metinler eşleşsin ("kanat" da "wings" de bulsun). */
    private static Map<String, String> bothLangs;

    private static Map<String, String> bothLangs() {
        if (bothLangs == null) {
            Map<String, String> m = new HashMap<>();
            for (String lang : new String[]{"en_us", "tr_tr"}) {
                try (var in = Pages.class.getResourceAsStream("/assets/lyricsflow/lang/" + lang + ".json")) {
                    if (in == null) {
                        continue;
                    }

                    var obj = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                    for (var e : obj.entrySet()) {
                        m.merge(e.getKey(), norm(e.getValue().getAsString()), (a, b) -> a + "\n" + b);
                    }
                } catch (Exception ignored) {
                }
            }

            bothLangs = m;
        }

        return bothLangs;
    }

    private static boolean match(String key, String needle) {
        return key != null && (norm(Ui.tr(key)).contains(needle) || bothLangs().getOrDefault(key, "").contains(needle));
    }

    private static boolean hit(Ui.Widget w, String needle) {
        return w instanceof Ui.Row r && (match(r.label, needle) || match(r.desc, needle));
    }

    /** Menü araması: tüm sekmelerdeki ayarlar arasından adı/açıklaması eşleşenler, sekme ve bölüm başlığıyla. */
    static List<Ui.Widget> search(String query, LyricsFlowScreen screen) {
        String needle = norm(query.trim());
        List<Ui.Widget> out = new ArrayList<>();
        int found = 0;
        for (LyricsFlowScreen.Tab tab : LyricsFlowScreen.Tab.values()) {
            String title = null;
            boolean sectionHit = false;
            boolean headed = false;
            boolean tabHit = match("lyricsflow.tab." + tab.id, needle);
            for (Ui.Widget w : build(tab, screen, false, false)) {
                if (w instanceof Ui.Section sec) {
                    title = tab.title() + "  ›  " + Ui.tr(sec.key);
                    sectionHit = tabHit || match(sec.key, needle);
                    headed = false;
                    continue;
                }

                Ui.Widget keep = null;
                if (sectionHit) {
                    keep = w;
                } else if (w instanceof Ui.Card card) {
                    Ui.Card part = new Ui.Card();
                    for (Ui.Widget r : card.rows) {
                        if (hit(r, needle)) {
                            part.add(r);
                        }
                    }

                    keep = part.rows.isEmpty() ? null : part;
                } else if (hit(w, needle)) {
                    keep = w;
                }

                if (keep != null) {
                    if (!headed) {
                        out.add(new Ui.Section(title == null ? tab.title() : title, true));
                        headed = true;
                    }

                    out.add(keep);
                    found++;
                }
            }
        }

        // kozmetikler tek tek satır değil, ızgarada duruyor: adı eşleşenleri ayrı bir ızgarada göster
        if (out.stream().noneMatch(w -> w instanceof Ui.CosmeticGrid)) {
            String[] cos = Arrays.stream(Cosmetics.IDS).filter(id -> !"none".equals(id) && match("lyricsflow.cosmetic." + id, needle)).toArray(String[]::new);
            if (cos.length > 0) {
                out.add(new Ui.Section(LyricsFlowScreen.Tab.COSMETICS.title() + "  ›  " + Ui.tr("lyricsflow.section.cosmetics"), true));
                out.add(new Ui.CosmeticSlots(i -> c().slot(i), () -> cosSlot, i -> cosSlot = i, i -> c().setSlot(i, "none")));
                out.add(new Ui.CosmeticGrid(cos, () -> Arrays.asList(cos).indexOf(c().slot(cosSlot)), i -> c().setSlot(cosSlot, cos[i])));
                found += cos.length;
            }
        }

        if (found == 0) {
            out.add(new Ui.Info(() -> Ui.tr("lyricsflow.search.none", query.trim())));
        }

        return out;
    }

    /** Sekme başına seçili alt sayfa. */
    private static final int[] SUB = new int[LyricsFlowScreen.Tab.values().length];

    /**
     * Her sekmenin alt sayfaları: ilk eleman alt sayfanın adı, gerisi o sayfada gösterilen bölüm başlıkları.
     * "_top" bir sekmenin ilk bölüm başlığından önceki kısmıdır (ör. çalan şarkı kartı).
     */
    private static String[][] subs(LyricsFlowScreen.Tab tab) {
        return switch (tab) {
            case NOW -> new String[][]{
                {"lyricsflow.sub.player", "_top", "lyricsflow.section.quick", "lyricsflow.section.status"},
                {"lyricsflow.sub.connection", "lyricsflow.section.connection", "lyricsflow.section.spotify_exact", "lyricsflow.section.playback"}
            };
            case LYRICS -> new String[][]{
                {"lyricsflow.sub.general", "lyricsflow.section.general", "lyricsflow.section.size"},
                {"lyricsflow.sub.look", "lyricsflow.section.font", "lyricsflow.section.look", "lyricsflow.section.text_color"},
                {"lyricsflow.sub.animation", "lyricsflow.section.animation", "lyricsflow.section.advanced"}
            };
            case SKY -> new String[][]{
                {"lyricsflow.sub.skies", "lyricsflow.ui.group.general", "lyricsflow.ui.sky.style", "lyricsflow.skyed.title"},
                {"lyricsflow.sub.picture", "lyricsflow.ui.sky.picture"},
                {"lyricsflow.sub.tune", "lyricsflow.ui.sky.tune", "lyricsflow.ui.sky.behaviour", "lyricsflow.section.chroma"}
            };
            case COSMETICS -> new String[][]{
                {"lyricsflow.sub.wear", "lyricsflow.section.cosmetics", "lyricsflow.section.buddy"},
                {"lyricsflow.sub.knives", "lyricsflow.section.knives"},
                {"lyricsflow.sub.capes", "lyricsflow.section.capes"},
                {"lyricsflow.sub.death", "lyricsflow.ui.style.death"},
                {"lyricsflow.sub.more", "lyricsflow.section.emote", "lyricsflow.section.fairy", "lyricsflow.section.prism", "lyricsflow.section.noarmor", "lyricsflow.section.inspect", "lyricsflow.ui.shows"}
            };
            case HUD -> new String[][]{
                {"lyricsflow.sub.top_bar", "lyricsflow.section.top_bar", "lyricsflow.section.behaviour"},
                {"lyricsflow.sub.on_screen", "lyricsflow.section.extra_hud", "lyricsflow.section.extra_look"},
                {"lyricsflow.sub.hotbar", "lyricsflow.section.hotbar", "lyricsflow.section.crosshair"}
            };
            case VIEW -> new String[][]{
                {"lyricsflow.sub.freelook", "lyricsflow.section.view_quick", "lyricsflow.section.freelook"},
                {"lyricsflow.sub.fov", "lyricsflow.section.view_fov", "lyricsflow.section.view_aspect", "lyricsflow.section.view_zoom"},
                {"lyricsflow.sub.hands", "lyricsflow.section.view_hands"},
                {"lyricsflow.sub.visuals", "lyricsflow.section.visual_light", "lyricsflow.section.visual_fire", "lyricsflow.section.visual_totem", "lyricsflow.section.visual_weather"}
            };
            case PERF -> new String[][]{
                {"lyricsflow.sub.auto", "lyricsflow.section.perf_now", "lyricsflow.section.perf_auto"},
                {"lyricsflow.sub.game", "lyricsflow.section.perf_game"},
                {"lyricsflow.sub.effects", "lyricsflow.section.perf_effects"}
            };
            case SETTINGS -> new String[][]{
                {"lyricsflow.sub.keys", "lyricsflow.section.keys", "lyricsflow.section.menu_size", "lyricsflow.section.sounds", "lyricsflow.section.creamkeys"},
                {"lyricsflow.sub.profiles", "lyricsflow.section.profiles"},
                {"lyricsflow.sub.reset", "lyricsflow.section.timing", "lyricsflow.section.reset"}
            };
        };
    }

    /** Sekmenin bütün içeriği (arama da bunu tarar). */
    private static List<Ui.Widget> full(LyricsFlowScreen.Tab tab, LyricsFlowScreen screen, boolean heroVisible) {
        List<Ui.Widget> l = new ArrayList<>();
        switch (tab) {
            case NOW -> now(l, heroVisible);
            case LYRICS -> {
                lyrics(l, screen);
                style(l, screen);
            }
            case SKY -> {
                sky(l, screen);
                chroma(l);
            }
            case COSMETICS -> cosmetics(l, screen);
            case HUD -> {
                display(l);
                extra(l, screen);
            }
            case VIEW -> view(l, screen);
            case PERF -> perf(l, screen);
            case SETTINGS -> {
                keys(l);
                creamKeys(l, screen);
                saved(l, screen);
            }
        }

        return l;
    }

    static List<Ui.Widget> build(LyricsFlowScreen.Tab tab, LyricsFlowScreen screen, boolean heroVisible) {
        return build(tab, screen, heroVisible, true);
    }

    /** paged: yalnızca seçili alt sayfanın bölümleri, üstte alt sayfa çubuğuyla. */
    static List<Ui.Widget> build(LyricsFlowScreen.Tab tab, LyricsFlowScreen screen, boolean heroVisible, boolean paged) {
        List<Ui.Widget> all = full(tab, screen, heroVisible);
        String[][] subs = subs(tab);
        if (!paged || subs.length < 2) {
            all.add(new Ui.Spacer(8.0F));
            return all;
        }

        int ti = tab.ordinal();
        int sel = Math.max(0, Math.min(subs.length - 1, SUB[ti]));
        java.util.Set<String> want = new java.util.HashSet<>(Arrays.asList(subs[sel]).subList(1, subs[sel].length));
        String[] labels = new String[subs.length];
        for (int i = 0; i < subs.length; i++) {
            labels[i] = subs[i][0];
        }

        List<Ui.Widget> l = new ArrayList<>();
        l.add(new Ui.SubTabs(labels, () -> SUB[ti], i -> {
            SUB[ti] = i;
            screen.subPageChanged();
        }));
        String cur = "_top";
        boolean first = true;
        for (Ui.Widget w : all) {
            if (w instanceof Ui.Section sec) {
                cur = sec.key;
                // alt sayfanın ilk başlığı gereksiz: çubuk zaten adını söylüyor
                if (want.contains(cur) && first) {
                    first = false;
                    continue;
                }
            }

            if (want.contains(cur)) {
                if (!(w instanceof Ui.Section)) {
                    first = false;
                }

                l.add(w);
            }
        }

        l.add(new Ui.Spacer(8.0F));
        return l;
    }

    /** Dünya renksizleşir, sadece çevren renkli kalır. */
    private static void chroma(List<Ui.Widget> l) {
        l.add(new Ui.Section("lyricsflow.section.chroma"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.chroma", "lyricsflow.opt.chroma.desc", () -> c().chroma, v -> c().chroma = v))
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.chroma_color",
                        null,
                        Arrays.stream(Chroma.COLORS).map(n -> "lyricsflow.chroma." + n).toArray(String[]::new),
                        () -> c().chromaColor,
                        i -> c().chromaColor = i
                    )
                )
        );
    }

    private static void now(List<Ui.Widget> l, boolean heroVisible) {
        if (!heroVisible) {
            l.add(
                new Ui.Custom(
                    w -> NowPlaying.height(w), (g, x, y, w, h, mx, my, a) -> NowPlaying.renderHero(g, x, y, w, h, mx, my, a), (mx, my, x, y, w, h) -> {
                        if (!Ui.inside(mx, my, x, y, w, h)) {
                            return false;
                        }

                        NowPlaying.click(mx, my);
                        return true;
                    }
                )
            );
        }

        l.add(
            new Ui.Card()
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.open_player",
                        "lyricsflow.opt.open_player.desc",
                        () -> Ui.tr("lyricsflow.button.open"),
                        "music",
                        true,
                        () -> Minecraft.getInstance().setScreen(new PlayerScreen())
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.quick"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.enabled", "lyricsflow.opt.enabled.desc", () -> c().enabled, v -> c().enabled = v))
                .add(new Ui.Toggle("lyricsflow.opt.lyrics_on", "lyricsflow.opt.lyrics_on.desc", () -> c().lyricsOn, v -> {
                    c().lyricsOn = v;
                    WorldLyrics.clear();
                }))
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.music_volume",
                        0.0,
                        1.0,
                        0.01,
                        () -> Math.max(0.0F, AppVolume.get()),
                        v -> AppVolume.set((float)v),
                        v -> AppVolume.get() < 0.0F ? "—" : Math.round(v * 100.0) + "%"
                    )
                )
        );
        source(l);
    }

    private static void lyrics(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.general"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.lyrics_on", "lyricsflow.opt.lyrics_on.desc", () -> c().lyricsOn, v -> {
                    c().lyricsOn = v;
                    WorldLyrics.clear();
                }))
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.lyrics_style",
                        "lyricsflow.opt.lyrics_style.desc",
                        new String[]{"lyricsflow.style.sky", "lyricsflow.style.floating"},
                        () -> Math.min(1, c().lyricsStyle.ordinal()),
                        i -> {
                            c().lyricsStyle = LFConfig.LyricsStyle.values()[i];
                            WorldLyrics.clear();
                            screen.rebuildSoon();
                        }
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.size"));
        Ui.Card size = new Ui.Card()
            .add(new Ui.Slider("lyricsflow.opt.scale", 0.4, 2.5, 0.05, () -> c().lyricsScale, v -> c().lyricsScale = (float)v, Pages::mult));
        if (c().lyricsStyle == LFConfig.LyricsStyle.FLOATING) {
            size.add(new Ui.Slider("lyricsflow.opt.distance", 0.4, 2.0, 0.05, () -> c().lyricsDistance, v -> c().lyricsDistance = (float)v, Pages::mult))
                .add(new Ui.Toggle("lyricsflow.opt.follow_view", "lyricsflow.opt.follow_view.desc", () -> c().followView, v -> c().followView = v))
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.float_height",
                        -1.0,
                        4.0,
                        0.25,
                        () -> c().floatHeight,
                        v -> c().floatHeight = (float)v,
                        v -> (v > 0.0 ? "+" : "") + String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "")
                    )
                );
        }

        if (c().lyricsStyle == LFConfig.LyricsStyle.SKY) {
            size.add(
                    new Ui.Slider(
                        "lyricsflow.opt.distance", 30.0, 300.0, 10.0, () -> c().skyDistance, v -> c().skyDistance = (float)v, v -> Math.round(v) + "m"
                    )
                )
                .add(new Ui.Toggle("lyricsflow.opt.sky_words", "lyricsflow.opt.sky_words.desc", () -> c().skyWords, v -> c().skyWords = v))
                .add(new Ui.Toggle("lyricsflow.opt.sky_follow", "lyricsflow.opt.sky_follow.desc", () -> c().skyFollow, v -> c().skyFollow = v));
        }

        l.add(
            size.add(new Ui.Slider("lyricsflow.opt.opacity", 0.2, 1.0, 0.05, () -> c().textOpacity, v -> c().textOpacity = (float)v, Pages::pct))
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.max_lines",
                        1.0,
                        3.0,
                        1.0,
                        () -> c().maxLines,
                        v -> c().maxLines = (int)Math.round(v),
                        v -> String.valueOf((int)Math.round(v))
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.animation"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.enter",
                        null,
                        new String[]{"lyricsflow.enter.word", "lyricsflow.enter.fade", "lyricsflow.enter.rise", "lyricsflow.enter.neon"},
                        () -> c().enterAnim.ordinal(),
                        i -> c().enterAnim = LFConfig.EnterAnim.values()[i]
                    )
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.exit",
                        null,
                        new String[]{"lyricsflow.exit.float_up", "lyricsflow.exit.drift", "lyricsflow.exit.fade"},
                        () -> c().exitAnim.ordinal(),
                        i -> c().exitAnim = LFConfig.ExitAnim.values()[i]
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.anim_speed", 0.5, 2.0, 0.05, () -> c().animSpeed, v -> c().animSpeed = (float)v, Pages::mult))
        );
        l.add(new Ui.Section("lyricsflow.section.advanced"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.underground", "lyricsflow.opt.underground.desc", () -> c().showUnderground, v -> c().showUnderground = v))
                .add(new Ui.Toggle("lyricsflow.opt.music_notes", "lyricsflow.opt.music_notes.desc", () -> c().musicNotes, v -> c().musicNotes = v))
        );
    }

    private static void style(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.font"));
        List<Fonts.LyricFont> fonts = Fonts.lyricsAll();
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Chips(
                            "lyricsflow.section.font",
                            null,
                            fonts.stream().map(Fonts.LyricFont::name).toArray(String[]::new),
                            () -> Math.max(0, indexOf(fonts, c().font)),
                            i -> {
                                c().font = fonts.get(i).id();
                                WorldLyrics.clear();
                            }
                        )
                        .fonts(fonts.stream().map(Fonts.LyricFont::id).toArray(String[]::new))
                        .reset(() -> {
                            c().font = (new LFConfig()).font;
                            WorldLyrics.clear();
                        })
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.text_shadow",
                        null,
                        new String[]{"lyricsflow.shadow.off", "lyricsflow.shadow.soft", "lyricsflow.shadow.strong"},
                        () -> c().textShadow,
                        i -> c().textShadow = i
                    )
                )
                .add(new Ui.Toggle("lyricsflow.opt.all_caps", null, () -> c().allCaps, v -> {
                    c().allCaps = v;
                    WorldLyrics.clear();
                }))
        );
        l.add(new Ui.Section("lyricsflow.section.look"));
        l.add(
            new Ui.Card()
                .add(new Ui.Colors("lyricsflow.opt.colour", "lyricsflow.opt.colour.desc", () -> c().singleColor, v -> c().singleColor = v))
                .add(new Ui.Toggle("lyricsflow.opt.beat_glow", "lyricsflow.opt.beat_glow.desc", () -> c().beatGlow, v -> c().beatGlow = v))
        );
        themeGrid(l);
    }

    private static void themeGrid(List<Ui.Widget> l) {
        l.add(new Ui.Section("lyricsflow.section.text_color"));
        List<Themes.Theme> all = Themes.ALL;
        IntSupplier cur = () -> {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).id().equals(c().theme)) {
                    return i;
                }
            }

            return 0;
        };
        IntConsumer pick = i -> {
            c().theme = all.get(Math.floorMod(i, all.size())).id();
            c().customTheme = false;
            c().singleColor = 0;
        };
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Chips(
                            "lyricsflow.section.text_color",
                            null,
                            all.stream().map(Themes.Theme::key).toArray(String[]::new),
                            () -> !c().customTheme && c().singleColor == 0 ? cur.getAsInt() : -1,
                            pick
                        )
                        .dots(all.stream().mapToInt(Themes.Theme::a).toArray())
                        .reset(() -> {
                            LFConfig d = new LFConfig();
                            c().theme = d.theme;
                            c().customTheme = false;
                            c().singleColor = 0;
                        })
                )
        );
        Ui.Card custom = new Ui.Card();
        custom.add(new Ui.Toggle("lyricsflow.opt.custom_theme", "lyricsflow.opt.custom_theme.desc", () -> c().customTheme, v -> {
            c().customTheme = v;
            if (v) {
                Themes.Theme t = Themes.byId(c().theme);
                c().customMain = t.main();
                c().customA = t.a();
                c().customB = t.b();
            }
        }));
        custom.add(hueSlider("lyricsflow.opt.custom_main", () -> c().customMain, v -> c().customMain = v, 0.12F, 1.0F));
        custom.add(hueSlider("lyricsflow.opt.custom_a", () -> c().customA, v -> c().customA = v, 0.7F, 1.0F));
        custom.add(hueSlider("lyricsflow.opt.custom_b", () -> c().customB, v -> c().customB = v, 0.6F, 1.0F));
        l.add(custom);
    }

    private static Ui.Widget hueSlider(String label, IntSupplier get, IntConsumer set, float sat, float val) {
        return new Ui.Slider(label, 0.0, 358.0, 2.0, () -> Math.min(358, Math.round(Col.toHsv(get.getAsInt())[0] * 360.0F)), v -> {
            set.accept(Col.hsv((float)(v / 360.0), sat, val));
            c().customTheme = true;
        }, v -> Math.round(v) + "°") {
            @Override
            public void render(GuiGraphics g, float ox, float oy, double mx, double my, float a) {
                super.render(g, ox, oy, mx, my, a);
                Gfx.circle(g, ox + this.x + Gfx.textWidth(Ui.tr(this.label), Ui.FB, 8.4F) + 10.0F, oy + this.y + 9.5F, 3.6F, Col.alpha(get.getAsInt(), a));
            }
        };
    }

    private static Ui.Widget fontGrid() {
        List<Fonts.LyricFont> fonts = Fonts.lyricsAll();
        float[] hover = new float[fonts.size()];
        float cellH = 34.0F;
        return new Ui.Custom(
            w -> (float)Math.ceil(fonts.size() / 2.0) * (cellH + 6.0F) + 4.0F,
            (g, x, y, w, h, mx, my, a) -> {
                float cw = (w - 6.0F) / 2.0F;
                Themes.Theme th = Themes.current();

                for (int i = 0; i < fonts.size(); i++) {
                    Fonts.LyricFont f = fonts.get(i);
                    float fx = x + i % 2 * (cw + 6.0F);
                    float fy = y + i / 2 * (cellH + 6.0F);
                    boolean sel = c().font.equals(f.id());
                    boolean over = Ui.inside(mx, my, fx, fy, cw, cellH);
                    if (over && hover[i] < 0.05F) {
                        UiSounds.play(UiSounds.HOVER, 1.2F);
                    }

                    hover[i] = Anim.approach(hover[i], over ? 1.0F : 0.0F, 14.0F);
                    float lift = -hover[i] * 1.2F;
                    if (sel) {
                        Gfx.glow(g, fx, fy + lift, cw, cellH, 8.0F, 4.0F, Col.alpha(Themes.accent(), a * 0.35F));
                    }

                    Gfx.round(g, fx, fy + lift, cw, cellH, 8.0F, Col.alpha(Col.lerp(Ui.CARD, Ui.CARD_HOVER, hover[i]), a));
                    Gfx.roundOutline(g, fx, fy + lift, cw, cellH, 8.0F, sel ? 1.2F : 0.5F, Col.alpha(sel ? Themes.accent() : 352321535, a));
                    float size = 14.5F;
                    String name = Gfx.ellipsize(f.name(), f.id(), size, cw - 24.0F);
                    if (sel) {
                        Gfx.neon(
                            g, name, f.id(), fx + cw / 2.0F - 4.0F, fy + lift + (cellH - size) / 2.0F - 1.0F, size, th.main(), th.a(), th.b(), a, true, 0.4F
                        );
                        Gfx.circle(g, fx + cw - 10.0F, fy + lift + 10.0F, 5.0F, Col.alpha(Themes.accent(), a));
                        Icons.draw(g, "check", fx + cw - 10.0F, fy + lift + 10.0F, 6.5F, Col.alpha(-1, a));
                    } else {
                        Gfx.textCentered(
                            g,
                            name,
                            f.id(),
                            fx + cw / 2.0F - 4.0F,
                            fy + lift + (cellH - size) / 2.0F - 1.0F,
                            size,
                            Col.alpha(Col.lerp(-6515020, -856070, hover[i]), a)
                        );
                    }
                }
            },
            (mx, my, x, y, w, h) -> {
                float cw = (w - 6.0F) / 2.0F;

                for (int i = 0; i < fonts.size(); i++) {
                    float fx = x + i % 2 * (cw + 6.0F);
                    float fy = y + i / 2 * (cellH + 6.0F);
                    if (Ui.inside(mx, my, fx, fy, cw, cellH)) {
                        c().font = fonts.get(i).id();
                        ConfigManager.save();
                        WorldLyrics.clear();
                        UiSounds.play(UiSounds.TOGGLE_ON, 0.9F + i * 0.02F);
                        return true;
                    }
                }

                return false;
            }
        );
    }

    private static Config sc() {
        return Core.cfg();
    }

    private static int[] argb(int[] rgb) {
        int[] o = new int[rgb.length];

        for (int i = 0; i < rgb.length; i++) {
            o[i] = 0xFF000000 | rgb[i];
        }

        return o;
    }

    private static void sky(List<Ui.Widget> l, LyricsFlowScreen screen) {
        Config c = sc();
        l.add(new Ui.Section("lyricsflow.ui.group.general"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.ui.sky.enabled", "lyricsflow.ui.sky.enabled.sub", () -> c.sky >= 0, v -> {
                    c.sky = v ? Math.max(0, c.lastSky) : -1;
                    screen.rebuildSoon();
                }))
                .add(new Ui.Toggle("lyricsflow.ui.sky.snow", "lyricsflow.ui.sky.snow.sub", () -> c.snow, v -> c.snow = v))
                .add(new Ui.Toggle("lyricsflow.ui.sky.random", "lyricsflow.ui.sky.shuffle.sub", () -> c.skyShuffle, v -> {
                    c.skyShuffle = v;
                    if (v) {
                        SkyPreset.shuffle();
                        screen.rebuildSoon();
                    }
                }))
        );
        l.add(new Ui.Section("lyricsflow.ui.sky.picture"));
        Ui.Card pic = new Ui.Card().add(new Ui.Toggle("lyricsflow.ui.sky.picture.on", "lyricsflow.ui.sky.picture.on.sub", () -> c.skyImage, v -> {
            c.skyImage = v;
            screen.rebuildSoon();
        }));
        List<String> pics = SkyImage.files();
        pic.add(
            new Ui.Button("lyricsflow.ui.sky.picture.folder", null, () -> Ui.tr("lyricsflow.ui.sky.picture.folder"), "download", false, SkyImage::openFolder)
        );
        pic.add(new Ui.Button("lyricsflow.ui.sky.picture.reload", null, () -> Ui.tr("lyricsflow.ui.sky.picture.reload"), "refresh", false, () -> {
            SkyImage.reload();
            screen.rebuildSoon();
        }));
        l.add(pic);
        if (!pics.isEmpty()) {
            float cellH = 58.0F;
            float[] hov = new float[pics.size()];
            l.add(
                new Ui.Custom(
                    w -> {
                        int cols = w > 330.0F ? 3 : 2;
                        return (float)Math.ceil((double)pics.size() / cols) * (cellH + 6.0F) + 2.0F;
                    },
                    (g, x, y, w, h, mx, my, a) -> {
                        int cols = w > 330.0F ? 3 : 2;
                        float cw = (w - 6 * (cols - 1)) / cols;
                        String curx = pics.contains(c.skyImageFile) ? c.skyImageFile : pics.get(0);

                        for (int ix = 0; ix < pics.size(); ix++) {
                            String name = pics.get(ix);
                            float fx = x + ix % cols * (cw + 6.0F);
                            float fy = y + ix / cols * (cellH + 6.0F);
                            boolean on = c.skyImage && name.equals(curx);
                            boolean over = Ui.inside(mx, my, fx, fy, cw, cellH);
                            hov[ix] = Anim.approach(hov[ix], over ? 1.0F : 0.0F, 14.0F);
                            float ih = cellH - 14.0F;
                            Gfx.round(
                                g,
                                fx - 1.0F,
                                fy - 1.0F,
                                cw + 2.0F,
                                cellH + 2.0F,
                                7.0F,
                                Col.alpha(on ? Themes.accent() : Col.lerp(Ui.CARD_HOVER, Ui.BTN, hov[ix]), a)
                            );
                            Identifier id = SkyImage.thumb(name);
                            if (id != null) {
                                Gfx.image(g, id, 160, 80, fx + 2.0F, fy + 2.0F, cw - 4.0F, ih - 2.0F, Col.alpha(-1, a));
                            } else {
                                Gfx.round(g, fx + 2.0F, fy + 2.0F, cw - 4.0F, ih - 2.0F, 5.0F, Col.alpha(-15396065, a));
                            }

                            Gfx.text(
                                g, Gfx.ellipsize(name, Ui.F, 6.4F, cw - 8.0F), Ui.F, fx + 4.0F, fy + ih + 2.5F, 6.4F, Col.alpha(on ? -856070 : -6515020, a)
                            );
                        }
                    },
                    (mx, my, x, y, w, h) -> {
                        int cols = w > 330.0F ? 3 : 2;
                        float cw = (w - 6 * (cols - 1)) / cols;

                        for (int ix = 0; ix < pics.size(); ix++) {
                            float fx = x + ix % cols * (cw + 6.0F);
                            float fy = y + ix / cols * (cellH + 6.0F);
                            if (Ui.inside(mx, my, fx, fy, cw, cellH)) {
                                c.skyImageFile = pics.get(ix);
                                c.skyImage = true;
                                Core.saveConfig();
                                UiSounds.play(UiSounds.TOGGLE_ON, 0.9F + ix * 0.03F);
                                return true;
                            }
                        }

                        return false;
                    }
                )
            );
        }

        l.add(new Ui.Info(() -> {
            String info = Ui.tr("lyricsflow.ui.sky.picture.info", "4096 x 2048");
            if (c.skyImage && SkyImage.files().isEmpty()) {
                info = info + "\n" + Ui.tr("lyricsflow.ui.sky.picture.none");
            } else if (!SkyImage.size().isEmpty()) {
                info = info + "\n" + Ui.tr("lyricsflow.ui.sky.picture.loaded", SkyImage.size());
            }

            return info;
        }));
        l.add(new Ui.Section("lyricsflow.ui.sky.style"));
        l.add(new Ui.SkyGrid(SkyPreset.order(), () -> c.sky >= 0 ? SkyPreset.get(c.sky) : null, p -> {
            c.sky = p.ordinal();
            c.lastSky = p.ordinal();
            screen.rebuildSoon();
        }));
        SkyPreset cur = SkyPreset.get(c.sky >= 0 ? c.sky : c.lastSky);
        if (cur == SkyPreset.CUSTOM && c.sky >= 0) {
            Class<SkyPreset> A = SkyPreset.class;
            SkyPreset.Weather[] ws = SkyPreset.Weather.values();
            String[] wn = Arrays.stream(ws)
                .map(w -> w == SkyPreset.Weather.NONE ? "lyricsflow.skyed.noweather" : "lyricsflow.feat." + w.name().toLowerCase(Locale.ROOT))
                .toArray(String[]::new);
            l.add(new Ui.Section("lyricsflow.skyed.title"));
            l.add(new Ui.Card().add(new Ui.Colors("lyricsflow.skyed.top", null, () -> 0xFF000000 | c.customTop, v -> {
                c.customTop = v & 16777215;
                SkyPreset.applyCustom();
            }, DARK, false)).add(new Ui.Colors("lyricsflow.skyed.horizon", null, () -> 0xFF000000 | c.customHorizon, v -> {
                c.customHorizon = v & 16777215;
                SkyPreset.applyCustom();
            }, DARK, false)).add(new Ui.Colors("lyricsflow.skyed.aurora1", null, () -> 0xFF000000 | c.customAurora1, v -> {
                c.customAurora1 = v & 16777215;
                SkyPreset.applyCustom();
            }, BRIGHT, false)).add(new Ui.Colors("lyricsflow.skyed.aurora2", null, () -> 0xFF000000 | c.customAurora2, v -> {
                c.customAurora2 = v & 16777215;
                SkyPreset.applyCustom();
            }, BRIGHT, false)).add(new Ui.Toggle("lyricsflow.feat.aurora", null, () -> c.customAurora, v -> {
                c.customAurora = v;
                SkyPreset.applyCustom();
            })).add(new Ui.Toggle("lyricsflow.feat.stars", null, () -> c.customStars, v -> {
                c.customStars = v;
                SkyPreset.applyCustom();
            })).add(new Ui.Toggle("lyricsflow.feat.moon", null, () -> c.customMoon, v -> {
                c.customMoon = v;
                SkyPreset.applyCustom();
            })).add(new Ui.Toggle("lyricsflow.feat.shooting", null, () -> c.customShooting, v -> {
                c.customShooting = v;
                SkyPreset.applyCustom();
            })).add(new Ui.Chips("lyricsflow.skyed.weather", null, wn, () -> Math.floorMod(c.customWeather, ws.length), ix -> {
                c.customWeather = ix;
                SkyPreset.applyCustom();
            })));
        }

        l.add(new Ui.Section("lyricsflow.ui.sky.tune"));
        String[] pals = new String[WorldSky.PALETTE_KEYS.length + 1];
        pals[0] = "lyricsflow.ui.palette.original";

        for (int i = 0; i < WorldSky.PALETTE_KEYS.length; i++) {
            pals[i + 1] = "lyricsflow.ui.palette." + WorldSky.PALETTE_KEYS[i];
        }

        l.add(
            new Ui.Card()
                .add(new Ui.Chips("lyricsflow.ui.sky.palette", null, pals, () -> c.skyPalette + 1, ix -> c.skyPalette = ix - 1))
                .add(new Ui.Slider("lyricsflow.ui.sky.speed", 0.25, 2.0, 0.05, () -> c.skySpeed, v -> c.skySpeed = (float)v, Pages::mult))
                .add(new Ui.Slider("lyricsflow.ui.sky.lively", 0.0, 1.0, 0.05, () -> c.skyLively, v -> c.skyLively = (float)v, Pages::pct))
                .add(new Ui.Slider("lyricsflow.ui.sky.pattern", 0.2, 1.5, 0.05, () -> c.skyPattern, v -> c.skyPattern = (float)v, Pages::pct))
                .add(new Ui.Slider("lyricsflow.opt.skystrength", 0.1, 1.0, 0.05, () -> c.skyStrength, v -> c.skyStrength = (float)v, Pages::pct))
                .add(new Ui.Slider("lyricsflow.opt.weatheramount", 0.0, 2.0, 0.05, () -> c.weatherAmount, v -> c.weatherAmount = (float)v, Pages::pct))
        );
        l.add(new Ui.Section("lyricsflow.ui.sky.behaviour"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.realweather", "lyricsflow.ui.sky.realweather.sub", () -> c.realWeather, v -> c.realWeather = v))
                .add(new Ui.Toggle("lyricsflow.opt.hideclouds", "lyricsflow.ui.sky.hideclouds.sub", () -> c.hideClouds, v -> c.hideClouds = v))
                .add(new Ui.Toggle("lyricsflow.extras.skyday", "lyricsflow.ui.sky.skyday.sub", () -> c.skyDay, v -> {
                    c.skyDay = v;
                    if (v) {
                        c.fxDayNight = false;
                    }
                }))
                .add(new Ui.Toggle("lyricsflow.extras.const", "lyricsflow.ui.sky.const.sub", () -> c.fxConstellations, v -> c.fxConstellations = v))
                .add(new Ui.Toggle("lyricsflow.extras.skymusic", "lyricsflow.ui.sky.music.sub", () -> c.fxSkyMusic, v -> c.fxSkyMusic = v))
                .add(
                    new Ui.Toggle(
                        "lyricsflow.opt.riptide_rain",
                        "lyricsflow.opt.riptide_rain.desc",
                        () -> ConfigManager.get().riptideRain,
                        v -> ConfigManager.get().riptideRain = v
                    )
                )
        );
    }

    private static void cosmetics(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.cosmetics"));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.opt.cosmetic.desc")));
        String[] ids = Cosmetics.IDS;
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.opt.cosmetic.slots")));
        l.add(new Ui.CosmeticSlots(i -> c().slot(i), () -> cosSlot, i -> cosSlot = i, i -> c().setSlot(i, "none")));
        l.add(new Ui.CosmeticGrid(ids, () -> Math.max(0, Arrays.asList(ids).indexOf(c().slot(cosSlot))), i -> c().setSlot(cosSlot, ids[i])).badge(i -> {
            for (int k = 0; k < 5; k++) {
                if (k != cosSlot && !"none".equals(ids[i]) && ids[i].equals(c().slot(k))) {
                    return k + 1;
                }
            }

            return 0;
        }));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.cosmetic_share")));
        l.add(new Ui.Section("lyricsflow.section.buddy"));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.buddy")));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.buddy_mode",
                        "lyricsflow.opt.buddy_mode.desc",
                        new String[]{"lyricsflow.buddy.mode.shoulder", "lyricsflow.buddy.mode.walk"},
                        () -> c().buddyMode,
                        i -> c().buddyMode = i
                    )
                )
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.buddy_side", null, new String[]{"lyricsflow.buddy.side.right", "lyricsflow.buddy.side.left"}, () -> c().buddySide, i -> c().buddySide = i
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.buddy_size", 0.6, 1.6, 0.05, () -> c().buddySize, v -> c().buddySize = (float)v, Pages::pct).def(1.0))
                .add(
                    new Ui.TextField(
                        "lyricsflow.opt.buddy_name",
                        "lyricsflow.opt.buddy_name.desc",
                        "lyricsflow.opt.buddy_name.hint",
                        () -> c().buddyName == null ? "" : c().buddyName,
                        v -> c().buddyName = v == null ? "" : v.trim()
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.knives"));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.knives")));
        l.add(new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.knife_on", "lyricsflow.opt.knife_on.desc", () -> c().knifeOn, v -> c().knifeOn = v)));
        l.add(new Ui.KnifePicker());
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Button("lyricsflow.opt.knife_all", "lyricsflow.opt.knife_all.desc", () -> Ui.tr("lyricsflow.opt.knife_all.btn"), null, false, () -> {
                        int s = dev.lyricsflow.render.Knives.shape(dev.lyricsflow.render.Knives.editing);
                        int f = dev.lyricsflow.render.Knives.finish(dev.lyricsflow.render.Knives.editing);
                        for (int t = 0; t < dev.lyricsflow.render.Knives.TYPES.length; t++) {
                            dev.lyricsflow.render.Knives.set(t, s, f);
                        }

                        Ui.save();
                    })
                )
                .add(new Ui.Slider("lyricsflow.opt.knife_size", 0.6, 1.5, 0.05, () -> c().knifeSize, v -> c().knifeSize = (float)v, Pages::pct).def(1.0))
                .add(new Ui.Slider("lyricsflow.opt.knife_tilt", -40.0, 40.0, 1.0, () -> c().knifeTilt, v -> c().knifeTilt = (float)v, v -> Math.round(v) + "°").def(0.0))
                .add(new Ui.Toggle("lyricsflow.opt.knife_draw", "lyricsflow.opt.knife_draw.desc", () -> c().knifeDraw, v -> c().knifeDraw = v))
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.knives_inspect")));
        l.add(new Ui.Section("lyricsflow.section.capes"));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.opt.capes.desc")));
        l.add(new CapeGrid());
        companions(l, screen);
        inspect(l, screen);
        // Menü karakterinin gösteri hareketleri: basınca hemen oynar.
        if (MenuCamera.active()) {
            java.util.List<String> shows = dev.lyricsflow.anim.MenuPose.shows();
            String[] sh = new String[shows.size()];
            for (int i = 0; i < sh.length; i++) {
                sh[i] = "lyricsflow.ui.show." + shows.get(i);
            }

            l.add(new Ui.Section("lyricsflow.ui.shows"));
            l.add(new Ui.Card().add(new Ui.Chips("lyricsflow.ui.shows", "lyricsflow.ui.shows.sub", sh, () -> -1, i -> dev.lyricsflow.anim.MenuPose.play(shows.get(i)))));
        }

        Config sc = sc();
        l.add(new Ui.Section("lyricsflow.ui.style.death"));
        String[] de = new String[DeathFx.COUNT];

        for (int i = 0; i < de.length; i++) {
            de[i] = "lyricsflow.ui.death." + i;
        }

        Ui.Card death = new Ui.Card()
            .add(new Ui.Chips("lyricsflow.ui.style.death", "lyricsflow.ui.style.death.sub", de, () -> Math.floorMod(sc.deathFx, de.length), i -> {
                sc.deathFx = i;
                screen.rebuildSoon();
            }));
        if (sc.deathFx > 0) {
            death.add(new Ui.Toggle("lyricsflow.ui.style.deathothers", "lyricsflow.ui.style.deathothers.sub", () -> sc.deathOthers, v -> sc.deathOthers = v))
                .add(
                    new Ui.Button(
                        "lyricsflow.ui.style.deathtest",
                        "lyricsflow.ui.style.deathtest.sub",
                        () -> Ui.tr("lyricsflow.ui.style.deathtest"),
                        "play",
                        true,
                        () -> {
                            Minecraft.getInstance().setScreen(null);
                            DeathFx.test();
                        }
                    )
                );
        }

        l.add(death);
    }

    private static void display(List<Ui.Widget> l) {
        Config sc = sc();
        l.add(new Ui.Section("lyricsflow.ui.display.menu"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Choice(
                        "lyricsflow.ui.menu.mode",
                        "lyricsflow.ui.menu.world.sub",
                        new String[]{"lyricsflow.ui.menu.normal", "lyricsflow.ui.menu.world"},
                        () -> sc.menuMode,
                        i -> sc.menuMode = i
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.top_bar"));
        String[] uiFonts = Fonts.UI.stream().map(f -> "lyricsflow.uifont." + f.id()).toArray(String[]::new);
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.top_bar", "lyricsflow.opt.top_bar.desc", () -> c().showTopBar, v -> c().showTopBar = v))
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.top_bar_style",
                        "lyricsflow.opt.top_bar_style.desc",
                        new String[]{"lyricsflow.topbar.karaoke", "lyricsflow.topbar.simple"},
                        () -> c().topBarStyle.ordinal(),
                        i -> c().topBarStyle = LFConfig.TopBarStyle.values()[i]
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.top_bar_scale", 0.6, 1.8, 0.05, () -> c().topBarScale, v -> c().topBarScale = (float)v, Pages::mult))
                .add(new Ui.Toggle("lyricsflow.opt.clock", null, () -> c().clock, v -> c().clock = v))
                .add(new Ui.Toggle("lyricsflow.opt.ping", null, () -> c().ping, v -> c().ping = v))
                .add(new Ui.Toggle("lyricsflow.opt.fps", null, () -> c().fps, v -> c().fps = v))
        );
        l.add(new Ui.Section("lyricsflow.section.behaviour"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Toggle(
                        "lyricsflow.opt.only_playing", "lyricsflow.opt.only_playing.desc", () -> c().showOnlyWhenPlaying, v -> c().showOnlyWhenPlaying = v
                    )
                )
                .add(new Ui.Toggle("lyricsflow.opt.hide_paused", "lyricsflow.opt.hide_paused.desc", () -> c().hideWhenStopped, v -> c().hideWhenStopped = v))
                .add(new Ui.Toggle("lyricsflow.opt.dim_idle", "lyricsflow.opt.dim_idle.desc", () -> c().dimWhenIdle, v -> c().dimWhenIdle = v))
                .add(new Ui.Toggle("lyricsflow.opt.song_chime", "lyricsflow.opt.song_chime.desc", () -> c().songChime, v -> c().songChime = v))
        );
    }

    private static int indexOf(List<Fonts.LyricFont> list, String id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) {
                return i;
            }
        }

        return -1;
    }

    private static void source(List<Ui.Widget> l) {
        MediaManager mm = MediaManager.get();
        l.add(new Ui.Section("lyricsflow.section.status"));
        l.add(new Ui.Card().add(new Ui.Status(() -> Ui.tr(mm.statusKey()), () -> {
            Track t = mm.track();
            return t == null ? Ui.tr("lyricsflow.status.hint") : t.title + "  ·  " + t.artist;
        }, () -> {
            Track t = mm.track();
            return t == null ? -9541498 : (t.playing ? -11870592 : -11414);
        })));
        l.add(new Ui.Section("lyricsflow.section.connection"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.source",
                        "lyricsflow.opt.source.desc",
                        new String[]{"lyricsflow.source.spotify", "lyricsflow.source.youtube", "lyricsflow.source.ytmusic"},
                        () -> {
                            return switch (c().source) {
                                case YOUTUBE -> 1;
                                case YTMUSIC -> 2;
                                default -> 0;
                            };
                        },
                        i -> {
                            c().source = new LFConfig.Source[]{LFConfig.Source.SPOTIFY, LFConfig.Source.YOUTUBE, LFConfig.Source.YTMUSIC}[i];
                            mm.reconnect();
                        }
                    )
                )
                .add(new Ui.Button("lyricsflow.opt.reconnect", null, () -> Ui.tr("lyricsflow.button.reconnect"), "refresh", false, mm::reconnect))
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.automatic")));
        l.add(new Ui.Section("lyricsflow.section.spotify_exact"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Status(
                        () -> Ui.tr("lyricsflow.spotify.state." + SpotifyWeb.state()),
                        () -> {
                            String e = SpotifyWeb.error();
                            return "error".equals(SpotifyWeb.state()) && !e.isEmpty()
                                ? Ui.tr("lyricsflow.spotify.err." + e)
                                : Ui.tr("lyricsflow.spotify.redirect", "http://127.0.0.1:8789/callback");
                        },
                        () -> {
                            return switch (SpotifyWeb.state()) {
                                case "on" -> -11870592;
                                case "waiting" -> -11414;
                                case "error" -> -495247;
                                default -> -9541498;
                            };
                        }
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.spotify_dashboard",
                        "lyricsflow.opt.spotify_dashboard.desc",
                        () -> Ui.tr("lyricsflow.button.open"),
                        "music",
                        false,
                        () -> Util.getPlatform().openUri("https://developer.spotify.com/dashboard")
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.spotify_copy_redirect",
                        "lyricsflow.opt.spotify_copy_redirect.desc",
                        () -> Ui.tr("lyricsflow.button.copy"),
                        "copy",
                        false,
                        () -> {
                            Minecraft.getInstance().keyboardHandler.setClipboard("http://127.0.0.1:8789/callback");
                            note("lyricsflow.opt.spotify_copied");
                        }
                    )
                )
                .add(
                    new Ui.TextField(
                        "lyricsflow.opt.spotify_client",
                        "lyricsflow.opt.spotify_client.desc",
                        "lyricsflow.opt.spotify_client.hint",
                        SpotifyWeb::clientId,
                        SpotifyWeb::setClientId
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.spotify_login",
                        null,
                        () -> Ui.tr(SpotifyWeb.connected() ? "lyricsflow.button.disconnect" : "lyricsflow.button.connect"),
                        "refresh",
                        !SpotifyWeb.connected(),
                        () -> {
                            if (SpotifyWeb.connected()) {
                                SpotifyWeb.disconnect();
                            } else {
                                SpotifyWeb.login();
                            }
                        }
                    )
                )
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.spotify_exact")));
        l.add(new Ui.Section("lyricsflow.section.playback"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.sync_offset", -2000.0, 2000.0, 50.0, () -> c().syncOffsetMs, v -> c().syncOffsetMs = (int)Math.round(v), Pages::ms
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.refetch", "lyricsflow.opt.refetch.desc", () -> Ui.tr("lyricsflow.button.retry"), "refresh", false, mm::refetch
                    )
                )
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.sync_offset")));
    }

    private static void extra(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.extra_hud"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.hud_keys", "lyricsflow.opt.hud_keys.desc", () -> c().hudKeys, v -> c().hudKeys = v))
                .add(new Ui.Toggle("lyricsflow.opt.hud_cps", "lyricsflow.opt.hud_cps.desc", () -> c().hudCps, v -> c().hudCps = v))
                .add(new Ui.Toggle("lyricsflow.opt.hud_armor", "lyricsflow.opt.hud_armor.desc", () -> c().hudArmor, v -> {
                    c().hudArmor = v;
                    screen.rebuildSoon();
                }))
                .add(new Ui.Toggle("lyricsflow.opt.hud_player", "lyricsflow.opt.hud_player.desc", () -> c().hudPlayer, v -> {
                    c().hudPlayer = v;
                    screen.rebuildSoon();
                }))
        );
        if (c().hudArmor) {
            l.add(new Ui.Section("lyricsflow.section.armor"));
            l.add(
                new Ui.Card()
                    .add(new Ui.Toggle("lyricsflow.opt.armor_vertical", "lyricsflow.opt.armor_vertical.desc", () -> c().armorVertical, v -> c().armorVertical = v))
                    .add(new Ui.Toggle("lyricsflow.opt.armor_points", "lyricsflow.opt.armor_points.desc", () -> c().armorPoints, v -> c().armorPoints = v))
                    .add(new Ui.Toggle("lyricsflow.opt.armor_warn", "lyricsflow.opt.armor_warn.desc", () -> c().armorWarn, v -> c().armorWarn = v))
                    .add(new Ui.Slider("lyricsflow.opt.armor_box", 16.0, 32.0, 1.0, () -> c().armorBox, v -> c().armorBox = (int)Math.round(v), v -> (int)Math.round(v) + "px"))
                    .add(new Ui.Slider("lyricsflow.opt.armor_spacing", 0.0, 10.0, 1.0, () -> c().armorSpacing, v -> c().armorSpacing = (int)Math.round(v), v -> (int)Math.round(v) + "px"))
                    .add(new Ui.Slider("lyricsflow.opt.armor_x", -400.0, 400.0, 1.0, () -> c().armorX, v -> c().armorX = (int)Math.round(v), v -> String.valueOf((int)Math.round(v))))
                    .add(new Ui.Slider("lyricsflow.opt.armor_y", -300.0, 0.0, 1.0, () -> c().armorY, v -> c().armorY = (int)Math.round(v), v -> String.valueOf((int)Math.round(v))))
            );
        }
        if (c().hudPlayer) {
            l.add(
                new Ui.Card()
                    .add(
                        new Ui.Toggle(
                            "lyricsflow.opt.hud_player_lyrics",
                            "lyricsflow.opt.hud_player_lyrics.desc",
                            () -> c().hudPlayerLyrics,
                            v -> c().hudPlayerLyrics = v
                        )
                    )
            );
        }

        l.add(new Ui.Section("lyricsflow.section.extra_look"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.hud_color",
                        "lyricsflow.opt.hud_color.desc",
                        new String[]{"lyricsflow.hud_color.font", "lyricsflow.hud_color.cover"},
                        () -> c().hudColorMode,
                        i -> c().hudColorMode = i
                    )
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.hud_style",
                        "lyricsflow.opt.hud_style.desc",
                        new String[]{"lyricsflow.hud_style.round", "lyricsflow.hud_style.minecraft"},
                        () -> c().hudRound ? 0 : 1,
                        i -> c().hudRound = i == 0
                    )
                )
                .add(new Ui.Chips("lyricsflow.opt.menu_theme", "lyricsflow.opt.menu_theme.desc", MenuFx.KEYS, () -> c().menuTheme, i -> {
                    c().menuTheme = i;
                    if (i != 0) {
                        c().menuColor = 0;
                        c().accentColor = 0;
                    }

                    Ui.refreshPalette();
                    MenuFx.opened();
                    screen.rebuildSoon();
                }).dots(new int[]{-7709441, MenuFx.tint(1), MenuFx.tint(2), MenuFx.tint(3), MenuFx.tint(4)}))
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.menu_anim",
                        "lyricsflow.opt.menu_anim.desc",
                        new String[]{"lyricsflow.menuanim.slide", "lyricsflow.menuanim.pop", "lyricsflow.menuanim.fade"},
                        () -> c().menuOpenAnim,
                        i -> {
                            c().menuOpenAnim = i;
                            MenuFx.opened();
                        }
                    )
                )
                .add(new Ui.Toggle("lyricsflow.opt.menu_fx", "lyricsflow.opt.menu_fx.desc", () -> c().menuFx, v -> c().menuFx = v))
                .add(new Ui.Toggle("lyricsflow.opt.menu_click_fx", "lyricsflow.opt.menu_click_fx.desc", () -> c().menuClickFx, v -> c().menuClickFx = v))
                .add(new Ui.Colors("lyricsflow.opt.menu_color", "lyricsflow.opt.menu_color.desc", () -> c().menuColor, v -> {
                    c().menuColor = v;
                    c().accentColor = 0;
                    Ui.refreshPalette();
                }))
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.hud_move",
                        "lyricsflow.opt.hud_move.desc",
                        () -> Ui.tr("lyricsflow.button.open"),
                        "move",
                        true,
                        () -> Minecraft.getInstance().setScreen(new HudEditorScreen(screen))
                    )
                )
                .add(new Ui.Button("lyricsflow.opt.hud_reset", null, () -> Ui.tr("lyricsflow.button.reset"), "refresh", false, () -> {
                    ExtraHud.resetPositions();
                    ConfigManager.save();
                }))
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.hud_chat")));
        l.add(new Ui.Section("lyricsflow.section.hotbar"));
        Ui.Card hb = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.custom_hotbar", "lyricsflow.opt.custom_hotbar.desc", () -> c().customHotbar, v -> {
            c().customHotbar = v;
            screen.rebuildSoon();
        }));
        if (c().customHotbar) {
            hb.add(new Ui.Colors("lyricsflow.opt.hotbar_color", "lyricsflow.opt.hotbar_color.desc", () -> c().hotbarColor, v -> c().hotbarColor = v))
                .add(
                    new Ui.Colors(
                        "lyricsflow.opt.hotbar_bar_color", "lyricsflow.opt.hotbar_bar_color.desc", () -> c().hotbarBarColor, v -> c().hotbarBarColor = v
                    )
                );
        }

        l.add(hb);
        l.add(new Ui.Section("lyricsflow.section.crosshair"));
        Ui.Card cross = new Ui.Card()
            .add(new Ui.Toggle("lyricsflow.opt.custom_crosshair", "lyricsflow.opt.custom_crosshair.desc", () -> c().customCrosshair, v -> {
                c().customCrosshair = v;
                screen.rebuildSoon();
            }));
        if (c().customCrosshair) {
            cross.add(
                    new Ui.Choice(
                        "lyricsflow.opt.crosshair_style",
                        "lyricsflow.opt.crosshair_style.desc",
                        new String[]{
                            "lyricsflow.crosshair.cross",
                            "lyricsflow.crosshair.dot",
                            "lyricsflow.crosshair.cross_dot",
                            "lyricsflow.crosshair.t",
                            "lyricsflow.crosshair.x",
                            "lyricsflow.crosshair.square",
                            "lyricsflow.crosshair.circle"
                        },
                        () -> c().crosshairStyle,
                        i -> c().crosshairStyle = i
                    )
                )
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.crosshair_size", 1.0, 20.0, 1.0, () -> c().crosshairSize, v -> c().crosshairSize = (int)Math.round(v), Pages::px
                    )
                )
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.crosshair_thickness",
                        1.0,
                        8.0,
                        1.0,
                        () -> c().crosshairThickness,
                        v -> c().crosshairThickness = (int)Math.round(v),
                        Pages::px
                    )
                )
                .add(
                    new Ui.Slider("lyricsflow.opt.crosshair_gap", 0.0, 12.0, 1.0, () -> c().crosshairGap, v -> c().crosshairGap = (int)Math.round(v), Pages::px)
                )
                .add(new Ui.Toggle("lyricsflow.opt.crosshair_dot", "lyricsflow.opt.crosshair_dot.desc", () -> c().crosshairDot, v -> c().crosshairDot = v))
                .add(
                    new Ui.Toggle(
                        "lyricsflow.opt.crosshair_outline", "lyricsflow.opt.crosshair_outline.desc", () -> c().crosshairOutline, v -> c().crosshairOutline = v
                    )
                )
                .add(
                    new Ui.Toggle(
                        "lyricsflow.opt.crosshair_rainbow", "lyricsflow.opt.crosshair_rainbow.desc", () -> c().crosshairRainbow, v -> c().crosshairRainbow = v
                    )
                )
                .add(
                    new Ui.Colors(
                        "lyricsflow.opt.crosshair_color", "lyricsflow.opt.crosshair_color.desc", () -> c().crosshairColor, v -> c().crosshairColor = v
                    )
                );
        }

        l.add(cross);
    }

    private static String[] keys(String prefix, String[] ids) {
        String[] out = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            out[i] = prefix + ids[i];
        }

        return out;
    }

    /** Silah inceleme ve Creamkeys (Anubis'ten). */
    private static String ratio(double v) {
        String name = "";
        for (int i = 0; i < dev.lyricsflow.fx.View.RATIO.length; i++) {
            if (Math.abs(dev.lyricsflow.fx.View.RATIO[i] - v) < 0.006) {
                name = "  (" + dev.lyricsflow.fx.View.ASPECTS[i].replace('_', ':') + ")";
            }
        }

        return String.format(Locale.ROOT, "%.2f", v) + name;
    }

    private static String times(double v) {
        return String.format(Locale.ROOT, "%.1fx", v);
    }

    private static String deg(double v) {
        return Math.round(v) + "°";
    }

    private static String offset(double v) {
        return String.format(Locale.ROOT, "%+.2f", v);
    }

    /** Görüş: FOV, görüntü oranı, el ve eşya ayarları. */
    private static final int[] FOV_PRESETS = {70, 80, 90, 100, 110, 120};

    private static void view(List<Ui.Widget> l, LyricsFlowScreen screen) {
        if (MenuCamera.active()) {
            l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.view_menu")));
        }

        l.add(new Ui.Section("lyricsflow.section.view_quick"));
        l.add(new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.quick_adjust", "lyricsflow.opt.quick_adjust.desc", () -> c().quickAdjust, v -> c().quickAdjust = v)).add(new Ui.KeyBind("key.lyricsflow.quick_adjust", null, Keys.quickAdjust)));
        l.add(new Ui.Section("lyricsflow.section.freelook"));
        Ui.Card free = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.freelook", "lyricsflow.opt.freelook.desc", () -> c().freelookOn, v -> {
            c().freelookOn = v;
            screen.rebuildSoon();
        }));
        if (c().freelookOn) {
            free.add(new Ui.KeyBind("key.lyricsflow.freelook", null, Keys.freelook))
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.freelook_mode",
                        "lyricsflow.opt.freelook_mode.desc",
                        new String[]{"lyricsflow.freelook.mode.hold", "lyricsflow.freelook.mode.toggle"},
                        () -> c().freelookMode,
                        i -> c().freelookMode = i
                    )
                )
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.freelook_view",
                        "lyricsflow.opt.freelook_view.desc",
                        keys("lyricsflow.freelook.view.", dev.lyricsflow.fx.Freelook.VIEWS),
                        () -> c().freelookView,
                        i -> c().freelookView = i
                    )
                );
        }

        l.add(free);
        l.add(new Ui.Section("lyricsflow.section.view_fov"));
        Ui.Card fov = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.fov", "lyricsflow.opt.fov.desc", () -> c().fovOn, v -> {
            c().fovOn = v;
            if (v && c().fov == 90 && Minecraft.getInstance().options.fov().get() != 90) {
                c().fov = Minecraft.getInstance().options.fov().get();
            }

            screen.rebuildSoon();
        }));
        if (c().fovOn) {
            String[] presets = new String[FOV_PRESETS.length];
            for (int i = 0; i < presets.length; i++) {
                presets[i] = FOV_PRESETS[i] + "°";
            }

            fov.add(new Ui.Chips("lyricsflow.opt.fov_preset", null, presets, () -> {
                for (int i = 0; i < FOV_PRESETS.length; i++) {
                    if (FOV_PRESETS[i] == c().fov) {
                        return i;
                    }
                }

                return -1;
            }, i -> {
                c().fov = FOV_PRESETS[i];
                Ui.save();
            }));
            fov.add(new Ui.Slider("lyricsflow.opt.fov_value", 30.0, 150.0, 1.0, () -> c().fov, v -> c().fov = (int)Math.round(v), Pages::deg).def(Minecraft.getInstance().options.fov().get()));
        }

        fov.add(new Ui.Toggle("lyricsflow.opt.hand_fov", "lyricsflow.opt.hand_fov.desc", () -> c().handFovOn, v -> {
            c().handFovOn = v;
            screen.rebuildSoon();
        }));
        if (c().handFovOn) {
            fov.add(new Ui.Slider("lyricsflow.opt.hand_fov_value", 30.0, 130.0, 1.0, () -> c().handFov, v -> c().handFov = (int)Math.round(v), Pages::deg).def(70.0));
        }

        l.add(fov);
        l.add(new Ui.Section("lyricsflow.section.view_aspect"));
        dev.lyricsflow.fx.View.aspect(1.0F);
        Ui.Card ratio = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.aspect", "lyricsflow.opt.aspect.desc", () -> c().aspectOn, v -> {
            c().aspectOn = v;
            screen.rebuildSoon();
        }));
        if (c().aspectOn) {
            ratio.add(
                    new Ui.Slider(
                            "lyricsflow.opt.aspect_value",
                            dev.lyricsflow.fx.View.ASPECT_MIN,
                            dev.lyricsflow.fx.View.ASPECT_MAX,
                            0.01,
                            () -> c().aspectRatio,
                            v -> c().aspectRatio = (float)v,
                            Pages::ratio
                        )
                        .def(1.33)
                )
                .add(new Ui.Chips("lyricsflow.opt.aspect_preset", null, keys("lyricsflow.aspect.", dev.lyricsflow.fx.View.ASPECTS), () -> {
                    for (int i = 0; i < dev.lyricsflow.fx.View.RATIO.length; i++) {
                        if (Math.abs(dev.lyricsflow.fx.View.RATIO[i] - c().aspectRatio) < 0.006F) {
                            return i;
                        }
                    }

                    return -1;
                }, i -> {
                    c().aspectRatio = dev.lyricsflow.fx.View.RATIO[i];
                    Ui.save();
                }))
                .add(new Ui.Toggle("lyricsflow.opt.aspect_hands", "lyricsflow.opt.aspect_hands.desc", () -> c().aspectHands, v -> c().aspectHands = v))
                .add(new Ui.KeyBind("key.lyricsflow.aspect_up", null, Keys.aspectUp))
                .add(new Ui.KeyBind("key.lyricsflow.aspect_down", null, Keys.aspectDown));
        }

        l.add(ratio);
        l.add(new Ui.Section("lyricsflow.section.view_zoom"));
        Ui.Card zoom = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.zoom", "lyricsflow.opt.zoom.desc", () -> c().zoomOn, v -> {
            c().zoomOn = v;
            screen.rebuildSoon();
        }));
        if (c().zoomOn) {
            zoom.add(new Ui.KeyBind("key.lyricsflow.zoom", null, Keys.zoom))
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.zoom_mode",
                        null,
                        new String[]{"lyricsflow.freelook.mode.hold", "lyricsflow.freelook.mode.toggle"},
                        () -> c().zoomMode,
                        i -> c().zoomMode = i
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.zoom_level", 1.5, 15.0, 0.5, () -> c().zoomLevel, v -> c().zoomLevel = (float)v, Pages::times).def(4.0))
                .add(new Ui.Toggle("lyricsflow.opt.zoom_scroll", "lyricsflow.opt.zoom_scroll.desc", () -> c().zoomScroll, v -> c().zoomScroll = v))
                .add(new Ui.Toggle("lyricsflow.opt.zoom_smooth", "lyricsflow.opt.zoom_smooth.desc", () -> c().zoomSmooth, v -> c().zoomSmooth = v))
                .add(new Ui.Toggle("lyricsflow.opt.zoom_sens", "lyricsflow.opt.zoom_sens.desc", () -> c().zoomSens, v -> c().zoomSens = v))
                .add(new Ui.Toggle("lyricsflow.opt.zoom_cinematic", "lyricsflow.opt.zoom_cinematic.desc", () -> c().zoomCinematic, v -> c().zoomCinematic = v));
        }

        l.add(zoom);
        l.add(new Ui.Section("lyricsflow.section.view_hands"));
        Ui.Card vm = new Ui.Card()
            .add(new Ui.Slider("lyricsflow.opt.vm_scale_right", 0.1, 2.0, 0.05, () -> c().vmScaleRight, v -> c().vmScaleRight = (float)v, Pages::pct).def(1.0))
            .add(new Ui.Slider("lyricsflow.opt.vm_scale_left", 0.1, 2.0, 0.05, () -> c().vmScaleLeft, v -> c().vmScaleLeft = (float)v, Pages::pct).def(1.0))
            .add(new Ui.Toggle("lyricsflow.opt.viewmodel", "lyricsflow.opt.viewmodel.desc", () -> c().viewmodelOn, v -> {
                c().viewmodelOn = v;
                screen.rebuildSoon();
            }));
        if (c().viewmodelOn) {
            vm.add(new Ui.Slider("lyricsflow.opt.vm_x", -1.0, 1.0, 0.02, () -> c().vmX, v -> c().vmX = (float)v, Pages::offset).def(0.0))
                .add(new Ui.Slider("lyricsflow.opt.vm_y", -1.0, 1.0, 0.02, () -> c().vmY, v -> c().vmY = (float)v, Pages::offset).def(0.0))
                .add(new Ui.Slider("lyricsflow.opt.vm_z", -1.0, 1.0, 0.02, () -> c().vmZ, v -> c().vmZ = (float)v, Pages::offset).def(0.0))
                .add(new Ui.Slider("lyricsflow.opt.vm_rot_x", -180.0, 180.0, 1.0, () -> c().vmRotX, v -> c().vmRotX = (float)v, Pages::deg).def(0.0))
                .add(new Ui.Slider("lyricsflow.opt.vm_rot_y", -180.0, 180.0, 1.0, () -> c().vmRotY, v -> c().vmRotY = (float)v, Pages::deg).def(0.0))
                .add(new Ui.Slider("lyricsflow.opt.vm_rot_z", -180.0, 180.0, 1.0, () -> c().vmRotZ, v -> c().vmRotZ = (float)v, Pages::deg).def(0.0))
                .add(new Ui.Toggle("lyricsflow.opt.vm_no_equip", "lyricsflow.opt.vm_no_equip.desc", () -> c().vmNoEquip, v -> c().vmNoEquip = v))
                .add(new Ui.Toggle("lyricsflow.opt.vm_hide_arm", "lyricsflow.opt.vm_hide_arm.desc", () -> c().vmHideArm, v -> c().vmHideArm = v));
        }

        vm.add(new Ui.Button("lyricsflow.opt.vm_reset", null, () -> Ui.tr("lyricsflow.opt.vm_reset.button"), "refresh", false, () -> {
            dev.lyricsflow.fx.View.reset();
            Ui.save();
            screen.rebuildSoon();
        }));
        l.add(vm);
        visuals(l, screen);
    }

    /** Görsel: ışık, ateş, totem. */
    private static void visuals(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.visual_light"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.fullbright", "lyricsflow.opt.fullbright.desc", () -> c().fullBright, v -> c().fullBright = v))
                .add(new Ui.Toggle("lyricsflow.opt.no_hurt_cam", "lyricsflow.opt.no_hurt_cam.desc", () -> c().noHurtCam, v -> c().noHurtCam = v))
        );
        l.add(new Ui.Section("lyricsflow.section.visual_fire"));
        Ui.Card fire = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.low_fire", "lyricsflow.opt.low_fire.desc", () -> c().lowFire, v -> {
            c().lowFire = v;
            dev.lyricsflow.fx.Visuals.fireChanged();
            screen.rebuildSoon();
        }));
        if (c().lowFire) {
            fire.add(new Ui.Slider("lyricsflow.opt.low_fire_amount", 0.0, 1.0, 0.05, () -> c().lowFireAmount, v -> {
                c().lowFireAmount = (float)v;
                dev.lyricsflow.fx.Visuals.fireChanged();
            }, Pages::pct).def(0.5));
        }

        fire.add(
            new Ui.Colors("lyricsflow.opt.fire_color", "lyricsflow.opt.fire_color.desc", () -> c().fireColor, v -> {
                c().fireColor = v;
                dev.lyricsflow.fx.Visuals.fireColorChanged();
            }, dev.lyricsflow.fx.Visuals.FIRE_COLORS, true).noneDot()
        );
        l.add(fire);
        l.add(new Ui.Section("lyricsflow.section.visual_totem"));
        Ui.Card totem = new Ui.Card()
            .add(new Ui.Slider("lyricsflow.opt.totem_scale", 0.0, 1.5, 0.05, () -> c().totemScale, v -> c().totemScale = (float)v, Pages::pct).def(1.0))
            .add(new Ui.Chips("lyricsflow.opt.totem_style", "lyricsflow.opt.totem_style.desc", keys("lyricsflow.totem.style.", dev.lyricsflow.fx.Visuals.TOTEM_STYLES), () -> c().totemStyle, i -> {
                c().totemStyle = i;
                screen.rebuildSoon();
            }));
        if (c().totemStyle == dev.lyricsflow.fx.Visuals.STYLE_COLOR) {
            totem.add(new Ui.Colors("lyricsflow.opt.totem_color", null, () -> c().totemColor, v -> c().totemColor = v, dev.lyricsflow.render.Themes.SINGLE, false));
        }

        if (c().totemStyle != dev.lyricsflow.fx.Visuals.STYLE_NONE) {
            totem.add(new Ui.Slider("lyricsflow.opt.totem_amount", 0.25, 3.0, 0.25, () -> c().totemAmount, v -> c().totemAmount = (float)v, Pages::pct).def(1.0));
        }

        l.add(totem);
        l.add(new Ui.Section("lyricsflow.section.visual_weather"));
        Ui.Card weather = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.hide_rain", "lyricsflow.opt.hide_rain.desc", () -> c().hideRain, v -> {
            c().hideRain = v;
            screen.rebuildSoon();
        }));
        if (!c().hideRain) {
            weather.add(new Ui.Colors("lyricsflow.opt.rain_color", "lyricsflow.opt.rain_color.desc", () -> c().rainColor, v -> c().rainColor = v, dev.lyricsflow.fx.Visuals.RAIN_COLORS, true).noneDot())
                .add(new Ui.Toggle("lyricsflow.opt.realistic_rain", "lyricsflow.opt.realistic_rain.desc", () -> c().realisticRain, v -> c().realisticRain = v));
        }

        l.add(weather);
    }

    /** Silah inceleme (Kozmetik sekmesinde). */
    private static void inspect(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.inspect"));
        Ui.Card inspect = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.inspect", "lyricsflow.opt.inspect.desc", () -> c().inspectOn, v -> {
            c().inspectOn = v;
            screen.rebuildSoon();
        }));
        if (c().inspectOn) {
            inspect.add(new Ui.KeyBind("key.lyricsflow.inspect", null, Keys.inspect))
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.inspect_style",
                        "lyricsflow.opt.inspect_style.desc",
                        keys("lyricsflow.inspect.", dev.lyricsflow.fx.Inspect.STYLES),
                        () -> c().inspectStyle,
                        i -> c().inspectStyle = i
                    )
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.inspect_hands",
                        null,
                        new String[]{"lyricsflow.inspect.hand.main", "lyricsflow.inspect.hand.off", "lyricsflow.inspect.hand.both"},
                        () -> c().inspectHands,
                        i -> c().inspectHands = i
                    )
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.opt.inspect_play",
                        "lyricsflow.opt.inspect_play.desc",
                        new String[]{"lyricsflow.inspect.play.once", "lyricsflow.inspect.play.loop"},
                        () -> c().inspectPlay,
                        i -> c().inspectPlay = i
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.inspect_speed", 0.4, 2.5, 0.1, () -> c().inspectSpeed, v -> c().inspectSpeed = (float)v, Pages::mult).def(1.0))
                .add(new Ui.Slider("lyricsflow.opt.inspect_size", 0.5, 1.6, 0.05, () -> c().inspectSize, v -> c().inspectSize = (float)v, Pages::mult).def(1.0))
                .add(new Ui.Button("lyricsflow.opt.inspect_try", "lyricsflow.opt.inspect_try.desc", () -> Ui.tr("lyricsflow.opt.inspect_try.button"), "play", true, () -> {
                    Ui.save();
                    dev.lyricsflow.fx.Inspect.tryNow();
                    screen.onClose();
                }));
        }

        l.add(inspect);
    }

    /** Creamkeys tuş sesleri (Ekstra sekmesinde). */
    private static void creamKeys(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.creamkeys"));
        Ui.Card keys = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.creamkeys", "lyricsflow.opt.creamkeys.desc", () -> c().keysSoundOn, v -> {
            c().keysSoundOn = v;
            screen.rebuildSoon();
        }));
        if (c().keysSoundOn) {
            keys.add(
                    new Ui.Chips(
                        "lyricsflow.opt.creamkeys_sound",
                        "lyricsflow.opt.creamkeys_sound.desc",
                        keys("lyricsflow.keys.", dev.lyricsflow.fx.CreamKeys.PROFILES),
                        () -> c().keysSound,
                        i -> {
                            c().keysSound = i;
                            dev.lyricsflow.fx.CreamKeys.key(65 + i, 1);
                        }
                    )
                )
                .add(new Ui.Slider("lyricsflow.opt.creamkeys_volume", 0.0, 1.0, 0.05, () -> c().keysVolume, v -> c().keysVolume = (float)v, Pages::pct))
                .add(new Ui.Toggle("lyricsflow.opt.creamkeys_keyboard", null, () -> c().keysKeyboard, v -> c().keysKeyboard = v))
                .add(new Ui.Toggle("lyricsflow.opt.creamkeys_mouse", null, () -> c().keysMouse, v -> c().keysMouse = v))
                .add(new Ui.Toggle("lyricsflow.opt.creamkeys_release", "lyricsflow.opt.creamkeys_release.desc", () -> c().keysRelease, v -> c().keysRelease = v));
        }

        l.add(keys);
    }

    /** Emote adları: barfiks + menüdeki gösteri hareketleri. */
    private static String[] emoteNames() {
        String[] ids = dev.lyricsflow.fx.Emotes.IDS;
        String[] out = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            out[i] = "muscleup".equals(ids[i]) ? "lyricsflow.emote.muscleup" : "lyricsflow.ui.show." + ids[i];
        }

        return out;
    }

    /** Peri, prizma aurası ve zırhı gizle (Anubis Titans'tan). */
    private static void companions(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.emote"));
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.emote")));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.opt.emote_on", "lyricsflow.opt.emote_on.desc", () -> c().emoteOn, v -> c().emoteOn = v))
                .add(new Ui.KeyBind("key.lyricsflow.emote", null, Keys.emote))
                .add(new Ui.Chips("lyricsflow.opt.emote_pick", null, emoteNames(), () -> Math.floorMod(c().emoteId, dev.lyricsflow.fx.Emotes.IDS.length), i -> c().emoteId = i))
                .add(
                    new Ui.Chips(
                        "lyricsflow.opt.emote_camera",
                        null,
                        new String[]{"lyricsflow.emote.camera.front", "lyricsflow.emote.camera.back", "lyricsflow.emote.camera.keep"},
                        () -> c().emoteCamera,
                        i -> c().emoteCamera = i
                    )
                )
                .add(new Ui.Button("lyricsflow.opt.emote_try", "lyricsflow.opt.emote_try.desc", () -> Ui.tr("lyricsflow.opt.inspect_try.button"), "play", true, () -> {
                    Ui.save();
                    dev.lyricsflow.fx.Emotes.tryNow();
                    screen.onClose();
                }))
        );
        l.add(new Ui.Section("lyricsflow.section.fairy"));
        Ui.Card fairy = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.fairy", "lyricsflow.opt.fairy.desc", () -> c().fairyOn, v -> {
            c().fairyOn = v;
            screen.rebuildSoon();
        }));
        if (c().fairyOn) {
            fairy.add(new Ui.Slider("lyricsflow.opt.fairy_size", 0.15, 0.7, 0.05, () -> c().fairySize, v -> c().fairySize = (float)v, Pages::mult))
                .add(new Ui.Toggle("lyricsflow.opt.fairy_sparkles", null, () -> c().fairySparkles, v -> c().fairySparkles = v))
                .add(new Ui.Toggle("lyricsflow.opt.fairy_tricks", "lyricsflow.opt.fairy_tricks.desc", () -> c().fairyTricks, v -> c().fairyTricks = v));
        }

        l.add(fairy);
        l.add(new Ui.Section("lyricsflow.section.prism"));
        Ui.Card prism = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.prism", "lyricsflow.opt.prism.desc", () -> c().prismOn, v -> {
            c().prismOn = v;
            screen.rebuildSoon();
        }));
        if (c().prismOn) {
            prism.add(
                new Ui.Chips(
                    "lyricsflow.opt.prism_style",
                    "lyricsflow.opt.prism_style.desc",
                    keys("lyricsflow.prism.", dev.lyricsflow.fx.Prism.STYLES),
                    () -> c().prismStyle,
                    i -> {
                        c().prismStyle = i;
                        screen.rebuildSoon();
                    }
                )
            );
            int st = c().prismStyle;
            if (st == 14 || st == 15 || st == 16) {
                prism.add(new Ui.Colors("lyricsflow.opt.prism_color_a", null, () -> c().prismColorA, v -> c().prismColorA = v));
                if (st != 16) {
                    prism.add(new Ui.Colors("lyricsflow.opt.prism_color_b", null, () -> c().prismColorB, v -> c().prismColorB = v));
                }
            }

            prism.add(new Ui.Slider("lyricsflow.opt.prism_speed", 0.0, 3.0, 0.1, () -> c().prismSpeed, v -> c().prismSpeed = (float)v, Pages::mult))
                .add(new Ui.Slider("lyricsflow.opt.prism_brightness", 0.2, 1.5, 0.05, () -> c().prismBrightness, v -> c().prismBrightness = (float)v, Pages::pct))
                .add(new Ui.Slider("lyricsflow.opt.prism_strength", 0.2, 1.0, 0.05, () -> c().prismStrength, v -> c().prismStrength = (float)v, Pages::pct))
                .add(new Ui.Slider("lyricsflow.opt.prism_glow", 0.0, 1.0, 0.05, () -> c().prismGlow, v -> c().prismGlow = (float)v, Pages::pct))
                .add(new Ui.Toggle("lyricsflow.opt.prism_body", "lyricsflow.opt.prism_body.desc", () -> c().prismBody, v -> c().prismBody = v));
        }

        l.add(prism);
        l.add(new Ui.Section("lyricsflow.section.noarmor"));
        Ui.Card armor = new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.noarmor", "lyricsflow.opt.noarmor.desc", () -> c().noArmor, v -> {
            c().noArmor = v;
            screen.rebuildSoon();
        }));
        if (c().noArmor) {
            armor.add(new Ui.Toggle("lyricsflow.opt.noarmor_elytra", "lyricsflow.opt.noarmor_elytra.desc", () -> c().noArmorElytra, v -> c().noArmorElytra = v));
        }

        l.add(armor);
    }

    private static void keys(List<Ui.Widget> l) {
        l.add(new Ui.Section("lyricsflow.section.keys"));
        l.add(
            new Ui.Card()
                .add(new Ui.KeyBind("key.lyricsflow.menu", null, Keys.openMenu))
                .add(new Ui.KeyBind("key.lyricsflow.player", null, Keys.openPlayer))
                .add(new Ui.KeyBind("key.lyricsflow.onoff", "lyricsflow.opt.toggle_key.desc", Keys.toggle))
                .add(new Ui.KeyBind("key.lyricsflow.capes", null, Keys.capes))
                .add(new Ui.KeyBind("key.lyricsflow.inspect", null, Keys.inspect))
                .add(new Ui.KeyBind("key.lyricsflow.quick_adjust", null, Keys.quickAdjust))
                .add(new Ui.KeyBind("key.lyricsflow.freelook", null, Keys.freelook))
                .add(new Ui.KeyBind("key.lyricsflow.zoom", null, Keys.zoom))
                .add(new Ui.KeyBind("key.lyricsflow.aspect_up", null, Keys.aspectUp))
                .add(new Ui.KeyBind("key.lyricsflow.aspect_down", null, Keys.aspectDown))
                .add(new Ui.KeyBind("key.lyricsflow.emote", null, Keys.emote))
                .add(new Ui.Toggle("lyricsflow.opt.media_keys", "lyricsflow.opt.media_keys.desc", () -> c().mediaKeys, v -> c().mediaKeys = v))
                .add(new Ui.KeyBind("key.lyricsflow.play_pause", null, Keys.playPause))
                .add(new Ui.KeyBind("key.lyricsflow.next", null, Keys.next))
                .add(new Ui.KeyBind("key.lyricsflow.previous", null, Keys.previous))
                .add(new Ui.KeyBind("key.lyricsflow.earlier", null, Keys.lyricsEarlier))
                .add(new Ui.KeyBind("key.lyricsflow.later", null, Keys.lyricsLater))
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.keys")));
        l.add(new Ui.Section("lyricsflow.section.menu_size"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Slider(
                            "lyricsflow.opt.menu_scale",
                            LyricsFlowScreen.SCALE_MIN,
                            LyricsFlowScreen.SCALE_MAX,
                            0.05,
                            () -> c().menuScale,
                            v -> c().menuScale = (float)v,
                            Pages::pct
                        )
                        .def(1.15)
                )
        );
        l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.menu_scale")));
        l.add(new Ui.Section("lyricsflow.section.sounds"));
        l.add(new Ui.Card().add(new Ui.Toggle("lyricsflow.opt.ui_sounds", "lyricsflow.opt.ui_sounds.desc", () -> c().uiSounds, v -> c().uiSounds = v)));
    }

    private static void saved(List<Ui.Widget> l, LyricsFlowScreen screen) {
        MediaManager mm = MediaManager.get();
        l.add(new Ui.Section("lyricsflow.section.timing"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Slider(
                        "lyricsflow.opt.sync_offset", -2000.0, 2000.0, 50.0, () -> c().syncOffsetMs, v -> c().syncOffsetMs = (int)Math.round(v), Pages::ms
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.clear_song_offsets",
                        "lyricsflow.opt.clear_song_offsets.desc",
                        () -> Ui.tr("lyricsflow.button.clear_n", c().songOffsets.size()),
                        "trash",
                        false,
                        () -> {
                            c().songOffsets.clear();
                            ConfigManager.save();
                            screen.rebuildSoon();
                        }
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.refetch", "lyricsflow.opt.refetch.desc", () -> Ui.tr("lyricsflow.button.retry"), "refresh", false, mm::refetch
                    )
                )
                .add(new Ui.Button("lyricsflow.opt.reconnect", null, () -> Ui.tr("lyricsflow.button.reconnect"), "refresh", false, mm::reconnect))
        );
        l.add(new Ui.Section("lyricsflow.section.profiles"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.save_profile", "lyricsflow.opt.save_profile.desc", () -> Ui.tr("lyricsflow.button.save"), "download", true, () -> {
                            c().profiles.put(freeName("lyricsflow.profile.name"), ConfigManager.snapshot());
                            ConfigManager.save();
                            screen.rebuildSoon();
                        }
                    )
                )
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.paste_profile", "lyricsflow.opt.paste_profile.desc", () -> Ui.tr("lyricsflow.button.paste"), "paste", false, () -> {
                            String json = ConfigManager.importCode(Minecraft.getInstance().keyboardHandler.getClipboard());
                            if (json == null) {
                                pasteStatus = Ui.tr("lyricsflow.profile.paste_bad");
                                UiSounds.play(UiSounds.TOGGLE_OFF, 0.8F);
                            } else {
                                String namex = freeName("lyricsflow.profile.pasted");
                                c().profiles.put(namex, json);
                                ConfigManager.save();
                                pasteStatus = Ui.tr("lyricsflow.profile.paste_ok", namex);
                                UiSounds.play(UiSounds.TOGGLE_ON, 1.1F);
                            }

                            screen.rebuildSoon();
                        }
                    )
                )
        );
        if (pasteStatus != null) {
            String ps = pasteStatus;
            l.add(new Ui.Info(() -> ps));
        }

        if (c().profiles.isEmpty()) {
            l.add(new Ui.Info(() -> Ui.tr("lyricsflow.info.no_profiles")));
        } else {
            for (Entry<String, String> e : new ArrayList<>(c().profiles.entrySet())) {
                String[] name = new String[]{e.getKey()};
                String[] draft = new String[]{e.getKey()};
                Ui.Card card = new Ui.Card();
                card.add(new Ui.TextField("lyricsflow.opt.profile_name", null, "lyricsflow.profile.name_hint", () -> draft[0], v -> {
                    draft[0] = v;
                    String nn = v.trim();
                    if (!nn.isEmpty() && !nn.equals(name[0]) && !c().profiles.containsKey(nn)) {
                        renameProfile(name[0], nn);
                        name[0] = nn;
                    }
                }));
                card.add(new Ui.Button("lyricsflow.opt.load_profile", null, () -> Ui.tr("lyricsflow.button.load"), "check", true, () -> {
                    ConfigManager.applySnapshot(c().profiles.get(name[0]));
                    WorldLyrics.clear();
                    screen.rebuildSoon();
                }));
                card.add(
                    new Ui.Button(
                        "lyricsflow.opt.copy_profile", "lyricsflow.opt.copy_profile.desc", () -> Ui.tr("lyricsflow.button.copy"), "copy", false, () -> {
                            String json = c().profiles.get(name[0]);
                            if (json != null) {
                                Minecraft.getInstance().keyboardHandler.setClipboard(ConfigManager.exportCode(json));
                                pasteStatus = Ui.tr("lyricsflow.profile.copied", name[0]);
                                screen.rebuildSoon();
                            }
                        }
                    )
                );
                card.add(new Ui.Button("lyricsflow.opt.delete_profile", null, () -> Ui.tr("lyricsflow.button.delete"), "trash", false, () -> {
                    c().profiles.remove(name[0]);
                    ConfigManager.save();
                    screen.rebuildSoon();
                }));
                l.add(card);
                l.add(new Ui.Spacer(4.0F));
            }
        }

        l.add(new Ui.Section("lyricsflow.section.reset"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Button(
                        "lyricsflow.opt.reset_all", "lyricsflow.opt.reset_all.desc", () -> Ui.tr("lyricsflow.button.reset"), "refresh", false, () -> {
                            if (c().fpsBoost) {
                                FpsBoost.apply(false);
                            }

                            ConfigManager.reset();
                            Core.resetConfig();
                            SkyImage.reload();
                            AutoPerf.reset();
                            WorldLyrics.clear();
                            Fonts.clearCaches();
                            dev.lyricsflow.app.hud.Gfx.clearWidths();
                            Ui.syncFont();
                            note("lyricsflow.opt.reset_all.done");
                            screen.rebuildSoon();
                        }
                    )
                )
        );
    }

    private static String freeName(String key) {
        int n = c().profiles.size() + 1;
        String name = Ui.tr(key, n);

        while (c().profiles.containsKey(name)) {
            name = Ui.tr(key, ++n);
        }

        return name;
    }

    private static void renameProfile(String from, String to) {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();

        for (Entry<String, String> e : c().profiles.entrySet()) {
            m.put(e.getKey().equals(from) ? to : e.getKey(), e.getValue());
        }

        c().profiles.clear();
        c().profiles.putAll(m);
        ConfigManager.save();
    }

    private static void perf(List<Ui.Widget> l, LyricsFlowScreen screen) {
        l.add(new Ui.Section("lyricsflow.section.perf_now"));
        l.add(
            new Ui.Card()
                .add(
                    new Ui.Custom(
                        w -> 50.0F,
                        (g, x, y, w, h, mx, my, a) -> {
                            String num = Integer.toString(AutoPerf.fps());
                            Gfx.text(g, num, Ui.FB, x + 4.0F, y + 9.0F, 22.0F, Col.alpha(-856070, a));
                            Gfx.text(g, "FPS", Ui.F, x + 4.0F + Gfx.textWidth(num, Ui.FB, 22.0F) + 6.0F, y + 24.0F, 8.0F, Col.alpha(-6515020, a));
                            int lv = AutoPerf.level();
                            String st = !c().autoPerf
                                ? Ui.tr("lyricsflow.perf.auto_off")
                                : (lv == 0 ? Ui.tr("lyricsflow.perf.auto_full") : Ui.tr("lyricsflow.perf.auto_level", lv, 6));
                            String cost = Ui.tr("lyricsflow.perf.cost", String.format(Locale.ROOT, "%.1f", AutoPerf.modMs()));
                            Gfx.text(g, cost, Ui.F, x + w - 4.0F - Gfx.textWidth(cost, Ui.F, 7.2F), y + 15.0F, 7.2F, Col.alpha(-6515020, a));
                            Gfx.text(g, st, Ui.F, x + w - 4.0F - Gfx.textWidth(st, Ui.F, 7.2F), y + 27.0F, 7.2F, Col.alpha(-6515020, a));
                        },
                        null
                    )
                )
        );
        l.add(new Ui.Section("lyricsflow.section.perf_auto"));
        String[] targets = new String[TARGETS.length];

        for (int i = 0; i < TARGETS.length; i++) {
            targets[i] = TARGETS[i] == 0 ? "lyricsflow.perf.target_auto" : TARGETS[i] + " FPS";
        }

        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.perf.auto", "lyricsflow.perf.auto.desc", () -> c().autoPerf, v -> {
                    c().autoPerf = v;
                    AutoPerf.reset();
                }))
                .add(new Ui.Choice("lyricsflow.perf.target", "lyricsflow.perf.target.desc", targets, () -> {
                    for (int i = 0; i < TARGETS.length; i++) {
                        if (TARGETS[i] == c().targetFps) {
                            return i;
                        }
                    }

                    return 1;
                }, i -> {
                    c().targetFps = TARGETS[i];
                    AutoPerf.reset();
                }))
                .add(
                    new Ui.Choice(
                        "lyricsflow.perf.quality",
                        null,
                        new String[]{"lyricsflow.perf.quality.0", "lyricsflow.perf.quality.1", "lyricsflow.perf.quality.2"},
                        () -> c().quality,
                        i -> {
                            c().quality = i;
                            sc().quality = i;
                        }
                    )
                )
                .add(new Ui.Choice("lyricsflow.perf.profile", null, new String[]{"Chill", "PvP"}, () -> c().profile, i -> {
                    Profiles.set(i);
                    note(i == 0 ? "lyricsflow.perf.profile.chill" : "lyricsflow.perf.profile.pvp");
                    screen.rebuildSoon();
                }))
                .add(new Ui.Toggle("lyricsflow.perf.boost", "lyricsflow.perf.boost.desc", () -> c().fpsBoost, FpsBoost::apply))
        );
        Options o = Minecraft.getInstance().options;
        l.add(new Ui.Section("lyricsflow.section.perf_game"));
        l.add(
            new Ui.Card()
                .add(new Ui.Slider("lyricsflow.perf.render_distance", 2.0, 32.0, 1.0, () -> o.renderDistance().get().intValue(), v -> {
                    o.renderDistance().set((int)Math.round(v));
                    o.save();
                }, v -> Math.round(v) + " " + Ui.tr("lyricsflow.perf.chunks")))
                .add(new Ui.Slider("lyricsflow.perf.max_fps", 30.0, 260.0, 10.0, () -> o.framerateLimit().get().intValue(), v -> {
                    o.framerateLimit().set((int)Math.round(v));
                    o.save();
                }, v -> v >= 260.0 ? Ui.tr("lyricsflow.perf.unlimited") : Math.round(v) + " FPS"))
                .add(
                    new Ui.Choice(
                        "lyricsflow.perf.clouds",
                        null,
                        new String[]{"lyricsflow.perf.off", "lyricsflow.perf.fast", "lyricsflow.perf.fancy"},
                        () -> o.cloudStatus().get().ordinal(),
                        i -> {
                            o.cloudStatus().set(CloudStatus.values()[i]);
                            o.save();
                        }
                    )
                )
                .add(
                    new Ui.Choice(
                        "lyricsflow.perf.particles",
                        null,
                        new String[]{"lyricsflow.perf.all", "lyricsflow.perf.decreased", "lyricsflow.perf.minimal"},
                        () -> o.particles().get().ordinal(),
                        i -> {
                            o.particles().set(ParticleStatus.values()[i]);
                            o.save();
                        }
                    )
                )
                .add(new Ui.Toggle("lyricsflow.perf.shadows", null, () -> o.entityShadows().get(), v -> {
                    o.entityShadows().set(v);
                    o.save();
                }))
                .add(new Ui.Toggle("lyricsflow.perf.vsync", "lyricsflow.perf.vsync.desc", () -> o.enableVsync().get(), v -> {
                    o.enableVsync().set(v);
                    o.save();
                }))
        );
        l.add(new Ui.Section("lyricsflow.section.perf_effects"));
        l.add(
            new Ui.Card()
                .add(new Ui.Toggle("lyricsflow.perf.sky_color", null, () -> sc().fxSkyColor, v -> {
                    c().fxSkyColor = v;
                    sc().fxSkyColor = v;
                }))
                .add(new Ui.Toggle("lyricsflow.perf.weather", null, () -> sc().fxWeather, v -> {
                    c().fxWeather = v;
                    sc().fxWeather = v;
                }))
                .add(new Ui.Toggle("lyricsflow.perf.aurora", null, () -> sc().fxAurora, v -> {
                    c().fxAurora = v;
                    sc().fxAurora = v;
                }))
                .add(new Ui.Toggle("lyricsflow.perf.stars", null, () -> sc().fxStars, v -> {
                    c().fxStars = v;
                    sc().fxStars = v;
                }))
                .add(new Ui.Toggle("lyricsflow.perf.glow", "lyricsflow.perf.glow.desc", () -> c().glow, v -> c().glow = v))
                .add(new Ui.Button("lyricsflow.perf.all_off", null, () -> Ui.tr("lyricsflow.button.apply"), null, false, () -> {
                    Profiles.setAll(c(), false);
                    ConfigManager.save();
                    note("lyricsflow.perf.all_off.done");
                    screen.rebuildSoon();
                }))
                .add(new Ui.Button("lyricsflow.perf.all_on", null, () -> Ui.tr("lyricsflow.button.apply"), null, true, () -> {
                    Profiles.setAll(c(), true);
                    ConfigManager.save();
                    note("lyricsflow.perf.all_on.done");
                    screen.rebuildSoon();
                }))
        );
    }

    private static void note(String key) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null) {
            mc.gui.setOverlayMessage(Component.literal(Ui.tr(key)), false);
        }
    }
}
