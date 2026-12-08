package com.egologic.mcextremo.client.screen;

import com.egologic.mcextremo.client.ui.ExtremoTheme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import com.egologic.mcextremo.client.ui.ExtremoButton;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/** A scrollable journal. Layout and hit targets share the same GUI bounds. */
public class SurvivalJournalScreen extends Screen {
    private final int day, lives, maxLives, hearts, threat, skillPoints, spentPoints;
    private final String threatTier, eventStatus, activeSkill;
    private final List<MissionLine> missions;
    private final MissionLine weekly;
    private Tab tab = Tab.SUMMARY;
    private int left, top, panelWidth, panelHeight, contentHeight;
    private double scroll;
    private final ExtremoButton[] tabs = new ExtremoButton[3];

    public record MissionLine(String description, int progress, int objective, boolean complete) {}

    public SurvivalJournalScreen(int schema, int day, int lives, int maxLives, int hearts, int threat,
                                 String threatTier, String eventStatus, int skillPoints, int spentPoints,
                                 String activeSkill, List<MissionLine> missions, MissionLine weekly) {
        super(Text.literal("Diario de Supervivencia"));
        this.day = day;
        this.lives = lives;
        this.maxLives = maxLives;
        this.hearts = hearts;
        this.threat = threat;
        this.threatTier = threatTier;
        this.eventStatus = eventStatus;
        this.skillPoints = skillPoints;
        this.spentPoints = spentPoints;
        this.activeSkill = activeSkill;
        this.missions = List.copyOf(missions);
        this.weekly = weekly;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(660, width - 16);
        panelHeight = Math.min(400, height - 16);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int tabWidth = (panelWidth - 24) / 3;
        for (Tab value : Tab.values()) {
            int i = value.ordinal();
            tabs[i] = addDrawableChild(new ExtremoButton(left + 12 + i * tabWidth, top + 46,
                tabWidth - 3, 20, Text.literal(value.label), button -> selectTab(value)));
        }
        addDrawableChild(new ExtremoButton(left + panelWidth - 30, top + 12, 18, 18,
            Text.literal("×"), button -> close()));
        selectTab(tab);
    }

    private void selectTab(Tab selected) {
        tab = selected;
        scroll = 0;
        for (Tab value : Tab.values()) {
            if (tabs[value.ordinal()] != null) tabs[value.ordinal()].setSelected(value == selected);
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // The custom backdrop is drawn before widgets; vanilla's dimming pass would cover it.
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ExtremoTheme.prepare();
        ExtremoTheme.backdrop(ctx, width, height);
        ExtremoTheme.panel(ctx, left, top, panelWidth, panelHeight, ExtremoTheme.VIOLET);
        ExtremoTheme.text(ctx, textRenderer, "MCE / DIARIO DE SUPERVIVENCIA", left + 14, top + 15, panelWidth - 50, ExtremoTheme.TEXT);
        ExtremoTheme.text(ctx, textRenderer, "DIA " + day + "   /   Tu expedicion", left + 14, top + 30, panelWidth - 50, ExtremoTheme.MUTED);
        int x = left + 14, y = top + 78, w = panelWidth - 36;
        int viewport = Math.max(1, panelHeight - 106);
        ctx.enableScissor(x, y, x + w, y + viewport);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, -scroll, 0);
        int end = switch (tab) {
            case SUMMARY -> summary(ctx, x, y, w);
            case MISSIONS -> missions(ctx, x, y, w);
            case PROGRESSION -> progression(ctx, x, y, w);
        };
        contentHeight = end - y;
        ctx.getMatrices().pop();
        ctx.disableScissor();
        scroll = MathHelper.clamp(scroll, 0, Math.max(0, contentHeight - viewport));
        if (contentHeight > viewport) {
            int thumb = Math.max(12, viewport * viewport / contentHeight);
            int offset = (int) ((viewport - thumb) * scroll / Math.max(1, contentHeight - viewport));
            ctx.fill(left + panelWidth - 12, y, left + panelWidth - 10, y + viewport, ExtremoTheme.RAISED);
            ctx.fill(left + panelWidth - 12, y + offset, left + panelWidth - 10, y + offset + thumb, ExtremoTheme.VIOLET);
        }
        ExtremoTheme.text(ctx, textRenderer, "Rueda: desplazar   /   Tab: navegar   /   Esc: volver", x, top + panelHeight - 17, w, ExtremoTheme.MUTED);
        // Draw widgets after custom surfaces so both mouse and keyboard focus remain visible.
        super.render(ctx, mouseX, mouseY, delta);
    }

