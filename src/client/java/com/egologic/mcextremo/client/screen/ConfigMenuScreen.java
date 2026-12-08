package com.egologic.mcextremo.client.screen;

import com.egologic.mcextremo.client.ui.ExtremoButton;
import com.egologic.mcextremo.client.ui.ConfigMenuLayout;
import com.egologic.mcextremo.client.ui.ConfigMenuLayout.Rect;
import com.egologic.mcextremo.client.ui.ExtremoTheme;
import com.egologic.mcextremo.network.ConfigMenuNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Operator settings browser; all edits are validated and saved by the integrated/dedicated server. */
public final class ConfigMenuScreen extends Screen {
    private static final Map<String, String> CATEGORY_NAMES = Map.ofEntries(
        Map.entry("vidas", "Vidas"), Map.entry("baneo", "Baneos"),
        Map.entry("dificultad", "Dificultad progresiva"), Map.entry("mensajes", "Mensajes"),
        Map.entry("pvpProgramado", "PvP programado"), Map.entry("hardcore", "Hardcore"),
        Map.entry("scoreboard", "HUD"), Map.entry("zombies.inteligencia", "Zombies / Inteligencia"),
        Map.entry("zombies.agresividad", "Zombies / Agresividad"), Map.entry("zombies.romperBloques", "Zombies / Romper bloques"),
        Map.entry("zombies.construirBloques", "Zombies / Construccion"), Map.entry("zombies.horda", "Zombies / Hordas"),
        Map.entry("skillTree", "Arbol de habilidades"), Map.entry("corazones", "Corazones"),
        Map.entry("mejoras", "Mejoras de equipo"), Map.entry("reviveTrial", "Trial de resurreccion"),
        Map.entry("eventTrial", "Event Trial"), Map.entry("dungeonTrial", "Fortaleza del Velo"),
        Map.entry("trialDrops", "Recompensas del Trial"),
        Map.entry("trialMutators", "Mutadores del Trial"), Map.entry("visuals", "Efectos visuales"),
        Map.entry("misionesDiarias", "Misiones diarias"), Map.entry("eventosMundo", "Eventos mundiales")
    );
    private static final Map<String, String> FIELD_NAMES = Map.ofEntries(
        Map.entry("activado", "Activado"), Map.entry("activados", "Activados"), Map.entry("defaultLives", "Vidas iniciales"),
        Map.entry("perderEnMuerteNatural", "Perder vida por muerte natural"), Map.entry("diaInicio", "Dia de inicio"),
        Map.entry("diaMinimo", "Dia minimo"), Map.entry("diaMinimoAutomatico", "Dia minimo automatico"),
        Map.entry("diasPorNivel", "Dias por nivel"), Map.entry("nivelesXpPorNivel", "Niveles XP por nivel"),
        Map.entry("aporteXpMaximo", "Aporte maximo de XP"), Map.entry("nivelMaximo", "Nivel maximo"),
        Map.entry("vidaPorNivel", "Vida por nivel"), Map.entry("danoPorNivel", "Dano por nivel"),
        Map.entry("velocidadPorNivel", "Velocidad por nivel"), Map.entry("alcancePorNivel", "Alcance por nivel"),
        Map.entry("armaduraPorNivel", "Armadura por nivel"), Map.entry("cooldownEntreEventosMinutos", "Tiempo entre eventos (min)"),
        Map.entry("checkCadaMinutos", "Revision cada (min)"), Map.entry("probabilidadEvento", "Probabilidad de evento"),
        Map.entry("terrenoTemporal", "Terreno temporal"), Map.entry("probabilidadMob", "Probabilidad de drop normal"),
        Map.entry("probabilidadElite", "Probabilidad de drop elite"), Map.entry("probabilidadJefe", "Probabilidad de drop de jefe"),
        Map.entry("fragmentosJefe", "Fragmentos por jefe"), Map.entry("hudScale", "Escala del HUD"),
        Map.entry("hudOpacity", "Opacidad del HUD"), Map.entry("difficulty", "Dificultad del mundo"),
        Map.entry("keepInventory", "Conservar inventario"), Map.entry("doDaylightCycle", "Ciclo de dia"),
        Map.entry("doWeatherCycle", "Ciclo del clima"),
        Map.entry("world", "Dimension de la mazmorra"), Map.entry("x", "Coordenada X base"),
        Map.entry("y", "Altura base del piso"), Map.entry("z", "Coordenada Z base"),
        Map.entry("distanciaEntreMazmorras", "Separacion entre instancias"),
        Map.entry("preparacionSegundos", "Preparacion antes de oleadas (s)"),
        Map.entry("enemigosSalaIniciales", "Enemigos de la primera sala"),
        Map.entry("fragmentosAlGanar", "Fragmentos por victoria"),
        Map.entry("jefeVidaExtra", "Vida adicional del Coloso"),
        Map.entry("jefeDanoExtra", "Dano adicional del Coloso"),
        Map.entry("jefeArmaduraExtra", "Armadura adicional del Coloso")
    );

