package io.github.shamanalle.regionlens.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

/** Forge client-only entrypoint for MC 1.16.5. */
@Mod(RegionBordersForge.MOD_ID)
public final class RegionBordersForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersForge() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init();
        }
    }
}
