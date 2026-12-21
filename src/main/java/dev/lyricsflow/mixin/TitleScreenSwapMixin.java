package dev.lyricsflow.mixin;

import dev.lyricsflow.gui.title.TitleScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla ana menü yerine LyricsFlow'un karakter sahneli ana menüsünü açar. */
@Mixin(Minecraft.class)
public abstract class TitleScreenSwapMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$title(Screen screen, CallbackInfo ci) {
        Minecraft mc = (Minecraft)(Object)this;
        // ekran kapanırken dünya yoksa oyun kendisi vanilla ana menüyü açar: onu da yakala
        boolean toTitle = screen instanceof TitleScreen || screen == null && mc.level == null;
        if (toTitle && TitleScene.enabled()) {
            ci.cancel();
            mc.setScreen(new TitleScene());
        }
    }
}
