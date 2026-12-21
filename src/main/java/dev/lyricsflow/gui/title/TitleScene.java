package dev.lyricsflow.gui.title;

import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.app.cosmetic.DeathFx;
import dev.lyricsflow.gui.LyricsFlowScreen;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.util.Col;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

/**
 * LyricsFlow ana menüsü: solda ince ikon çubuğu, sağda kendi sahnesinde duran oyuncu, gökyüzünde takımyıldız gibi şarkı sözleri.
 * Karakter fareyle tutulup döndürülür ve sallanır; üstüne tıklanınca modun ölüm efektlerinden biri oynar.
 */
public final class TitleScene extends Screen {
    private final long openedAt = System.nanoTime();
    private long last = System.nanoTime();

    final Stage stage = new Stage();
    private final TitleBackdrop backdrop = TitleBackdrop.TITLE;
    private final TitlePanel panel = new TitlePanel();
    private final SkyLyrics lyrics = new SkyLyrics();
    private Supplier<PlayerSkin> skin;

    // sürükleme
    private boolean pressing;
    private boolean dragged;
    private double downX;
    private double downY;
    private long downAt;
    private double lastX;
    private double lastY;
    private long lastMove;

    // ölüm efekti sırası
    private String fxName = "";
    private float fxNameT;

    /** Arayüz küçültmesi: büyük arayüz ölçeğinde her şeyin sığması için. */
    private float k = 1.0F;
    private float vw = 1.0F;
    private float vh = 1.0F;
    private float panelRight;

    /** Ayarlardan ya da -Dlyricsflow.vanillaTitle=true ile kapatılır; kapalıyken normal Minecraft ana menüsü açılır. */
    public static boolean enabled() {
        if (Boolean.getBoolean("lyricsflow.vanillaTitle")) {
            return false;
        }

        try {
            return !dev.lyricsflow.config.ConfigManager.get().vanillaTitle;
        } catch (Throwable e) {
            return true;
        }
    }

    /** Ana menü türünü değiştirir ve yeni menüyü açar. */
    public static void useVanilla(boolean vanilla) {
        dev.lyricsflow.config.ConfigManager.get().vanillaTitle = vanilla;
        dev.lyricsflow.config.ConfigManager.save();
        Minecraft.getInstance().setScreen(vanilla ? new net.minecraft.client.gui.screens.TitleScreen() : new TitleScene());
    }

