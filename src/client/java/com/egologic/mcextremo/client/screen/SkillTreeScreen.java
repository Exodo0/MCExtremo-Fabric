package com.egologic.mcextremo.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.egologic.mcextremo.network.SkillTreeNetworking;
import com.egologic.mcextremo.skilltree.Skill;
import com.egologic.mcextremo.skilltree.SkillBranch;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SkillTreeScreen extends Screen {
    private static final int NODE_SIZE = 28;
    private static final int TREE_TOP_PADDING = 50;
    private static final int TREE_BOTTOM_PADDING = 42;
    private static double savedPanX = 0.0;
    private static double savedPanY = -12.0;
    private static double savedZoom = 1.0;
    private static String savedFocusedSkillId;

    private final int schemaVersion;
    private final int unspentPoints;
    private final int maxPoints;
    private final int spentPoints;
    private final String equippedActive;
    private final boolean freeRespec;
    private final Map<String, SkillState> states;
    private double panX = savedPanX;
    private double panY = savedPanY;
    private double zoom = savedZoom;
    private Skill focusedSkill;
    private boolean dragging;

    public record SkillState(boolean unlocked, boolean canUnlock, int cost) {
    }

    public SkillTreeScreen(int schemaVersion, int unspentPoints, int maxPoints, int spentPoints,
                           String equippedActive, boolean freeRespec, Map<String, SkillState> states) {
        super(Text.literal("Arbol de Habilidades"));
        this.schemaVersion = schemaVersion;
        this.unspentPoints = unspentPoints;
        this.maxPoints = maxPoints;
        this.spentPoints = spentPoints;
        this.equippedActive = equippedActive;
        this.freeRespec = freeRespec;
        this.states = states;
        this.focusedSkill = Skill.fromId(savedFocusedSkillId);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        prepareRenderState();
        renderBackground(context);
        renderTreeFrame(context);
        renderTreeCanvas(context, mouseX, mouseY);
        renderHeader(context);
        renderSidePanels(context, mouseX, mouseY);
        if (!hasSidePanels()) {
            renderHoveredTooltip(context, mouseX, mouseY);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isInsideTree((int) mouseX, (int) mouseY)) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (button == 0) {
            Skill hovered = getHoveredSkill((int) mouseX, (int) mouseY);
            if (hovered != null) {
                focusedSkill = hovered;
                savedFocusedSkillId = hovered.getId();
                saveViewport();
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeString(hovered.getId());
                SkillState state = states.get(hovered.getId());
                if (hovered.isActive() && state != null && state.unlocked()) {
                    ClientPlayNetworking.send(SkillTreeNetworking.EQUIP_ACTIVE, buf);
                } else if (!hovered.isRoot() && state != null && !state.unlocked()) {
                    ClientPlayNetworking.send(SkillTreeNetworking.UNLOCK_SKILL, buf);
                }
                return true;
            }
        }

        if (button == 0 || button == 1 || button == 2) {
            dragging = true;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!dragging) return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        panX += deltaX / zoom;
        panY += deltaY / zoom;
        clampPan();
        saveViewport();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!isInsideTree((int) mouseX, (int) mouseY)) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        double beforeX = screenToCanvasX(mouseX);
        double beforeY = screenToCanvasY(mouseY);
        zoom = clamp(zoom + verticalAmount * 0.1, 0.65, 1.75);
        panX = ((mouseX - getTreeCenterX()) / zoom) - beforeX;
        panY = ((mouseY - getTreeCenterY()) / zoom) - beforeY;
        clampPan();
        saveViewport();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_R) {
            panX = 0.0;
            panY = -12.0;
            zoom = 1.0;
            saveViewport();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_X) {
            ClientPlayNetworking.send(SkillTreeNetworking.RESPEC, PacketByteBufs.empty());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void renderBackground(DrawContext context) {
        context.fill(0, 0, width, height, 0xCC10151A);
    }

    private void prepareRenderState() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private void renderTreeFrame(DrawContext context) {
        drawFrame(context, getTreeLeft(), getTreeTop(), getTreeRight(), getTreeBottom(),
            0xFF2A2117, 0xFFE2A94E, 0xFF34414A);
        context.fill(getTreeLeft() + 8, getTreeTop() + TREE_TOP_PADDING,
            getTreeRight() - 8, getTreeBottom() - TREE_BOTTOM_PADDING, 0xFF202A32);
    }

    private void renderTreeCanvas(DrawContext context, int mouseX, int mouseY) {
        int left = getTreeLeft() + 8;
        int top = getTreeTop() + TREE_TOP_PADDING;
        int right = getTreeRight() - 8;
        int bottom = getTreeBottom() - TREE_BOTTOM_PADDING;

        context.enableScissor(left, top, right, bottom);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(getTreeCenterX(), getTreeCenterY(), 0);
        matrices.scale((float) zoom, (float) zoom, 1.0f);
        matrices.translate(panX, panY, 0);

        renderGrid(context);
        renderBranchLabels(context);
        renderConnectors(context);
        renderNodes(context, mouseX, mouseY);

        matrices.pop();
        context.disableScissor();
    }

    private void renderGrid(DrawContext context) {
        for (int x = -520; x <= 520; x += 40) {
            context.fill(x, -390, x + 1, 350, 0x344F5C66);
        }
        for (int y = -390; y <= 350; y += 40) {
            context.fill(-520, y, 520, y + 1, 0x344F5C66);
        }
    }

    private void renderHeader(DrawContext context) {
        int left = getTreeLeft();
        int top = getTreeTop();
        int unlocked = getUnlockedCount();

        context.drawText(textRenderer, Text.literal("\u00A76\u00A7lArbol de Habilidades"), left + 16, top + 12, 0xFFFFE0A3, false);
        context.drawText(textRenderer, Text.literal("\u00A77Puntos: \u00A7e" + unspentPoints + " \u00A78| \u00A77Invertidos: \u00A7a" + spentPoints
                + "/" + maxPoints + " \u00A78| \u00A77Nodos: \u00A7f" + unlocked + "/" + Skill.values().length),
            left + 16, top + 25, 0xFFFFFFFF, false);

        int barLeft = left + 16;
        int barTop = top + 38;
        int barRight = getTreeRight() - 16;
        if (barRight - barLeft > 40) {
            int innerWidth = barRight - barLeft - 2;
            int progress = Math.max(0, Math.min(innerWidth, (int) (innerWidth * (spentPoints / (float) Math.max(1, maxPoints)))));
            context.fill(barLeft, barTop, barRight, barTop + 9, 0xFF171D23);
            if (progress > 0) {
                context.fill(barLeft + 1, barTop + 1, barLeft + 1 + progress, barTop + 8, 0xFF65D472);
            }
            context.fill(barLeft, barTop, barRight, barTop + 1, 0xFFD69A3E);
            context.fill(barLeft, barTop + 8, barRight, barTop + 9, 0xFFD69A3E);
        }

        String controls = "Arrastra: mover  |  Rueda: zoom  |  R: centrar  |  X: reconfigurar";
        context.drawText(textRenderer, Text.literal("\u00A7f" + controls), left + 16, getTreeBottom() - 26, 0xFFECECEC, false);
        context.drawText(textRenderer, Text.literal("\u00A77Zoom: \u00A7e" + (int) Math.round(zoom * 100) + "%"), getTreeRight() - 78, getTreeBottom() - 26, 0xFFECECEC, false);
    }

    private void renderBranchLabels(DrawContext context) {
        drawCenteredText(context, "\u00A7bVanguardia", -300, -324, 0xFF68D9E8);
        drawCenteredText(context, "\u00A7cFuria", -180, -324, 0xFFFF6868);
        drawCenteredText(context, "\u00A7aCazador", -60, -324, 0xFF75E58A);
        drawCenteredText(context, "\u00A7eExplorador", 60, -324, 0xFFFFD45E);
        drawCenteredText(context, "\u00A7dArtifice", 180, -324, 0xFFE68CFF);
        drawCenteredText(context, "\u00A79Guardian", 300, -324, 0xFF78A8FF);
    }

    private void renderConnectors(DrawContext context) {
        for (Skill skill : Skill.values()) {
            Skill prereq = skill.getPrerequisite();
            if (prereq == null) continue;
            SkillState state = states.get(skill.getId());
            int color = state != null && state.unlocked() ? 0xFF65D472 : state != null && state.canUnlock() ? 0xFFFFCE54 : 0xFF87909A;
            drawConnector(context, getNode(prereq), getNode(skill), color);
            if (skill.getAlternatePrerequisite() != null) {
                drawConnector(context, getNode(skill.getAlternatePrerequisite()), getNode(skill), color);
            }
        }
    }

    private void drawConnector(DrawContext context, Node from, Node to, int color) {
            int x1 = from.x() + NODE_SIZE / 2;
            int y1 = from.y() + NODE_SIZE / 2;
            int x2 = to.x() + NODE_SIZE / 2;
            int y2 = to.y() + NODE_SIZE / 2;
            int midY = (y1 + y2) / 2;
            context.fill(x1 - 1, Math.min(y1, midY), x1 + 2, Math.max(y1, midY), color);
            context.fill(Math.min(x1, x2), midY - 1, Math.max(x1, x2), midY + 2, color);
            context.fill(x2 - 1, Math.min(midY, y2), x2 + 2, Math.max(midY, y2), color);
    }

    private void renderNodes(DrawContext context, int mouseX, int mouseY) {
        Skill hoveredSkill = getHoveredSkill(mouseX, mouseY);
        if (hoveredSkill != null) {
            focusedSkill = hoveredSkill;
            savedFocusedSkillId = hoveredSkill.getId();
        }
        for (Skill skill : Skill.values()) {
            Node node = getNode(skill);
            SkillState state = states.get(skill.getId());
            boolean unlocked = state != null && state.unlocked();
            boolean canUnlock = state != null && state.canUnlock();
            boolean canAfford = state != null && unspentPoints >= state.cost();
            boolean hovered = skill == hoveredSkill;
            boolean focused = skill == focusedSkill;

            int border = unlocked ? 0xFF65D472 : canUnlock && canAfford ? 0xFFFFCE54 : canUnlock ? 0xFFFF7070 : 0xFF9BA6AF;
            int fill = hovered || focused ? 0xFF765A2D : unlocked ? 0xFF255F3D : 0xFF3E4B55;
            context.fill(node.x() - 3, node.y() - 3, node.x() + NODE_SIZE + 3, node.y() + NODE_SIZE + 3, 0xFF15191E);
            if (focused) {
                context.fill(node.x() - 5, node.y() - 5, node.x() + NODE_SIZE + 5, node.y() - 3, 0xFFFFE0A3);
                context.fill(node.x() - 5, node.y() + NODE_SIZE + 3, node.x() + NODE_SIZE + 5, node.y() + NODE_SIZE + 5, 0xFFFFE0A3);
                context.fill(node.x() - 5, node.y() - 5, node.x() - 3, node.y() + NODE_SIZE + 5, 0xFFFFE0A3);
                context.fill(node.x() + NODE_SIZE + 3, node.y() - 5, node.x() + NODE_SIZE + 5, node.y() + NODE_SIZE + 5, 0xFFFFE0A3);
            }
            context.fill(node.x() - 2, node.y() - 2, node.x() + NODE_SIZE + 2, node.y() + NODE_SIZE + 2, border);
            context.fill(node.x(), node.y(), node.x() + NODE_SIZE, node.y() + NODE_SIZE, fill);
            context.drawItem(new ItemStack(skill.getIcon()), node.x() + 6, node.y() + 6);
            if (unlocked) {
                context.drawText(textRenderer, Text.literal("\u00A7a\u2713"), node.x() + 19, node.y() + 19, 0xFFFFFFFF, false);
            } else if (canUnlock && !canAfford) {
                context.drawText(textRenderer, Text.literal("\u00A7c!"), node.x() + 21, node.y() + 19, 0xFFFFFFFF, false);
            }
            if (skill.isActive() && skill.getId().equals(equippedActive)) {
                context.drawText(textRenderer, Text.literal("\u00A7eV"), node.x() + 1, node.y() + 1, 0xFFFFFFFF, false);
            }
        }
    }

    private void renderSidePanels(DrawContext context, int mouseX, int mouseY) {
        if (!hasSidePanels()) {
            renderCompactGuide(context);
            return;
        }

        int sideWidth = getSideWidth();
        int left = getTreeLeft() - sideWidth - 8;
        int right = left + sideWidth;
        int top = getTreeTop();
        int bottom = Math.min(getTreeBottom(), top + 174);
        drawFrame(context, left, top, right, bottom, 0xFF172027, 0xFF79A7B5, 0xFF26323A);
        drawSmallTitle(context, "Guia rapida", left + 10, top + 10);
        drawWrapped(context, "Elige una especializacion y combina sus rutas exclusivas.", left + 10, top + 30, sideWidth - 18, 0xFFFFFFFF);
        drawWrapped(context, "Click: desbloquear. Click en activa desbloqueada: equipar.", left + 10, top + 67, sideWidth - 18, 0xFFFFFFFF);
        drawWrapped(context, "K abre el arbol. V usa la activa equipada.", left + 10, top + 111, sideWidth - 18, 0xFFFFFFFF);
        drawWrapped(context, freeRespec ? "X: reconfiguracion gratuita disponible." : "X: reconfigurar usando niveles.", left + 10, top + 142, sideWidth - 18, freeRespec ? 0xFF9DFF9D : 0xFFFFCE54);

        int detailLeft = getTreeRight() + 8;
        int detailRight = detailLeft + sideWidth;
        drawFrame(context, detailLeft, top, detailRight, bottom, 0xFF201B15, 0xFFD69A3E, 0xFF2D2B24);
        Skill detail = getHoveredSkill(mouseX, mouseY);
        if (detail == null) detail = focusedSkill;
        if (detail == null) {
            drawSmallTitle(context, "Detalle", detailLeft + 10, top + 10);
            drawWrapped(context, "Pasa el mouse por una habilidad para ver requisito, costo y efecto.", detailLeft + 10, top + 32, sideWidth - 18, 0xFFFFFFFF);
            renderLegend(context, detailLeft + 10, top + 92);
        } else {
            renderSkillDetails(context, detail, detailLeft + 10, top + 10, sideWidth - 18);
        }
    }

    private void renderCompactGuide(DrawContext context) {
        int left = getTreeLeft() + 14;
        int bottom = getTreeBottom() - 26;
        int right = getTreeRight() - 14;
        context.fill(left - 4, bottom - 4, right + 4, bottom + 20, 0xDD28313A);
        drawWrapped(context, "Arrastra para moverte. Rueda = zoom. R = centrar.", left, bottom, right - left, 0xFFFFFFFF);
    }

    private void renderLegend(DrawContext context, int x, int y) {
        legendDot(context, x, y, 0xFF65D472, "Desbloqueada");
        legendDot(context, x, y + 14, 0xFFFFCE54, "Disponible");
        legendDot(context, x, y + 28, 0xFFFF7070, "Faltan puntos");
        legendDot(context, x, y + 42, 0xFF87909A, "Bloqueada");
    }

    private void renderSkillDetails(DrawContext context, Skill skill, int x, int y, int width) {
        SkillState state = states.get(skill.getId());
        drawSmallTitle(context, stripFormatting(skill.getDisplayName()), x, y);
        drawWrapped(context, stripFormatting(skill.getDescription()), x, y + 20, width, 0xFFFFFFFF);
        int lineY = y + 56;
        if (skill.getPrerequisite() != null) {
            boolean met = state != null && state.canUnlock();
            String requirement = stripFormatting(skill.getPrerequisite().getDisplayName());
            if (skill.getAlternatePrerequisite() != null) {
                requirement += " o " + stripFormatting(skill.getAlternatePrerequisite().getDisplayName());
            }
            drawWrapped(context, "Requisito: " + requirement, x, lineY, width, met ? 0xFF9DFF9D : 0xFFFF9696);
            lineY += 24;
        }
        int cost = state != null ? state.cost() : skill.getCost();
        drawWrapped(context, "Costo: " + cost + " punto(s)", x, lineY, width, unspentPoints >= cost ? 0xFF9DFF9D : 0xFFFF9696);
        lineY += 18;
        if (state != null && state.unlocked()) {
            drawWrapped(context, "Estado: desbloqueada", x, lineY, width, 0xFF9DFF9D);
        } else if (state != null && state.canUnlock() && unspentPoints >= cost) {
            drawWrapped(context, "Click para desbloquear", x, lineY, width, 0xFFFFCE54);
        } else {
            drawWrapped(context, "Aun no disponible", x, lineY, width, 0xFFFF9696);
        }
    }

    private void renderHoveredTooltip(DrawContext context, int mouseX, int mouseY) {
        Skill skill = getHoveredSkill(mouseX, mouseY);
        if (skill == null) return;

        SkillState state = states.get(skill.getId());
        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal(skill.getDisplayName()));
        lines.add(Text.literal(skill.getDescription()));
        lines.add(Text.literal(""));

        if (state != null && state.unlocked()) {
            lines.add(Text.literal("\u00A7aDesbloqueada"));
        } else {
            if (skill.getPrerequisite() != null) {
                lines.add(Text.literal((state != null && state.canUnlock() ? "\u00A7a" : "\u00A7c")
                    + "Requisito: " + skill.getPrerequisite().getDisplayName()));
            }
            int cost = state != null ? state.cost() : skill.getCost();
            lines.add(Text.literal((unspentPoints >= cost ? "\u00A7a" : "\u00A7c") + "Costo: " + cost + " punto(s)"));
            lines.add(Text.literal("\u00A77Click para desbloquear"));
        }

        context.drawTooltip(textRenderer, lines, mouseX, mouseY);
    }

    private Skill getHoveredSkill(int mouseX, int mouseY) {
        if (!isInsideTree(mouseX, mouseY)) return null;
        double canvasX = screenToCanvasX(mouseX);
        double canvasY = screenToCanvasY(mouseY);
        for (Skill skill : Skill.values()) {
            Node node = getNode(skill);
            if (canvasX >= node.x() && canvasX < node.x() + NODE_SIZE
                && canvasY >= node.y() && canvasY < node.y() + NODE_SIZE) {
                return skill;
            }
        }
        return null;
    }

    private Node getNode(Skill skill) {
        if (skill == Skill.ROOT) return new Node(-NODE_SIZE / 2, 285);
        if (skill.getBranch() == SkillBranch.CORE) {
            int coreX = switch (skill) {
                case CORE_HEALTH -> -300;
                case CORE_DAMAGE -> -180;
                case CORE_ATTACK_SPEED -> -60;
                case CORE_SPEED -> 60;
                case CORE_FORTITUDE -> 180;
                case CORE_ARMOR -> 300;
                default -> 0;
            };
            return new Node(coreX - NODE_SIZE / 2, 205);
        }
        int branchX = switch (skill.getBranch()) {
            case VANGUARD -> -300;
            case FURY -> -180;
            case HUNTER -> -60;
            case EXPLORER -> 60;
            case ARTIFICER -> 180;
            case GUARDIAN -> 300;
            default -> 0;
        };
        int offset = 0;
        String id = skill.getId();
        if (skill.getTier() == 2 || skill.getTier() == 3) {
            offset = id.contains("shield") || id.contains("speed") || id.contains("ammo")
                || id.contains("dash") || id.contains("shards") || id.contains("heal") ? -25 : 25;
        }
        return new Node(branchX + offset - NODE_SIZE / 2, 205 - skill.getTier() * 88);
    }

    private Node branchNode(int branchX, int tier) {
        return new Node(branchX - NODE_SIZE / 2, 245 - tier * 88);
    }

    private double screenToCanvasX(double screenX) {
        return (screenX - getTreeCenterX()) / zoom - panX;
    }

    private double screenToCanvasY(double screenY) {
        return (screenY - getTreeCenterY()) / zoom - panY;
    }

    private boolean isInsideTree(int mouseX, int mouseY) {
        return mouseX >= getTreeLeft() + 8 && mouseX < getTreeRight() - 8
            && mouseY >= getTreeTop() + TREE_TOP_PADDING && mouseY < getTreeBottom() - TREE_BOTTOM_PADDING;
    }

    private void clampPan() {
        panX = clamp(panX, -560.0, 560.0);
        panY = clamp(panY, -320.0, 220.0);
    }

    private void saveViewport() {
        savedPanX = panX;
        savedPanY = panY;
        savedZoom = zoom;
    }

    private int getTreeLeft() {
        return width / 2 - getTreeWidth() / 2;
    }

    private int getTreeRight() {
        return width / 2 + getTreeWidth() / 2;
    }

    private int getTreeTop() {
        return height < 260 ? 6 : 12;
    }

    private int getTreeBottom() {
        return height - (height < 260 ? 6 : 12);
    }

    private int getTreeWidth() {
        if (hasSidePanels()) {
            return Math.min(600, width - getSideWidth() * 2 - 44);
        }
        return Math.max(300, width - 24);
    }

    private int getTreeCenterX() {
        return (getTreeLeft() + getTreeRight()) / 2;
    }

    private int getTreeCenterY() {
        return (getTreeTop() + TREE_TOP_PADDING + getTreeBottom() - TREE_BOTTOM_PADDING) / 2;
    }

    private boolean hasSidePanels() {
        return width >= 860 && height >= 300;
    }

    private int getSideWidth() {
        return Math.min(190, Math.max(150, (width - 620) / 2 - 14));
    }

    private int getUnlockedCount() {
        int unlocked = 0;
        for (Skill skill : Skill.values()) {
            SkillState state = states.get(skill.getId());
            if (state != null && state.unlocked()) unlocked++;
        }
        return unlocked;
    }

    private void drawFrame(DrawContext context, int left, int top, int right, int bottom, int outer, int border, int inner) {
        context.fill(left, top, right, bottom, outer);
        context.fill(left + 2, top + 2, right - 2, bottom - 2, border);
        context.fill(left + 4, top + 4, right - 4, bottom - 4, inner);
    }

    private void drawSmallTitle(DrawContext context, String title, int x, int y) {
        context.drawText(textRenderer, Text.literal("\u00A76\u00A7l" + title), x, y, 0xFFFFE0A3, false);
    }

    private void drawCenteredText(DrawContext context, String text, int centerX, int y, int color) {
        Text rendered = Text.literal(text);
        context.drawText(textRenderer, rendered, centerX - textRenderer.getWidth(rendered) / 2, y, color, false);
    }

    private void drawWrapped(DrawContext context, String text, int x, int y, int maxWidth, int color) {
        for (var line : textRenderer.wrapLines(Text.literal(text), maxWidth)) {
            context.drawText(textRenderer, line, x, y, color, false);
            y += 11;
        }
    }

    private void legendDot(DrawContext context, int x, int y, int color, String label) {
        context.fill(x, y + 2, x + 8, y + 10, color);
        context.drawText(textRenderer, Text.literal(label), x + 14, y + 2, 0xFFFFFFFF, false);
    }

    private String stripFormatting(String value) {
        return value.replaceAll("\u00A7.", "");
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Node(int x, int y) {
    }
}
