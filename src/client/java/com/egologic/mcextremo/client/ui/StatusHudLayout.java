package com.egologic.mcextremo.client.ui;

/** GUI coordinates only: resizing and changing Minecraft's GUI scale both update this layout. */
public record StatusHudLayout(float x, float y, float scale, float width, float height) {
    private static final int MARGIN = 8;
    private static final int SHADOW = 3;
    private static final int HOTBAR_SPACE = 48;

    public record ChatArea(float right, float top) {}

    public static boolean useCompactPanel(int screenWidth, int screenHeight) {
        return screenWidth < 560 || screenHeight < 300;
    }

    public static StatusHudLayout calculate(int screenWidth, int screenHeight, int panelWidth, int panelHeight,
                                             float preferredScale, ChatArea chat) {
        float availableWidth = screenWidth - MARGIN * 2f - SHADOW;
        float bottom = Math.max(MARGIN, screenHeight - HOTBAR_SPACE);
        float availableHeight = bottom - MARGIN - SHADOW;
        if (availableWidth <= 0 || availableHeight <= 0 || panelWidth <= 0 || panelHeight <= 0) return null;
        float requested = Float.isFinite(preferredScale) ? clamp(preferredScale, .6f, 1.5f) : 1;
        float widthBudget = Math.min(availableWidth, Math.max(120, screenWidth * .24f));
        float heightBudget = Math.min(availableHeight, Math.max(80, screenHeight * .43f));
        float scale = Math.min(requested, Math.min(widthBudget / panelWidth, heightBudget / panelHeight));
        float width = panelWidth * scale;
        float height = panelHeight * scale;
        float x = screenWidth - MARGIN - SHADOW - width;
        float y = clamp(screenHeight * .23f, MARGIN, bottom - SHADOW - height);
        if (chat != null && chat.right() > x - MARGIN && y + height + SHADOW > chat.top()) {
            float aboveChat = chat.top() - MARGIN * 2 - SHADOW;
            // Move above wide chat panels when there is room for a readable panel.
            if (aboveChat >= Math.max(40, screenHeight * .18f)) {
                scale = Math.min(scale, aboveChat / panelHeight);
                width = panelWidth * scale;
                height = panelHeight * scale;
                x = screenWidth - MARGIN - SHADOW - width;
                y = Math.min(y, chat.top() - MARGIN - SHADOW - height);
            }
        }
        return new StatusHudLayout(x, y, scale, width, height);
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
