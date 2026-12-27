package com.ainysecs.ainychaotic.client;

import com.ainysecs.ainychaotic.Config;
import com.ainysecs.ainychaotic.compat.CuriosCompat;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.network.ApplyEffectPayload;
import com.ainysecs.ainychaotic.registry.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class ChaosClockScreen extends Screen {
    private static final int PANEL_WIDTH = 248;
    private static final int PANEL_HEIGHT = 188;
    private static Holder<MobEffect> savedEffect = null;
    private static boolean savedIsPlayerTarget = true;
    private static UUID savedTargetPlayerUuid = null;
    private static int savedTargetEntityId = -1;
    private static String savedTargetName = null;
    private static String savedLevelText = "1";
    private static String savedDurationText = "15";
    private Holder<MobEffect> selectedEffect;
    private boolean isPlayerTarget;
    private UUID selectedTargetPlayerUuid;
    private int selectedTargetEntityId;
    private String selectedTargetName;
    private String levelText;
    private String durationText;
    private EditBox levelBox;
    private EditBox durationBox;
    private StepButton decLevelBtn;
    private StepButton incLevelBtn;
    private StepButton decDurationBtn;
    private StepButton incDurationBtn;
    private Button applyButton;
    private int leftPos;
    private int topPos;

    public static void clearSavedState() {
        savedEffect = null;
        savedIsPlayerTarget = true;
        savedTargetPlayerUuid = null;
        savedTargetEntityId = -1;
        savedTargetName = null;
        savedLevelText = "1";
        savedDurationText = "15";
    }

    public ChaosClockScreen() {
        super(Component.translatable("item.ainychaotic.chaos_clock"));
        this.selectedEffect = savedEffect;
        this.levelText = savedLevelText;
        this.durationText = savedDurationText;

        Minecraft mc = Minecraft.getInstance();
        if (!savedIsPlayerTarget && mc.level != null) {
            Entity ent = mc.level.getEntity(savedTargetEntityId);
            if (ent instanceof LivingEntity living && living.isAlive()) {
                this.isPlayerTarget = false;
                this.selectedTargetEntityId = savedTargetEntityId;
                this.selectedTargetPlayerUuid = Util.NIL_UUID;
                this.selectedTargetName = living.getDisplayName().getString();
                return;
            }
        }

        if (savedIsPlayerTarget && savedTargetPlayerUuid != null && mc.getConnection() != null
                && mc.getConnection().getPlayerInfo(savedTargetPlayerUuid) != null) {
            this.isPlayerTarget = true;
            this.selectedTargetPlayerUuid = savedTargetPlayerUuid;
            this.selectedTargetEntityId = -1;
            this.selectedTargetName = savedTargetName;
        } else if (mc.player != null) {
            this.isPlayerTarget = true;
            this.selectedTargetPlayerUuid = mc.player.getUUID();
            this.selectedTargetEntityId = -1;
            this.selectedTargetName = mc.player.getGameProfile().getName();
        } else {
            this.isPlayerTarget = true;
            this.selectedTargetPlayerUuid = Util.NIL_UUID;
            this.selectedTargetEntityId = -1;
            this.selectedTargetName = Component.translatable("gui.ainychaotic.you").getString();
        }
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;
        this.addRenderableWidget(new SlotButton(
                leftPos + 20, topPos + 30, 46, 46,
                () -> Minecraft.getInstance().setScreen(new EffectSelectScreen(this, effect -> {
                    this.selectedEffect = effect;
                    savedEffect = effect;
                })),
                (graphics, btn) -> {
                    if (selectedEffect != null) {
                        TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(selectedEffect);
                        RenderSystem.enableBlend();
                        graphics.blit(btn.getX() + 10, btn.getY() + 10, 0, 26, 26, sprite);
                    } else {
                        graphics.drawCenteredString(this.font, "?", btn.getX() + 23, btn.getY() + 19, 0xAAAAAA);
                    }
                }
        ));

        this.addRenderableWidget(new SlotButton(
                leftPos + 110, topPos + 30, 46, 46,
                () -> Minecraft.getInstance().setScreen(new TargetSelectScreen(this, (isPlayer, uuid, entityId, name) -> {
                    this.isPlayerTarget = isPlayer;
                    this.selectedTargetPlayerUuid = uuid;
                    this.selectedTargetEntityId = entityId;
                    this.selectedTargetName = name;
                    savedIsPlayerTarget = isPlayer;
                    savedTargetPlayerUuid = uuid;
                    savedTargetEntityId = entityId;
                    savedTargetName = name;
                })),
                (graphics, btn) -> {
                    if (isPlayerTarget) {
                        PlayerInfo info = getTargetPlayerInfo();
                        if (info != null) {
                            PlayerFaceRenderer.draw(graphics, info.getSkin(), btn.getX() + 10, btn.getY() + 10, 26);
                        } else {
                            graphics.drawCenteredString(this.font, "?", btn.getX() + 23, btn.getY() + 19, 0xAAAAAA);
                        }
                    } else {
                        graphics.fill(btn.getX() + 9, btn.getY() + 9, btn.getX() + 37, btn.getY() + 37, 0xFF28183A);
                        graphics.renderOutline(btn.getX() + 9, btn.getY() + 9, 28, 28, 0xFFE879F9);
                        String initial = (selectedTargetName != null && !selectedTargetName.isEmpty())
                                ? selectedTargetName.substring(0, 1).toUpperCase()
                                : "E";
                        graphics.drawCenteredString(this.font, initial, btn.getX() + 23, btn.getY() + 19, 0xF0ABFC);
                    }
                }
        ));

        this.decLevelBtn = new StepButton(leftPos + 74, topPos + 98, 16, 16, Component.literal("-"), -1, -10, this::adjustLevel);
        this.addRenderableWidget(this.decLevelBtn);
        this.levelBox = new EditBox(this.font, leftPos + 92, topPos + 98, 46, 16, Component.translatable("gui.ainychaotic.level"));
        this.levelBox.setFilter(s -> s.matches("\\d*"));
        this.levelBox.setMaxLength(3);
        this.levelBox.setValue(this.levelText);
        this.levelBox.setResponder(val -> {
            this.levelText = val;
            savedLevelText = val;
        });
        this.addRenderableWidget(this.levelBox);
        this.incLevelBtn = new StepButton(leftPos + 140, topPos + 98, 16, 16, Component.literal("+"), 1, 10, this::adjustLevel);
        this.addRenderableWidget(this.incLevelBtn);

        this.decDurationBtn = new StepButton(leftPos + 74, topPos + 120, 16, 16, Component.literal("-"), -1, -10, this::adjustDuration);
        this.addRenderableWidget(this.decDurationBtn);
        this.durationBox = new EditBox(this.font, leftPos + 92, topPos + 120, 46, 16, Component.translatable("gui.ainychaotic.duration"));
        this.durationBox.setFilter(s -> s.matches("\\d*"));
        this.durationBox.setMaxLength(4);
        this.durationBox.setValue(this.durationText);
        this.durationBox.setResponder(val -> {
            this.durationText = val;
            savedDurationText = val;
        });
        this.addRenderableWidget(this.durationBox);
        this.incDurationBtn = new StepButton(leftPos + 140, topPos + 120, 16, 16, Component.literal("+"), 1, 10, this::adjustDuration);
        this.addRenderableWidget(this.incDurationBtn);

        this.applyButton = Button.builder(Component.translatable("gui.ainychaotic.apply"), btn -> applyEffect())
                .bounds(leftPos + 20, topPos + 152, 136, 22)
                .build();
        this.addRenderableWidget(this.applyButton);
        updateWidgetsState();
    }

    private void adjustLevel(int delta) {
        int next = Math.clamp(parsePositiveInt(levelText, 1) + delta, 1, Config.getMaxEffectLevel());
        this.levelText = String.valueOf(next);
        savedLevelText = this.levelText;
        if (this.levelBox != null) this.levelBox.setValue(this.levelText);
    }

    private void adjustDuration(int delta) {
        int next = Math.clamp(parsePositiveInt(durationText, 15) + delta, 1, Config.getMaxEffectDuration());
        this.durationText = String.valueOf(next);
        savedDurationText = this.durationText;
        if (this.durationBox != null) this.durationBox.setValue(this.durationText);
    }

    private void applyEffect() {
        if (selectedEffect == null) return;
        var keyOpt = selectedEffect.unwrapKey();
        if (keyOpt.isEmpty()) return;

        int level = Math.clamp(parsePositiveInt(levelText, 1), 1, Config.getMaxEffectLevel());
        int duration = Math.clamp(parsePositiveInt(durationText, 1), 1, Config.getMaxEffectDuration());

        PacketDistributor.sendToServer(new ApplyEffectPayload(
                keyOpt.get().location(),
                isPlayerTarget,
                isPlayerTarget && selectedTargetPlayerUuid != null ? selectedTargetPlayerUuid : Util.NIL_UUID,
                isPlayerTarget ? -1 : selectedTargetEntityId,
                level,
                duration
        ));

        this.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (getActiveClock().isEmpty()) {
            this.onClose();
            return;
        }
        if (decLevelBtn != null) decLevelBtn.tickHold();
        if (incLevelBtn != null) incLevelBtn.tickHold();
        if (decDurationBtn != null) decDurationBtn.tickHold();
        if (incDurationBtn != null) incDurationBtn.tickHold();
        updateWidgetsState();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        stopStepButtons();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void removed() {
        stopStepButtons();
        super.removed();
    }

    private void stopStepButtons() {
        if (decLevelBtn != null) decLevelBtn.stopHolding();
        if (incLevelBtn != null) incLevelBtn.stopHolding();
        if (decDurationBtn != null) decDurationBtn.stopHolding();
        if (incDurationBtn != null) incDurationBtn.stopHolding();
    }

    private long now() {
        return ChaosClockItem.clientGameTimeSupplier.getAsLong();
    }

    private void updateWidgetsState() {
        if (applyButton == null) return;

        boolean isInstant = selectedEffect != null && selectedEffect.value().isInstantenous();
        if (durationBox != null) {
            durationBox.active = !isInstant;
            durationBox.setEditable(!isInstant);
        }
        if (decDurationBtn != null) decDurationBtn.active = !isInstant;
        if (incDurationBtn != null) incDurationBtn.active = !isInstant;

        ItemStack clock = getActiveClock();
        if (clock.isEmpty() || selectedEffect == null) {
            applyButton.active = false;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply"));
            return;
        }

        if (ChaosClockItem.isCreativeClock(clock)) {
            applyButton.active = true;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply").withStyle(ChatFormatting.AQUA));
            return;
        }

        long t = now();
        ClockBattery battery = ChaosClockItem.getBattery(clock);
        int charge = battery.getEffectiveCharge(t);
        int heat = battery.getEffectiveOverheat(t);
        int chaos = battery.getEffectiveInstability(t);
        boolean overclocked = battery.isOverclocked(t);

        int max = Config.getMaxBattery();
        int cost = getCurrentCost(chaos);

        if (cost > max) {
            applyButton.active = false;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.cost_too_high").withStyle(ChatFormatting.RED));
            return;
        }

        applyButton.active = true;
        int remaining = charge - cost;

        if (remaining <= 0 || (ChaosClockItem.isInRedZone(remaining) && heat + 1 >= Config.getMaxOverheatUses())) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_explode").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        } else if (ChaosClockItem.isInRedZone(remaining)) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_burn").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (overclocked) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_chaos", chaos).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply").withStyle(ChatFormatting.GREEN));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        ItemStack clock = getActiveClock();
        boolean isCreative = ChaosClockItem.isCreativeClock(clock);
        ClockBattery battery = (clock.isEmpty() || isCreative) ? ClockBattery.full() : ChaosClockItem.getBattery(clock);
        long t = now();
        boolean pulse = (System.currentTimeMillis() / 280) % 2 == 0;
        int borderColor = 0xFF7E22CE;
        if (isCreative) {
            borderColor = 0xFF00E5FF;
        } else if (battery.getEffectiveOverheat(t) > 0) {
            borderColor = pulse ? 0xFFFF2222 : 0xFFFF7700;
        } else if (battery.isOverclocked(t)) {
            borderColor = pulse ? 0xFFD946EF : 0xFFFF1E56;
        }
        graphics.fill(leftPos - 2, topPos - 2, leftPos + PANEL_WIDTH + 2, topPos + PANEL_HEIGHT + 2, 0xCC09090D);
        graphics.fill(leftPos, topPos, leftPos + PANEL_WIDTH, topPos + PANEL_HEIGHT, 0xF215151E);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + PANEL_WIDTH - 1, topPos + 23, 0xFF1F162B);
        graphics.fill(leftPos + 1, topPos + 23, leftPos + PANEL_WIDTH - 1, topPos + 24, borderColor);
        graphics.renderOutline(leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT, borderColor);
        drawBatteryBar(graphics, battery, t, pulse, isCreative);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ItemStack clock = getActiveClock();
        boolean isCreative = ChaosClockItem.isCreativeClock(clock);
        ClockBattery battery = (clock.isEmpty() || isCreative) ? ClockBattery.full() : ChaosClockItem.getBattery(clock);
        long t = now();
        int charge = battery.getEffectiveCharge(t);
        int heat = isCreative ? 0 : battery.getEffectiveOverheat(t);
        int chaos = isCreative ? 0 : battery.getEffectiveInstability(t);
        boolean overclocked = !isCreative && battery.isOverclocked(t);

        Component titleComp;
        if (overclocked) {
            titleComp = Component.empty()
                    .append(Component.literal("!").withStyle(ChatFormatting.RED, ChatFormatting.OBFUSCATED))
                    .append(Component.literal(" OVERCLOCK ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                    .append(Component.literal("[" + chaos + "% | " + ChaosClockItem.formatTime(battery.getOverclockRemainingSeconds(t)) + "]")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                    .append(Component.literal("!").withStyle(ChatFormatting.RED, ChatFormatting.OBFUSCATED));
        } else if (!clock.isEmpty()) {
            titleComp = clock.getHoverName();
        } else {
            titleComp = Component.translatable("item.ainychaotic.chaos_clock")
                    .withStyle(s -> s.withColor(0xFF1E56).withBold(true));
        }
        graphics.drawString(this.font, titleComp, leftPos + 10, topPos + 8, 0xFFFFFF, false);
        String effectName = selectedEffect != null
                ? trimName(selectedEffect.value().getDisplayName().getString(), 14)
                : Component.translatable("gui.ainychaotic.effect").getString();
        String targetName = trimName(selectedTargetName, 14);
        graphics.drawCenteredString(this.font, effectName, leftPos + 43, topPos + 80, 0xE5E5E5);
        graphics.drawCenteredString(this.font, targetName, leftPos + 133, topPos + 80, isPlayerTarget ? 0xE5E5E5 : 0xF0ABFC);
        graphics.drawString(this.font, Component.translatable("gui.ainychaotic.level"), leftPos + 20, topPos + 102, 0xCCCCCC, false);
        boolean isInstant = selectedEffect != null && selectedEffect.value().isInstantenous();
        graphics.drawString(this.font,
                Component.translatable(isInstant ? "gui.ainychaotic.instant" : "gui.ainychaotic.duration"),
                leftPos + 20, topPos + 124, isInstant ? 0x777777 : 0xCCCCCC, false);
        if (heat > 0) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("gui.ainychaotic.heat_status", heat, Config.getMaxOverheatUses()),
                    leftPos + 88, topPos + 140, 0xFF5533);
        }
        int max = Math.max(1, Config.getMaxBattery());
        int pct = Math.round((charge * 100.0f) / max);
        if (isCreative) {
            graphics.drawCenteredString(this.font, "∞", leftPos + 206, topPos + 164, 0x00E5FF);
        } else {
            int pctColor = ChaosClockItem.isInRedZone(charge) ? 0xFF3B3B : (overclocked ? 0xE879F9 : 0x39FF14);
            graphics.drawCenteredString(this.font, pct + "%", leftPos + 206, topPos + 164, pctColor);
            if (selectedEffect != null) {
                int cost = getCurrentCost(chaos);
                int remaining = charge - cost;
                int costColor = remaining <= 0 ? 0xFF2B2B
                        : (ChaosClockItem.isInRedZone(remaining) ? 0xFFAA00 : 0xCCCCCC);
                graphics.drawCenteredString(this.font, "-" + cost, leftPos + 206, topPos + 30, costColor);
            }
        }
        int barX = leftPos + 188;
        int barY = topPos + 42;
        if (mouseX >= barX - 2 && mouseX <= barX + 38 && mouseY >= barY - 2 && mouseY <= barY + 116) {
            List<Component> tips = new ArrayList<>();
            if (isCreative) {
                tips.add(Component.translatable("tooltip.ainychaotic.creative_battery")
                        .withStyle(ChatFormatting.AQUA));
                tips.add(Component.translatable("tooltip.ainychaotic.creative_no_penalties")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                tips.add(Component.translatable("tooltip.ainychaotic.battery", pct, charge, max)
                        .withStyle(ChatFormatting.GREEN));
                int ratePct = Math.round(battery.getRechargeMultiplier(t) * 100.0f);
                tips.add(Component.translatable("gui.ainychaotic.tip_recharge_rate", ratePct)
                        .withStyle(ratePct < 50 ? ChatFormatting.RED : ChatFormatting.YELLOW));
                tips.add(Component.translatable("gui.ainychaotic.tip_red_zone", Config.getRedZonePercent(), ChaosClockItem.getRedZoneCharge())
                        .withStyle(ChatFormatting.RED));
                if (selectedEffect != null) {
                    int cost = getCurrentCost(chaos);
                    tips.add(Component.translatable(
                                    overclocked ? "gui.ainychaotic.tip_cost_discount" : "gui.ainychaotic.tip_cost", cost)
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                if (heat > 0) {
                    tips.add(Component.translatable("gui.ainychaotic.tip_heat", heat, Config.getMaxOverheatUses())
                            .withStyle(ChatFormatting.GOLD));
                }
                if (overclocked) {
                    tips.add(Component.translatable("gui.ainychaotic.tip_overclock",
                                    chaos, ChaosClockItem.formatTime(battery.getOverclockRemainingSeconds(t)))
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
            graphics.renderTooltip(this.font, tips, Optional.empty(), mouseX, mouseY);
        }
    }

    private void drawBatteryBar(GuiGraphics graphics, ClockBattery battery, long t, boolean pulse, boolean isCreative) {
        int barX = leftPos + 188;
        int barY = topPos + 42;
        int barW = 36;
        int barH = 114;

        graphics.fill(barX + 10, barY - 5, barX + barW - 10, barY - 2, 0xFF4A4A5A);
        graphics.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xFF3A3A48);
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF0C0C12);

        if (isCreative) {
            graphics.fill(barX + 2, barY, barX + barW - 2, barY + barH, 0xFF00D4FF);
            for (int i = 1; i < 10; i++) {
                int segY = barY + (barH * i) / 10;
                graphics.fill(barX + 2, segY, barX + barW - 2, segY + 1, 0x44000000);
            }
            return;
        }

        int redZoneH = Math.round(barH * (Config.getRedZonePercent() / 100.0f));
        int redLineY = barY + (barH - redZoneH);
        graphics.fill(barX, redLineY, barX + barW, barY + barH, 0x33FF1111);

        int max = Math.max(1, Config.getMaxBattery());
        int charge = battery.getEffectiveCharge(t);
        int chaos = battery.getEffectiveInstability(t);
        float chargeRatio = Math.clamp((float) charge / max, 0.0f, 1.0f);
        int fillH = Math.round(barH * chargeRatio);
        int fillTop = barY + (barH - fillH);

        int barColor;
        if (ChaosClockItem.isInRedZone(charge)) {
            barColor = pulse ? 0xFFFF3333 : 0xFFCC1111;
        } else if (battery.isOverclocked(t)) {
            barColor = 0xFFD946EF;
        } else {
            barColor = chargeRatio > 0.5f ? 0xFF39FF14 : 0xFFFFD000;
        }

        if (fillH > 0) {
            graphics.fill(barX + 2, fillTop, barX + barW - 2, barY + barH, barColor);
        }

        if (selectedEffect != null && fillH > 0) {
            int cost = getCurrentCost(chaos);
            float costRatio = Math.clamp((float) cost / max, 0.0f, chargeRatio);
            int costH = Math.round(barH * costRatio);
            int remaining = charge - cost;
            int previewColor = remaining <= 0
                    ? (pulse ? 0xEEFF0000 : 0xAAFF4444)
                    : (ChaosClockItem.isInRedZone(remaining) ? 0xCCFF6600 : 0xBBFF1E56);
            if (costH > 0) {
                graphics.fill(barX + 2, fillTop, barX + barW - 2, fillTop + costH, previewColor);
            }
        }

        for (int i = 1; i < 10; i++) {
            int segY = barY + (barH * i) / 10;
            graphics.fill(barX + 2, segY, barX + barW - 2, segY + 1, 0x55000000);
        }

        graphics.fill(barX - 2, redLineY, barX + barW + 2, redLineY + 1, 0xFFFF2222);
    }

    private int getCurrentCost(int chaos) {
        if (selectedEffect == null) return 0;
        return ChaosClockItem.calculateCost(
                selectedEffect.value(),
                Math.clamp(parsePositiveInt(levelText, 1), 1, Config.getMaxEffectLevel()),
                Math.clamp(parsePositiveInt(durationText, 1), 1, Config.getMaxEffectDuration()),
                chaos
        );
    }

    private int parsePositiveInt(String text, int fallback) {
        if (text == null || text.isBlank()) return fallback;
        try {
            return Math.max(1, Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String trimName(String name, int maxChars) {
        if (name == null) return "";
        return name.length() > maxChars ? name.substring(0, maxChars - 1) + "…" : name;
    }

    private ItemStack getActiveClock() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return ItemStack.EMPTY;
        return CuriosCompat.findFirstUsable(
                mc.player,
                false,
                ModItems.CREATIVE_CHAOS_CLOCK.get(),
                ModItems.CHAOS_CLOCK.get()
        ).orElse(ItemStack.EMPTY);
    }

    private PlayerInfo getTargetPlayerInfo() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || selectedTargetPlayerUuid == null) return null;
        return mc.getConnection().getPlayerInfo(selectedTargetPlayerUuid);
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

        if (ModKeyMappings.isCloseScreenKey(keyCode, scanCode)) {
            boolean typingInBox = (levelBox != null && levelBox.canConsumeInput())
                    || (durationBox != null && durationBox.canConsumeInput());
            boolean isDigitKey = (keyCode >= GLFW.GLFW_KEY_0 && keyCode <= GLFW.GLFW_KEY_9)
                    || (keyCode >= GLFW.GLFW_KEY_KP_0 && keyCode <= GLFW.GLFW_KEY_KP_9);

            if (!typingInBox || !isDigitKey) {
                this.onClose();
                return true;
            }
        }

        return false;
    }

    private static class StepButton extends Button {
        private static final int HOLD_DELAY_TICKS = 7;
        private static final int HOLD_REPEAT_TICKS = 2;

        private final int leftStep;
        private final int rightStep;
        private final IntConsumer onStep;
        private int heldButton = -1;
        private int holdTicks = 0;

        public StepButton(int x, int y, int w, int h, Component label, int leftStep, int rightStep, IntConsumer onStep) {
            super(x, y, w, h, label, b -> onStep.accept(leftStep), Supplier::get);
            this.leftStep = leftStep;
            this.rightStep = rightStep;
            this.onStep = onStep;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!this.active || !this.visible) {
                return false;
            }
            if ((button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                    && this.isMouseOver(mouseX, mouseY)) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                applyStep(button);
                this.heldButton = button;
                this.holdTicks = 0;
                return true;
            }
            return false;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (this.heldButton == button) {
                stopHolding();
                return true;
            }
            return false;
        }

        public void stopHolding() {
            this.heldButton = -1;
            this.holdTicks = 0;
        }

        public void tickHold() {
            if (this.heldButton == -1) {
                return;
            }
            if (!this.active || !this.visible) {
                stopHolding();
                return;
            }
            long window = Minecraft.getInstance().getWindow().getWindow();
            if (GLFW.glfwGetMouseButton(window, this.heldButton) != GLFW.GLFW_PRESS) {
                stopHolding();
                return;
            }
            if (!this.isHovered()) {
                return;
            }
            this.holdTicks++;
            if (this.holdTicks >= HOLD_DELAY_TICKS
                    && (this.holdTicks - HOLD_DELAY_TICKS) % HOLD_REPEAT_TICKS == 0) {
                applyStep(this.heldButton);
            }
        }

        private void applyStep(int button) {
            this.onStep.accept(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? this.rightStep : this.leftStep);
        }
    }

    private static class SlotButton extends AbstractButton {
        private final Runnable onPressAction;
        private final BiConsumer<GuiGraphics, SlotButton> iconRenderer;

        public SlotButton(int x, int y, int w, int h, Runnable onPressAction, BiConsumer<GuiGraphics, SlotButton> iconRenderer) {
            super(x, y, w, h, Component.empty());
            this.onPressAction = onPressAction;
            this.iconRenderer = iconRenderer;
        }

        @Override
        public void onPress() {
            onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int bg = this.isHoveredOrFocused() ? 0xFF2D223E : 0xFF101017;
            int border = this.isHoveredOrFocused() ? 0xFFC026FF : 0xFF4A4A5A;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, bg);
            graphics.renderOutline(getX(), getY(), width, height, border);
            iconRenderer.accept(graphics, this);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}