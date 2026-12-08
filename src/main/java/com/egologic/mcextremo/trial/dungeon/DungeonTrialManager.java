package com.egologic.mcextremo.trial.dungeon;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.content.entity.boss.TrialBossAnimations;
import com.egologic.mcextremo.content.entity.boss.TrialBossEntity;
import com.egologic.mcextremo.content.entity.boss.TrialBossState;
import com.egologic.mcextremo.network.TrialCinematicNetworking;
import com.egologic.mcextremo.trial.TrialArenaSafety;
import com.egologic.mcextremo.trial.TrialMutator;
import com.egologic.mcextremo.trial.combat.ColossusCombat;
import com.egologic.mcextremo.trial.combat.TrialWaveActor;
import com.egologic.mcextremo.trial.revive.ReviveTrialManager;
import com.egologic.mcextremo.trial.visual.TrialMobAppearance;
import com.egologic.mcextremo.trial.visual.TrialVisualEvent;
import com.egologic.mcextremo.util.TextUtil;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import me.shedaniel.autoconfig.AutoConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server-authoritative solo dungeon run with incremental arena generation and explicit exit recovery. */
public final class DungeonTrialManager {
    public static final String STATE_DUNGEON_TRIAL = "DUNGEON_TRIAL";
    private static final int BUILD_BLOCKS_PER_TICK = 520;
    private static final int BOSS_INTRO_TICKS = 70;
    private static final int VICTORY_TICKS = 100;
    private static final int BOSS_ROOM_RADIUS = 11;

    private static final String[] ROOM_NAMES = {
        "Galeria de Ceniza", "Boveda Carmesi", "Sala de los Ecos",
        "Santuario Umbrio", "Puente del Vacio", "Salon del Trono"
    };

    private final MCExtremo mod;
    private final DungeonTrialArenaBuilder arenaBuilder = new DungeonTrialArenaBuilder();
    private final Map<UUID, Run> activeRuns = new HashMap<>();

    public DungeonTrialManager(MCExtremo mod) {
        this.mod = mod;
    }

    public boolean isInTrial(UUID playerId) {
        return activeRuns.containsKey(playerId);
    }

    public boolean isOccupied() {
        return !activeRuns.isEmpty();
    }

    public String getStatus(UUID playerId) {
        Run run = activeRuns.get(playerId);
        if (run == null) return "Sin expedicion activa";
        return switch (run.state) {
            case BUILDING -> "Construyendo la fortaleza";
            case PREPARING -> "Preparando " + ROOM_NAMES[run.stage];
            case CLEARING -> ROOM_NAMES[run.stage] + " — quedan " + countAlive(run) + " enemigos";
            case ADVANCING -> "Avanza a " + ROOM_NAMES[run.stage + 1];
            case BOSS_INTRO -> "El Coloso despierta";
            case BOSS_FIGHT -> "Combate contra el Coloso";
            case VICTORY -> "Fortaleza completada";
        };
    }

    public boolean start(ServerPlayerEntity player) {
        ModConfig.DungeonTrial config = ModConfig.get().dungeonTrial;
        if (!config.activado) {
            player.sendMessage(TextUtil.literal("&cEl Trial de la Fortaleza esta deshabilitado."), false);
            return false;
        }
        if (mod.isTrialParticipant(player.getUuid())) {
            player.sendMessage(TextUtil.literal("&cYa estas participando en un Trial."), false);
            return false;
        }
        if (isOccupied()) {
            player.sendMessage(TextUtil.literal("&cLa Fortaleza esta ocupada por otro aventurero."), false);
            return false;
        }
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
            player.sendMessage(TextUtil.literal("&cDebes estar vivo en Supervivencia o Aventura para entrar."), false);
            return false;
        }
        if (mod.getLivesManager().getVidas(player.getUuid()) <= 0) {
            player.sendMessage(TextUtil.literal("&cNo puedes entrar mientras estes eliminado."), false);
            return false;
        }

