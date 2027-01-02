package com.ainysecs.ainychaotic.network;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.ainysecs.ainychaotic.AinyChaotic;
import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.compat.CuriosCompat;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.item.ChaosClockItem;
import com.ainysecs.ainychaotic.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ApplyEffectPayload(
        ResourceLocation effectId,
        boolean isPlayerTarget,
        UUID targetPlayerUuid,
        int targetEntityId,
        int level,
        int durationSeconds
) implements CustomPacketPayload {
    public static final ResourceKey<DamageType> CHAOS_OVERHEAT_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "chaos_overheat")
    );
    public static final CustomPacketPayload.Type<ApplyEffectPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(AinyChaotic.MODID, "apply_effect"));
    public static final StreamCodec<ByteBuf, ApplyEffectPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ApplyEffectPayload::effectId,
            ByteBufCodecs.BOOL, ApplyEffectPayload::isPlayerTarget,
            UUIDUtil.STREAM_CODEC, ApplyEffectPayload::targetPlayerUuid,
            ByteBufCodecs.VAR_INT, ApplyEffectPayload::targetEntityId,
            ByteBufCodecs.VAR_INT, ApplyEffectPayload::level,
            ByteBufCodecs.VAR_INT, ApplyEffectPayload::durationSeconds,
            ApplyEffectPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static DamageSource createChaosOverheatSource(ServerLevel level) {
        return level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(CHAOS_OVERHEAT_DAMAGE)
                .map(DamageSource::new)
                .orElseGet(() -> level.damageSources().magic());
    }

    private static void playClockSound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        if (!ChaosClockConfig.enableClockSounds()) return;
        level.playSound(null, pos, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void handleOnServer(ApplyEffectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) return;

            ItemStack clockStack = findUsableClock(sender);
            if (clockStack.isEmpty()) return;

            ServerLevel serverLevel = sender.serverLevel();
            boolean isCreative = ChaosClockItem.isCreativeClock(clockStack);
            if (!isCreative && sender.getCooldowns().isOnCooldown(clockStack.getItem())) {
                if (ChaosClockConfig.getCastCooldownSeconds() > 0) {
                    sender.displayClientMessage(
                            Component.translatable("message.ainychaotic.on_cooldown").withStyle(ChatFormatting.YELLOW), true);
                    playClockSound(serverLevel, sender.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.45f, 1.1f);
                }
                return;
            }

            Optional<Holder.Reference<MobEffect>> effectOpt = BuiltInRegistries.MOB_EFFECT.getHolder(payload.effectId());
            if (effectOpt.isEmpty()) return;

            long now = serverLevel.getGameTime();
            var server = sender.getServer();
            if (server == null) return;

            if (ChaosClockConfig.isVanillaOnly() && !"minecraft".equals(payload.effectId().getNamespace())) {
                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.vanilla_only").withStyle(ChatFormatting.RED), true);
                playClockSound(serverLevel, sender.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 0.8f);
                return;
            }

            if (ChaosClockConfig.isEffectBlacklisted(payload.effectId())) {
                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.effect_blacklisted").withStyle(ChatFormatting.RED), true);
                playClockSound(serverLevel, sender.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 0.8f);
                return;
            }

            // 1. VALIDAÇÃO DO ALVO
            LivingEntity requestedTarget = null;
            if (payload.isPlayerTarget()) {
                ServerPlayer targetPlayer = server.getPlayerList().getPlayer(payload.targetPlayerUuid());
                if (targetPlayer != null && targetPlayer.isAlive() && !targetPlayer.isSpectator()) {
                    requestedTarget = targetPlayer;
                }
            } else {
                Entity ent = serverLevel.getEntity(payload.targetEntityId());
                if (ent instanceof Mob mob && mob.isAlive() && !mob.isSpectator()) {
                    requestedTarget = mob;
                }
            }

            if (requestedTarget == null) {
                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.target_invalid").withStyle(ChatFormatting.RED), true);
                playClockSound(serverLevel, sender.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 0.8f);
                return;
            }

            // Validação de dimensão e alcance
            int maxRange = ChaosClockConfig.getMaxTargetRange();
            if (requestedTarget != sender) {
                boolean sameDimension = requestedTarget.level() == serverLevel;
                boolean blockedByDimension = !sameDimension && !ChaosClockConfig.allowCrossDimension();
                boolean blockedByRange = sameDimension && maxRange > 0
                        && sender.distanceToSqr(requestedTarget) > (double) maxRange * maxRange;

                if (blockedByDimension || blockedByRange) {
                    sender.displayClientMessage(
                            Component.translatable("message.ainychaotic.out_of_range", maxRange).withStyle(ChatFormatting.RED), true);
                    playClockSound(serverLevel, sender.blockPosition(), SoundEvents.BEACON_DEACTIVATE, 0.5f, 0.8f);
                    return;
                }
            }

            ClockBattery battery = isCreative ? ClockBattery.full() : ChaosClockItem.getBattery(clockStack);
            int currentCharge = battery.getEffectiveCharge(now);
            int currentHeat = isCreative ? 0 : battery.getEffectiveOverheat(now);
            int currentChaos = isCreative ? 0 : battery.getEffectiveInstability(now);
            boolean isOverclocked = !isCreative && battery.isOverclocked(now);

            Holder<MobEffect> finalEffect = effectOpt.get();
            LivingEntity finalTarget = requestedTarget;

            // --- 2. SEGURANÇA DE ALIADOS ---
            boolean isHarmful = finalEffect.value().getCategory() == MobEffectCategory.HARMFUL;
            if (!isOverclocked && isHarmful && requestedTarget != sender) {
                if (ChaosClockItem.isAlly(sender, requestedTarget)) {
                    sender.displayClientMessage(
                            Component.translatable("message.ainychaotic.ally_protected", requestedTarget.getDisplayName())
                                    .withStyle(ChatFormatting.AQUA), true);
                    playClockSound(serverLevel, sender.blockPosition(), SoundEvents.SHIELD_BLOCK, 0.75f, 1.2f);
                    return;
                }
                if (requestedTarget instanceof ServerPlayer && !server.isPvpAllowed()) {
                    sender.displayClientMessage(
                            Component.translatable("message.ainychaotic.pvp_disabled").withStyle(ChatFormatting.RED), true);
                    playClockSound(serverLevel, sender.blockPosition(), SoundEvents.SHIELD_BLOCK, 0.7f, 0.9f);
                    return;
                }
            }

            int safeLevel = Math.clamp(payload.level(), 1, ChaosClockConfig.getMaxEffectLevel());
            int safeSeconds = Math.clamp(payload.durationSeconds(), 1, ChaosClockConfig.getMaxEffectDuration());
            int cost = 0;

            if (!isCreative) {
                int maxBattery = ChaosClockConfig.getMaxBattery();
                cost = ChaosClockItem.calculateCost(finalEffect.value(), safeLevel, safeSeconds, currentChaos);

                if (cost > maxBattery) {
                    sender.displayClientMessage(
                            Component.translatable("message.ainychaotic.cost_exceeds_max", cost, maxBattery)
                                    .withStyle(ChatFormatting.RED), true);
                    return;
                }

                int cooldownTicks = Math.max(10, ChaosClockConfig.getCastCooldownSeconds() * 20);
                sender.getCooldowns().addCooldown(clockStack.getItem(), cooldownTicks);
            }

            RandomSource random = serverLevel.random;

            // 3. ESTADO OVERCLOCK
            boolean chaosTriggered = false;
            boolean bonusTriggered = false;
            int bonusLevels = 0;

            if (isOverclocked) {
                float bonusChance = Math.min(0.45f, currentChaos / 200.0f);
                if (random.nextFloat() < bonusChance) {
                    bonusLevels = random.nextFloat() < 0.35f ? 2 : 1;
                    safeLevel = Math.min(255, safeLevel + bonusLevels);
                    bonusTriggered = true;
                }

                if (random.nextInt(100) < currentChaos) {
                    chaosTriggered = true;
                    int roll = random.nextInt(100);
                    boolean scrambleEffect = roll < 45 || (currentChaos >= 60 && roll >= 80);
                    boolean scrambleTarget = roll >= 45;

                    if (scrambleEffect) {
                        List<Holder.Reference<MobEffect>> allEffects = BuiltInRegistries.MOB_EFFECT.holders()
                                .filter(h -> !ChaosClockConfig.isVanillaOnly()
                                        || "minecraft".equals(h.key().location().getNamespace()))
                                .filter(h -> !ChaosClockConfig.isEffectBlacklisted(h.key().location()))
                                .toList();
                        if (!allEffects.isEmpty()) {
                            finalEffect = allEffects.get(random.nextInt(allEffects.size()));
                            if (finalEffect.value().isInstantenous()) {
                                safeLevel = Math.min(safeLevel, 3);
                            }
                        }
                    }

                    if (scrambleTarget) {
                        finalTarget = pickChaosTarget(sender, requestedTarget, serverLevel, random);
                    }
                }
            }

            // --- 4. APLICA O EFEITO ---
            int durationTicks = finalEffect.value().isInstantenous() ? 1 : safeSeconds * 20;
            boolean showParticles = ChaosClockConfig.enableEffectParticles();
            finalTarget.addEffect(new MobEffectInstance(finalEffect, durationTicks, safeLevel - 1, false, showParticles, true));
            if (showParticles) {
                spawnApplyParticles(serverLevel, sender, finalTarget, finalEffect.value(), chaosTriggered);
            }
            playApplySounds(serverLevel, sender, finalTarget, finalEffect.value(), chaosTriggered);

            if (chaosTriggered) {
                sender.displayClientMessage(
                        Component.empty()
                                .append(Component.literal("!!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.OBFUSCATED))
                                .append(Component.translatable("message.ainychaotic.chaos_triggered",
                                                finalEffect.value().getDisplayName(), safeLevel, finalTarget.getDisplayName())
                                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                                .append(Component.literal("!!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.OBFUSCATED)),
                        true
                );
            } else if (bonusTriggered) {
                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.bonus_surge",
                                        finalEffect.value().getDisplayName(), safeLevel, bonusLevels, finalTarget.getDisplayName())
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                        true
                );
            } else {
                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.applied_clean",
                                        finalEffect.value().getDisplayName(), safeLevel, finalTarget.getDisplayName())
                                .withStyle(ChatFormatting.GREEN),
                        true
                );
            }

            if (finalTarget instanceof ServerPlayer targetPlayer && targetPlayer != sender) {
                targetPlayer.displayClientMessage(
                        Component.translatable("message.ainychaotic.target_notified",
                                        finalEffect.value().getDisplayName(), safeLevel)
                                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC),
                        true
                );
            }

            // --- 5. BATERIA, AVISO E EXPLOSÃO ---
            if (isCreative) {
                return;
            }

            boolean drainedPastZero = cost >= currentCharge;
            int remainingCharge = Math.max(0, currentCharge - cost);
            boolean inRedZone = ChaosClockItem.isInRedZone(remainingCharge);

            if (drainedPastZero || remainingCharge == 0) {
                triggerChaosExplosion(sender, serverLevel, clockStack, battery, now, random);
                return;
            }

            long keepOverclockEnd = isOverclocked ? battery.overclockEndGameTime() : 0L;
            int keepChaos = isOverclocked ? currentChaos : 0;

            if (inRedZone) {
                int nextHeat = currentHeat + 1;
                int maxHeat = ChaosClockConfig.getMaxOverheatUses();

                boolean randomBoom = (nextHeat == maxHeat - 1) && random.nextFloat() < 0.35f;
                if (nextHeat >= maxHeat || randomBoom) {
                    triggerChaosExplosion(sender, serverLevel, clockStack, battery, now, random);
                    return;
                }

                float baseOverheatDmg = ChaosClockConfig.getOverheatDamage();
                if (baseOverheatDmg > 0.0f) {
                    float burnDamage = baseOverheatDmg * nextHeat;
                    sender.hurt(createChaosOverheatSource(serverLevel), burnDamage);
                    sender.igniteForSeconds(2.0f * nextHeat);
                }

                serverLevel.sendParticles(ParticleTypes.FLAME,
                        sender.getX(), sender.getY() + 1.0, sender.getZ(),
                        14 * nextHeat, 0.35, 0.4, 0.35, 0.06);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        sender.getX(), sender.getY() + 1.0, sender.getZ(),
                        8 * nextHeat, 0.3, 0.3, 0.3, 0.03);
                playClockSound(serverLevel, sender.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.9f, 0.9f);
                playClockSound(serverLevel, sender.blockPosition(), SoundEvents.FIRECHARGE_USE, 0.65f, 1.2f);

                sender.displayClientMessage(
                        Component.translatable("message.ainychaotic.overheating", nextHeat, maxHeat)
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        true
                );

                ChaosClockItem.setBattery(clockStack,
                        new ClockBattery(remainingCharge, now, keepOverclockEnd, nextHeat, keepChaos));
            } else {
                ChaosClockItem.setBattery(clockStack,
                        new ClockBattery(remainingCharge, now, keepOverclockEnd, 0, keepChaos));
            }
        });
    }

    private static void playApplySounds(
            ServerLevel level,
            ServerPlayer caster,
            LivingEntity target,
            MobEffect effect,
            boolean chaos
    ) {
        if (!ChaosClockConfig.enableClockSounds()) return;

        if (chaos) {
            playClockSound(level, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, 0.85f, 0.7f);
            playClockSound(level, caster.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, 0.7f, 0.8f);
        } else if (effect.getCategory() == MobEffectCategory.HARMFUL) {
            playClockSound(level, caster.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, 0.8f, 1.15f);
            playClockSound(level, caster.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, 0.75f, 0.85f);
        } else {
            playClockSound(level, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.35f);
            playClockSound(level, caster.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, 0.8f, 1.2f);
        }

        if (target != caster && target.level() instanceof ServerLevel targetLevel) {
            playClockSound(targetLevel, target.blockPosition(),
                    effect.getCategory() == MobEffectCategory.HARMFUL
                            ? SoundEvents.ILLUSIONER_CAST_SPELL
                            : SoundEvents.AMETHYST_BLOCK_CHIME,
                    0.85f, 1.1f);
        }
    }

    private static void triggerChaosExplosion(
            ServerPlayer sender,
            ServerLevel level,
            ItemStack clockStack,
            ClockBattery oldBattery,
            long now,
            RandomSource random
    ) {
        // 1. Dano verdadeiro (Ola novamente, Amphoreus!)
        float baseOverheatDmg = ChaosClockConfig.getOverheatDamage();
        if (baseOverheatDmg > 0.0f) {
            sender.hurt(createChaosOverheatSource(level), baseOverheatDmg * 2.0f);
        }

        float radius = ChaosClockConfig.getExplosionRadius();
        boolean causesFire = ChaosClockConfig.doesExplosionCauseFire();
        Level.ExplosionInteraction interaction = ChaosClockConfig.doesExplosionBreakBlocks()
                ? Level.ExplosionInteraction.TNT
                : Level.ExplosionInteraction.NONE;

        if (radius > 0.0f) {
            level.explode(null, sender.getX(), sender.getY() + 0.5, sender.getZ(), radius, causesFire, interaction);
        }

        BlockPos origin = sender.blockPosition();
        if (causesFire) {
            sender.igniteForSeconds(5.0f);
            for (int i = 0; i < 6; i++) {
                BlockPos pos = origin.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
                if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                    level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                }
            }
        }

        // 2. Partículas e sons
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                sender.getX(), sender.getY() + 1.0, sender.getZ(), 35, 0.8, 0.6, 0.8, 0.12);
        level.sendParticles(ParticleTypes.PORTAL,
                sender.getX(), sender.getY() + 1.0, sender.getZ(), 50, 0.8, 0.8, 0.8, 0.5);
        playClockSound(level, origin, SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.3f);
        playClockSound(level, origin, SoundEvents.GENERIC_EXTINGUISH_FIRE, 1.0f, 0.6f);

        // 3. Debuff aleatório
        List<Holder.Reference<MobEffect>> harmfulEffects = BuiltInRegistries.MOB_EFFECT.holders()
                .filter(h -> h.value().getCategory() == MobEffectCategory.HARMFUL)
                .filter(h -> !ChaosClockConfig.isVanillaOnly()
                        || "minecraft".equals(h.key().location().getNamespace()))
                .filter(h -> !ChaosClockConfig.isEffectBlacklisted(h.key().location()))
                .toList();

        Component debuffName = Component.literal("Chaos");
        if (!harmfulEffects.isEmpty()) {
            Holder.Reference<MobEffect> badEffect = harmfulEffects.get(random.nextInt(harmfulEffects.size()));
            debuffName = badEffect.value().getDisplayName();
            boolean showParticles = ChaosClockConfig.enableEffectParticles();
            if (badEffect.value().isInstantenous()) {
                sender.addEffect(new MobEffectInstance(badEffect, 1, 1, false, showParticles, true));
            } else {
                int seconds = 25 + random.nextInt(21);
                int amp = 2 + random.nextInt(2);
                sender.addEffect(new MobEffectInstance(badEffect, seconds * 20, amp, false, showParticles, true));
            }
        }

        // 4. Overclock
        int overclockSec = ChaosClockConfig.getOverclockDurationSeconds();
        int currentChaos = oldBattery.getEffectiveInstability(now);
        int nextChaos = overclockSec > 0
                ? Math.min(100, currentChaos + ChaosClockConfig.getInstabilityPerExplosion())
                : 0;
        long overclockEnd = overclockSec > 0 ? now + (overclockSec * 20L) : 0L;

        ChaosClockItem.setBattery(clockStack, new ClockBattery(0, now, overclockEnd, 0, nextChaos));

        sender.displayClientMessage(
                Component.translatable("message.ainychaotic.collapse",
                                debuffName, nextChaos, ChaosClockItem.formatTime(overclockSec))
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                true
        );
    }

    private static LivingEntity pickChaosTarget(
            ServerPlayer sender,
            LivingEntity requestedTarget,
            ServerLevel level,
            RandomSource random
    ) {
        double radius = ChaosClockConfig.getMaxTargetRange() > 0
                ? Math.min(48.0, ChaosClockConfig.getMaxTargetRange())
                : 48.0;
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                sender.getBoundingBox().inflate(radius),
                e -> (e instanceof Player || e instanceof Mob)
                        && e != requestedTarget
                        && e.isAlive()
                        && !e.isSpectator()
        );
        if (!candidates.isEmpty()) {
            return candidates.get(random.nextInt(candidates.size()));
        }
        return sender;
    }

    private static void spawnApplyParticles(
            ServerLevel level,
            ServerPlayer caster,
            LivingEntity target,
            MobEffect effect,
            boolean chaos
    ) {
        level.sendParticles(chaos ? ParticleTypes.WITCH : ParticleTypes.PORTAL,
                caster.getX(), caster.getY() + 1.0, caster.getZ(),
                18, 0.35, 0.4, 0.35, 0.15);

        if (target.level() instanceof ServerLevel targetLevel) {
            var particle = chaos ? ParticleTypes.WITCH
                    : (effect.isBeneficial() ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CRIMSON_SPORE);
            targetLevel.sendParticles(particle,
                    target.getX(), target.getY() + 1.0, target.getZ(),
                    22, 0.45, 0.55, 0.45, 0.08);
        }
    }

    private static ItemStack findUsableClock(ServerPlayer player) {
        return CuriosCompat.findFirstUsable(
                player,
                ChaosClockConfig.allowOpenFromInventory(),
                ModItems.CREATIVE_CHAOS_CLOCK.get(),
                ModItems.CHAOS_CLOCK.get()
        ).orElse(ItemStack.EMPTY);
    }
}