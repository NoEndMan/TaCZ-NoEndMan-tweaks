package net.flameslight.tacz_noendman_tweaks.types;

/**
 * Added to every LivingEntity by a mixin. Holds the idle tick skip state of the entity: whether it ever drew a TaCZ
 * gun, and whether it is armed for skipping TaCZ's per-tick handler (TaCZ already ran in full once while the entity
 * was idle, so later idle ticks can skip it).
 */
public interface TaczIdleTickState {

    /**
     * Tells whether TaCZ's draw ran for this entity. TaCZ never clears the drawn gun item, so neither is this cleared.
     *
     * @return true once the entity drew a gun
     */
    boolean tacz_noendman$hasDrawnGun();

    /**
     * Records that TaCZ's draw ran for this entity.
     */
    void tacz_noendman$markDrawnGun();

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