        ServerWorld destination = resolveWorld(player.getServer(), config.world);
        if (destination == null) {
            player.sendMessage(TextUtil.literal("&cNo se encontro el mundo configurado para el Trial."), false);
            return false;
        }
        if (destination.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendMessage(TextUtil.literal("&cLa dificultad Pacifica desactiva los enemigos del Trial."), false);
            return false;
        }

        BlockPos base = getPlayerBase(player.getUuid(), config);
        BlockPos nearCorner = base.add(-12, 0, -12);
        BlockPos farCorner = base.add((DungeonTrialArenaBuilder.ROOM_COUNT - 1) * DungeonTrialArenaBuilder.ROOM_SPACING + 12,
            DungeonTrialArenaBuilder.HEIGHT + 8, 12);
        if (!destination.isInBuildLimit(nearCorner) || !destination.isInBuildLimit(farCorner)
            || !destination.getWorldBorder().contains(nearCorner) || !destination.getWorldBorder().contains(farCorner)) {
            player.sendMessage(TextUtil.literal("&cLas coordenadas de la Fortaleza estan fuera del limite del mundo."), false);
            return false;
        }

        Run run;
        try {
            cleanTaggedMobs(destination, base);
            TrialMutator mutator = TrialMutator.resolve(base, mod.getDataManager().getRealDay(), false);
            run = new Run(player, destination, base, arenaBuilder.plan(base), mutator);
        } catch (RuntimeException error) {
            MCExtremo.LOGGER.error("No se pudo preparar la Fortaleza del Trial para " + player.getUuid(), error);
            player.sendMessage(TextUtil.literal("&cNo se pudo preparar la Fortaleza. Revisa las coordenadas y el log del servidor."), false);
            return false;
        }

