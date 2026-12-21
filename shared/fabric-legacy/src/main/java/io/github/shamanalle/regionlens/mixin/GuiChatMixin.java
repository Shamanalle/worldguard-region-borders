package io.github.shamanalle.regionlens.mixin;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.Util;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Gui.class)
public abstract class GuiChatMixin {
    @Inject(method = "handleChat", at = @At("HEAD"), cancellable = true)
    private void regionlens$onHandleChat(ChatType type, Component message, UUID sender, CallbackInfo ci) {
        if (type == ChatType.GAME_INFO || message == null) return;
        if (type != ChatType.SYSTEM && sender != null && !Util.NIL_UUID.equals(sender)) return;
        if (RegionController.INSTANCE.handleIncomingSystemMessage(message.getString(), false)) {
            ci.cancel();
        }
    }
}
