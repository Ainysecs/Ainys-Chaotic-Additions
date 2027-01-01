package com.ainysecs.ainychaotic.client;

import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.compat.CuriosCompat;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    private ModKeyMappings() {}
    public static final Lazy<KeyMapping> OPEN_CLOCK = Lazy.of(() -> new KeyMapping(
            "key.ainychaotic.open_clock",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            "key.categories.ainychaotic"
    ));
    public static boolean isCloseScreenKey(int keyCode, int scanCode) {
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        Minecraft mc = Minecraft.getInstance();

        if (mc.options.keyInventory.isActiveAndMatches(key)) {
            return true;
        }
        KeyMapping openClock = OPEN_CLOCK.get();
        return !openClock.isUnbound()
                && openClock.getKey().equals(key)
                && openClock.getKeyModifier().isActive(KeyConflictContext.GUI);
    }

    public static Component getCloseKeysLabel() {
        Minecraft mc = Minecraft.getInstance();
        String invKey = !mc.options.keyInventory.isUnbound()
                ? mc.options.keyInventory.getTranslatedKeyMessage().getString()
                : null;
        KeyMapping openClock = OPEN_CLOCK.get();
        String clockKey = !openClock.isUnbound()
                ? openClock.getTranslatedKeyMessage().getString()
                : null;

        if (invKey != null && clockKey != null && !invKey.equalsIgnoreCase(clockKey)) {
            return Component.literal(invKey + " / " + clockKey);
        }
        if (invKey != null) {
            return Component.literal(invKey);
        }
        if (clockKey != null) {
            return Component.literal(clockKey);
        }
        return Component.literal("ESC");
    }
    @EventBusSubscriber(modid = AinyChaotic.MODID, value = Dist.CLIENT)
    public static final class ModBusEvents {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_CLOCK.get());
        }
    }
    @EventBusSubscriber(modid = AinyChaotic.MODID, value = Dist.CLIENT)
    public static final class GameBusEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (OPEN_CLOCK.get().consumeClick()) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.level == null || mc.screen != null) {
                    continue;
                }

                CuriosCompat.findFirstUsable(
                        mc.player,
                        ChaosClockConfig.allowOpenFromInventory(),
                        ModItems.CREATIVE_CHAOS_CLOCK.get(),
                        ModItems.CHAOS_CLOCK.get()
                ).ifPresent(stack -> {
                    if (ChaosClockConfig.enableClockSounds()) {
                        float pitch = (!ChaosClockItem.isCreativeClock(stack)
                                && ChaosClockItem.getBattery(stack).isOverclocked(mc.level.getGameTime()))
                                ? 0.7f
                                : 1.35f;
                        mc.player.playSound(SoundEvents.LEVER_CLICK, 0.35f, pitch);
                    }
                    mc.setScreen(new ChaosClockScreen());
                });
            }
        }
    }
}