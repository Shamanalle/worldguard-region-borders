package io.github.shamanalle.regionlens.mixin;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerChatMixin {
    @Inject(method = "chat", at = @At("HEAD"))
    private void regionlens$onChat(String message, CallbackInfo ci) {
        if (message != null && message.startsWith("/")) {
            RegionController.INSTANCE.onUserCommand(message.substring(1));
        }
    }
}
