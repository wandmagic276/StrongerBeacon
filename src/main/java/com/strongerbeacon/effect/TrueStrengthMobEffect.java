package com.strongerbeacon.effect;

import com.strongerbeacon.StrongerBeacon;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * True Strength is the custom level-8 beacon effect.
 *
 * <p>Vanilla Strength adds +3 attack damage per level through an ADD_VALUE
 * modifier. True Strength uses ADD_MULTIPLIED_TOTAL on the same attribute,
 * which the attribute system always evaluates after ADD_VALUE. With amplifier
 * {@code t} the modifier amount is {@code 1.3 * (t + 1)} and the final factor
 * is {@code 1 + 1.3 * level}: 2.3x at I, 3.6x at II, 4.9x at III.</p>
 */
public final class TrueStrengthMobEffect extends MobEffect {
    public static final double MULTIPLIER_PER_LEVEL = 1.3D;
    public static final int EFFECT_COLOR = 0xC62828;

    public TrueStrengthMobEffect() {
        super(MobEffectCategory.BENEFICIAL, EFFECT_COLOR);
        this.addAttributeModifier(
                Attributes.ATTACK_DAMAGE,
                Identifier.fromNamespaceAndPath(StrongerBeacon.MOD_ID, "effect.true_strength"),
                MULTIPLIER_PER_LEVEL,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
