package net.dodgeunification.mixin.bossesrise.client;

import net.dodgeunification.DodgeUnificationConfig;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.unusual.block_factorys_bosses.event.ClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides Bosses'Rise's dash charges HUD; renderGUI draws nothing else. */
@Mixin(ClientEvents.class)
public abstract class ClientEventsMixin {
    @Inject(method = "renderGUI", at = @At("HEAD"), cancellable = true)
    private static void dodgeunification$hideBossesRiseRollHud(RenderGuiEvent.Pre event, CallbackInfo ci) {
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.DISABLE_BOSSES_RISE_ROLL)) {
            ci.cancel();
        }
    }
}
