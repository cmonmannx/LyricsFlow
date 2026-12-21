package dev.lyricsflow.gui;

import dev.lyricsflow.Keys;
import dev.lyricsflow.app.Core;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.render.Themes;
import dev.lyricsflow.util.Anim;
import dev.lyricsflow.util.Col;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class LyricsFlowScreen extends Screen {
    private static LyricsFlowScreen.Tab lastTab = LyricsFlowScreen.Tab.LYRICS;
    private LyricsFlowScreen.Tab tab = lastTab;

    /** Menüyü belli bir sekmede açar (ör. N: pelerinler için Kozmetik). */
    public static void openAt(net.minecraft.client.Minecraft mc, LyricsFlowScreen.Tab tab) {
        lastTab = tab;
        mc.setScreen(new LyricsFlowScreen());
    }
    private final List<Ui.Widget> widgets = new ArrayList<>();
    private boolean searching;
    private String query = "";
    private boolean hidden;
    private float searchHover;
    private float openT;
    private boolean closing;
    private final long openedAt = System.currentTimeMillis();
    private long closedAt = -1L;
    private float tabT = 1.0F;
    private float railY = -1.0F;
    private final float[] railHover = new float[LyricsFlowScreen.Tab.values().length];
    private float scroll;
    private float scrollTarget;
    private float contentH;
    private float barX;
    private float barY;
    private float barH;
    private float barMax;
    private float barHover;
    private boolean barDrag;
    private float barGrab;
    private float closeHover;
    private Ui.Widget dragging;
    private boolean rebuild = true;
    private boolean heroVisible;
    private float px;
    private float py;
    private float pw;
    private float ph;
    private float hx;
    private float hy;
    private float hw;
    private float hh;
    private float railW;
    private float contentX;
    private float contentY;
    private float contentW;
    private float contentHgt;
    private final Screen parent;
    private float fit = 1.0F;
    private double lastMx;
    private double lastMy;
    private final float[] modeHover = new float[2];
    private float modePill = -1.0F;
    /** Açılış bitince menünün durduğu ölçek: ekrana yapışmaz, biraz geride durur. */
    private static final float DEPTH = 0.86F;
    /** Dünyadayken: kamera karakterin önünde, menü ekranın sağında. */
    private boolean sideMode;
    /** Menü boyutu: orta tuş basılıyken teker ya da sürükleme ile değişir. */
    public static final float SCALE_MIN = 0.7F;
    public static final float SCALE_MAX = 1.6F;
    private boolean resizing;
    private long scaleShownAt;

    /** Kullanıcının seçtiği menü boyutu; pencereye sığacak kadarıyla sınırlanır. */
    private float userScale() {
        float total = this.px + this.pw - this.hx;
        float W = this.width / this.fit;
        float H = this.height / this.fit;
        float maxW = (this.sideMode ? this.px + this.pw - 6.0F : W - 12.0F) / Math.max(1.0F, total);
        float maxH = (H - 12.0F) / Math.max(1.0F, this.ph);
        float max = Math.max(SCALE_MIN, Math.min(SCALE_MAX, Math.min(maxW, maxH) / DEPTH));
        return Math.max(SCALE_MIN, Math.min(max, ConfigManager.get().menuScale));
    }

    private void resizeBy(float delta) {
        dev.lyricsflow.config.LFConfig cfg = ConfigManager.get();
        float before = this.userScale();
        cfg.menuScale = Math.max(SCALE_MIN, Math.min(SCALE_MAX, before + delta));
        cfg.menuScale = this.userScale();
        this.scaleShownAt = System.currentTimeMillis();
    }

    public LyricsFlowScreen() {
        this(null);
    }

    public LyricsFlowScreen(Screen parent) {
        super(Component.literal("LyricsFlow"));
        this.parent = parent;
    }

    private boolean themeOpened;

    public void rebuildSoon() {
        this.rebuild = true;
    }

    /** Alt sayfa değişti: içerik baştan kurulur ve en üste kaydırılır. */
    public void subPageChanged() {
        this.rebuild = true;
        this.scroll = this.scrollTarget = 0.0F;
        this.tabT = 0.0F;
    }

    @Override
    protected void init() {
        UiSounds.play(UiSounds.OPEN, 1.0F);
        this.rebuild = true;
        // init yeniden boyutlanınca da çağrılır: tema efektleri yalnızca ilk açılışta baştan başlar
        if (!this.themeOpened) {
            this.themeOpened = true;
            MenuFx.opened();
        }
        // Dünyadan açıldıysa kamera karakterin önüne geçer (init yeniden boyutlanınca da çağrılır; open tek sefer çalışır)
        if (this.parent == null && this.minecraft != null) {
            MenuCamera.open(this.minecraft);
        }
    }

    @Override
    public void removed() {
        if (this.minecraft != null) {
            MenuCamera.close(this.minecraft);
        }

        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static float easeOutQuint(float x) {
        float u = 1.0F - x;
        return 1.0F - u * u * u * u * u;
    }

    private void computeFit() {
        float f = Math.min(this.width / 812.0F, this.height / 424.0F);
        this.fit = Math.max(0.75F, Math.min(1.5F, f * 0.98F));
    }

    private void layout() {
        float W = this.width / this.fit;
        float H = this.height / this.fit;
        this.heroVisible = W >= 640.0F;
        this.hw = this.heroVisible ? Math.min(170.0F, W * 0.22F) : 0.0F;
        float gap = this.heroVisible ? 10.0F : 0.0F;
        // Dünyadayken menü sağa yaslanır; sol taraf kameranın gösterdiği karaktere kalır
        this.sideMode = MenuCamera.active() && W >= 520.0F;
        if (this.sideMode) {
            this.hw = this.heroVisible ? Math.min(150.0F, W * 0.17F) : 0.0F;
            gap = this.heroVisible ? 10.0F : 0.0F;
            this.pw = Math.min(500.0F, W * 0.6F - this.hw - gap);
        } else {
            this.pw = Math.min(590.0F, W - 24.0F - this.hw - gap);
        }

        this.ph = Math.min(390.0F, H - 24.0F);
        float total = this.hw + gap + this.pw;
        this.hx = this.sideMode ? W - 18.0F - total : (W - total) / 2.0F;
        this.px = this.hx + this.hw + gap;
        this.py = (H - this.ph) / 2.0F;
        this.hh = Math.min(this.ph, NowPlaying.height(this.hw));
        this.hy = this.py;
        this.railW = 66.0F;
        this.contentX = this.px + this.railW + 14.0F;
        this.contentY = this.py + 46.0F;
        this.contentW = this.pw - this.railW - 28.0F;
        this.contentHgt = this.ph - 46.0F - 16.0F;
    }

    private void build() {
        this.widgets.clear();
        if (this.hidden) {
            this.widgets.addAll(Hidden.page());
        } else {
            this.widgets.addAll(this.searching && !this.query.isBlank() ? Pages.search(this.query, this) : Pages.build(this.tab, this, this.heroVisible));
        }
        float y = 0.0F;

        for (Ui.Widget w : this.widgets) {
            y += w.layout(0.0F, y, this.contentW);
        }

        this.contentH = y;
        this.rebuild = false;
    }

    private void switchTab(LyricsFlowScreen.Tab t) {
        if (this.searching) {
            this.setSearching(false);
        }

        if (this.hidden) {
            this.hidden = false;
            this.rebuild = true;
        }

        if (t != this.tab) {
            this.tab = t;
            lastTab = t;
            this.tabT = 0.0F;
            this.scroll = this.scrollTarget = 0.0F;
            this.rebuild = true;
            UiSounds.play(UiSounds.TAB, 0.95F + t.ordinal() * 0.03F);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (this.parent != null || this.minecraft == null || this.minecraft.level == null) {
            super.renderBackground(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Anim.frame();
        String oldF = Ui.F;
        Ui.syncFont();
        if (!oldF.equals(Ui.F)) {
            this.rebuild = true;
        }

        float oldFit = this.fit;
        this.computeFit();
        if (Math.abs(oldFit - this.fit) > 0.001F) {
            this.rebuild = true;
        }

        this.layout();
        if (this.rebuild) {
            this.build();
        }

        long nowMs = System.currentTimeMillis();
        float t = (float)(nowMs - this.openedAt) / 1000.0F;
        if (this.closing && this.closedAt < 0L) {
            this.closedAt = nowMs;
        }

        float ck = this.closing ? 1.0F - Anim.easeOutCubic(Math.min(1.0F, (float)(nowMs - this.closedAt) / 160.0F)) : 1.0F;
        this.openT = ck;
        if (this.closing && ck < 0.02F) {
            if (this.parent != null && this.minecraft != null) {
                this.minecraft.setScreen(this.parent);
            } else {
                super.onClose();
            }
        } else {
            this.tabT = Anim.approach(this.tabT, 1.0F, 10.0F);
            float bgA = Anim.easeOutCubic(Math.min(1.0F, t / 0.25F)) * ck;
            float eh = easeOutQuint(Math.max(0.0F, Math.min(1.0F, (t - 0.02F) / 0.55F)));
            float ep = easeOutQuint(Math.max(0.0F, Math.min(1.0F, (t - 0.1F) / 0.6F)));
            float out = 1.0F - ck;
            float a = Math.min(1.0F, Math.max(0.0F, t / 0.2F)) * ck;
            float aH = Math.min(1.0F, eh * 1.6F) * ck;
            float aP = Math.min(1.0F, ep * 1.6F) * ck;
            // Karartma eskisinden hafif: menü geride durduğu için dünya görünür kalsın
            Gfx.gradientV(g, 0.0F, 0.0F, this.width, this.height, Col.alpha(-1341585646, bgA * (this.sideMode ? 0.35F : 0.7F)), Col.alpha(-804714734, bgA * (this.sideMode ? 0.35F : 0.7F)));
            float fl = Math.max(0.0F, 1.0F - Math.abs(t - 0.1F) / 0.1F);
            if (fl > 0.01F) {
                Gfx.rect(g, 0.0F, 0.0F, this.width, this.height, Col.alpha(-1, 0.06F * fl));
            }

            g.pose().pushMatrix();
            g.pose().scale(this.fit, this.fit);
            // Uzaklaşma ölçeği menü grubunun kendi ortasına göre (yan modda sağda kalsın)
            // Yan modda sağ kenar sabit kalır: menü büyüdükçe sola doğru genişler
            float cx = this.sideMode ? this.px + this.pw : this.width / this.fit / 2.0F;
            float cy = this.height / this.fit / 2.0F;
            // Açılırken ekrandan geriye doğru uzaklaşır (1.0 → DEPTH), kapanırken biraz daha küçülür
            float de = easeOutQuint(Math.max(0.0F, Math.min(1.0F, t / 0.6F)));
            float depth = 1.0F + (DEPTH - 1.0F) * de;
            float sc = depth * this.userScale() * (1.0F - 0.03F * out);
            g.pose().translate(cx, cy + out * 8.0F);
            g.pose().scale(sc, sc);
            g.pose().translate(-cx, -cy);
            double vmx = mouseX / this.fit;
            double vmy = mouseY / this.fit;
            double mx = (vmx - cx) / sc + cx;
            double my = (vmy - cy - out * 8.0F) / sc + cy;
            this.lastMx = mx;
            this.lastMy = my;
            if (this.heroVisible) {
                float hs = 0.96F + 0.04F * eh;
                g.pose().pushMatrix();
                g.pose().translate(this.hx + this.hw / 2.0F - (1.0F - eh) * 46.0F, this.hy + this.hh / 2.0F);
                g.pose().scale(hs, hs);
                g.pose().translate(-(this.hx + this.hw / 2.0F), -(this.hy + this.hh / 2.0F));
                NowPlaying.renderHero(g, this.hx, this.hy, this.hw, this.hh, mx, my, aH);
                g.pose().popMatrix();
            }

            // Açılış animasyonu: 0 kayma, 1 büyüme (hafif geri yaylanma), 2 soluklaşma
            int anim = ConfigManager.get().menuOpenAnim;
            float ps;
            float slide;
            if (anim == 1) {
                float k = Math.max(0.0F, Math.min(1.0F, (t - 0.05F) / 0.45F));
                float c1 = 1.70158F;
                float back = 1.0F + (c1 + 1.0F) * (float)Math.pow(k - 1.0F, 3.0) + c1 * (float)Math.pow(k - 1.0F, 2.0);
                ps = 0.8F + 0.2F * back;
                slide = 0.0F;
            } else if (anim == 2) {
                ps = 1.0F;
                slide = 0.0F;
            } else {
                ps = 0.96F + 0.04F * ep;
                slide = (1.0F - ep) * 46.0F;
            }

            g.pose().pushMatrix();
            g.pose().translate(this.px + this.pw / 2.0F + slide, this.py + this.ph / 2.0F);
            g.pose().scale(ps, ps);
            g.pose().translate(-(this.px + this.pw / 2.0F), -(this.py + this.ph / 2.0F));
            a = anim == 2 ? Math.min(1.0F, Math.max(0.0F, (t - 0.05F) / 0.5F)) * ck : aP;
            this.renderPanel(g, mx, my, a);
            g.pose().popMatrix();
            long since = nowMs - this.scaleShownAt;
            if (since < 1400L) {
                float sa = Math.min(1.0F, (1400L - since) / 300.0F) * ck;
                String label = Ui.tr("lyricsflow.toast.menu_scale", Math.round(ConfigManager.get().menuScale * 100.0F) + "%");
                float lw = Gfx.textWidth(label, Ui.FB, 7.0F) + 16.0F;
                float lx = this.px + (this.pw - lw) / 2.0F;
                float ly = this.py + this.ph - 26.0F;
                Gfx.round(g, lx, ly, lw, 16.0F, 8.0F, Col.alpha(-15329770, sa * 0.92F));
                Gfx.roundOutline(g, lx, ly, lw, 16.0F, 8.0F, 0.6F, Col.alpha(Themes.accent(), sa * 0.8F));
                Gfx.textCentered(g, label, Ui.FB, lx + lw / 2.0F, ly + 4.4F, 7.0F, Col.alpha(-856070, sa));
            }

            g.pose().popMatrix();
        }
    }

    private void renderPanel(GuiGraphics g, double mx, double my, float a) {
        int accent = Themes.accent();
        Gfx.shadow(g, this.px, this.py, this.pw, this.ph, 16.0F, 14.0F, Col.alpha(-16777216, a * 0.55F));
        Gfx.round(g, this.px, this.py, this.pw, this.ph, 16.0F, Col.alpha(Ui.BG, a));
        Gfx.roundOutline(g, this.px, this.py, this.pw, this.ph, 16.0F, 0.6F, Col.alpha(587202559, a));
        MenuFx.origin(this.px, this.py);
        LyricsFlowScreen.Tab[] tabs = LyricsFlowScreen.Tab.values();
        float tabH = Math.min(36.0F, (this.ph - 16.0F) / tabs.length);
        boolean labels = tabH >= 26.0F;
        float ry0 = this.py + (this.ph - tabH * tabs.length) / 2.0F;
        float target = ry0 + this.tab.ordinal() * tabH;
        if (this.railY < 0.0F) {
            this.railY = target;
        }

        this.railY = Anim.approach(this.railY, target, 14.0F);
        Gfx.rect(g, this.px + this.railW + 2.0F, this.py + 12.0F, 0.5F, this.ph - 24.0F, Col.alpha(352321535, a));
        float pillX = this.px + 7.0F;
        float pillW = this.railW - 10.0F;
        Gfx.glow(g, pillX, this.railY + 2.0F, pillW, tabH - 4.0F, 9.0F, 4.0F, Col.alpha(accent, a * 0.25F));
        Gfx.round(g, pillX, this.railY + 2.0F, pillW, tabH - 4.0F, 9.0F, Col.alpha(-724481, a));

        for (int i = 0; i < tabs.length; i++) {
            LyricsFlowScreen.Tab t = tabs[i];
            float ty = ry0 + i * tabH;
            boolean over = Ui.inside(mx, my, pillX, ty + 2.0F, pillW, tabH - 4.0F);
            if (over && this.railHover[i] < 0.05F && t != this.tab) {
                UiSounds.play(UiSounds.HOVER, 1.3F);
            }

            this.railHover[i] = Anim.approach(this.railHover[i], over ? 1.0F : 0.0F, 14.0F);
            float sel = 1.0F - Math.min(1.0F, Math.abs(this.railY - ty) / tabH);
            if (this.railHover[i] > 0.01F && t != this.tab) {
                Gfx.round(g, pillX, ty + 2.0F, pillW, tabH - 4.0F, 9.0F, Col.alpha(285212671, a * this.railHover[i]));
            }

            int col = Col.lerp(Col.lerp(-6515020, -856070, this.railHover[i]), Ui.DARK2, sel);
            float lift = this.railHover[i] * -0.8F;
            if (labels) {
                // Sekme sayısı arttığında satırlar sıkışır: simge küçülür, yazı aşağı kayar ki üst üste binmesin.
                boolean compact = tabH < 32.0F;
                Icons.draw(g, t.icon, pillX + pillW / 2.0F, ty + tabH * (compact ? 0.36F : 0.38F) + lift, compact ? 9.5F : 10.5F, Col.alpha(col, a));
                Gfx.textCentered(
                    g,
                    Gfx.ellipsize(t.title(), Ui.FB, 6.4F, pillW - 4.0F),
                    Ui.FB,
                    pillX + pillW / 2.0F,
                    ty + tabH * (compact ? 0.69F : 0.62F) + lift,
                    6.4F,
                    Col.alpha(col, a)
                );
            } else {
                Icons.draw(g, t.icon, pillX + pillW / 2.0F, ty + tabH / 2.0F + lift, 11.0F, Col.alpha(col, a));
            }
        }

        float ta = a * Anim.easeOutCubic(this.tabT);
        float tOff = (1.0F - Anim.easeOutCubic(this.tabT)) * 8.0F;
        if (this.searching) {
            this.drawSearchField(g, a);
        } else {
            Gfx.text(g, this.hidden ? "✦" : this.tab.title(), Ui.FB, this.contentX + 2.0F + tOff, this.py + 14.0F, 14.5F, Col.alpha(-856070, ta));
            Gfx.text(g, this.hidden ? "" : this.tab.subtitle(), Ui.F, this.contentX + 2.0F + tOff, this.py + 31.0F, 7.2F, Col.alpha(-6515020, ta));
        }

        this.drawSearchButton(g, mx, my, a);
        float cr = 8.5F;
        float ccx = this.px + this.pw - 18.0F;
        float ccy = this.py + 18.0F;
        boolean overClose = Ui.inside(mx, my, ccx - cr, ccy - cr, cr * 2.0F, cr * 2.0F);
        this.closeHover = Anim.approach(this.closeHover, overClose ? 1.0F : 0.0F, 14.0F);
        Gfx.circle(g, ccx, ccy, cr + this.closeHover * 1.2F, Col.alpha(Col.lerp(Ui.CARD_HOVER, -42374, this.closeHover * 0.85F), a));
        g.pose().pushMatrix();
        g.pose().translate(ccx, ccy);
        g.pose().rotate(this.closeHover * (float) Math.PI / 2.0F);
        Icons.draw(g, "close", 0.0F, 0.0F, 8.0F, Col.alpha(-1, a));
        g.pose().popMatrix();
        this.drawModeSwitch(g, mx, my, a);
        float maxScroll = Math.max(0.0F, this.contentH - this.contentHgt);
        this.scrollTarget = Math.max(0.0F, Math.min(maxScroll, this.scrollTarget));
        this.scroll = Anim.approach(this.scroll, this.scrollTarget, 16.0F);
        g.enableScissor(
            (int)this.contentX - 10, (int)this.contentY, (int)Math.ceil(this.contentX + this.contentW + 10.0F), (int)Math.ceil(this.contentY + this.contentHgt)
        );
        float ox = this.contentX;
        float oy = this.contentY - this.scroll + tOff * 1.4F;

        for (Ui.Widget w : this.widgets) {
            if (!(oy + w.y + w.h < this.contentY - 20.0F) && !(oy + w.y > this.contentY + this.contentHgt + 20.0F)) {
                boolean inView = my >= this.contentY && my <= this.contentY + this.contentHgt;
                w.render(g, ox, oy, inView ? mx : -9999.0, inView ? my : -9999.0, ta);
            }
        }

        g.disableScissor();
        // Kaydırma kenar geçişleri: kaydırma başladıkça yumuşakça belirir (birden koyu bant çıkmaz)
        float fadeT = Math.min(16.0F, this.scroll);
        if (fadeT > 1.0F) {
            Gfx.gradientV(g, this.contentX - 10.0F, this.contentY, this.contentW + 20.0F, fadeT, Col.alpha(Ui.BG, a), Col.alpha(Ui.BG, 0.0F));
        }

        float fadeB = Math.min(20.0F, maxScroll - this.scroll);
        if (fadeB > 1.0F) {
            Gfx.gradientV(
                g, this.contentX - 10.0F, this.contentY + this.contentHgt - fadeB, this.contentW + 20.0F, fadeB, Col.alpha(Ui.BG, 0.0F), Col.alpha(Ui.BG, a)
            );
        }

        MenuFx.ambient(g, this.px, this.py, this.pw, this.ph, a, (System.currentTimeMillis() - this.openedAt) / 1000.0F);

        this.barMax = maxScroll;
        if (maxScroll > 0.0F) {
            this.barH = Math.max(18.0F, this.contentHgt * this.contentHgt / this.contentH);
            this.barY = this.contentY + (this.contentHgt - this.barH) * (this.scroll / maxScroll);
            this.barX = this.px + this.pw - 6.0F;
            boolean over = this.barDrag || Ui.inside(mx, my, this.barX - 6.0F, this.barY, 12.0F, this.barH);
            this.barHover = Anim.approach(this.barHover, over ? 1.0F : 0.0F, 14.0F);
            float bw = 2.5F + this.barHover * 1.5F;
            Gfx.round(g, this.barX + 1.25F - bw / 2.0F, this.barY, bw, this.barH, bw / 2.0F, Col.alpha(Col.lerp(1090519039, -1862270977, this.barHover), a));
        }

        Gfx.text(g, "v1.1", Ui.F, this.px + 10.0F, this.py + this.ph - 10.0F, 5.6F, Col.alpha(-9541498, a));
        MenuFx.bursts(g, this.px, this.py, a);
    }

    private float[] modeBox() {
        float h = 14.0F;
        float w = 0.0F;
        String[] l = modeLabels();
        float[] ws = new float[2];

        for (int i = 0; i < 2; i++) {
            ws[i] = Gfx.textWidth(l[i], Ui.FB, 6.6F) + 14.0F;
            w += ws[i];
        }

        float x = this.px + this.pw - 36.0F - w;
        float y = this.py + 11.0F;
        return new float[]{x, y, w, h, ws[0], ws[1]};
    }

    private static String[] modeLabels() {
        return new String[]{Ui.tr("lyricsflow.ui.menu.normal"), Ui.tr("lyricsflow.ui.menu.world")};
    }

    private float[] searchButton() {
        float[] b = this.modeBox();
        return new float[]{b[0] - 13.0F, b[1] + b[3] / 2.0F, 8.0F};
    }

    private void drawSearchButton(GuiGraphics g, double mx, double my, float a) {
        float[] s = this.searchButton();
        boolean over = Ui.inside(mx, my, s[0] - s[2], s[1] - s[2], s[2] * 2.0F, s[2] * 2.0F);
        this.searchHover = Anim.approach(this.searchHover, over || this.searching ? 1.0F : 0.0F, 14.0F);
        int bg = this.searching ? -724481 : Col.lerp(Ui.CARD_HOVER, Ui.TILE_HOVER, this.searchHover);
        Gfx.circle(g, s[0], s[1], s[2] + this.searchHover * 0.8F, Col.alpha(bg, a));
        Icons.draw(g, this.searching ? "close" : "search", s[0], s[1], this.searching ? 7.0F : 8.5F, Col.alpha(this.searching ? Ui.DARK2 : -1, a));
    }

    private void drawSearchField(GuiGraphics g, float a) {
        float x = this.contentX;
        float y = this.py + 11.0F;
        float w = this.searchButton()[0] - 14.0F - x;
        float h = 24.0F;
        Gfx.round(g, x, y, w, h, 9.0F, Col.alpha(Ui.CARD_HOVER, a));
        Icons.draw(g, "search", x + 13.0F, y + h / 2.0F, 9.0F, Col.alpha(-6515020, a));
        float tx = x + 24.0F;
        boolean empty = this.query.isEmpty();
        String shown = empty ? Ui.tr("lyricsflow.search.hint") : this.query;
        float size = 8.6F;
        float maxW = w - 32.0F;
        while (!empty && shown.length() > 1 && Gfx.textWidth(shown, Ui.F, size) > maxW) {
            shown = shown.substring(1);
        }

        Gfx.text(g, shown, Ui.F, tx, y + 7.4F, size, Col.alpha(empty ? -9541498 : -856070, a));
        if (System.currentTimeMillis() / 530L % 2L == 0L) {
            float cx = tx + (empty ? 0.0F : Gfx.textWidth(shown, Ui.F, size)) + 1.0F;
            Gfx.round(g, cx, y + 6.0F, 1.2F, 12.0F, 0.6F, Col.alpha(-856070, a));
        }
    }

    private void setSearching(boolean on) {
        this.searching = on;
        this.query = "";
        this.scroll = this.scrollTarget = 0.0F;
        this.rebuild = true;
        UiSounds.play(UiSounds.TAB, on ? 1.1F : 0.9F);
    }

    private void setQuery(String q) {
        if (!q.equals(this.query)) {
            this.query = q;
            this.scroll = this.scrollTarget = 0.0F;
            this.rebuild = true;
            Hidden.check(q, () -> {
                if (this.searching && this.minecraft != null && this.minecraft.screen == this) {
                    this.setSearching(false);
                    this.hidden = true;
                    this.tabT = 0.0F;
                    this.rebuild = true;
                }
            });
        }
    }

    private void drawModeSwitch(GuiGraphics g, double mx, double my, float a) {
        float[] b = this.modeBox();
        int sel = Core.cfg().menuMode == 1 ? 1 : 0;
        Gfx.round(g, b[0], b[1], b[2], b[3], b[3] / 2.0F, Col.alpha(Ui.CARD_HOVER, a));
        float target = sel == 0 ? b[0] : b[0] + b[4];
        if (this.modePill < 0.0F) {
            this.modePill = target;
        }

        this.modePill = Anim.approach(this.modePill, target, 16.0F);
        float pwid = sel == 0 ? b[4] : b[5];
        Gfx.round(g, this.modePill + 1.0F, b[1] + 1.0F, pwid - 2.0F, b[3] - 2.0F, (b[3] - 2.0F) / 2.0F, Col.alpha(-724481, a));
        String[] l = modeLabels();
        float x = b[0];

        for (int i = 0; i < 2; i++) {
            boolean over = Ui.inside(mx, my, x, b[1], b[4 + i], b[3]);
            this.modeHover[i] = Anim.approach(this.modeHover[i], over ? 1.0F : 0.0F, 14.0F);
            int col = i == sel ? Ui.DARK2 : Col.lerp(-6515020, -856070, this.modeHover[i]);
            Gfx.textCentered(g, l[i], Ui.FB, x + b[4 + i] / 2.0F, b[1] + 3.6F, 6.6F, Col.alpha(col, a));
            x += b[4 + i];
        }
    }

    private boolean clickModeSwitch(double mx, double my) {
        float[] b = this.modeBox();
        if (!Ui.inside(mx, my, b[0], b[1], b[2], b[3])) {
            return false;
        }

        int i = mx < b[0] + b[4] ? 0 : 1;
        Core.cfg().menuMode = i;
        Core.saveConfig();
        UiSounds.play(UiSounds.CLICK);
        this.rebuild = true;
        return true;
    }

    private float ox() {
        return this.contentX;
    }

    private float oy() {
        return this.contentY - this.scroll;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (this.closing) {
            return true;
        }

        double mx = this.lastMx;
        double my = this.lastMy;
        // Tuş atama bekleniyorsa fare tuşu (orta tuş dahil) atanır; boyutlandırmadan önce bakılır
        if (e.button() != 0) {
            for (Ui.Widget w : this.widgets) {
                if (w instanceof Ui.Card card && card.bindMouse(e.button())) {
                    return true;
                }
            }
        }

        if (e.button() == 2) {
            // orta tuş: basılı tutup teker çevirerek ya da yukarı/aşağı sürükleyerek menüyü boyutlandır
            this.resizing = true;
            this.scaleShownAt = System.currentTimeMillis();
            return true;
        }

        if (e.button() != 0) {
            return super.mouseClicked(e, doubleClick);
        }

        if (Ui.inside(mx, my, this.px, this.py, this.pw, this.ph)) {
            MenuFx.click(mx, my);
        }

        if (Ui.inside(mx, my, this.px + this.pw - 27.0F, this.py + 9.0F, 18.0F, 18.0F)) {
            this.onClose();
            return true;
        }

        if (this.clickModeSwitch(mx, my)) {
            return true;
        }

        float[] sb = this.searchButton();
        if (Ui.inside(mx, my, sb[0] - sb[2] - 1.0F, sb[1] - sb[2] - 1.0F, sb[2] * 2.0F + 2.0F, sb[2] * 2.0F + 2.0F)) {
            this.setSearching(!this.searching);
            return true;
        }

        if (this.heroVisible && Ui.inside(mx, my, this.hx, this.hy, this.hw, this.hh)) {
            if (!NowPlaying.pressBar(mx, my)) {
                NowPlaying.click(mx, my);
            }

            return true;
        } else {
            LyricsFlowScreen.Tab[] tabs = LyricsFlowScreen.Tab.values();
            float tabH = Math.min(36.0F, (this.ph - 16.0F) / tabs.length);
            float ry0 = this.py + (this.ph - tabH * tabs.length) / 2.0F;

            for (int i = 0; i < tabs.length; i++) {
                if (Ui.inside(mx, my, this.px + 7.0F, ry0 + i * tabH, this.railW - 10.0F, tabH)) {
                    this.switchTab(tabs[i]);
                    return true;
                }
            }

            if (this.barMax > 0.0F && Ui.inside(mx, my, this.barX - 6.0F, this.barY, 12.0F, this.barH)) {
                this.barGrab = (float)(my - this.barY);
                this.barDrag = true;
                return true;
            }

            if (Ui.inside(mx, my, this.contentX - 10.0F, this.contentY, this.contentW + 20.0F, this.contentHgt)) {
                for (Ui.Widget w : this.widgets) {
                    if (w.click(mx, my, this.ox(), this.oy())) {
                        this.dragging = w;
                        return true;
                    }
                }
            }

            return super.mouseClicked(e, doubleClick);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (this.resizing) {
            this.resizeBy((float)(-dy / Math.max(120.0, this.height * 0.6)));
            return true;
        }

        if (this.barDrag) {
            this.dragBar(this.lastMy);
            return true;
        }

        if (NowPlaying.dragging()) {
            NowPlaying.dragBar(this.lastMx);
            return true;
        }

        if (this.dragging != null) {
            this.dragging.drag(this.lastMx, this.lastMy, this.ox(), this.oy());
        }

        return true;
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (this.barDrag) {
            this.dragBar(this.lastMy);
        } else {
            if (NowPlaying.dragging()) {
                NowPlaying.dragBar(this.lastMx);
            }

            if (this.dragging != null) {
                this.dragging.drag(this.lastMx, this.lastMy, this.ox(), this.oy());
            }
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (e.button() == 2 && this.resizing) {
            this.resizing = false;
            ConfigManager.save();
            return true;
        }

        this.barDrag = false;
        NowPlaying.releaseBar();
        if (this.dragging != null) {
            this.dragging.release();
            this.dragging = null;
        }

        return true;
    }

    private void dragBar(double my) {
        float track = this.contentHgt - this.barH;
        if (!(track <= 0.0F)) {
            float k = (float)Math.max(0.0, Math.min(1.0, (my - this.barGrab - this.contentY) / track));
            this.scrollTarget = k * this.barMax;
            this.scroll = this.scrollTarget;
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        boolean ctrl = this.minecraft != null
            && (
                com.mojang.blaze3d.platform.InputConstants.isKeyDown(this.minecraft.getWindow(), 341)
                    || com.mojang.blaze3d.platform.InputConstants.isKeyDown(this.minecraft.getWindow(), 345)
            );
        if (this.resizing || ctrl) {
            this.resizeBy((float)Math.signum(v) * 0.05F);
            return true;
        }

        this.scrollTarget -= (float)v * 28.0F;
        return true;
    }

    private boolean anyCapturing() {
        for (Ui.Widget w : this.widgets) {
            if (w.capturesKeys()) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        for (Ui.Widget w : this.widgets) {
            if (w.capturesKeys() && w.key(e)) {
                return true;
            }
        }

        if (this.searching && !this.anyCapturing()) {
            if (e.key() == 256) {
                this.setSearching(false);
                return true;
            }

            if (e.key() == 259) {
                if (!this.query.isEmpty()) {
                    this.setQuery(e.hasControlDownWithQuirk() || e.hasAltDown() ? "" : this.query.substring(0, this.query.length() - 1));
                }

                return true;
            }

            if (e.key() == 86 && e.hasControlDownWithQuirk()) {
                String clip = this.minecraft == null ? "" : this.minecraft.keyboardHandler.getClipboard();
                this.setQuery((this.query + clip.replace("\n", " ")).substring(0, Math.min(48, this.query.length() + clip.length())));
                return true;
            }
        }

        if (!this.searching && !this.anyCapturing() && e.key() == 70 && e.hasControlDownWithQuirk()) {
            this.setSearching(true);
            return true;
        }

        if (!this.searching && !this.anyCapturing() && Keys.openMenu != null && Keys.openMenu.matches(e)) {
            this.onClose();
            return true;
        }

        if (e.key() == 256) {
            this.onClose();
            return true;
        }

        if (e.key() != 264 && e.key() != 265) {
            return super.keyPressed(e);
        }

        int d = e.key() == 264 ? 1 : -1;
        LyricsFlowScreen.Tab[] t = LyricsFlowScreen.Tab.values();
        this.switchTab(t[(this.tab.ordinal() + d + t.length) % t.length]);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        for (Ui.Widget w : this.widgets) {
            if (w.chr(e)) {
                return true;
            }
        }

        if (this.searching && e.isAllowedChatCharacter() && this.query.length() < 48) {
            this.setQuery(this.query + e.codepointAsString());
            return true;
        }

        return super.charTyped(e);
    }

    @Override
    public void onClose() {
        if (!this.closing) {
            this.closing = true;
            ConfigManager.save();
            UiSounds.play(UiSounds.CLOSE, 1.0F);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    public enum Tab {
        NOW("now", "music"),
        LYRICS("lyrics", "lyrics"),
        SKY("sky", "sky"),
        COSMETICS("cosmetics", "cosmetic"),
        HUD("hud", "display"),
        VIEW("view", "view"),
        PERF("perf", "perf"),
        SETTINGS("settings", "keys");

        final String id;
        final String icon;

        Tab(String id, String icon) {
            this.id = id;
            this.icon = icon;
        }

        String title() {
            return Ui.tr("lyricsflow.tab." + this.id);
        }

        String subtitle() {
            return Ui.tr("lyricsflow.tab." + this.id + ".desc");
        }
    }
}
