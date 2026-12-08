import com.egologic.mcextremo.client.ui.StatusHudLayout;

/** Bounds checks independent of Minecraft's renderer. Run with Java 17; no Minecraft process is required. */
public final class StatusHudLayoutCheck {
    public static void main(String[] args) {
        int cases = 0;
        for (int width : new int[]{320, 426, 640, 683, 854, 960, 1280, 1920, 2560}) {
            for (int height : new int[]{180, 240, 342, 360, 480, 540, 720, 1080}) {
                for (float preferred : new float[]{.6f, 1, 1.5f, Float.NaN}) {
                    boolean compact = StatusHudLayout.useCompactPanel(width, height);
                    int panelWidth = compact ? 176 : 188;
                    for (int lines : new int[]{1, compact ? 2 : 3}) {
                        int panelHeight = (compact ? 117 : 154) + 11 * lines;
                        for (StatusHudLayout.ChatArea chat : new StatusHudLayout.ChatArea[]{null,
                            new StatusHudLayout.ChatArea(320, height * .55f),
                            new StatusHudLayout.ChatArea(width, height * .55f),
                            new StatusHudLayout.ChatArea(width, 0)}) {
                            var layout = StatusHudLayout.calculate(width, height, panelWidth, panelHeight, preferred, chat);
                            require(layout != null, "visible viewport must have a layout");
                            require(Float.isFinite(layout.scale()) && layout.scale() > 0, "finite positive scale");
                            require(layout.x() >= 7.99f && layout.y() >= 7.99f, "top and left margins");
                            require(layout.x() + layout.width() + 3 <= width - 7.99f, "right edge and shadow");
                            require(layout.y() + layout.height() + 3 <= height - 47.99f, "hotbar space");
                            cases++;
                        }
                    }
                }
            }
        }
        var wideChat = StatusHudLayout.calculate(640, 360, 188, 176, 1, new StatusHudLayout.ChatArea(640, 130));
        require(wideChat.y() + wideChat.height() + 3 <= 122.01f, "wide chat stays below the HUD when space permits");
        require(StatusHudLayout.useCompactPanel(426, 240), "large GUI uses compact mode");
        require(!StatusHudLayout.useCompactPanel(960, 540), "normal viewport uses expanded mode");
        require(StatusHudLayout.calculate(10, 10, 188, 176, 1, null) == null, "minimized viewport is skipped safely");
        System.out.println("HUD layout: " + cases + " viewport/scale/chat combinations passed.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
