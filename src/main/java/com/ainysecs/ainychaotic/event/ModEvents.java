package com.ainysecs.ainychaotic.event;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

public class ModEvents {
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        if (!left.is(ModItems.CHAOS_CLOCK.get())) {
            return;
        }

        long now = event.getPlayer() != null ? event.getPlayer().level().getGameTime() : 0L;
        ClockBattery battery = ChaosClockItem.getBattery(left);
        int max = ChaosClockConfig.getMaxBattery();
        int currentCharge = battery.getEffectiveCharge(now);
        int currentHeat = battery.getEffectiveOverheat(now);
        boolean overclocked = battery.isOverclocked(now);
        int currentChaos = battery.getEffectiveInstability(now);
        if (right.is(Items.ECHO_SHARD)) {
        	int rechargePct = ChaosClockConfig.getEchoShardRechargePercent();
            int rechargeAmount = rechargePct > 0
                    ? Math.max(1, (int) Math.round(max * (rechargePct / 100.0)))
                    : 0;
            int restoredCharge = Math.min(max, currentCharge + rechargeAmount);
            if (restoredCharge <= currentCharge && currentHeat == 0) {
                return;
            }

            long keepOverclockEnd = overclocked ? battery.overclockEndGameTime() : 0L;
            ItemStack output = left.copy();
            ChaosClockItem.setBattery(output, new ClockBattery(restoredCharge, now, keepOverclockEnd, 0, currentChaos));
            int extraRenameCost = applyCustomName(left, output, event.getName());
            event.setOutput(output);
            event.setCost(6 + extraRenameCost);
            event.setMaterialCost(1);
            return;
        }

        if (right.is(Items.AMETHYST_SHARD)) {
            if (!overclocked && currentChaos <= 0) {
                return;
            }

            int cooldownSec = ChaosClockConfig.getAmethystCooldownSeconds();
            int instabilityReduction = ChaosClockConfig.getAmethystInstabilityReduction();
            if (cooldownSec <= 0 && instabilityReduction <= 0) {
                return;
            }

            long cooldownReductionTicks = cooldownSec * 20L;
            long nextOverclockEnd = Math.max(now, battery.overclockEndGameTime() - cooldownReductionTicks);
            int nextChaos = (nextOverclockEnd <= now)
                    ? 0
                    : Math.max(0, currentChaos - instabilityReduction);
            if (nextChaos == 0) {
                nextOverclockEnd = 0L;
            }

            if (nextOverclockEnd == battery.overclockEndGameTime() && nextChaos == currentChaos) {
                return;
            }

            ItemStack output = left.copy();
            ChaosClockItem.setBattery(output, new ClockBattery(currentCharge, now, nextOverclockEnd, currentHeat, nextChaos));
            int extraRenameCost = applyCustomName(left, output, event.getName());
            event.setOutput(output);
            event.setCost(5 + extraRenameCost);
            event.setMaterialCost(1);
        }
    }

    private static int applyCustomName(ItemStack left, ItemStack output, String newName) {
        if (newName == null) {
            return 0;
        }
        if (!newName.isBlank()) {
            if (!newName.equals(left.getHoverName().getString())) {
                output.set(DataComponents.CUSTOM_NAME, Component.literal(newName));
                return 1;
            }
        } else if (left.has(DataComponents.CUSTOM_NAME)) {
            output.remove(DataComponents.CUSTOM_NAME);
            return 1;
        }
        return 0;
    }
}