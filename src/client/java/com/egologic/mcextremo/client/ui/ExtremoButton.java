package com.egologic.mcextremo.client.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Keeps vanilla keyboard/narration behaviour with a matching panel style. */
public final class ExtremoButton extends ButtonWidget {
    private boolean selected;

    public ExtremoButton(int x, int y, int width, int height, Text label, PressAction action) {
        super(x, y, width, height, label, action, DEFAULT_NARRATION_SUPPLIER);
    }

    public void setSelected(boolean selected) { this.selected = selected; }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        var font = MinecraftClient.getInstance().textRenderer;
        int fill = !active ? ExtremoTheme.BACKGROUND : selected ? 0xFF332B4D : isHovered() || isFocused() ? ExtremoTheme.RAISED : ExtremoTheme.SURFACE;
        int border = !active ? ExtremoTheme.BORDER : selected ? ExtremoTheme.VIOLET : isFocused() ? ExtremoTheme.CYAN : ExtremoTheme.BORDER;
        context.fill(getX(), getY(), getX() + width, getY() + height, fill);
        context.drawBorder(getX(), getY(), width, height, border);
        if (selected) context.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height - 1, ExtremoTheme.VIOLET);
        String label = font.trimToWidth(getMessage().getString(), Math.max(0, width - 6));
        context.drawText(font, label, getX() + (width - font.getWidth(label)) / 2,
            getY() + (height - 8) / 2, !active ? 0xFF65718B : selected ? ExtremoTheme.TEXT : ExtremoTheme.MUTED, false);
    }
}
