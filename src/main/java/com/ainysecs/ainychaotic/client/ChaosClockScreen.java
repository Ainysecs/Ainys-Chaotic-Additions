package com.ainysecs.ainychaotic.client;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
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
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
    private EntityType<?> selectedTargetEntityType;
    private String selectedTargetName;
    private String levelText;
    private String durationText;
    private SlotButton effectSlotBtn;
    private SlotButton targetSlotBtn;
    private UiStyle.StyledEditBox levelBox;
    private UiStyle.StyledEditBox durationBox;
    private UiStyle.StyledStepButton decLevelBtn;
    private UiStyle.StyledStepButton incLevelBtn;
    private UiStyle.StyledStepButton decDurationBtn;
    private UiStyle.StyledStepButton incDurationBtn;
    private UiStyle.StyledButton applyButton;
    private UiStyle.StyledButton helpButton;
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
        if (savedEffect != null && ChaosClockConfig.isVanillaOnly()
                && savedEffect.unwrapKey().map(k -> !"minecraft".equals(k.location().getNamespace())).orElse(false)) {
            savedEffect = null;
        }
        this.selectedEffect = savedEffect;
        this.levelText = savedLevelText;
        this.durationText = savedDurationText;
        Minecraft mc = Minecraft.getInstance();
        if (!savedIsPlayerTarget && mc.level != null) {
            Entity ent = mc.level.getEntity(savedTargetEntityId);
            if (ent instanceof LivingEntity living && living.isAlive()) {
                this.isPlayerTarget = false;
                this.selectedTargetEntityId = savedTargetEntityId;
                this.selectedTargetEntityType = living.getType();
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
            this.selectedTargetEntityType = null;
            this.selectedTargetName = savedTargetName;
        } else if (mc.player != null) {
            this.isPlayerTarget = true;
            this.selectedTargetPlayerUuid = mc.player.getUUID();
            this.selectedTargetEntityId = -1;
            this.selectedTargetEntityType = null;
            this.selectedTargetName = mc.player.getGameProfile().getName();
        } else {
            this.isPlayerTarget = true;
            this.selectedTargetPlayerUuid = Util.NIL_UUID;
            this.selectedTargetEntityId = -1;
            this.selectedTargetEntityType = null;
            this.selectedTargetName = Component.translatable("gui.ainychaotic.you").getString();
        }
    }

    private UiStyle.Theme getCurrentTheme() {
        return UiStyle.Theme.of(ChaosClockItem.isCreativeClock(getActiveClock()));
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;
        UiStyle.Theme theme = getCurrentTheme();
        this.helpButton = new UiStyle.StyledButton(leftPos + PANEL_WIDTH - 22, topPos + 4, 16, 16,
                Component.literal("?"), b -> {}, theme);
        this.addRenderableWidget(this.helpButton);
        this.effectSlotBtn = new SlotButton(
                leftPos + 20, topPos + 30, 46, 46, theme,
                () -> Minecraft.getInstance().setScreen(new EffectSelectScreen(this, getCurrentTheme(), effect -> {
                    this.selectedEffect = effect;
                    savedEffect = effect;
                })),
                (graphics, btn) -> {
                    if (selectedEffect != null) {
                        TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(selectedEffect);
                        RenderSystem.enableBlend();
                        graphics.blit(btn.getX() + 10, btn.getY() + 10, 0, 26, 26, sprite);
                    } else {
                        graphics.drawCenteredString(this.font, "+", btn.getX() + 23, btn.getY() + 19, btn.getTheme().titleColor());
                    }
                }
        );
        this.addRenderableWidget(this.effectSlotBtn);
        this.targetSlotBtn = new SlotButton(
                leftPos + 110, topPos + 30, 46, 46, theme,
                () -> Minecraft.getInstance().setScreen(new TargetSelectScreen(this, getCurrentTheme(), (isPlayer, uuid, entityId, name) -> {
                    this.isPlayerTarget = isPlayer;
                    this.selectedTargetPlayerUuid = uuid;
                    this.selectedTargetEntityId = entityId;
                    this.selectedTargetName = name;
                    Entity picked = (!isPlayer && Minecraft.getInstance().level != null)
                            ? Minecraft.getInstance().level.getEntity(entityId)
                            : null;
                    this.selectedTargetEntityType = picked != null ? picked.getType() : null;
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
                        Entity ent = getTargetEntity();
                        EntityType<?> targetType = ent != null ? ent.getType() : selectedTargetEntityType;
                        ItemStack egg = targetType != null ? UiStyle.getSpawnEgg(targetType) : ItemStack.EMPTY;
                        if (!egg.isEmpty()) {
                            graphics.pose().pushPose();
                            graphics.pose().translate(btn.getX() + 11, btn.getY() + 11, 0);
                            graphics.pose().scale(1.5f, 1.5f, 1.0f);
                            graphics.renderItem(egg, 0, 0);
                            graphics.pose().popPose();
                        } else {
                            int accent = targetType != null
                                    ? UiStyle.getCategoryAccentColor(targetType.getCategory())
                                    : btn.getTheme().titleColor();
                            graphics.fill(btn.getX() + 9, btn.getY() + 9, btn.getX() + 37, btn.getY() + 37, btn.getTheme().btnBg());
                            graphics.renderOutline(btn.getX() + 9, btn.getY() + 9, 28, 28, accent);
                            String initial = (selectedTargetName != null && !selectedTargetName.isEmpty())
                                    ? selectedTargetName.substring(0, 1).toUpperCase()
                                    : "E";
                            graphics.drawCenteredString(this.font, initial, btn.getX() + 23, btn.getY() + 19, accent);
                        }
                    }
                }
        );
        this.addRenderableWidget(this.targetSlotBtn);
        this.decLevelBtn = new UiStyle.StyledStepButton(leftPos + 74, topPos + 98, 16, 16, Component.literal("-"), -1, -10, this::adjustLevel, theme);
        this.addRenderableWidget(this.decLevelBtn);
        this.levelBox = new UiStyle.StyledEditBox(this.font, leftPos + 92, topPos + 98, 46, 16, Component.translatable("gui.ainychaotic.level"), theme);
        this.levelBox.setFilter(s -> s.matches("\\d*"));
        this.levelBox.setMaxLength(3);
        this.levelBox.setValue(this.levelText);
        this.levelBox.setResponder(val -> {
            this.levelText = val;
            savedLevelText = val;
        });
        this.addRenderableWidget(this.levelBox);
        this.incLevelBtn = new UiStyle.StyledStepButton(leftPos + 140, topPos + 98, 16, 16, Component.literal("+"), 1, 10, this::adjustLevel, theme);
        this.addRenderableWidget(this.incLevelBtn);
        this.decDurationBtn = new UiStyle.StyledStepButton(leftPos + 74, topPos + 120, 16, 16, Component.literal("-"), -1, -10, this::adjustDuration, theme);
        this.addRenderableWidget(this.decDurationBtn);
        this.durationBox = new UiStyle.StyledEditBox(this.font, leftPos + 92, topPos + 120, 46, 16, Component.translatable("gui.ainychaotic.duration"), theme);
        this.durationBox.setFilter(s -> s.matches("\\d*"));
        this.durationBox.setMaxLength(6);
        this.durationBox.setValue(this.durationText);
        this.durationBox.setResponder(val -> {
            this.durationText = val;
            savedDurationText = val;
        });
        this.addRenderableWidget(this.durationBox);
        this.incDurationBtn = new UiStyle.StyledStepButton(leftPos + 140, topPos + 120, 16, 16, Component.literal("+"), 1, 10, this::adjustDuration, theme);
        this.addRenderableWidget(this.incDurationBtn);
        this.applyButton = new UiStyle.StyledButton(leftPos + 20, topPos + 152, 136, 22,
                Component.translatable("gui.ainychaotic.apply"), btn -> applyEffect(), theme);
        this.addRenderableWidget(this.applyButton);
        updateWidgetsState();
    }

    private void syncWidgetsTheme(UiStyle.Theme theme) {
        if (helpButton != null) helpButton.setTheme(theme);
        if (effectSlotBtn != null) effectSlotBtn.setTheme(theme);
        if (targetSlotBtn != null) targetSlotBtn.setTheme(theme);
        if (decLevelBtn != null) decLevelBtn.setTheme(theme);
        if (incLevelBtn != null) incLevelBtn.setTheme(theme);
        if (decDurationBtn != null) decDurationBtn.setTheme(theme);
        if (incDurationBtn != null) incDurationBtn.setTheme(theme);
        if (levelBox != null) levelBox.setTheme(theme);
        if (durationBox != null) durationBox.setTheme(theme);
        if (applyButton != null) applyButton.setTheme(theme);
    }

    private void adjustLevel(int delta) {
        int next = Math.clamp(parsePositiveInt(levelText, 1) + delta, 1, ChaosClockConfig.getMaxEffectLevel());
        this.levelText = String.valueOf(next);
        savedLevelText = this.levelText;
        if (this.levelBox != null) this.levelBox.setValue(this.levelText);
    }

    private void adjustDuration(int delta) {
        int next = Math.clamp(parsePositiveInt(durationText, 15) + delta, 1, ChaosClockConfig.getMaxEffectDuration());
        this.durationText = String.valueOf(next);
        savedDurationText = this.durationText;
        if (this.durationBox != null) this.durationBox.setValue(this.durationText);
    }

    private void applyEffect() {
        if (selectedEffect == null) return;
        var keyOpt = selectedEffect.unwrapKey();
        if (keyOpt.isEmpty()) return;
        int level = Math.clamp(parsePositiveInt(levelText, 1), 1, ChaosClockConfig.getMaxEffectLevel());
        int duration = Math.clamp(parsePositiveInt(durationText, 1), 1, ChaosClockConfig.getMaxEffectDuration());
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
        ItemStack clock = getActiveClock();
        boolean isCreative = ChaosClockItem.isCreativeClock(clock);
        UiStyle.Theme theme = UiStyle.Theme.of(isCreative);
        syncWidgetsTheme(theme);

        boolean isInstant = selectedEffect != null && selectedEffect.value().isInstantenous();
        if (durationBox != null) {
            durationBox.active = !isInstant;
            durationBox.setEditable(!isInstant);
        }
        if (decDurationBtn != null) decDurationBtn.active = !isInstant;
        if (incDurationBtn != null) incDurationBtn.active = !isInstant;
        if (clock.isEmpty() || selectedEffect == null) {
            applyButton.active = false;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply"));
            applyButton.resetColors();
            return;
        }

        if (isCreative) {
            applyButton.active = true;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply").withStyle(ChatFormatting.AQUA));
            applyButton.setColors(0xCC0D2833, 0xFF00E5FF);
            return;
        }

        long t = now();
        ClockBattery battery = ChaosClockItem.getBattery(clock);
        int charge = battery.getEffectiveCharge(t);
        int heat = battery.getEffectiveOverheat(t);
        int chaos = battery.getEffectiveInstability(t);
        boolean overclocked = battery.isOverclocked(t);
        int max = ChaosClockConfig.getMaxBattery();
        int cost = getCurrentCost(chaos);
        if (cost > max) {
            applyButton.active = false;
            applyButton.setMessage(Component.translatable("gui.ainychaotic.cost_too_high").withStyle(ChatFormatting.RED));
            applyButton.setColors(0xCC2A1215, 0xFFAA2222);
            return;
        }

        applyButton.active = true;
        int remaining = charge - cost;
        if (remaining <= 0 || (ChaosClockItem.isInRedZone(remaining) && heat + 1 >= ChaosClockConfig.getMaxOverheatUses())) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_explode").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            applyButton.setColors(0xCC3A1214, 0xFFFF2B2B);
        } else if (ChaosClockItem.isInRedZone(remaining)) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_burn").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            applyButton.setColors(0xCC3A2410, 0xFFFFAA00);
        } else if (overclocked) {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply_chaos", chaos).withStyle(ChatFormatting.LIGHT_PURPLE));
            applyButton.setColors(0xCC2E143A, 0xFFD946EF);
        } else {
            applyButton.setMessage(Component.translatable("gui.ainychaotic.apply").withStyle(ChatFormatting.GREEN));
            applyButton.setColors(0xCC122C1B, 0xFF39FF14);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        ItemStack clock = getActiveClock();
        boolean isCreative = ChaosClockItem.isCreativeClock(clock);
        UiStyle.Theme theme = UiStyle.Theme.of(isCreative);
        ClockBattery battery = (clock.isEmpty() || isCreative) ? ClockBattery.full() : ChaosClockItem.getBattery(clock);
        long t = now();
        boolean pulse = (System.currentTimeMillis() / 280) % 2 == 0;
        int borderColor = theme.accent();
        ResourceLocation bgTex = theme.bgTexture();
        if (!isCreative) {
            if (battery.getEffectiveOverheat(t) > 0) {
                borderColor = pulse ? 0xFFFF2222 : 0xFFFF7700;
                bgTex = UiStyle.CRYING_OBSIDIAN_TEX;
            } else if (battery.isOverclocked(t)) {
                borderColor = pulse ? 0xFFD946EF : 0xFFFF1E56;
                bgTex = UiStyle.CRYING_OBSIDIAN_TEX;
            }
        }

        UiStyle.drawPanel(graphics, leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT, theme, borderColor, bgTex);
        drawBatteryBar(graphics, battery, t, pulse, isCreative, theme);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ItemStack clock = getActiveClock();
        boolean isCreative = ChaosClockItem.isCreativeClock(clock);
        UiStyle.Theme theme = UiStyle.Theme.of(isCreative);
        ClockBattery battery = (clock.isEmpty() || isCreative) ? ClockBattery.full() : ChaosClockItem.getBattery(clock);
        long t = now();
        int charge = battery.getEffectiveCharge(t);
        int heat = isCreative ? 0 : battery.getEffectiveOverheat(t);
        int chaos = isCreative ? 0 : battery.getEffectiveInstability(t);
        boolean overclocked = !isCreative && battery.isOverclocked(t);
        Component titleComp;
        if (overclocked) {
            titleComp = Component.empty()
                    .append(Component.literal("> ").withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal("OVERCLOCK ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                    .append(Component.literal("[" + chaos + "% | " + ChaosClockItem.formatTime(battery.getOverclockRemainingSeconds(t)) + "]")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        } else if (!clock.isEmpty()) {
            titleComp = Component.empty()
                    .append(Component.literal("> ").withStyle(s -> s.withColor(theme.accent() & 0x00FFFFFF)))
                    .append(clock.getHoverName());
        } else {
            titleComp = Component.empty()
                    .append(Component.literal("> ").withStyle(s -> s.withColor(theme.accent() & 0x00FFFFFF)))
                    .append(Component.translatable("item.ainychaotic.chaos_clock")
                            .withStyle(s -> s.withColor(0xFF1E56).withBold(true)));
        }
        graphics.drawString(this.font, titleComp, leftPos + 10, topPos + 8, 0xFFFFFF, false);
        String effectName = selectedEffect != null
                ? trimName(selectedEffect.value().getDisplayName().getString(), 14)
                : Component.translatable("gui.ainychaotic.effect").getString();
        String targetName = trimName(selectedTargetName, 14);
        graphics.drawCenteredString(this.font, effectName, leftPos + 43, topPos + 80, 0xE5E5E5);
        graphics.drawCenteredString(this.font, targetName, leftPos + 133, topPos + 80, isPlayerTarget ? 0xE5E5E5 : theme.titleColor());
        graphics.drawString(this.font, Component.translatable("gui.ainychaotic.level"), leftPos + 20, topPos + 102, 0xCCCCCC, false);
        boolean isInstant = selectedEffect != null && selectedEffect.value().isInstantenous();
        graphics.drawString(this.font,
                Component.translatable(isInstant ? "gui.ainychaotic.instant" : "gui.ainychaotic.duration"),
                leftPos + 20, topPos + 124, isInstant ? 0x777777 : 0xCCCCCC, false);

        if (heat > 0) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("gui.ainychaotic.heat_status", heat, ChaosClockConfig.getMaxOverheatUses()),
                    leftPos + 88, topPos + 140, 0xFF5533);
        }

        int max = Math.max(1, ChaosClockConfig.getMaxBattery());
        int pct = (int) Math.round((charge * 100.0) / max);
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

        if (helpButton != null && helpButton.isHovered()) {
            ChatFormatting titleFmt = isCreative ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
            List<Component> helpTips = List.of(
                    Component.translatableWithFallback("gui.ainychaotic.help_main_title", "Ajuda / Atalhos")
                            .withStyle(titleFmt, ChatFormatting.BOLD),
                    Component.translatableWithFallback("gui.ainychaotic.help_main_step_click", "• +/- Esq: ±1 | Dir: ±10")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_main_step_hold", "• Segure +/- para repetir rápido")
                            .withStyle(ChatFormatting.GRAY),
                    Component.translatableWithFallback("gui.ainychaotic.help_main_close", "• Pressione %s para fechar",
                                    ModKeyMappings.getCloseKeysLabel())
                            .withStyle(ChatFormatting.GRAY)
            );
            graphics.renderTooltip(this.font, helpTips, Optional.empty(), mouseX, mouseY);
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
                if (ChaosClockConfig.getRedZonePercent() > 0) {
                    tips.add(Component.translatable("gui.ainychaotic.tip_red_zone", ChaosClockConfig.getRedZonePercent(), ChaosClockItem.getRedZoneCharge())
                            .withStyle(ChatFormatting.RED));
                }
                if (selectedEffect != null) {
                    int cost = getCurrentCost(chaos);
                    tips.add(Component.translatable(
                                    overclocked ? "gui.ainychaotic.tip_cost_discount" : "gui.ainychaotic.tip_cost", cost)
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                if (heat > 0) {
                    tips.add(Component.translatable("gui.ainychaotic.tip_heat", heat, ChaosClockConfig.getMaxOverheatUses())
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

    private void drawBatteryBar(GuiGraphics graphics, ClockBattery battery, long t, boolean pulse, boolean isCreative, UiStyle.Theme theme) {
        int barX = leftPos + 188;
        int barY = topPos + 42;
        int barW = 36;
        int barH = 114;
        graphics.fill(barX + 10, barY - 5, barX + barW - 10, barY - 2, theme.btnBorder());
        graphics.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, theme.headerGradTop());
        graphics.fill(barX, barY, barX + barW, barY + barH, theme.inputBg());
        int segments = 10;
        int gap = 2;
        int totalGap = gap * (segments - 1);
        int segH = (barH - totalGap - 4) / segments;
        int sx = barX + 3;
        int ex = barX + barW - 3;

        if (isCreative) {
            graphics.renderOutline(barX - 3, barY - 3, barW + 6, barH + 6, 0x3300E5FF);
            for (int i = 0; i < segments; i++) {
                int segY = barY + barH - 2 - (i + 1) * segH - i * gap;
                graphics.fill(sx, segY, ex, segY + segH, 0xFF00D4FF);
                graphics.fill(sx, segY, ex, segY + 1, 0x66FFFFFF);
                graphics.fill(sx, segY, sx + 2, segY + segH, 0x26FFFFFF);
            }
            return;
        }

        int redZonePercent = ChaosClockConfig.getRedZonePercent();
        int redZoneH = Math.round(barH * (redZonePercent / 100.0f));
        int redLineY = barY + (barH - redZoneH);
        if (redZonePercent > 0) {
            graphics.fill(barX, redLineY, barX + barW, barY + barH, 0x26FF1111);
        }

        int max = Math.max(1, ChaosClockConfig.getMaxBattery());
        int charge = battery.getEffectiveCharge(t);
        int chaos = battery.getEffectiveInstability(t);
        double chargeRatio = Math.clamp((double) charge / max, 0.0, 1.0);
        int filledSegments = (int) Math.round(chargeRatio * segments);
        int baseColor;
        if (ChaosClockItem.isInRedZone(charge)) {
            baseColor = pulse ? 0xFFFF3333 : 0xFFCC1111;
        } else if (battery.isOverclocked(t)) {
            baseColor = 0xFFD946EF;
        } else {
            baseColor = chargeRatio > 0.5 ? 0xFF39FF14 : 0xFFFFD000;
        }

        if (filledSegments > 0) {
            int halo = (baseColor & 0x00FFFFFF) | 0x33000000;
            graphics.renderOutline(barX - 3, barY - 3, barW + 6, barH + 6, halo);
        }

        int costSegments = 0;
        if (selectedEffect != null && filledSegments > 0) {
            int cost = getCurrentCost(chaos);
            double costRatio = Math.clamp((double) cost / max, 0.0, chargeRatio);
            costSegments = Math.max(0, (int) Math.round(costRatio * segments));
        }

        for (int i = 0; i < segments; i++) {
            int segY = barY + barH - 2 - (i + 1) * segH - i * gap;
            graphics.fill(sx, segY, ex, segY + segH, 0x3320182E);

            if (i < filledSegments) {
                boolean isPreview = i >= (filledSegments - costSegments) && costSegments > 0;
                int segColor = baseColor;
                if (isPreview) {
                    int remaining = charge - getCurrentCost(chaos);
                    segColor = remaining <= 0
                            ? (pulse ? 0xEEFF0000 : 0xAAFF4444)
                            : (ChaosClockItem.isInRedZone(remaining) ? 0xCCFF6600 : 0xBBFF1E56);
                }
                graphics.fill(sx, segY, ex, segY + segH, segColor);
                graphics.fill(sx, segY, ex, segY + 1, 0x66FFFFFF);
                graphics.fill(sx, segY, sx + 2, segY + segH, 0x26FFFFFF);
            }
        }

        if (redZonePercent > 0) {
            UiStyle.drawFadeDivider(graphics, barX - 2, redLineY, barW + 4, 0xFFFF2222);
        }
    }

    private int getCurrentCost(int chaos) {
        if (selectedEffect == null) return 0;
        return ChaosClockItem.calculateCost(
                selectedEffect.value(),
                Math.clamp(parsePositiveInt(levelText, 1), 1, ChaosClockConfig.getMaxEffectLevel()),
                Math.clamp(parsePositiveInt(durationText, 1), 1, ChaosClockConfig.getMaxEffectDuration()),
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
                ChaosClockConfig.allowOpenFromInventory(),
                ModItems.CREATIVE_CHAOS_CLOCK.get(),
                ModItems.CHAOS_CLOCK.get()
        ).orElse(ItemStack.EMPTY);
    }

    private Entity getTargetEntity() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || selectedTargetEntityId == -1) return null;
        return mc.level.getEntity(selectedTargetEntityId);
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

    private static class SlotButton extends AbstractButton {
        private UiStyle.Theme theme;
        private final Runnable onPressAction;
        private final BiConsumer<GuiGraphics, SlotButton> iconRenderer;

        public SlotButton(int x, int y, int w, int h, UiStyle.Theme theme, Runnable onPressAction, BiConsumer<GuiGraphics, SlotButton> iconRenderer) {
            super(x, y, w, h, Component.empty());
            this.theme = theme;
            this.onPressAction = onPressAction;
            this.iconRenderer = iconRenderer;
        }

        public void setTheme(UiStyle.Theme theme) {
            this.theme = theme;
        }

        public UiStyle.Theme getTheme() {
            return this.theme;
        }

        @Override
        public void onPress() {
            onPressAction.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int bg = this.isHoveredOrFocused() ? theme.btnHoverBg() : theme.inputBg();
            int border = this.isHoveredOrFocused() ? theme.btnHoverBorder() : theme.btnBorder();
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