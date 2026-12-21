package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.PrismBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prizma aurası "tüm vücut": üçüncü şahısta kendi karakterimiz eldeki desenle çizilir. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void lyricsflow$prismBody(LivingEntityRenderState state, boolean bodyVisible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (bodyVisible && cir.getReturnValue() != null && PrismBody.active()
            && state instanceof AvatarRenderState avatar && mc.player != null && avatar.id == mc.player.getId() && avatar.skin != null) {
            RenderType type = PrismBody.type(avatar.skin.body().texturePath());
            if (type != null) {
                cir.setReturnValue(type);
            }
        }
    }
}
