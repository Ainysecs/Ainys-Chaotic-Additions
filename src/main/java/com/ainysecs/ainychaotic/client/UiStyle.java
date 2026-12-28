package com.ainysecs.ainychaotic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.lwjgl.glfw.GLFW;

public final class UiStyle {
    private UiStyle() {}
    public static final ResourceLocation OBSIDIAN_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/obsidian.png");
    public static final ResourceLocation CRYING_OBSIDIAN_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/crying_obsidian.png");
    public static final ResourceLocation SCULK_TEX =
            ResourceLocation.withDefaultNamespace("textures/block/sculk.png");
    public static final int PANEL_SHADOW = 0xCC050408;
    public static final int DEFAULT_ACCENT = 0xFFC026FF;
    public static final int BTN_BG_DISABLED = 0x990D0B12;
    public record Theme(
            ResourceLocation bgTexture,
            int accent,
            int titleColor,
            int panelGradTop,
            int panelGradBottom,
            int headerGradTop,
            int headerGradBottom,
            int btnBg,
            int btnBorder,
            int btnHoverBg,
            int btnHoverBorder,
            int inputBg,
            int inputBorder,
            int inputFocusBorder,
            int listBg,
            int listBorder,
            int rowHoverBg,
            int rowHoverBorder
    ) {
        public static Theme of(boolean isCreative) {
            return isCreative ? CREATIVE : SURVIVAL;
        }
    }

    public static final Theme SURVIVAL = new Theme(
            OBSIDIAN_TEX,
            0xFFC026FF,
            0xFFE879F9,
            0xD8150E22,
            0xEC06050A,
            0xCC221536,
            0x88110B1A,
            0xCC14101E,
            0xFF3E3052,
            0xE62A1D3D,
            0xFFD946EF,
            0xCC09080E,
            0xFF382C4A,
            0xFFD946EF,
            0xCC09080E,
            0xFF332944,
            0x44C026FF,
            0xFF9333EA
    );

    public static final Theme CREATIVE = new Theme(
            SCULK_TEX,
            0xFF00E5FF,
            0xFF67E8F9,
            0xD8081B24,
            0xEC040A0E,
            0xCC0D2936,
            0x8807171F,
            0xCC0B1A22,
            0xFF1E4A5C,
            0xE6123545,
            0xFF00E5FF,
            0xCC060F14,
            0xFF1B4353,
            0xFF00E5FF,
            0xCC060F14,
            0xFF1A3E4D,
            0x4400E5FF,
            0xFF06B6D4
    );

    private static final Map<EntityType<?>, ItemStack> EGG_CACHE = new HashMap<>();
    public static ItemStack getSpawnEgg(EntityType<?> type) {
        return EGG_CACHE.computeIfAbsent(type, t -> {
            SpawnEggItem egg = SpawnEggItem.byId(t);
            return egg != null ? new ItemStack(egg) : ItemStack.EMPTY;
        });
    }

    public static int getCategoryAccentColor(MobCategory category) {
        return switch (category) {
            case MONSTER -> 0xFFEF4444;
            case CREATURE, WATER_CREATURE, AXOLOTLS -> 0xFF22C55E;
            case AMBIENT, WATER_AMBIENT -> 0xFF38BDF8;
            default -> 0xFFA855F7;
        };
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, Theme theme) {
        drawPanel(graphics, x, y, w, h, theme, theme.accent(), theme.bgTexture());
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int accentColor) {
        drawPanel(graphics, x, y, w, h, SURVIVAL, accentColor, OBSIDIAN_TEX);
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int accentColor, ResourceLocation bgTexture) {
        drawPanel(graphics, x, y, w, h, SURVIVAL, accentColor, bgTexture);
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, Theme theme, int accentColor, ResourceLocation bgTexture) {
        graphics.fill(x - 3, y - 3, x + w + 3, y + h + 3, PANEL_SHADOW);
        graphics.enableScissor(x, y, x + w, y + h);
        RenderSystem.enableBlend();
        for (int ty = y; ty < y + h; ty += 16) {
            for (int tx = x; tx < x + w; tx += 16) {
                graphics.blit(bgTexture, tx, ty, 0, 0, 16, 16, 16, 16);
            }
        }
        graphics.disableScissor();
        graphics.fillGradient(x, y, x + w, y + h, theme.panelGradTop(), theme.panelGradBottom());
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + 23, theme.headerGradTop(), theme.headerGradBottom());

