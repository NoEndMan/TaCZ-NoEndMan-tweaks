package net.flameslight.tacz_noendman_tweaks.compat.immersiveaircraft;

import net.flameslight.tacz_noendman_tweaks.compat.tacz.TaCZCompat;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;

/**
 * Immersive Aircraft compatibility: whether it is installed, and the TaCZ bullet replacement of its rotary cannons.
 * Immersive Aircraft own classes are only used in TaczCannonBullets.
 */
public final class AircraftCompat {

    /** Mod id of Immersive Aircraft. */
    public static final String MOD_ID = "immersive_aircraft";

    /** True when Immersive Aircraft is installed. */
    public static final boolean LOADED = ModList.get().isLoaded(MOD_ID);

    /**
     * Registers the TaCZ bullet replacement of the rotary cannons, when Immersive Aircraft and TaCZ are installed.
     */
    public static void registerBulletReplacementTweak() {
        if (LOADED && TaCZCompat.LOADED)
            MinecraftForge.EVENT_BUS.register(ReplaceBulletsToTaCZBulletsTweak.class);
    }
}
