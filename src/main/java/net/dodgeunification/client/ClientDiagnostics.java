package net.dodgeunification.client;

import net.dodgeunification.DodgeUnification;
import net.dodgeunification.diagnostics.RollAttributeReport;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * {@code /dodgeunification_client attributes} reports the client's copy of the player's
 * attributes. Combat Roll reads its roll count on the client, so this is the value it uses.
 */
@EventBusSubscriber(modid = DodgeUnification.MOD_ID, value = Dist.CLIENT)
public final class ClientDiagnostics {
    private ClientDiagnostics() {}

    @SubscribeEvent
    public static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dodgeunification_client")
                .then(Commands.literal("attributes").executes(ctx -> {
                    var player = Minecraft.getInstance().player;
                    if (player == null) {
                        return 0;
                    }
                    var lines = RollAttributeReport.build(player, "client");
                    RollAttributeReport.log(lines);
                    for (var line : lines) {
                        ctx.getSource().sendSuccess(line::component, false);
                    }
                    return 1;
                })));
    }
}
