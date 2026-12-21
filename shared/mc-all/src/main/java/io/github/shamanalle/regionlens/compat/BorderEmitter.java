package io.github.shamanalle.regionlens.compat;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.Minecraft;

/** No-op on MC 1.16.5 - 1.21.10 (which draw during world render). Overridden by shared/mc-gizmo for 1.21.11 & 26.x. */
public final class BorderEmitter {
    private BorderEmitter() {
    }

    public static void onTick(Minecraft client, RegionController controller) {
    }
}
