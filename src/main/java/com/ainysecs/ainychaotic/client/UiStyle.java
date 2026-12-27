package com.ainysecs.ainychaotic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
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
    public static final int BTN_BG = 0xCC14101E;
    public static final int BTN_BG_HOVER = 0xE62A1D3D;
    public static final int BTN_BG_DISABLED = 0x990D0B12;
    public static final int BTN_BORDER = 0xFF3E3052;
    public static final int BTN_BORDER_HOVER = 0xFFD946EF;
    public static final int INPUT_BG = 0xCC09080E;
    public static final int INPUT_BORDER = 0xFF382C4A;
    public static final int INPUT_BORDER_FOCUS = 0xFFD946EF;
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

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int accentColor) {
        drawPanel(graphics, x, y, w, h, accentColor, OBSIDIAN_TEX);
    }

    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int accentColor, ResourceLocation bgTexture) {
        graphics.fill(x - 3, y - 3, x + w + 3, y + h + 3, PANEL_SHADOW);
        graphics.enableScissor(x, y, x + w, y + h);
        RenderSystem.enableBlend();
        for (int ty = y; ty < y + h; ty += 16) {
            for (int tx = x; tx < x + w; tx += 16) {
                graphics.blit(bgTexture, tx, ty, 0, 0, 16, 16, 16, 16);
            }
        }
        graphics.disableScissor();
        graphics.fillGradient(x, y, x + w, y + h, 0xD8150E22, 0xEC06050A);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + 23, 0xCC221536, 0x88110B1A);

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
        if (maxScroll <= 0) return;
        graphics.fill(x, y, x + 3, y + h, 0x6612101A);
        int thumbH = Math.max(16, (int) ((float) h * h / (h + maxScroll)));
        int thumbY = y + (int) Math.round((scrollAmount / maxScroll) * (h - thumbH));
        graphics.fill(x, thumbY, x + 3, thumbY + thumbH, DEFAULT_ACCENT);
        graphics.fill(x, thumbY, x + 1, thumbY + thumbH, 0x88FFFFFF);
    }

    public static class StyledButton extends Button {
        private int accentBg;
        private int accentBorder;
        private boolean activeTab = false;
        public StyledButton(int x, int y, int w, int h, Component message, OnPress onPress) {
            super(x, y, w, h, message, onPress, Supplier::get);
            this.accentBg = BTN_BG;
            this.accentBorder = BTN_BORDER;
        }

        public StyledButton setColors(int bg, int border) {
            this.accentBg = bg;
            this.accentBorder = border;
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
                bg = BTN_BG_HOVER;
                border = BTN_BORDER_HOVER;
            } else {
                bg = this.accentBg;
                border = this.accentBorder;
            }

            graphics.fill(getX(), getY(), getX() + width, getY() + height, bg);
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + 2, 0x18FFFFFF);
            graphics.renderOutline(getX(), getY(), width, height, border);

            if (activeTab) {
                drawFadeDivider(graphics, getX() + 2, getY() + height - 2, width - 4, DEFAULT_ACCENT);
            }

            int textColor = this.active ? 0xFFFFFFFF : 0xFF7A7688;
            Font font = Minecraft.getInstance().font;
            graphics.drawCenteredString(font, this.getMessage(), getX() + width / 2, getY() + (height - 8) / 2, textColor);
        }
    }

    public static class StyledStepButton extends AbstractButton {
        private static final int HOLD_DELAY_TICKS = 7;
        private static final int HOLD_REPEAT_TICKS = 2;
        private final int leftStep;
        private final int rightStep;
        private final IntConsumer onStep;
        private int heldButton = -1;
        private int holdTicks = 0;

        public StyledStepButton(int x, int y, int w, int h, Component label, int leftStep, int rightStep, IntConsumer onStep) {
            super(x, y, w, h, label);
            this.leftStep = leftStep;
            this.rightStep = rightStep;
            this.onStep = onStep;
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
            int bg = !this.active ? BTN_BG_DISABLED : (this.isHoveredOrFocused() ? BTN_BG_HOVER : BTN_BG);
            int border = !this.active ? 0xFF2B2735 : (this.isHoveredOrFocused() ? BTN_BORDER_HOVER : BTN_BORDER);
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
        public StyledEditBox(Font font, int x, int y, int w, int h, Component message) {
            super(font, x, y, w, h, message);
            this.setBordered(false);
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int border = this.isFocused() ? INPUT_BORDER_FOCUS : INPUT_BORDER;
            graphics.fill(getX(), getY(), getX() + width, getY() + height, INPUT_BG);
            graphics.renderOutline(getX(), getY(), width, height, border);
            graphics.pose().pushPose();
            graphics.pose().translate(4, 4, 0);
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
        }
    }
}