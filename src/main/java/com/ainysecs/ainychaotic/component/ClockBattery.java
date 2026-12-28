package com.ainysecs.ainychaotic.component;

import com.ainysecs.ainychaotic.Config;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ClockBattery(
        int baseCharge,
        long lastUpdateGameTime,
        long overclockEndGameTime,
        int overheatStacks,
        int instability,
        boolean frozen
) {

    public ClockBattery(
            int baseCharge,
            long lastUpdateGameTime,
            long overclockEndGameTime,
            int overheatStacks,
            int instability
    ) {
        this(baseCharge, lastUpdateGameTime, overclockEndGameTime, overheatStacks, instability, false);
    }

    public static ClockBattery full() {
        return new ClockBattery(Config.getMaxBattery(), 0L, 0L, 0, 0);
    }

    public static ClockBattery preview(int charge, int overclockSeconds, int overheat, int instability) {
        long overclockTicks = Math.max(0L, overclockSeconds * 20L);
        return new ClockBattery(charge, 0L, overclockTicks, overheat, instability, true);
    }

    private long effectiveTime(long currentGameTime) {
        return frozen ? 0L : currentGameTime;
    }

    public boolean isOverclocked(long currentGameTime) {
        return overclockEndGameTime > effectiveTime(currentGameTime) && instability > 0;
    }

    public int getOverclockRemainingSeconds(long currentGameTime) {
        if (!isOverclocked(currentGameTime)) return 0;
        return (int) Math.ceil((overclockEndGameTime - effectiveTime(currentGameTime)) / 20.0);
    }

    public int getEffectiveInstability(long currentGameTime) {
        return isOverclocked(currentGameTime) ? instability : 0;
    }

    public int getEffectiveOverheat(long currentGameTime) {
        int charge = getEffectiveCharge(currentGameTime);
        return ChaosClockItem.isInRedZone(charge) ? overheatStacks : 0;
    }

    public float getRechargeMultiplier(long currentGameTime) {
        if (isOverclocked(currentGameTime)) return 0.15f;
        int charge = getEffectiveCharge(currentGameTime);
        int max = Config.getMaxBattery();
        if (ChaosClockItem.isInRedZone(charge)) return 0.25f;
        if (charge < max / 2) return 0.60f;
        return 1.00f;
    }

    /**
     * Calcula a carga real no instante currentGameTime
     * Faixas de velocidade:
     * - Overclock pós-explosão: 15%
     * - Zona Vermelha (0% a redZone%): 25%
     * - Zona Média (redZone% a 50%): 60%
     * - Zona Ideal (50% a 100%): 100%
     */
    public int getEffectiveCharge(long currentGameTime) {
        int max = Config.getMaxBattery();
        double charge = Math.clamp(baseCharge, 0, max);

        if (frozen || charge >= max || lastUpdateGameTime <= 0L || currentGameTime <= lastUpdateGameTime) {
            return (int) Math.floor(charge);
        }

        double baseRate = Config.getPassiveRechargePerSecond();
        double remainingSec = (currentGameTime - lastUpdateGameTime) / 20.0;

        // 1. Tempo passado ainda em Overclock
        if (overclockEndGameTime > lastUpdateGameTime) {
            double overclockSec = Math.min(remainingSec, (overclockEndGameTime - lastUpdateGameTime) / 20.0);
            charge = Math.min(max, charge + overclockSec * (baseRate * 0.15));
            remainingSec -= overclockSec;
        }

        if (remainingSec <= 0.0 || charge >= max) {
            return (int) Math.floor(charge);
        }

        // 2. Avança pelas 3 faixas de carga
        double redCeiling = ChaosClockItem.getRedZoneCharge();
        double midCeiling = max * 0.5;

        double[] state = { charge, remainingSec };
        advanceTier(state, redCeiling, baseRate * 0.25);
        advanceTier(state, midCeiling, baseRate * 0.60);
        advanceTier(state, max, baseRate * 1.00);

        return Math.min(max, (int) Math.floor(state[0]));
    }

    private static void advanceTier(double[] state, double ceiling, double rate) {
        if (state[0] >= ceiling || state[1] <= 0.0 || rate <= 0.0) return;
        double needed = ceiling - state[0];
        double timeToCeiling = needed / rate;
        if (state[1] >= timeToCeiling) {
            state[0] = ceiling;
            state[1] -= timeToCeiling;
        } else {
            state[0] += state[1] * rate;
            state[1] = 0.0;
        }
    }

    public static final Codec<ClockBattery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("charge", 1000).forGetter(ClockBattery::baseCharge),
            Codec.LONG.optionalFieldOf("last_update", 0L).forGetter(ClockBattery::lastUpdateGameTime),
            Codec.LONG.optionalFieldOf("overclock_end", 0L).forGetter(ClockBattery::overclockEndGameTime),
            Codec.INT.optionalFieldOf("overheat_stacks", 0).forGetter(ClockBattery::overheatStacks),
            Codec.INT.optionalFieldOf("instability", 0).forGetter(ClockBattery::instability),
            Codec.BOOL.optionalFieldOf("frozen", false).forGetter(ClockBattery::frozen)
    ).apply(instance, ClockBattery::new));

    public static final StreamCodec<ByteBuf, ClockBattery> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClockBattery::baseCharge,
            ByteBufCodecs.VAR_LONG, ClockBattery::lastUpdateGameTime,
            ByteBufCodecs.VAR_LONG, ClockBattery::overclockEndGameTime,
            ByteBufCodecs.VAR_INT, ClockBattery::overheatStacks,
            ByteBufCodecs.VAR_INT, ClockBattery::instability,
            ByteBufCodecs.BOOL, ClockBattery::frozen,
            ClockBattery::new
    );
}