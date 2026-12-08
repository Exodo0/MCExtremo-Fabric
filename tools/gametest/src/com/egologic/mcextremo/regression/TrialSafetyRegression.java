package com.egologic.mcextremo.regression;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.trial.TrialArenaSafety;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import java.lang.reflect.*;
import java.util.*;

/** Real generated arena floors, native damage handling, and recovery without healing or wave credit. */
public final class TrialSafetyRegression implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 1200)
    public void floorsAndEscapeRecovery(TestContext ctx) throws Exception {
        var mod = MCExtremo.getInstance();
        var world = ctx.getWorld();
        var center = ctx.getAbsolutePos(new BlockPos(128, 35, 128));
        int radius = 18;
        var eventBuilder = construct("com.egologic.mcextremo.trial.event.EventTrialArenaBuilder");
        var reviveBuilder = construct("com.egologic.mcextremo.trial.revive.ReviveTrialArenaBuilder");
        var taskType = Class.forName("com.egologic.mcextremo.trial.event.EventArenaBuildTask");
        var taskConstructor = taskType.getDeclaredConstructor(BlockPos.class, int.class);
        taskConstructor.setAccessible(true);
        var task = taskConstructor.newInstance(center, radius);
        var process = method(eventBuilder, "processArenaBuild", ServerWorld.class, taskType, int.class);
        int steps = 0;
        while (!(boolean) process.invoke(eventBuilder, world, task, 96)) {
            ctx.assertTrue(++steps < 10000, "arena generation must finish");
        }
        assertFloor(ctx, world, center, radius + 4);
        var reviveCenter = center.add(70, 0, 0);
        method(reviveBuilder, "generateIsland", ServerWorld.class, BlockPos.class, int.class)
            .invoke(reviveBuilder, world, reviveCenter, radius);
        assertFloor(ctx, world, reviveCenter, radius + 3);

        var mob = EntityType.ZOMBIE.create(world);
        mob.addCommandTag("mcextremo_event_trial");
        mob.refreshPositionAndAngles(center.getX() + radius + 12, center.getY() - 15, center.getZ(), 0, 0);
        world.spawnEntity(mob);
        mob.setHealth(7);
        mob.fallDistance = 90;
        var player = ctx.createMockCreativeServerPlayerInWorld();
        var eventManager = mod.getEventTrialManager();
        var active = field(eventManager, "activeEvent");
        var previousEvent = active.get(eventManager);
        int previousRadius = ModConfig.get().eventTrial.radioArena;
        int previousReviveRadius = ModConfig.get().reviveTrial.radioArena;
        Object event = construct("com.egologic.mcextremo.trial.event.EventTrial");
        field(event, "center").set(event, center);
        field(event, "mobs").set(event, new HashSet<>(Set.of(mob.getUuid())));
        field(event, "participants").set(event, new HashSet<>(Set.of(player.getUuid())));
        field(event, "tokens").set(event, 4);
        try {
            active.set(eventManager, event);
            ModConfig.get().eventTrial.radioArena = radius;
            ModConfig.get().reviveTrial.radioArena = radius;
            ctx.assertFalse(mob.damage(world.getDamageSources().outOfWorld(), 100), "void damage must not kill a Trial enemy");
            ctx.assertFalse(mob.damage(world.getDamageSources().fall(), 100), "fall damage must not count as a wave kill");
            method(eventManager, "keepMobsInside", ServerWorld.class, event.getClass()).invoke(eventManager, world, event);
            ctx.assertFalse(TrialArenaSafety.outside(mob, center, radius), "escaped enemy is returned to the floor");
            ctx.assertTrue(mob.isAlive() && mob.getHealth() == 7 && mob.fallDistance == 0, "enemy keeps health and loses fall momentum");
            ctx.assertTrue((int) method(eventManager, "countAliveMobs", ServerWorld.class, event.getClass()).invoke(eventManager, world, event) == 1, "returning an enemy earns no wave credit");
            player.setHealth(6);
            player.getHungerManager().setFoodLevel(8);
            player.refreshPositionAndAngles(center.getX() + radius + 10, center.getY() - 12, center.getZ(), 0, 0);
            player.fallDistance = 90;
            method(eventManager, "keepPlayerInside", net.minecraft.server.network.ServerPlayerEntity.class, ServerWorld.class, BlockPos.class)
                .invoke(eventManager, player, world, center);
            ctx.assertFalse(TrialArenaSafety.outside(player, center, radius), "escaped player is returned to arena");
            ctx.assertTrue(player.getHealth() == 6 && player.getHungerManager().getFoodLevel() == 8, "escaping does not refill health or food");
            ctx.assertTrue(player.fallDistance == 0 && (int) field(event, "tokens").get(event) == 4, "escape preserves attempt and resets fall");

            var trialType = Class.forName("com.egologic.mcextremo.trial.revive.Trial");
            var components = trialType.getRecordComponents();
            Class<?>[] types = Arrays.stream(components).map(RecordComponent::getType).toArray(Class<?>[]::new);
            Object[] values = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                values[i] = switch (components[i].getName()) {
                    case "uuid" -> player.getUuid();
                    case "center" -> reviveCenter;
                    case "bossBar" -> new ServerBossBar(Text.literal("Test"), BossBar.Color.PURPLE, BossBar.Style.PROGRESS);
                    case "mobIds" -> new HashSet<>(Set.of(mob.getUuid()));
                    default -> types[i] == int.class ? 0 : types[i] == boolean.class ? false : null;
                };
            }
            var constructor = trialType.getDeclaredConstructor(types);
            constructor.setAccessible(true);
            Object trial = constructor.newInstance(values);
            mob.refreshPositionAndAngles(reviveCenter.getX() + radius + 10, reviveCenter.getY() - 20, reviveCenter.getZ(), 0, 0);
            method(mod.getReviveTrialManager(), "keepTrialMobsInsideArena", ServerWorld.class, trialType)
                .invoke(mod.getReviveTrialManager(), world, trial);
            ctx.assertFalse(TrialArenaSafety.outside(mob, reviveCenter, radius), "Revive Trial also recovers escaped enemies");
            ctx.assertTrue(mob.getHealth() == 7, "Revive recovery preserves enemy health");
        } finally {
            active.set(eventManager, previousEvent);
            ModConfig.get().eventTrial.radioArena = previousRadius;
            ModConfig.get().reviveTrial.radioArena = previousReviveRadius;
            mob.discard();
            player.discard();
        }
        ctx.complete();
    }

    private static void assertFloor(TestContext ctx, ServerWorld world, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (x * x + z * z > radius * radius) continue;
            ctx.assertTrue(world.getBlockState(center.add(x, 1, z)).isFullCube(world, center.add(x, 1, z)), "floor gap at " + x + "," + z);
            ctx.assertTrue(world.getBlockState(center.add(x, -3, z)).isOf(net.minecraft.block.Blocks.BEDROCK), "unbreakable underfloor at " + x + "," + z);
        }
    }
    private static Object construct(String name) throws Exception {
        var c = Class.forName(name).getDeclaredConstructor(); c.setAccessible(true); return c.newInstance();
    }
    private static Method method(Object object, String name, Class<?>... types) throws Exception {
        var m = object.getClass().getDeclaredMethod(name, types); m.setAccessible(true); return m;
    }
    private static Field field(Object object, String name) throws Exception {
        var f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f;
    }
}
