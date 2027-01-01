package com.ainysecs.ainychaotic.item;

import java.util.List;
import java.util.function.LongSupplier;
import com.ainysecs.ainychaotic.config.server.ChaosClockConfig;
import com.ainysecs.ainychaotic.component.ClockBattery;
import com.ainysecs.ainychaotic.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class ChaosClockItem extends Item {
    public static Runnable openScreenAction = () -> {};
    public static LongSupplier clientGameTimeSupplier = () -> 0L;
    private final boolean creative;
    public ChaosClockItem(Properties properties) {
        this(properties, false);
    }

    public ChaosClockItem(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;
    }

    public boolean isCreative() {
        return this.creative;
    }

    public static boolean isCreativeClock(ItemStack stack) {
        return stack.getItem() instanceof ChaosClockItem clock && clock.isCreative();
    }

    public static boolean isAnyChaosClock(ItemStack stack) {
        return stack.getItem() instanceof ChaosClockItem;
    }

    public static ClockBattery getBattery(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.BATTERY.get(), ClockBattery.full());
    }

    public static void setBattery(ItemStack stack, ClockBattery battery) {
        stack.set(ModDataComponents.BATTERY.get(), battery);
    }

    public static int getRedZoneCharge() {
        return Math.round(ChaosClockConfig.getMaxBattery() * (ChaosClockConfig.getRedZonePercent() / 100.0f));
    }

    public static boolean isInRedZone(int charge) {
        return charge <= getRedZoneCharge();
    }

    public static boolean isAlly(Player sender, LivingEntity target) {
        if (target == sender) return false;
        if (sender.isAlliedTo(target)) return true;
        return target instanceof OwnableEntity ownable && sender.getUUID().equals(ownable.getOwnerUUID());
    }

    public static int calculateCost(MobEffect effect, int level, int durationSeconds, int instability) {
        int safeLevel = Math.max(1, level);
        int safeSeconds = Math.max(1, durationSeconds);
        int rawCost;
        if (effect.isInstantenous()) {
            rawCost = ChaosClockConfig.getInstantBaseCost() + (safeLevel * ChaosClockConfig.getCostPerLevel());
        } else {
            int durationCost = safeSeconds * ChaosClockConfig.getCostPerSecond();
            int levelCost = safeLevel * ChaosClockConfig.getCostPerLevel();
            rawCost = Math.round((durationCost + levelCost) * (1.0f + (safeLevel - 1) * 0.25f));
        }
        if (instability > 0) {
            float discount = (Math.clamp(instability, 0, 100) / 100.0f) * 0.35f;
            rawCost = Math.max(10, Math.round(rawCost * (1.0f - discount)));
        }
        return rawCost;
    }

    public static String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public static void tickAmbientEffects(ItemStack stack, Level level, Entity entity) {
        if (isCreativeClock(stack) || level.isClientSide || level.getGameTime() % 20 != 0) {
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        long now = level.getGameTime();
        ClockBattery battery = getBattery(stack);
        int heat = battery.getEffectiveOverheat(now);
        boolean overclocked = battery.isOverclocked(now);

        if (heat > 0) {
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    entity.getX(), entity.getY() + 1.0, entity.getZ(),
                    4, 0.25, 0.2, 0.25, 0.01);
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    entity.getX(), entity.getY() + 1.0, entity.getZ(),
                    2, 0.2, 0.15, 0.2, 0.01);
            if (ChaosClockConfig.enableClockSounds()) {
                level.playSound(null, entity.blockPosition(),
                        SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.22f, 1.4f + heat * 0.25f);
            }
        } else if (overclocked && level.random.nextFloat() < 0.45f) {
            serverLevel.sendParticles(ParticleTypes.WITCH,
                    entity.getX(), entity.getY() + 1.0, entity.getZ(),
                    3, 0.3, 0.3, 0.3, 0.02);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        int color = this.creative ? 0x00E5FF : 0xFF1E56;
        return Component.translatable(this.getDescriptionId(stack))
                .withStyle(s -> s.withColor(color).withBold(true).withItalic(false));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide) {
            openScreenAction.run();
        } else if (ChaosClockConfig.enableClockSounds()) {
            float pitch = (!this.creative && getBattery(stack).isOverclocked(level.getGameTime())) ? 0.7f : 1.35f;
            level.playSound(null, player.blockPosition(),
                    SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.35f, pitch);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        boolean held = isSelected || (entity instanceof Player p && p.getOffhandItem() == stack);
        if (!held) {
            return;
        }
        tickAmbientEffects(stack, level, entity);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        if (this.creative) {
            return false;
        }
        long now = clientGameTimeSupplier.getAsLong();
        ClockBattery battery = getBattery(stack);
        return battery.isOverclocked(now) || battery.getEffectiveCharge(now) < ChaosClockConfig.getMaxBattery();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long now = clientGameTimeSupplier.getAsLong();
        ClockBattery battery = getBattery(stack);
        float ratio = (float) battery.getEffectiveCharge(now) / Math.max(1, ChaosClockConfig.getMaxBattery());
        return Math.round(Mth.clamp(ratio, 0.0f, 1.0f) * 13.0f);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        long now = clientGameTimeSupplier.getAsLong();
        ClockBattery battery = getBattery(stack);
        int charge = battery.getEffectiveCharge(now);
        if (battery.isOverclocked(now)) return 0xD946EF;
        if (isInRedZone(charge) || battery.getEffectiveOverheat(now) > 0) return 0xFF3322;
        float ratio = (float) charge / Math.max(1, ChaosClockConfig.getMaxBattery());
        return ratio > 0.5f ? 0x39FF14 : 0xFFD000;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (this.creative) {
            tooltip.add(Component.translatable("tooltip.ainychaotic.creative_battery")
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.ainychaotic.creative_no_penalties")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }

        long now = context.level() != null ? context.level().getGameTime() : clientGameTimeSupplier.getAsLong();
        ClockBattery battery = getBattery(stack);
        int max = ChaosClockConfig.getMaxBattery();
        int charge = battery.getEffectiveCharge(now);
        int heat = battery.getEffectiveOverheat(now);
        int pct = Math.round((charge * 100.0f) / Math.max(1, max));
        ChatFormatting batColor = isInRedZone(charge) ? ChatFormatting.RED
                : (pct <= 50 ? ChatFormatting.GOLD : ChatFormatting.GREEN);
        tooltip.add(Component.translatable("tooltip.ainychaotic.battery", pct, charge, max).withStyle(batColor));

        if (heat > 0) {
            tooltip.add(Component.translatable("tooltip.ainychaotic.overheated", heat, ChaosClockConfig.getMaxOverheatUses())
                    .withStyle(ChatFormatting.RED));
        }

        if (battery.isOverclocked(now)) {
            int remSec = battery.getOverclockRemainingSeconds(now);
            int chaos = battery.getEffectiveInstability(now);
            tooltip.add(Component.empty()
                    .append(Component.literal("!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.OBFUSCATED))
                    .append(Component.translatable("tooltip.ainychaotic.overclocked", chaos, formatTime(remSec))
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                    .append(Component.literal("!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.OBFUSCATED)));
            tooltip.add(Component.translatable("tooltip.ainychaotic.unstable_bonus").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.ainychaotic.unstable_risk").withStyle(ChatFormatting.DARK_RED));
            tooltip.add(Component.translatable("tooltip.ainychaotic.ally_compromised").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("tooltip.ainychaotic.state_perfect").withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}