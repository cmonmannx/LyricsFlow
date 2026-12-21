package dev.lyricsflow.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.anim.MenuPose;
import dev.lyricsflow.fx.Fairy;
import net.minecraft.world.entity.Avatar;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menü hareketlerinin kök kısmı (yer değiştirme, sıçrama, kendi etrafında dönme). */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(
        method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
        at = @At("TAIL")
    )
    private void lyricsflow$menuRoot(AvatarRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        if (MenuPose.appliesTo(state.id)) {
            MenuPose.applyRoot(poseStack);
        } else if (dev.lyricsflow.fx.Emotes.appliesTo(state.id)) {
            dev.lyricsflow.fx.Emotes.applyRoot(poseStack, bodyRot);
        }
    }

    /** Peri kendi derini giyer, kanatlarını çırpar. */
    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL")
    )
    private void lyricsflow$fairy(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        // LyricsFlow kullanan oyuncunun isim etiketinde rozet
        if (state.nameTag != null && avatar instanceof net.minecraft.client.player.AbstractClientPlayer p) {
            state.nameTag = dev.lyricsflow.render.UserBadge.decorate(state.nameTag, p.getUUID(), p.getGameProfile().name());
        }
        Fairy.decorate(state, partialTick);
        // gösteri hareketlerinde eller boş: kılıç, ok gibi gösteri eşyaları elle karışmasın
        if (MenuPose.appliesTo(state.id) && MenuPose.current() != null && MenuPose.isShow(MenuPose.current()) || dev.lyricsflow.fx.Emotes.showing(state.id)) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            state.rightHandItemStack = net.minecraft.world.item.ItemStack.EMPTY;
            state.leftHandItemStack = net.minecraft.world.item.ItemStack.EMPTY;
            state.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
            state.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        }
    }
}
