package com.ainysecs.chaosclock.client;

import com.ainysecs.chaosclock.ChaosClock;
import com.ainysecs.chaosclock.item.ChaosClockItem;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ChaosClock.MODID, dist = Dist.CLIENT)
public class ChaosClockClient {

    public ChaosClockClient(ModContainer container) {
        ChaosClockItem.openScreenAction = ChaosClockClient::openClockScreen;
        ChaosClockItem.clientGameTimeSupplier = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.level != null ? mc.level.getGameTime() : 0L;
        };
        NeoForge.EVENT_BUS.addListener(ChaosClockClient::onClientLogout);
    }

    public static void openClockScreen() {
        Minecraft.getInstance().setScreen(new ChaosClockScreen());
    }

    private static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ChaosClockScreen.clearSavedState();
    }
}