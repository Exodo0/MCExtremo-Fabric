package com.egologic.mcextremo.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class SurvivalJournalScreen extends Screen {
    private static final int BACKDROP = 0x88080D12;
    private static final int PANEL_OUTER = 0xFF10171C;
    private static final int PANEL_BORDER = 0xFFD39A45;
    private static final int PANEL_INNER = 0xFF29353D;
    private static final int ROW = 0xFF253038;
    private static final int ROW_ALTERNATE = 0xFF222B32;
    private static final int TEXT_PRIMARY = 0xFFF4F1E8;
    private static final int TEXT_SECONDARY = 0xFFC7D0D5;
    private static final int GOLD = 0xFFFFD88A;
    private static final int RED = 0xFFFF7777;
    private static final int MAGENTA = 0xFFFF8EE8;
    private static final int PURPLE = 0xFFD9A0FF;
    private static final int YELLOW = 0xFFFFD36A;
    private static final int GREEN = 0xFF82E798;
    private static final int CYAN = 0xFF7DDAF2;

    private final int schema;
    private final int day;
    private final int lives;
    private final int maxLives;
    private final int hearts;
    private final int threat;
    private final String threatTier;
    private final String eventStatus;
    private final int skillPoints;
    private final int spentPoints;
    private final String activeSkill;
    private final List<MissionLine> missions;
    private final MissionLine weekly;
    private Tab tab = Tab.SUMMARY;

    public record MissionLine(String description, int progress, int objective, boolean complete) {
    }

    public SurvivalJournalScreen(int schema, int day, int lives, int maxLives, int hearts, int threat,
                                 String threatTier, String eventStatus, int skillPoints, int spentPoints,
                                 String activeSkill, List<MissionLine> missions, MissionLine weekly) {
        super(Text.literal("Diario de Supervivencia"));
        this.schema = schema;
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
        this.missions = missions;
        this.weekly = weekly;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        prepareRenderState();
        context.fill(0, 0, width, height, BACKDROP);
        int panelWidth = Math.min(680, Math.max(300, width - 32));
        int panelHeight = Math.min(410, Math.max(220, height - 28));
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        frame(context, left, top, left + panelWidth, top + panelHeight);
        context.drawText(textRenderer, Text.literal("DIARIO DE SUPERVIVENCIA").formatted(Formatting.BOLD), left + 18, top + 15, GOLD, false);
        context.drawText(textRenderer, Text.literal("Registro " + schema + "  |  Dia " + day), left + 18, top + 29, TEXT_SECONDARY, false);
        drawTabs(context, left + 14, top + 48, panelWidth - 28, mouseX, mouseY);
        int contentTop = top + 78;
        switch (tab) {
            case SUMMARY -> renderSummary(context, left + 20, contentTop, panelWidth - 40);
            case MISSIONS -> renderMissions(context, left + 20, contentTop, panelWidth - 40);
            case PROGRESSION -> renderProgression(context, left + 20, contentTop, panelWidth - 40);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelWidth = Math.min(680, Math.max(300, width - 32));
        int panelHeight = Math.min(410, Math.max(220, height - 28));
        int left = (width - panelWidth) / 2 + 14;
        int top = (height - panelHeight) / 2 + 48;
        int tabWidth = Math.max(70, (panelWidth - 28) / 3);
        if (mouseY >= top && mouseY < top + 22) {
            int index = (int) ((mouseX - left) / tabWidth);
            if (index >= 0 && index < Tab.values().length) {
                tab = Tab.values()[index];
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void renderSummary(DrawContext context, int x, int y, int width) {
        section(context, "Estado", x, y, width);
        line(context, "Vidas", lives + "/" + maxLives, x, y + 24, width, RED, false);
        line(context, "Corazones permanentes", String.valueOf(hearts), x, y + 42, width, MAGENTA, true);
        line(context, "Amenaza", threat + "/100 - " + threatTier, x, y + 60, width, PURPLE, false);
        progress(context, x, y + 80, width, threat / 100.0f, threat >= 60 ? 0xFFC34646 : 0xFFB07ACF);
        section(context, "Director de Eventos", x, y + 112, width);
        context.fill(x, y + 132, x + width, y + 158, ROW);
        wrap(context, eventStatus, x + 6, y + 140, width - 12, TEXT_PRIMARY);
    }

    private void renderMissions(DrawContext context, int x, int y, int width) {
        section(context, "Misiones diarias", x, y, width);
        int row = y + 24;
        int index = 0;
        for (MissionLine mission : missions) {
            int color = mission.complete ? GREEN : YELLOW;
            context.fill(x, row - 4, x + width, row + 22, index++ % 2 == 0 ? ROW : ROW_ALTERNATE);
            context.drawText(textRenderer, Text.literal((mission.complete ? "\u2713 " : "\u25C6 ") + mission.description), x + 6, row, color, false);
            String missionProgress = Math.min(mission.progress, mission.objective) + "/" + mission.objective;
            context.drawText(textRenderer, Text.literal(missionProgress),
                x + width - textRenderer.getWidth(missionProgress) - 6, row, TEXT_PRIMARY, false);
            progress(context, x + 4, row + 11, width - 8, mission.progress / (float) Math.max(1, mission.objective), color);
            row += 26;
        }
        if (weekly != null) {
            section(context, "Contrato semanal", x, row + 2, width);
            context.fill(x, row + 16, x + width, row + 44, ROW);
            int weeklyColor = weekly.complete ? GREEN : MAGENTA;
            context.drawText(textRenderer, Text.literal((weekly.complete ? "\u2713 " : "\u2605 ") + weekly.description), x + 6, row + 20, weeklyColor, false);
            progress(context, x + 4, row + 32, width - 8, weekly.progress / (float) Math.max(1, weekly.objective), 0xFFD77DFF);
        }
    }

    private void renderProgression(DrawContext context, int x, int y, int width) {
        section(context, "Especializacion", x, y, width);
        line(context, "Puntos disponibles", String.valueOf(skillPoints), x, y + 26, width, YELLOW, false);
        line(context, "Puntos invertidos", spentPoints + "/28", x, y + 46, width, GREEN, true);
        line(context, "Habilidad activa", activeSkill, x, y + 66, width, CYAN, false);
        progress(context, x, y + 88, width, spentPoints / 28.0f, 0xFF5FD39A);
        section(context, "Proximos objetivos", x, y + 120, width);
        context.fill(x, y + 140, x + width, y + 176, ROW);
        wrap(context, "Los hitos de hordas, Trials, eventos, supervivencia y contratos semanales otorgan puntos de habilidad.",
            x + 6, y + 147, width - 12, TEXT_PRIMARY);
    }

    private void drawTabs(DrawContext context, int x, int y, int width, int mouseX, int mouseY) {
        String[] labels = {"RESUMEN", "MISIONES", "PROGRESION"};
        int tabWidth = Math.max(70, width / 3);
        for (int i = 0; i < labels.length; i++) {
            int left = x + i * tabWidth;
            boolean selected = tab.ordinal() == i;
            boolean hovered = mouseX >= left && mouseX < left + tabWidth && mouseY >= y && mouseY < y + 22;
            context.fill(left, y, left + tabWidth - 2, y + 22, selected ? 0xFF755126 : hovered ? 0xFF46545C : 0xFF303A41);
            int textX = left + (tabWidth - textRenderer.getWidth(labels[i])) / 2;
            Text label = selected ? Text.literal(labels[i]).formatted(Formatting.BOLD) : Text.literal(labels[i]);
            context.drawText(textRenderer, label, textX, y + 7, selected ? GOLD : TEXT_SECONDARY, false);
        }
    }

    private void frame(DrawContext context, int left, int top, int right, int bottom) {
        context.fill(left, top, right, bottom, PANEL_OUTER);
        context.fill(left + 2, top + 2, right - 2, bottom - 2, PANEL_BORDER);
        context.fill(left + 4, top + 4, right - 4, bottom - 4, PANEL_INNER);
    }

    private void section(DrawContext context, String title, int x, int y, int width) {
        context.drawText(textRenderer, Text.literal(title).formatted(Formatting.BOLD), x, y, GOLD, false);
        context.fill(x, y + 13, x + width, y + 15, 0xFF9B7139);
    }

    private void line(DrawContext context, String label, String value, int x, int y, int width, int labelColor, boolean alternate) {
        context.fill(x, y - 4, x + width, y + 13, alternate ? ROW_ALTERNATE : ROW);
        context.drawText(textRenderer, Text.literal(label), x + 6, y, labelColor, false);
        context.drawText(textRenderer, Text.literal(value), x + width - textRenderer.getWidth(value) - 6, y, TEXT_PRIMARY, false);
    }

    private void progress(DrawContext context, int x, int y, int width, float value, int color) {
        float bounded = Math.max(0.0f, Math.min(1.0f, value));
        context.fill(x, y, x + width, y + 6, 0xFF11191E);
        context.fill(x, y, x + width, y + 1, 0xFF56636B);
        context.fill(x + 1, y + 1, x + 1 + (int) ((width - 2) * bounded), y + 5, color);
    }

    private void wrap(DrawContext context, String value, int x, int y, int width, int color) {
        for (var line : textRenderer.wrapLines(Text.literal(value), width)) {
            context.drawText(textRenderer, line, x, y, color, false);
            y += 12;
        }
    }

    private void prepareRenderState() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private enum Tab {
        SUMMARY,
        MISSIONS,
        PROGRESSION
    }
}
