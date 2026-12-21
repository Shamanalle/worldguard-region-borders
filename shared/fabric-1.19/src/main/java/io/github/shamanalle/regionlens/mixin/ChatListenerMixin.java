package io.github.shamanalle.regionlens.mixin;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
public abstract class ChatListenerMixin {
    @Inject(method = "handleSystemMessage", at = @At("HEAD"), cancellable = true)
    private void regionlens$onSystemMessage(Component message, boolean overlay, CallbackInfo ci) {
        if (message != null && RegionController.INSTANCE.handleIncomingSystemMessage(message.getString(), overlay)) {
            ci.cancel();
        }
    }
}
