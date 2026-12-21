package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Totem patlaması: parçacık biçimi ve miktarı. */
@Mixin(ClientPacketListener.class)
public abstract class VisualsTotemPopMixin {
    @WrapOperation(
        method = "handleEntityEvent",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V")
    )
    private void lyricsflow$totemPop(ParticleEngine engine, Entity entity, ParticleOptions options, int count, Operation<Void> op) {
        if (options != ParticleTypes.TOTEM_OF_UNDYING) {
            op.call(engine, entity, options, count);
        } else if (Visuals.totemBurst()) {
            Visuals.burst(entity, count);
        } else if (Visuals.totemStyle() != Visuals.STYLE_NONE) {
            op.call(engine, entity, Visuals.totemParticle(options), Visuals.totemCount(count));
        }
    }
}
