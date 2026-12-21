package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Full Bright: ışık haritasında parlaklığı (gamma) en üste çeker. */
@Mixin(LightTexture.class)
public abstract class VisualsLightMixin {
    @ModifyExpressionValue(
        method = "updateLightTexture",
        at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0),
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;"))
    )
    private float lyricsflow$fullBright(float gamma) {
        return Visuals.fullBright() ? 16.0F : gamma;
    }
}
