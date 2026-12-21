package dev.lyricsflow.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No Hurt Cam: hasar alınca ekran sallanmaz. */
@Mixin(GameRenderer.class)
public abstract class VisualsHurtCamMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$noHurtCam(PoseStack pose, float partialTick, CallbackInfo ci) {
        if (Visuals.noHurtCam()) {
            ci.cancel();
        }
    }
}
