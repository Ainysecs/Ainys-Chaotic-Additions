package com.ainysecs.ainychaotic.compat;

import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

public final class AinyChaoticCuriosPlugin {
    private AinyChaoticCuriosPlugin() {}
    public static Optional<ItemStack> findFirstCurio(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(inv -> inv.findFirstCurio(item))
                .map(SlotResult::stack);
    }
}