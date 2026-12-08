package com.egologic.mcextremo.command;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.JournalNetworking;
import com.egologic.mcextremo.progression.skill.Skill;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

final class ProgressionCommands {
    private final MCExtremo mod;

    ProgressionCommands(MCExtremo mod) {
        this.mod = mod;
    }

    static void register(LiteralArgumentBuilder<ServerCommandSource> root, ProgressionCommands actions) {
        root.then(literal("upgrade").executes(ctx -> actions.comandoMejorar(ctx.getSource())));
        root.then(literal("missions")
            .executes(ctx -> actions.comandoMisiones(ctx.getSource()))
            .then(literal("reroll").executes(ctx -> actions.comandoMisionesReroll(ctx.getSource()))));
        root.then(literal("journal").executes(ctx -> actions.comandoJournal(ctx.getSource())));
        root.then(literal("trial")
            .executes(ctx -> actions.comandoTrialVoluntario(ctx.getSource()))
            .then(literal("start").requires(source -> source.hasPermissionLevel(2))
                .then(argument("player", StringArgumentType.word())
                    .suggests(CommandSuggestions.PLAYERS)
                    .executes(ctx -> actions.comandoTrialIniciar(ctx.getSource(), StringArgumentType.getString(ctx, "player")))))
            .then(literal("event").requires(source -> source.hasPermissionLevel(2))
                .then(literal("start").executes(ctx -> actions.comandoEventStart(ctx.getSource())))
                .then(literal("stop").executes(ctx -> actions.comandoEventStop(ctx.getSource())))
                .then(literal("status").executes(ctx -> actions.comandoEventStatus(ctx.getSource()))))
            .then(literal("dungeon")
                .executes(ctx -> actions.comandoDungeonStart(ctx.getSource()))
                .then(literal("start").executes(ctx -> actions.comandoDungeonStart(ctx.getSource())))
                .then(literal("leave").executes(ctx -> actions.comandoDungeonLeave(ctx.getSource())))
                .then(literal("status").executes(ctx -> actions.comandoDungeonStatus(ctx.getSource())))
                .then(literal("set").requires(source -> source.hasPermissionLevel(2))
                    .executes(ctx -> actions.comandoDungeonSet(ctx.getSource())))));
        root.then(literal("revivearena").requires(source -> source.hasPermissionLevel(2))
            .then(literal("set").executes(ctx -> actions.comandoReviveArenaSet(ctx.getSource())))
            .then(literal("test").executes(ctx -> actions.comandoReviveArenaTest(ctx.getSource()))));
        root.then(literal("skills")
            .executes(ctx -> actions.comandoSkills(ctx.getSource()))
            .then(literal("info").executes(ctx -> actions.comandoSkillsInfo(ctx.getSource())))
            .then(literal("reset").requires(source -> source.hasPermissionLevel(2))
                .then(argument("player", StringArgumentType.word())
                    .suggests(CommandSuggestions.PLAYERS)
                    .executes(ctx -> actions.comandoSkillsReset(ctx.getSource(), StringArgumentType.getString(ctx, "player"))))));
    }

