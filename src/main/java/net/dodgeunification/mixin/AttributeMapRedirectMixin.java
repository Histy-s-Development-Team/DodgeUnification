package net.dodgeunification.mixin;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.dodgeunification.roll.RollCountRedirect;
import net.minecraft.core.Holder;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Routes lookups of Bosses'Rise's roll count to Combat Roll's count (see {@link RollCountRedirect}).
 * Every AttributeMap entry point that takes a holder is covered, since most read the
 * backing map directly instead of going through getInstance.
 */
@Mixin(AttributeMap.class)
public abstract class AttributeMapRedirectMixin {
    @ModifyVariable(
            method = {"getInstance", "hasAttribute", "hasModifier", "getValue", "getBaseValue", "getModifierValue"},
            at = @At("HEAD"), argsOnly = true)
    private Holder<Attribute> dodgeunification$redirectHolder(Holder<Attribute> holder) {
        return RollCountRedirect.resolve((AttributeMap) (Object) this, holder);
    }

    // Removal reads the backing map per holder, so equipment bonuses would never come off without this.
    @ModifyVariable(method = {"addTransientAttributeModifiers", "removeAttributeModifiers"}, at = @At("HEAD"), argsOnly = true)
    private Multimap<Holder<Attribute>, AttributeModifier> dodgeunification$redirectModifiers(Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
        AttributeMap self = (AttributeMap) (Object) this;
        boolean changed = false;
        for (Holder<Attribute> holder : modifiers.keySet()) {
            if (RollCountRedirect.resolve(self, holder) != holder) {
                changed = true;
                break;
            }
        }
        if (!changed) {
            return modifiers;
        }
        Multimap<Holder<Attribute>, AttributeModifier> remapped = LinkedHashMultimap.create();
        modifiers.forEach((holder, modifier) -> remapped.put(RollCountRedirect.resolve(self, holder), modifier));
        return remapped;
    }

    // Saved data and respawn copies carry both attributes; redirecting there would let the
    // Bosses'Rise entry overwrite Combat Roll's base value, so each keeps its own instance.
    @WrapMethod(method = "load")
    private void dodgeunification$loadWithoutRedirect(ListTag tag, Operation<Void> original) {
        RollCountRedirect.enterBypass();
        try {
            original.call(tag);
        } finally {
            RollCountRedirect.exitBypass();
        }
    }

    @WrapMethod(method = "assignAllValues")
    private void dodgeunification$assignAllWithoutRedirect(AttributeMap other, Operation<Void> original) {
        RollCountRedirect.enterBypass();
        try {
            original.call(other);
        } finally {
            RollCountRedirect.exitBypass();
        }
    }

    @WrapMethod(method = "assignBaseValues")
    private void dodgeunification$assignBaseWithoutRedirect(AttributeMap other, Operation<Void> original) {
        RollCountRedirect.enterBypass();
        try {
            original.call(other);
        } finally {
            RollCountRedirect.exitBypass();
        }
    }
}
