package dev.lyricsflow.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.render.Chroma;
import dev.lyricsflow.render.Proj;
import dev.lyricsflow.render.ScreenshotHelper;
import dev.lyricsflow.util.Anim;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V",
            shift = Shift.AFTER
        ),
        require = 0
    )
    private void lyricsflow$chroma(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (ConfigManager.get().enabled) {
            if (dev.lyricsflow.render.IrisCompat.shadersOn()) {
                Chroma.drawEffectsLate();
            }

            Chroma.apply(this.resourcePool);
            if (Chroma.deferred) {
                Chroma.drawLate();
            }

            Chroma.drawGhost();
        }
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void lyricsflow$captureFov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
        GameRenderer self = (GameRenderer)(Object)this;
        if (!self.isPanoramicMode()) {
            float vanilla = cir.getReturnValueF();
            float fov = dev.lyricsflow.fx.View.fov(vanilla, useFovSetting);
            if (fov != vanilla) {
                cir.setReturnValue(fov);
            }
        }

        if (useFovSetting) {
            Proj.fovFromRenderer = cir.getReturnValueF();
        }
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void lyricsflow$frameStart(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        Anim.beginFrame();
    }

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void lyricsflow$afterRender(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        ScreenshotHelper.afterFrame();
    }
}
