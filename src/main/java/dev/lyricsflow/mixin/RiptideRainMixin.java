package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lyricsflow.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class RiptideRainMixin {
    @Inject(method = "setupRotations", at = @At("TAIL"), require = 0)
    private void lyricsflow$riptideRain(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose, @Local(argsOnly = true) LivingEntityRenderState state) {
        if (pose != null && state != null) {
            if (ConfigManager.get().enabled && ConfigManager.get().riptideRain) {
                if (state instanceof AvatarRenderState) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.level != null) {
                        if (!(mc.level.getRainLevel(1.0F) <= 0.02F)) {
                            float spin = (float)(System.nanoTime() / 1000000L % 720L) / 2.0F;
                            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                            pose.mulPose(Axis.YP.rotationDegrees(spin));
                        }
                    }
                }
            }
        }
    }
}
