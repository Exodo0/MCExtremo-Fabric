package com.egologic.mcextremo.command;

import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.event.world.WorldEventType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

final class CommandSuggestions {
    static final SuggestionProvider<ServerCommandSource> PLAYERS = (ctx, builder) -> {
        List<String> names = ctx.getSource().getServer().getPlayerManager().getPlayerList().stream()
            .map(ServerPlayerEntity::getGameProfile)
            .map(profile -> profile.getName())
            .distinct()
            .sorted()
            .toList();
        return CommandSource.suggestMatching(names, builder);
    };

    static final SuggestionProvider<ServerCommandSource> WORLD_EVENTS = (ctx, builder) ->
        CommandSource.suggestMatching(java.util.Arrays.stream(WorldEventType.values()).map(WorldEventType::commandName).toList(), builder);

    static final SuggestionProvider<ServerCommandSource> PVP_STATES = (ctx, builder) ->
        CommandSource.suggestMatching(List.of("on", "off"), builder);

    static final SuggestionProvider<ServerCommandSource> CONFIG_PATHS = (ctx, builder) ->
        CommandSource.suggestMatching(ModConfig.getAllConfig().keySet(), builder);

    private CommandSuggestions() {
    }
}
