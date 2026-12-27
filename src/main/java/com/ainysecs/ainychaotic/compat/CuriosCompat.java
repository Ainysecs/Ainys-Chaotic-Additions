package com.ainysecs.ainychaotic.compat;

import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

public final class CuriosCompat {
    private CuriosCompat() {}
    public static boolean isCuriosLoaded() {
        return ModList.get().isLoaded("curios");
    }

    public static void register(IEventBus modEventBus) {
        if (isCuriosLoaded()) {
            modEventBus.addListener((FMLCommonSetupEvent event) ->
                    event.enqueueWork(AinyChaoticCuriosPlugin::registerCurios));
        }
    }

    public static Optional<ItemStack> findInHands(LivingEntity entity, Item item) {
        if (entity.getMainHandItem().is(item)) {
            return Optional.of(entity.getMainHandItem());
        }
        if (entity.getOffhandItem().is(item)) {
            return Optional.of(entity.getOffhandItem());
        }
        return Optional.empty();
    }

    public static Optional<ItemStack> findUsableAnywhere(LivingEntity entity, Item item, boolean allowInventoryFallback) {
        Optional<ItemStack> inHands = findInHands(entity, item);
        if (inHands.isPresent()) {
            return inHands;
        }
        if (isCuriosLoaded()) {
            Optional<ItemStack> inCurio = AinyChaoticCuriosPlugin.findFirstCurio(entity, item);
            if (inCurio.isPresent()) {
                return inCurio;
            }
        }
        if (allowInventoryFallback && entity instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(item)) {
                    return Optional.of(stack);
                }
            }
        }
        return Optional.empty();
    }

    public static Optional<ItemStack> findAnyInHands(LivingEntity entity, Item... items) {
        for (Item item : items) {
            if (entity.getMainHandItem().is(item)) {
                return Optional.of(entity.getMainHandItem());
            }
        }
        for (Item item : items) {
            if (entity.getOffhandItem().is(item)) {
                return Optional.of(entity.getOffhandItem());
            }
        }
        return Optional.empty();
    }

    public static Optional<ItemStack> findFirstUsable(LivingEntity entity, boolean allowInventoryFallback, Item... items) {
        Optional<ItemStack> inHands = findAnyInHands(entity, items);
        if (inHands.isPresent()) {
            return inHands;
        }
        if (isCuriosLoaded()) {
            for (Item item : items) {
                Optional<ItemStack> inCurio = AinyChaoticCuriosPlugin.findFirstCurio(entity, item);
                if (inCurio.isPresent()) {
                    return inCurio;
                }
            }
        }
        if (allowInventoryFallback && entity instanceof Player player) {
            for (Item item : items) {
                for (ItemStack stack : player.getInventory().items) {
                    if (stack.is(item)) {
                        return Optional.of(stack);
                    }
                }
            }
        }
        return Optional.empty();
    }
}