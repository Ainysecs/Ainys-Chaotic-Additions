package com.ainysecs.ainychaotic.config.server;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ChaosClockConfig {
    public static final ModConfigSpec SPEC;

    //bateria
    public static final ModConfigSpec.IntValue MAX_BATTERY;
    public static final ModConfigSpec.IntValue PASSIVE_RECHARGE_PER_SECOND;
    public static final ModConfigSpec.IntValue COST_PER_SECOND;
    public static final ModConfigSpec.IntValue COST_PER_LEVEL;
    public static final ModConfigSpec.IntValue INSTANT_EFFECT_BASE_COST;
    public static final ModConfigSpec.IntValue AMETHYST_RECHARGE_PERCENT;
    public static final ModConfigSpec.IntValue ECHO_SHARD_COOLDOWN_SECONDS;

    // overclock
    public static final ModConfigSpec.IntValue RED_ZONE_PERCENT;
    public static final ModConfigSpec.IntValue MAX_OVERHEAT_USES;
    public static final ModConfigSpec.IntValue OVERCLOCK_DURATION_SECONDS;
    public static final ModConfigSpec.IntValue INSTABILITY_PER_EXPLOSION;
    public static final ModConfigSpec.DoubleValue EXPLOSION_RADIUS;
    public static final ModConfigSpec.BooleanValue EXPLOSION_BREAKS_BLOCKS;

    // efeitos
    public static final ModConfigSpec.IntValue MAX_TARGET_RANGE;
    public static final ModConfigSpec.IntValue MAX_EFFECT_LEVEL;
    public static final ModConfigSpec.IntValue MAX_EFFECT_DURATION;
    public static final ModConfigSpec.BooleanValue ALLOW_CROSS_DIMENSION;
    public static final ModConfigSpec.BooleanValue ENABLE_EFFECT_PARTICLES;
    public static final ModConfigSpec.BooleanValue ENABLE_CLOCK_SOUNDS;
    public static final ModConfigSpec.BooleanValue VANILLA_ONLY;

    // features
    public static final ModConfigSpec.BooleanValue ALLOW_EFFECT_REMOVAL;
    public static final ModConfigSpec.BooleanValue ENABLE_QUICK_CAST;
    public static final ModConfigSpec.BooleanValue ENABLE_QUICK_WHEEL;

    // geral
    public static final ModConfigSpec.BooleanValue ALLOW_OPEN_FROM_INVENTORY;
    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Battery capacity, passive recharge, maintenance items, and effect costs.")
                .push("battery");

        MAX_BATTERY = builder
                .comment("Maximum battery capacity of the Chaos Clock.")
                .defineInRange("maxBattery", 1000, 100, 100000);

        PASSIVE_RECHARGE_PER_SECOND = builder
                .comment("Base passive battery recharge per second (at 100% speed above 50% charge).")
                .defineInRange("passiveRechargePerSecond", 10, 1, 10000);

        COST_PER_SECOND = builder
                .comment("Battery cost per second of effect duration.")
                .defineInRange("costPerSecond", 5, 1, 1000);

        COST_PER_LEVEL = builder
                .comment("Additional battery cost per effect level.")
                .defineInRange("costPerLevel", 80, 1, 10000);

        INSTANT_EFFECT_BASE_COST = builder
                .comment("Base battery cost for instantaneous effects.")
                .defineInRange("instantEffectBaseCost", 150, 1, 10000);

        AMETHYST_RECHARGE_PERCENT = builder
                .comment("Battery percentage restored by an Amethyst Shard.")
                .defineInRange("amethystRechargePercent", 50, 1, 100);

        ECHO_SHARD_COOLDOWN_SECONDS = builder
                .comment("Overclock/instability time in seconds reduced by an Echo Shard.")
                .defineInRange("echoShardCooldownSeconds", 150, 1, 3600);

        builder.pop();
        builder.comment("Red Zone overheating, collapse explosion, and Overclock behavior.")
                .push("overclock");

        RED_ZONE_PERCENT = builder
                .comment("Battery percentage below which the clock overheats and recharges much slower.")
                .defineInRange("redZonePercent", 25, 5, 50);

        MAX_OVERHEAT_USES = builder
                .comment("Consecutive uses in the Red Zone before a guaranteed explosion.")
                .defineInRange("maxOverheatUses", 3, 2, 10);

        OVERCLOCK_DURATION_SECONDS = builder
                .comment("Duration in seconds of the Post-Explosion Overclock state (default: 600 = 10 min).")
                .defineInRange("overclockDurationSeconds", 600, 30, 7200);

        INSTABILITY_PER_EXPLOSION = builder
                .comment("Chaos % accumulated on each explosion while overclocked.")
                .defineInRange("instabilityPerExplosion", 35, 10, 95);

        EXPLOSION_RADIUS = builder
                .comment("Explosion radius when the clock collapses.")
                .defineInRange("explosionRadius", 2.0, 0.5, 6.0);

        EXPLOSION_BREAKS_BLOCKS = builder
                .comment("Whether the collapse explosion can break surrounding blocks.")
                .define("explosionBreaksBlocks", true);

        builder.pop();
        builder.comment("Effect limits, targeting rules, and visual/audio toggles.")
                .push("effects");

        MAX_TARGET_RANGE = builder
                .comment("Maximum targeting distance in blocks (0 = unlimited in the same dimension).")
                .defineInRange("maxTargetRange", 64, 0, 10000);

        MAX_EFFECT_LEVEL = builder
                .comment("Maximum effect level allowed by the clock.")
                .defineInRange("maxEffectLevel", 10, 1, 255);

        MAX_EFFECT_DURATION = builder
                .comment("Maximum effect duration in seconds allowed by the clock.")
                .defineInRange("maxEffectDuration", 300, 1, 3600);

        ALLOW_CROSS_DIMENSION = builder
                .comment("Allow targeting entities across different dimensions.")
                .define("allowCrossDimension", false);

        ENABLE_EFFECT_PARTICLES = builder
                .comment("Show particles from effects applied by the Chaos Clock.")
                .define("enableEffectParticles", true);

        ENABLE_CLOCK_SOUNDS = builder
                .comment("Play sounds generated by the Chaos Clock.")
                .define("enableClockSounds", true);

        VANILLA_ONLY = builder
                .comment("If true, only allow vanilla Minecraft effects (blocks modded effects).")
                .define("vanillaOnly", false);

        builder.pop();
        builder.comment("Enable or disable specific Chaos Clock features.")
                .push("features");

        ALLOW_EFFECT_REMOVAL = builder
                .comment("Allow removing active effects from targets.")
                .define("allowEffectRemoval", true);

        ENABLE_QUICK_CAST = builder
                .comment("Allow quick-casting the last configured effect without opening the menu.")
                .define("enableQuickCast", true);

        ENABLE_QUICK_WHEEL = builder
                .comment("Allow using the 8-slot quick selection radial wheel.")
                .define("enableQuickWheel", true);

        builder.pop();
        builder.comment("General access and utility settings.")
                .push("general");

        ALLOW_OPEN_FROM_INVENTORY = builder
                .comment("Allow opening the Chaos Clock via hotkey from anywhere in the inventory (not just hands or Curios).")
                .define("allowOpenFromInventory", false);

        builder.pop();
        SPEC = builder.build();
    }

    // bateria
    public static int getMaxBattery() { return SPEC.isLoaded() ? MAX_BATTERY.get() : 1000; }
    public static int getPassiveRechargePerSecond() { return SPEC.isLoaded() ? PASSIVE_RECHARGE_PER_SECOND.get() : 10; }
    public static int getCostPerSecond() { return SPEC.isLoaded() ? COST_PER_SECOND.get() : 5; }
    public static int getCostPerLevel() { return SPEC.isLoaded() ? COST_PER_LEVEL.get() : 80; }
    public static int getInstantBaseCost() { return SPEC.isLoaded() ? INSTANT_EFFECT_BASE_COST.get() : 150; }
    public static int getAmethystRechargePercent() { return SPEC.isLoaded() ? AMETHYST_RECHARGE_PERCENT.get() : 50; }
    public static int getEchoShardCooldownSeconds() { return SPEC.isLoaded() ? ECHO_SHARD_COOLDOWN_SECONDS.get() : 150; }

    // overclOck
    public static int getRedZonePercent() { return SPEC.isLoaded() ? RED_ZONE_PERCENT.get() : 25; }
    public static int getMaxOverheatUses() { return SPEC.isLoaded() ? MAX_OVERHEAT_USES.get() : 3; }
    public static int getOverclockDurationSeconds() { return SPEC.isLoaded() ? OVERCLOCK_DURATION_SECONDS.get() : 600; }
    public static int getInstabilityPerExplosion() { return SPEC.isLoaded() ? INSTABILITY_PER_EXPLOSION.get() : 35; }
    public static float getExplosionRadius() { return SPEC.isLoaded() ? EXPLOSION_RADIUS.get().floatValue() : 2.0f; }
    public static boolean doesExplosionBreakBlocks() { return !SPEC.isLoaded() || EXPLOSION_BREAKS_BLOCKS.get(); }

    // efeitos
    public static int getMaxTargetRange() { return SPEC.isLoaded() ? MAX_TARGET_RANGE.get() : 64; }
    public static int getMaxEffectLevel() { return SPEC.isLoaded() ? MAX_EFFECT_LEVEL.get() : 10; }
    public static int getMaxEffectDuration() { return SPEC.isLoaded() ? MAX_EFFECT_DURATION.get() : 300; }
    public static boolean allowCrossDimension() { return SPEC.isLoaded() && ALLOW_CROSS_DIMENSION.get(); }
    public static boolean enableEffectParticles() { return !SPEC.isLoaded() || ENABLE_EFFECT_PARTICLES.get(); }
    public static boolean enableClockSounds() { return !SPEC.isLoaded() || ENABLE_CLOCK_SOUNDS.get(); }
    public static boolean isVanillaOnly() { return SPEC.isLoaded() && VANILLA_ONLY.get(); }

    // features
    public static boolean allowEffectRemoval() { return !SPEC.isLoaded() || ALLOW_EFFECT_REMOVAL.get(); }
    public static boolean enableQuickCast() { return !SPEC.isLoaded() || ENABLE_QUICK_CAST.get(); }
    public static boolean enableQuickWheel() { return !SPEC.isLoaded() || ENABLE_QUICK_WHEEL.get(); }

    // geral
    public static boolean allowOpenFromInventory() { return SPEC.isLoaded() && ALLOW_OPEN_FROM_INVENTORY.get(); }
}