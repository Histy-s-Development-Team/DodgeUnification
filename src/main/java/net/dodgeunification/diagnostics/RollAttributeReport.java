package net.dodgeunification.diagnostics;

import net.dodgeunification.DodgeUnification;
import net.dodgeunification.DodgeUnificationConfig;
import net.dodgeunification.compat.attributification.AttributificationCompat;
import net.dodgeunification.mixin.AttributeMapAccessor;
import net.dodgeunification.roll.RollCountRedirect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.unusual.block_factorys_bosses.configuration.ServerConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Reports which roll-count attribute is really in use for a player and whether
 * Combat Roll's and Bosses'Rise's are unified or still tracked independently.
 * <p>
 * The verdict is measured, not taken from config: it compares what the game resolves
 * for each id (after any Attributification redirect) with the raw stored instances.
 */
public final class RollAttributeReport {
    public static final ResourceLocation COMBAT_ROLL_COUNT = ResourceLocation.fromNamespaceAndPath("combat_roll", "count");
    public static final ResourceLocation BOSSES_RISE_COUNT = ResourceLocation.fromNamespaceAndPath("block_factorys_bosses", "roll_count");

    public record Line(String text, ChatFormatting color) {
        public Line(String text) {
            this(text, ChatFormatting.GRAY);
        }

        public Component component() {
            return Component.literal(text).withStyle(color);
        }
    }

    private RollAttributeReport() {}

    public static List<Line> build(Player player, String side) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line("=== Dodge Unification: roll attributes for " + player.getGameProfile().getName() + " (" + side + ") ===", ChatFormatting.GOLD));

        var crHolder = BuiltInRegistries.ATTRIBUTE.getHolder(COMBAT_ROLL_COUNT).orElse(null);
        var brHolder = BuiltInRegistries.ATTRIBUTE.getHolder(BOSSES_RISE_COUNT).orElse(null);
        if (crHolder == null || brHolder == null) {
            lines.add(new Line("Missing attribute registration: " + (crHolder == null ? COMBAT_ROLL_COUNT : BOSSES_RISE_COUNT), ChatFormatting.RED));
            return lines;
        }

        AttributeMap map = player.getAttributes();
        AttributeInstance resolvedCr = map.getInstance(crHolder);
        AttributeInstance resolvedBr = map.getInstance(brHolder);
        double readCr = map.hasAttribute(crHolder) ? map.getValue(crHolder) : 0;
        double readBr = map.hasAttribute(brHolder) ? map.getValue(brHolder) : 0;
        // Read storage after resolving: AttributeMap creates instances lazily on first lookup.
        AttributeInstance rawCr = raw(map, COMBAT_ROLL_COUNT);
        AttributeInstance rawBr = raw(map, BOSSES_RISE_COUNT);

        describe(lines, COMBAT_ROLL_COUNT, rawCr, resolvedCr, readCr);
        describe(lines, BOSSES_RISE_COUNT, rawBr, resolvedBr, readBr);

        boolean sharedInstance = resolvedCr != null && resolvedCr == resolvedBr;
        boolean brValueRedirected = rawBr != null && Double.compare(readBr, rawBr.getValue()) != 0;
        boolean crValueRedirected = rawCr != null && Double.compare(readCr, rawCr.getValue()) != 0;

        if (sharedInstance) {
            lines.add(new Line("UNIFIED: both ids resolve to one instance (" + id(resolvedCr) + "). Only one value is tracked.", ChatFormatting.GREEN));
        } else if (brValueRedirected || crValueRedirected) {
            lines.add(new Line("PARTLY UNIFIED: reading " + (brValueRedirected ? BOSSES_RISE_COUNT : COMBAT_ROLL_COUNT)
                    + " returns a redirected value, but each attribute keeps its own instance and modifiers.", ChatFormatting.YELLOW));
        } else {
            lines.add(new Line("NOT UNIFIED: both attributes are tracked independently ("
                    + COMBAT_ROLL_COUNT + "=" + num(readCr) + ", " + BOSSES_RISE_COUNT + "=" + num(readBr) + ").", ChatFormatting.RED));
        }

        // Modifiers that landed on the raw source before (or despite) the redirect never reach the target.
        if ((sharedInstance || brValueRedirected) && rawBr != null && rawBr != resolvedBr && !rawBr.getModifiers().isEmpty()) {
            lines.add(new Line(rawBr.getModifiers().size() + " modifier(s) are still stored on raw " + BOSSES_RISE_COUNT
                    + " and do not count toward Combat Roll: " + modifiers(rawBr), ChatFormatting.YELLOW));
        }

        lines.add(new Line("In use for rolls: " + COMBAT_ROLL_COUNT + " -> " + (int) readCr + " roll(s) via Combat Roll.", ChatFormatting.AQUA));
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.DISABLE_BOSSES_RISE_ROLL)) {
            lines.add(new Line("Bosses'Rise roll: disabled, so its count only matters through unification."));
        } else {
            lines.add(new Line("Bosses'Rise roll: ENABLED and tracked separately, allowing " + bossesRiseRolls(readBr) + " roll(s).", ChatFormatting.YELLOW));
        }

        lines.add(new Line(RollCountRedirect.status()));
        if (ModList.get().isLoaded(DodgeUnification.ATTRIBUTIFICATION)) {
            AttributificationCompat.describe(lines);
        } else {
            lines.add(new Line("Attributification: not installed, so nothing redirects between the two attributes."));
        }
        return lines;
    }

    public static void log(List<Line> lines) {
        for (Line line : lines) {
            DodgeUnification.LOGGER.info("[Roll attributes] {}", line.text());
        }
    }

    private static void describe(List<Line> lines, ResourceLocation id, AttributeInstance raw, AttributeInstance resolved, double read) {
        if (raw == null) {
            // With a redirect in place, lookups never create the source's own instance.
            lines.add(new Line(id + ": no instance of its own (nothing is stored under this id)"));
        } else {
            lines.add(new Line(id + ": stored base=" + num(raw.getBaseValue()) + " value=" + num(raw.getValue()) + " modifiers=" + modifiers(raw)));
        }
        String target = resolved == null ? "nothing" : id(resolved).toString();
        String note = resolved != null && !id(resolved).equals(id) ? " (redirected)" : "";
        lines.add(new Line("  -> resolves to " + target + note + ", value read=" + num(read)));
    }

    private static AttributeInstance raw(AttributeMap map, ResourceLocation id) {
        // Match by id: holder implementations differ in equals/hashCode.
        for (var entry : ((AttributeMapAccessor) map).dodgeunification$getAttributes().entrySet()) {
            if (entry.getKey().is(id)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static int bossesRiseRolls(double attributeValue) {
        try {
            return Math.max(0, ServerConfiguration.DEFAULT_ROLL_COUNT.get() + (int) attributeValue);
        } catch (IllegalStateException configNotLoaded) {
            return Math.max(0, (int) attributeValue);
        }
    }

    private static ResourceLocation id(AttributeInstance instance) {
        Holder<Attribute> holder = instance.getAttribute();
        return holder.unwrapKey().map(key -> key.location()).orElse(ResourceLocation.withDefaultNamespace("unknown"));
    }

    private static String modifiers(AttributeInstance instance) {
        if (instance.getModifiers().isEmpty()) {
            return "[]";
        }
        return instance.getModifiers().stream()
                .map(RollAttributeReport::modifier)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private static String modifier(AttributeModifier modifier) {
        String sign = modifier.amount() >= 0 ? "+" : "";
        return modifier.id() + " " + sign + num(modifier.amount()) + " " + modifier.operation().getSerializedName();
    }

    static String num(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.3f", value);
    }
}
