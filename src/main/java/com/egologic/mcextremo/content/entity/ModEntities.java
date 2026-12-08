package com.egologic.mcextremo.content.entity;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.content.entity.boss.TrialBossEntity;
import com.egologic.mcextremo.content.entity.boss.TrialGuardianSpiderEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.CaveSpiderEntity;
import com.egologic.mcextremo.content.entity.trial.TrialWeaverEntity;
import com.egologic.mcextremo.content.entity.trial.TrialVenomWeaverEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static final EntityType<TrialBossEntity> TRIAL_BOSS = Registry.register(
        Registries.ENTITY_TYPE,
        new Identifier(MCExtremo.MOD_ID, "trial_boss"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, TrialBossEntity::new)
            .dimensions(EntityDimensions.fixed(0.9f, 2.35f))
            .trackRangeBlocks(96)
            .trackedUpdateRate(3)
            .forceTrackedVelocityUpdates(true)
            .build()
    );

    public static final EntityType<TrialGuardianSpiderEntity> TRIAL_GUARDIAN_SPIDER = Registry.register(
        Registries.ENTITY_TYPE,
        new Identifier(MCExtremo.MOD_ID, "trial_guardian_spider"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, TrialGuardianSpiderEntity::new)
            .dimensions(EntityDimensions.fixed(1.6f, 0.9f))
            .trackRangeBlocks(96)
            .trackedUpdateRate(3)
            .forceTrackedVelocityUpdates(true)
            .build()
    );

    public static final EntityType<TrialWeaverEntity> TRIAL_WEAVER = Registry.register(
        Registries.ENTITY_TYPE, new Identifier(MCExtremo.MOD_ID, "trial_weaver"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, TrialWeaverEntity::new)
            .dimensions(EntityDimensions.fixed(1.4f, 0.9f)).trackRangeBlocks(64).build());

    public static final EntityType<TrialVenomWeaverEntity> TRIAL_VENOM_WEAVER = Registry.register(
        Registries.ENTITY_TYPE, new Identifier(MCExtremo.MOD_ID, "trial_venom_weaver"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, TrialVenomWeaverEntity::new)
            .dimensions(EntityDimensions.fixed(0.7f, 0.5f)).trackRangeBlocks(64).build());

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TRIAL_BOSS, ZombieEntity.createZombieAttributes());
        FabricDefaultAttributeRegistry.register(TRIAL_GUARDIAN_SPIDER, SpiderEntity.createSpiderAttributes());
        FabricDefaultAttributeRegistry.register(TRIAL_WEAVER, SpiderEntity.createSpiderAttributes());
        FabricDefaultAttributeRegistry.register(TRIAL_VENOM_WEAVER, CaveSpiderEntity.createCaveSpiderAttributes());
        MCExtremo.LOGGER.info("MCExtremo entities registered");
    }
}
