package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.render.Knives;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Üçüncü şahısta elde tutulan silahın yerine seçili bıçak görünümünü çizer. */
@Mixin(ItemInHandLayer.class)
public abstract class KnifeHandLayerMixin {
    @WrapOperation(
        method = "submitArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
        )
    )
    private void lyricsflow$knife(
        ItemStackRenderState item,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light,
        int overlay,
        int outline,
        Operation<Void> original,
        ArmedEntityRenderState state,
        ItemStackRenderState itemState,
        ItemStack stack,
        HumanoidArm arm
    ) {
        // emote sırasında eller barda: elde eşya çizilmez
        if (state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState av && dev.lyricsflow.fx.Emotes.appliesTo(av.id)) {
            return;
        }

        boolean drawn = false;
        try {
            drawn = Knives.thirdPerson(state, stack, arm, pose, collector, light);
        } catch (Throwable ignored) {
        }

        if (!drawn) {
            original.call(item, pose, collector, light, overlay, outline);
        }
    }
}
