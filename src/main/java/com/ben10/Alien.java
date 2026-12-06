package com.ben10;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

public enum Alien {
    HEATBLAST("Heatblast", 0xFF7A1A),
    FOUR_ARMS("Four Arms", 0xE03030),
    XLR8("XLR8", 0x3A8CFF),
    DIAMONDHEAD("Diamondhead", 0x7FFFE8),
    GHOSTFREAK("Ghostfreak", 0xB060FF);

    public final String title;
    public final int color;

    Alien(String title, int color) {
        this.title = title;
        this.color = color;
    }

    public Alien next() {
        return values()[(ordinal() + 1) % values().length];
    }

    private static StatusEffectInstance e(net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> eff, int amp) {
        return new StatusEffectInstance(eff, 60, amp, true, false, true);
    }

    public StatusEffectInstance[] effects() {
        return switch (this) {
            case HEATBLAST -> new StatusEffectInstance[]{e(StatusEffects.FIRE_RESISTANCE, 0), e(StatusEffects.STRENGTH, 0), e(StatusEffects.SPEED, 0)};
            case FOUR_ARMS -> new StatusEffectInstance[]{e(StatusEffects.STRENGTH, 2), e(StatusEffects.RESISTANCE, 1), e(StatusEffects.JUMP_BOOST, 2), e(StatusEffects.ABSORPTION, 2)};
            case XLR8 -> new StatusEffectInstance[]{e(StatusEffects.SPEED, 5), e(StatusEffects.JUMP_BOOST, 2), e(StatusEffects.SLOW_FALLING, 0)};
            case DIAMONDHEAD -> new StatusEffectInstance[]{e(StatusEffects.RESISTANCE, 3), e(StatusEffects.STRENGTH, 0), e(StatusEffects.SLOWNESS, 0)};
            case GHOSTFREAK -> new StatusEffectInstance[]{e(StatusEffects.INVISIBILITY, 0), e(StatusEffects.SPEED, 1), e(StatusEffects.NIGHT_VISION, 0), e(StatusEffects.SLOW_FALLING, 0)};
        };
    }
}
