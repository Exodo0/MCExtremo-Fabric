package com.egologic.mcextremo.regression;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.data.DataManager;
import com.egologic.mcextremo.event.world.WorldEventManager;
import com.egologic.mcextremo.event.world.WorldEventType;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.world.GameMode;
import java.util.List;

import static com.egologic.mcextremo.event.world.WorldEventManager.StartStatus.*;

/** Exercises the registered command tree and real countdown with native server/player objects. */
public final class EventCommandRegression implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 1200)
    public void diagnosticsAndForcedInvocation(TestContext ctx) throws Exception {
        var mod = MCExtremo.getInstance();
        var server = ctx.getWorld().getServer();
        var world = server.getOverworld();
        var manager = mod.getWorldEventManager();
        var config = ModConfig.get();
        var previousConfig = config.eventosMundo;
        var previousSave = mod.getDataManager().getWorldEvent();
        long previousTime = world.getTimeOfDay();
        boolean previousPvp = mod.getPvpScheduler().isPvpEnabled();
        ServerPlayerEntity player = ctx.createMockCreativeServerPlayerInWorld();
        player.changeGameMode(GameMode.SURVIVAL);
        boolean added = !server.getPlayerManager().getPlayerList().contains(player);
        if (added) server.getPlayerManager().getPlayerList().add(player);
        try {
            config.eventosMundo = new ModConfig.EventosMundo();
            manager.resetSession();
            mod.getDataManager().setWorldEvent(new DataManager.WorldEventSave());
            world.setTimeOfDay(1000);
            var dispatcher = server.getCommandManager().getDispatcher();
            var source = server.getCommandSource();
            ctx.assertTrue(dispatcher.execute("mce event start", source) == 0, "missing type returns usage instead of syntax exception");
            ctx.assertTrue(dispatcher.execute("mce event stop", source) == 0, "idle stop is not reported as success");
            expect(ctx, manager.forceStart(server, "not_an_event", false), UNKNOWN_TYPE);
            var dayResult = manager.forceStart(server, "blood_eclipse", false);
            expect(ctx, dayResult, NIGHT_REQUIRED);
            ctx.assertTrue(dayResult.message().contains("noche") && dayResult.message().contains("blood_eclipse force"), "night rejection explains how to invoke it");
            expect(ctx, manager.forceStart(server, "corrupt_moon", false), NIGHT_REQUIRED);
            expect(ctx, manager.forceStart(server, "infernal_invasion", false), THREAT_REQUIRED);
            expect(ctx, manager.forceStart(server, "end_convergence", false), THREAT_REQUIRED);
            manager.resetSession();
            mod.getDataManager().setWorldEvent(new DataManager.WorldEventSave());
            ctx.assertTrue(dispatcher.execute("mce event start blood_eclipse force", source) == 1, "force command starts eclipse in daytime");
            ctx.assertTrue(manager.status().startsWith("COUNTDOWN"), "command installs a countdown");
            manager.tick(server);
            ctx.assertTrue(manager.status().startsWith("COUNTDOWN"), "first tick does not replace the new countdown with recovery");
            expect(ctx, manager.forceStart(server, "void_breach", true), ALREADY_RUNNING);
            for (int i = 0; i < 199; i++) manager.tick(server);
            ctx.assertTrue(manager.isActive(WorldEventType.ECLIPSE_SANGRIENTO), "forced daytime event becomes active after ten seconds");
            ctx.assertTrue(dispatcher.execute("mce event stop", source) == 1, "active event stops successfully");
            ctx.assertFalse(manager.stop(server), "repeated stop is not successful");

            world.setTimeOfDay(13000);
            expect(ctx, manager.forceStart(server, "blood_eclipse", false), STARTED);
            manager.stop(server);
            world.setTimeOfDay(1000);
            config.eventosMundo.eclipseActivado = false;
            expect(ctx, manager.forceStart(server, "blood_eclipse", true), TYPE_DISABLED);
            config.eventosMundo.eclipseActivado = true;
            config.eventosMundo.activado = false;
            expect(ctx, manager.forceStart(server, "void_breach", true), SYSTEM_DISABLED);
            config.eventosMundo.activado = true;

            config.eventosMundo.horaCazaActivado = true;
            mod.getPvpScheduler().forzarEstado(server, false);
            expect(ctx, manager.forceStart(server, "hunting_hour", true), PVP_REQUIRED);
            mod.getPvpScheduler().forzarEstado(server, true);
            for (WorldEventType type : WorldEventType.values()) {
                expect(ctx, manager.forceStart(server, type.commandName(), true), STARTED);
                ctx.assertTrue(manager.stop(server), "stop countdown for " + type.commandName());
            }

            // A request before the director's first tick must read persisted threat, not default to zero.
            var saved = new DataManager.WorldEventSave();
            saved.threat = 45;
            manager.resetSession();
            mod.getDataManager().setWorldEvent(saved);
            expect(ctx, manager.forceStart(server, "end_convergence", false), STARTED);
            ctx.assertTrue(manager.getThreat() == 45, "persisted threat is loaded before gating the request");
            manager.stop(server);

            // Automatic selection still enforces time and progression, even after forced requests.
            manager.resetSession();
            mod.getDataManager().setWorldEvent(new DataManager.WorldEventSave());
            var available = WorldEventManager.class.getDeclaredMethod("availableEvents", net.minecraft.server.world.ServerWorld.class);
            available.setAccessible(true);
            var naturalTypes = (List<WorldEventType>) available.invoke(manager, world);
            ctx.assertFalse(naturalTypes.contains(WorldEventType.ECLIPSE_SANGRIENTO) || naturalTypes.contains(WorldEventType.LUNA_CORRUPTA), "natural night events remain gated during daytime");
            ctx.assertFalse(naturalTypes.contains(WorldEventType.INVASION_INFERNAL) || naturalTypes.contains(WorldEventType.CONVERGENCIA_DEL_END), "natural progression still requires threat");

            // Vanilla's mock player overrides spectator checks, so simulate an empty player list.
            var onlinePlayers = List.copyOf(server.getPlayerManager().getPlayerList());
            server.getPlayerManager().getPlayerList().clear();
            try { expect(ctx, manager.forceStart(server, "blood_eclipse", true), NO_PLAYERS); }
            finally { server.getPlayerManager().getPlayerList().addAll(onlinePlayers); }
            ctx.complete();
        } finally {
            manager.endSession(server);
            manager.resetSession();
            mod.getDataManager().setWorldEvent(previousSave);
            config.eventosMundo = previousConfig;
            world.setTimeOfDay(previousTime);
            mod.getPvpScheduler().forzarEstado(server, previousPvp);
            if (added) server.getPlayerManager().getPlayerList().remove(player);
        }
    }

    private static void expect(TestContext ctx, WorldEventManager.StartResult result, WorldEventManager.StartStatus status) {
        ctx.assertTrue(result.status() == status, "Expected " + status + ", got " + result.status() + ": " + result.message());
    }
}
