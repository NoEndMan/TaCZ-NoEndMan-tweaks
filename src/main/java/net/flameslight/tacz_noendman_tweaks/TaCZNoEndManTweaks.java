package net.flameslight.tacz_noendman_tweaks;

import net.flameslight.tacz_noendman_tweaks.compat.immersiveaircraft.AircraftCompat;
import net.flameslight.tacz_noendman_tweaks.config.ClientConfig;
import net.flameslight.tacz_noendman_tweaks.config.CommonConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Entry point of TaCZ NoEndMan Tweaks. Registers the configs and the TaCZ bullet replacement of Immersive Aircraft
 * rotary cannons. Event listeners live in the events package, and the TaCZ fixes are mixins.
 */
@Mod(TaCZNoEndManTweaks.MOD_ID)
public final class TaCZNoEndManTweaks {

    public static final String MOD_ID = "tacz_noendman_tweaks";

    public TaCZNoEndManTweaks(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC, MOD_ID + "/common.toml");
        context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, MOD_ID + "/client.toml");
        AircraftCompat.registerBulletReplacementTweak();
    }
}
