package com.itmecasey.arctools;

import com.itmecasey.arctools.script.ToolApi;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Lets scripts read the running world. */
public final class ScriptReads implements ToolApi.Reader {
    private final MinecraftServer server;

    public ScriptReads(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public Map<String, Object> heldTool(String player) {
        ServerPlayer who = server.getPlayerList().getPlayerByName(player);
        return who == null ? null : read(who);
    }

    /** The Arc tool the player holds, main hand first. */
    public static Map<String, Object> read(ServerPlayer who) {
        ItemStack stack = Gear.kind(who.getMainHandItem()) != null ? who.getMainHandItem() : who.getOffhandItem();
        if (Gear.kind(stack) == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        out.put("augments", Gear.fitted(stack));
        out.put("energy", Gear.energy(stack));
        out.put("capacity", Gear.capacity(stack));
        out.put("cost", Gear.cost(stack));
        out.put("color", Gear.color(stack));
        return out;
    }
}
