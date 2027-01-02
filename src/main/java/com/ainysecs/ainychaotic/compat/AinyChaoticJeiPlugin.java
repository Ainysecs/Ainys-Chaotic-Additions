package com.ainysecs.ainychaotic.compat;

import java.util.ArrayList;
import java.util.List;
import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@JeiPlugin
public class AinyChaoticJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ItemStack fullClock = new ItemStack(ModItems.CHAOS_CLOCK.get());
        registration.addIngredientInfo(
                fullClock,
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.ainychaotic.info.1"),
                Component.translatable("jei.ainychaotic.info.2"),
                Component.translatable("jei.ainychaotic.info.3"),
                Component.translatable("jei.ainychaotic.info.4")
        );
        ItemStack creativeClock = new ItemStack(ModItems.CREATIVE_CHAOS_CLOCK.get());
        registration.addIngredientInfo(
                creativeClock,
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.ainychaotic.creative_info.1"),
                Component.translatable("jei.ainychaotic.creative_info.2")
        );

        IVanillaRecipeFactory factory = registration.getVanillaRecipeFactory();
        List<IJeiAnvilRecipe> anvilRecipes = new ArrayList<>();

        int max = ChaosClockConfig.getMaxBattery();
        int rechargePct = ChaosClockConfig.getEchoShardRechargePercent();
        if (rechargePct > 0 || ChaosClockConfig.getRedZonePercent() > 0) {
            int echoRecharge = rechargePct > 0
                    ? Math.min(max, Math.max(1, (int) Math.round(max * (rechargePct / 100.0))))
                    : 0;
            ItemStack lowBatteryClock = fullClock.copy();
            ChaosClockItem.setBattery(lowBatteryClock, ClockBattery.preview(0, 0, 1, 0));
            ItemStack rechargedClock = fullClock.copy();
            ChaosClockItem.setBattery(rechargedClock, ClockBattery.preview(echoRecharge, 0, 0, 0));
            anvilRecipes.add(factory.createAnvilRecipe(
                    lowBatteryClock,
                    List.of(new ItemStack(Items.ECHO_SHARD)),
                    List.of(rechargedClock),
                    ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "anvil_echo_repair")
            ));
        }

        int overclockSec = ChaosClockConfig.getOverclockDurationSeconds();
        int chaos = ChaosClockConfig.getInstabilityPerExplosion();
        int cooldownSec = ChaosClockConfig.getAmethystCooldownSeconds();
        int instabilityReduction = ChaosClockConfig.getAmethystInstabilityReduction();
        if (overclockSec > 0 && chaos > 0 && (cooldownSec > 0 || instabilityReduction > 0)) {
            int nextSec = Math.max(0, overclockSec - cooldownSec);
            int nextChaos = nextSec == 0 ? 0 : Math.max(0, chaos - instabilityReduction);
            if (nextChaos == 0) {
                nextSec = 0;
            }
            ItemStack overclockedClock = fullClock.copy();
            ChaosClockItem.setBattery(overclockedClock, ClockBattery.preview(max / 4, overclockSec, 0, chaos));
            ItemStack reducedClock = fullClock.copy();
            ChaosClockItem.setBattery(reducedClock, ClockBattery.preview(max / 4, nextSec, 0, nextChaos));
            anvilRecipes.add(factory.createAnvilRecipe(
                    overclockedClock,
                    List.of(new ItemStack(Items.AMETHYST_SHARD)),
                    List.of(reducedClock),
                    ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "anvil_amethyst_repair")
            ));
        }

        if (!anvilRecipes.isEmpty()) {
            registration.addRecipes(RecipeTypes.ANVIL, anvilRecipes);
        }
    }
}