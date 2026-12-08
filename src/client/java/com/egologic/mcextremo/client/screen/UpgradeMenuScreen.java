package com.egologic.mcextremo.client.screen;

import com.egologic.mcextremo.client.ui.ExtremoTheme;
import com.egologic.mcextremo.client.ui.ExtremoButton;
import com.egologic.mcextremo.network.UpgradeMenuNetworking;
import com.egologic.mcextremo.network.UpgradeMenuNetworking.Equipment;
import com.egologic.mcextremo.network.UpgradeMenuNetworking.Option;
import com.egologic.mcextremo.network.UpgradeMenuNetworking.View;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public final class UpgradeMenuScreen extends Screen {
    private View view;
    private int selectedSlot = -1;
    private int page;
    private boolean waiting;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int rows;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(UpgradeMenuNetworking.MENU, (client, handler, buf, sender) -> {
            View view = View.read(buf);
            client.execute(() -> {
                if (view.open()) client.setScreen(new UpgradeMenuScreen(view));
                else if (client.currentScreen instanceof UpgradeMenuScreen menu) menu.update(view);
            });
        });
    }

    private UpgradeMenuScreen(View view) {
        super(Text.literal("Mejoras de equipo"));
        this.view = view;
    }

    private void update(View replacement) {
        view = replacement;
        waiting = false;
        rebuild();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(510, width - 12);
        panelHeight = Math.min(210, height - 12);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        rows = Math.max(1, (panelHeight - 79) / 22);
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        int listWidth = listWidth();
        int maxPage = Math.max(0, (view.items().size() - 1) / rows);
        page = Math.min(maxPage, page);
        if (selected() == null && !view.items().isEmpty()) selectedSlot = view.items().get(0).slot();
        for (int row = 0; row < rows; row++) {
            int index = page * rows + row;
            if (index >= view.items().size()) break;
            Equipment item = view.items().get(index);
            String label = item.stack().getName().getString();
            var choice = button(label, left + 24, top + 38 + row * 22, listWidth - 22, 20, button -> {
                selectedSlot = item.slot();
                rebuild();
            });
            choice.setSelected(item.slot() == selectedSlot);
            choice.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.literal(slotName(item.slot()))));
        }
        int footer = top + panelHeight - 25;
        var previous = button("<", left + 8, footer, 20, 18, button -> { page--; rebuild(); });
        previous.active = page > 0;
        var next = button(">", left + listWidth - 18, footer, 20, 18, button -> { page++; rebuild(); });
        next.active = page < maxPage;
        button("×", left + panelWidth - 25, top + 7, 18, 18, button -> close());

        var selected = selected();
        if (selected == null) return;
        int right = left + panelWidth - 10;
        int buttonWidth = panelWidth < 400 ? 56 : 74;
        for (int i = 0; i < selected.options().size(); i++) {
            Option option = selected.options().get(i);
            boolean unlocked = !option.needsTrial() && view.day() >= option.day();
            var confirm = button(unlocked ? "Mejorar" : "Bloqueada", right - buttonWidth,
                top + 48 + i * 37, buttonWidth, 17, button -> confirm(selected, option));
            String preview = option.outcomes().stream().map(Text::getString).collect(java.util.stream.Collectors.joining(", "));
            confirm.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.literal(preview + requirements(option))));
            confirm.active = unlocked && !waiting && view.balance() >= option.cost();
        }
    }

    private ExtremoButton button(String label, int x, int y, int width, int height, ButtonWidget.PressAction action) {
        return addDrawableChild(new ExtremoButton(x, y, width, height, Text.literal(label), action));
    }

    private int listWidth() { return Math.min(175, panelWidth / 3); }

    private Equipment selected() {
        return view.items().stream().filter(item -> item.slot() == selectedSlot).findFirst().orElse(null);
    }

    private void confirm(Equipment equipment, Option option) {
        if (waiting || !ClientPlayNetworking.canSend(UpgradeMenuNetworking.CONFIRM)) return;
        var packet = PacketByteBufs.create();
        packet.writeUuid(view.token());
        packet.writeVarInt(equipment.slot());
        packet.writeEnumConstant(option.tier());
        waiting = true;
        ClientPlayNetworking.send(UpgradeMenuNetworking.CONFIRM, packet);
        rebuild();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // The shared theme draws its own background in render.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ExtremoTheme.prepare();
        ExtremoTheme.backdrop(context, width, height);
        ExtremoTheme.panel(context, left, top, panelWidth, panelHeight, ExtremoTheme.VIOLET);
        int detail = left + listWidth() + 17;
        context.fill(left + listWidth() + 8, top + 34, left + listWidth() + 9, top + panelHeight - 9, ExtremoTheme.BORDER);
        int detailWidth = left + panelWidth - detail - 10;
        ExtremoTheme.text(context, textRenderer, title.getString(), left + 9, top + 12, listWidth() + 8, ExtremoTheme.TEXT);
        ExtremoTheme.text(context, textRenderer, view.balance() + " fragmentos · día " + view.day(),
            detail, top + 12, detailWidth - 16, ExtremoTheme.GOLD);
        var selected = selected();
        if (selected == null) {
            ExtremoTheme.text(context, textRenderer, "No hay equipo compatible.", detail, top + 37, detailWidth, ExtremoTheme.MUTED);
        } else {
            ExtremoTheme.text(context, textRenderer, selected.stack().getName().getString() + " · " + slotName(selected.slot()),
                detail, top + 29, detailWidth, ExtremoTheme.TEXT);
            if (selected.options().isEmpty()) {
                ExtremoTheme.text(context, textRenderer, "No hay mejoras compatibles.", detail, top + 51, detailWidth, ExtremoTheme.MUTED);
            }
            for (int i = 0; i < selected.options().size(); i++) {
                Option option = selected.options().get(i);
                int y = top + 47 + i * 37;
                context.fill(detail - 3, y - 3, detail + detailWidth + 3, y + 32, ExtremoTheme.SURFACE);
                String name = switch (option.tier()) {
                    case BASIC -> "Básica";
                    case ADVANCED -> "Avanzada";
                    case MAXIMUM -> "Máxima";
                };
                String requirements = view.day() >= option.day() ? "" : " · Día " + option.day();
                if (option.needsTrial()) requirements += " · Ganar un Trial";
                ExtremoTheme.text(context, textRenderer, name + " · " + option.cost() + requirements,
                    detail, y + 4, detailWidth - (panelWidth < 400 ? 59 : 77), ExtremoTheme.GOLD);
                String chance = String.format(Locale.ROOT, "%.1f%%", 100.0 / option.outcomes().size()).replace(".0%", "%");
                String outcomes = String.join(" · ", option.outcomes().stream().map(Text::getString).toList());
                String summary = chance + (option.outcomes().size() > 1 ? " c/u" : "") + " · " + outcomes;
                ExtremoTheme.text(context, textRenderer, summary, detail, y + 22, detailWidth, ExtremoTheme.TEXT);
                if (mouseX >= detail && mouseX < detail + detailWidth && mouseY >= y + 17 && mouseY < y + 34) {
                    context.drawTooltip(textRenderer, option.outcomes().stream().map(outcome -> Text.literal(chance + " · ")
                        .append(outcome).append(requirements(option))).map(t -> (Text) t).toList(), mouseX, mouseY);
                }
            }
        }
        String status = waiting ? "Aplicando mejora…" : view.message().getString();
        ExtremoTheme.text(context, textRenderer, status, detail, top + panelHeight - 20, detailWidth, ExtremoTheme.CYAN);
        super.render(context, mouseX, mouseY, delta);
        for (int row = 0; row < rows; row++) {
            int index = page * rows + row;
            if (index >= view.items().size()) break;
            context.drawItem(view.items().get(index).stack(), left + 6, top + 40 + row * 22);
        }
    }

    private String requirements(Option option) {
        String required = option.needsTrial() ? " · Requiere ganar un Trial" : "";
        return view.day() < option.day() ? required + " · Requiere día " + option.day() : required;
    }

    private static String slotName(int slot) {
        return switch (slot) {
            case 36 -> "Botas";
            case 37 -> "Pantalones";
            case 38 -> "Peto";
            case 39 -> "Casco";
            case 40 -> "Mano secundaria";
            default -> slot < 9 ? "Barra " + (slot + 1) : "Inventario " + (slot - 8);
        };
    }

    @Override
    public boolean shouldPause() { return false; }
}
