package com.strongerbeacon.beacon;

import com.strongerbeacon.StrongerBeaconEffects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * All rules that decide beacon levels, valid selections, and applied effects.
 * Keeping them out of Mixins makes them easy to audit and reason about.
 */
public final class StrongerBeaconRules {
    /** Four quarter-level units make one whole beacon level. */
    public static final int QUARTERS_PER_LEVEL = 4;
    /** The highest allowed beacon level is 8. */
    public static final int MAX_QUARTER_LEVELS = 32;

    public static final int EMERALD_QUARTERS_PER_LAYER = 1;    // +0.25 level
    public static final int DIAMOND_QUARTERS_PER_LAYER = 2;    // +0.50 level
    public static final int NETHERITE_QUARTERS_PER_LAYER = 4;  // +1.00 level
    public static final int EXTRA_RANGE_PER_QUARTER_LEVEL = 8; // 32 blocks per whole extra level

    public static final int LEVELS_FOR_SECONDARY = 4;
    public static final int QUARTERS_FOR_LUCK = 5 * QUARTERS_PER_LEVEL;
    public static final int QUARTERS_FOR_SATURATION = 6 * QUARTERS_PER_LEVEL;
    public static final int QUARTERS_FOR_HERO = 7 * QUARTERS_PER_LEVEL;
    public static final int QUARTERS_FOR_FLIGHT = 7 * QUARTERS_PER_LEVEL;
    public static final int QUARTERS_FOR_TRUE_STRENGTH = 8 * QUARTERS_PER_LEVEL;

    private StrongerBeaconRules() {
    }

    /**
     * Tests holders by value identity as well as holder equality. NeoForge's
     * DeferredHolder wrapper can differ from the canonical registry holder
     * instance, while both expose the same singleton MobEffect value.
     */
    private static boolean isEffect(@Nullable Holder<MobEffect> effect, Holder<MobEffect> expected) {
        return effect != null && (effect.equals(expected) || effect.value() == expected.value());
    }

    public static List<Holder<MobEffect>> pageOnePrimaryEffects() {
        return List.of(
                MobEffects.SPEED,
                MobEffects.HASTE,
                MobEffects.RESISTANCE,
                MobEffects.JUMP_BOOST,
                MobEffects.STRENGTH);
    }

    /**
     * Page-two rows, in the same tier-grouped shape as vanilla's page-one
     * {@code BEACON_EFFECTS}: level 5 has Luck, level 7 pairs Hero of the
     * Village and Flight side by side, and level 8 has True Strength.
     */
    public static List<List<Holder<MobEffect>>> pageTwoPrimaryTiers() {
        return List.of(
                List.of(MobEffects.LUCK),
                List.of(MobEffects.HERO_OF_THE_VILLAGE, StrongerBeaconEffects.flight()),
                List.of(StrongerBeaconEffects.trueStrength()));
    }

    /** @return required quarter-levels, or 0 when this is not a primary effect. */
    public static int requiredQuarterLevelsForPrimary(@Nullable Holder<MobEffect> effect) {
        if (effect == null) {
            return 0;
        }
        if (isEffect(effect, MobEffects.SPEED) || isEffect(effect, MobEffects.HASTE)) {
            return 1 * QUARTERS_PER_LEVEL;
        }
        if (isEffect(effect, MobEffects.RESISTANCE) || isEffect(effect, MobEffects.JUMP_BOOST)) {
            return 2 * QUARTERS_PER_LEVEL;
        }
        if (isEffect(effect, MobEffects.STRENGTH)) {
            return 3 * QUARTERS_PER_LEVEL;
        }
        if (isEffect(effect, MobEffects.LUCK)) {
            return QUARTERS_FOR_LUCK;
        }
        if (isEffect(effect, MobEffects.HERO_OF_THE_VILLAGE)) {
            return QUARTERS_FOR_HERO;
        }
        if (isEffect(effect, StrongerBeaconEffects.flight())) {
            return QUARTERS_FOR_FLIGHT;
        }
        if (isEffect(effect, StrongerBeaconEffects.trueStrength())) {
            return QUARTERS_FOR_TRUE_STRENGTH;
        }
        return 0;
    }

    public static boolean isPrimaryEffect(@Nullable Holder<MobEffect> effect) {
        return requiredQuarterLevelsForPrimary(effect) > 0;
    }

