package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.Freelook;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freelook: fare hareketi karakteri değil yalnızca kamerayı döndürür. */
@Mixin(Entity.class)
public abstract class FreelookEntityMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$freelook(double dx, double dy, CallbackInfo ci) {
        if ((Object)this == Minecraft.getInstance().player && Freelook.turn(dx, dy)) {
            ci.cancel();
        }
    }
}
