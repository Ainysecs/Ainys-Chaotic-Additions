package com.ainysecs.ainychaotic.compat;

import java.util.List;

import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.Config;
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

        IVanillaRecipeFactory factory = registration.getVanillaRecipeFactory();
        int max = Config.getMaxBattery();

        ItemStack lowBatteryClock = fullClock.copy();
        ChaosClockItem.setBattery(lowBatteryClock, new ClockBattery(0, 0L, 0L, 1, 0));
        ItemStack rechargedClock = fullClock.copy();
        ChaosClockItem.setBattery(rechargedClock, new ClockBattery(max / 2, 0L, 0L, 0, 0));
        IJeiAnvilRecipe echoRepair = factory.createAnvilRecipe(
                lowBatteryClock,
                List.of(new ItemStack(Items.ECHO_SHARD)),
                List.of(rechargedClock),
                ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "anvil_echo_repair")
        );

        ItemStack overclockedClock = fullClock.copy();
        ChaosClockItem.setBattery(overclockedClock, new ClockBattery(max / 4, 0L, 12000L, 0, 35));
        ItemStack stabilizedClock = fullClock.copy();
        ChaosClockItem.setBattery(stabilizedClock, new ClockBattery(max / 4, 0L, 0L, 0, 0));
        IJeiAnvilRecipe amethystRepair = factory.createAnvilRecipe(
                overclockedClock,
                List.of(new ItemStack(Items.AMETHYST_SHARD)),
                List.of(stabilizedClock),
                ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "anvil_amethyst_repair")
        );

        registration.addRecipes(RecipeTypes.ANVIL, List.of(echoRepair, amethystRepair));
    }
}