        for (int sy = y + 2; sy < y + h; sy += 2) {
            graphics.fill(x + 1, sy, x + w - 1, sy + 1, 0x16000000);
        }

        int dimBorder = (accentColor & 0x00FFFFFF) | 0x55000000;
        graphics.renderOutline(x, y, w, h, dimBorder);
        drawFadeDivider(graphics, x + 6, y + 23, w - 12, accentColor);
        drawCornerBrackets(graphics, x, y, w, h, 7, accentColor);
    }

    public static void drawFadeDivider(GuiGraphics graphics, int x, int y, int w, int color) {
        int rgb = color & 0x00FFFFFF;
        int steps = 12;
        int segW = Math.max(1, w / steps);
        for (int i = 0; i < steps; i++) {
            float t = (i + 0.5f) / steps;
            float distFromCenter = Math.abs(t - 0.5f) * 2.0f;
            float alpha = Math.clamp(1.0f - distFromCenter * distFromCenter, 0.0f, 1.0f);
            int a = Math.round(alpha * 235.0f);
            int col = (a << 24) | rgb;
            int sx = x + i * segW;
            int ex = (i == steps - 1) ? x + w : sx + segW;
            graphics.fill(sx, y, ex, y + 1, col);
        }
    }

    public static void drawCornerBrackets(GuiGraphics graphics, int x, int y, int w, int h, int len, int color) {
        graphics.fill(x, y, x + len, y + 1, color);
        graphics.fill(x, y, x + 1, y + len, color);
        graphics.fill(x + w - len, y, x + w, y + 1, color);
        graphics.fill(x + w - 1, y, x + w, y + len, color);
        graphics.fill(x, y + h - 1, x + len, y + h, color);
        graphics.fill(x, y + h - len, x + 1, y + h, color);
        graphics.fill(x + w - len, y + h - 1, x + w, y + h, color);
        graphics.fill(x + w - 1, y + h - len, x + w, y + h, color);
    }

    public static void drawScrollbar(GuiGraphics graphics, int x, int y, int h, double scrollAmount, int maxScroll) {
        drawScrollbar(graphics, x, y, h, scrollAmount, maxScroll, SURVIVAL, false);
    }

    public static void drawScrollbar(GuiGraphics graphics, int x, int y, int h, double scrollAmount, int maxScroll, Theme theme, boolean highlighted) {
        if (maxScroll <= 0) return;
        graphics.fill(x, y, x + 3, y + h, 0x6612101A);
        int thumbH = Math.max(16, (int) ((float) h * h / (h + maxScroll)));
        int thumbY = y + (int) Math.round((scrollAmount / maxScroll) * (h - thumbH));
        int color = highlighted ? theme.btnHoverBorder() : theme.accent();
        graphics.fill(x, thumbY, x + 3, thumbY + thumbH, color);
        graphics.fill(x, thumbY, x + 1, thumbY + thumbH, highlighted ? 0xCCFFFFFF : 0x88FFFFFF);
    }

    public static class Scrollbar {
        private int x;
        private int y;
        private int height;
        private boolean dragging = false;
        private double dragOffset = 0;
        public void setBounds(int x, int y, int height) {
            this.x = x;
            this.y = y;
            this.height = height;
        }

        private int getThumbHeight(int maxScroll) {
            return Math.max(16, (int) ((float) height * height / (height + maxScroll)));
        }

        private int getThumbY(double scrollAmount, int maxScroll, int thumbH) {
            if (maxScroll <= 0) return y;
            return y + (int) Math.round((scrollAmount / maxScroll) * (height - thumbH));
        }

        public boolean isMouseOver(double mouseX, double mouseY) {
            return mouseX >= x - 2 && mouseX <= x + 5 && mouseY >= y && mouseY <= y + height;
        }

        public void render(GuiGraphics graphics, int mouseX, int mouseY, double scrollAmount, int maxScroll, Theme theme) {
            boolean hot = dragging || isMouseOver(mouseX, mouseY);
            drawScrollbar(graphics, x, y, height, scrollAmount, maxScroll, theme, hot);
        }

        public boolean mouseClicked(double mouseX, double mouseY, int button, double scrollAmount, int maxScroll, DoubleConsumer setScroll) {
            if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || maxScroll <= 0) return false;
            if (!isMouseOver(mouseX, mouseY)) return false;

            int thumbH = getThumbHeight(maxScroll);
            int thumbY = getThumbY(scrollAmount, maxScroll, thumbH);

            if (mouseY >= thumbY && mouseY <= thumbY + thumbH) {
                this.dragOffset = mouseY - thumbY;
            } else {
                this.dragOffset = thumbH / 2.0;
                updateScroll(mouseY, maxScroll, thumbH, setScroll);
            }
            this.dragging = true;
            return true;
        }

        public boolean mouseDragged(double mouseY, int button, int maxScroll, DoubleConsumer setScroll) {
            if (!this.dragging || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
            if (maxScroll <= 0) {
                this.dragging = false;
                return false;
            }
            int thumbH = getThumbHeight(maxScroll);
            updateScroll(mouseY, maxScroll, thumbH, setScroll);
            return true;
        }

        public boolean mouseReleased(int button) {
            if (this.dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                this.dragging = false;
                return true;
            }
            return false;
        }

        public void stopDragging() {
            this.dragging = false;
        }

        private void updateScroll(double mouseY, int maxScroll, int thumbH, DoubleConsumer setScroll) {
            int track = Math.max(1, height - thumbH);
            double ratio = Math.clamp((mouseY - y - dragOffset) / track, 0.0, 1.0);
            setScroll.accept(ratio * maxScroll);
        }
    }

    public static class StyledButton extends Button {
        private Theme theme;
        private boolean hasCustomColors = false;
        private int customBg;
        private int customBorder;
        private boolean activeTab = false;

        public StyledButton(int x, int y, int w, int h, Component message, OnPress onPress) {
            this(x, y, w, h, message, onPress, SURVIVAL);
        }

        public StyledButton(int x, int y, int w, int h, Component message, OnPress onPress, Theme theme) {
            super(x, y, w, h, message, onPress, Supplier::get);
            this.theme = theme;
        }

        public StyledButton setTheme(Theme theme) {
            this.theme = theme;
            return this;
        }

        public StyledButton setColors(int bg, int border) {
            this.hasCustomColors = true;
            this.customBg = bg;
            this.customBorder = border;
            return this;
        }

        public StyledButton resetColors() {
            this.hasCustomColors = false;
            return this;
        }

        public StyledButton setActiveTab(boolean activeTab) {
            this.activeTab = activeTab;
            return this;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int bg;
            int border;
            if (!this.active) {
                bg = BTN_BG_DISABLED;
                border = 0xFF2B2735;
            } else if (this.isHoveredOrFocused()) {
                bg = this.theme.btnHoverBg();
                border = this.theme.btnHoverBorder();
            } else if (this.hasCustomColors) {
                bg = this.customBg;
                border = this.customBorder;
            } else {
                bg = this.theme.btnBg();
                border = this.theme.btnBorder();
            }

            graphics.fill(getX(), getY(), getX() + width, getY() + height, bg);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + 2, 0x18FFFFFF);
            graphics.renderOutline(getX(), getY(), width, height, border);

            if (activeTab) {
                drawFadeDivider(graphics, getX() + 2, getY() + height - 2, width - 4, this.theme.accent());
            }

            int textColor = this.active ? 0xFFFFFFFF : 0xFF7A7688;
            Font font = Minecraft.getInstance().font;
            graphics.drawCenteredString(font, this.getMessage(), getX() + width / 2, getY() + (height - 8) / 2, textColor);
        }
    }

    public static class StyledStepButton extends AbstractButton {
        private static final int HOLD_DELAY_TICKS = 7;
        private static final int HOLD_REPEAT_TICKS = 2;
        private Theme theme;
        private final int leftStep;
        private final int rightStep;
        private final IntConsumer onStep;
        private int heldButton = -1;
        private int holdTicks = 0;

        public StyledStepButton(int x, int y, int w, int h, Component label, int leftStep, int rightStep, IntConsumer onStep) {
            this(x, y, w, h, label, leftStep, rightStep, onStep, SURVIVAL);
        }

        public StyledStepButton(int x, int y, int w, int h, Component label, int leftStep, int rightStep, IntConsumer onStep, Theme theme) {
            super(x, y, w, h, label);
            this.leftStep = leftStep;
            this.rightStep = rightStep;
            this.onStep = onStep;
            this.theme = theme;
        }

        public StyledStepButton setTheme(Theme theme) {
            this.theme = theme;
            return this;
        }

        @Override
        public void onPress() {
            this.onStep.accept(this.leftStep);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!this.active || !this.visible) return false;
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
            if (this.heldButton == -1) return;
            if (!this.active || !this.visible) {
                stopHolding();
                return;
            }
            long window = Minecraft.getInstance().getWindow().getWindow();
            if (GLFW.glfwGetMouseButton(window, this.heldButton) != GLFW.GLFW_PRESS) {
                stopHolding();
                return;
            }
            if (!this.isHovered()) return;
            this.holdTicks++;
            if (this.holdTicks >= HOLD_DELAY_TICKS
                    && (this.holdTicks - HOLD_DELAY_TICKS) % HOLD_REPEAT_TICKS == 0) {
                applyStep(this.heldButton);
            }
        }

        private void applyStep(int button) {
            this.onStep.accept(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? this.rightStep : this.leftStep);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int bg = !this.active ? BTN_BG_DISABLED : (this.isHoveredOrFocused() ? theme.btnHoverBg() : theme.btnBg());
            int border = !this.active ? 0xFF2B2735 : (this.isHoveredOrFocused() ? theme.btnHoverBorder() : theme.btnBorder());
            graphics.fill(getX(), getY(), getX() + width, getY() + height, bg);
            graphics.renderOutline(getX(), getY(), width, height, border);
            int textColor = this.active ? 0xFFFFFFFF : 0xFF666677;
            graphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(),
                    getX() + width / 2, getY() + (height - 8) / 2, textColor);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static class StyledEditBox extends EditBox {
        private Theme theme;
        private boolean clearOnRightClick = false;

        public StyledEditBox(Font font, int x, int y, int w, int h, Component message) {
            this(font, x, y, w, h, message, SURVIVAL);
        }

        public StyledEditBox(Font font, int x, int y, int w, int h, Component message, Theme theme) {
            super(font, x, y, w, h, message);
            this.theme = theme;
            this.setBordered(false);
        }

        public StyledEditBox setTheme(Theme theme) {
            this.theme = theme;
            return this;
        }

        public StyledEditBox setClearOnRightClick(boolean clearOnRightClick) {
            this.clearOnRightClick = clearOnRightClick;
            return this;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (this.clearOnRightClick
                    && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT
                    && this.active
                    && this.visible
                    && this.isMouseOver(mouseX, mouseY)) {
                if (!this.getValue().isEmpty()) {
                    this.setValue("");
                }
                this.setFocused(true);
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int border = this.isFocused() ? theme.inputFocusBorder() : theme.inputBorder();
            graphics.fill(getX(), getY(), getX() + width, getY() + height, theme.inputBg());
            graphics.renderOutline(getX(), getY(), width, height, border);
            graphics.pose().pushPose();
            graphics.pose().translate(4, 4, 0);
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
        }
    }
}