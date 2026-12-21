package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.fx.Inspect;
import dev.lyricsflow.fx.Prism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Birinci şahıs eller: görüş ayarları, silah inceleme hareketi ve prizma aurasının yakalanması. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private ItemStack mainHandItem;
    @Shadow
    private ItemStack offHandItem;
    @Shadow
    private float mainHandHeight;
    @Shadow
    private float oMainHandHeight;
    @Shadow
    private float offHandHeight;
    @Shadow
    private float oOffHandHeight;

    @Inject(
        method = "renderArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
        )
    )
    private void lyricsflow$inspect(
        AbstractClientPlayer player,
        float partialTick,
        float pitch,
        InteractionHand hand,
        float swing,
        ItemStack stack,
        float equip,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light,
        CallbackInfo ci
    ) {
        dev.lyricsflow.fx.View.item(pose, player, hand);
        Inspect.apply(pose, hand, stack);
    }

    @WrapOperation(
        method = "renderArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
        )
    )
    private void lyricsflow$knife(
        ItemInHandRenderer self,
        net.minecraft.world.entity.LivingEntity entity,
        ItemStack stack,
        net.minecraft.world.item.ItemDisplayContext ctx,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light,
        Operation<Void> original
    ) {
        boolean drawn = false;
        try {
            drawn = dev.lyricsflow.render.Knives.firstPerson(entity, stack, ctx, pose, collector, light);
        } catch (Throwable ignored) {
        }

        if (!drawn) {
            original.call(self, entity, stack, ctx, pose, collector, light);
        }
    }

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void lyricsflow$frame(CallbackInfo ci) {
        Inspect.frame();
    }

    @Inject(
        method = "renderArmWithItem",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER)
    )
    private void lyricsflow$viewmodel(
        AbstractClientPlayer player,
        float partialTick,
        float pitch,
        InteractionHand hand,
        float swing,
        ItemStack stack,
        float equip,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light,
        CallbackInfo ci
    ) {
        dev.lyricsflow.fx.View.arm(pose, player, hand);
    }

    @Inject(method = "renderPlayerArm", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$hideArm(CallbackInfo ci) {
        if (dev.lyricsflow.fx.View.hideArm()) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void lyricsflow$noEquip(CallbackInfo ci) {
        if (dev.lyricsflow.fx.View.noEquip() && this.minecraft.player != null) {
            this.mainHandItem = this.minecraft.player.getMainHandItem();
            this.offHandItem = this.minecraft.player.getOffhandItem();
            this.mainHandHeight = 1.0F;
            this.oMainHandHeight = 1.0F;
            this.offHandHeight = 1.0F;
            this.oOffHandHeight = 1.0F;
        }
    }

    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$noEquipUse(CallbackInfo ci) {
        if (dev.lyricsflow.fx.View.noEquip()) {
            ci.cancel();
        }
    }

    @WrapOperation(
        method = "renderHandsWithItems",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V")
    )
    private void lyricsflow$prism(FeatureRenderDispatcher features, Operation<Void> original) {
        if (!Prism.begin()) {
            original.call(features);
            return;
        }

        boolean drawn = false;
        try {
            original.call(features);
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
            drawn = true;
        } finally {
            Prism.end(drawn);
        }
    }
}
