package net.flameslight.tacz_noendman_tweaks.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The mod's common config: general options and the TaCZ bullet replacement for Immersive Aircraft rotary cannons.
 * Every getter returns its default until the config has loaded.
 */
public class CommonConfig {
    /** Default of isDebugMod. */
    public static final boolean DEFAULT_DEBUG_MOD = false;

    /** The registered common config spec. */
    public static final ForgeConfigSpec SPEC;
    /** isDebugMod option. */
    public static final ForgeConfigSpec.BooleanValue DEBUG_MOD;

    /** TaCZ bullets: rotary cannons fire TaCZ bullets. */
    public static final ForgeConfigSpec.BooleanValue TACZ_BULLETS_ENABLED;
    /** TaCZ bullets: the TaCZ gun whose bullet stats the cannon uses. */
    public static final ForgeConfigSpec.ConfigValue<String> CANNON_TACZ_GUN_ID;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("common mod configuration.").push("general");
        DEBUG_MOD = builder
                .comment("Enables this mod's own [DEBUG] log lines.")
                .define("isDebugMod", DEFAULT_DEBUG_MOD);
        builder.pop();

        builder.comment("Rotary Cannon fires TaCZ bullets. Requires Immersive Aircraft and TaCZ installed.")
                .push("TaCZ Replacing Immersive Aircraft bullets tweak");
        TACZ_BULLETS_ENABLED = builder
                .comment("Every Immersive Aircraft bullet shot from a Rotary Cannon would instead fire a TaCZ bullet.")
                .define("enabled", true);
        CANNON_TACZ_GUN_ID = builder
                .comment("The TaCZ gun whose bullet stats are used for replacing Rotary Cannon bullets.",
                        "If empty or the TaCZ bullet cannot be found, the cannon keeps firing Immersive Aircraft bullets.")
                .define("cannonTaczGunId", "tacz:m249");
        builder.pop();

        SPEC = builder.build();
    }

    /**
     * Reads isDebugMod. Returns the default until the config has loaded.
     *
     * @return the option's value
     */
    public static boolean isDebugMod() {
        return SPEC.isLoaded() ? DEBUG_MOD.get() : DEFAULT_DEBUG_MOD;
    }

    /**
     * Tells whether rotary cannons fire TaCZ bullets.
     *
     * @return true when the config is loaded and the tweak is enabled
     */
    public static boolean taczBulletsEnabled() {
        return SPEC.isLoaded() && TACZ_BULLETS_ENABLED.get();
    }
}
