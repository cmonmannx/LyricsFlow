package dev.lyricsflow.gui;

import dev.lyricsflow.LyricsFlow;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Ana ekrandaki sarı yazı (splash) "LyricsFlow Discord" olur; yazının üstüne tıklayınca Discord açılır.
 * Tıklama alanı görünmezdir, sarı yazının durduğu yeri (logonun sağ altı) kaplar.
 */
public final class TitleDiscord extends AbstractWidget {
    public static final String TEXT = "LyricsFlow Discord";
    public static final SplashRenderer SPLASH = new SplashRenderer(Component.literal(TEXT).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFFFF00)));
    private final Screen screen;

    private TitleDiscord(Screen screen, int x, int y, int w, int h) {
        super(x, y, w, h, Component.literal(TEXT));
        this.screen = screen;
    }

    /** Sarı yazı ekranın ortasının 123 sağında, üstten 69 aşağıda, -20 derece eğik çizilir. */
    public static void attach(Screen screen, int width) {
        if (screen instanceof TitleScreen) {
            net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(new TitleDiscord(screen, width / 2 + 68, 50, 112, 36));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        ConfirmLinkScreen.confirmLinkNow(this.screen, LyricsFlow.SERVER_URL);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        out.add(NarratedElementType.TITLE, Component.literal(TEXT));
    }
}
