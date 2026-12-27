package com.ainysecs.ainychaotic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.fml.ModList;

public class EffectSelectScreen extends Screen {
    private enum FilterMode { ALL, BUFF, DEBUFF }
    private final Screen parent;
    private final Consumer<Holder<MobEffect>> onSelect;
    private final List<Holder.Reference<MobEffect>> allEffects;
    private FilterMode filterMode = FilterMode.ALL;
    private EditBox searchBox;
    private EffectList effectList;
    private Button allBtn;
    private Button buffBtn;
    private Button debuffBtn;

    public EffectSelectScreen(Screen parent, Consumer<Holder<MobEffect>> onSelect) {
        super(Component.translatable("gui.ainychaotic.select_effect"));
        this.parent = parent;
        this.onSelect = onSelect;
        this.allEffects = BuiltInRegistries.MOB_EFFECT.holders()
                .sorted(Comparator.comparing(h -> h.value().getDisplayName().getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static String getModDisplayName(String namespace) {
        return ModList.get()
                .getModContainerById(namespace)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(namespace);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        return this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - this.font.width("…"))) + "…";
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        this.searchBox = new EditBox(this.font, centerX - 105, 22, 210, 18, Component.translatable("gui.ainychaotic.search_effect"));
        this.searchBox.setHint(Component.translatable("gui.ainychaotic.search_effect"));
        this.searchBox.setResponder(q -> rebuildList());
        this.addRenderableWidget(this.searchBox);

        this.allBtn = Button.builder(Component.translatable("gui.ainychaotic.filter_all"), b -> setFilter(FilterMode.ALL))
                .bounds(centerX - 105, 44, 68, 16).build();
        this.buffBtn = Button.builder(Component.translatable("gui.ainychaotic.filter_buffs"), b -> setFilter(FilterMode.BUFF))
                .bounds(centerX - 34, 44, 68, 16).build();
        this.debuffBtn = Button.builder(Component.translatable("gui.ainychaotic.filter_debuffs"), b -> setFilter(FilterMode.DEBUFF))
                .bounds(centerX + 37, 44, 68, 16).build();

        this.addRenderableWidget(this.allBtn);
        this.addRenderableWidget(this.buffBtn);
        this.addRenderableWidget(this.debuffBtn);

        this.effectList = new EffectList(this.minecraft, this.width, this.height - 100, 64, 26);
        this.addRenderableWidget(this.effectList);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.ainychaotic.back"), btn -> this.onClose())
                .bounds(centerX - 60, this.height - 28, 120, 20)
                .build());

        updateFilterButtons();
        rebuildList();
        this.setInitialFocus(this.searchBox);
    }

    private void setFilter(FilterMode mode) {
        this.filterMode = mode;
        updateFilterButtons();
        rebuildList();
    }

    private void updateFilterButtons() {
        if (allBtn != null) allBtn.active = (filterMode != FilterMode.ALL);
        if (buffBtn != null) buffBtn.active = (filterMode != FilterMode.BUFF);
        if (debuffBtn != null) debuffBtn.active = (filterMode != FilterMode.DEBUFF);
    }

    private void rebuildList() {
        if (this.effectList == null) return;
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);

        this.effectList.refreshEntries(allEffects.stream()
                .filter(h -> switch (filterMode) {
                    case ALL -> true;
                    case BUFF -> h.value().getCategory() == MobEffectCategory.BENEFICIAL;
                    case DEBUFF -> h.value().getCategory() == MobEffectCategory.HARMFUL;
                })
                .filter(h -> {
                    if (query.isEmpty()) return true;
                    String displayName = h.value().getDisplayName().getString().toLowerCase(Locale.ROOT);
                    String id = h.key().location().toString().toLowerCase(Locale.ROOT);
                    String modName = getModDisplayName(h.key().location().getNamespace()).toLowerCase(Locale.ROOT);
                    return displayName.contains(query) || id.contains(query) || modName.contains(query);
                })
                .toList());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xC026FF);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }

        if (this.searchBox != null && this.searchBox.canConsumeInput()) {
            return false;
        }

        if (ModKeyMappings.isCloseScreenKey(keyCode, scanCode)) {
            this.onClose();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (!handled && this.searchBox != null && !this.searchBox.isMouseOver(mouseX, mouseY)) {
            this.setFocused(null);
        }
        return handled;
    }

    private class EffectList extends ObjectSelectionList<EffectList.EffectEntry> {

        public EffectList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        public void refreshEntries(List<Holder.Reference<MobEffect>> effects) {
            this.clearEntries();
            for (Holder.Reference<MobEffect> holder : effects) {
                this.addEntry(new EffectEntry(holder));
            }
            this.setScrollAmount(0);
        }

        @Override
        public int getRowWidth() {
            return 220;
        }

        private class EffectEntry extends ObjectSelectionList.Entry<EffectEntry> {
            private final Holder.Reference<MobEffect> holder;
            private final String modLabel;

            public EffectEntry(Holder.Reference<MobEffect> holder) {
                this.holder = holder;
                String namespace = holder.key().location().getNamespace();
                this.modLabel = "minecraft".equals(namespace) ? null : getModDisplayName(namespace);
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean hovering, float partialTick) {
                if (hovering) {
                    graphics.fill(left, top, left + width, top + height, 0x44C026FF);
                }

                TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(holder);
                RenderSystem.enableBlend();
                graphics.blit(left + 4, top + 2, 0, 18, 18, sprite);

                int textColor = switch (holder.value().getCategory()) {
                    case BENEFICIAL -> 0x88FF88;
                    case HARMFUL -> 0xFF7777;
                    case NEUTRAL -> 0xDDDDFF;
                };

                int maxTextWidth = width - 34;
                String effectName = trimToWidth(holder.value().getDisplayName().getString(), maxTextWidth);

                if (modLabel != null) {
                    graphics.drawString(font, effectName, left + 28, top + 2, textColor, false);
                    graphics.drawString(font, trimToWidth(modLabel, maxTextWidth), left + 28, top + 12, 0x9999AA, false);
                } else {
                    graphics.drawString(font, effectName, left + 28, top + 7, textColor, false);
                }
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0) {
                    onSelect.accept(holder);
                    Minecraft.getInstance().setScreen(parent);
                    return true;
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return holder.value().getDisplayName();
            }
        }
    }
}