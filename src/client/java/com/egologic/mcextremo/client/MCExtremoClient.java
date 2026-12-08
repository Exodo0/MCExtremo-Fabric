package com.egologic.mcextremo.client;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.client.render.TrialBossRenderer;
import com.egologic.mcextremo.client.render.TrialWeaverRenderer;
import com.egologic.mcextremo.client.render.TrialGuardianSpiderRenderer;
import com.egologic.mcextremo.content.entity.ModEntities;
import com.egologic.mcextremo.network.VersionNetworking;
import com.egologic.mcextremo.network.SkillTreeNetworking;
import com.egologic.mcextremo.network.JournalNetworking;
import com.egologic.mcextremo.client.settings.ClientPreferences;
import com.egologic.mcextremo.client.settings.ClientPostEffects;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MCExtremoClient implements ClientModInitializer {
    private static final int VERSION_HANDSHAKE_RETRY_TICKS = 200;

    private int versionHandshakeTicks;
    private boolean versionHandshakeSent;
    private KeyBinding openSkillTreeKey;
    private KeyBinding useActiveSkillKey;
    private KeyBinding openJournalKey;
    private KeyBinding toggleHudKey;
    private KeyBinding openClientPreferencesKey;

    @Override
    public void onInitializeClient() {
        ClientPreferences.load();
        ClientPostEffects.register();
        com.egologic.mcextremo.client.ui.SurvivalStatusHud.register();
        WorldEventVisualClient.register();
        SkillTreeClientNetworking.register();
        JournalClientNetworking.register();
        ConfigMenuClientNetworking.register();
        com.egologic.mcextremo.client.screen.UpgradeMenuScreen.register();
        openSkillTreeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mcextremo.open_skill_tree", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.mcextremo"));
        useActiveSkillKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mcextremo.use_active_skill", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.mcextremo"));
        openJournalKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mcextremo.open_journal", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.mcextremo"));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mcextremo.toggle_hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.mcextremo"));
        openClientPreferencesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.mcextremo.client_preferences", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.mcextremo"));
        TrialCinematicClientNetworking.register();
        TrialCinematicController.register();
        TrialVisualClientController.register();
        EntityRendererRegistry.register(ModEntities.TRIAL_BOSS, TrialBossRenderer::new);
        EntityRendererRegistry.register(ModEntities.TRIAL_GUARDIAN_SPIDER, TrialGuardianSpiderRenderer::new);
        EntityRendererRegistry.register(ModEntities.TRIAL_WEAVER, context -> new TrialWeaverRenderer<>(context, .8f));
        EntityRendererRegistry.register(ModEntities.TRIAL_VENOM_WEAVER, context -> new TrialWeaverRenderer<>(context, .4f));
        ClientPlayNetworking.registerGlobalReceiver(VersionNetworking.VERSION_MATCH,
            (client, handler, buf, responseSender) -> {
            });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            versionHandshakeTicks = VERSION_HANDSHAKE_RETRY_TICKS;
            versionHandshakeSent = false;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            versionHandshakeTicks = 0;
            versionHandshakeSent = false;
            TrialCinematicController.stopAll();
            TrialVisualClientController.stopAll();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            trySendVersionHandshake();
            while (toggleHudKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    com.egologic.mcextremo.client.ui.SurvivalStatusHud.toggleVisibility();
                }
            }
            while (openSkillTreeKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(SkillTreeNetworking.OPEN_REQUEST)) {
                    ClientPlayNetworking.send(SkillTreeNetworking.OPEN_REQUEST, PacketByteBufs.empty());
                }
            }
            while (useActiveSkillKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(SkillTreeNetworking.USE_ACTIVE)) {
                    ClientPlayNetworking.send(SkillTreeNetworking.USE_ACTIVE, PacketByteBufs.empty());
                }
            }
            while (openJournalKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(JournalNetworking.OPEN_REQUEST)) {
                    ClientPlayNetworking.send(JournalNetworking.OPEN_REQUEST, PacketByteBufs.empty());
                }
            }
            while (openClientPreferencesKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) openClientPreferences(client);
            }
        });
        MCExtremo.LOGGER.info("MCExtremo client initialized");
    }

    /** Keep the YACL API behind reflection so clients without the optional library still load the mod. */
    private void openClientPreferences(MinecraftClient client) {
        if (!FabricLoader.getInstance().isModLoaded("yet_another_config_lib_v3")) {
            client.player.sendMessage(Text.translatable("message.mcextremo.client_preferences.install_yacl"), false);
            return;
        }
        try {
            Class<?> screenFactory = Class.forName("com.egologic.mcextremo.client.settings.YaclClientPreferencesScreen");
            Object screen = screenFactory.getMethod("create", Screen.class).invoke(null, client.currentScreen);
            if (screen instanceof Screen configScreen) {
                client.setScreen(configScreen);
            }
        } catch (ReflectiveOperationException | LinkageError error) {
            MCExtremo.LOGGER.warn("No se pudo abrir el menu local de preferencias de MCExtremo.", error);
            client.player.sendMessage(Text.translatable("message.mcextremo.client_preferences.open_failed"), false);
        }
    }

    private void trySendVersionHandshake() {
        if (versionHandshakeSent || versionHandshakeTicks <= 0) return;
        versionHandshakeTicks--;
        if (!ClientPlayNetworking.canSend(VersionNetworking.CLIENT_VERSION)) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(VersionNetworking.currentVersionOrUnknown());
        ClientPlayNetworking.send(VersionNetworking.CLIENT_VERSION, buf);
        versionHandshakeSent = true;
    }
}