    private final LinkedHashMap<String, ConfigEntry> entries = new LinkedHashMap<>();
    private final List<String> categories = new ArrayList<>();
    private final Map<String, String> drafts = new LinkedHashMap<>();
    private final List<ExtremoButton> editButtons = new ArrayList<>();
    private List<ConfigEntry> displayedEntries = List.of();
    private ConfigMenuLayout layout;
    private String selectedCategory;
    private String pendingPath;
    private String status = "Los cambios se guardan en el servidor.";
    private int statusColor = ExtremoTheme.MUTED;
    private int categoryPage, settingPage, categoryPageSize, settingPageSize;

    public record ConfigEntry(String path, String value, String type) {}

    public ConfigMenuScreen(List<ConfigEntry> configEntries) {
        super(Text.literal("Configuracion de MCExtremo"));
        for (ConfigEntry entry : configEntries) entries.put(entry.path(), entry);
        for (ConfigEntry entry : configEntries) {
            String category = categoryFor(entry.path());
            if (!categories.contains(category)) categories.add(category);
        }
        if (!categories.isEmpty()) selectedCategory = categories.get(0);
    }

    @Override
    protected void init() {
        editButtons.clear();
        if (width < 240 || height < 180) {
            layout = null;
            return;
        }
        layout = ConfigMenuLayout.calculate(width, height);
        categoryPageSize = layout.categoriesPerPage();
        settingPageSize = layout.settingsPerPage();
        categoryPage = MathHelper.clamp(categoryPage, 0, pages(categories.size(), categoryPageSize) - 1);
        if (selectedCategory == null && !categories.isEmpty()) selectedCategory = categories.get(0);
        refreshDisplayedEntries();
        button(layout.close(), "×", "Cerrar configuracion", widget -> close());
        buildCategoryButtons();
        buildSettingControls();
    }

    private void buildCategoryButtons() {
        if (categories.isEmpty()) return;
        if (layout.sidebar()) {
            int start = categoryPage * categoryPageSize;
            for (int i = start; i < Math.min(categories.size(), start + categoryPageSize); i++) {
                String key = categories.get(i);
                Rect area = layout.categories();
                ExtremoButton categoryButton = button(new Rect(area.x(), area.y() + (i - start) * ConfigMenuLayout.CATEGORY_HEIGHT,
                    area.width(), 20), categoryName(key), categoryName(key), widget -> selectCategory(key));
                categoryButton.setSelected(key.equals(selectedCategory));
            }
            Rect pager = layout.categoryPager();
            button(previousArrow(pager), "‹", "Apartados anteriores", widget -> changeCategoryPage(-1)).active = categoryPage > 0;
            button(nextArrow(pager), "›", "Mas apartados", widget -> changeCategoryPage(1)).active =
                categoryPage + 1 < pages(categories.size(), categoryPageSize);
        } else {
            int index = Math.max(0, categories.indexOf(selectedCategory));
            Rect pager = layout.categoryPager();
            button(previousArrow(pager), "‹", "Apartado anterior", widget -> selectCategory(categories.get(index - 1))).active = index > 0;
            button(nextArrow(pager), "›", "Siguiente apartado", widget -> selectCategory(categories.get(index + 1))).active = index + 1 < categories.size();
        }
    }

