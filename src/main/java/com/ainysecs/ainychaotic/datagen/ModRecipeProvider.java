package com.ainysecs.ainychaotic.datagen;

import java.util.concurrent.CompletableFuture;
import com.ainysecs.ainychaotic.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;

public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }
    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CHAOS_CLOCK.get())
                .pattern(" R ")
                .pattern("GNG")
                .pattern("DSD")
                .define('R', Items.LIGHTNING_ROD)
                .define('G', Items.GLASS_PANE)
                .define('N', Items.NETHER_STAR)
                .define('D', Items.POLISHED_DEEPSLATE)
                .define('S', Items.SOUL_SAND)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(recipeOutput);
    }
}