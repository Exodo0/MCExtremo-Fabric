package com.egologic.mcextremo.command;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.ConfigMenuNetworking;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Collection;
import java.util.Map;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

final class AdminCommands {
    private final MCExtremo mod;

    AdminCommands(MCExtremo mod) {
        this.mod = mod;
    }

    static void register(LiteralArgumentBuilder<ServerCommandSource> root, AdminCommands actions) {
        root.then(literal("setlives").requires(source -> source.hasPermissionLevel(2))
            .then(argument("player", StringArgumentType.word()).suggests(CommandSuggestions.PLAYERS)
                .then(argument("amount", IntegerArgumentType.integer(0))
                    .executes(ctx -> actions.comandoSetVidas(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount"))))));
        root.then(literal("addlives").requires(source -> source.hasPermissionLevel(2))
            .then(argument("player", StringArgumentType.word()).suggests(CommandSuggestions.PLAYERS)
                .then(argument("amount", IntegerArgumentType.integer(1))
                    .executes(ctx -> actions.comandoAddVidas(ctx.getSource(), StringArgumentType.getString(ctx, "player"), IntegerArgumentType.getInteger(ctx, "amount"))))));
        root.then(literal("revive").requires(source -> source.hasPermissionLevel(2))
            .then(argument("player", StringArgumentType.word()).suggests(CommandSuggestions.PLAYERS)
                .executes(ctx -> actions.comandoRevivir(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
        root.then(literal("skipdays").requires(source -> source.hasPermissionLevel(2))
            .then(argument("amount", IntegerArgumentType.integer(1))
                .executes(ctx -> actions.comandoSaltarDias(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "amount")))));
        root.then(literal("event").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.eventUsage(ctx.getSource()))
            .then(literal("start").executes(ctx -> actions.eventUsage(ctx.getSource()))
                .then(argument("type", StringArgumentType.word()).suggests(CommandSuggestions.WORLD_EVENTS)
                    .executes(ctx -> actions.comandoWorldEventStart(ctx.getSource(), StringArgumentType.getString(ctx, "type"), false))
                    .then(literal("force").executes(ctx -> actions.comandoWorldEventStart(ctx.getSource(), StringArgumentType.getString(ctx, "type"), true)))))
            .then(literal("stop").executes(ctx -> actions.comandoWorldEventStop(ctx.getSource())))
            .then(literal("status").executes(ctx -> actions.comandoWorldEventStatus(ctx.getSource()))));
        root.then(literal("reload").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoReload(ctx.getSource())));
        root.then(literal("update").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoUpdate(ctx.getSource())));
        root.then(literal("scoreboard").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoScoreboard(ctx.getSource())));
        root.then(literal("spawnzombie").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoSpawnZombie(ctx.getSource())));
        root.then(literal("zombieinfo").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoZombieInfo(ctx.getSource())));
        root.then(literal("config").requires(source -> source.hasPermissionLevel(2))
            .executes(ctx -> actions.comandoConfigMenu(ctx.getSource()))
            .then(literal("list").executes(ctx -> actions.comandoConfig(ctx.getSource(), "list", "")))
            .then(literal("get").then(argument("path", StringArgumentType.greedyString())
                .suggests(CommandSuggestions.CONFIG_PATHS)
                .executes(ctx -> actions.comandoConfig(ctx.getSource(), "get", StringArgumentType.getString(ctx, "path")))))
            .then(literal("set").then(argument("path", StringArgumentType.word())
                .suggests(CommandSuggestions.CONFIG_PATHS)
                .then(argument("value", StringArgumentType.greedyString())
                    .executes(ctx -> actions.comandoConfigSet(ctx.getSource(), StringArgumentType.getString(ctx, "path"), StringArgumentType.getString(ctx, "value"))))))
            .then(literal("reload").executes(ctx -> actions.comandoConfigReload(ctx.getSource())))
            .then(literal("reset").executes(ctx -> actions.comandoConfigReset(ctx.getSource()))));
        root.then(literal("pvp").requires(source -> source.hasPermissionLevel(2))
            .then(argument("state", StringArgumentType.word())
                .suggests(CommandSuggestions.PVP_STATES)
                .executes(ctx -> actions.comandoPvp(ctx.getSource(), StringArgumentType.getString(ctx, "state")))));
    }

    int comandoAddVidas(ServerCommandSource source, String nombre, int cantidad) {
        var player = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        if (player != null) {
            mod.getLivesManager().addVidas(player.getUuid(), cantidad);
            source.sendFeedback(() -> Text.literal("\u00A7aSe agregaron " + cantidad + " vida(s) a " + player.getName().getString() + "."), true);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado."), false);
        }
        return 1;
    }

    int comandoAyudaMce(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal("\u00A76=== MCExtremo: comandos /mce ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce lives [jugador] \u00A77- Consultar vidas"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce status [jugador] \u00A77- Consultar estado"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce hearts [jugador] \u00A77- Consultar corazones extra"), false);
        source.sendFeedback(() -> Text.literal("§e/mce guide §7- Recibir la guia escrita"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce days \u00A77- Ver dia y fase de zombies"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce skills [info] \u00A77- Abrir o consultar habilidades"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce upgrade \u00A77- Abrir el menú de mejoras de equipo"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce journal \u00A77- Abrir el diario de supervivencia"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce missions [reroll] \u00A77- Ver misiones o cambiar una"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce trial [start jugador] \u00A77- Iniciar o forzar un Trial"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce trial event <start|stop|status> \u00A77- Administrar Event Trial"), false);
        source.sendFeedback(() -> Text.literal("\u00A76--- Administracion ---"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce <setlives|addlives|revive> <jugador> ..."), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce dead \u00A77- Listar jugadores eliminados"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce skipdays <cantidad> \u00A77- Avanzar dias"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce skills reset <jugador> \u00A77- Reiniciar habilidades"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce event start <type> [force] | stop | status \u00A77- Administrar eventos mundiales"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce revivearena <set|test> \u00A77- Configurar/probar arena"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce pvp <on|off> \u00A77- Cambiar PvP manual"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce scoreboard \u00A77- Actualizar HUD"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce zombieinfo | spawnzombie \u00A77- Diagnostico de zombies"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce config [list|get|set|reload|reset] ..."), false);
        source.sendFeedback(() -> Text.literal("\u00A77Ej.: config set dificultad.diaInicio 4 | eventosMundo.cooldownEntreEventosMinutos 90"), false);
        source.sendFeedback(() -> Text.literal("\u00A7e/mce reload | update \u00A77- Recargar ajustes o buscar version"), false);
        source.sendFeedback(() -> Text.literal("\u00A77Los comandos marcados como administracion requieren permiso de operador."), false);
        return 1;
    }

    int comandoConfig(ServerCommandSource source, String action, String path) {
        switch (action) {
            case "list" -> {
                source.sendFeedback(() -> Text.literal("\u00A76=== Configuracion MCExtremo ==="), false);
                Map<String, String> allConfig = ModConfig.getAllConfig();
                for (var entry : allConfig.entrySet()) {
                    source.sendFeedback(() -> Text.literal("\u00A7e" + entry.getKey() + ": \u00A7f" + entry.getValue()), false);
                }
            }
            case "get" -> {
                if (path.isEmpty()) {
                    source.sendFeedback(() -> Text.literal("\u00A7cUsa: /mce config get <path>"), false);
                    break;
                }
                String value = ModConfig.getConfigValue(path);
                if (value != null) {
                    source.sendFeedback(() -> Text.literal("\u00A7e" + path + " = \u00A7f" + value), false);
                } else {
                    source.sendFeedback(() -> Text.literal("\u00A7cRuta no encontrada: " + path), false);
                }
            }
        }
        return 1;
    }

    int comandoConfigMenu(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7eAbre el menu dentro del juego. Usa /mce config list para consultar la configuracion desde consola."), false);
            return 0;
        }
        if (!ConfigMenuNetworking.sendMenu(player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cNo se pudo abrir el menu. Verifica que el cliente tenga MCExtremo actualizado."), false);
            return 0;
        }
        return 1;
    }

    int comandoConfigReload(ServerCommandSource source) {
        try {
            ModConfig.reload();
            reapplyRuntimeConfig(source);
            source.sendFeedback(() -> Text.literal("\u00A7aConfiguracion recargada y validada."), true);
            return 1;
        } catch (RuntimeException e) {
            source.sendFeedback(() -> Text.literal("\u00A7cNo se pudo recargar la configuracion. Se conserva la activa; revisa el log."), false);
            return 0;
        }
    }

    int comandoConfigReset(ServerCommandSource source) {
        ModConfig fresh = new ModConfig();
        ModConfig target = ModConfig.get();
        Map<java.lang.reflect.Field, Object> previous = new java.util.LinkedHashMap<>();
        try {
            for (var field : ModConfig.class.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                previous.put(field, field.get(target));
                field.set(target, field.get(fresh));
            }
            ModConfig.validate();
            me.shedaniel.autoconfig.AutoConfig.getConfigHolder(ModConfig.class).save();
            reapplyRuntimeConfig(source);
            source.sendFeedback(() -> Text.literal("\u00A7aConfiguracion reiniciada a valores por defecto."), true);
            return 1;
        } catch (Exception e) {
            for (var entry : previous.entrySet()) {
                try {
                    entry.getKey().set(target, entry.getValue());
                } catch (IllegalAccessException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
            }
            MCExtremo.LOGGER.error("No se pudo reiniciar la configuracion; se restaura la configuracion activa.", e);
            source.sendFeedback(() -> Text.literal("\u00A7cNo se pudo guardar la configuracion por defecto; se conserva la anterior."), false);
            return 0;
        }
    }

    int comandoConfigSet(ServerCommandSource source, String path, String value) {
        ModConfig.ConfigChangeResult result = ModConfig.setConfigValue(path, value);
        if (result.applied()) {
            reapplyRuntimeConfig(source);
            source.sendFeedback(() -> Text.literal("\u00A7a" + path + " establecido a: " + value), true);
        } else {
            String message = switch (result.status()) {
                case INVALID_PATH -> "Ruta de configuracion desconocida: " + path;
                case INVALID_VALUE -> "Valor invalido para " + path + ". Revisa el tipo y el rango permitido.";
                case SAVE_FAILED -> "No se pudo guardar " + path + ". Se restauro el valor anterior; revisa el log.";
                case APPLIED -> "Configuracion aplicada.";
            };
            source.sendFeedback(() -> Text.literal("\u00A7c" + message), false);
        }
        return result.applied() ? 1 : 0;
    }

    int comandoPvp(ServerCommandSource source, String estado) {
        if (estado.equalsIgnoreCase("on")) {
            mod.getPvpScheduler().forzarEstado(source.getServer(), true);
            source.sendFeedback(() -> Text.literal("\u00A7aPvP activado."), true);
        } else if (estado.equalsIgnoreCase("off")) {
            mod.getPvpScheduler().forzarEstado(source.getServer(), false);
            source.sendFeedback(() -> Text.literal("\u00A7aPvP desactivado."), true);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cUsa: /mce pvp <on|off>"), false);
        }
        return 1;
    }

    int comandoReload(ServerCommandSource source) {
        return comandoConfigReload(source);
    }

    int comandoRevivir(ServerCommandSource source, String nombre) {
        boolean revived = mod.getLivesManager().revivir(source.getServer(), nombre);
        if (revived) {
            source.sendFeedback(() -> Text.literal("\u00A7a" + nombre + " ha sido desbaneado y revivido."), true);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cNo se pudo resolver el perfil de " + nombre + "."), false);
        }
        return 1;
    }

    int comandoSaltarDias(ServerCommandSource source, int days) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        ServerWorld serverWorld = (ServerWorld) player.getWorld();
        mod.getZombieManager().skipDays(serverWorld, days);
        int newDay = mod.getZombieManager().getDay(serverWorld);
        source.sendFeedback(() -> Text.literal("\u00A7aSaltaste " + days + " dia(s). Ahora es dia " + newDay + "."), true);
        source.sendFeedback(() -> Text.literal("\u00A7eMultiplicador: " + mod.getZombieManager().getMultiplier(newDay) + "x"), false);
        return 1;
    }

    int comandoScoreboard(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores pueden usar este comando."), false);
            return 0;
        }
        if (mod.getScoreboardManager() != null) {
            mod.getScoreboardManager().forceUpdateScoreboard(player);
            source.sendFeedback(() -> Text.literal("\u00A7aHUD actualizado."), false);
        }
        return 1;
    }

    int comandoSetVidas(ServerCommandSource source, String nombre, int cantidad) {
        var player = CommandSupport.getOnlinePlayer(source.getServer(), nombre);
        if (player != null) {
            mod.getLivesManager().setVidas(player.getUuid(), cantidad);
            source.sendFeedback(() -> Text.literal("\u00A7aVidas de " + player.getName().getString() + " establecidas a " + cantidad + "."), true);
        } else {
            source.sendFeedback(() -> Text.literal("\u00A7cJugador no encontrado."), false);
        }
        return 1;
    }

    int comandoSpawnZombie(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        ServerWorld world = (ServerWorld) player.getWorld();
        var pos = player.getBlockPos().offset(player.getHorizontalFacing(), 3);
        ZombieEntity zombie = EntityType.ZOMBIE.create(world);
        if (zombie != null) {
            zombie.setPosition(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            world.spawnEntity(zombie);

            int day = mod.getZombieManager().getDay(world);
            mod.getZombieManager().applyScaling(zombie, day);
            zombie.setTarget(player);

            source.sendFeedback(() -> Text.literal("\u00A7aZombie spawneado con inteligencia nivel " + mod.getZombieManager().getIntelligenceName(mod.getZombieManager().getIntelligenceLevel(day))), true);
        }
        return 1;
    }

    int comandoUpdate(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal("\u00A7eRevisando GitHub Releases para la version del servidor..."), false);
        mod.getUpdateChecker().checkAsync(true).thenAccept(info ->
            source.getServer().execute(() -> mod.getUpdateChecker().sendStatus(source, info)));
        return 1;
    }

    int eventUsage(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal("§eUsa: /mce event start <type> [force]"), false);
        source.sendFeedback(() -> Text.literal("§7Tab muestra los tipos. 'force' omite los requisitos de horario y Amenaza."), false);
        source.sendFeedback(() -> Text.literal("§7Ejemplo: /mce event start blood_eclipse force"), false);
        source.sendFeedback(() -> Text.literal("§7Para el Trial grupal: /mce trial event start"), false);
        return 0;
    }

    int comandoWorldEventStart(ServerCommandSource source, String type, boolean ignoreConditions) {
        var result = mod.getWorldEventManager().forceStart(source.getServer(), type, ignoreConditions);
        if (!result.started()) {
            source.sendError(Text.literal(result.message()));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("§a" + result.message()), true);
        return 1;
    }

    int comandoWorldEventStatus(ServerCommandSource source) {
        String status = mod.getWorldEventManager().status();
        source.sendFeedback(() -> Text.literal("\u00A7eEvento mundial: \u00A7f" + status), false);
        return 1;
    }

    int comandoWorldEventStop(ServerCommandSource source) {
        if (!mod.getWorldEventManager().stop(source.getServer())) {
            source.sendError(Text.literal("No hay un evento mundial activo o en cuenta regresiva para detener."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("\u00A7aEvento mundial detenido."), true);
        return 1;
    }

    int comandoZombieInfo(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendFeedback(() -> Text.literal("\u00A7cSolo jugadores."), false);
            return 0;
        }
        ServerWorld world = (ServerWorld) player.getWorld();
        Collection<ZombieEntity> zombies = world.getEntitiesByClass(ZombieEntity.class, new Box(player.getBlockPos()).expand(50), e -> true);
        source.sendFeedback(() -> Text.literal("\u00A76=== Zombies en el mundo ==="), false);
        source.sendFeedback(() -> Text.literal("\u00A7eTotal cercanos: \u00A7f" + zombies.size()), false);
        for (ZombieEntity z : zombies) {
            double dist = z.distanceTo(player);
            double hp = z.getHealth();
            double maxHp = z.getMaxHealth();
            source.sendFeedback(() -> Text.literal("\u00A7e  - \u00A7f" + z.getName().getString() +
                " \u00A77(HP: " + (int) hp + "/" + (int) maxHp + ", Dist: " + (int) dist + "m)"), false);
        }
        return 1;
    }

    private void reapplyRuntimeConfig(ServerCommandSource source) {
        if (mod != null && mod.getHardcoreManager() != null && source.getServer() != null) {
            mod.getHardcoreManager().reapply(source.getServer());
        }
    }

}