    private void buildSettingControls() {
        List<ConfigEntry> selected = selectedEntries();
        int pageCount = pages(selected.size(), settingPageSize);
        settingPage = MathHelper.clamp(settingPage, 0, pageCount - 1);
        int first = settingPage * settingPageSize;
        for (int i = first; i < Math.min(selected.size(), first + settingPageSize); i++) {
            ConfigEntry entry = selected.get(i);
            int row = i - first;
            if ("boolean".equals(entry.type())) {
                boolean enabled = Boolean.parseBoolean(entry.value());
                ExtremoButton toggle = button(layout.toggle(row), enabled ? "Activado" : "Desactivado", entry.path(),
                    widget -> sendValue(entry.path(), Boolean.toString(!enabled)));
                toggle.setSelected(enabled);
                editButtons.add(toggle);
            } else if (isEditableText(entry.type())) {
                Rect area = layout.editor(row);
                TextFieldWidget field = addDrawableChild(new TextFieldWidget(textRenderer, area.x(), area.y(),
                    area.width(), area.height(), Text.literal(fieldName(entry.path()))));
                field.setMaxLength("string".equals(entry.type()) ? 4096 : 2048);
                field.setText(drafts.getOrDefault(entry.path(), displayValue(entry)));
                field.setCursorToStart(false);
                field.setChangedListener(value -> drafts.put(entry.path(), value));
                field.setTooltip(Tooltip.of(Text.literal(entry.path() + ("string".equals(entry.type())
                    ? "\nUsa \\n para un salto de linea." : "\nIntroduce un numero y pulsa Guardar."))));
                editButtons.add(button(layout.save(row), "Guardar", "Guardar " + fieldName(entry.path()),
                    widget -> sendValue(entry.path(), storedValue(entry, field.getText()))));
            }
        }
        Rect pager = layout.settingPager();
        button(previousArrow(pager), "‹", "Ajustes anteriores", widget -> changeSettingPage(-1)).active = settingPage > 0;
        button(nextArrow(pager), "›", "Mas ajustes", widget -> changeSettingPage(1)).active = settingPage + 1 < pageCount;
        editButtons.forEach(button -> button.active = pendingPath == null);
    }

    private List<ConfigEntry> selectedEntries() {
        return displayedEntries;
    }

    private void refreshDisplayedEntries() {
        displayedEntries = entries.values().stream()
            .filter(entry -> categoryFor(entry.path()).equals(selectedCategory))
            .toList();
    }

    private void selectCategory(String category) {
        selectedCategory = category;
        settingPage = 0;
        int selectedIndex = categories.indexOf(category);
        categoryPage = Math.max(0, selectedIndex / Math.max(1, categoryPageSize));
        rebuildWidgets();
    }

    private void changeCategoryPage(int amount) {
        int pages = pages(categories.size(), categoryPageSize);
        categoryPage = MathHelper.clamp(categoryPage + amount, 0, pages - 1);
        rebuildWidgets();
    }

    private void changeSettingPage(int amount) {
        int pages = pages(selectedEntries().size(), settingPageSize);
        settingPage = MathHelper.clamp(settingPage + amount, 0, pages - 1);
        rebuildWidgets();
    }

    private void rebuildWidgets() {
        clearChildren();
        init();
    }

    private void sendValue(String path, String value) {
        if (pendingPath != null) return;
        if (value.length() > 2048) {
            status = "El valor supera el limite de 2048 caracteres.";
            statusColor = ExtremoTheme.RED;
            return;
        }
        if (!ClientPlayNetworking.canSend(ConfigMenuNetworking.SET_VALUE)) {
            status = "El servidor no admite cambios desde este menu.";
            statusColor = ExtremoTheme.RED;
            return;
        }
        pendingPath = path;
        status = "Guardando " + fieldName(path) + "...";
        statusColor = ExtremoTheme.GOLD;
        editButtons.forEach(button -> button.active = false);
        var buf = PacketByteBufs.create();
        buf.writeString(path);
        buf.writeString(value);
        ClientPlayNetworking.send(ConfigMenuNetworking.SET_VALUE, buf);
    }

