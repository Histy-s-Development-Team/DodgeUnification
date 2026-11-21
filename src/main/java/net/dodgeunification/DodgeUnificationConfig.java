package net.dodgeunification;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config; NeoForge syncs it to clients on login, so the client-side mixins
 * read the same values as the server.
 */
public final class DodgeUnificationConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DISABLE_BOSSES_RISE_ROLL = BUILDER
            .comment("Block Bosses'Rise's own dodge roll (keybind and HUD) so Combat Roll is the only roll.")
            .define("disableBossesRiseRoll", true);

    public static final ModConfigSpec.BooleanValue USE_BOSSES_RISE_ANIMATION = BUILDER
            .comment("Play Bosses'Rise's directional roll animation on Combat Roll rolls, replacing Combat Roll's animation.")
            .define("useBossesRiseAnimation", true);

    public static final ModConfigSpec.BooleanValue USE_BOSSES_RISE_SOUND = BUILDER
            .comment("Play Bosses'Rise's roll sound on Combat Roll rolls, replacing Combat Roll's sound.")
            .define("useBossesRiseSound", true);

    public static final ModConfigSpec.IntValue ANIMATION_DURATION_TICKS = BUILDER
            .comment("Length of the Bosses'Rise animation in ticks. 0 matches Combat Roll's roll_duration; Bosses'Rise itself uses 14.")
            .defineInRange("animationDurationTicks", 0, 0, 100);

    public static final ModConfigSpec.BooleanValue REDIRECT_ROLL_COUNT = BUILDER
            .comment("Redirect Bosses'Rise's roll_count attribute into Combat Roll's count, so Bosses'Rise roll bonuses give Combat Roll rolls.",
                    "Skipped automatically when Attributification already maps block_factorys_bosses:roll_count.")
            .define("redirectRollCount", true);

    public static final ModConfigSpec.BooleanValue LOG_ATTRIBUTE_REPORT_ON_LOGIN = BUILDER
            .comment("Log which roll-count attribute is in use, and whether Combat Roll's and Bosses'Rise's are unified, shortly after each player logs in.",
                    "Run /dodgeunification attributes to see the same report in chat.")
            .define("logAttributeReportOnLogin", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private DodgeUnificationConfig() {}

    // Server configs are unloaded on the title screen; fall back to defaults there.
    public static boolean get(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int get(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
