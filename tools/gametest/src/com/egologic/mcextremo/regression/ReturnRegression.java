package com.egologic.mcextremo.regression;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.data.DataManager;
import com.egologic.mcextremo.player.SafePlayerReturn;
import com.egologic.mcextremo.player.TrialReturnRecovery;
import com.egologic.mcextremo.player.WelcomeGuideManager;
import com.egologic.mcextremo.network.StatusHudNetworking;
import com.egologic.mcextremo.trial.event.EventTrialManager;
import com.egologic.mcextremo.trial.revive.ReviveTrialManager;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import java.lang.reflect.*;
import java.util.*;

/** Runs against native server worlds and playerdata; excluded from the distributed JAR. */
public final class ReturnRegression implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 1200)
    public void reconnectInventoryBookAndCommands(TestContext ctx) throws Exception {
        MCExtremo mod = MCExtremo.getInstance();
        var world = ctx.getWorld();
        var server = world.getServer();
        var player = ctx.createMockCreativeServerPlayerInWorld();
        player.changeGameMode(GameMode.SURVIVAL);
        ModConfig.get().eventTrial.limpiarArenaAlTerminar = false;
        ModConfig.get().reviveTrial.limpiarIslaAlTerminar = false;
        mod.getLivesManager().setVidas(player.getUuid(), 2);
        BlockPos arena = new BlockPos(256, 110, 256);

        // Reproduce event disconnect: inventory restored, ALIVE persisted, old arena later removed.
        Class<?> eventType = Class.forName("com.egologic.mcextremo.trial.event.EventTrial");
        Constructor<?> ctor = eventType.getDeclaredConstructor(); ctor.setAccessible(true);
        Object event = ctor.newInstance();
        set(event, "center", arena);
        set(event, "bossBar", new ServerBossBar(Text.literal("Regression"), BossBar.Color.PURPLE, BossBar.Style.PROGRESS));
        ((Set<UUID>) get(event, "participants")).add(player.getUuid());
        set(mod.getEventTrialManager(), "activeEvent", event);
        player.teleport(world, arena.getX(), arena.getY(), arena.getZ(), 0, 0);
        saveOriginal(mod, player);
        mod.getDataManager().setTrialState(player.getUuid(), EventTrialManager.STATE_EVENT_TRIAL);
        mod.getEventTrialManager().handleDisconnect(player);
        ctx.assertTrue("ALIVE".equals(mod.getDataManager().getTrialState(player.getUuid())), "event disconnect must reproduce ALIVE state");
        assertGear(ctx, player);
        mod.getEventTrialManager().endSession(server);
        verifyPersistedReturn(ctx, mod, player);
        player.setPosition(arena.getX(), world.getBottomY() - 5, arena.getZ());
        ctx.assertTrue(TrialReturnRecovery.recoverPosition(mod, player), "ALIVE event player requires recovery after event ends");
        TrialReturnRecovery.completeReturn(mod, player);
        assertSafe(ctx, player); assertGear(ctx, player);
        ctx.assertFalse(mod.getDataManager().needsTrialReturn(player.getUuid()), "safe return consumes marker");

        // Recovering again without a snapshot must not erase real equipment.
        mod.getDataManager().setTrialState(player.getUuid(), EventTrialManager.STATE_EVENT_TRIAL);
        ctx.assertTrue(mod.getEventTrialManager().recoverInterruptedEvent(player), "interrupted event is recognized");
        assertGear(ctx, player);

        // The same bug occurred in voluntary trials, whose disconnect also persists ALIVE.
        Class<?> trialType = Class.forName("com.egologic.mcextremo.trial.revive.Trial");
        Constructor<?> trialCtor = Arrays.stream(trialType.getDeclaredConstructors()).max(Comparator.comparingInt(Constructor::getParameterCount)).orElseThrow();
        trialCtor.setAccessible(true);
        Object[] args = new Object[trialCtor.getParameterCount()];
        Class<?>[] types = trialCtor.getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            args[i] = types[i] == int.class ? 0 : types[i] == boolean.class ? false : null;
            if (types[i] == UUID.class && i == 0) args[i] = player.getUuid();
            if (types[i] == BlockPos.class) args[i] = arena;
            if (types[i] == ServerBossBar.class) args[i] = new ServerBossBar(Text.literal("Regression"), BossBar.Color.PURPLE, BossBar.Style.PROGRESS);
            if (types[i] == Set.class) args[i] = new HashSet<UUID>();
        }
        args[args.length - 1] = true;
        Object trial = trialCtor.newInstance(args);
        ((Map<UUID, Object>) get(mod.getReviveTrialManager(), "activeTrials")).put(player.getUuid(), trial);
        saveOriginal(mod, player);
        mod.getDataManager().setTrialState(player.getUuid(), ReviveTrialManager.STATE_VOLUNTARY_TRIAL);
        player.setPosition(arena.getX(), arena.getY(), arena.getZ());
        mod.getReviveTrialManager().handleDisconnect(player);
        mod.getReviveTrialManager().endSession();
        verifyPersistedReturn(ctx, mod, player);
        player.setPosition(arena.getX(), world.getBottomY() - 5, arena.getZ());
        ctx.assertTrue(TrialReturnRecovery.recoverPosition(mod, player), "voluntary disconnect requires recovery");
        TrialReturnRecovery.completeReturn(mod, player);
        assertSafe(ctx, player); assertGear(ctx, player);
        mod.getDataManager().setTrialState(player.getUuid(), ReviveTrialManager.STATE_VOLUNTARY_TRIAL);
        mod.getReviveTrialManager().recoverInterruptedLivingTrial(player);
        assertGear(ctx, player);

        // A legacy retry remains resumable after a fresh DataManager reads the saved data.
        mod.getDataManager().markTrialReturn(player.getUuid());
        mod.getDataManager().setTrialState(player.getUuid(), ReviveTrialManager.STATE_RETRY);
        verifyPersistedReturn(ctx, mod, player);
        ctx.assertTrue(mod.getReviveTrialManager().canResumeTrial(player.getUuid()), "automatic retry remains available");
        mod.getDataManager().setTrialState(player.getUuid(), "ALIVE");
        TrialReturnRecovery.completeReturn(mod, player);

        // Migrate old saves that were already marked ALIVE with no return marker.
        var end = server.getWorld(net.minecraft.world.World.END);
        mod.getDataManager().clearTrialReturn(player.getUuid());
        mod.getDataManager().setTrialState(player.getUuid(), "ALIVE");
        player.teleport(end, ModConfig.get().eventTrial.x, end.getBottomY() - 5, ModConfig.get().eventTrial.z, 0, 0);
        ctx.assertTrue(TrialReturnRecovery.recoverPosition(mod, player), "legacy ALIVE event position is recovered");
        TrialReturnRecovery.completeReturn(mod, player);
        assertSafe(ctx, player);
        String previousWorld = ModConfig.get().reviveTrial.world;
        ModConfig.get().reviveTrial.world = "end";
        int islandSlot = Math.floorMod(player.getUuid().hashCode(), 10_000);
        double islandX = Math.round(ModConfig.get().reviveTrial.x) + (islandSlot % 100 - 50) * ModConfig.get().reviveTrial.distanciaEntreIslas;
        double islandZ = Math.round(ModConfig.get().reviveTrial.z) + (islandSlot / 100 - 50) * ModConfig.get().reviveTrial.distanciaEntreIslas;
        player.teleport(end, islandX, end.getBottomY() - 5, islandZ, 0, 0);
        ctx.assertTrue(TrialReturnRecovery.recoverPosition(mod, player), "legacy voluntary position with end alias is recovered");
        TrialReturnRecovery.completeReturn(mod, player);
        ModConfig.get().reviveTrial.world = previousWorld;
        assertSafe(ctx, player);
        ctx.assertFalse(TrialReturnRecovery.recoverPosition(mod, player), "normal safe exploration is not relocated");

        var root = server.getCommandManager().getDispatcher().getRoot().getChild("mce");
        ctx.assertTrue(root.getChild("missions") != null && root.getChild("guide") != null, "English player commands");
        ctx.assertTrue(root.getChild("misiones") == null && root.getChild("evento") == null, "Spanish command aliases removed");
        ctx.assertTrue(root.getChild("event").getChild("start").getChild("type") != null, "world event has type argument");
        ctx.assertTrue(root.getChild("trial").getChild("event").getChild("start") != null, "group event belongs under trial");

        ItemStack guide = WelcomeGuideManager.createBook();
        ctx.assertTrue(guide.isOf(Items.WRITTEN_BOOK), "welcome item is a written book");
        var pages = guide.getNbt().getList("pages", 8);
        ctx.assertTrue(pages.size() == 9, "guide has nine pages");
        for (int i = 0; i < pages.size(); i++) ctx.assertTrue(Text.Serialization.fromJson(pages.getString(i)) != null, "valid book text JSON");
        for (int i = 0; i < player.getInventory().size(); i++) player.getInventory().setStack(i, new ItemStack(Items.STONE, 64));
        server.getPlayerManager().getPlayerList().add(player);
        try {
            for (int i = 0; i < 20; i++) mod.getWelcomeGuideManager().tick(server);
            ctx.assertFalse(mod.getDataManager().hasReceivedWelcomeGuide(player.getUuid()), "full inventory defers delivery");
            player.getInventory().setStack(0, ItemStack.EMPTY);
            for (int i = 0; i < 20; i++) mod.getWelcomeGuideManager().tick(server);
            ctx.assertTrue(player.getInventory().getStack(0).isOf(Items.WRITTEN_BOOK), "first delivery inserts book");
            ctx.assertTrue(mod.getDataManager().hasReceivedWelcomeGuide(player.getUuid()), "delivery recorded");
            player.getInventory().setStack(1, ItemStack.EMPTY);
            for (int i = 0; i < 40; i++) mod.getWelcomeGuideManager().tick(server);
            ctx.assertTrue(player.getInventory().getStack(1).isEmpty(), "delivery is not repeated");
            DataManager loaded = new DataManager(mod);
            ctx.assertTrue(loaded.openSession(server) && loaded.hasReceivedWelcomeGuide(player.getUuid()), "delivery flag survives reload");
        } finally { server.getPlayerManager().getPlayerList().remove(player); }

        var packet = PacketByteBufs.create();
        try {
            var data = new StatusHudNetworking.Status(true, "MCExtremo", "Regression", 2, 3, 8, false, true, "18:20", 30, "Sin evento activo", true);
            data.write(packet);
            ctx.assertTrue(data.equals(StatusHudNetworking.Status.read(packet)), "HUD snapshot codec round trip");
        } finally { packet.release(); }
        ctx.complete();
    }

    private static void saveOriginal(MCExtremo mod, ServerPlayerEntity player) {
        player.getInventory().clear();
        player.getInventory().setStack(0, new ItemStack(Items.DIAMOND, 7));
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < player.getInventory().size(); i++) slots.add(player.getInventory().getStack(i).copy());
        mod.getDataManager().saveTrialInventory(player.getUuid(), slots);
        mod.getDataManager().markTrialReturn(player.getUuid());
        player.getInventory().setStack(0, new ItemStack(Items.WOODEN_SWORD));
    }
    private static void verifyPersistedReturn(TestContext ctx, MCExtremo mod, ServerPlayerEntity player) {
        DataManager reloaded = new DataManager(mod);
        ctx.assertTrue(reloaded.openSession(player.getServer()) && reloaded.needsTrialReturn(player.getUuid()), "pending return survives data reload");
    }
    private static void assertGear(TestContext ctx, ServerPlayerEntity player) {
        ctx.assertTrue(player.getInventory().getStack(0).isOf(Items.DIAMOND) && player.getInventory().getStack(0).getCount() == 7, "original gear is preserved");
    }
    private static void assertSafe(TestContext ctx, ServerPlayerEntity player) {
        ctx.assertTrue(player.getWorld() == player.getServer().getOverworld() && SafePlayerReturn.isSafe(player.getServerWorld(), player.getBlockPos()), "player stands on safe ground outside erased arena");
        ctx.assertTrue(player.fallDistance == 0 && player.getVelocity().lengthSquared() == 0, "fall momentum cleared");
    }
    private static Object get(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); return field.get(target);
    }
    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); field.set(target, value);
    }
}
