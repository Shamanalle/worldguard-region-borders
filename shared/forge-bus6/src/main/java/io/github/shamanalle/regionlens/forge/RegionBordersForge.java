package io.github.shamanalle.regionlens.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge EventBus 6 entrypoint for MC 1.20.6 and 1.21.3 - 1.21.5 (forge-1.21 overrides with a no-arg ctor for Forge 51). */
@Mod(RegionBordersForge.MOD_ID)
public final class RegionBordersForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersForge(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init(context);
        }
    }
}
