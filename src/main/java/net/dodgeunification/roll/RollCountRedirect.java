package net.dodgeunification.roll;

import net.dodgeunification.DodgeUnification;
import net.dodgeunification.DodgeUnificationConfig;
import net.dodgeunification.compat.attributification.AttributificationCompat;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.neoforged.fml.loading.FMLLoader;

/**
 * Makes {@code block_factorys_bosses:roll_count} resolve to {@code combat_roll:count},
 * so Bosses'Rise roll-count bonuses become Combat Roll rolls. Steps aside when
 * Attributification already maps the Bosses'Rise attribute.
 */
public final class RollCountRedirect {
    public static final ResourceKey<Attribute> SOURCE = ResourceKey.create(Registries.ATTRIBUTE,
            ResourceLocation.fromNamespaceAndPath("block_factorys_bosses", "roll_count"));
    public static final ResourceKey<Attribute> TARGET = ResourceKey.create(Registries.ATTRIBUTE,
            ResourceLocation.fromNamespaceAndPath("combat_roll", "count"));

    private static final boolean ATTRIBUTIFICATION_LOADED =
            FMLLoader.getLoadingModList().getModFileById(DodgeUnification.ATTRIBUTIFICATION) != null;

    // Saved data and respawn copies must reach each attribute's own instance (see AttributeMapRedirectMixin).
    private static final ThreadLocal<Integer> bypassDepth = ThreadLocal.withInitial(() -> 0);

    private static Holder<Attribute> target;

    private RollCountRedirect() {}

    /** The holder an AttributeMap lookup should really use. Called on every lookup, so the miss path is one key compare. */
    public static Holder<Attribute> resolve(AttributeMap map, Holder<Attribute> holder) {
        if (holder == null || !holder.is(SOURCE) || !isActive() || bypassDepth.get() > 0) {
            return holder;
        }
        Holder<Attribute> redirected = target();
        return redirected != null && map.hasAttribute(redirected) ? redirected : holder;
    }

    /** Whether Dodge Unification itself is doing the redirect right now. */
    public static boolean isActive() {
        return DodgeUnificationConfig.get(DodgeUnificationConfig.REDIRECT_ROLL_COUNT) && !attributificationHandlesIt();
    }

    public static boolean attributificationHandlesIt() {
        return ATTRIBUTIFICATION_LOADED && AttributificationCompat.handlesBossesRiseRollCount();
    }

    /** Plain-language status for the attribute report. */
    public static String status() {
        if (!DodgeUnificationConfig.get(DodgeUnificationConfig.REDIRECT_ROLL_COUNT)) {
            return "Dodge Unification redirect: off (redirectRollCount = false).";
        }
        if (attributificationHandlesIt()) {
            return "Dodge Unification redirect: standing aside, Attributification maps " + SOURCE.location() + ".";
        }
        return "Dodge Unification redirect: active, " + SOURCE.location() + " -> " + TARGET.location() + ".";
    }

    public static void enterBypass() {
        bypassDepth.set(bypassDepth.get() + 1);
    }

    public static void exitBypass() {
        bypassDepth.set(bypassDepth.get() - 1);
    }

    private static Holder<Attribute> target() {
        if (target == null) {
            target = BuiltInRegistries.ATTRIBUTE.getHolder(TARGET).orElse(null);
        }
        return target;
    }
}
