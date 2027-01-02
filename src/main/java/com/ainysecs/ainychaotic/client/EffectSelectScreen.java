package com.ainysecs.ainychaotic.client;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
    private static final int PANEL_WIDTH = 248;
    private static final int PANEL_HEIGHT = 216;
    private enum FilterMode { ALL, BUFF, DEBUFF }
    private final Screen parent;
    private final UiStyle.Theme theme;
    private final Consumer<Holder<MobEffect>> onSelect;
    private final List<Holder.Reference<MobEffect>> allEffects;
    private final UiStyle.Scrollbar scrollbar = new UiStyle.Scrollbar();
    private FilterMode filterMode = FilterMode.ALL;
    private UiStyle.StyledEditBox searchBox;
    private EffectList effectList;
    private UiStyle.StyledButton allBtn;
    private UiStyle.StyledButton buffBtn;
    private UiStyle.StyledButton debuffBtn;
    private UiStyle.StyledButton helpButton;
    private boolean pendingSearchFocus = false;
    private int leftPos;
    private int topPos;
    public EffectSelectScreen(Screen parent, Consumer<Holder<MobEffect>> onSelect) {
        this(parent, UiStyle.SURVIVAL, onSelect);
    }

    public EffectSelectScreen(Screen parent, UiStyle.Theme theme, Consumer<Holder<MobEffect>> onSelect) {
        super(Component.translatable("gui.ainychaotic.select_effect"));
        this.parent = parent;
        this.theme = theme != null ? theme : UiStyle.SURVIVAL;
        this.onSelect = onSelect;
        this.allEffects = BuiltInRegistries.MOB_EFFECT.holders()
                .filter(h -> !ChaosClockConfig.isVanillaOnly()
                        || "minecraft".equals(h.key().location().getNamespace()))
                .filter(h -> !ChaosClockConfig.isEffectBlacklisted(h.key().location()))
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
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;
        int innerX = leftPos + 10;
        int innerW = PANEL_WIDTH - 20;
        this.helpButton = new UiStyle.StyledButton(leftPos + PANEL_WIDTH - 22, topPos + 4, 16, 16,
                Component.literal("?"), b -> {}, this.theme);
        this.addRenderableWidget(this.helpButton);
        this.searchBox = new UiStyle.StyledEditBox(this.font, innerX, topPos + 30, innerW, 18,
                Component.translatable("gui.ainychaotic.search_effect"), this.theme)
                .setClearOnRightClick(true);
        this.searchBox.setHint(Component.translatableWithFallback("gui.ainychaotic.search_effect_hint", "ex.: Minecraft"));
        this.searchBox.setResponder(q -> rebuildList());
        this.addRenderableWidget(this.searchBox);
        int btnW = (innerW - 6) / 3;
        this.allBtn = new UiStyle.StyledButton(innerX, topPos + 52, btnW, 16,
                Component.translatable("gui.ainychaotic.filter_all"), b -> setFilter(FilterMode.ALL), this.theme);
        this.buffBtn = new UiStyle.StyledButton(innerX + btnW + 3, topPos + 52, btnW, 16,
                Component.translatable("gui.ainychaotic.filter_buffs"), b -> setFilter(FilterMode.BUFF), this.theme);
        this.debuffBtn = new UiStyle.StyledButton(innerX + (btnW + 3) * 2, topPos + 52, btnW, 16,
                Component.translatable("gui.ainychaotic.filter_debuffs"), b -> setFilter(FilterMode.DEBUFF), this.theme);
        this.addRenderableWidget(this.allBtn);
        this.addRenderableWidget(this.buffBtn);
        this.addRenderableWidget(this.debuffBtn);
        int listTop = topPos + 74;
        int listHeight = PANEL_HEIGHT - 108;
        this.effectList = new EffectList(this.minecraft, innerW - 6, listHeight, listTop, 26);
        this.effectList.setX(innerX);
        this.addRenderableWidget(this.effectList);
        this.scrollbar.setBounds(leftPos + PANEL_WIDTH - 14, topPos + 75, PANEL_HEIGHT - 110);
        this.addRenderableWidget(new UiStyle.StyledButton(leftPos + (PANEL_WIDTH - 96) / 2, topPos + PANEL_HEIGHT - 26, 96, 18,
                Component.translatable("gui.ainychaotic.back"), btn -> this.onClose(), this.theme));
        updateFilterButtons();
        rebuildList();
        this.setInitialFocus(this.searchBox);
    }

    private void focusSearchBox() {
        if (this.searchBox != null) {
            this.setFocused(this.searchBox);
            this.searchBox.setFocused(true);
        }
    }

    private void setFilter(FilterMode mode) {
        this.filterMode = mode;
        updateFilterButtons();
        rebuildList();
        this.pendingSearchFocus = true;
        focusSearchBox();
    }

    private void updateFilterButtons() {
        if (allBtn != null) allBtn.setActiveTab(filterMode == FilterMode.ALL);
        if (buffBtn != null) buffBtn.setActiveTab(filterMode == FilterMode.BUFF);
        if (debuffBtn != null) debuffBtn.setActiveTab(filterMode == FilterMode.DEBUFF);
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
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        UiStyle.drawPanel(graphics, leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT, this.theme);
        int innerX = leftPos + 10;
        int innerW = PANEL_WIDTH - 20;
        int listTop = topPos + 74;
        int listHeight = PANEL_HEIGHT - 108;
        graphics.fill(innerX, listTop, innerX + innerW, listTop + listHeight, this.theme.listBg());
        graphics.renderOutline(innerX, listTop, innerW, listHeight, this.theme.listBorder());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Component headerTitle = Component.empty()
                .append(Component.literal("> ").withStyle(s -> s.withColor(this.theme.accent() & 0x00FFFFFF)))
                .append(this.title);
        graphics.drawString(this.font, headerTitle, leftPos + 10, topPos + 8, this.theme.titleColor(), false);
        if (this.effectList != null) {
            this.scrollbar.render(graphics, mouseX, mouseY,
                    this.effectList.getScrollAmount(), this.effectList.getMaxScroll(), this.theme);
        }

        if (this.helpButton != null && this.helpButton.isHovered()) {
            ChatFormatting titleFmt = this.theme == UiStyle.CREATIVE ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
            List<Component> helpTips = List.of(
                    Component.translatableWithFallback("gui.ainychaotic.help_search_title", "Ajuda / Busca")
                            .withStyle(titleFmt, ChatFormatting.BOLD),
                    Component.translatableWithFallback("gui.ainychaotic.help_effect_search_1", "• Busque por nome do efeito, ID ou mod")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_effect_search_2", "• Ex.: Velocidade, minecraft, speed")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_search_clear", "• Clique direito na busca para limpar")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_subscreen_close", "• Pressione %s para voltar",
                                    ModKeyMappings.getCloseKeysLabel())
                            .withStyle(ChatFormatting.GRAY)
            );
            graphics.renderTooltip(this.font, helpTips, Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    @Override
    public void removed() {
        this.scrollbar.stopDragging();
        super.removed();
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
        if (this.effectList != null && this.scrollbar.mouseClicked(
                mouseX, mouseY, button,
                this.effectList.getScrollAmount(),
                this.effectList.getMaxScroll(),
                this.effectList::setScrollAmount)) {
            return true;
        }

        this.pendingSearchFocus = false;
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (this.pendingSearchFocus) {
            this.pendingSearchFocus = false;
            focusSearchBox();
        } else if (!handled && this.searchBox != null && !this.searchBox.isMouseOver(mouseX, mouseY)) {
            this.setFocused(null);
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.effectList != null && this.scrollbar.mouseDragged(
                mouseY, button,
                this.effectList.getMaxScroll(),
                this.effectList::setScrollAmount)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.scrollbar.mouseReleased(button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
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
            return this.width - 8;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.getX() + this.width + 1000;
        }

        @Override
        protected void renderListBackground(GuiGraphics graphics) {}

        @Override
        protected void renderListSeparators(GuiGraphics graphics) {}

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
                    graphics.fill(left, top, left + width, top + height, theme.rowHoverBg());
                    graphics.renderOutline(left, top, width, height, theme.rowHoverBorder());
                } else if (index % 2 == 1) {
                    graphics.fill(left, top, left + width, top + height, 0x0DFFFFFF);
                }

                TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(holder);
                RenderSystem.enableBlend();
                graphics.blit(left + 4, top + 3, 0, 18, 18, sprite);
                int textColor = switch (holder.value().getCategory()) {
                    case BENEFICIAL -> 0x88FF88;
                    case HARMFUL -> 0xFF7777;
                    case NEUTRAL -> 0xDDDDFF;
                };

                int maxTextWidth = width - 34;
                String effectName = trimToWidth(holder.value().getDisplayName().getString(), maxTextWidth);
                if (modLabel != null) {
                    graphics.drawString(font, effectName, left + 28, top + 3, textColor, false);
                    graphics.drawString(font, trimToWidth(modLabel, maxTextWidth), left + 28, top + 13, 0x9999AA, false);
                } else {
                    graphics.drawString(font, effectName, left + 28, top + 8, textColor, false);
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