    public void onConfigResult(boolean applied, String path, String value, String message) {
        pendingPath = null;
        ConfigEntry current = entries.get(path);
        if (current != null && value != null) {
            entries.put(path, new ConfigEntry(path, value, current.type()));
        }
        if (applied) drafts.remove(path);
        status = message;
        statusColor = applied ? ExtremoTheme.GREEN : ExtremoTheme.RED;
        rebuildWidgets();
    }

    @Override
    public boolean shouldPause() { return true; }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Draw the custom backdrop in render so vanilla's dim layer cannot cover it.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ExtremoTheme.prepare();
        ExtremoTheme.backdrop(context, width, height);
        if (layout == null) {
            ExtremoTheme.text(context, textRenderer, "Amplia la ventana para configurar el mod. Esc: cerrar.", 8, 8, width - 16, ExtremoTheme.TEXT);
            return;
        }
        Rect panel = layout.panel();
        ExtremoTheme.panel(context, panel.x(), panel.y(), panel.width(), panel.height(), ExtremoTheme.CYAN);
        ExtremoTheme.text(context, textRenderer, "MCE  /  CONFIGURACION", panel.x() + 14, panel.y() + 14, panel.width() - 52, ExtremoTheme.TEXT);
        Rect settings = layout.settings();
        String selectedName = selectedCategory == null ? "Configuracion" : categoryName(selectedCategory);
        if (layout.sidebar()) {
            Rect nav = layout.categories();
            context.fill(nav.right() + 5, panel.y() + 42, nav.right() + 6, layout.categoryPager().bottom(), ExtremoTheme.BORDER);
            ExtremoTheme.text(context, textRenderer, "Apartados", nav.x(), nav.y() - 20, nav.width(), ExtremoTheme.MUTED);
            ExtremoTheme.text(context, textRenderer, selectedName, settings.x(), settings.y() - 20, settings.width(), ExtremoTheme.VIOLET);
            pagerLabel(context, layout.categoryPager(), (categoryPage + 1) + " / " + pages(categories.size(), categoryPageSize));
        } else {
            pagerLabel(context, layout.categoryPager(), selectedName);
        }

        List<ConfigEntry> selected = selectedEntries();
        int first = settingPage * settingPageSize;
        for (int i = first; i < Math.min(selected.size(), first + settingPageSize); i++) {
            ConfigEntry entry = selected.get(i);
            int rowIndex = i - first;
            Rect row = layout.row(rowIndex);
            Rect label = layout.label(rowIndex);
            context.fill(row.x(), row.y(), row.right(), row.bottom(), ExtremoTheme.SURFACE);
            context.fill(row.x(), row.y(), row.x() + 2, row.bottom(), ExtremoTheme.BORDER);
            ExtremoTheme.text(context, textRenderer, fieldName(entry.path()), label.x(), label.y(), label.width(), ExtremoTheme.TEXT);
            if ("boolean".equals(entry.type())) {
                ExtremoTheme.text(context, textRenderer, "Estado", row.x() + 8, row.y() + 32,
                    row.width() - layout.toggle(rowIndex).width() - 28, ExtremoTheme.MUTED);
            }
            if (!"boolean".equals(entry.type()) && !isEditableText(entry.type())) {
                ExtremoTheme.text(context, textRenderer, "Solo lectura: " + entry.value(), row.x() + 8, row.y() + 32,
                    row.width() - 16, ExtremoTheme.MUTED);
            }
        }

