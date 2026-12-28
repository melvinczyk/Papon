package com.groid.papon.mixin;

import com.groid.papon.client.Cinematic;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game leaves out whoever stands in a chunk it has not built, and it only keeps those round the camera: with the camera out by the moon the whole bowl was "not built", and the serpents, his
 * band and the stands were gone from every such shot at a render distance under 12 or so (2026-12-28, the user). In his cutscenes everybody is drawn wherever the camera is.
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class LevelRendererMixin {
    @Inject(method = {"m_202430_(Lnet/minecraft/core/BlockPos;)Z", "isChunkCompiled(Lnet/minecraft/core/BlockPos;)Z"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void papon$drawn(BlockPos at, CallbackInfoReturnable<Boolean> answer) {
        if (Cinematic.drawsAll()) answer.setReturnValue(true);
    }

    // And what is built stays built round where you stand, as the plain game has it: with another mod's camera change the bowl was thrown away at every shot of the moon, and came back in pieces.

    @ModifyArg(method = {"m_194338_", "setupRender"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;m_110850_(DD)V", remap = false), index = 0, remap = false, require = 0)
    private double papon$x(double x) { return Cinematic.keptX(x); }

    @ModifyArg(method = {"m_194338_", "setupRender"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;m_110850_(DD)V", remap = false), index = 1, remap = false, require = 0)
    private double papon$z(double z) { return Cinematic.keptZ(z); }

    @ModifyArg(method = {"m_194338_", "setupRender"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;repositionCamera(DD)V", remap = false), index = 0, remap = false, require = 0)
    private double papon$devX(double x) { return Cinematic.keptX(x); }

    @ModifyArg(method = {"m_194338_", "setupRender"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;repositionCamera(DD)V", remap = false), index = 1, remap = false, require = 0)
    private double papon$devZ(double z) { return Cinematic.keptZ(z); }
}
