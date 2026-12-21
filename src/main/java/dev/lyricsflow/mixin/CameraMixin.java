package dev.lyricsflow.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lyricsflow.fx.Freelook;
import dev.lyricsflow.gui.MenuCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** LyricsFlow menüsü açıkken kamerayı karakterin önüne, yakına ve hafif yana alır. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void move(float zoom, float dy, float dx);

    @Shadow
    protected abstract float getMaxZoom(float distance);

    @Shadow
    public abstract float yRot();

    @Shadow
    public abstract float xRot();

    /** Freelook: tuşu her karede oku (tick'te okumak 50 ms gecikme verir). */
    @Inject(method = "setup", at = @At("HEAD"))
    private void lyricsflow$freelookUpdate(Level level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        Freelook.update(Minecraft.getInstance());
    }

    /** Freelook açıkken kamera karakterin değil serbest bakışın açısını kullanır. */
    @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float lyricsflow$freelookYaw(Entity entity, float partialTick, Operation<Float> original) {
        float v = original.call(entity, partialTick);
        return Freelook.controlsCamera() && entity == Minecraft.getInstance().player && !MenuCamera.active() ? Freelook.yaw(v) : v;
    }

    @WrapOperation(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float lyricsflow$freelookPitch(Entity entity, float partialTick, Operation<Float> original) {
        float v = original.call(entity, partialTick);
        return Freelook.controlsCamera() && entity == Minecraft.getInstance().player && !MenuCamera.active() ? Freelook.pitch(v) : v;
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void lyricsflow$menuCamera(Level level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        if (!MenuCamera.active() || !detached || !mirrored || entity.isPassenger()) {
            return;
        }

        float e = MenuCamera.progress();
        float scale = entity instanceof LivingEntity living ? living.getScale() : 1.0F;
        double x = Mth.lerp(partialTick, entity.xo, entity.getX());
        double y = Mth.lerp(partialTick, entity.yo, entity.getY()) + entity.getBbHeight() * MenuCamera.LOOK_HEIGHT;
        double z = Mth.lerp(partialTick, entity.zo, entity.getZ());
        // Karakterin yüzüne bak (yaw + 180), hafif aşağı eğik
        float yaw = entity.getViewYRot(partialTick) + 180.0F;
        this.setRotation(yaw, MenuCamera.PITCH);
        this.setPosition(x, y, z);
        float dist = Mth.lerp(e, MenuCamera.START_DISTANCE, MenuCamera.DISTANCE) * scale;
        // getMaxZoom blokları hesaba katar: arkada duvar varsa kamera yaklaşır
        this.move(-this.getMaxZoom(dist), 0.0F, 0.0F);
        // Kamera yerinde biraz döner: karakter ekranın soluna kayar, sağ taraf menüye kalır
        this.setRotation(this.yRot() + MenuCamera.sideYaw(Minecraft.getInstance()) * e, this.xRot());
    }
}
