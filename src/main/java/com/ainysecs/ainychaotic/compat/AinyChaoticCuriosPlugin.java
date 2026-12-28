package com.ainysecs.ainychaotic.compat;

import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class AinyChaoticCuriosPlugin {
    private AinyChaoticCuriosPlugin() {}
    public static void registerCurios() {
        ICurioItem clockCurio = new ICurioItem() {
            @Override
            public void curioTick(SlotContext slotContext, ItemStack stack) {
                LivingEntity entity = slotContext.entity();
                ChaosClockItem.tickAmbientEffects(stack, entity.level(), entity);
            }
        };

        CuriosApi.registerCurio(ModItems.CHAOS_CLOCK.get(), clockCurio);
        CuriosApi.registerCurio(ModItems.CREATIVE_CHAOS_CLOCK.get(), clockCurio);
    }

    public static Optional<ItemStack> findFirstCurio(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(inv -> inv.findFirstCurio(item))
                .map(SlotResult::stack);
    }
}