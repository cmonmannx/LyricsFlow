package dev.lyricsflow.gui.title;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;

/** Ana menü sahnesinin ekrandaki yeri; sahnenin kendisi her karede yeniden çizilir. */
record TitleSceneState(Stage stage, int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
    implements PictureInPictureRenderState {
}
