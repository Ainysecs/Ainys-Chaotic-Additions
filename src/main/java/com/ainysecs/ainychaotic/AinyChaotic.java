package com.ainysecs.ainychaotic;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.compat.CuriosCompat;
import com.ainysecs.ainychaotic.event.ModEvents;
import com.ainysecs.ainychaotic.network.ModNetworking;
import com.ainysecs.ainychaotic.registry.ModDataComponents;
import com.ainysecs.ainychaotic.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(AinyChaotic.MODID)
public class AinyChaotic {
    public static final String MODID = "ainychaotic";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CHAOS_TAB =
            CREATIVE_MODE_TABS.register("chaos_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ainychaotic")
                            .withStyle(s -> s.withColor(0xC026FF).withBold(true).withItalic(false)))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.CHAOS_CLOCK.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.CHAOS_CLOCK.get());
                        output.accept(ModItems.CREATIVE_CHAOS_CLOCK.get());
                    })
                    .build());

    public AinyChaotic(IEventBus modEventBus, ModContainer modContainer) {
        ModItems.ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        modEventBus.addListener(ModNetworking::register);
        CuriosCompat.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(ModEvents::onAnvilUpdate);
        modContainer.registerConfig(ModConfig.Type.SERVER, ChaosClockConfig.SPEC, "ainychaotic/server/chaos_clock.toml");
    }
}