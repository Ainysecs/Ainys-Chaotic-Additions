package com.ainysecs.chaosclock.compat;

import com.ainysecs.chaosclock.ChaosClock;
import com.ainysecs.chaosclock.Config;
import com.ainysecs.chaosclock.component.ClockBattery;
import com.ainysecs.chaosclock.item.ChaosClockItem;
import com.ainysecs.chaosclock.registry.ModItems;

import java.util.List;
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
public class ChaosClockJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(ChaosClock.MODID, "jei_plugin");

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
                Component.translatable("jei.chaosclock.info.1"),
                Component.translatable("jei.chaosclock.info.2"),
                Component.translatable("jei.chaosclock.info.3"),
                Component.translatable("jei.chaosclock.info.4")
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
                ResourceLocation.fromNamespaceAndPath(ChaosClock.MODID, "anvil_echo_repair")
        );

        ItemStack overclockedClock = fullClock.copy();
        ChaosClockItem.setBattery(overclockedClock, new ClockBattery(max / 4, 0L, 12000L, 0, 35));
        ItemStack stabilizedClock = fullClock.copy();
        ChaosClockItem.setBattery(stabilizedClock, new ClockBattery(max / 4, 0L, 0L, 0, 0));
        IJeiAnvilRecipe amethystRepair = factory.createAnvilRecipe(
                overclockedClock,
                List.of(new ItemStack(Items.AMETHYST_SHARD)),
                List.of(stabilizedClock),
                ResourceLocation.fromNamespaceAndPath(ChaosClock.MODID, "anvil_amethyst_repair")
        );

        registration.addRecipes(RecipeTypes.ANVIL, List.of(echoRepair, amethystRepair));
    }
}