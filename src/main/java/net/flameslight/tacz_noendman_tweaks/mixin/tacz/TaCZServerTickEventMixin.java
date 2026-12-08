package net.flameslight.tacz_noendman_tweaks.mixin.tacz;

import com.tacz.guns.event.ServerTickEvent;
import com.tacz.guns.util.CycleTaskHelper;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * TaCZ calls CycleTaskHelper.tick on both server tick phases, 40 times a second. With an empty task list every step
 * of tick (copy, clear, filter, copy back) changes nothing. This calls tick only when a task is queued, with no
 * callback object and no extra frame per call. The behavior is the same: tick still runs whenever tasks are queued.
 */
@Mixin(value = ServerTickEvent.class, remap = false)
public abstract class TaCZServerTickEventMixin {

    /**
     * Calls CycleTaskHelper.tick only when its task list is not empty.
     */
    @Redirect(method = "onServerTick", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/CycleTaskHelper;tick()V"))
    private static void tacz_noendman$tickWhenQueued() {
        if (CycleTaskHelperMixin.tacz_noendman$getCycleTasks().isEmpty()) {
            ModLogger.debugOnce("fix active: empty task list");
            return;
        }
        CycleTaskHelper.tick();
    }
}
