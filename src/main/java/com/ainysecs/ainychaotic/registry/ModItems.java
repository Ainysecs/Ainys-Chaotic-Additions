package com.ainysecs.ainychaotic.registry;

import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AinyChaotic.MODID);
    public static final DeferredItem<Item> CHAOS_CLOCK = ITEMS.register("chaos_clock",
            () -> new ChaosClockItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true),
                    false
            ));

    public static final DeferredItem<Item> CREATIVE_CHAOS_CLOCK = ITEMS.register("creative_chaos_clock",
            () -> new ChaosClockItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true),
                    true
            ));
}