        activeRuns.put(player.getUuid(), run);
        run.bossBar.addPlayer(player);
        run.bossBar.setPercent(0.0f);
        player.sendMessage(TextUtil.literal("&5Se abre la Fortaleza del Velo. &7La mazmorra se construira antes de transportarte."), false);
        updateBossBar(run);
        return true;
    }

    public boolean leave(ServerPlayerEntity player) {
        Run run = activeRuns.get(player.getUuid());
        if (run == null) {
            player.sendMessage(TextUtil.literal("&cNo estas dentro del Trial de la Fortaleza."), false);
            return false;
        }
        endRun(player, run, false, false);
        player.sendMessage(TextUtil.literal("&eAbandonaste la Fortaleza y regresaste al lugar de entrada."), false);
        return true;
    }

    public boolean setArena(ServerPlayerEntity player) {
        ModConfig.DungeonTrial config = ModConfig.get().dungeonTrial;
        config.world = player.getWorld().getRegistryKey().getValue().toString();
        config.x = player.getX();
        config.y = player.getY() - 1.0;
        config.z = player.getZ();
        try {
            AutoConfig.getConfigHolder(ModConfig.class).save();
            player.sendMessage(TextUtil.literal("&aBase del Trial de la Fortaleza guardada para " + config.world + "."), true);
            return true;
        } catch (RuntimeException error) {
            MCExtremo.LOGGER.error("No se pudo guardar la ubicacion de la Fortaleza", error);
            player.sendMessage(TextUtil.literal("&cNo se pudo guardar la ubicacion. Revisa el log del servidor."), false);
            return false;
        }
    }

    public void handleDeath(ServerPlayerEntity player) {
        Run run = activeRuns.get(player.getUuid());
        if (run == null) return;
        endRun(player, run, false, true);
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.TRIAL_FAILED, player.getPos(), 60,
            "Trial fallido", "La Fortaleza te expulsa de sus salones");
        player.sendMessage(TextUtil.literal("&cCaíste en la Fortaleza. &7No perdiste vidas; el intento queda sin recompensa."), false);
    }

    public void handleDisconnect(ServerPlayerEntity player) {
        Run run = activeRuns.get(player.getUuid());
        if (run == null) return;
        endRun(player, run, false, false);
    }

    public void tick(MinecraftServer server) {
        if (activeRuns.isEmpty()) return;
        for (Map.Entry<UUID, Run> entry : new ArrayList<>(activeRuns.entrySet())) {
            UUID playerId = entry.getKey();
            Run run = entry.getValue();
            if (activeRuns.get(playerId) != run) continue;
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null) {
                activeRuns.remove(playerId, run);
                cleanup(run);
                mod.getDataManager().setTrialState(playerId, ReviveTrialManager.STATE_ALIVE);
                continue;
            }

            if (run.state != State.BUILDING && run.state != State.VICTORY) keepPlayerInFortress(player, run);
            switch (run.state) {
                case BUILDING -> tickBuild(player, run);
                case PREPARING -> {
                    if (--run.timer <= 0) startRoom(player, run, 0);
                    else updateBossBar(run);
                }
                case CLEARING -> tickRoom(player, run);
                case ADVANCING -> tickAdvance(player, run);
                case BOSS_INTRO -> tickBossIntro(player, run);
                case BOSS_FIGHT -> tickBoss(player, run);
                case VICTORY -> {
                    updateBossBar(run);
                    if (--run.timer <= 0) {
                        rewardAndReturn(player, run);
                    }
                }
            }
        }
    }

    public void endSession(MinecraftServer server) {
        for (Map.Entry<UUID, Run> entry : new ArrayList<>(activeRuns.entrySet())) {
            Run run = entry.getValue();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player != null && run.state != State.BUILDING) returnPlayer(player, run, false);
            cleanup(run);
            mod.getDataManager().setTrialState(entry.getKey(), ReviveTrialManager.STATE_ALIVE);
        }
        activeRuns.clear();
    }

    private void tickBuild(ServerPlayerEntity player, Run run) {
        try {
            int end = Math.min(run.plan.size(), run.buildIndex + BUILD_BLOCKS_PER_TICK);
            for (; run.buildIndex < end; run.buildIndex++) {
                DungeonTrialArenaBuilder.Placement placement = run.plan.get(run.buildIndex);
                run.world.setBlockState(placement.position(), placement.state(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
            }
            run.bossBar.setPercent(run.plan.isEmpty() ? 1.0f : run.buildIndex / (float) run.plan.size());
            updateBossBar(run);
            if (run.buildIndex >= run.plan.size()) {
                run.plan = List.of();
                // The early cleanup at /start only sees chunks that are already loaded.
                // All arena chunks have now been touched by generation, so remove mobs left
                // behind by an interrupted run before opening this fresh instance.
                cleanTaggedMobs(run.world, run.base);
                run.state = State.PREPARING;
                run.stage = 0;
                run.timer = ModConfig.get().dungeonTrial.preparacionSegundos * 20;
                mod.getDataManager().setTrialState(player.getUuid(), STATE_DUNGEON_TRIAL);
                BlockPos start = DungeonTrialArenaBuilder.roomCenter(run.base, 0);
                player.teleport(run.world, start.getX() + .5, start.getY(), start.getZ() + .5, -90.0f, 0.0f);
                player.setVelocity(Vec3d.ZERO);
                player.velocityModified = true;
                player.fallDistance = 0;
                TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.START_TRIAL, Vec3d.ofCenter(run.base), 70,
                    "Fortaleza del Velo", "Atraviesa sus cinco salones y derrota al Coloso");
                if (run.mutator != TrialMutator.NONE) {
                    player.sendMessage(TextUtil.literal("&dMutador: &5" + run.mutator.displayName + " &7— " + run.mutator.description), false);
                }
                run.world.playSound(null, run.base, SoundEvents.BLOCK_END_PORTAL_SPAWN, SoundCategory.AMBIENT, .9f, .75f);
                updateBossBar(run);
            }
        } catch (RuntimeException error) {
            MCExtremo.LOGGER.error("Fallo al generar la Fortaleza del Trial en " + run.base, error);
            endRun(player, run, false, false);
            player.sendMessage(TextUtil.literal("&cLa construccion del Trial fallo. Regresaste a salvo; avisa al staff."), false);
        }
    }

    private void startRoom(ServerPlayerEntity player, Run run, int stage) {
        run.stage = MathHelper.clamp(stage, 0, DungeonTrialArenaBuilder.ROOM_COUNT - 1);
        run.state = run.stage == DungeonTrialArenaBuilder.ROOM_COUNT - 1 ? State.BOSS_INTRO : State.CLEARING;
        run.timer = run.stage == DungeonTrialArenaBuilder.ROOM_COUNT - 1 ? BOSS_INTRO_TICKS : 0;
        run.mobs.clear();
        BlockPos center = DungeonTrialArenaBuilder.roomCenter(run.base, run.stage);

        if (run.state == State.BOSS_INTRO) {
            if (!spawnBoss(player, run, center)) {
                endRun(player, run, false, false);
                player.sendMessage(TextUtil.literal("&cNo se pudo crear al Coloso. El intento se cancelo sin penalizacion."), false);
                return;
            }
            TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.BOSS_INTRO, Vec3d.ofCenter(center), BOSS_INTRO_TICKS,
                "El Coloso del Velo", "El señor de la Fortaleza despierta");
            run.world.playSound(null, center, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 1.0f, .7f);
        } else {
            spawnRoomMobs(player, run, stage, center);
            TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.DUNGEON_ROOM, Vec3d.ofCenter(center), 55,
                "Salon " + (stage + 1) + " — " + ROOM_NAMES[stage], "Derrota a los guardianes para abrir el porton");
        }
        updateBossBar(run);
    }

    private void tickRoom(ServerPlayerEntity player, Run run) {
        keepMobsInCurrentRoom(run);
        int alive = countAlive(run);
        updateBossBar(run);
        if (alive > 0) return;
        DungeonTrialArenaBuilder.openGate(run.world, run.base, run.stage);
        run.state = State.ADVANCING;
        run.world.playSound(null, DungeonTrialArenaBuilder.roomCenter(run.base, run.stage),
            SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, .9f, .8f);
        player.sendMessage(TextUtil.literal("&aLos guardianes cayeron. &eEl porton se abrio: avanza al siguiente salon."), true);
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.DUNGEON_ROOM,
            Vec3d.ofCenter(DungeonTrialArenaBuilder.roomCenter(run.base, run.stage)), 45,
            "Porton abierto", "Continua hacia " + ROOM_NAMES[run.stage + 1]);
        updateBossBar(run);
    }

    private void tickAdvance(ServerPlayerEntity player, Run run) {
        BlockPos next = DungeonTrialArenaBuilder.roomCenter(run.base, run.stage + 1);
        if (player.squaredDistanceTo(Vec3d.ofCenter(next)) <= 7.0 * 7.0) startRoom(player, run, run.stage + 1);
        else updateBossBar(run);
    }

    private void tickBossIntro(ServerPlayerEntity player, Run run) {
        Entity entity = run.bossId == null ? null : run.world.getEntity(run.bossId);
        if (!(entity instanceof TrialBossEntity boss) || !boss.isAlive()) {
            beginVictory(player, run);
            return;
        }
        if (--run.timer <= 0) {
            boss.setAiDisabled(false);
            boss.setTarget(player);
            boss.playBossState(TrialBossState.ROARING, 45);
            TrialCinematicNetworking.sendBossAnimation(player, boss.getId(), TrialBossAnimations.ROAR, 45);
            run.state = State.BOSS_FIGHT;
        }
        updateBossBar(run);
    }

    private void tickBoss(ServerPlayerEntity player, Run run) {
        Entity entity = run.bossId == null ? null : run.world.getEntity(run.bossId);
        if (!(entity instanceof TrialBossEntity boss) || !boss.isAlive()) {
            beginVictory(player, run);
            return;
        }

        float healthRatio = boss.getHealth() / Math.max(1.0f, boss.getMaxHealth());
        boolean phaseTwo = healthRatio <= .5f;
        if (phaseTwo && !run.phaseTwo) {
            run.phaseTwo = true;
            boss.combat().cancel();
            boss.playBossState(TrialBossState.PHASE_TRANSITION, ModConfig.get().visuals.phaseTransitionDurationTicks);
            TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.BOSS_PHASE_CHANGE, boss.getPos(),
                ModConfig.get().visuals.phaseTransitionDurationTicks, "El Coloso cambia de fase", "El castillo responde a su furia");
            run.world.playSound(null, boss.getBlockPos(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, .8f, .75f);
            run.world.spawnParticles(ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getY() + 1.0, boss.getZ(), 35, 1.4, 1.0, 1.4, .04);
        }
        if (!boss.isActionAnimating() || boss.combat().isActive()) {
            boss.combat().tick(boss, List.of(player), DungeonTrialArenaBuilder.roomCenter(run.base, run.stage),
                BOSS_ROOM_RADIUS, phaseTwo, false);
        }
        keepMobsInCurrentRoom(run);
        updateBossBar(run);
    }

    private void spawnRoomMobs(ServerPlayerEntity player, Run run, int stage, BlockPos center) {
        int count = Math.min(12, ModConfig.get().dungeonTrial.enemigosSalaIniciales + stage);
        for (int index = 0; index < count; index++) {
            EntityType<? extends HostileEntity> type = roomMobType(stage, index);
            HostileEntity mob = type.create(run.world);
            if (mob == null) continue;
            int[][] offsets = {{-5, -4}, {-5, 4}, {0, -5}, {0, 5}, {5, -4}, {5, 4}, {-3, 0}, {3, 0}, {-6, 1}, {6, -1}, {2, 6}, {-2, -6}};
            int[] offset = offsets[index % offsets.length];
            BlockPos spawn = center.add(offset[0], 0, offset[1]);
            mob.refreshPositionAndAngles(spawn.getX() + .5, spawn.getY(), spawn.getZ() + .5, run.world.random.nextFloat() * 360.0f, 0.0f);
            mob.addCommandTag(TrialMobAppearance.DUNGEON_TRIAL_TAG);
            boolean elite = stage >= 3 && index % 3 == 0;
            if (elite) TrialMobAppearance.markElite(mob);
            if (mob instanceof ZombieEntity || mob instanceof AbstractSkeletonEntity) {
                TrialMobAppearance.apply(mob, stage + 1, elite);
            } else {
                mob.setCustomName(Text.literal(elite ? "§dCentinela de la Fortaleza" : "§5Guardian del Salon"));
                mob.setCustomNameVisible(false);
            }
            run.mutator.apply(mob);
            mod.getZombieManager().applyTrialScaling(mob, mod.getDataManager().getRealDay());
            TrialMobAppearance.reveal(mob);
            mob.setPersistent();
            mob.setTarget(player);
            TrialMobAppearance.arrival(mob);
            run.world.spawnEntity(mob);
            run.mobs.add(mob.getUuid());
        }
        run.world.playSound(null, center, SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.HOSTILE, .7f, .7f + stage * .05f);
    }

    private EntityType<? extends HostileEntity> roomMobType(int stage, int index) {
        return switch (stage) {
            case 0 -> index % 4 == 3 ? EntityType.SKELETON : EntityType.ZOMBIE;
            case 1 -> index % 3 == 0 ? EntityType.HUSK : index % 3 == 1 ? EntityType.SKELETON : EntityType.ZOMBIE;
            case 2 -> index % 3 == 0 ? EntityType.STRAY : index % 3 == 1 ? EntityType.SPIDER : EntityType.HUSK;
            case 3 -> index % 3 == 0 ? EntityType.WITHER_SKELETON : index % 3 == 1 ? EntityType.CAVE_SPIDER : EntityType.STRAY;
            default -> index % 4 == 0 ? EntityType.WITHER_SKELETON : index % 4 == 1 ? EntityType.STRAY
                : index % 4 == 2 ? EntityType.SPIDER : EntityType.HUSK;
        };
    }

    private boolean spawnBoss(ServerPlayerEntity player, Run run, BlockPos center) {
        TrialBossEntity boss = ModEntities.TRIAL_BOSS.create(run.world);
        if (boss == null) return false;
        boss.refreshPositionAndAngles(center.getX() + .5, center.getY(), center.getZ() + .5, 90.0f, 0.0f);
        boss.addCommandTag(TrialMobAppearance.DUNGEON_TRIAL_TAG);
        TrialMobAppearance.markBoss(boss);
        TrialMobAppearance.reveal(boss);
        boss.setCustomName(Text.literal("§4El Coloso del Velo"));
        boss.setCustomNameVisible(true);
        boss.setPersistent();
        boss.setAiDisabled(true);
        boss.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_AXE));
        boss.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        boss.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        boss.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        boss.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 60 * 10, 1, false, true));
        boss.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 60 * 10, 1, false, true));
        run.mutator.apply(boss);
        var health = boss.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(boss.getMaxHealth() + ModConfig.get().dungeonTrial.jefeVidaExtra);
            boss.setHealth(boss.getMaxHealth());
        }
        var damage = boss.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null) damage.setBaseValue(damage.getBaseValue() + ModConfig.get().dungeonTrial.jefeDanoExtra);
        var armor = boss.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) armor.setBaseValue(armor.getBaseValue() + ModConfig.get().dungeonTrial.jefeArmaduraExtra);
        var follow = boss.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        if (follow != null) follow.setBaseValue(Math.max(48.0, follow.getBaseValue()));
        mod.getZombieManager().applyTrialScaling(boss, mod.getDataManager().getRealDay());
        boss.playBossState(TrialBossState.SPAWNING, BOSS_INTRO_TICKS);
        run.world.spawnEntity(boss);
        run.bossId = boss.getUuid();
        run.mobs.add(boss.getUuid());
        run.world.spawnParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + .5, center.getY() + 2.0, center.getZ() + .5, 55, 1.5, 2.0, 1.5, .06);
        run.world.playSound(null, center, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0f, .7f);
        TrialCinematicNetworking.sendBossAnimation(player, boss.getId(), TrialBossAnimations.SPAWN_INTRO, BOSS_INTRO_TICKS);
        return true;
    }

    private void keepPlayerInFortress(ServerPlayerEntity player, Run run) {
        BlockPos room = DungeonTrialArenaBuilder.roomCenter(run.base, run.stage);
        boolean advancing = run.state == State.ADVANCING;
        double maxX = room.getX() + (advancing ? DungeonTrialArenaBuilder.ROOM_SPACING + 9 : 9);
        boolean outside = player.getWorld() != run.world || player.getX() < run.base.getX() - 9
            || player.getX() > maxX || Math.abs(player.getZ() - run.base.getZ()) > 9
            || player.getY() < run.base.getY() || player.getY() > run.base.getY() + DungeonTrialArenaBuilder.HEIGHT + 4;
        if (!outside) return;
        player.teleport(run.world, room.getX() + .5, room.getY(), room.getZ() + .5, player.getYaw(), 0.0f);
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.fallDistance = 0;
        player.sendMessage(TextUtil.literal("&eLa Fortaleza cierra sus salidas. &7Completa el salon actual para avanzar."), true);
    }

    private void keepMobsInCurrentRoom(Run run) {
        BlockPos center = DungeonTrialArenaBuilder.roomCenter(run.base, run.stage);
        Box room = new Box(center).expand(9, 8, 9);
        for (UUID id : run.mobs) {
            Entity entity = run.world.getEntity(id);
            if (entity == null || !entity.isAlive() || entity instanceof TrialBossEntity) continue;
            if (entity.getX() < room.minX || entity.getX() > room.maxX || entity.getZ() < room.minZ || entity.getZ() > room.maxZ
                || entity.getY() < room.minY || entity.getY() > room.maxY) {
                entity.teleport(center.getX() + .5, center.getY(), center.getZ() + .5);
                entity.setVelocity(Vec3d.ZERO);
                entity.fallDistance = 0;
            }
        }
    }

    private int countAlive(Run run) {
        int alive = 0;
        for (UUID id : run.mobs) {
            Entity entity = run.world.getEntity(id);
            if (entity != null && entity.isAlive()) alive++;
        }
        return alive;
    }

    private void beginVictory(ServerPlayerEntity player, Run run) {
        run.state = State.VICTORY;
        run.timer = VICTORY_TICKS;
        run.mobs.clear();
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.BOSS_DEATH,
            Vec3d.ofCenter(DungeonTrialArenaBuilder.roomCenter(run.base, run.stage)), 65,
            "El Coloso ha caido", "La Fortaleza queda en silencio");
        TrialCinematicNetworking.sendVisualEvent(player, TrialVisualEvent.TRIAL_COMPLETE,
            Vec3d.ofCenter(DungeonTrialArenaBuilder.roomCenter(run.base, run.stage)), VICTORY_TICKS,
            "Trial completado", "Has conquistado la Fortaleza del Velo");
        run.world.playSound(null, run.base, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.AMBIENT, .9f, 1.0f);
        updateBossBar(run);
    }

    private void rewardAndReturn(ServerPlayerEntity player, Run run) {
        mod.getDataManager().recordTrialVictories(List.of(player.getUuid()));
        if (mod.getSkillTreeManager() != null) mod.getSkillTreeManager().recordDungeonTrialVictory(player);
        mod.getDailyMissionManager().onTrialComplete(player);
        int reward = ModConfig.get().dungeonTrial.fragmentosAlGanar
            + (run.mutator != TrialMutator.NONE ? ModConfig.get().trialMutators.fragmentosBonus : 0);
        mod.getRewardManager().giveFragments(player, reward);
        endRun(player, run, true, false);
        player.sendMessage(TextUtil.literal("&aConquistaste la Fortaleza del Velo. &eRecibiste "
            + reward + " Fragmentos de Horda."), false);
    }

    private void endRun(ServerPlayerEntity player, Run run, boolean completed, boolean died) {
        activeRuns.remove(player.getUuid());
        if (completed && run.bossId != null) {
            Entity boss = run.world.getEntity(run.bossId);
            if (boss instanceof TrialBossEntity trialBoss) trialBoss.playBossState(TrialBossState.DYING, ModConfig.get().visuals.bossDeathDurationTicks);
        }
        cleanup(run);
        returnPlayer(player, run, died);
        mod.getDataManager().setTrialState(player.getUuid(), ReviveTrialManager.STATE_ALIVE);
        TrialCinematicNetworking.sendStop(player);
    }

    private void returnPlayer(ServerPlayerEntity player, Run run, boolean died) {
        player.setCameraEntity(player);
        player.setNoGravity(false);
        player.setInvulnerable(false);
        player.extinguish();
        if (died) player.setHealth(Math.max(1.0f, Math.min(player.getMaxHealth(), Math.max(6.0f, player.getMaxHealth() * .35f))));
        player.teleport(run.returnWorld, run.returnX, run.returnY, run.returnZ, run.returnYaw, run.returnPitch);
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.fallDistance = 0;
    }

    private void cleanup(Run run) {
        for (UUID id : run.mobs) {
            Entity entity = run.world.getEntity(id);
            if (entity != null) entity.discard();
        }
        cleanTaggedMobs(run.world, run.base);
        run.bossBar.clearPlayers();
    }

    private void cleanTaggedMobs(ServerWorld world, BlockPos base) {
        Box area = new Box(base.getX() - 12, base.getY() - 2, base.getZ() - 12,
            base.getX() + (DungeonTrialArenaBuilder.ROOM_COUNT - 1) * DungeonTrialArenaBuilder.ROOM_SPACING + 13,
            base.getY() + DungeonTrialArenaBuilder.HEIGHT + 5, base.getZ() + 13);
        for (Entity entity : world.getEntitiesByClass(Entity.class, area,
            candidate -> candidate.getCommandTags().contains(TrialMobAppearance.DUNGEON_TRIAL_TAG))) {
            entity.discard();
        }
    }

    private void updateBossBar(Run run) {
        int total = DungeonTrialArenaBuilder.ROOM_COUNT;
        switch (run.state) {
            case BUILDING -> run.bossBar.setName(Text.literal("§5Fortaleza del Velo §7— §fConstruyendo "
                + Math.round(run.bossBar.getPercent() * 100) + "%"));
            case PREPARING -> run.bossBar.setName(Text.literal("§5Sala 1/6 §7— §fPreparacion " + Math.max(1, run.timer / 20) + "s"));
            case CLEARING -> {
                run.bossBar.setPercent(run.stage / (float) total);
                run.bossBar.setName(Text.literal("§5Sala " + (run.stage + 1) + "/6 §7— §f" + ROOM_NAMES[run.stage] + " §8| §c" + countAlive(run)));
            }
            case ADVANCING -> {
                run.bossBar.setPercent((run.stage + .85f) / total);
                run.bossBar.setName(Text.literal("§aPorton abierto §7— §fAvanza a " + ROOM_NAMES[run.stage + 1]));
            }
            case BOSS_INTRO -> run.bossBar.setName(Text.literal("§4El Coloso despierta §7— §c" + Math.max(1, run.timer / 20) + "s"));
            case BOSS_FIGHT -> {
                Entity entity = run.bossId == null ? null : run.world.getEntity(run.bossId);
                if (entity instanceof TrialBossEntity boss) run.bossBar.setPercent(MathHelper.clamp(boss.getHealth() / boss.getMaxHealth(), 0.0f, 1.0f));
                run.bossBar.setName(Text.literal("§4El Coloso del Velo §7— §c" + (run.bossId == null ? "" : bossHealth(run))));
            }
            case VICTORY -> {
                run.bossBar.setPercent(Math.max(0.05f, run.timer / (float) VICTORY_TICKS));
                run.bossBar.setName(Text.literal("§aFortaleza conquistada §7— §fRegreso en " + Math.max(1, run.timer / 20) + "s"));
            }
        }
    }

    private String bossHealth(Run run) {
        Entity entity = run.bossId == null ? null : run.world.getEntity(run.bossId);
        return entity instanceof TrialBossEntity boss ? Math.round(boss.getHealth()) + "/" + Math.round(boss.getMaxHealth()) + " HP" : "";
    }

    private static ServerWorld resolveWorld(MinecraftServer server, String value) {
        Identifier id = Identifier.tryParse(value == null ? "" : value.trim());
        if (id == null) return null;
        return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    private BlockPos getPlayerBase(UUID uuid, ModConfig.DungeonTrial config) {
        long most = uuid.getMostSignificantBits();
        long least = uuid.getLeastSignificantBits();
        int gridX = Math.floorMod((int) (most ^ (most >>> 32)), 2048);
        int gridZ = Math.floorMod((int) (least ^ (least >>> 32)), 2048);
        return new BlockPos((int) Math.floor(config.x + gridX * config.distanciaEntreMazmorras),
            (int) Math.floor(config.y),
            (int) Math.floor(config.z + gridZ * config.distanciaEntreMazmorras));
    }

    private static final class Run {
        final UUID playerId;
        final ServerWorld world;
        final BlockPos base;
        final ServerWorld returnWorld;
        final double returnX;
        final double returnY;
        final double returnZ;
        final float returnYaw;
        final float returnPitch;
        final ServerBossBar bossBar = new ServerBossBar(Text.literal("Fortaleza del Velo"), BossBar.Color.PURPLE, BossBar.Style.PROGRESS);
        final Set<UUID> mobs = new HashSet<>();
        final TrialMutator mutator;
        List<DungeonTrialArenaBuilder.Placement> plan;
        UUID bossId;
        State state = State.BUILDING;
        int buildIndex;
        int stage;
        int timer;
        boolean phaseTwo;

        Run(ServerPlayerEntity player, ServerWorld world, BlockPos base, List<DungeonTrialArenaBuilder.Placement> plan, TrialMutator mutator) {
            this.playerId = player.getUuid();
            this.world = world;
            this.base = base;
            this.returnWorld = player.getServerWorld();
            this.returnX = player.getX();
            this.returnY = player.getY();
            this.returnZ = player.getZ();
            this.returnYaw = player.getYaw();
            this.returnPitch = player.getPitch();
            this.plan = plan;
            this.mutator = mutator;
        }
    }

    private enum State { BUILDING, PREPARING, CLEARING, ADVANCING, BOSS_INTRO, BOSS_FIGHT, VICTORY }
}
