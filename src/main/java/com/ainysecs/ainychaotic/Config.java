package com.ainysecs.ainychaotic;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_BATTERY = BUILDER
            .comment("Maximum battery capacity of the Chaos Clock.")
            .defineInRange("maxBattery", 1000, 100, 100000);

    public static final ModConfigSpec.IntValue PASSIVE_RECHARGE_PER_SECOND = BUILDER
            .comment("Base passive battery recharge per second (at 100% speed above 50% charge).")
            .defineInRange("passiveRechargePerSecond", 10, 1, 10000);

    public static final ModConfigSpec.IntValue OVERCLOCK_DURATION_SECONDS = BUILDER
            .comment("Duration in seconds of the Post-Explosion Overclock state (default: 600 = 10 min).")
            .defineInRange("overclockDurationSeconds", 600, 30, 7200);

    public static final ModConfigSpec.IntValue COST_PER_SECOND = BUILDER
            .comment("Battery cost per second of effect duration.")
            .defineInRange("costPerSecond", 5, 1, 1000);

    public static final ModConfigSpec.IntValue COST_PER_LEVEL = BUILDER
            .comment("Additional battery cost per effect level.")
            .defineInRange("costPerLevel", 80, 1, 10000);

    public static final ModConfigSpec.IntValue INSTANT_EFFECT_BASE_COST = BUILDER
            .comment("Base battery cost for instantaneous effects.")
            .defineInRange("instantEffectBaseCost", 150, 1, 10000);

    public static final ModConfigSpec.IntValue RED_ZONE_PERCENT = BUILDER
            .comment("Battery percentage below which the clock overheats and recharges much slower.")
            .defineInRange("redZonePercent", 25, 5, 50);

    public static final ModConfigSpec.IntValue MAX_OVERHEAT_USES = BUILDER
            .comment("Consecutive uses in the Red Zone before a guaranteed explosion.")
            .defineInRange("maxOverheatUses", 3, 2, 10);

    public static final ModConfigSpec.IntValue INSTABILITY_PER_EXPLOSION = BUILDER
            .comment("Chaos % accumulated on each explosion while overclocked.")
            .defineInRange("instabilityPerExplosion", 35, 10, 95);

    public static final ModConfigSpec.DoubleValue EXPLOSION_RADIUS = BUILDER
            .comment("Explosion radius when the clock collapses.")
            .defineInRange("explosionRadius", 2.0, 0.5, 6.0);

    public static final ModConfigSpec.BooleanValue EXPLOSION_BREAKS_BLOCKS = BUILDER
            .comment("Whether the collapse explosion can break surrounding blocks.")
            .define("explosionBreaksBlocks", true);

    public static final ModConfigSpec.IntValue MAX_TARGET_RANGE = BUILDER
            .comment("Maximum targeting distance in blocks (0 = unlimited in the same dimension).")
            .defineInRange("maxTargetRange", 64, 0, 10000);

    public static final ModConfigSpec.IntValue MAX_EFFECT_LEVEL = BUILDER
            .comment("Maximum effect level allowed by the clock.")
            .defineInRange("maxEffectLevel", 10, 1, 255);

    public static final ModConfigSpec.IntValue MAX_EFFECT_DURATION = BUILDER
            .comment("Maximum effect duration in seconds allowed by the clock.")
            .defineInRange("maxEffectDuration", 300, 1, 3600);

    public static final ModConfigSpec.BooleanValue ALLOW_OPEN_FROM_INVENTORY = BUILDER
            .comment("Allow opening the Chaos Clock via hotkey from anywhere in the inventory (not just hands or Curios).")
            .define("allowOpenFromInventory", false);
    
    static final ModConfigSpec SPEC = BUILDER.build();
    public static int getMaxBattery() { return SPEC.isLoaded() ? MAX_BATTERY.get() : 1000; }
    public static int getPassiveRechargePerSecond() { return SPEC.isLoaded() ? PASSIVE_RECHARGE_PER_SECOND.get() : 10; }
    public static int getOverclockDurationSeconds() { return SPEC.isLoaded() ? OVERCLOCK_DURATION_SECONDS.get() : 600; }
    public static int getCostPerSecond() { return SPEC.isLoaded() ? COST_PER_SECOND.get() : 5; }
    public static int getCostPerLevel() { return SPEC.isLoaded() ? COST_PER_LEVEL.get() : 80; }
    public static int getInstantBaseCost() { return SPEC.isLoaded() ? INSTANT_EFFECT_BASE_COST.get() : 150; }
    public static int getRedZonePercent() { return SPEC.isLoaded() ? RED_ZONE_PERCENT.get() : 25; }
    public static int getMaxOverheatUses() { return SPEC.isLoaded() ? MAX_OVERHEAT_USES.get() : 3; }
    public static int getInstabilityPerExplosion() { return SPEC.isLoaded() ? INSTABILITY_PER_EXPLOSION.get() : 35; }
    public static float getExplosionRadius() { return SPEC.isLoaded() ? EXPLOSION_RADIUS.get().floatValue() : 2.0f; }
    public static boolean doesExplosionBreakBlocks() { return !SPEC.isLoaded() || EXPLOSION_BREAKS_BLOCKS.get(); }
    public static int getMaxTargetRange() { return SPEC.isLoaded() ? MAX_TARGET_RANGE.get() : 64; }
    public static int getMaxEffectLevel() { return SPEC.isLoaded() ? MAX_EFFECT_LEVEL.get() : 10; }
    public static int getMaxEffectDuration() { return SPEC.isLoaded() ? MAX_EFFECT_DURATION.get() : 300; }
    public static boolean allowOpenFromInventory() { return SPEC.isLoaded() && ALLOW_OPEN_FROM_INVENTORY.get(); }
}