package com.ainysecs.ainychaotic.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                ApplyEffectPayload.TYPE,
                ApplyEffectPayload.STREAM_CODEC,
                ApplyEffectPayload::handleOnServer
        );
    }
}