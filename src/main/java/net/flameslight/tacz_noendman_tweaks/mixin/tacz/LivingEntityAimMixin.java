package net.flameslight.tacz_noendman_tweaks.mixin.tacz;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.entity.shooter.LivingEntityAim;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * TaCZ's tickSprint reads the synced reload state of every gun holder every tick, only to decide
 * "if aiming, or reloading and not finishing, stop sprinting". When the holder is aiming the answer is already known,
 * and when it is not sprinting, stopping the sprint changes nothing. In both cases this returns a shared
 * "not reloading" state instead of reading the synced data, which gives the same result with cheaper cost.
 */
@Mixin(value = LivingEntityAim.class, remap = false)
public abstract class LivingEntityAimMixin {

    /* A "not reloading" state, only read by tickSprint and never written. */
    @Unique
    private static final ReloadState TACZ_NOENDMAN$NOT_RELOADING = new ReloadState();

    @Shadow
    @Final
    private LivingEntity shooter;

    @Shadow
    @Final
    private ShooterDataHolder data;

    /**
     * Returns the real synced reload state only when the holder is sprinting and not aiming.
     *
     * @param operator the holder's gun operator
     * @return the synced reload state, or a "not reloading" state when it cannot change the result
     */
    @Redirect(method = "tickSprint", at = @At(value = "INVOKE",
            target = "Lcom/tacz/guns/api/entity/IGunOperator;getSynReloadState()Lcom/tacz/guns/api/entity/ReloadState;"))
    private ReloadState tacz_noendman$reloadStateWhenNeeded(IGunOperator operator) {
        if (this.data.isAiming || !this.shooter.isSprinting()) {
            ModLogger.debugOnce("fix active: sprint reload state read skipped");
            return TACZ_NOENDMAN$NOT_RELOADING;
        }
        return operator.getSynReloadState();
    }
}