    public TitleScene() {
        super(Component.translatable("narrator.screen.title"));
    }

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        List<TitlePanel.Item> items = this.panel.items;
        items.clear();
        items.add(new TitlePanel.Item("single", "play", () -> mc.setScreen(new SelectWorldScreen(this))));
        items.add(new TitlePanel.Item("multi", "source", () -> mc.setScreen(mc.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
        items.add(new TitlePanel.Item("mod", "lyrics", () -> mc.setScreen(new LyricsFlowScreen())));
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            items.add(new TitlePanel.Item("mods", "cosmetic", () -> this.openModMenu(mc)));
        }

        items.add(new TitlePanel.Item("options", "display", () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        items.add(new TitlePanel.Item("classic", "refresh", () -> useVanilla(true)));
        items.add(new TitlePanel.Item("quit", "close", mc::stop));
        this.panel.selected = Math.min(this.panel.selected, items.size() - 1);
        this.panel.onDiscord(() -> ConfirmLinkScreen.confirmLinkNow(this, LyricsFlow.SERVER_URL));

        try {
            this.skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
        } catch (Throwable e) {
            this.skin = null;
        }
    }

    private void openModMenu(Minecraft mc) {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            mc.setScreen((Screen)c.getConstructor(Screen.class).newInstance(this));
        } catch (Throwable e) {
            LyricsFlow.LOG.warn("Mod Menu açılamadı", e);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        DeathFx.clearMenu();
        this.stage.respawnAt = 0L;
    }

    /** Karakterin ekrandaki kutusu: x0, y0, x1, y1. */
    public float[] characterBox() {
        return this.stage.screenBox().clone();
    }

    /** Karakter kutusu sanal (küçültülmüş) arayüz koordinatlarında. */
    private float[] vbox() {
        float[] b = this.stage.screenBox();
        return new float[]{b[0] / this.k, b[1] / this.k, b[2] / this.k, b[3] / this.k};
    }

    // ------------------------------------------------------------------ çizim

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = Math.min(0.05F, (now - this.last) / 1.0E9F);
        this.last = now;
        float t = (now - this.openedAt) / 1.0E9F;
        float intro = ease(Math.min(1.0F, t / 0.7F));
        Minecraft mc = Minecraft.getInstance();

        // arayüz sanal bir 640x360 alana sığacak şekilde küçültülür
        this.k = Math.min(1.0F, Math.min(this.height / 360.0F, this.width / 640.0F));
        this.vw = this.width / this.k;
        this.vh = this.height / this.k;
        this.panelRight = this.panel.layout(this.vw, this.vh, intro);

        // sahne: karakter çubuğun sağında kalan alanın biraz sağında; solda sözlere yer kalır
        float stageLeft = this.panelRight * this.k;
        this.stage.layout(this.width, this.height, (stageLeft + (this.width - stageLeft) * 0.6F) / this.width, 0.45F);
        float[] sb = this.stage.screenBox();
        float hx = (sb[0] + sb[2]) / 2.0F;
        float hy = sb[1] + (sb[3] - sb[1]) * 0.12F;
        this.stage.look((mouseX - hx) / (this.width * 0.4F), (mouseY - hy) / (this.height * 0.45F));
        this.stage.step(dt, this.pressing);
        if (this.stage.dead && !DeathFx.menuBusy()) {
            this.stage.respawn();
        }

        PlayerSkin ps = null;
        if (this.skin != null) {
            try {
                ps = this.skin.get();
            } catch (Throwable ignored) {
            }
        }

        this.stage.skin = ps;

        // arka plan ve gökyüzündeki sözler, sahnenin arkasında
        this.backdrop.render(g, this.width, this.height, this.stage.screenBox()[3], this.stage.screenX(), t, mouseX, mouseY);
        // karakterin arkasında tema renginde yumuşak ışık: sahneyle bütünleşir
        if (!this.stage.dead) {
            float gh = sb[3] - sb[1];
            int acc = 0xFF000000 | TitleBackdrop.theme().accent();
            Gfx.blob(g, hx, sb[1] + gh * 0.4F, gh * 0.85F, Col.alpha(acc, 0.16F * intro));
            Gfx.blob(g, hx, sb[3], gh * 0.6F, Col.alpha(acc, 0.12F * intro));
        }
        g.pose().pushMatrix();
        g.pose().scale(this.k, this.k);
        float[] box = this.vbox();
        float left = this.panelRight + 16.0F;
        float right = Math.min(this.vw * 0.8F, this.vw - 44.0F);
        this.lyrics.render(g, left, right, this.panel.headerBottom() + 4.0F, box[1], box[0], this.vh, dt, intro, TitleBackdrop.theme().accent());
        g.pose().popMatrix();

        ((dev.lyricsflow.mixin.GuiGraphicsAccessor)g).lyricsflow$renderState()
            .submitPicturesInPictureState(new TitleSceneState(this.stage, 0, 0, this.width, this.height, 1.0F, null, new ScreenRectangle(0, 0, this.width, this.height)));

        g.pose().pushMatrix();
        g.pose().scale(this.k, this.k);
        double vmx = mouseX / this.k;
        double vmy = mouseY / this.k;
        this.renderStageOverlay(g, dt, vmx, vmy);
        this.renderThemeButton(g, t, dt, intro, vmx, vmy);
        String name = mc.getUser().getName();
        this.panel.render(g, t, dt, intro, vmx, vmy, name, ps);
        String copy = "Copyright Mojang AB. Do not distribute!";
        float cw = Gfx.textWidth(copy, Ui.F, 7.0F);
        Gfx.text(g, copy, Ui.F, this.vw - cw - 6.0F, this.vh - 26.0F, 7.0F, Col.alpha(0xFFFFFFFF, 0.4F * intro));
        g.pose().popMatrix();
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderStageOverlay(GuiGraphics g, float dt, double mouseX, double mouseY) {
        float[] box = this.vbox();
        float cx = (box[0] + box[2]) / 2.0F;

        // ölüm efektinin adı
        this.fxNameT += ((this.stage.dead ? 1.0F : 0.0F) - this.fxNameT) * Math.min(1.0F, dt * 8.0F);
        if (this.fxNameT > 0.02F && !this.fxName.isEmpty()) {
            String s = this.fxName;
            float w = Gfx.textWidth(s, Ui.FB, 8.5F) + 26.0F;
            float y = box[3] + 8.0F + (1.0F - this.fxNameT) * 6.0F;
            Gfx.glow(g, cx - w / 2.0F, y, w, 15.0F, 7.5F, 6.0F, Col.alpha(0xFF9B5CFF, 0.35F * this.fxNameT));
            Gfx.roundGradient(g, cx - w / 2.0F, y, w, 15.0F, 7.5F, Col.alpha(0xFF2A1752, 0.92F * this.fxNameT), Col.alpha(0xFF1A0F36, 0.92F * this.fxNameT));
            Gfx.roundOutline(g, cx - w / 2.0F, y, w, 15.0F, 7.5F, 0.6F, Col.alpha(0xFFC9A8FF, 0.55F * this.fxNameT));
            Gfx.textCentered(g, "✦ " + s, Ui.FB, cx, y + 3.4F, 8.5F, Col.alpha(0xFFFFFFFF, this.fxNameT));
        }

        // ipucu
        boolean over = this.overCharacter(mouseX, mouseY);
        float ha = (this.stage.dead ? 0.0F : 1.0F) * (over || this.pressing ? 0.85F : 0.45F);
        Gfx.textCentered(g, Ui.tr("lyricsflow.title.hint"), Ui.F, cx, this.vh - 13.0F, 7.5F, Col.alpha(0xFFD9CCFF, ha));
    }

    // tema değiştirme oku (sağ kenar)
    private float themeHover;
    private float themeLabel;
    private long themeAt;
    private float themeX;
    private float themeY;

    private void renderThemeButton(GuiGraphics g, float t, float dt, float intro, double mx, double my) {
        float r = 13.0F;
        this.themeX = this.vw - 12.0F - r - (1.0F - intro) * -30.0F;
        this.themeY = this.vh * 0.5F;
        boolean over = Math.hypot(mx - this.themeX, my - this.themeY) < r + 3.0F;
        this.themeHover += ((over ? 1.0F : 0.0F) - this.themeHover) * Math.min(1.0F, dt * 12.0F);
        float sinceChange = (System.nanoTime() - this.themeAt) / 1.0E9F;
        float showLabel = over || sinceChange < 1.6F ? 1.0F : 0.0F;
        this.themeLabel += (showLabel - this.themeLabel) * Math.min(1.0F, dt * 8.0F);
        float hv = this.themeHover;
        BackdropTheme th = TitleBackdrop.theme();
        int acc = 0xFF000000 | th.accent();
        float x = this.themeX;
        float y = this.themeY;
        float bob = (float)Math.sin(t * 2.4F) * 1.5F * (1.0F - hv);
        float pulse = 0.5F + 0.5F * (float)Math.sin(t * 2.4F);
        Gfx.blob(g, x, y, r * 2.2F, Col.alpha(acc, (0.18F + 0.12F * pulse + 0.2F * hv) * intro));
        Gfx.circle(g, x, y, r + 0.8F, Col.alpha(0xFFFFFFFF, (0.18F + 0.25F * hv) * intro));
        Gfx.circle(g, x, y, r, Col.alpha(Col.lerp(0xFF1C1238, acc, 0.25F + 0.35F * hv), 0.88F * intro));
        // ok (›)
        float ax = x - 2.0F + bob * 0.6F + hv * 1.5F;
        int ac = Col.alpha(0xFFFFFFFF, intro);
        Gfx.line(g, ax - 3.0F, y - 6.0F, ax + 3.5F, y, 2.2F, ac);
        Gfx.line(g, ax + 3.5F, y, ax - 3.0F, y + 6.0F, 2.2F, ac);

        // tema adı ve noktalar
        int n = BackdropTheme.ALL.length;
        int idx = java.util.Arrays.asList(BackdropTheme.ALL).indexOf(th);
        float da = intro * (0.45F + 0.55F * Math.max(hv, this.themeLabel));
        float dy = y + r + 9.0F;
        for (int i = 0; i < n; i++) {
            float dx = x + (i - (n - 1) / 2.0F) * 6.0F;
            boolean on = i == idx;
            Gfx.circle(g, dx, dy, on ? 2.0F : 1.4F, Col.alpha(on ? acc : 0xFFFFFFFF, (on ? 1.0F : 0.4F) * da));
        }

        float la = this.themeLabel * intro;
        if (la > 0.02F) {
            String name = Ui.tr("lyricsflow.title.theme." + th.key());
            String head = Ui.tr("lyricsflow.title.theme");
            float tw = Math.max(Gfx.textWidth(name, Ui.FB, 9.0F), Gfx.textWidth(head, Ui.F, 6.5F));
            float bx = x - r - 10.0F - tw - 16.0F + (1.0F - la) * 8.0F;
            float bw = tw + 16.0F;
            Gfx.roundGradient(g, bx, y - 13.0F, bw, 26.0F, 9.0F, Col.alpha(0xFF241848, 0.9F * la), Col.alpha(0xFF140C2C, 0.9F * la));
            Gfx.roundOutline(g, bx, y - 13.0F, bw, 26.0F, 9.0F, 0.6F, Col.alpha(acc, 0.5F * la));
            Gfx.text(g, head, Ui.F, bx + 8.0F, y - 9.5F, 6.5F, Col.alpha(0xFFB9B0DA, la));
            Gfx.text(g, name, Ui.FB, bx + 8.0F, y - 1.0F, 9.0F, Col.alpha(0xFFFFFFFF, la));
        }
    }

    private boolean overTheme(double mx, double my) {
        return Math.hypot(mx - this.themeX, my - this.themeY) < 16.0;
    }

    private void cycleTheme(int d) {
        TitleBackdrop.cycle(d);
        this.themeAt = System.nanoTime();
        dev.lyricsflow.gui.UiSounds.play(dev.lyricsflow.gui.UiSounds.CLICK, 1.0F);
    }

    // ------------------------------------------------------------------ giriş

    private boolean overCharacter(double mx, double my) {
        if (this.stage.dead) {
            return false;
        }

        float[] b = this.vbox();
        return mx >= b[0] - 4.0F && mx <= b[2] + 4.0F && my >= b[1] - 4.0F && my <= b[3] + 2.0F;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != 0) {
            return super.mouseClicked(e, doubleClick);
        }

        double mx = e.x() / this.k;
        double my = e.y() / this.k;
        if (this.panel.click(mx, my)) {
            return true;
        }

        if (this.overTheme(mx, my)) {
            this.cycleTheme(1);
            return true;
        }

        if (this.overCharacter(mx, my)) {
            this.pressing = true;
            this.dragged = false;
            this.downX = this.lastX = mx;
            this.downY = this.lastY = my;
            this.downAt = this.lastMove = System.nanoTime();
            this.stage.grab();
            return true;
        }

        return super.mouseClicked(e, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!this.pressing) {
            return super.mouseDragged(e, dx, dy);
        }

        long now = System.nanoTime();
        double mx = e.x() / this.k;
        double my = e.y() / this.k;
        if (Math.hypot(mx - this.downX, my - this.downY) > 4.0) {
            this.dragged = true;
        }

        float sec = Math.max(0.004F, (now - this.lastMove) / 1.0E9F);
        this.stage.drag((float)(mx - this.lastX), (float)(my - this.lastY), sec);
        this.lastX = mx;
        this.lastY = my;
        this.lastMove = now;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (!this.pressing) {
            return super.mouseReleased(e);
        }

        this.pressing = false;
        float held = (System.nanoTime() - this.downAt) / 1.0E9F;
        if (!this.dragged && held < 0.45F) {
            this.kill();
        } else {
            this.stage.release((System.nanoTime() - this.lastMove) / 1.0E9F);
        }

        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_TAB) {
            this.panel.move(1);
            return true;
        }

        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) {
            this.cycleTheme(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }

        if (key == GLFW.GLFW_KEY_UP) {
            this.panel.move(-1);
            return true;
        }

        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            this.panel.activate(this.panel.selected);
            return true;
        }

        return super.keyPressed(e);
    }

