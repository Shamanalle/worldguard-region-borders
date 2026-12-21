package io.github.shamanalle.regionlens.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** NeoForge entrypoint for MC 1.20.5 - 1.21.11 (client-only). */
@Mod(RegionBordersNeoForge.MOD_ID)
public final class RegionBordersNeoForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersNeoForge(IEventBus modBus, ModContainer container, Dist dist) {
        if (dist.isClient()) {
            NeoClient.init(modBus, container);
        }
    }
}
