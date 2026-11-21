package net.dodgeunification;

import com.mojang.logging.LogUtils;
import net.dodgeunification.compat.attributification.AttributificationCompat;
import net.dodgeunification.compat.effectification.EffectificationCompat;
import net.dodgeunification.diagnostics.DiagnosticsCommands;
import net.dodgeunification.roll.RollPresentation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(DodgeUnification.MOD_ID)
public final class DodgeUnification {
    public static final String MOD_ID = "dodgeunification";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final String EFFECTIFICATION = "effectification";
    public static final String ATTRIBUTIFICATION = "attributification";

    public DodgeUnification(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, DodgeUnificationConfig.SPEC);

        RollPresentation.register();
        DiagnosticsCommands.register();

        // Compat classes are only referenced inside these branches, so the JVM never
        // loads them (or the optional mods' classes they touch) when the mod is absent.
        if (ModList.get().isLoaded(EFFECTIFICATION)) {
            EffectificationCompat.init(modBus);
        }
        if (ModList.get().isLoaded(ATTRIBUTIFICATION)) {
            AttributificationCompat.init(modBus);
        }
    }
}
