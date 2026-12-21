package dev.lyricsflow.mixin;

import dev.lyricsflow.anim.MenuPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menü hareketlerinde pelerin dönüşte ve sıçrayışta havalanır. */
@Mixin(PlayerCapeModel.class)
public abstract class PlayerCapeModelMixin {
    @Shadow
    @Final
    private ModelPart cape;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void lyricsflow$capeLift(AvatarRenderState state, CallbackInfo ci) {
        if (MenuPose.appliesTo(state.id)) {
            // Pelerinin son dönüşü Y'de 180° olduğu için ters işaret: geriye doğru kalkar.
            this.cape.rotateBy(new Quaternionf().rotationX(-MenuPose.capeLift()));
        }
    }
}
