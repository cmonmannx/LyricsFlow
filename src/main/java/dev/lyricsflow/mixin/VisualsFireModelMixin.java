package dev.lyricsflow.mixin;

import dev.lyricsflow.fx.Visuals;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Soğuk ateş renginde yerdeki ateş, ruh ateşi modeliyle çizilir (renk onun üstüne boyanır). */
@Mixin(BlockModelShaper.class)
public abstract class VisualsFireModelMixin {
    @Shadow
    public abstract BlockStateModel getBlockModel(BlockState state);

    @Inject(method = "getBlockModel", at = @At("HEAD"), cancellable = true)
    private void lyricsflow$coolFire(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
        if (state.is(Blocks.FIRE) && Visuals.coolFire() && !state.getValue(FireBlock.NORTH) && !state.getValue(FireBlock.EAST)
            && !state.getValue(FireBlock.SOUTH) && !state.getValue(FireBlock.WEST) && !state.getValue(FireBlock.UP)) {
            cir.setReturnValue(this.lyricsflow$low(this.getBlockModel(Blocks.SOUL_FIRE.defaultBlockState())));
        }
    }

    /** Low Fire: yerdeki ateş (normal ve ruh ateşi) alçak çizilir. */
    @Inject(method = "getBlockModel", at = @At("RETURN"), cancellable = true)
    private void lyricsflow$lowFire(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
        if ((state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) && !(cir.getReturnValue() instanceof dev.lyricsflow.fx.LowFireModel)) {
            cir.setReturnValue(this.lyricsflow$low(cir.getReturnValue()));
        }
    }

    private BlockStateModel lyricsflow$low(BlockStateModel model) {
        float s = Visuals.fireBlockScale();
        return s < 0.999F && model != null ? dev.lyricsflow.fx.LowFireModel.of(model, s) : model;
    }
}
