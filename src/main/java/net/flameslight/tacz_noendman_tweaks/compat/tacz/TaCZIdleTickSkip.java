package net.flameslight.tacz_noendman_tweaks.compat.tacz;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.util.time.GunTime;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import net.flameslight.tacz_noendman_tweaks.types.TaczIdleTickState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Decides whether TaCZ's per-tick handler (onTickServerSide, merged into LivingEntity) can be skipped. For an entity
 * that never drew a gun and is not aiming, bolting, crawling or reloading, every run of that handler leaves its synced
 * and saved state unchanged, so it is skipped after one full run. Players and gun holders always run it.
 * TaCZMixinPlugin calls shouldSkip from LivingEntity.tick, right before TaCZ's handler call.
 */
public final class TaCZIdleTickSkip {

    /**
     * Tells whether TaCZ's per-tick handler can be skipped for this entity on this tick.
     *
     * @param entity the ticking living entity
     * @return true when the handler would change nothing
     */
    public static boolean shouldSkip(LivingEntity entity) {
        if (entity instanceof Player)
            return false;

        TaczIdleTickState state = (TaczIdleTickState) entity;
        ShooterDataHolder data = ((IGunOperator) entity).getDataHolder();
        boolean idle = data.currentGunItem == null && data.currentGunId == null
                && !data.isAiming && !data.isBolting && !data.isCrawling
                && data.reloadStateType == ReloadState.StateType.NOT_RELOADING
                && !(entity.getMainHandItem().getItem() instanceof IGun);

        if (!idle) {
            if (state.tacz_noendman$isIdleArmed()) {
                /* Skipping stops. Refresh the aim timestamp the skipped runs would have written. */
                state.tacz_noendman$setIdleArmed(false);
                data.aimingTimestamp = GunTime.nowMillis();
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
