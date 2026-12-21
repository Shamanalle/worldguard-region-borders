package io.github.shamanalle.regionlens.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entrypoint for MC 26.1 - 26.4.1 (packed into the universal 26.x jar alongside Fabric and NeoForge). */
@Mod(RegionBordersForge.MOD_ID)
public final class RegionBordersForge {
    public static final String MOD_ID = "regionlens";

    public RegionBordersForge(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init(context);
        }
    }
}
