package com.egologic.mcextremo.command;

import com.egologic.mcextremo.MCExtremo;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;

import static net.minecraft.server.command.CommandManager.literal;

public final class ModCommands {
    private final PlayerCommands playerCommands;
    private final ProgressionCommands progressionCommands;
    private final AdminCommands adminCommands;

    private ModCommands(MCExtremo mod) {
        playerCommands = new PlayerCommands(mod);
        progressionCommands = new ProgressionCommands(mod);
        adminCommands = new AdminCommands(mod);
    }

    public static void register(MCExtremo mod) {
        ModCommands commands = new ModCommands(mod);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(commands.createRoot()));
    }

    private LiteralArgumentBuilder<ServerCommandSource> createRoot() {
        LiteralArgumentBuilder<ServerCommandSource> root = literal("mce")
            .executes(ctx -> adminCommands.comandoAyudaMce(ctx.getSource()));
        PlayerCommands.register(root, playerCommands);
        ProgressionCommands.register(root, progressionCommands);
        AdminCommands.register(root, adminCommands);
        return root;
    }
}
