package net.flameslight.tacz_noendman_tweaks.mixin.tacz.client;

import com.tacz.guns.api.item.IGun;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes TaCZ guns being invisible in third person when held by a left-handed entity (mob or player).
 * TaCZ cancels the item draw on the left arm of any entity holding a gun in its main hand, to hide the offhand item.
 * That is causing guns to not be rendered for left-handed entity that are holding a gun on their main hand.
 *
 * This mixin fixes this by drawing a gun holder as right-handed: the gun goes on the right arm, which TaCZ's third
 * person gun pose assumes, and TaCZ's own check then hides the offhand item as intended. Only the layer's drawing
 * changes, so it is Client side only.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerGunHandMixin {

    /**
     * Returns the right arm as the main arm while the entity holds a TaCZ gun in its main hand, else its real main arm.
     *
     * @param entity the entity whose held items are drawn
     * @return the arm the main hand item is drawn on
     */
    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getMainArm()Lnet/minecraft/world/entity/HumanoidArm;"))
    private HumanoidArm tacz_noendman$gunHolderMainArm(LivingEntity entity) {
        HumanoidArm arm = entity.getMainArm();

        if (arm == HumanoidArm.LEFT && IGun.mainHandHoldGun(entity))
            return HumanoidArm.RIGHT;

        return arm;
    }
}
