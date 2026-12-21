package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ekrandaki ateş (alçak + renk) ve totem animasyonunun boyutu. */
@Mixin(ScreenEffectRenderer.class)
public abstract class VisualsScreenEffectMixin {
    @ModifyArg(
        method = "renderScreenEffect",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/MaterialSet;get(Lnet/minecraft/client/resources/model/Material;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;")
    )
    private net.minecraft.client.resources.model.Material lyricsflow$fireSprite(net.minecraft.client.resources.model.Material m) {
        return Visuals.fireMaterial(m);
    }

    @ModifyArg(
        method = "renderFire",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
        index = 1
    )
    private static float lyricsflow$lowFire(float y) {
        return y - Visuals.fireDrop();
    }

    @WrapOperation(
        method = "renderFire",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private static VertexConsumer lyricsflow$fireColor(VertexConsumer vc, float r, float g, float b, float a, Operation<VertexConsumer> op) {
        int tint = Visuals.fireTint();
        if (tint != 0) {
            r *= (tint >> 16 & 255) / 255.0F;
            g *= (tint >> 8 & 255) / 255.0F;
            b *= (tint & 255) / 255.0F;
        }

        return op.call(vc, r, g, b, a);
    }

    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$hideTotem(PoseStack pose, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
        if (Visuals.totemScale() <= 0.001F) {
            ci.cancel();
        }
    }

    @Inject(
        method = "renderItemActivationAnimation",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", shift = At.Shift.AFTER)
    )
    private void lyricsflow$totemSize(PoseStack pose, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
        float s = Visuals.totemScale();
        if (s != 1.0F) {
            pose.scale(s, s, s);
        }
    }
}
