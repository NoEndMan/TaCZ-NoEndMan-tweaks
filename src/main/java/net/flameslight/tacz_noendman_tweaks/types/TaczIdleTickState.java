package net.flameslight.tacz_noendman_tweaks.types;

/**
 * Added to every LivingEntity by a mixin. Holds whether the entity is armed for skipping TaCZ's per-tick handler:
 * TaCZ already ran in full once while the entity was idle, so later idle ticks can skip it.
 */
public interface TaczIdleTickState {

    /**
     * Tells whether the entity is armed for skipping.
     *
     * @return true after one full TaCZ run while idle, until the entity stops being idle
     */
    boolean tacz_noendman$isIdleArmed();

    /**
     * Arms or disarms skipping.
     *
     * @param armed true to arm, false to disarm
     */
    void tacz_noendman$setIdleArmed(boolean armed);
}
