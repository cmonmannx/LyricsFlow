package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.feature.FlameFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Yanan oyuncu ve varlıkların üstündeki alev: ateş rengiyle boyanır. */
@Mixin(FlameFeatureRenderer.class)
public abstract class VisualsFlameMixin {
    @ModifyArg(
        method = "renderFlame",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/AtlasManager;get(Lnet/minecraft/client/resources/model/Material;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;")
    )
    private net.minecraft.client.resources.model.Material lyricsflow$flameSprite(net.minecraft.client.resources.model.Material m) {
        return Visuals.fireMaterial(m);
    }

    @ModifyArg(
        method = "fireVertex",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private static int lyricsflow$flameColor(int argb) {
        int tint = Visuals.fireTint();
        return tint != 0 ? 0xFF000000 | tint : argb;
    }
}