    /** İlk tıklamada kara delik (uzay temasına uyar); sonra her tıklamada farklı bir efekt. */
    private static final int FIRST_DEATH = 7;
    /** Karıştırılmış efekt sırası: hepsi bir kez oynamadan hiçbiri tekrar gelmez. */
    private static final java.util.ArrayDeque<Integer> DEATH_BAG = new java.util.ArrayDeque<>();
    private static int lastDeath = -1;

    private static int nextDeath() {
        if (lastDeath < 0) {
            lastDeath = FIRST_DEATH;
            return lastDeath;
        }

        if (DEATH_BAG.isEmpty()) {
            java.util.List<Integer> all = new java.util.ArrayList<>();
            for (int k = 1; k < DeathFx.COUNT; k++) {
                all.add(k);
            }

            java.util.Collections.shuffle(all);
            // yeni turun ilki bir öncekinin aynısı olmasın
            if (all.size() > 1 && all.get(0) == lastDeath) {
                java.util.Collections.swap(all, 0, all.size() - 1);
            }

            DEATH_BAG.addAll(all);
        }

        lastDeath = DEATH_BAG.poll();
        return lastDeath;
    }

    /** Karaktere tıklandı: sıradaki ölüm efektini oynatır. */
    private void kill() {
        if (this.stage.dead || DeathFx.menuBusy()) {
            return;
        }

        int kind = nextDeath();
        this.fxName = Ui.tr("lyricsflow.ui.death." + kind);
        this.stage.kill(Minecraft.getInstance(), kind);
    }

    static float ease(float x) {
        float u = 1.0F - x;
        return 1.0F - u * u * u;
    }

    static float clamp(float x) {
        return Math.max(0.0F, Math.min(1.0F, x));
    }
}
