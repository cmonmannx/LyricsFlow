package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.lyricsflow.fx.CreamKeys;
import dev.lyricsflow.render.ScreenshotHelper;
import java.io.File;
import java.util.function.Consumer;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @WrapOperation(
        method = "keyPress",
        require = 0,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V"
        )
    )
    private void lyricsflow$delayScreenshot(File dir, RenderTarget target, Consumer<Component> done, Operation<Void> original) {
        if (!ScreenshotHelper.defer(() -> original.call(dir, target, done))) {
            original.call(dir, target, done);
        }
    }

    /** Creamkeys: tuş sesi. */
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void lyricsflow$keySound(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window == net.minecraft.client.Minecraft.getInstance().getWindow().handle()) {
            CreamKeys.key(event.key(), action);
        }
    }
}
