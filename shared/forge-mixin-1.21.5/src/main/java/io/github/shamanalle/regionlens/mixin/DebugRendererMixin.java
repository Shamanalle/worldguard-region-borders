package io.github.shamanalle.regionlens.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders region borders after translucent geometry on Forge 1.21.3 - 1.21.8 (RenderLevelStageEvent was removed). */
@Mixin(DebugRenderer.class)
public abstract class DebugRendererMixin {
    @Inject(method = "renderAfterTranslucents", at = @At("TAIL"))
    private void regionlens$afterTranslucents(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
                                              double camX, double camY, double camZ, CallbackInfo ci) {
        WorldBorderRenderer.render(poseStack, bufferSource, camX, camY, camZ);
    }
}
