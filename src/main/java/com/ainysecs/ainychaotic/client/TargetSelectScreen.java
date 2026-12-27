package com.ainysecs.ainychaotic.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import com.ainysecs.ainychaotic.Config;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;

public class TargetSelectScreen extends Screen {
    @FunctionalInterface
    public interface TargetCallback {
        void onSelect(boolean isPlayer, UUID playerUuid, int entityId, String displayName);
    }

    private enum TabMode { PLAYERS, ENTITIES }
    private final Screen parent;
    private final TargetCallback onSelect;
    private final List<PlayerInfo> onlinePlayers;
    private final List<Mob> nearbyEntities;
    private final int crosshairEntityId;
    private TabMode tabMode = TabMode.PLAYERS;
    private EditBox searchBox;
    private Button playersBtn;
    private Button entitiesBtn;
    private TargetList targetList;

    public TargetSelectScreen(Screen parent, TargetCallback onSelect) {
        super(Component.translatable("gui.ainychaotic.select_target"));
        this.parent = parent;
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
            double range = Config.getMaxTargetRange() > 0 ? Math.min(48.0, Config.getMaxTargetRange()) : 48.0;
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

    @Override
    protected void init() {
        int centerX = this.width / 2;
        this.searchBox = new EditBox(this.font, centerX - 105, 22, 210, 18, Component.translatable("gui.ainychaotic.search_target"));
        this.searchBox.setHint(Component.translatable("gui.ainychaotic.search_target"));
        this.searchBox.setResponder(q -> rebuildList());
        this.addRenderableWidget(this.searchBox);

        this.playersBtn = Button.builder(Component.translatable("gui.ainychaotic.tab_players"), b -> setTab(TabMode.PLAYERS))
                .bounds(centerX - 105, 44, 102, 16).build();
        this.entitiesBtn = Button.builder(Component.translatable("gui.ainychaotic.tab_entities"), b -> setTab(TabMode.ENTITIES))
                .bounds(centerX + 3, 44, 102, 16).build();

        this.addRenderableWidget(this.playersBtn);
        this.addRenderableWidget(this.entitiesBtn);

        this.targetList = new TargetList(this.minecraft, this.width, this.height - 100, 64, 26);
        this.addRenderableWidget(this.targetList);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.ainychaotic.back"), btn -> this.onClose())
                .bounds(centerX - 60, this.height - 28, 120, 20)
                .build());

        updateTabButtons();
        rebuildList();
        this.setInitialFocus(this.searchBox);
    }

    private void setTab(TabMode mode) {
        this.tabMode = mode;
        updateTabButtons();
        rebuildList();
    }

    private void updateTabButtons() {
        if (playersBtn != null) playersBtn.active = (tabMode != TabMode.PLAYERS);
        if (entitiesBtn != null) entitiesBtn.active = (tabMode != TabMode.ENTITIES);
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

    private class TargetList extends ObjectSelectionList<TargetList.BaseTargetEntry> {

        public TargetList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        public void clearAll() { this.clearEntries(); }
        public void addPlayerEntry(PlayerInfo info) { this.addEntry(new PlayerEntry(info)); }
        public void addEntityEntry(Mob entity) { this.addEntry(new EntityEntry(entity)); }

        @Override
        public int getRowWidth() {
            return 225;
        }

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
                    graphics.fill(left, top, left + width, top + height, 0x44C026FF);
                }

                PlayerFaceRenderer.draw(graphics, playerInfo.getSkin(), left + 4, top + 2, 18);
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
                graphics.drawString(font, display, left + 28, top + 7, color, false);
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
                if (hovering) {
                    graphics.fill(left, top, left + width, top + height, 0x44C026FF);
                } else if (isCrosshair) {
                    graphics.fill(left, top, left + width, top + height, 0x22E879F9);
                }

                String name = entity.getDisplayName().getString();
                String initial = name.isEmpty() ? "E" : name.substring(0, 1).toUpperCase();
                graphics.fill(left + 4, top + 2, left + 22, top + 20, 0xFF28183A);
                graphics.renderOutline(left + 4, top + 2, 18, 18, isCrosshair ? 0xFFE879F9 : 0xFF6B21A8);
                graphics.drawCenteredString(font, initial, left + 13, top + 7, 0xF0ABFC);

                Minecraft mc = Minecraft.getInstance();
                boolean isAlly = mc.player != null && ChaosClockItem.isAlly(mc.player, entity);
                int dist = mc.player != null ? Math.round(mc.player.distanceTo(entity)) : 0;
                String label = name;
                if (isCrosshair) label += " " + Component.translatable("gui.ainychaotic.crosshair_tag").getString();
                if (isAlly) label += " " + Component.translatable("gui.ainychaotic.ally_tag").getString();
                int color = isAlly ? 0x66FF99 : (isCrosshair ? 0xF0ABFC : 0xFFFFFF);
                graphics.drawString(font, label, left + 28, top + 7, color, false);
                graphics.drawString(font, dist + "m", left + width - 26, top + 7, 0xAAAAAA, false);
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