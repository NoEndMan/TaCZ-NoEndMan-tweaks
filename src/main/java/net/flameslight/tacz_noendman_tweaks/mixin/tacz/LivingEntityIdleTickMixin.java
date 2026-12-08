package net.flameslight.tacz_noendman_tweaks.mixin.tacz;

import net.flameslight.tacz_noendman_tweaks.types.TaczIdleTickState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Gives every living entity the armed flag used by TaczIdleTickSkip. It has no injectors: the call guard around
 * TaCZ's per-tick handler is added by TaCZMixinPlugin.postApply, which Mixin calls for LivingEntity because this mixin
 * targets it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityIdleTickMixin implements TaczIdleTickState {

    /* True after one full TaCZ run while idle, until the entity stops being idle. */
    @Unique
    private boolean tacz_noendman$idleArmed;

    /**
     * Tells whether the entity is armed for skipping.
     *
     * @return the armed flag
     */
    @Override
    public boolean tacz_noendman$isIdleArmed() {
        return this.tacz_noendman$idleArmed;
    }

    /**
     * Arms or disarms skipping.
     *
     * @param armed the new armed flag
     */
    @Override
    public void tacz_noendman$setIdleArmed(boolean armed) {
        this.tacz_noendman$idleArmed = armed;
    }
}
