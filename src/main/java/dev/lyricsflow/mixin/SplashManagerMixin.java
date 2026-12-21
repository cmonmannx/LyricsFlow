package dev.lyricsflow.mixin;

import dev.lyricsflow.gui.TitleDiscord;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.resources.SplashManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ana ekrandaki sarı dönen yazı her zaman "LyricsFlow Discord" olur. */
@Mixin(SplashManager.class)
public abstract class SplashManagerMixin {
    @Inject(method = "getSplash", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$splash(CallbackInfoReturnable<SplashRenderer> cir) {
        cir.setReturnValue(TitleDiscord.SPLASH);
    }
}
