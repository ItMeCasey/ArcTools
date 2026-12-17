package com.itmecasey.arctools.neoforge;

import com.itmecasey.arctools.client.ToolModel;
import net.neoforged.bus.api.IEventBus;
// core-bypass: per-stack baked item models; Core has no model loading hook
import net.neoforged.neoforge.client.event.ModelEvent;

/** Wraps the tools' item models so they show their chips. Never loaded on a dedicated server. */
final class NeoForgeModels {
    private NeoForgeModels() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener(NeoForgeModels::models);
    }

    // core-bypass: per-stack baked item models; Core has no model loading hook
    private static void models(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((key, model) -> key.getVariant().equals("inventory") ? ToolModel.wrap(key.id(), model) : model);
    }
}
