package com.ainysecs.ainychaotic.config.server;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public class ChaosClockConfig {
    public static final ModConfigSpec SPEC;

    // bateria
    public static final ModConfigSpec.IntValue MAX_BATTERY;
    public static final ModConfigSpec.IntValue PASSIVE_RECHARGE_PER_SECOND;
    public static final ModConfigSpec.IntValue COST_PER_SECOND;
    public static final ModConfigSpec.IntValue COST_PER_LEVEL;
    public static final ModConfigSpec.IntValue INSTANT_EFFECT_BASE_COST;
    public static final ModConfigSpec.IntValue ECHO_SHARD_RECHARGE_PERCENT;
    public static final ModConfigSpec.IntValue AMETHYST_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue AMETHYST_INSTABILITY_REDUCTION;

    // overclock
    public static final ModConfigSpec.IntValue RED_ZONE_PERCENT;
    public static final ModConfigSpec.IntValue MAX_OVERHEAT_USES;
    public static final ModConfigSpec.DoubleValue OVERHEAT_DAMAGE;
    public static final ModConfigSpec.IntValue OVERCLOCK_DURATION_SECONDS;
    public static final ModConfigSpec.IntValue INSTABILITY_PER_EXPLOSION;
    public static final ModConfigSpec.DoubleValue EXPLOSION_RADIUS;
    public static final ModConfigSpec.BooleanValue EXPLOSION_BREAKS_BLOCKS;
    public static final ModConfigSpec.BooleanValue EXPLOSION_CAUSES_FIRE;

    // efeitos
    public static final ModConfigSpec.IntValue MAX_TARGET_RANGE;
    public static final ModConfigSpec.IntValue MAX_EFFECT_LEVEL;
    public static final ModConfigSpec.IntValue MAX_EFFECT_DURATION;
    public static final ModConfigSpec.IntValue CAST_COOLDOWN_SECONDS;
    public static final ModConfigSpec.BooleanValue ALLOW_CROSS_DIMENSION;
    public static final ModConfigSpec.BooleanValue ENABLE_EFFECT_PARTICLES;
    public static final ModConfigSpec.BooleanValue ENABLE_CLOCK_SOUNDS;
    public static final ModConfigSpec.BooleanValue VANILLA_ONLY;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> EFFECT_BLACKLIST;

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
                .defineInRange("maxBattery", 1000, 1, 10000000);

        PASSIVE_RECHARGE_PER_SECOND = builder
                .comment("Base passive battery recharge per second (0 disables passive recharge).")
                .defineInRange("passiveRechargePerSecond", 10, 0, 1000000);

        COST_PER_SECOND = builder
                .comment("Battery cost per second of effect duration.")
                .defineInRange("costPerSecond", 5, 0, 1000000);

        COST_PER_LEVEL = builder
                .comment("Additional battery cost per effect level.")
                .defineInRange("costPerLevel", 80, 0, 1000000);

        INSTANT_EFFECT_BASE_COST = builder
                .comment("Base battery cost for instantaneous effects.")
                .defineInRange("instantEffectBaseCost", 150, 0, 1000000);

        ECHO_SHARD_RECHARGE_PERCENT = builder
                .comment("Battery percentage restored by an Echo Shard on the anvil.")
                .defineInRange("echoShardRechargePercent", 50, 0, 100);

        AMETHYST_COOLDOWN_SECONDS = builder
                .comment("Overclock/instability time in seconds reduced by an Amethyst Shard on the anvil.")
                .defineInRange("amethystCooldownSeconds", 150, 0, 86400);

        AMETHYST_INSTABILITY_REDUCTION = builder
                .comment("Instability (Chaos %) reduced by an Amethyst Shard on the anvil.")
                .defineInRange("amethystInstabilityReduction", 25, 0, 100);

        builder.pop();
        builder.comment("Red Zone overheating, collapse explosion, and Overclock behavior.")
                .push("overclock");

        RED_ZONE_PERCENT = builder
                .comment("Battery percentage below which the clock overheats and recharges much slower (0 disables Red Zone).")
                .defineInRange("redZonePercent", 25, 0, 99);

        MAX_OVERHEAT_USES = builder
                .comment("Consecutive uses in the Red Zone before a guaranteed explosion.")
                .defineInRange("maxOverheatUses", 3, 1, 100);

        OVERHEAT_DAMAGE = builder
                .comment("True damage dealt per use in the Red Zone (0.0 disables burn damage).")
                .defineInRange("overheatDamage", 2.5, 0.0, 100.0);

        OVERCLOCK_DURATION_SECONDS = builder
                .comment("Duration in seconds of the Post-Explosion Overclock state (0 disables Overclock).")
                .defineInRange("overclockDurationSeconds", 600, 0, 86400);

        INSTABILITY_PER_EXPLOSION = builder
                .comment("Chaos % accumulated on each explosion while overclocked.")
                .defineInRange("instabilityPerExplosion", 35, 0, 100);

        EXPLOSION_RADIUS = builder
                .comment("Explosion radius when the clock collapses (0.0 disables explosion).")
                .defineInRange("explosionRadius", 2.0, 0.0, 20.0);

        EXPLOSION_BREAKS_BLOCKS = builder
                .comment("Whether the collapse explosion can break surrounding blocks.")
                .define("explosionBreaksBlocks", true);

        EXPLOSION_CAUSES_FIRE = builder
                .comment("Whether the collapse explosion can ignite surrounding blocks with fire.")
                .define("explosionCausesFire", true);

        builder.pop();
        builder.comment("Effect limits, targeting rules, and visual/audio toggles.")
                .push("effects");

        MAX_TARGET_RANGE = builder
                .comment("Maximum targeting distance in blocks (0 = unlimited in the same dimension).")
                .defineInRange("maxTargetRange", 64, 0, 100000);

        MAX_EFFECT_LEVEL = builder
                .comment("Maximum effect level allowed by the clock.")
                .defineInRange("maxEffectLevel", 10, 1, 255);

        MAX_EFFECT_DURATION = builder
                .comment("Maximum effect duration in seconds allowed by the clock.")
                .defineInRange("maxEffectDuration", 300, 1, 999999);

        CAST_COOLDOWN_SECONDS = builder
                .comment("Cooldown in seconds between Chaos Clock casts (0 disables cooldown).")
                .defineInRange("castCooldownSeconds", 0, 0, 3600);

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

        EFFECT_BLACKLIST = builder
                .comment("List of effect IDs blocked from being used by the Chaos Clock (e.g., \"minecraft:instant_damage\").")
                .defineListAllowEmpty("effectBlacklist", List.of(), () -> "",
                        obj -> obj instanceof String s && ResourceLocation.tryParse(s) != null);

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
    public static int getEchoShardRechargePercent() { return SPEC.isLoaded() ? ECHO_SHARD_RECHARGE_PERCENT.get() : 50; }
    public static int getAmethystCooldownSeconds() { return SPEC.isLoaded() ? AMETHYST_COOLDOWN_SECONDS.get() : 150; }
    public static int getAmethystInstabilityReduction() { return SPEC.isLoaded() ? AMETHYST_INSTABILITY_REDUCTION.get() : 25; }

    // overclock
    public static int getRedZonePercent() { return SPEC.isLoaded() ? RED_ZONE_PERCENT.get() : 25; }
    public static int getMaxOverheatUses() { return SPEC.isLoaded() ? MAX_OVERHEAT_USES.get() : 3; }
    public static float getOverheatDamage() { return SPEC.isLoaded() ? OVERHEAT_DAMAGE.get().floatValue() : 2.5f; }
    public static int getOverclockDurationSeconds() { return SPEC.isLoaded() ? OVERCLOCK_DURATION_SECONDS.get() : 600; }
    public static int getInstabilityPerExplosion() { return SPEC.isLoaded() ? INSTABILITY_PER_EXPLOSION.get() : 35; }
    public static float getExplosionRadius() { return SPEC.isLoaded() ? EXPLOSION_RADIUS.get().floatValue() : 2.0f; }
    public static boolean doesExplosionBreakBlocks() { return !SPEC.isLoaded() || EXPLOSION_BREAKS_BLOCKS.get(); }
    public static boolean doesExplosionCauseFire() { return !SPEC.isLoaded() || EXPLOSION_CAUSES_FIRE.get(); }

    // efeitos
    public static int getMaxTargetRange() { return SPEC.isLoaded() ? MAX_TARGET_RANGE.get() : 64; }
    public static int getMaxEffectLevel() { return SPEC.isLoaded() ? MAX_EFFECT_LEVEL.get() : 10; }
    public static int getMaxEffectDuration() { return SPEC.isLoaded() ? MAX_EFFECT_DURATION.get() : 300; }
    public static int getCastCooldownSeconds() { return SPEC.isLoaded() ? CAST_COOLDOWN_SECONDS.get() : 0; }
    public static boolean allowCrossDimension() { return SPEC.isLoaded() && ALLOW_CROSS_DIMENSION.get(); }
    public static boolean enableEffectParticles() { return !SPEC.isLoaded() || ENABLE_EFFECT_PARTICLES.get(); }
    public static boolean enableClockSounds() { return !SPEC.isLoaded() || ENABLE_CLOCK_SOUNDS.get(); }
    public static boolean isVanillaOnly() { return SPEC.isLoaded() && VANILLA_ONLY.get(); }
    public static List<? extends String> getEffectBlacklist() { return SPEC.isLoaded() ? EFFECT_BLACKLIST.get() : List.of(); }
    public static boolean isEffectBlacklisted(ResourceLocation effectId) {
        if (effectId == null) return false;
        String idStr = effectId.toString();
        for (String entry : getEffectBlacklist()) {
            if (idStr.equals(entry)) return true;
        }
        return false;
    }

    // features
    public static boolean allowEffectRemoval() { return !SPEC.isLoaded() || ALLOW_EFFECT_REMOVAL.get(); }
    public static boolean enableQuickCast() { return !SPEC.isLoaded() || ENABLE_QUICK_CAST.get(); }
    public static boolean enableQuickWheel() { return !SPEC.isLoaded() || ENABLE_QUICK_WHEEL.get(); }

    // geral
    public static boolean allowOpenFromInventory() { return SPEC.isLoaded() && ALLOW_OPEN_FROM_INVENTORY.get(); }
}