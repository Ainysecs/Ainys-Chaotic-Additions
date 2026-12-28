package com.ainysecs.ainychaotic.client;

import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = AinyChaotic.MODID, dist = Dist.CLIENT)
public class AinyChaoticClient {

    public AinyChaoticClient(ModContainer container) {
        ChaosClockItem.openScreenAction = AinyChaoticClient::openClockScreen;
        ChaosClockItem.clientGameTimeSupplier = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.level != null ? mc.level.getGameTime() : 0L;
        };
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(AinyChaoticClient::onClientLogout);
    }

    public static void openClockScreen() {
        Minecraft.getInstance().setScreen(new ChaosClockScreen());
    }

    private static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ChaosClockScreen.clearSavedState();
    }
}