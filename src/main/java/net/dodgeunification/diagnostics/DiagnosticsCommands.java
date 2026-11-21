package net.dodgeunification.diagnostics;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.dodgeunification.DodgeUnificationConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@code /dodgeunification attributes [targets]} sends the roll attribute report to chat
 * and the server log. The report is also logged automatically shortly after login.
 */
public final class DiagnosticsCommands {
    // Equipment modifiers are applied on the player's first ticks, so wait before reporting.
    private static final int LOGIN_REPORT_DELAY_TICKS = 40;
    private static final Map<UUID, Integer> pendingLoginReports = new HashMap<>();

    private DiagnosticsCommands() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DiagnosticsCommands::registerCommands);
        NeoForge.EVENT_BUS.addListener(DiagnosticsCommands::onLogin);
        NeoForge.EVENT_BUS.addListener(DiagnosticsCommands::onServerTick);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dodgeunification")
                .then(Commands.literal("attributes")
                        .executes(ctx -> report(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(ctx -> report(ctx, EntityArgument.getPlayers(ctx, "targets"))))));
    }

    private static int report(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players) throws CommandSyntaxException {
        for (ServerPlayer player : players) {
            var lines = RollAttributeReport.build(player, "server");
            RollAttributeReport.log(lines);
            for (var line : lines) {
                ctx.getSource().sendSuccess(line::component, false);
            }
        }
        return players.size();
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (DodgeUnificationConfig.get(DodgeUnificationConfig.LOG_ATTRIBUTE_REPORT_ON_LOGIN)) {
            pendingLoginReports.put(event.getEntity().getUUID(), LOGIN_REPORT_DELAY_TICKS);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (pendingLoginReports.isEmpty()) {
            return;
        }
        var it = pendingLoginReports.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            int remaining = entry.getValue() - 1;
            if (remaining > 0) {
                entry.setValue(remaining);
                continue;
            }
            it.remove();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                RollAttributeReport.log(RollAttributeReport.build(player, "server, on login"));
            }
        }
    }
}
