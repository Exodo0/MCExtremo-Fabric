package com.egologic.mcextremo.player;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.TrialCinematicNetworking;
import com.egologic.mcextremo.trial.dungeon.DungeonTrialManager;
import com.egologic.mcextremo.trial.event.EventTrialManager;
import com.egologic.mcextremo.trial.revive.ReviveTrialManager;
import com.egologic.mcextremo.util.TextUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class TrialReturnRecovery {
    private TrialReturnRecovery() {}

    public static boolean recoverPosition(MCExtremo mod, ServerPlayerEntity player) {
        String state = mod.getDataManager().getTrialState(player.getUuid());
        boolean interrupted = EventTrialManager.STATE_EVENT_TRIAL.equals(state)
            || DungeonTrialManager.STATE_DUNGEON_TRIAL.equals(state)
            || ReviveTrialManager.STATE_VOLUNTARY_TRIAL.equals(state)
            || ReviveTrialManager.STATE_TRIAL.equals(state) || ReviveTrialManager.STATE_RETRY.equals(state);
        if (!mod.getDataManager().needsTrialReturn(player.getUuid()) && !interrupted && !isLegacyVoidPosition(player)) return false;
        // Preserve the marker until a safe position has actually been written to playerdata.
        mod.getDataManager().markTrialReturn(player.getUuid());
        SafePlayerReturn.teleportToSpawn(player);
        if (DungeonTrialManager.STATE_DUNGEON_TRIAL.equals(state)) {
            mod.getDataManager().setTrialState(player.getUuid(), ReviveTrialManager.STATE_ALIVE);
        }
        TrialCinematicNetworking.sendStop(player);
        player.sendMessage(TextUtil.literal("&eSe recupero tu posicion fuera de la arena del Trial."), false);
        return true;
    }

    public static void completeReturn(MCExtremo mod, ServerPlayerEntity player) {
        if (!mod.getDataManager().needsTrialReturn(player.getUuid())) return;
        if (mod.isTrialParticipant(player.getUuid())) return;
        var slots = mod.getDataManager().loadTrialInventory(player.getUuid(), player.getInventory().size());
        if (slots != null) {
            for (int i = 0; i < player.getInventory().size(); i++) player.getInventory().setStack(i, slots.get(i).copy());
            player.getInventory().markDirty();
        }
        player.getServer().getPlayerManager().savePlayerData(player);
        if (slots != null) mod.getDataManager().clearTrialInventory(player.getUuid());
        mod.getDataManager().clearTrialReturn(player.getUuid());
    }

    private static boolean isLegacyVoidPosition(ServerPlayerEntity player) {
        var config = ModConfig.get();
        var pos = player.getBlockPos();
        boolean matches = false;
        if (player.getWorld().getRegistryKey().equals(World.END)) {
            int spacing = Math.max(1, config.eventTrial.distanciaEntreArenas);
            long slot = Math.round((player.getX() - config.eventTrial.x) / spacing);
            matches = slot >= 0 && slot < 1000 && Math.abs(player.getX() - config.eventTrial.x - slot * spacing) <= config.eventTrial.radioArena + 20
                && Math.abs(player.getZ() - config.eventTrial.z) <= config.eventTrial.radioArena + 20;
        }
        String configuredWorld = config.reviveTrial.world;
        boolean trialWorld = player.getWorld().getRegistryKey().getValue().toString().equals(configuredWorld)
            || ("end".equalsIgnoreCase(configuredWorld) && player.getWorld().getRegistryKey().equals(World.END))
            || ("nether".equalsIgnoreCase(configuredWorld) && player.getWorld().getRegistryKey().equals(World.NETHER))
            || ("overworld".equalsIgnoreCase(configuredWorld) && player.getWorld().getRegistryKey().equals(World.OVERWORLD));
        if (trialWorld) {
            int slot = Math.floorMod(player.getUuid().hashCode(), 10_000);
            int spacing = config.reviveTrial.distanciaEntreIslas;
            for (int attempt = 1; attempt <= config.reviveTrial.maxIntentos; attempt++) {
                double x = Math.round(config.reviveTrial.x) + (slot % 100 - 50) * spacing + (attempt - 1) * spacing / 3;
                double z = Math.round(config.reviveTrial.z) + (slot / 100 - 50) * spacing;
                matches |= Math.abs(player.getX() - x) <= config.reviveTrial.radioArena + 20 && Math.abs(player.getZ() - z) <= config.reviveTrial.radioArena + 20;
            }
        }
        if (!matches) return false;
        // Migrate ALIVE players left in old, erased arenas, without relocating normal exploration.
        for (int y = pos.getY() - 1; y >= player.getWorld().getBottomY(); y--) {
            if (!player.getWorld().getBlockState(new BlockPos(pos.getX(), y, pos.getZ())).getCollisionShape(player.getWorld(), new BlockPos(pos.getX(), y, pos.getZ())).isEmpty()) return false;
        }
        return true;
    }
}
