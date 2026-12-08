package com.egologic.mcextremo.player;

import com.egologic.mcextremo.MCExtremo;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class WelcomeGuideManager {
    private final MCExtremo mod;
    private int ticks;

    public WelcomeGuideManager(MCExtremo mod) { this.mod = mod; }

    public void tick(MinecraftServer server) {
        if (++ticks % 20 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (mod.getDataManager().hasReceivedWelcomeGuide(player.getUuid()) || !canReceive(player)) continue;
            // A playerdata save may have succeeded before the delivery flag was written.
            boolean alreadyHasGuide = player.getInventory().containsAny(stack -> stack.hasNbt() && stack.getNbt().getBoolean("mcextremo_guide"));
            if (alreadyHasGuide || give(player)) mod.getDataManager().markWelcomeGuideReceived(player.getUuid());
        }
    }

    public boolean canReceive(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !mod.getReviveTrialManager().isInTrial(player.getUuid())
            && !mod.getEventTrialManager().isParticipant(player.getUuid());
    }

    public boolean give(ServerPlayerEntity player) {
        if (!canReceive(player) || player.getInventory().getEmptySlot() < 0) return false;
        ItemStack book = createBook();
        if (!player.getInventory().insertStack(book)) return false;
        player.getInventory().markDirty();
        player.getServer().getPlayerManager().savePlayerData(player);
        return true;
    }

    public static ItemStack createBook() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        var nbt = book.getOrCreateNbt();
        nbt.putString("title", "Guia de MCExtremo");
        nbt.putString("author", "MCExtremo");
        nbt.putInt("generation", 0);
        nbt.putBoolean("resolved", true);
        nbt.putBoolean("mcextremo_guide", true);
        NbtList pages = new NbtList();
        page(pages, "Bienvenido al Velo", "Sobrevive en equipo. Los dias aumentan la dificultad y las hordas pondran a prueba tus recursos.\n\nEste libro explica lo esencial para comenzar.");
        page(pages, "Tus vidas", "El HUD muestra tus vidas, el dia, el PvP y la Amenaza. Morir puede consumir una vida. Al agotarlas, una prueba puede darte una segunda oportunidad.\n\nCuida tu equipo y a tu grupo.");
        page(pages, "Controles", "Teclas por defecto:\nJ: Diario de Supervivencia.\nK: Arbol de habilidades.\nV: Usar habilidad activa.\n\nPuedes cambiarlas en Opciones > Controles.");
        page(pages, "Misiones y progreso", "Completa misiones diarias y el contrato semanal. Los hitos otorgan puntos para tu especializacion.\n\n/mce missions\n/mce missions reroll\n/mce skills");
        page(pages, "Equipo y mejoras", "Las hordas, los eventos y algunos enemigos de Trials otorgan Fragmentos de Horda. Usa /mce upgrade para elegir una pieza, ver sus posibles mejoras y los requisitos.\n\nConsulta tus corazones permanentes con /mce hearts.");
        page(pages, "Trials", "Usa /mce trial para intentar recuperar una vida. La prueba voluntaria tiene cooldown y requiere que te falten vidas.\n\nTu inventario se guarda durante la prueba y se restaura al salir.");
        page(pages, "Eventos y PvP", "La Amenaza influye en los eventos del mundo. Sigue sus objetivos y vigila el estado de PvP antes de combatir con jugadores.\n\nLos administradores gestionan eventos con /mce event.");
        page(pages, "Salir y regresar", "Si sales durante un Trial, el servidor recuperara tu posicion al volver. Una prueba automatica puede ofrecerte un reintento.\n\nPara consultar ayuda: /mce\nOtra copia: /mce guide");
        Text links = Text.literal("Accesos rapidos\n\n").formatted(Formatting.DARK_PURPLE, Formatting.BOLD)
            .append(link("Abrir Diario", "/mce journal")).append("\n\n")
            .append(link("Ver misiones", "/mce missions")).append("\n\n")
            .append(link("Ver estado", "/mce status"));
        pages.add(NbtString.of(Text.Serialization.toJsonString(links)));
        nbt.put("pages", pages);
        return book;
    }

    private static void page(NbtList pages, String title, String body) {
        Text text = Text.empty().append(Text.literal(title + "\n\n").formatted(Formatting.DARK_PURPLE, Formatting.BOLD))
            .append(Text.literal(body).formatted(Formatting.BLACK));
        pages.add(NbtString.of(Text.Serialization.toJsonString(text)));
    }

    private static Text link(String label, String command) {
        return Text.literal(label).styled(style -> style.withColor(Formatting.DARK_BLUE).withUnderline(true)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }
}
