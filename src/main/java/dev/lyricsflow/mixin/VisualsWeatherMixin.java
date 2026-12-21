package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Yağmur: gizleme (görüntü + sıçrama + ses), renk ve gerçekçi yağmur (saydam, hızlı sütunlar). */
@Mixin(WeatherEffectRenderer.class)
public abstract class VisualsWeatherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$hideRain(CallbackInfo ci) {
        if (Visuals.hideRain()) {
            ci.cancel();
        }
    }

    @Inject(method = "tickRainParticles", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$hideRainTick(CallbackInfo ci) {
        if (Visuals.hideRain()) {
            ci.cancel();
        }
    }

    /** Yağmur geçişinde dördüncü parametre 1.0, karda 0.8: yalnızca yağmur boyanır. */
    @ModifyArg(
        method = "renderInstances",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private int lyricsflow$rainColor(int argb, @Local(argsOnly = true, ordinal = 0) float alphaScale) {
        return alphaScale > 0.9F ? Visuals.rainColumnColor(argb) : argb;
    }

    @ModifyArg(
        method = "createRainColumnInstance",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WeatherEffectRenderer$ColumnInstance;<init>(IIIIFFI)V"),
        index = 5
    )
    private float lyricsflow$rainSpeed(float vOffset) {
        return vOffset * Visuals.rainSpeed();
    }
}
