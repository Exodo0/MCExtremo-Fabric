package com.egologic.mcextremo.client.ui;

/** GUI-pixel geometry shared by rendering and widgets; independent of Minecraft for layout checks. */
public record ConfigMenuLayout(Rect panel, Rect categories, Rect settings, Rect categoryPager,
                               Rect settingPager, Rect status, Rect close, boolean sidebar) {
    public static final int ROW_HEIGHT = 58;
    public static final int CATEGORY_HEIGHT = 24;

    public record Rect(int x, int y, int width, int height) {
        public int right() { return x + width; }
        public int bottom() { return y + height; }
        public boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }
    }

    public static ConfigMenuLayout calculate(int width, int height) {
        int panelWidth = Math.min(920, Math.max(1, width - 16));
        int panelHeight = Math.min(520, Math.max(1, height - 16));
        Rect panel = new Rect((width - panelWidth) / 2, (height - panelHeight) / 2, panelWidth, panelHeight);
        boolean sidebar = panelWidth >= 544;
        boolean shortPanel = panelHeight < 200;
        int navWidth = sidebar ? Math.min(210, Math.max(150, panelWidth / 4)) : 0;
        int settingsX = panel.x + (sidebar ? navWidth + 24 : 12);
        int rowsY = panel.y + (shortPanel ? 60 : 68);
        int pagerY = panel.bottom() - (shortPanel ? 44 : 54);
        int rowAreaHeight = Math.max(ROW_HEIGHT, pagerY - rowsY - 6);
        Rect settings = new Rect(settingsX, rowsY, panel.right() - settingsX - 12, rowAreaHeight);
        Rect categories = sidebar
            ? new Rect(panel.x + 12, settings.y, navWidth, rowAreaHeight)
            : new Rect(panel.x + 12, panel.y + (shortPanel ? 32 : 38), panelWidth - 24, 22);
        return new ConfigMenuLayout(panel, categories, settings,
            new Rect(categories.x, sidebar ? pagerY : categories.y, categories.width, 20),
            new Rect(settings.x, pagerY, settings.width, 20),
            new Rect(panel.x + 12, panel.bottom() - (shortPanel ? 16 : 20), panelWidth - 24, 10),
            new Rect(panel.right() - 30, panel.y + 10, 18, 18), sidebar);
    }

    public int settingsPerPage() { return Math.max(1, settings.height / ROW_HEIGHT); }
    public int categoriesPerPage() { return sidebar ? Math.max(1, categories.height / CATEGORY_HEIGHT) : 1; }

    public Rect row(int index) {
        return new Rect(settings.x, settings.y + index * ROW_HEIGHT, settings.width, ROW_HEIGHT - 4);
    }

    public Rect label(int index) {
        Rect row = row(index);
        return new Rect(row.x + 8, row.y + 7, row.width - 16, 10);
    }

    public Rect editor(int index) {
        Rect row = row(index);
        return new Rect(row.x + 8, row.y + 26, row.width - 16 - 64 - 6, 20);
    }

    public Rect save(int index) {
        Rect row = row(index);
        return new Rect(row.right() - 8 - 64, row.y + 26, 64, 20);
    }

    public Rect toggle(int index) {
        Rect row = row(index);
        int width = Math.min(120, row.width - 16);
        return new Rect(row.right() - 8 - width, row.y + 26, width, 20);
    }
}
