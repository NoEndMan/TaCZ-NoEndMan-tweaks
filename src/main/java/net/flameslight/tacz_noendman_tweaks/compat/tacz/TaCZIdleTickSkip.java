package net.flameslight.tacz_noendman_tweaks.compat.tacz;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.util.time.GunTime;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import net.flameslight.tacz_noendman_tweaks.types.TaczIdleTickState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Decides whether TaCZ's per-tick handler (onTickServerSide, merged into LivingEntity) can be skipped. For a non-player
 * entity that never drew a gun and holds none in its main hand, one full run of that handler brings its TaCZ state to
 * rest, and later runs leave its synced and saved state unchanged, so it is skipped after that one run. TaCZ's entity
 * data is not read for this check. Players, gun holders and entities that drew a gun always run it on the server.
 * On the client the handler is always skipped: it starts with an isClientSide check and does nothing there.
 * TaCZMixinPlugin calls shouldSkip from LivingEntity.tick, right before TaCZ's handler call.
 */
public final class TaCZIdleTickSkip {

    /**
     * Tells whether TaCZ's per-tick handler can be skipped for this entity on this tick. Always true on the client,
     * where the handler does nothing.
     *
     * @param entity the ticking living entity
     * @return true when the handler would change nothing
     */
    public static boolean shouldSkip(LivingEntity entity) {
        /* First, so the client pays one getter and a field read instead of the handler call and its own side check. */
        if (entity.level().isClientSide)
            return true;

        if (entity instanceof Player)
            return false;

        TaczIdleTickState state = (TaczIdleTickState) entity;
        /* The flag first: a field on the entity, already cached, and for a drawn entity it saves the hand check. */
        boolean gunActive = state.tacz_noendman$hasDrawnGun()
                || entity.getMainHandItem().getItem() instanceof IGun;

        if (gunActive) {
            if (state.tacz_noendman$isIdleArmed()) {
                /* Skipping stops. Refresh the aim timestamp the skipped runs would have written. */
                state.tacz_noendman$setIdleArmed(false);
                ((IGunOperator) entity).getDataHolder().aimingTimestamp = GunTime.nowMillis();
            }
            return false;
        }

        if (!state.tacz_noendman$isIdleArmed()) {
            /* One full TaCZ run first, so speed modifiers are removed and the synced keys hold idle values. */
            state.tacz_noendman$setIdleArmed(true);
            return false;
        }

        ModLogger.debugOnce("fix active: idle tick skip");
        return true;
    }
}
