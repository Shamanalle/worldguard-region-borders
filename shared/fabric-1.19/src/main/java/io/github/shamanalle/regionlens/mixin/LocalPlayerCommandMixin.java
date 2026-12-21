package io.github.shamanalle.regionlens.mixin;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerCommandMixin {
    @Inject(method = "commandUnsigned", at = @At("HEAD"))
    private void regionlens$onCommandUnsigned(String command, CallbackInfoReturnable<Boolean> cir) {
        RegionController.INSTANCE.onUserCommand(command);
    }

    @Inject(method = "commandSigned", at = @At("HEAD"))
    private void regionlens$onCommandSigned(String command, Component preview, CallbackInfo ci) {
        RegionController.INSTANCE.onUserCommand(command);
    }
}
