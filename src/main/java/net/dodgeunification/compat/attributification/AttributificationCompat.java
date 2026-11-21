package net.dodgeunification.compat.attributification;

import dev.utherhel.attributification.AttributeUnifier;
import dev.utherhel.attributification.Attributifaction;
import dev.utherhel.attributification.config.AttributeMappingEntry;
import net.dodgeunification.DodgeUnification;
import net.dodgeunification.diagnostics.RollAttributeReport;
import net.dodgeunification.roll.RollCountRedirect;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.List;

/**
 * Only loaded when Attributification is installed (see {@link DodgeUnification}).
 * <p>
 * Combat Roll owns the roll, so Bosses'Rise's roll count attribute is redirected into
 * Combat Roll's. Attributification 2.1+ reads that mapping from the built-in datapack
 * registered here; 2.0.x keeps mappings in its config file. Whenever Attributification
 * has no mapping, {@link RollCountRedirect} does the redirect instead.
 */
public final class AttributificationCompat {
    static final String SOURCE = "block_factorys_bosses:roll_count";
    static final String TARGET = "combat_roll:count";

    private AttributificationCompat() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(AttributificationCompat::addPack);
        NeoForge.EVENT_BUS.addListener(AttributificationCompat::checkMapping);
    }

    private static void addPack(AddPackFindersEvent event) {
        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(DodgeUnification.MOD_ID, "compat/attributification"),
                PackType.SERVER_DATA,
                Component.literal("Dodge Unification: Attributification mappings"),
                PackSource.BUILT_IN,
                true,
                Pack.Position.TOP);
    }

    /** Attributification's own view of the roll-count mappings, for the attribute report. */
    public static void describe(List<RollAttributeReport.Line> lines) {
        var unifier = Attributifaction.getAttributeUnifier();
        if (unifier == null) {
            lines.add(new RollAttributeReport.Line("Attributification: installed, but its unifier is not initialized yet.", ChatFormatting.YELLOW));
            return;
        }
        describeMapping(lines, unifier, SOURCE);
        describeMapping(lines, unifier, TARGET);
    }

    private static void describeMapping(List<RollAttributeReport.Line> lines, AttributeUnifier unifier, String id) {
        if (!unifier.shouldUnify(id)) {
            lines.add(new RollAttributeReport.Line("Attributification: no mapping with " + id + " as its source."));
            return;
        }
        AttributeMappingEntry mapping = unifier.getMapping(id);
        if (mapping == null) {
            lines.add(new RollAttributeReport.Line("Attributification: " + id + " is marked for unification, but its mapping is missing.", ChatFormatting.YELLOW));
            return;
        }
        lines.add(new RollAttributeReport.Line("Attributification: maps " + id + " -> " + mapping.getTargetAttribute()
                + " (mode " + mode(mapping) + ", equivalence " + mapping.getEquivalence() + ")"));
    }

    private static String mode(AttributeMappingEntry mapping) {
        if (mapping.isOnlyVisualChange()) return "visual only";
        if (mapping.isFullReplacement()) return "full replacement";
        if (mapping.isUnidirectional()) return "unidirectional";
        return "bidirectional";
    }

    /**
     * Whether Attributification really redirects the Bosses'Rise roll count, in which case
     * {@link RollCountRedirect} stands aside. A rename-only mapping does not count.
     */
    public static boolean handlesBossesRiseRollCount() {
        var unifier = Attributifaction.getAttributeUnifier();
        if (unifier == null || !unifier.shouldUnify(SOURCE)) {
            return false;
        }
        AttributeMappingEntry mapping = unifier.getMapping(SOURCE);
        return mapping != null && !mapping.isOnlyVisualChange();
    }

    private static void checkMapping(ServerStartedEvent event) {
        if (handlesBossesRiseRollCount()) {
            DodgeUnification.LOGGER.info("Attributification maps {}; Dodge Unification's own redirect stands aside.", SOURCE);
        } else if (RollCountRedirect.isActive()) {
            DodgeUnification.LOGGER.info("Attributification has no mapping for {}; Dodge Unification redirects it to {} itself.", SOURCE, TARGET);
        } else {
            DodgeUnification.LOGGER.warn("Nothing redirects {} to {} (redirectRollCount is off and Attributification has no mapping). "
                    + "Bosses'Rise roll-count bonuses will not affect Combat Roll.", SOURCE, TARGET);
        }
    }
}
