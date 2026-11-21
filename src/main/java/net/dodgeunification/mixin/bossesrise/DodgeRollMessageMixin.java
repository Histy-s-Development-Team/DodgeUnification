package net.dodgeunification.mixin.bossesrise;

import net.dodgeunification.DodgeUnificationConfig;
import net.minecraft.world.entity.player.Player;
import net.unusual.block_factorys_bosses.network.DodgeRollMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bosses'Rise's keybind calls pressAction locally and the server calls it again on
 * receipt, so cancelling here stops its roll on both sides.
 */
@Mixin(DodgeRollMessage.class)
public abstract class DodgeRollMessageMixin {
    @Inject(method = "pressAction", at = @At("HEAD"), cancellable = true)
    private static void dodgeunification$blockBossesRiseRoll(Player player, int type, float leftImpulse, float forwardImpulse, CallbackInfo ci) {
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.DISABLE_BOSSES_RISE_ROLL)) {
            ci.cancel();
        }
    }
}
