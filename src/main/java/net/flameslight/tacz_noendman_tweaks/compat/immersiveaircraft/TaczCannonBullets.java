package net.flameslight.tacz_noendman_tweaks.compat.immersiveaircraft;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import immersive_aircraft.entity.bullet.BulletEntity;
import net.flameslight.tacz_noendman_tweaks.config.CommonConfig;
import net.flameslight.tacz_noendman_tweaks.logger.ModLogger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.logging.log4j.core.jmx.Server;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2d;

import java.util.Optional;

/**
 * Replaces every Immersive Aircraft bullet, whoever fired it, with a TaCZ bullet of the configured gun when it joins
 * the level. Sounds are not touched. Only loaded when Immersive Aircraft and TaCZ are installed.
 */
public final class TaczCannonBullets {

    /* The gun resolved for the configured id, kept until the id changes. */
    @Nullable
    private static String resolvedId;
    @Nullable
    private static Gun gun;
    private static boolean warned;

    /**
     * A resolved TaCZ gun: its ids, data and a gun stack for the bullet.
     *
     * @param gunId     the gun id
     * @param ammoId    the ammo id
     * @param displayId the display id
     * @param gunData   the gun data
     * @param bullet    the bullet data
     * @param stack     a gun stack of this gun
     * @param cache     the gun's attachment cache, read by the bullet constructor from the shooter
     */
    private record Gun(ResourceLocation gunId, ResourceLocation ammoId, ResourceLocation displayId, GunData gunData,
                       BulletData bullet, ItemStack stack, AttachmentCacheProperty cache) {}

    /**
     * Returns the gun of the configured id, resolved once per id. Warns once when the id is not a TaCZ gun.
     *
     * @return the gun, or null when the id is invalid or not loaded
     */
    @Nullable
    private static Gun gun() {
        String id = CommonConfig.CANNON_TACZ_GUN_ID.get();

        if (id.equals(resolvedId))
            return gun;

        ResourceLocation gunId = ResourceLocation.tryParse(id);
        Optional<CommonGunIndex> index = gunId == null ? Optional.empty() : TimelessAPI.getCommonGunIndex(gunId);

        if (index.isEmpty()) {
            /* Not cached, TaCZ gun packs may still be loading. */
            if (!warned) {
                warned = true;
                ModLogger.warn("cannonTaczGunId " + id + " is not a loaded TaCZ gun, the cannons keep their own bullets");
            }

            return null;
        }

        ItemStack stack = GunItemBuilder.create().setId(gunId).build();
        IGun iGun = IGun.getIGunOrNull(stack);

        if (iGun == null)
            return null;

        GunData data = index.get().getGunData();
        AttachmentCacheProperty cache = new AttachmentCacheProperty();
        cache.eval(stack, data);
        gun = new Gun(gunId, data.getAmmoId(), iGun.getGunDisplayId(stack), data, index.get().getBulletData(), stack,
                cache);
        resolvedId = id;

        return gun;
    }

    /**
     * Returns the living rider that owns a vehicle's cannon shots: the controlling passenger, else the first living
     * passenger.
     *
     * @param vehicle the vehicle
     * @return the shooter, or null when no living entity rides the vehicle
     */
    @Nullable
    private static LivingEntity shooterOf(Entity vehicle) {
        LivingEntity controller = vehicle.getControllingPassenger();

        if (controller != null)
            return controller;

        for (Entity passenger : vehicle.getPassengers())
            if (passenger instanceof LivingEntity living)
                return living;

        return null;
    }

    /**
     * Replaces an Immersive Aircraft bullet joining a server level with a TaCZ bullet at its position and on its
     * heading, owned by the living rider of the vehicle that fired it. The cannon sound is left as it is.
     *
     * @param event the join event
     */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof BulletEntity original)
                || event.loadedFromDisk()
                || event.getLevel().isClientSide()
                || !CommonConfig.taczBulletsEnabled())
            return;

        Entity vehicle = original.getOwner();
        LivingEntity shooter = vehicle == null ? null : shooterOf(vehicle);
        Gun resolved = shooter == null ? null : gun();
        Vec3 motion = original.getDeltaMovement();

        if (resolved == null || motion.lengthSqr() < 1.0E-8)
            return;

        /*
            TaCZ's bullet constructor reads the shooter's gun cache, which only exists while the shooter holds a
            TaCZ gun. The cannon gun's cache is swapped in for the constructor and the shooter's own is put back.
        */
        IGunOperator operator = IGunOperator.fromLivingEntity(shooter);
        AttachmentCacheProperty ownCache = operator.getCacheProperty();
        EntityKineticBullet bullet;
        operator.updateCacheProperty(resolved.cache());

        try {
            /*
                isTracerAmmo true: TaCZ's EntityBulletRenderer only draws a bullet model for tracer bullets (or for
                ammo with its own entity model), so without it the cannon bullets are invisible.
            */
            bullet = new EntityKineticBullet(event.getLevel(), shooter, resolved.stack(), resolved.ammoId(),
                    resolved.gunId(), resolved.displayId(), true, resolved.gunData(), resolved.bullet());
        } finally {
            operator.updateCacheProperty(ownCache);
        }

        event.setCanceled(true);
        bullet.setPos(original.getX(), original.getY(), original.getZ());

        Vec3 direction = motion.normalize();
        double pitch = -Math.toDegrees(Math.asin(direction.y));
        double yaw = Math.toDegrees(Math.atan2(-direction.x, direction.z));

        bullet.shoot(pitch, yaw, resolved.bullet().getSpeed() / 20f, new Vector2d());
//        event.getLevel().addFreshEntity(bullet);

        ServerLevel serverLevel = (ServerLevel) event.getLevel();

        serverLevel.getServer().execute(() -> serverLevel.addFreshEntity(bullet));
    }
}
