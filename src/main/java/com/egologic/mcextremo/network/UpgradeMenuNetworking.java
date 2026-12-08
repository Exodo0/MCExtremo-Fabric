package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.progression.upgrade.ArmorUpgradeManager.Offer;
import com.egologic.mcextremo.progression.upgrade.ArmorUpgradeManager.Tier;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class UpgradeMenuNetworking {
    public static final Identifier MENU = new Identifier(MCExtremo.MOD_ID, "upgrade_menu");
    public static final Identifier CONFIRM = new Identifier(MCExtremo.MOD_ID, "upgrade_confirm");
    private static final Map<UUID, Quote> quotes = new HashMap<>();

    private record QuotedItem(ItemStack reference, ItemStack snapshot, List<Offer> offers) {}
    private record Quote(UUID token, Map<Integer, QuotedItem> items) {}

    public record Option(Tier tier, int cost, int day, boolean needsTrial, List<Text> outcomes) {}
    public record Equipment(int slot, ItemStack stack, List<Option> options) {}
    public record View(boolean open, UUID token, int balance, int day, Text message, List<Equipment> items) {
        public static View read(PacketByteBuf buf) {
            boolean open = buf.readBoolean();
            UUID token = buf.readUuid();
            int balance = buf.readVarInt();
            int day = buf.readVarInt();
            Text message = buf.readText();
            List<Equipment> items = buf.readList(packet -> {
                int slot = packet.readVarInt();
                ItemStack stack = packet.readItemStack();
                List<Option> options = packet.readList(option -> new Option(option.readEnumConstant(Tier.class),
                    option.readVarInt(), option.readVarInt(), option.readBoolean(), option.readList(PacketByteBuf::readText)));
                return new Equipment(slot, stack, options);
            });
            return new View(open, token, balance, day, message, items);
        }
    }

    private UpgradeMenuNetworking() {}

    public static void registerServer(MCExtremo mod) {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> quotes.remove(handler.player.getUuid()));
        ServerPlayNetworking.registerGlobalReceiver(CONFIRM, (server, player, handler, buf, sender) -> {
            UUID token = buf.readUuid();
            int slot = buf.readVarInt();
            Tier tier = buf.readEnumConstant(Tier.class);
            if (!buf.isReadable()) server.execute(() -> confirm(player, mod, token, slot, tier));
        });
    }

    public static boolean open(ServerPlayerEntity player, MCExtremo mod) {
        if (!ServerPlayNetworking.canSend(player, MENU)) {
            player.sendMessage(Text.literal("Actualiza MCExtremo para abrir el menú de mejoras."), false);
            return false;
        }
        if (!mod.getArmorUpgradeManager().canUpgrade(player)) {
            player.sendMessage(Text.literal("Las mejoras no están disponibles ahora. Sal del Trial o cierra el inventario."), false);
            return false;
        }
        send(player, mod, true, Text.empty());
        return true;
    }

    private static void confirm(ServerPlayerEntity player, MCExtremo mod, UUID token, int slot, Tier tier) {
        Quote quote = quotes.get(player.getUuid());
        if (quote == null || !quote.token().equals(token)) return;
        quotes.remove(player.getUuid());
        if (!mod.getArmorUpgradeManager().canUpgrade(player)) {
            PacketByteBuf unavailable = PacketByteBufs.create();
            unavailable.writeBoolean(false);
            unavailable.writeUuid(UUID.randomUUID());
            unavailable.writeVarInt(0);
            unavailable.writeVarInt(0);
            unavailable.writeText(Text.literal("Mejoras no disponibles. Vuelve a abrir /mce upgrade más tarde."));
            unavailable.writeVarInt(0);
            ServerPlayNetworking.send(player, MENU, unavailable);
            return;
        }
        Text result = Text.literal("La pieza o la oferta cambió. Revisa el nuevo precio.");
        QuotedItem item = quote.items().get(slot);
        if (item != null) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack == item.reference() && ItemStack.areEqual(stack, item.snapshot())) {
                Offer offer = item.offers().stream().filter(option -> option.tier() == tier).findFirst().orElse(null);
                if (offer != null) result = mod.getArmorUpgradeManager().purchase(player, stack, offer);
            }
        }
        send(player, mod, false, result);
    }

    private static void send(ServerPlayerEntity player, MCExtremo mod, boolean open, Text result) {
        var manager = mod.getArmorUpgradeManager();
        var inventory = player.getInventory();
        UUID token = UUID.randomUUID();
        Map<Integer, QuotedItem> items = new HashMap<>();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty() || !manager.isUpgradeable(stack)) continue;
            slots.add(slot);
            items.put(slot, new QuotedItem(stack, stack.copy(), manager.offers(player, stack)));
        }
        quotes.put(player.getUuid(), new Quote(token, items));

        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(open);
        buf.writeUuid(token);
        buf.writeVarInt(mod.getRewardManager().countMaterials(player));
        buf.writeVarInt(mod.getDataManager().getRealDay());
        buf.writeText(result);
        buf.writeCollection(slots, (packet, slot) -> {
            QuotedItem item = items.get(slot);
            packet.writeVarInt(slot);
            packet.writeItemStack(item.snapshot());
            packet.writeCollection(item.offers(), (options, offer) -> {
                options.writeEnumConstant(offer.tier());
                options.writeVarInt(offer.cost());
                options.writeVarInt(offer.requiredDay());
                options.writeBoolean(offer.needsTrial());
                options.writeCollection(offer.choices(), (outcomes, choice) -> outcomes.writeText(choice.name()));
            });
        });
        ServerPlayNetworking.send(player, MENU, buf);
    }
}