    int comandoEventStart(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo un admin dentro del juego puede iniciar el event trial."), false);
            return 0;
        }
        return mod.getEventTrialManager().startEvent(player) ? 1 : 0;
    }

    int comandoEventStatus(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal("\u00A76=== Event Trial ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7e" + mod.getEventTrialManager().getStatus()), false);
        return 1;
    }

    int comandoEventStop(ServerCommandSource source) {
        mod.getEventTrialManager().stopEvent(source.getServer(), "\u00A7cEvent trial detenido por un admin.");
        source.sendFeedback(() -> Text.literal("\u00A7aEvent trial detenido."), true);
        return 1;
    }

    int comandoJournal(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden abrir el diario."), false);
            return 0;
        }
        if (JournalNetworking.send(player, mod)) return 1;
        source.sendFeedback(() -> Text.literal("\u00A7cEl cliente MCExtremo actualizado es necesario para abrir el diario."), false);
        return 0;
    }

    int comandoMejorar(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        return com.egologic.mcextremo.network.UpgradeMenuNetworking.open(player, mod) ? 1 : 0;
    }

    int comandoMisiones(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden ver misiones."), false);
            return 0;
        }
        mod.getDailyMissionManager().showMissions(player);
        return 1;
    }

    int comandoMisionesReroll(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden cambiar misiones."), false);
            return 0;
        }
        if (mod.getDailyMissionManager().rerollMission(player)) return 1;
        source.sendFeedback(() -> Text.literal("\u00A7cNo tienes un reroll disponible hoy o ya completaste todas las misiones."), false);
        return 0;
    }

    int comandoReviveArenaSet(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        mod.getReviveTrialManager().setArena(player);
        source.sendFeedback(() -> Text.literal("\u00A7aArena de revive configurada en tu posicion."), true);
        return 1;
    }

    int comandoReviveArenaTest(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        mod.getReviveTrialManager().startTrial(player);
        source.sendFeedback(() -> Text.literal("\u00A7aPrueba de revive iniciada."), true);
        return 1;
    }

    int comandoSkills(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        if (!ModConfig.get().skillTree.activado) {
            source.sendFeedback(() -> Text.literal("\u00A7cEl sistema de habilidades esta deshabilitado."), false);
            return 0;
        }
        mod.getSkillTreeManager().openSkillTree(player);
        return 1;
    }

    int comandoSkillsInfo(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        var unlocked = mod.getSkillTreeManager().getUnlockedSkills(player.getUuid());
        var state = mod.getSkillTreeManager().getState(player.getUuid());
        source.sendFeedback(() -> Text.literal("\u00A76=== Tus Habilidades ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7eDesbloqueadas: \u00A7f" + unlocked.size() + "/"
            + com.egologic.mcextremo.progression.skill.Skill.values().length), false);
        source.sendFeedback(() -> Text.literal("\u00A7ePuntos disponibles: \u00A7f" + state.unspentPoints
            + " \u00A78| \u00A7eInvertidos: \u00A7f" + mod.getSkillTreeManager().getSpentPoints(player.getUuid())), false);
        for (com.egologic.mcextremo.progression.skill.Skill skill : com.egologic.mcextremo.progression.skill.Skill.values()) {
            boolean has = unlocked.contains(skill.getId());
            String status = has ? "\u00A7a\u2714" : "\u00A7c\u2716";
            source.sendFeedback(() -> Text.literal("  " + status + " " + skill.getDisplayName() +
                (has ? "" : " \u00A77(" + skill.getCost() + " pt)")), false);
        }
        return 1;
    }

    int comandoSkillsReset(ServerCommandSource source, String nombre) {
        var player = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        if (player != null) {
            mod.getSkillTreeManager().resetSkills(player);
            source.sendFeedback(() -> Text.literal("\u00A7aSkills de " + nombre + " reseteadas."), true);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado."), false);
        }
        return 1;
    }

    int comandoTrialIniciar(ServerCommandSource source, String nombre) {
        ServerPlayerEntity player = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        if (player == null) {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado."), false);
            return 0;
        }
        mod.getReviveTrialManager().startTrial(player);
        source.sendFeedback(() -> Text.literal("\u00A7aTrial iniciado para " + nombre + "."), true);
        return 1;
    }

    int comandoTrialVoluntario(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden iniciar la prueba voluntaria."), false);
            return 0;
        }
        return mod.getReviveTrialManager().startVoluntaryTrial(player) ? 1 : 0;
    }

    int comandoDungeonStart(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden iniciar el Trial de la Fortaleza."), false);
            return 0;
        }
        return mod.getDungeonTrialManager().start(player) ? 1 : 0;
    }

    int comandoDungeonLeave(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden salir del Trial de la Fortaleza."), false);
            return 0;
        }
        return mod.getDungeonTrialManager().leave(player) ? 1 : 0;
    }

    int comandoDungeonStatus(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7eTrial de la Fortaleza: "
                + (mod.getDungeonTrialManager().isOccupied() ? "ocupado" : "disponible")), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal("\u00A7eTrial de la Fortaleza: \u00A7f"
            + mod.getDungeonTrialManager().getStatus(player.getUuid())), false);
        return 1;
    }

    int comandoDungeonSet(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores dentro del juego pueden ajustar la arena."), false);
            return 0;
        }
        return mod.getDungeonTrialManager().setArena(player) ? 1 : 0;
    }

}
