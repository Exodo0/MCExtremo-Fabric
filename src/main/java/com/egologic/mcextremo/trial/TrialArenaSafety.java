package com.egologic.mcextremo.trial;

import com.egologic.mcextremo.MCExtremo;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.item.BlockItem;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Catch escapes before a missing floor or knockback can turn into wave progress. */
public final class TrialArenaSafety {
    private TrialArenaSafety() {}

    public static boolean outside(Entity entity, BlockPos center, int radius) {
        double dx = entity.getX() - (center.getX() + .5);
        double dz = entity.getZ() - (center.getZ() + .5);
        double limit = Math.max(6, radius - 1);
        return dx * dx + dz * dz > limit * limit || entity.getY() < center.getY() + 1;
    }

    public static void resetFall(Entity entity) {
        entity.fallDistance = 0;
        entity.setVelocity(0, 0, 0);
    }

    public static void register(MCExtremo mod) {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
            !participant(mod, player.getUuid()));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient() && participant(mod, player.getUuid())
                && player.getStackInHand(hand).getItem() instanceof BlockItem) return ActionResult.FAIL;
            return ActionResult.PASS;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!source.isOf(DamageTypes.FALL) && !source.isOf(DamageTypes.OUT_OF_WORLD)) return true;
            if (entity instanceof ServerPlayerEntity player) {
                return !mod.getReviveTrialManager().isInTrial(player.getUuid())
                    && !mod.getEventTrialManager().isParticipant(player.getUuid());
            }
            return !entity.getCommandTags().contains("mcextremo_trial")
                && !entity.getCommandTags().contains("mcextremo_event_trial");
        });
    }

    private static boolean participant(MCExtremo mod, java.util.UUID uuid) {
        return mod.getReviveTrialManager().isInTrial(uuid) || mod.getEventTrialManager().isParticipant(uuid);
    }
}
