package com.egologic.mcextremo.client.ui;

import com.egologic.mcextremo.config.ModConfig;
import com.egologic.mcextremo.network.StatusHudNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.util.math.MathHelper;

public final class SurvivalStatusHud {
    private static StatusHudNetworking.Status status;
    private static long receivedAt;
    private static boolean hiddenByPlayer;

    private SurvivalStatusHud() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(StatusHudNetworking.STATUS, (client, handler, buf, sender) -> {
            var incoming = StatusHudNetworking.Status.read(buf);
            client.execute(() -> { status = incoming; receivedAt = System.nanoTime(); });
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> clear());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        HudRenderCallback.EVENT.register((context, delta) -> {
            var client = MinecraftClient.getInstance();
            if (hiddenByPlayer || status == null || !status.enabled() || client.player == null || client.options.hudHidden
                || !allowsScreen(client.currentScreen) || client.getDebugHud().shouldShowDebugHud()
                || System.nanoTime() - receivedAt > 10_000_000_000L) return;
            draw(context, client.textRenderer, status, client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
        });
    }

    public static void toggleVisibility() { hiddenByPlayer = !hiddenByPlayer; }

    public static void clear() { status = null; }

    public static boolean allowsScreen(Screen screen) {
        return screen == null || screen instanceof ChatScreen;
    }

    /** Also used by development previews with explicit fixture values. */
    public static void draw(DrawContext ctx, TextRenderer font, StatusHudNetworking.Status data, int screenWidth, int screenHeight) {
        ExtremoTheme.prepare();
        var config = ModConfig.get().scoreboard;
        boolean compact = StatusHudLayout.useCompactPanel(screenWidth, screenHeight);
        int width = compact ? 176 : 188;
        int maxEventLines = compact ? 2 : 3;
        var eventLines = font.wrapLines(net.minecraft.text.Text.literal(data.event()), width - 24);
        int eventHeight = Math.min(maxEventLines, eventLines.size()) * 11;
        int height = (compact ? 117 : 154) + eventHeight;
        var client = MinecraftClient.getInstance();
        StatusHudLayout.ChatArea chat = null;
        if (client.currentScreen instanceof ChatScreen) {
            var chatHud = client.inGameHud.getChatHud();
            chat = new StatusHudLayout.ChatArea(chatHud.getWidth() + 8, screenHeight - 40 - chatHud.getHeight());
        }
        var layout = StatusHudLayout.calculate(screenWidth, screenHeight, width, height, config.hudScale, chat);
        if (layout == null) return;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(layout.x(), layout.y(), 0);
        ctx.getMatrices().scale(layout.scale(), layout.scale(), 1);
        int alpha = Math.round(MathHelper.clamp(config.hudOpacity, .65f, 1f) * 255);
        ctx.fill(3, 4, width + 3, height + 4, 0x40000000);
        ctx.fill(0, 0, width, height, alpha << 24 | 0x0D1320);
        ctx.drawBorder(0, 0, width, height, ExtremoTheme.BORDER);
        ctx.fill(0, 0, width, 2, ExtremoTheme.VIOLET);
        int eventY;
        if (compact) {
            int nameWidth = Math.min(70, font.getWidth(data.playerName()));
            ExtremoTheme.text(ctx, font, data.title(), 12, 11, width - 32 - nameWidth, ExtremoTheme.VIOLET);
            ExtremoTheme.text(ctx, font, data.playerName(), width - 12 - nameWidth, 11, nameWidth, ExtremoTheme.TEXT);
            ctx.fill(12, 26, width - 12, 27, ExtremoTheme.BORDER);
            label(ctx, font, "VIDAS", data.lives() + " / " + data.maxLives(), 35, width,
                data.lives() <= 1 ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            ExtremoTheme.progress(ctx, 12, 48, width - 24, data.lives() / (float) Math.max(1, data.maxLives()),
                data.lives() <= 1 ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            label(ctx, font, "PVP", (data.pvp() ? "ON" : "OFF") + " / " + data.timer(), 61, width,
                data.pvp() ? ExtremoTheme.RED : ExtremoTheme.CYAN);
            label(ctx, font, "DIA " + data.day(), data.hardcore() ? "HARDCORE" : "SURVIVAL", 75, width,
                data.hardcore() ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            ctx.fill(12, 90, width - 12, 91, ExtremoTheme.BORDER);
            label(ctx, font, "EVENTO", "AMENAZA " + MathHelper.clamp(data.threat(), 0, 100), 98, width, ExtremoTheme.VIOLET);
            eventY = 111;
        } else {
            ExtremoTheme.text(ctx, font, data.title(), 12, 11, width - 24, ExtremoTheme.VIOLET);
            ExtremoTheme.text(ctx, font, data.playerName(), 12, 26, width - 24, ExtremoTheme.TEXT);
            ctx.fill(12, 42, width - 12, 43, ExtremoTheme.BORDER);
            label(ctx, font, "VIDAS", data.lives() + " / " + data.maxLives(), 52, width,
                data.lives() <= 1 ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            ExtremoTheme.progress(ctx, 12, 66, width - 24, data.lives() / (float) Math.max(1, data.maxLives()),
                data.lives() <= 1 ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            label(ctx, font, "PVP", data.pvp() ? "ACTIVO" : "DESACTIVADO", 80, width, data.pvp() ? ExtremoTheme.RED : ExtremoTheme.CYAN);
            label(ctx, font, data.scheduledPvp() ? "CAMBIO EN" : "CONTROL", data.timer(), 94, width, ExtremoTheme.MUTED);
            label(ctx, font, "DIA " + data.day(), data.hardcore() ? "HARDCORE" : "SURVIVAL", 108, width,
                data.hardcore() ? ExtremoTheme.RED : ExtremoTheme.GREEN);
            ctx.fill(12, 124, width - 12, 125, ExtremoTheme.BORDER);
            label(ctx, font, "EVENTO", "AMENAZA " + MathHelper.clamp(data.threat(), 0, 100), 133, width, ExtremoTheme.VIOLET);
            eventY = 148;
        }
        for (int i = 0; i < Math.min(maxEventLines, eventLines.size()); i++) {
            ctx.drawText(font, eventLines.get(i), 12, eventY + i * 11, ExtremoTheme.TEXT, false);
        }
        ctx.getMatrices().pop();
    }

    private static void label(DrawContext ctx, TextRenderer font, String label, String value, int y, int panelWidth, int color) {
        int valueWidth = Math.min(100, font.getWidth(value));
        ExtremoTheme.text(ctx, font, label, 12, y, panelWidth - 32 - valueWidth, ExtremoTheme.MUTED);
        ExtremoTheme.text(ctx, font, value, panelWidth - 12 - valueWidth, y, valueWidth, color);
    }
}
