package com.egologic.mcextremo.command;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.zombie.DifficultyPhase;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

final class PlayerCommands {
    private final MCExtremo mod;

    PlayerCommands(MCExtremo mod) {
        this.mod = mod;
    }

    static void register(LiteralArgumentBuilder<ServerCommandSource> root, PlayerCommands actions) {
        root.then(literal("lives")
            .executes(ctx -> actions.comandoVidas(ctx.getSource()))
            .then(argument("player", StringArgumentType.word())
                .suggests(CommandSuggestions.PLAYERS)
                .executes(ctx -> actions.comandoVidasJugador(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
        root.then(literal("status")
            .executes(ctx -> actions.comandoEstado(ctx.getSource()))
            .then(argument("player", StringArgumentType.word())
                .requires(source -> source.hasPermissionLevel(2))
                .suggests(CommandSuggestions.PLAYERS)
                .executes(ctx -> actions.comandoEstadoJugador(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
        root.then(literal("dead").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoMuertos(ctx.getSource())));
        root.then(literal("hearts")
            .executes(ctx -> actions.comandoCorazones(ctx.getSource(), null))
            .then(argument("player", StringArgumentType.word())
                .requires(source -> source.hasPermissionLevel(2))
                .suggests(CommandSuggestions.PLAYERS)
                .executes(ctx -> actions.comandoCorazones(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
        root.then(literal("days").executes(ctx -> actions.comandoDias(ctx.getSource())));
        root.then(literal("guide").executes(ctx -> actions.giveGuide(ctx.getSource())));
    }

    int giveGuide(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("Solo un jugador puede recibir la guia."));
            return 0;
        }
        if (!mod.getWelcomeGuideManager().give(player)) {
            source.sendError(Text.literal("Deja un espacio en el inventario y termina tu Trial antes de pedir la guia."));
            return 0;
        }
        mod.getDataManager().markWelcomeGuideReceived(player.getUuid());
        source.sendFeedback(() -> Text.literal("§aRecibiste la Guia de MCExtremo."), false);
        return 1;
    }

    int comandoCorazones(ServerCommandSource source, String nombre) {
        ServerPlayerEntity target = nombre == null && source.getEntity() instanceof ServerPlayerEntity p
            ? p
            : nombre != null ? CommandSupport.getOnlinePlayer(source.getServer(), nombre) : null;
        if (target == null) {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado o no esta online."), false);
            return 0;
        }
        int hearts = mod.getDataManager().getCorazones(target.getUuid());
        int max = ModConfig.get().corazones.maxCorazonesPorJugador;
        source.sendFeedback(() -> Text.literal("\u00A7c\u2764 \u00A7e" + target.getName().getString() + ": \u00A7f" + hearts + "/" + max + " corazones"), false);
        return 1;
    }

    int comandoDias(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        int day = mod.getZombieManager().getDay((ServerWorld) player.getWorld());
        double mult = mod.getZombieManager().getMultiplier(day);
        int intel = mod.getZombieManager().getIntelligenceLevel(day);
        int level = mod.getZombieManager().getProgressionLevel(day);
        int dayLevel = mod.getZombieManager().getDayProgressionLevel(day);
        int xpLevel = mod.getZombieManager().getExperienceProgressionLevel();
        DifficultyPhase phase = mod.getZombieManager().getPhase(day);
        DifficultyPhase next = phase.next();

        source.sendFeedback(() -> Text.literal("\u00A76=== Zombies Info ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7eDia actual: \u00A7f" + day), false);
        source.sendFeedback(() -> Text.literal("\u00A7eFase: \u00A7f" + phase.getDisplayName() + " \u00A77- " + phase.getDescription()), false);
        source.sendFeedback(() -> Text.literal("\u00A7eMultiplicador: \u00A7f" + mult + "x"), false);
        source.sendFeedback(() -> Text.literal("\u00A7eProgresion: \u00A7f" + level + "/" + ModConfig.get().dificultad.nivelMaximo
            + " \u00A77(dias " + dayLevel + " + experiencia " + xpLevel + ")"), false);
        source.sendFeedback(() -> Text.literal("\u00A7eMayor nivel XP registrado: \u00A7f" + mod.getZombieManager().getHighestPlayerExperienceLevel()), false);
        source.sendFeedback(() -> Text.literal("\u00A7eNivel inteligencia: \u00A7f" + mod.getZombieManager().getIntelligenceName(intel)), false);
        source.sendFeedback(() -> Text.literal("\u00A7eCapacidades: \u00A7f" + mod.getZombieManager().getThreatSummary(day)), false);
        if (next != null && level < ModConfig.get().dificultad.nivelMaximo) {
            ModConfig.DificultadProgresiva config = ModConfig.get().dificultad;
            int nextDay = config.diaInicio + dayLevel * config.diasPorNivel;
            int nextXp = (xpLevel + 1) * config.nivelesXpPorNivel;
            String trigger = xpLevel < config.aporteXpMaximo
                ? "dia " + nextDay + " o nivel XP " + nextXp
                : "dia " + nextDay;
            source.sendFeedback(() -> Text.literal("\u00A77Siguiente fase: \u00A7e" + next.getDisplayName()
                + " \u00A77(al avanzar a " + trigger + ")"), false);
        }
        return 1;
    }

    int comandoEstado(ServerCommandSource source) {
        ServerPlayerEntity player = source.getEntity() instanceof ServerPlayerEntity p ? p : null;
        ServerWorld world = player != null ? (ServerWorld) player.getWorld() : source.getServer().getOverworld();

        int day = mod.getZombieManager().getDay(world);
        DifficultyPhase phase = mod.getZombieManager().getPhase(day);
        int intelligence = mod.getZombieManager().getIntelligenceLevel(day);
        String pvpState = mod.getPvpScheduler().isPvpEnabled() ? "\u00A7cACTIVO" : "\u00A7aINACTIVO";
        String pvpTimer = ModConfig.get().pvpProgramado.activado
            ? mod.getPvpScheduler().getTiempoRestanteFormatted()
            : "manual";

        source.sendFeedback(() -> Text.literal("\u00A76=== Estado MCExtremo ==="), false);
        if (player != null) {
            int lives = mod.getLivesManager().getVidas(player.getUuid());
            source.sendFeedback(() -> Text.literal("\u00A7eVidas: \u00A7c" + lives), false);
            int hearts = mod.getDataManager().getCorazones(player.getUuid());
            source.sendFeedback(() -> Text.literal("\u00A7eCorazones extra: \u00A7c" + hearts + "/" + ModConfig.get().corazones.maxCorazonesPorJugador), false);
            source.sendFeedback(() -> Text.literal("\u00A7eTrial: \u00A7f" + mod.getDataManager().getTrialState(player.getUuid())), false);
        }
        source.sendFeedback(() -> Text.literal("\u00A7eDia: \u00A7f" + day + " \u00A77(" + phase.getDisplayName() + ")"), false);
        source.sendFeedback(() -> Text.literal("\u00A7eAmenaza: \u00A7f" + mod.getZombieManager().getThreatSummary(day)), false);
        source.sendFeedback(() -> Text.literal("\u00A7eInteligencia zombie: \u00A7f" + mod.getZombieManager().getIntelligenceName(intelligence)), false);
        source.sendFeedback(() -> Text.literal("\u00A7ePvP: " + pvpState + " \u00A77Timer: \u00A7f" + pvpTimer), false);
        source.sendFeedback(() -> Text.literal("\u00A7eHordas: " + (mod.getZombieManager().canUseHordes(day) ? "\u00A7cactivas" : "\u00A78bloqueadas")), false);
        source.sendFeedback(() -> Text.literal("\u00A7eRomper bloques: " + (mod.getZombieManager().canBreakBlocks(day) ? "\u00A7cactivo" : "\u00A78bloqueado")), false);
        source.sendFeedback(() -> Text.literal("\u00A7eConstruccion zombie: " + (mod.getZombieManager().canBuild(day) ? "\u00A7cactiva" : "\u00A78bloqueada")), false);
        return 1;
    }

    int comandoEstadoJugador(ServerCommandSource source, String nombre) {
        var online = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        UUID uuid = null;
        String displayName = nombre;

        if (online != null) {
            uuid = online.getUuid();
            displayName = online.getName().getString();
        } else {
            Optional<com.mojang.authlib.GameProfile> cached = source.getServer().getUserCache().findByName(nombre);
            if (cached.isPresent()) {
                uuid = cached.get().getId();
                displayName = cached.get().getName();
            }
        }

        if (uuid == null) {
            source.sendFeedback(() -> Text.literal("\u00A7cNo se encontro perfil cacheado para " + nombre + "."), false);
            return 0;
        }

        int lives = mod.getLivesManager().getVidas(uuid);
        int hearts = mod.getDataManager().getCorazones(uuid);
        String trialState = mod.getDataManager().getTrialState(uuid);
        boolean banned = source.getServer().getPlayerManager().getUserBanList().contains(
            new com.mojang.authlib.GameProfile(uuid, displayName)
        );
        boolean onlineNow = online != null;
        String status = lives <= 0 ? "\u00A7cELIMINADO" : "\u00A7aVIVO";

        String finalDisplayName = displayName;
        source.sendFeedback(() -> Text.literal("\u00A76=== Estado de " + finalDisplayName + " ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7eVidas: \u00A7f" + lives), false);
        source.sendFeedback(() -> Text.literal("\u00A7eCorazones: \u00A7f" + hearts + "/" + ModConfig.get().corazones.maxCorazonesPorJugador), false);
        source.sendFeedback(() -> Text.literal("\u00A7eTrial: \u00A7f" + trialState), false);
        source.sendFeedback(() -> Text.literal("\u00A7eEstado: " + status), false);
        source.sendFeedback(() -> Text.literal("\u00A7eOnline: " + (onlineNow ? "\u00A7asi" : "\u00A78no")), false);
        source.sendFeedback(() -> Text.literal("\u00A7eBaneado: " + (banned ? "\u00A7csi" : "\u00A7ano")), false);
        return 1;
    }

    int comandoMuertos(ServerCommandSource source) {
        Map<UUID, Integer> allLives = mod.getLivesManager().getAllVidas();
        source.sendFeedback(() -> Text.literal("\u00A76=== Jugadores eliminados ==="), false);

        int count = 0;
        for (Map.Entry<UUID, Integer> entry : allLives.entrySet()) {
            if (entry.getValue() > 0) continue;
            UUID uuid = entry.getKey();
            String name = source.getServer().getUserCache().getByUuid(uuid)
                .map(com.mojang.authlib.GameProfile::getName)
                .orElse(uuid.toString());
            source.sendFeedback(() -> Text.literal("\u00A7c- " + name + " \u00A77(" + uuid + ")"), false);
            count++;
        }

        if (count == 0) {
            source.sendFeedback(() -> Text.literal("\u00A7aNo hay jugadores eliminados registrados."), false);
        }
        return 1;
    }

    int comandoVidas(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("Usa: /mce lives <player>"), false);
            return 0;
        }
        int vidas = mod.getLivesManager().getVidas(player.getUuid());
        source.sendFeedback(() -> Text.literal("\u00A7eTienes \u00A7c" + vidas + " \u00A7evida(s)."), false);
        return 1;
    }

    int comandoVidasJugador(ServerCommandSource source, String nombre) {
        var player = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        if (player != null) {
            int vidas = mod.getLivesManager().getVidas(player.getUuid());
            source.sendFeedback(() -> Text.literal("\u00A7e" + player.getName().getString() + "\u00A7c tiene " + vidas + " \u00A7evida(s)."), false);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado."), false);
        }
        return 1;
    }

}
