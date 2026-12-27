package com.ainysecs.ainychaotic.datagen;

import java.util.concurrent.CompletableFuture;
import org.jetbrains.annotations.Nullable;
import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemTagsProvider extends ItemTagsProvider {
    private static final TagKey<Item> CURIOS_BELT =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "belt"));
    public ModItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            CompletableFuture<TagLookup<Block>> blockTags,
            @Nullable ExistingFileHelper existingFileHelper
    ) {
        super(output, lookupProvider, blockTags, AinyChaotic.MODID, existingFileHelper);
    }
    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(CURIOS_BELT)
                .add(ModItems.CHAOS_CLOCK.get())
                .add(ModItems.CREATIVE_CHAOS_CLOCK.get());
    }
}