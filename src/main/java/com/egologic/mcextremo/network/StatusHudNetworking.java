package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public final class StatusHudNetworking {
    public static final Identifier STATUS = new Identifier(MCExtremo.MOD_ID, "status_hud");

    private StatusHudNetworking() {}

    public record Status(boolean enabled, String title, String playerName, int lives, int maxLives,
                         int day, boolean pvp, boolean scheduledPvp, String timer, int threat,
                         String event, boolean hardcore) {
        public void write(PacketByteBuf buf) {
            buf.writeBoolean(enabled);
            buf.writeString(title, 128);
            buf.writeString(playerName, 32);
            buf.writeVarInt(lives);
            buf.writeVarInt(maxLives);
            buf.writeVarInt(day);
            buf.writeBoolean(pvp);
            buf.writeBoolean(scheduledPvp);
            buf.writeString(timer, 32);
            buf.writeVarInt(threat);
            buf.writeString(event, 256);
            buf.writeBoolean(hardcore);
        }

        public static Status read(PacketByteBuf buf) {
            return new Status(buf.readBoolean(), buf.readString(128), buf.readString(32), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readString(32),
                buf.readVarInt(), buf.readString(256), buf.readBoolean());
        }
    }
}
