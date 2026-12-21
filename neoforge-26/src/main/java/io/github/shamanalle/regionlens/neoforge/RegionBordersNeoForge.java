package io.github.shamanalle.regionlens.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** NeoForge entrypoint for MC 26.1 - 26.4.1 (packed into the universal 26.x jar alongside Fabric and Forge). */
@Mod(RegionBordersNeoForge.MOD_ID)
public final class RegionBordersNeoForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersNeoForge(IEventBus modBus, ModContainer container, Dist dist) {
        if (dist.isClient()) {
            NeoClient.init(modBus, container);
        }
    }
}
