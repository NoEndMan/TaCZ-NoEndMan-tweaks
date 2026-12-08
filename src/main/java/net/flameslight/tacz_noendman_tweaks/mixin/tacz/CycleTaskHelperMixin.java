package net.flameslight.tacz_noendman_tweaks.mixin.tacz;

import com.tacz.guns.util.CycleTaskHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Gives read access to TaCZ's CycleTaskHelper task list, so TaCZServerTickEventMixin can skip
 * CycleTaskHelper.tick before it is called when no task is queued.
 */
@Mixin(value = CycleTaskHelper.class, remap = false)
public interface CycleTaskHelperMixin {

    /**
     * Returns TaCZ's queued cycle tasks.
     *
     * @return the live task list
     */
    @Accessor("CYCLE_TASKS")
    static List<?> tacz_noendman$getCycleTasks() {
        throw new AssertionError();
    }
}