    /**
     * The five effects available on page one. If one of these was already
     * selected and the pyramid is later reduced, vanilla keeps applying it
     * for as long as the beacon stays active. Preserve that edge case so
     * levels four and below remain behaviorally identical to vanilla.
     */
    public static boolean isVanillaPrimaryEffect(@Nullable Holder<MobEffect> effect) {
        int required = requiredQuarterLevelsForPrimary(effect);
        return required >= QUARTERS_PER_LEVEL && required <= 3 * QUARTERS_PER_LEVEL;
    }

    public static boolean isStoredBeaconEffect(@Nullable Holder<MobEffect> effect) {
        return isPrimaryEffect(effect)
                || isEffect(effect, MobEffects.REGENERATION)
                || isEffect(effect, MobEffects.SATURATION);
    }

    public static boolean isSecondaryOnlyEffect(@Nullable Holder<MobEffect> effect) {
        return isEffect(effect, MobEffects.REGENERATION) || isEffect(effect, MobEffects.SATURATION);
    }

    /**
     * Maps the right-column selection to the value kept in vanilla's
     * secondaryPower field. Amplifier modes refer back to the primary effect,
     * which is exactly how vanilla represented its "Level II" button.
     */
    @Nullable
    public static Holder<MobEffect> secondaryPowerFor(
            @Nullable Holder<MobEffect> primary, RightMode mode) {
        return switch (mode) {
            case NONE -> null;
            case REGENERATION -> MobEffects.REGENERATION;
            case SATURATION -> MobEffects.SATURATION;
            case AMPLIFIER_II, AMPLIFIER_III -> primary;
        };
    }

    /** Infers a right mode for old NBT that only contains vanilla's two fields. */
    public static RightMode inferRightMode(
            @Nullable Holder<MobEffect> primary, @Nullable Holder<MobEffect> secondary) {
        if (secondary == null) {
            return RightMode.NONE;
        }
        if (isEffect(secondary, MobEffects.REGENERATION)) {
            return RightMode.REGENERATION;
        }
        if (isEffect(secondary, MobEffects.SATURATION)) {
            return RightMode.SATURATION;
        }
        if (primary != null && (secondary.equals(primary) || secondary.value() == primary.value())) {
            return RightMode.AMPLIFIER_II;
        }
        return RightMode.NONE;
    }

    /** Amplifier modes need a primary effect to amplify. */
    public static RightMode normalizeMode(@Nullable Holder<MobEffect> primary, RightMode mode) {
        return mode.isAmplifier() && primary == null ? RightMode.NONE : mode;
    }

    /**
     * Server-authoritative validation used when a selection is confirmed.
     * Every threshold is inclusive ("level greater than or equal to").
     */
    public static boolean isValidSelection(
            @Nullable Holder<MobEffect> primary, RightMode mode, int totalQuarterLevels) {
        if (totalQuarterLevels <= 0 || primary == null) {
            return false;
        }
        int primaryRequired = requiredQuarterLevelsForPrimary(primary);
        if (primaryRequired <= 0 || totalQuarterLevels < primaryRequired) {
            return false;
        }
        return totalQuarterLevels >= mode.requiredQuarterLevels();
    }

    /** @return 0 for level I, 1 for level II, 2 for level III and above. */
    public static int amplifierFor(RightMode mode, int totalQuarterLevels) {
        if (totalQuarterLevels < 16) {
            return 0;
        }
        if (mode == RightMode.AMPLIFIER_II) {
            return 1;
        }
        if (mode == RightMode.AMPLIFIER_III && totalQuarterLevels >= 32) {
            return 2;
        }
        return 0;
    }

    /**
     * Vanilla's 3x3, 5x5, 7x7 and 9x9 layers remain the only source of base
     * levels. A complete layer earns the lowest per-block bonus found anywhere
     * in that layer: a layer mixing diamond and netherite earns diamond's +0.5,
     * while adding iron or gold drops the whole layer to +0. A layer only needs
     * to consist of valid vanilla beacon base blocks; all blocks in it still
     * count toward the normal vanilla base level.
     *
     * @param baseLevels the contiguous vanilla pyramid level, 0..4
     * @return bonus in quarter-level units
     */
    public static int computeExtraQuarterLevels(Level level, BlockPos beaconPos, int baseLevels) {
        int extra = 0;
        int limit = Math.min(baseLevels, 4);
        for (int step = 1; step <= limit; step++) {
            int y = beaconPos.getY() - step;
            if (y < level.getMinY()) {
                break;
            }
            int x = beaconPos.getX();
            int z = beaconPos.getZ();
            int lowestBonus = NETHERITE_QUARTERS_PER_LAYER;
            for (int dx = -step; dx <= step; dx++) {
                for (int dz = -step; dz <= step; dz++) {
                    BlockState state = level.getBlockState(new BlockPos(x + dx, y, z + dz));
                    lowestBonus = Math.min(lowestBonus, quarterBonusFor(state));
                }
            }
            extra += lowestBonus;
        }
        return Math.min(extra, MAX_QUARTER_LEVELS);
    }

