package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TotemParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem parçacığının rengi (Tek renk / Gökkuşağı biçimleri). */
@Mixin(TotemParticle.class)
public abstract class VisualsTotemParticleMixin extends SimpleAnimatedParticle {
    protected VisualsTotemParticleMixin(ClientLevel level, double x, double y, double z, SpriteSet sprites, float gravity) {
        super(level, x, y, z, sprites, gravity);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lyricsflow$color(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, CallbackInfo ci) {
        float[] col = Visuals.totemParticleColor(this.random.nextFloat(), this.random.nextFloat());
        if (col != null) {
            this.setColor(col[0], col[1], col[2]);
        }
    }
}
