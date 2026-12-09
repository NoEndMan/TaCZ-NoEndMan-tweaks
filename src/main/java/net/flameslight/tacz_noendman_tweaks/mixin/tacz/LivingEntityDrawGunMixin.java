package net.flameslight.tacz_noendman_tweaks.mixin.tacz;

import com.tacz.guns.entity.shooter.LivingEntityDrawGun;
import net.flameslight.tacz_noendman_tweaks.types.TaczIdleTickState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Marks an entity as having drawn a gun when TaCZ's draw runs for it. A draw installs a gun item supplier of the
 * caller's choice, which TaCZ keeps ticking, so TaCZIdleTickSkip never skips such an entity.
 */
@Mixin(value = LivingEntityDrawGun.class, remap = false)
public abstract class LivingEntityDrawGunMixin {

    @Shadow
    @Final
    private LivingEntity shooter;

    /**
     * Sets the drawn gun flag of the drawing entity. draw has no early return, so every call installs a gun item.
     *
     * @param gunItemSupplier the gun item supplier passed to draw
     * @param ci              the callback info
     */
    @Inject(method = "draw", at = @At("HEAD"))
    private void tacz_noendman$markDrawnGun(Supplier<?> gunItemSupplier, CallbackInfo ci) {
        ((TaczIdleTickState) this.shooter).tacz_noendman$markDrawnGun();
    }
}
