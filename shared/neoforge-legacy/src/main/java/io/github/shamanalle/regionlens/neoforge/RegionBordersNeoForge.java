package io.github.shamanalle.regionlens.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entrypoint for MC 1.20.2 - 1.20.4 (client-only). */
@Mod(RegionBordersNeoForge.MOD_ID)
public final class RegionBordersNeoForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersNeoForge(IEventBus modBus) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoClient.init(modBus);
        }
    }
}
