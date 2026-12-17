package com.itmecasey.arctools.mixin;

import java.util.UUID;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// core-bypass: this version only hands out who threw an item as an entity found in the world; the Magnet chip needs the id
@Mixin(ItemEntity.class)
public interface ItemEntityThrowerAccessor {
    @Accessor("thrower")
    UUID arctools$thrower();
}