        pagerLabel(context, layout.settingPager(), selected.isEmpty() ? "Sin opciones" :
            "Pagina " + (settingPage + 1) + " / " + pages(selected.size(), settingPageSize));
        Rect footer = layout.status();
        context.fill(footer.x(), footer.y() - 5, footer.right(), footer.y() - 4, ExtremoTheme.BORDER);
        ExtremoTheme.text(context, textRenderer, status, footer.x(), footer.y(), footer.width(), statusColor);
        super.render(context, mouseX, mouseY, delta);
        for (int i = first; i < Math.min(selected.size(), first + settingPageSize); i++) {
            if (layout.label(i - first).contains(mouseX, mouseY)) {
                ConfigEntry entry = selected.get(i);
                context.drawTooltip(textRenderer, List.of(Text.literal(fieldName(entry.path())), Text.literal(entry.path())), mouseX, mouseY);
                break;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (layout == null || verticalAmount == 0) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        if (layout.categories().contains(mouseX, mouseY)) {
            if (layout.sidebar()) changeCategoryPage(verticalAmount < 0 ? 1 : -1);
            else {
                int index = MathHelper.clamp(categories.indexOf(selectedCategory) + (verticalAmount < 0 ? 1 : -1), 0, categories.size() - 1);
                if (!categories.isEmpty()) selectCategory(categories.get(index));
            }
            return true;
        }
        if (layout.settings().contains(mouseX, mouseY)) {
            int pages = pages(selectedEntries().size(), settingPageSize);
            if (pages > 1) {
                changeSettingPage(verticalAmount < 0 ? 1 : -1);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private ExtremoButton button(Rect area, String label, String tooltip, net.minecraft.client.gui.widget.ButtonWidget.PressAction action) {
        ExtremoButton button = addDrawableChild(new ExtremoButton(area.x(), area.y(), area.width(), area.height(), Text.literal(label), action));
        button.setTooltip(Tooltip.of(Text.literal(tooltip)));
        return button;
    }

    private void pagerLabel(DrawContext context, Rect area, String label) {
        String trimmed = textRenderer.trimToWidth(label, area.width() - 64);
        context.drawText(textRenderer, trimmed, area.x() + (area.width() - textRenderer.getWidth(trimmed)) / 2,
            area.y() + 6, ExtremoTheme.MUTED, false);
    }

    private static int pages(int count, int perPage) { return Math.max(1, (count + perPage - 1) / perPage); }
    private static Rect previousArrow(Rect pager) { return new Rect(pager.x(), pager.y(), 24, 20); }
    private static Rect nextArrow(Rect pager) { return new Rect(pager.right() - 24, pager.y(), 24, 20); }

    private static String displayValue(ConfigEntry entry) {
        return "string".equals(entry.type()) ? entry.value().replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r") : entry.value();
    }

    private static String storedValue(ConfigEntry entry, String value) {
        if (!"string".equals(entry.type())) return value;
        StringBuilder decoded = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == '\\' && i + 1 < value.length()) {
                char next = value.charAt(i + 1);
                if (next == 'n' || next == 'r' || next == '\\') {
                    decoded.append(next == 'n' ? '\n' : next == 'r' ? '\r' : '\\');
                    i++;
                    continue;
                }
            }
            decoded.append(current);
        }
        return decoded.toString();
    }

    private static boolean isEditableText(String type) {
        return "int".equals(type) || "long".equals(type) || "float".equals(type) || "double".equals(type) || "string".equals(type);
    }

    private static String categoryFor(String path) {
        String[] parts = path.split("\\.");
        if (parts.length > 1 && "zombies".equals(parts[0])) return parts[0] + "." + parts[1];
        return parts[0];
    }

    private static String categoryName(String category) {
        String known = CATEGORY_NAMES.get(category);
        return known != null ? known : humanize(category);
    }

    private static String fieldName(String path) {
        String[] parts = path.split("\\.");
        String name = parts[parts.length - 1];
        String known = FIELD_NAMES.get(name);
        return known != null ? known : humanize(name);
    }

    private static String humanize(String value) {
        String spaced = value.replaceAll("([a-z0-9])([A-Z])", "$1 $2").replace('.', ' ');
        if (spaced.isEmpty()) return spaced;
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
