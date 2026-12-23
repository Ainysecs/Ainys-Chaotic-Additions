package com.ainysecs.ainychaotic.event;

import com.ainysecs.ainychaotic.Config;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;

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
        int max = Config.getMaxBattery();
        int currentCharge = battery.getEffectiveCharge(now);
        int currentHeat = battery.getEffectiveOverheat(now);
        boolean overclocked = battery.isOverclocked(now);
        int currentChaos = battery.getEffectiveInstability(now);

        if (right.is(Items.ECHO_SHARD)) {
            if (currentCharge >= max && currentHeat == 0) {
                return;
            }
            int restoredCharge = Math.min(max, currentCharge + (max / 2));
            long keepOverclockEnd = overclocked ? battery.overclockEndGameTime() : 0L;

            ItemStack output = left.copy();
            ChaosClockItem.setBattery(output, new ClockBattery(restoredCharge, now, keepOverclockEnd, 0, currentChaos));

            event.setOutput(output);
            event.setCost(6);
            event.setMaterialCost(1);
            return;
        }

        if (right.is(Items.AMETHYST_SHARD)) {
            if (!overclocked && currentChaos <= 0) {
                return;
            }
            long nextOverclockEnd = Math.max(now, battery.overclockEndGameTime() - (150L * 20L));
            int nextChaos = (nextOverclockEnd <= now) ? 0 : Math.max(0, currentChaos - 25);
            if (nextChaos == 0) {
                nextOverclockEnd = 0L;
            }

            ItemStack output = left.copy();
            ChaosClockItem.setBattery(output, new ClockBattery(currentCharge, now, nextOverclockEnd, currentHeat, nextChaos));

            event.setOutput(output);
            event.setCost(5);
            event.setMaterialCost(1);
        }
    }
}