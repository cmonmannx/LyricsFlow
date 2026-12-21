package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.lyricsflow.fx.View;
import net.minecraft.client.renderer.CachedPerspectiveProjectionMatrixBuffer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Görüntü oranı (stretch): dünya seçilen oranla çizilip pencereye yayılır; eller isteğe bağlı. */
@Mixin(GameRenderer.class)
public abstract class ViewProjectionMixin {
    @ModifyArg(
        method = "getProjectionMatrix",
        at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;", remap = false),
        index = 1
    )
    private float lyricsflow$aspect(float window) {
        return View.aspect(window);
    }

    @WrapOperation(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/CachedPerspectiveProjectionMatrixBuffer;getBuffer(IIF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
        )
    )
    private GpuBufferSlice lyricsflow$handAspect(CachedPerspectiveProjectionMatrixBuffer buffer, int width, int height, float fov, Operation<GpuBufferSlice> original) {
        float window = (float)width / Math.max(1, height);
        float aspect = View.handAspect(window);
        int w = aspect == window ? width : Math.max(1, Math.round(height * aspect));
        return original.call(buffer, w, height, fov);
    }
}
