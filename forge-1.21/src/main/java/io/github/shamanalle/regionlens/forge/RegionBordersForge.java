package io.github.shamanalle.regionlens.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge 1.21 - 1.21.1 entrypoint: uses a no-arg constructor because Forge 51 (1.21) instantiates mods
 * without arguments; FMLJavaModLoadingContext.get() works on both Forge 51 and Forge 52 (1.21.1).
 */
@Mod(RegionBordersForge.MOD_ID)
public final class RegionBordersForge {
    public static final String MOD_ID = "regionlens";

    @SuppressWarnings("removal")
    public RegionBordersForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClient.init(FMLJavaModLoadingContext.get());
        }
    }
}
