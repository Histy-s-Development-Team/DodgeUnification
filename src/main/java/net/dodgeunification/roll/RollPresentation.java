package net.dodgeunification.roll;

import net.combat_roll.CombatRollMod;
import net.combat_roll.api.event.ServerSideRollEvents;
import net.dodgeunification.DodgeUnificationConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.unusual.block_factorys_bosses.attachment.entity.PlayerAnimationHandler;
import net.unusual.block_factorys_bosses.init.BossesRiseSounds;

/**
 * Combat Roll decides when a roll happens; this dresses it in Bosses'Rise's
 * animation and sound. Runs on the server: Bosses'Rise's animation handler
 * syncs to the roller and everyone tracking them.
 */
public final class RollPresentation {
    private static final ResourceLocation ROLL_ANIMATIONS =
            ResourceLocation.fromNamespaceAndPath("block_factorys_bosses", "animations/player/rolls.animation.json");

    private RollPresentation() {}

    public static void register() {
        ServerSideRollEvents.PLAYER_START_ROLLING.register(RollPresentation::onRoll);
    }

    private static void onRoll(ServerPlayer player, Vec3 velocity) {
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.USE_BOSSES_RISE_ANIMATION)) {
            var direction = RollDirection.of(velocity, player.getYRot());
            var animation = new PlayerAnimationHandler.PlayerAnimation(ROLL_ANIMATIONS, direction.bossesRiseAnimation);
            PlayerAnimationHandler.fromPlayer(player).startAnimation(player, animation, animationDuration());
        }
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.USE_BOSSES_RISE_SOUND) && !player.isSilent()) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    BossesRiseSounds.ROLL.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static int animationDuration() {
        int configured = DodgeUnificationConfig.get(DodgeUnificationConfig.ANIMATION_DURATION_TICKS);
        return configured > 0 ? configured : CombatRollMod.config.roll_duration;
    }
}