    private int summary(DrawContext ctx, int x, int y, int w) {
        int gap = 6, card = (w - gap) / 2;
        stat(ctx, "VIDAS", lives + " / " + maxLives, x, y, card, ExtremoTheme.RED);
        stat(ctx, "CORAZONES EXTRA", String.valueOf(hearts), x + card + gap, y, w - card - gap, ExtremoTheme.VIOLET);
        y += 55;
        title(ctx, "AMENAZA DEL MUNDO", x, y, w);
        y = wrapped(ctx, threat + "/100 · " + threatTier, x, y + 18, w, ExtremoTheme.TEXT);
        ExtremoTheme.progress(ctx, x, y + 4, w, threat / 100f, threat >= 60 ? ExtremoTheme.RED : ExtremoTheme.VIOLET);
        y += 28;
        title(ctx, "DIRECTOR DE EVENTOS", x, y, w);
        return wrapped(ctx, eventStatus, x, y + 20, w, ExtremoTheme.MUTED) + 12;
    }

    private int missions(DrawContext ctx, int x, int y, int w) {
        title(ctx, "MISIONES DIARIAS", x, y, w);
        y += 22;
        if (missions.isEmpty()) y = wrapped(ctx, "No hay misiones disponibles en este momento.", x, y, w, ExtremoTheme.MUTED) + 12;
        for (MissionLine mission : missions) y = mission(ctx, mission, x, y, w);
        if (weekly != null) {
            title(ctx, "CONTRATO SEMANAL", x, y + 4, w);
            y = mission(ctx, weekly, x, y + 26, w);
        }
        return y;
    }

    private int mission(DrawContext ctx, MissionLine mission, int x, int y, int w) {
        int color = mission.complete ? ExtremoTheme.GREEN : ExtremoTheme.CYAN;
        var lines = textRenderer.wrapLines(Text.literal(mission.description), Math.max(1, w - 20));
        int h = lines.size() * 12 + 32;
        ctx.fill(x, y, x + w, y + h, ExtremoTheme.SURFACE);
        ctx.fill(x, y, x + 2, y + h, color);
        int row = y + 7;
        for (var line : lines) {
            ctx.drawText(textRenderer, line, x + 8, row, ExtremoTheme.TEXT, false);
            row += 12;
        }
        ExtremoTheme.text(ctx, textRenderer, mission.complete ? "COMPLETADA" : Math.max(0, Math.min(mission.progress, mission.objective)) + " / " + mission.objective,
            x + 8, row + 2, w - 16, color);
        ExtremoTheme.progress(ctx, x + 8, row + 16, w - 16, mission.progress / (float) Math.max(1, mission.objective), color);
        return y + h + 8;
    }

    private int progression(DrawContext ctx, int x, int y, int w) {
        stat(ctx, "PUNTOS DISPONIBLES", String.valueOf(skillPoints), x, y, w, ExtremoTheme.GOLD);
        y += 57;
        title(ctx, "ESPECIALIZACION", x, y, w);
        y = wrapped(ctx, spentPoints + " puntos invertidos", x, y + 20, w, ExtremoTheme.TEXT);
        y = wrapped(ctx, "Activa equipada: " + activeSkill.replaceAll("§.", ""), x, y + 8, w, ExtremoTheme.CYAN);
        title(ctx, "PROXIMOS OBJETIVOS", x, y + 18, w);
        return wrapped(ctx, "Completa hordas, Trials, eventos y contratos semanales para obtener puntos. Abre el arbol de habilidades desde su tecla configurada para elegir tu especializacion.", x, y + 40, w, ExtremoTheme.MUTED) + 12;
    }

    private void stat(DrawContext ctx, String label, String value, int x, int y, int w, int color) {
        ctx.fill(x, y, x + w, y + 46, ExtremoTheme.SURFACE);
        ctx.fill(x, y, x + 2, y + 46, color);
        ExtremoTheme.text(ctx, textRenderer, label, x + 8, y + 7, w - 16, ExtremoTheme.MUTED);
        ExtremoTheme.text(ctx, textRenderer, value, x + 8, y + 25, w - 16, color);
    }

    private void title(DrawContext ctx, String title, int x, int y, int w) {
        ExtremoTheme.text(ctx, textRenderer, title, x, y, w, ExtremoTheme.VIOLET);
        ctx.fill(x, y + 13, x + w, y + 14, ExtremoTheme.BORDER);
    }

    private int wrapped(DrawContext ctx, String text, int x, int y, int w, int color) {
        for (var line : textRenderer.wrapLines(Text.literal(text), Math.max(1, w))) {
            ctx.drawText(textRenderer, line, x, y, color, false);
            y += 12;
        }
        return y;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseX >= left && mouseX < left + panelWidth && mouseY >= top + 72 && mouseY < top + panelHeight - 24) {
            scroll = MathHelper.clamp(scroll - vertical * 24, 0, Math.max(0, contentHeight - Math.max(1, panelHeight - 106)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private enum Tab {
        SUMMARY("Resumen"), MISSIONS("Misiones"), PROGRESSION("Progresion");
        final String label;
        Tab(String label) { this.label = label; }
    }
}
