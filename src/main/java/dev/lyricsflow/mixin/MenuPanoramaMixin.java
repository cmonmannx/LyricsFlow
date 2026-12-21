package dev.lyricsflow.mixin;

import dev.lyricsflow.gui.title.TitleBackdrop;
import dev.lyricsflow.gui.title.TitleScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dünya dışındaki menü ekranlarında (ayarlar, dünya seçimi, yükleme, kaydetme...) vanilla panorama yerine LyricsFlow arka planı. */
@Mixin(Screen.class)
public abstract class MenuPanoramaMixin {
    @Shadow
    public int width;
    @Shadow
    public int height;

    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$panorama(GuiGraphics g, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        // panoramayı yalnızca dünya dışı ekranlar ister; yükleme ve kaydetme ekranları dünya
        // yüklenirken de (level dolu) ister, o yüzden dünya kontrolü yapılmaz
        if (TitleScene.enabled()) {
            float t = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9F;
            TitleBackdrop.MENUS.render(g, this.width, this.height, this.height * 0.58F, this.width * 0.5F, t, this.width / 2, 0);
            ci.cancel();
        }
    }
}
