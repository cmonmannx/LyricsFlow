package dev.lyricsflow.mixin;

import dev.lyricsflow.cape.Capes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void lyricsflow$cape(CallbackInfoReturnable<PlayerSkin> cir) {
        cir.setReturnValue(Capes.apply((AbstractClientPlayer)(Object)this, cir.getReturnValue()));
    }
}
