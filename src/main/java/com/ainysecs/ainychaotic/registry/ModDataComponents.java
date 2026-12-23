package com.ainysecs.ainychaotic.registry;

import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.component.ClockBattery;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, AinyChaotic.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ClockBattery>> BATTERY =
            DATA_COMPONENTS.register("battery", () -> DataComponentType.<ClockBattery>builder()
                    .persistent(ClockBattery.CODEC)
                    .networkSynchronized(ClockBattery.STREAM_CODEC)
                    .build());
}