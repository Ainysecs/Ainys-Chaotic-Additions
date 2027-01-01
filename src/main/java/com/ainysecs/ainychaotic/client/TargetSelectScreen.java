package com.ainysecs.ainychaotic.client;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;

public class TargetSelectScreen extends Screen {
    private static final int PANEL_WIDTH = 248;
    private static final int PANEL_HEIGHT = 216;

    @FunctionalInterface
    public interface TargetCallback {
        void onSelect(boolean isPlayer, UUID playerUuid, int entityId, String displayName);
    }

    private enum TabMode { PLAYERS, ENTITIES }
    private final Screen parent;
    private final UiStyle.Theme theme;
    private final TargetCallback onSelect;
    private final List<PlayerInfo> onlinePlayers;
    private final List<Mob> nearbyEntities;
    private final int crosshairEntityId;
    private final UiStyle.Scrollbar scrollbar = new UiStyle.Scrollbar();
    private TabMode tabMode = TabMode.PLAYERS;
    private UiStyle.StyledEditBox searchBox;
    private UiStyle.StyledButton playersBtn;
    private UiStyle.StyledButton entitiesBtn;
    private UiStyle.StyledButton helpButton;
    private TargetList targetList;
    private boolean pendingSearchFocus = false;
    private int leftPos;
    private int topPos;
    public TargetSelectScreen(Screen parent, TargetCallback onSelect) {
        this(parent, UiStyle.SURVIVAL, onSelect);
    }

