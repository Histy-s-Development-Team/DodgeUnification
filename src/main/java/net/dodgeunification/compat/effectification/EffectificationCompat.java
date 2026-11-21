package net.dodgeunification.compat.effectification;

import dev.utherhel.effectification.Effectification;
import net.dodgeunification.DodgeUnification;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;

/**
 * Only loaded when Effectification is installed (see {@link DodgeUnification}).
 * <p>
 * Neither roll mod adds status effects today, so this is the patch-in point for
 * roll logic that checks effects: resolve ids through here so a unified effect
 * matches its source and target alike.
 */
public final class EffectificationCompat {
    private EffectificationCompat() {}

    public static void init(IEventBus modBus) {
        DodgeUnification.LOGGER.info("Effectification detected; effect ids will be resolved through its mappings");
    }

    /** The id Effectification maps {@code effectId} to, or {@code effectId} if unmapped. */
    public static ResourceLocation canonicalEffectId(ResourceLocation effectId) {
        var unifier = Effectification.getEffectUnifier();
        if (unifier == null) {
            return effectId;
        }
        String id = effectId.toString();
        if (!unifier.shouldUnify(id)) {
            return effectId;
        }
        var target = ResourceLocation.tryParse(unifier.getTargetEffect(id));
        return target != null ? target : effectId;
    }
}
