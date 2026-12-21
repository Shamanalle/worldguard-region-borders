package io.github.shamanalle.regionlens.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders region borders on the translucent debug pass for Forge 1.21.9 - 1.21.10. */
@Mixin(DebugRenderer.class)
public abstract class DebugRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void regionlens$afterTranslucents(PoseStack poseStack, Frustum frustum,
                                              MultiBufferSource.BufferSource bufferSource,
                                              double camX, double camY, double camZ,
                                              boolean translucent, CallbackInfo ci) {
        if (translucent) {
            WorldBorderRenderer.render(poseStack, bufferSource, camX, camY, camZ);
        }
    }
}