    public TargetSelectScreen(Screen parent, UiStyle.Theme theme, TargetCallback onSelect) {
        super(Component.translatable("gui.ainychaotic.select_target"));
        this.parent = parent;
        this.theme = theme != null ? theme : UiStyle.SURVIVAL;
        this.onSelect = onSelect;
        Minecraft mc = Minecraft.getInstance();
        Entity picked = mc.crosshairPickEntity;
        if (picked instanceof PartEntity<?> part) {
            picked = part.getParent();
        }
        this.crosshairEntityId = (picked instanceof Mob mob && mob.isAlive() && !mob.isSpectator()) ? mob.getId() : -1;
        if (mc.getConnection() != null) {
            this.onlinePlayers = new ArrayList<>(mc.getConnection().getOnlinePlayers());
            this.onlinePlayers.sort(Comparator.comparing(p -> p.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        } else {
            this.onlinePlayers = List.of();
        }

        if (mc.level != null && mc.player != null) {
            int maxRange = ChaosClockConfig.getMaxTargetRange();
            double range = maxRange > 0 ? Math.min(48.0, maxRange) : 48.0;
            this.nearbyEntities = new ArrayList<>(mc.level.getEntitiesOfClass(
                    Mob.class,
                    mc.player.getBoundingBox().inflate(range),
                    e -> e.isAlive() && !e.isSpectator()
            ));
            this.nearbyEntities.sort(Comparator
                    .comparing((Mob e) -> e.getId() != crosshairEntityId)
                    .thenComparingDouble(e -> e.distanceToSqr(mc.player)));
            if (this.crosshairEntityId != -1) {
                this.tabMode = TabMode.ENTITIES;
            }
        } else {
            this.nearbyEntities = List.of();
        }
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
                Component.translatable("gui.ainychaotic.search_target"), this.theme)
                .setClearOnRightClick(true);
        this.searchBox.setHint(Component.translatableWithFallback("gui.ainychaotic.search_target_hint", "ex.: Steve, Zumbi"));
        this.searchBox.setResponder(q -> rebuildList());
        this.addRenderableWidget(this.searchBox);
        int btnW = (innerW - 4) / 2;
        this.playersBtn = new UiStyle.StyledButton(innerX, topPos + 52, btnW, 16,
                Component.translatable("gui.ainychaotic.tab_players"), b -> setTab(TabMode.PLAYERS), this.theme);
        this.entitiesBtn = new UiStyle.StyledButton(innerX + btnW + 4, topPos + 52, btnW, 16,
                Component.translatable("gui.ainychaotic.tab_entities"), b -> setTab(TabMode.ENTITIES), this.theme);
        this.addRenderableWidget(this.playersBtn);
        this.addRenderableWidget(this.entitiesBtn);
        int listTop = topPos + 74;
        int listHeight = PANEL_HEIGHT - 108;
        this.targetList = new TargetList(this.minecraft, innerW - 6, listHeight, listTop, 26);
        this.targetList.setX(innerX);
        this.addRenderableWidget(this.targetList);
        this.scrollbar.setBounds(leftPos + PANEL_WIDTH - 14, topPos + 75, PANEL_HEIGHT - 110);
        this.addRenderableWidget(new UiStyle.StyledButton(leftPos + (PANEL_WIDTH - 96) / 2, topPos + PANEL_HEIGHT - 26, 96, 18,
                Component.translatable("gui.ainychaotic.back"), btn -> this.onClose(), this.theme));
        updateTabButtons();
        rebuildList();
        this.setInitialFocus(this.searchBox);
    }

    private void focusSearchBox() {
        if (this.searchBox != null) {
            this.setFocused(this.searchBox);
            this.searchBox.setFocused(true);
        }
    }

    private void setTab(TabMode mode) {
        this.tabMode = mode;
        updateTabButtons();
        rebuildList();
        this.pendingSearchFocus = true;
        focusSearchBox();
    }

    private void updateTabButtons() {
        if (playersBtn != null) playersBtn.setActiveTab(tabMode == TabMode.PLAYERS);
        if (entitiesBtn != null) entitiesBtn.setActiveTab(tabMode == TabMode.ENTITIES);
    }

    private void rebuildList() {
        if (this.targetList == null) return;
        String filter = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        this.targetList.clearAll();

        if (tabMode == TabMode.PLAYERS) {
            for (PlayerInfo info : onlinePlayers) {
                if (filter.isEmpty() || info.getProfile().getName().toLowerCase(Locale.ROOT).contains(filter)) {
                    this.targetList.addPlayerEntry(info);
                }
            }
        } else {
            for (Mob entity : nearbyEntities) {
                String name = entity.getDisplayName().getString().toLowerCase(Locale.ROOT);
                String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().toLowerCase(Locale.ROOT);
                if (filter.isEmpty() || name.contains(filter) || typeId.contains(filter)) {
                    this.targetList.addEntityEntry(entity);
                }
            }
        }
        this.targetList.setScrollAmount(0);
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

        if (this.targetList != null) {
            this.scrollbar.render(graphics, mouseX, mouseY,
                    this.targetList.getScrollAmount(), this.targetList.getMaxScroll(), this.theme);
        }

        if (this.helpButton != null && this.helpButton.isHovered()) {
            ChatFormatting titleFmt = this.theme == UiStyle.CREATIVE ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
            List<Component> helpTips = List.of(
                    Component.translatableWithFallback("gui.ainychaotic.help_search_title", "Ajuda / Busca")
                            .withStyle(titleFmt, ChatFormatting.BOLD),
                    Component.translatableWithFallback("gui.ainychaotic.help_target_search_1", "• Busque por nick, nome da entidade ou ID")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_target_search_2", "• Ex.: Steve, Zumbi, minecraft:zombie")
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
        if (this.targetList != null && this.scrollbar.mouseClicked(
                mouseX, mouseY, button,
                this.targetList.getScrollAmount(),
                this.targetList.getMaxScroll(),
                this.targetList::setScrollAmount)) {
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
        if (this.targetList != null && this.scrollbar.mouseDragged(
                mouseY, button,
                this.targetList.getMaxScroll(),
                this.targetList::setScrollAmount)) {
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

    private class TargetList extends ObjectSelectionList<TargetList.BaseTargetEntry> {
        public TargetList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        public void clearAll() { this.clearEntries(); }
        public void addPlayerEntry(PlayerInfo info) { this.addEntry(new PlayerEntry(info)); }
        public void addEntityEntry(Mob entity) { this.addEntry(new EntityEntry(entity)); }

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

        private abstract class BaseTargetEntry extends ObjectSelectionList.Entry<BaseTargetEntry> {}

        private class PlayerEntry extends BaseTargetEntry {
            private final PlayerInfo playerInfo;

            public PlayerEntry(PlayerInfo playerInfo) {
                this.playerInfo = playerInfo;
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

                PlayerFaceRenderer.draw(graphics, playerInfo.getSkin(), left + 4, top + 3, 18);
                Minecraft mc = Minecraft.getInstance();
                String name = playerInfo.getProfile().getName();
                boolean isSelf = mc.player != null && playerInfo.getProfile().getId().equals(mc.player.getUUID());
                boolean isAlly = false;
                if (!isSelf && mc.level != null && mc.player != null) {
                    Player p = mc.level.getPlayerByUUID(playerInfo.getProfile().getId());
                    if (p != null) isAlly = ChaosClockItem.isAlly(mc.player, p);
                }

                Component display = isSelf
                        ? Component.translatable("gui.ainychaotic.you_suffix", name)
                        : (isAlly ? Component.literal(name + " ").append(Component.translatable("gui.ainychaotic.ally_tag"))
                                : Component.literal(name));

                int color = isSelf ? 0x55FFFF : (isAlly ? 0x66FF99 : 0xFFFFFF);
                graphics.drawString(font, display, left + 28, top + 8, color, false);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0) {
                    onSelect.onSelect(true, playerInfo.getProfile().getId(), -1, playerInfo.getProfile().getName());
                    Minecraft.getInstance().setScreen(parent);
                    return true;
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return Component.literal(playerInfo.getProfile().getName());
            }
        }

        private class EntityEntry extends BaseTargetEntry {
            private final Mob entity;

            public EntityEntry(Mob entity) {
                this.entity = entity;
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                               int mouseX, int mouseY, boolean hovering, float partialTick) {
                boolean isCrosshair = entity.getId() == crosshairEntityId;
                int crosshairFill = (theme.titleColor() & 0x00FFFFFF) | 0x22000000;

                if (hovering) {
                    graphics.fill(left, top, left + width, top + height, theme.rowHoverBg());
                    graphics.renderOutline(left, top, width, height, theme.rowHoverBorder());
                } else if (isCrosshair) {
                    graphics.fill(left, top, left + width, top + height, crosshairFill);
                } else if (index % 2 == 1) {
                    graphics.fill(left, top, left + width, top + height, 0x0DFFFFFF);
                }

                ItemStack egg = UiStyle.getSpawnEgg(entity.getType());
                if (!egg.isEmpty()) {
                    graphics.renderItem(egg, left + 5, top + 4);
                } else {
                    String name = entity.getDisplayName().getString();
                    String initial = name.isEmpty() ? "E" : name.substring(0, 1).toUpperCase();
                    int fallbackColor = isCrosshair
                            ? theme.titleColor()
                            : UiStyle.getCategoryAccentColor(entity.getType().getCategory());
                    graphics.fill(left + 4, top + 3, left + 22, top + 21, theme.btnBg());
                    graphics.renderOutline(left + 4, top + 3, 18, 18, fallbackColor);
                    graphics.drawCenteredString(font, initial, left + 13, top + 8, fallbackColor);
                }

                Minecraft mc = Minecraft.getInstance();
                boolean isAlly = mc.player != null && ChaosClockItem.isAlly(mc.player, entity);
                int dist = mc.player != null ? Math.round(mc.player.distanceTo(entity)) : 0;
                String distText = dist + "m";
                int distW = font.width(distText);
                String label = entity.getDisplayName().getString();
                if (isCrosshair) label += " " + Component.translatable("gui.ainychaotic.crosshair_tag").getString();
                if (isAlly) label += " " + Component.translatable("gui.ainychaotic.ally_tag").getString();
                int maxLabelW = width - 36 - distW;
                int color = isAlly ? 0x66FF99 : (isCrosshair ? theme.titleColor() : 0xFFFFFF);
                graphics.drawString(font, trimToWidth(label, maxLabelW), left + 28, top + 8, color, false);
                graphics.drawString(font, distText, left + width - distW - 4, top + 8, 0xAAAAAA, false);
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                if (button == 0) {
                    onSelect.onSelect(false, Util.NIL_UUID, entity.getId(), entity.getDisplayName().getString());
                    Minecraft.getInstance().setScreen(parent);
                    return true;
                }
                return false;
            }

            @Override
            public Component getNarration() {
                return entity.getDisplayName();
            }
        }
    }
}