package com.egologic.mcextremo.client;

import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.trial.visual.TrialVisualEvent;
import com.egologic.mcextremo.client.ui.ExtremoTheme;
import com.egologic.mcextremo.client.settings.ClientPreferences;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class TrialVisualClientController {
    private static final int FADE_TICKS = 14;
    private static ActiveVisual activeVisual;

    private record ActiveVisual(TrialVisualEvent event, Vec3d pos, int totalTicks, int ticksRemaining, String title, String subtitle) {
        ActiveVisual tick() {
            return new ActiveVisual(event, pos, totalTicks, ticksRemaining - 1, title, subtitle);
        }
    }

    private TrialVisualClientController() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(TrialVisualClientController::tick);
        HudRenderCallback.EVENT.register(TrialVisualClientController::renderHud);
    }

    public static void start(TrialVisualEvent event, Vec3d pos, int durationTicks, String title, String subtitle) {
        if (event == TrialVisualEvent.HORDE_START && !ModConfig.get().visuals.enableHordeVisualEffects) return;
        int ticks = Math.max(1, durationTicks);
        activeVisual = new ActiveVisual(event, pos, ticks, ticks, title == null ? "" : title, subtitle == null ? "" : subtitle);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && !ClientPreferences.get().reduceMotion) {
            switch (event) {
                case START_TRIAL -> client.player.playSound(SoundEvents.BLOCK_END_PORTAL_SPAWN, 0.75f, 0.9f);
                case HORDE_START -> client.player.playSound(SoundEvents.ENTITY_WITHER_SPAWN, 0.6f, 1.15f);
                case BOSS_INTRO -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 0.75f);
                case BOSS_PHASE_CHANGE -> client.player.playSound(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f, 0.8f);
                case BOSS_DEATH -> client.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_DEATH, 0.8f, 1.0f);
                case TRIAL_COMPLETE -> client.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
                case TRIAL_FAILED -> client.player.playSound(SoundEvents.ENTITY_WITHER_HURT, 0.8f, 0.7f);
                case DUNGEON_ROOM -> client.player.playSound(SoundEvents.BLOCK_CHAIN_PLACE, 0.55f, 0.8f);
            }
        }
    }

    public static void stopAll() {
        activeVisual = null;
    }

    private static void tick(MinecraftClient client) {
        if (activeVisual == null) return;
        if (client.player == null || client.world == null || activeVisual.ticksRemaining() <= 0) {
            activeVisual = null;
            return;
        }
        if (!ClientPreferences.get().reduceMotion && activeVisual.ticksRemaining() % 4 == 0) {
            int count = activeVisual.event() == TrialVisualEvent.HORDE_START ? 10 : 16;
            int particleBudget = Math.max(0, ModConfig.get().visuals.maxVisualParticlesPerTick);
            int emitted = 0;
            emitted += addParticle(client, ParticleTypes.REVERSE_PORTAL, activeVisual.pos().x, activeVisual.pos().y + 1.0, activeVisual.pos().z, 0.0, 0.04, 0.0, emitted, particleBudget);
            for (int i = 0; i < count && emitted < particleBudget; i++) {
                double angle = Math.PI * 2.0 * i / count + activeVisual.ticksRemaining() * 0.08;
                double radius = activeVisual.event() == TrialVisualEvent.BOSS_PHASE_CHANGE ? 2.8 : 1.8;
                emitted += addParticle(client,
                    activeVisual.event() == TrialVisualEvent.HORDE_START ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.DRAGON_BREATH,
                    activeVisual.pos().x + Math.cos(angle) * radius,
                    activeVisual.pos().y + 0.8 + Math.sin(activeVisual.ticksRemaining() * 0.08) * 0.25,
                    activeVisual.pos().z + Math.sin(angle) * radius,
                    0.0, 0.02, 0.0,
                    emitted, particleBudget
                );
            }
        }
        activeVisual = activeVisual.tick();
    }

    private static int addParticle(MinecraftClient client, net.minecraft.particle.ParticleEffect particle,
                                   double x, double y, double z, double velocityX, double velocityY, double velocityZ,
                                   int emitted, int budget) {
        if (client.world == null || emitted >= budget) return 0;
        client.world.addParticle(particle, x, y, z, velocityX, velocityY, velocityZ);
        return 1;
    }

    private static void renderHud(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (activeVisual == null || client.player == null || client.options.hudHidden) return;
        if (!ModConfig.get().visuals.enableTrialScreenEffects || !ClientPreferences.get().cinematicAnnouncements
            || ClientPreferences.get().reduceMotion) return;
        float alpha = getFadeAlpha(activeVisual, tickDelta);
        if (alpha <= .02f || activeVisual.title().isBlank()) return;
        ExtremoTheme.prepare();
        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        int panelWidth = Math.min(380, width - 24);
        int left = (width - panelWidth) / 2;
        int top = Math.max(6, Math.min(52, height / 6));
        int opacity = MathHelper.clamp((int) (alpha * 230), 4, 230);
        int accent = switch (activeVisual.event()) {
            case TRIAL_FAILED -> ExtremoTheme.RED;
            case TRIAL_COMPLETE -> ExtremoTheme.GREEN;
            case HORDE_START -> ExtremoTheme.CYAN;
            case DUNGEON_ROOM -> ExtremoTheme.CYAN;
            default -> ExtremoTheme.VIOLET;
        };
        context.fill(left, top, left + panelWidth, top + 44, (opacity << 24) | 0x101627);
        context.fill(left, top, left + 2, top + 44, (opacity << 24) | (accent & 0xFFFFFF));
        ExtremoTheme.text(context, client.textRenderer, activeVisual.title(), left + 12, top + 8, panelWidth - 24,
            (opacity << 24) | (accent & 0xFFFFFF));
        ExtremoTheme.text(context, client.textRenderer, activeVisual.subtitle(), left + 12, top + 23, panelWidth - 24,
            (opacity << 24) | (ExtremoTheme.TEXT & 0xFFFFFF));
        float remaining = (activeVisual.ticksRemaining() - tickDelta) / Math.max(1, activeVisual.totalTicks());
        context.fill(left, top + 43, left + Math.round(panelWidth * MathHelper.clamp(remaining, 0, 1)), top + 44,
            (opacity << 24) | (accent & 0xFFFFFF));
    }

    private static float getFadeAlpha(ActiveVisual visual, float tickDelta) {
        float elapsed = visual.totalTicks() - visual.ticksRemaining() + tickDelta;
        float fadeIn = MathHelper.clamp(elapsed / FADE_TICKS, 0.0f, 1.0f);
        float fadeOut = MathHelper.clamp((visual.ticksRemaining() - tickDelta) / FADE_TICKS, 0.0f, 1.0f);
        return Math.min(fadeIn, fadeOut);
    }
}
