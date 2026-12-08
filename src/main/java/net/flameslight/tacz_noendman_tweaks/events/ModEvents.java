package net.flameslight.tacz_noendman_tweaks.events;

import net.flameslight.tacz_noendman_tweaks.TaCZNoEndManTweaks;
import net.flameslight.tacz_noendman_tweaks.compat.emf.EmfCompat;
import net.flameslight.tacz_noendman_tweaks.compat.immersiveaircraft.AircraftCompat;
import net.flameslight.tacz_noendman_tweaks.compat.playeranimator.PlayerAnimatorCompat;
import net.flameslight.tacz_noendman_tweaks.compat.tacz.TaCZCompat;
import net.flameslight.tacz_noendman_tweaks.compat.tacz.TaCZEarlyStencil;
import net.flameslight.tacz_noendman_tweaks.compat.tacz.TaCZFirstEquipPreRender;
import net.flameslight.tacz_noendman_tweaks.compat.tacz.TaCZFirstEquipWarmUp;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Mod bus listeners of both sides. Each one only forwards to its handler.
 */
@Mod.EventBusSubscriber(modid = TaCZNoEndManTweaks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        ModList mods = ModList.get();
        ModLogger.debug("Integrations: TACZ {}, Entity Model Features {}, Player Animator {}, Immersive Aircraft {}",
                mods.isLoaded(TaCZCompat.MOD_ID), mods.isLoaded(EmfCompat.MOD_ID), mods.isLoaded(PlayerAnimatorCompat.MOD_ID),
                AircraftCompat.LOADED);
    }

    /**
     * Client setup. Only fired on the client.
     *
     * @param event the client setup event
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(EmfCompat::registerHook);
        event.enqueueWork(PlayerAnimatorCompat::registerLayers);

        if (TaCZCompat.LOADED) {
            TaCZFirstEquipWarmUp.register();
            TaCZFirstEquipPreRender.register();
            event.enqueueWork(TaCZEarlyStencil::enable);
        }
    }
}
