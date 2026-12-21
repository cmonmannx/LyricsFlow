package dev.lyricsflow.mixin;

import dev.lyricsflow.anim.MenuPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menü açıkken kendi karakterimizin kol, bacak, kafa ve gövdesini hareketlerle sürer (pelerin ve zırh da izler). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void lyricsflow$menuPose(HumanoidRenderState state, CallbackInfo ci) {
        if (state instanceof AvatarRenderState avatar && MenuPose.appliesTo(avatar.id)) {
            MenuPose.applyModel((HumanoidModel<?>)(Object)this);
        } else if (state instanceof AvatarRenderState emoting && dev.lyricsflow.fx.Emotes.appliesTo(emoting.id)) {
            dev.lyricsflow.fx.Emotes.applyModel((HumanoidModel<?>)(Object)this);
        }
    }
}