    private static int quarterBonusFor(BlockState state) {
        if (state.is(Blocks.EMERALD_BLOCK)) {
            return EMERALD_QUARTERS_PER_LAYER;
        }
        if (state.is(Blocks.DIAMOND_BLOCK)) {
            return DIAMOND_QUARTERS_PER_LAYER;
        }
        if (state.is(Blocks.NETHERITE_BLOCK)) {
            return NETHERITE_QUARTERS_PER_LAYER;
        }
        return 0;
    }

    /**
     * Final radius. Vanilla's base radius is 10 * (baseLevel + 1), and every
     * extra quarter-level adds one quarter of 32 blocks (8 blocks), so decimal
     * levels are resolved exactly and the result is always an integer.
     */
    public static double effectRange(int baseLevels, int extraQuarterLevels) {
        return 10.0 + baseLevels * 10.0 + extraQuarterLevels * EXTRA_RANGE_PER_QUARTER_LEVEL;
    }

    /**
     * Applies the beacon's selected effects to nearby players. Called from the
     * overwritten vanilla applyEffects hook every 80 game ticks.
     */
    public static void applyEffects(
            Level level,
            BlockPos pos,
            @Nullable Holder<MobEffect> ignoredPrimary,
            @Nullable Holder<MobEffect> ignoredSecondary,
            @Nullable StrongerBeaconBlockEntity beacon) {
        if (level.isClientSide() || beacon == null) {
            return;
        }

        int totalQuarterLevels = beacon.strongerbeacon$getTotalQuarterLevels();
        Holder<MobEffect> primary = beacon.strongerbeacon$getPrimaryPower();
        if (totalQuarterLevels <= 0 || primary == null) {
            return;
        }
        if (!isPrimaryEffect(primary)) {
            return;
        }
        if (!isVanillaPrimaryEffect(primary)
                && totalQuarterLevels < requiredQuarterLevelsForPrimary(primary)) {
            // A locked page-two effect stays selected in the GUI but does not
            // activate after the pyramid (and therefore the level) is lowered.
            // Page-one effects keep vanilla's retain-and-apply behavior.
            return;
        }

        RightMode selectedMode = beacon.strongerbeacon$getRightMode();
        RightMode activeMode = totalQuarterLevels >= selectedMode.requiredQuarterLevels()
                ? selectedMode
                : RightMode.NONE;

        int primaryAmplifier = 0;
        Holder<MobEffect> independentSecondary = null;
        switch (activeMode) {
            case NONE -> {
            }
            case REGENERATION -> independentSecondary = MobEffects.REGENERATION;
            case SATURATION -> independentSecondary = MobEffects.SATURATION;
            case AMPLIFIER_II -> primaryAmplifier = 1;
            case AMPLIFIER_III -> primaryAmplifier = 2;
        }

        int baseLevels = Math.min(4, Math.max(0, beacon.strongerbeacon$getBaseLevels()));
        if (baseLevels == 0) {
            return;
        }
        int extraQuarterLevels = Math.max(0, totalQuarterLevels - baseLevels * QUARTERS_PER_LEVEL);
        double range = effectRange(baseLevels, extraQuarterLevels);
        // Vanilla: (9 + 2 * level) * 20 ticks. With quarter-levels this is exact.
        int durationTicks = 180 + 10 * totalQuarterLevels;

        AABB area = new AABB(pos).inflate(range).expandTowards(0.0, level.getHeight(), 0.0);
        List<Player> players = level.getEntitiesOfClass(Player.class, area);
        for (Player player : players) {
            player.addEffect(new MobEffectInstance(primary, durationTicks, primaryAmplifier, true, true));
            if (independentSecondary != null) {
                player.addEffect(new MobEffectInstance(independentSecondary, durationTicks, 0, true, true));
            }
        }
    }

    /** Formats quarter-levels for user-facing requirement text. */
    public static String formatQuarterLevels(int quarterLevels) {
        if (quarterLevels % QUARTERS_PER_LEVEL == 0) {
            return Integer.toString(quarterLevels / QUARTERS_PER_LEVEL);
        }
        return Float.toString(quarterLevels / (float) QUARTERS_PER_LEVEL);
    }
}
