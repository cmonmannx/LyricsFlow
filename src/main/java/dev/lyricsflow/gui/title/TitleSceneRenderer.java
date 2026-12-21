package dev.lyricsflow.gui.title;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.LyricsFlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;

/** Ana menü sahnesini perspektif kamerayla ayrı bir dokuya çizer; doku sonra arayüze yapıştırılır. */
public final class TitleSceneRenderer extends PictureInPictureRenderer<TitleSceneState> {
    private final PerspectiveProjectionMatrixBuffer projection = new PerspectiveProjectionMatrixBuffer("lyricsflow title scene");
    private boolean failed;

    public TitleSceneRenderer(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @Override
    public Class<TitleSceneState> getRenderStateClass() {
        return TitleSceneState.class;
    }

    @Override
    protected void renderToTexture(TitleSceneState state, PoseStack poseStack) {
        Minecraft mc = Minecraft.getInstance();
        RenderSystem.backupProjectionMatrix();
        try {
            RenderSystem.setProjectionMatrix(this.projection.getBuffer(state.stage().proj), ProjectionType.PERSPECTIVE);
            mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            state.stage().draw(mc, this.bufferSource);
        } catch (Throwable e) {
            if (!this.failed) {
                this.failed = true;
                LyricsFlow.LOG.warn("Ana menü sahnesi çizilemedi", e);
            }
        } finally {
            this.bufferSource.endBatch();
            RenderSystem.restoreProjectionMatrix();
        }
    }

    @Override
    protected String getTextureLabel() {
        return "lyricsflow title scene";
    }

    @Override
    public void close() {
        super.close();
        this.projection.close();
    }
}
