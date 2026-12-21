package dev.lyricsflow.render;

import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Crosshair {
    private static final int OUT = -1073741824;

    private Crosshair() {
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            LFConfig c = ConfigManager.get();
            float gs = (float)Math.max(1.0, mc.getWindow().getGuiScale());
            int W = mc.getWindow().getWidth();
            int H = mc.getWindow().getHeight();
            int cx = W / 2;
            int cy = H / 2;
            int t = clamp(c.crosshairThickness, 1, 8);
            int len = clamp(c.crosshairSize, 1, 24);
            int gap = clamp(c.crosshairGap, 0, 16);
            int color = c.crosshairRainbow ? rainbow() : c.crosshairColor | 0xFF000000;
            boolean out = c.crosshairOutline;
            int style = c.crosshairStyle;
            boolean dot = c.crosshairDot || style == 1 || style == 2;
            g.pose().pushMatrix();
            g.pose().scale(1.0F / gs, 1.0F / gs);

            for (int pass = out ? 0 : 1; pass <= 1; pass++) {
                int e = pass == 0 ? 1 : 0;
                int col = pass == 0 ? -1073741824 : color;
                switch (style) {
                    case 1:
                        break;
                    case 2:
                    default:
                        cross(g, cx, cy, t, len, gap, e, col, true);
                        break;
                    case 3:
                        cross(g, cx, cy, t, len, gap, e, col, false);
                        break;
                    case 4:
                        xShape(g, cx, cy, t, len, gap, e, col);
                        break;
                    case 5:
                        square(g, cx, cy, t, len, gap, e, col);
                        break;
                    case 6:
                        circle(g, cx, cy, t, len + gap, e, col);
                }

                if (dot && (gap != 0 || style != 0 && style != 2 && style != 3)) {
                    int d = t + 2;
                    rect(g, cx - d / 2, cy - d / 2, cx - d / 2 + d, cy - d / 2 + d, e, col);
                }
            }

            g.pose().popMatrix();
        }
    }

    private static void cross(GuiGraphics g, int cx, int cy, int t, int len, int gap, int e, int col, boolean top) {
        int x0 = cx - t / 2;
        int x1 = x0 + t;
        int y0 = cy - t / 2;
        int y1 = y0 + t;
        if (gap == 0) {
            rect(g, x0 - len, y0, x1 + len, y1, e, col);
            rect(g, x0, y1, x1, y1 + len, e, col);
            if (top) {
                rect(g, x0, y0 - len, x1, y0, e, col);
            }
        } else {
            rect(g, x0 - gap - len, y0, x0 - gap, y1, e, col);
            rect(g, x1 + gap, y0, x1 + gap + len, y1, e, col);
            rect(g, x0, y1 + gap, x1, y1 + gap + len, e, col);
            if (top) {
                rect(g, x0, y0 - gap - len, x1, y0 - gap, e, col);
            }
        }
    }

    private static void square(GuiGraphics g, int cx, int cy, int t, int len, int gap, int e, int col) {
        int s = gap + len;
        rect(g, cx - s, cy - s, cx + s, cy - s + t, e, col);
        rect(g, cx - s, cy + s - t, cx + s, cy + s, e, col);
        rect(g, cx - s, cy - s + t, cx - s + t, cy + s - t, e, col);
        rect(g, cx + s - t, cy - s + t, cx + s, cy + s - t, e, col);
    }

    private static void xShape(GuiGraphics g, int cx, int cy, int t, int len, int gap, int e, int col) {
        float hw = t * 0.7071F + e;
        float a = gap * 0.7071F - e;
        float b = (gap + len) * 0.7071F + e;
        int ext = (int)Math.ceil(b) + 1;

        for (int y = -ext; y < ext; y++) {
            float ay = Math.abs(y + 0.5F);
            if (!(ay < a) && !(ay > b)) {
                int p0 = Math.round(ay - hw);
                int p1 = Math.round(ay + hw);
                if (p0 <= 0) {
                    rect(g, cx - p1, cy + y, cx + p1, cy + y + 1, 0, col);
                } else {
                    rect(g, cx + p0, cy + y, cx + p1, cy + y + 1, 0, col);
                    rect(g, cx - p1, cy + y, cx - p0, cy + y + 1, 0, col);
                }
            }
        }
    }

    private static void circle(GuiGraphics g, int cx, int cy, int t, int r, int e, int col) {
        float ro = r + t / 2.0F + e;
        float ri = Math.max(0.0F, r - t / 2.0F - e);
        int ext = (int)Math.ceil(ro) + 1;

        for (int y = 0; y < ext; y++) {
            float yc = y + 0.5F;
            int start = -1;

            for (int x = 0; x <= ext; x++) {
                float xc = x + 0.5F;
                float d = (float)Math.sqrt(xc * xc + yc * yc);
                boolean in = x < ext && d <= ro && d >= ri;
                if (in && start < 0) {
                    start = x;
                }

                if (!in && start >= 0) {
                    rect(g, cx + start, cy + y, cx + x, cy + y + 1, 0, col);
                    rect(g, cx - x, cy + y, cx - start, cy + y + 1, 0, col);
                    rect(g, cx + start, cy - y - 1, cx + x, cy - y, 0, col);
                    rect(g, cx - x, cy - y - 1, cx - start, cy - y, 0, col);
                    start = -1;
                }
            }
        }
    }

    private static void rect(GuiGraphics g, int x0, int y0, int x1, int y1, int e, int col) {
        if (x1 > x0 && y1 > y0) {
            g.fill(x0 - e, y0 - e, x1 + e, y1 + e, col);
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    private static int rainbow() {
        float h = (float)(System.currentTimeMillis() % 3000L) / 3000.0F * 6.0F;
        int i = (int)h % 6;
        float f = h - (int)h;
        float s = 0.85F;
        float q = 1.0F - f * s;
        float p = 1.0F - s;
        float u = 1.0F - (1.0F - f) * s;
        float r;
        float gr;
        float bl;
        switch (i) {
            case 0:
                r = 1.0F;
                gr = u;
                bl = p;
                break;
            case 1:
                r = q;
                gr = 1.0F;
                bl = p;
                break;
            case 2:
                r = p;
                gr = 1.0F;
                bl = u;
                break;
            case 3:
                r = p;
                gr = q;
                bl = 1.0F;
                break;
            case 4:
                r = u;
                gr = p;
                bl = 1.0F;
                break;
            default:
                r = 1.0F;
                gr = p;
                bl = q;
        }

        return 0xFF000000 | (int)(r * 255.0F) << 16 | (int)(gr * 255.0F) << 8 | (int)(bl * 255.0F);
    }
}
