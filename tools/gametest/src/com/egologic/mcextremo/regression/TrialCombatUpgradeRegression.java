package com.egologic.mcextremo.regression;

import com.egologic.mcextremo.MCExtremo;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.NetworkState;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.UUID;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.content.entity.boss.TrialBossState;
import com.egologic.mcextremo.progression.upgrade.ArmorUpgradeManager.Tier;
import com.egologic.mcextremo.trial.combat.ColossusCombat.Attack;
import com.egologic.mcextremo.trial.combat.TrialWaveActor;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

import java.util.List;
import java.util.Map;

public final class TrialCombatUpgradeRegression implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void dodgingLockedAttack(TestContext ctx) throws ReflectiveOperationException {
        var center = ctx.getAbsolutePos(new BlockPos(16, 12, 16));
        var world = ctx.getWorld();
        var player = connectSurvivalPlayer(ctx);
        var protection = ServerPlayerEntity.class.getDeclaredField("joinInvulnerabilityTicks");
        protection.setAccessible(true);
        protection.setInt(player, 0);
        var boss = ModEntities.TRIAL_BOSS.create(world);
        boss.refreshPositionAndAngles(center.getX() + .5, center.getY() + 2, center.getZ() + .5, 0, 0);
        player.refreshPositionAndAngles(boss.getX() + 3, boss.getY(), boss.getZ(), 0, 0);
        float health = player.getHealth();
        try {
            ctx.assertTrue(boss.combat().begin(boss, player, Attack.SWEEP, null, center, 20), "sweep starts");
            for (int i = 0; i < 12; i++) boss.combat().tick(boss, List.of(player), center, 20, false, false);
            ctx.assertTrue(player.getHealth() == health, "windup does not deal damage");
            player.refreshPositionAndAngles(boss.getX() - 3, boss.getY(), boss.getZ(), 0, 0);
            for (int i = 0; i < 20; i++) boss.combat().tick(boss, List.of(player), center, 20, false, false);
            ctx.assertTrue(player.getHealth() == health, "stepping behind the locked sweep prevents damage");

            boss.setBossState(TrialBossState.IDLE);
            ctx.assertTrue(boss.combat().begin(boss, player, Attack.SWEEP, null, center, 20), "sweep can repeat");
            for (int i = 0; i < 13; i++) boss.combat().tick(boss, List.of(player), center, 20, false, false);
            ctx.assertTrue(player.getHealth() < health, "staying within the marked sweep deals damage");

            var zombie = EntityType.ZOMBIE.create(world);
            try {
                var actor = (TrialWaveActor) zombie;
                actor.mcextremo$arrive();
                ctx.assertTrue(actor.mcextremo$cue() == 0, "ordinary mobs have no Trial pose");
                zombie.addCommandTag("mcextremo_trial");
                actor.mcextremo$arrive();
                ctx.assertTrue(TrialWaveActor.Action.decode(actor.mcextremo$cue()) == TrialWaveActor.Action.ARRIVAL,
                    "Trial spawn state is tracked");
            } finally {
                zombie.discard();
            }
        } finally {
            boss.discard();
            player.discard();
        }
        ctx.complete();
    }

    private static ServerPlayerEntity connectSurvivalPlayer(TestContext ctx) {
        var world = ctx.getWorld();
        var server = world.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "test-trial-combat");
        var options = ConnectedClientData.createDefault(profile);
        var player = new ServerPlayerEntity(server, world, profile, options.syncedOptions());
        var connection = new ClientConnection(NetworkSide.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        channel.attr(ClientConnection.SERVERBOUND_PROTOCOL_KEY).set(NetworkState.PLAY.getHandler(NetworkSide.SERVERBOUND));
        server.getPlayerManager().onPlayerConnect(connection, player, options);
        player.changeGameMode(GameMode.SURVIVAL);
        return player;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void upgradesChargeOnlyEligibleOffers(TestContext ctx) {
        var mod = MCExtremo.getInstance();
        var player = ctx.createMockCreativeServerPlayerInWorld();
        var manager = mod.getArmorUpgradeManager();
        var rewards = mod.getRewardManager();
        try {
            player.getInventory().clear();
            var sword = new ItemStack(Items.IRON_SWORD);
            player.getInventory().setStack(0, sword);
            player.getInventory().setStack(1, rewards.createMaterial(10));
            var basic = manager.offers(player, sword).get(0);
            ctx.assertTrue(basic.tier() == Tier.BASIC && basic.choices().size() == 2, "sword has two basic results");
            var result = manager.purchase(player, sword, basic);
            ctx.assertTrue(result.getString().startsWith("Mejora aplicada"), "purchase succeeds");
            ctx.assertTrue(rewards.countMaterials(player) == 10 - basic.cost(), "one purchase charges one price");
            ctx.assertTrue(EnchantmentHelper.get(sword).size() == 1, "one result is applied");
            manager.purchase(player, sword, basic);
            ctx.assertTrue(rewards.countMaterials(player) == 10 - basic.cost(), "stale quote cannot charge again");

            EnchantmentHelper.set(Map.of(Enchantments.SMITE, 4, Enchantments.UNBREAKING, 2), sword);
            var maximum = manager.offers(player, sword).get(0);
            ctx.assertTrue(maximum.tier() == Tier.MAXIMUM && maximum.choices().size() == 1
                && maximum.choices().get(0).enchantment() == Enchantments.UNBREAKING, "Smite excludes Sharpness");
            ctx.assertTrue(maximum.needsTrial(), "maximum requires a personal Trial victory");
            manager.purchase(player, sword, maximum);
            ctx.assertTrue(EnchantmentHelper.getLevel(Enchantments.UNBREAKING, sword) == 2
                && rewards.countMaterials(player) == 10 - basic.cost(), "locked tier neither charges nor modifies equipment");
        } finally {
            player.discard();
        }
        ctx.complete();
    }
}
