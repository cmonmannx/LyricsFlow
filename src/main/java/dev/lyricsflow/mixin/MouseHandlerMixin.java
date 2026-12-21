package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.CreamKeys;
import dev.lyricsflow.fx.QuickAdjust;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creamkeys: fare tıklama sesi. Hızlı ayar: orta tuş + teker ile el eşyası boyutu ve FOV. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$button(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        CreamKeys.mouse(action);
        if (window == this.minecraft.getWindow().handle() && action != 2 && QuickAdjust.button(this.minecraft, info.button(), action == 1)) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$scroll(long window, double x, double y, CallbackInfo ci) {
        if (window == this.minecraft.getWindow().handle() && (QuickAdjust.scroll(this.minecraft, y) || dev.lyricsflow.fx.Zoom.scroll(this.minecraft, y))) {
            ci.cancel();
        }
    }

    /** Zoom açıkken fare dönüşü yakınlıkla orantılı yavaşlar. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
        method = "turnPlayer",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V")
    )
    private void lyricsflow$zoomTurn(
        net.minecraft.client.player.LocalPlayer player, double dx, double dy, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original
    ) {
        double k = dev.lyricsflow.fx.Zoom.sens();
        original.call(player, dx * k, dy * k);
    }
}
