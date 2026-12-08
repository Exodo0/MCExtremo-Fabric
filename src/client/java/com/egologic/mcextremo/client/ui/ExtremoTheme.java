package com.egologic.mcextremo.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Shared visual language for screens and event announcements. Coordinates use GUI pixels. */
public final class ExtremoTheme {
    public static final int BACKGROUND = 0xFF0C101B;
    public static final int SURFACE = 0xFF161D2E;
    public static final int RAISED = 0xFF202A40;
    public static final int BORDER = 0xFF384665;
    public static final int TEXT = 0xFFF0F3FF;
    public static final int MUTED = 0xFFA9B8D0;
    public static final int VIOLET = 0xFFB99AFF;
    public static final int CYAN = 0xFF72E2DE;
    public static final int GOLD = 0xFFE8C880;
    public static final int RED = 0xFFFF879B;
    public static final int GREEN = 0xFF8EE0B0;

    private ExtremoTheme() {}

    public static void prepare() {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    public static void backdrop(DrawContext ctx, int width, int height) {
        ctx.fillGradient(0, 0, width, height, 0xED090D18, 0xED181127);
        // Keep the star texture sparse: this method runs every frame on several screens.
        for (int i = 0; i < 48; i++) {
            int x = Math.floorMod(i * 7919 + 37, Math.max(1, width));
            int y = Math.floorMod(i * 1543 + 19, Math.max(1, height));
            ctx.fill(x, y, x + 1, y + 1, 0x244C638C);
        }
    }

    public static void panel(DrawContext ctx, int x, int y, int width, int height, int accent) {
        ctx.fill(x + 3, y + 4, x + width + 3, y + height + 4, 0x60000000);
        ctx.fill(x, y, x + width, y + height, BACKGROUND);
        ctx.drawBorder(x, y, width, height, BORDER);
        ctx.fill(x + 1, y + 1, x + width - 1, y + 3, accent);
        ctx.fillGradient(x + 1, y + 3, x + width - 1, y + Math.min(54, height - 1), SURFACE, BACKGROUND);
    }

    public static void progress(DrawContext ctx, int x, int y, int width, float value, int accent) {
        if (width < 2) return;
        float bounded = Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
        ctx.fill(x, y, x + width, y + 5, RAISED);
        int filled = Math.round(width * bounded);
        if (filled > 0) {
            ctx.fill(x, y, x + filled, y + 5, accent);
            ctx.fill(x, y, x + filled, y + 1, 0x60FFFFFF);
        }
    }

    public static void text(DrawContext ctx, TextRenderer font, String text, int x, int y, int width, int color) {
        ctx.drawText(font, font.trimToWidth(text, Math.max(0, width)), x, y, color, false);
    }
}
