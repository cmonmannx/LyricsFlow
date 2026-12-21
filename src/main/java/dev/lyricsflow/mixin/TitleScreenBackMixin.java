package dev.lyricsflow.mixin;

import dev.lyricsflow.gui.title.TitleScene;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Normal Minecraft ana menüsünün sol üstüne LyricsFlow menüsüne dönüş düğmesi. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenBackMixin extends Screen {
    protected TitleScreenBackMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void lyricsflow$back(CallbackInfo ci) {
        if (Boolean.getBoolean("lyricsflow.vanillaTitle")) {
            return;
        }

        this.addRenderableWidget(Button.builder(Component.literal("♪ ").append(Component.translatable("lyricsflow.title.back")), b -> TitleScene.useVanilla(false))
            .bounds(6, 6, 120, 20)
            .build());
    }
}
