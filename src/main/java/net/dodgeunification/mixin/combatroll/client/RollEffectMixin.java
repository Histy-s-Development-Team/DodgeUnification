package net.dodgeunification.mixin.combatroll.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.combat_roll.client.RollEffect;
import net.combat_roll.client.animation.AnimatablePlayer;
import net.dodgeunification.DodgeUnificationConfig;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mutes Combat Roll's own animation and sound when the Bosses'Rise ones replace
 * them. Particles are left alone.
 */
@Mixin(RollEffect.class)
public abstract class RollEffectMixin {
    @WrapWithCondition(
            method = "playVisuals",
            at = @At(value = "INVOKE", target = "Lnet/combat_roll/client/animation/AnimatablePlayer;playRollAnimation(Ljava/lang/String;Lnet/minecraft/world/phys/Vec3;)V"))
    private static boolean dodgeunification$skipCombatRollAnimation(AnimatablePlayer player, String animationName, Vec3 direction) {
        return !DodgeUnificationConfig.get(DodgeUnificationConfig.USE_BOSSES_RISE_ANIMATION);
    }

    @WrapWithCondition(
            method = "playVisuals",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private static boolean dodgeunification$skipCombatRollSound(Level level, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay) {
        return !DodgeUnificationConfig.get(DodgeUnificationConfig.USE_BOSSES_RISE_SOUND);
    }
}
