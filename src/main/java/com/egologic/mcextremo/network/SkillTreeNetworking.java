package com.egologic.mcextremo.network;

import com.egologic.mcextremo.MCExtremo;
import com.egologic.mcextremo.progression.skill.Skill;
import com.egologic.mcextremo.progression.skill.SkillTreeManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class SkillTreeNetworking {
    public static final Identifier OPEN_SKILL_TREE = new Identifier(MCExtremo.MOD_ID, "open_skill_tree");
    public static final Identifier OPEN_REQUEST = new Identifier(MCExtremo.MOD_ID, "open_skill_tree_request");
    public static final Identifier UNLOCK_SKILL = new Identifier(MCExtremo.MOD_ID, "unlock_skill");
    public static final Identifier EQUIP_ACTIVE = new Identifier(MCExtremo.MOD_ID, "equip_active_skill");
    public static final Identifier USE_ACTIVE = new Identifier(MCExtremo.MOD_ID, "use_active_skill");
    public static final Identifier RESPEC = new Identifier(MCExtremo.MOD_ID, "respec_skill_tree");

    private SkillTreeNetworking() {
    }

    public static void registerServer(MCExtremo mod) {
        ServerPlayNetworking.registerGlobalReceiver(OPEN_REQUEST, (server, player, handler, buf, responseSender) ->
            server.execute(() -> {
                SkillTreeManager manager = manager(mod);
                if (manager != null) manager.openSkillTree(player);
            }));
        ServerPlayNetworking.registerGlobalReceiver(UNLOCK_SKILL, (server, player, handler, buf, responseSender) -> {
            String skillId = buf.readString(64);
            server.execute(() -> unlockSkill(player, skillId, mod));
        });
        ServerPlayNetworking.registerGlobalReceiver(EQUIP_ACTIVE, (server, player, handler, buf, responseSender) -> {
            String skillId = buf.readString(64);
            server.execute(() -> {
                SkillTreeManager manager = manager(mod);
                Skill skill = Skill.fromId(skillId);
                if (manager != null && skill != null) manager.equipActiveSkill(player, skill);
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(USE_ACTIVE, (server, player, handler, buf, responseSender) ->
            server.execute(() -> {
                SkillTreeManager manager = manager(mod);
                if (manager != null) manager.useActiveSkill(player);
            }));
        ServerPlayNetworking.registerGlobalReceiver(RESPEC, (server, player, handler, buf, responseSender) ->
            server.execute(() -> {
                SkillTreeManager manager = manager(mod);
                if (manager != null) manager.respec(player);
            }));
    }

    public static boolean sendSkillTree(ServerPlayerEntity player, SkillTreeManager manager) {
        if (!ServerPlayNetworking.canSend(player, OPEN_SKILL_TREE)) {
            return false;
        }

        PacketByteBuf buf = PacketByteBufs.create();
        SkillTreeManager.SkillTreeState state = manager.getState(player.getUuid());
        buf.writeVarInt(2);
        buf.writeVarInt(state.unspentPoints);
        buf.writeVarInt(manager.maxPoints());
        buf.writeString(state.equippedActive == null ? "" : state.equippedActive);
        buf.writeBoolean(state.freeRespecPending);
        buf.writeVarInt(manager.getSpentPoints(player.getUuid()));
        buf.writeInt(Skill.values().length);
        for (Skill skill : Skill.values()) {
            buf.writeString(skill.getId());
            buf.writeBoolean(manager.hasSkill(player.getUuid(), skill));
            buf.writeBoolean(manager.canUnlock(player.getUuid(), skill));
            buf.writeInt(skill.getCost());
        }

        ServerPlayNetworking.send(player, OPEN_SKILL_TREE, buf);
        return true;
    }

    private static void unlockSkill(ServerPlayerEntity player, String skillId, MCExtremo mod) {
        SkillTreeManager manager = manager(mod);
        if (manager == null) {
            player.sendMessage(Text.literal("\u00A7cEl sistema de habilidades no esta disponible."), false);
            return;
        }

        Skill skill = Skill.fromId(skillId);
        if (skill == null) {
            player.sendMessage(Text.literal("\u00A7cHabilidad desconocida."), false);
            return;
        }

        manager.tryUnlockSkill(player, skill);
    }

    private static SkillTreeManager manager(MCExtremo mod) {
        return mod == null ? null : mod.getSkillTreeManager();
    }
}
