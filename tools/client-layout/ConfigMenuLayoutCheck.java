import com.egologic.mcextremo.client.ui.ConfigMenuLayout;
import com.egologic.mcextremo.client.ui.ConfigMenuLayout.Rect;

/** Covers the screenshot regression: labels, text fields, toggles and navigation must never intersect. */
public final class ConfigMenuLayoutCheck {
    public static void main(String[] args) {
        int cases = 0;
        for (int windowWidth : new int[] {960, 1280, 1365, 1920, 2560, 3840}) {
            for (int windowHeight : new int[] {682, 720, 1080, 1440, 2160}) {
                for (int guiScale = 1; guiScale <= 6; guiScale++) {
                    int width = (windowWidth + guiScale - 1) / guiScale;
                    int height = (windowHeight + guiScale - 1) / guiScale;
                    if (width >= 240 && height >= 180) {
                        verify(width, height);
                        cases++;
                    }
                }
            }
        }
        for (int width : new int[] {240, 320, 426, 559, 560, 561, 683, 960}) {
            for (int height : new int[] {180, 200, 215, 216, 240, 341, 540}) {
                verify(width, height);
                cases++;
            }
        }
        require(ConfigMenuLayout.calculate(683, 341).sidebar(), "Screenshot dimensions retain the sidebar");
        require(!ConfigMenuLayout.calculate(426, 240).sidebar(), "Large GUI scale uses the top category selector");
        System.out.println("PASS: " + cases + " config layouts; labels, editors, buttons and footer stay separated.");
    }

    private static void verify(int width, int height) {
        var layout = ConfigMenuLayout.calculate(width, height);
        Rect viewport = new Rect(0, 0, width, height);
        contained(layout.panel(), viewport);
        contained(layout.close(), layout.panel());
        contained(layout.status(), layout.panel());
        contained(layout.categoryPager(), layout.panel());
        contained(layout.settingPager(), layout.panel());
        separate(layout.categoryPager(), layout.settingPager());
        separate(layout.settingPager(), layout.status());
        separate(layout.categoryPager(), layout.status());
        for (int row = 0; row < layout.settingsPerPage(); row++) {
            contained(layout.row(row), layout.settings());
            contained(layout.row(row), layout.panel());
            contained(layout.label(row), layout.row(row));
            contained(layout.editor(row), layout.row(row));
            contained(layout.save(row), layout.row(row));
            contained(layout.toggle(row), layout.row(row));
            require(layout.editor(row).width() >= 80, "Editable value retains usable width");
            separate(layout.label(row), layout.editor(row));
            separate(layout.label(row), layout.save(row));
            separate(layout.label(row), layout.toggle(row));
            separate(layout.editor(row), layout.save(row));
            separate(layout.row(row), layout.categoryPager());
            separate(layout.row(row), layout.settingPager());
            separate(layout.row(row), layout.status());
        }
    }

    private static void contained(Rect inner, Rect outer) {
        require(inner.width() > 0 && inner.height() > 0 && inner.x() >= outer.x() && inner.y() >= outer.y()
            && inner.right() <= outer.right() && inner.bottom() <= outer.bottom(), "Out of bounds: " + inner + " in " + outer);
    }

    private static void separate(Rect a, Rect b) {
        require(a.right() <= b.x() || a.x() >= b.right() || a.bottom() <= b.y() || a.y() >= b.bottom(), "Overlap: " + a + " / " + b);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
