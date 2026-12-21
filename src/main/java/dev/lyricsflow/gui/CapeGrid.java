package dev.lyricsflow.gui;

import dev.lyricsflow.anim.MenuPose;
import dev.lyricsflow.cape.Capes;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.render.Themes;
import dev.lyricsflow.util.Anim;
import dev.lyricsflow.util.Col;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Kozmetik sekmesindeki pelerin seçimi: ilk kutu pelerinsiz, sonra kütüphane ve katalog. */
final class CapeGrid extends Ui.Widget {
    private static final float CH = 78.0F;
    private static final float GAP = 6.0F;
    private static final float MIN_W = 52.0F;
    private final List<Capes.Cape> items = new ArrayList<>();
    private float[] hov;
    private int cols = 1;

    CapeGrid() {
        Capes.reload();
        Capes.ensureCatalog();
        this.items.add(null);
        this.items.addAll(Capes.all());
        this.hov = new float[this.items.size()];
    }

    @Override
    protected boolean interactive() {
        return true;
    }

    @Override
    protected float measure(float w) {
        this.cols = Math.max(1, (int)((w + GAP) / (MIN_W + GAP)));
        int rows = (this.items.size() + this.cols - 1) / this.cols;
        return rows * (CH + GAP) + 4.0F;
    }

    private float cellW() {
        return (this.w - GAP * (this.cols - 1)) / this.cols;
    }

    private static boolean isSelected(Capes.Cape cape) {
        Capes.Cape current = Capes.selected();
        return cape == null ? current == null : current != null && current.id().equals(cape.id());
    }

    @Override
    public void render(GuiGraphics g, float ox, float oy, double mx, double my, float a) {
        float cw = this.cellW();

        for (int i = 0; i < this.items.size(); i++) {
            Capes.Cape cape = this.items.get(i);
            float x = ox + this.x + i % this.cols * (cw + GAP);
            float y = oy + this.y + i / this.cols * (CH + GAP);
            boolean over = Ui.inside(mx, my, x, y, cw, CH);
            boolean on = isSelected(cape);
            this.hov[i] = Anim.approach(this.hov[i], over ? 1.0F : 0.0F, 14.0F);
            Gfx.round(g, x, y, cw, CH, 8.0F, Col.alpha(Col.lerp(Ui.CARD_HOVER, Ui.BTN, this.hov[i]), a));
            if (on) {
                Gfx.roundOutline(g, x, y, cw, CH, 8.0F, 1.4F, Col.alpha(Themes.accent(), a));
            }

            // Pelerinin dış yüzü 10x16 oranında.
            float ih = 46.0F;
            float iw = ih * 10.0F / 16.0F;
            float ix = x + (cw - iw) / 2.0F;
            float iy = y + 6.0F - this.hov[i] * 1.5F;
            if (cape == null) {
                Icons.draw(g, "close", x + cw / 2.0F, iy + ih / 2.0F, 16.0F, Col.alpha(-9541498, a));
            } else {
                Identifier tex = Capes.texture(cape);
                if (tex != null) {
                    int tw = Capes.texW(cape);
                    int th = Capes.texH(cape);
                    int u = Math.round(tw / 64.0F);
                    int v = Math.round(th / 32.0F);
                    Gfx.round(g, ix - 2.0F, iy - 2.0F, iw + 4.0F, ih + 4.0F, 3.0F, Col.alpha(0x40000000, a));
                    Gfx.imageRegion(g, tex, tw, th, u, v, u * 10, v * 16, ix, iy, iw, ih, Col.alpha(-1, a));
                } else {
                    float pulse = 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() / 250.0 + i);
                    Gfx.round(g, ix, iy, iw, ih, 3.0F, Col.alpha(0x30FFFFFF, a * (0.4F + 0.4F * pulse)));
                }
            }

            String name = cape == null ? Ui.tr("lyricsflow.capes.none") : cape.name();
            name = Gfx.ellipsize(name, Ui.FB, 6.2F, cw - 6.0F);
            Gfx.textCentered(g, name, Ui.FB, x + cw / 2.0F, y + CH - 14.0F, 6.2F, Col.alpha(on ? -856070 : -6515020, a));
        }
    }

    @Override
    public boolean click(double mx, double my, float ox, float oy) {
        float cw = this.cellW();

        for (int i = 0; i < this.items.size(); i++) {
            float x = ox + this.x + i % this.cols * (cw + GAP);
            float y = oy + this.y + i / this.cols * (CH + GAP);
            if (Ui.inside(mx, my, x, y, cw, CH)) {
                Capes.Cape cape = this.items.get(i);
                if (cape != null && !Capes.ready(cape)) {
                    Capes.ensureCatalog();
                    return true;
                }

                Capes.select(cape == null ? null : cape.id());
                if (cape != null) {
                    // Karakter arkasını dönüp yeni pelerini göstersin.
                    MenuPose.showBack();
                }

                UiSounds.play(UiSounds.CLICK, 1.0F + i % 5 * 0.02F);
                return true;
            }
        }

        return false;
    }
}
