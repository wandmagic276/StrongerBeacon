package com.strongerbeacon.mixin;

import com.strongerbeacon.beacon.RightMode;
import com.strongerbeacon.beacon.StrongerBeaconBlockEntity;
import com.strongerbeacon.beacon.StrongerBeaconDataAccess;
import com.strongerbeacon.beacon.StrongerBeaconRules;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.LockCode;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extends the vanilla beacon block entity without changing its type.
 *
 * <p>The vanilla {@code levels} field remains the ordinary 0..4 pyramid height.
 * Extra quarter-levels live in a new field, which keeps the construct-beacon
 * criterion, beam rendering and the inactive/active transition entirely
 * vanilla-compatible.</p>
 */
@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin implements StrongerBeaconBlockEntity {
    private static final String TAG_RIGHT_MODE = "strongerbeacon:right_mode";

    @Shadow
    private int levels;

    @Shadow
    @Nullable
    private Holder<MobEffect> primaryPower;

    @Shadow
    @Nullable
    private Holder<MobEffect> secondaryPower;

    @Shadow
    private List<BeaconBeamOwner.Section> beamSections;

    @Shadow
    private LockCode lockKey;

    @Unique
    private int strongerbeacon$extraQuarterLevels;

    @Unique
    private int strongerbeacon$rightMode = RightMode.NONE.id();

    /**
     * Captures whole-layer material bonuses immediately after vanilla has
     * recalculated the base pyramid height.
     */
    @Inject(
            method = "tick",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;levels:I",
                    // PUTFIELD. The numeric constant avoids an ASM package
                    // version clash on the direct javac classpath.
                    opcode = 181,
                    shift = At.Shift.AFTER))
    private static void strongerbeacon$captureExtraLevels(
            Level level, BlockPos pos, BlockState state, BeaconBlockEntity entity, CallbackInfo ci) {
        StrongerBeaconBlockEntity beacon = (StrongerBeaconBlockEntity) (Object) entity;
        int extra = StrongerBeaconRules.computeExtraQuarterLevels(
                level, pos, beacon.strongerbeacon$getBaseLevels());
        beacon.strongerbeacon$setExtraQuarterLevels(extra);
    }

    /**
     * Replaces vanilla's effect application while keeping its 80-tick cadence,
     * player search AABB and ambient effect flags.
     */
    @Overwrite
    private static void applyEffects(
            Level level,
            BlockPos worldPosition,
            int levels,
            @Nullable Holder<MobEffect> primaryPower,
            @Nullable Holder<MobEffect> secondaryPower) {
        StrongerBeaconBlockEntity beacon = level.getBlockEntity(worldPosition) instanceof BeaconBlockEntity entity
                ? (StrongerBeaconBlockEntity) (Object) entity
                : null;
        StrongerBeaconRules.applyEffects(level, worldPosition, primaryPower, secondaryPower, beacon);
    }

    /** Accepts the new primary and right-column effects when NBT is loaded. */
    @Overwrite
    @Nullable
    private static Holder<MobEffect> filterEffect(@Nullable Holder<MobEffect> effect) {
        return effect != null && StrongerBeaconRules.isStoredBeaconEffect(effect) ? effect : null;
    }

    /** Same as vanilla, but also accepts Luck, Hero of the Village, Saturation and Flight. */
    @Overwrite
    @Nullable
    private static Holder<MobEffect> loadEffect(ValueInput input, String field) {
        return input.<Holder<MobEffect>>read(field, BuiltInRegistries.MOB_EFFECT.holderByNameCodec())
                .filter(StrongerBeaconRules::isStoredBeaconEffect)
                .orElse(null);
    }

    /**
     * Loads the new right mode, migrates old vanilla-only NBT by inference and
     * rejects page-two effects that do not belong in the primary field.
     */
    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void strongerbeacon$loadMode(ValueInput input, CallbackInfo ci) {
        if (!StrongerBeaconRules.isPrimaryEffect(this.primaryPower)) {
            this.primaryPower = null;
        }

        Optional<Integer> storedMode = input.getInt(TAG_RIGHT_MODE);
        RightMode mode = storedMode.isPresent()
                ? RightMode.byId(storedMode.get())
                : StrongerBeaconRules.inferRightMode(this.primaryPower, this.secondaryPower);
        mode = StrongerBeaconRules.normalizeMode(this.primaryPower, mode);
        this.strongerbeacon$rightMode = mode.id();
        this.strongerbeacon$refreshSecondaryPower();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void strongerbeacon$saveMode(ValueOutput output, CallbackInfo ci) {
        output.putInt(TAG_RIGHT_MODE, this.strongerbeacon$rightMode);
    }

    /**
     * Hands the menu a three-slot data bridge backed by our extended fields.
     * The vanilla anonymous dataAccess object stays untouched but is no longer
     * used for newly opened menus.
     */
    @Overwrite
    @Nullable
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (this.lockKey.canUnlock(player)) {
            StrongerBeaconBlockEntity beacon = (StrongerBeaconBlockEntity) (Object) this;
            return new BeaconMenu(
                    containerId,
                    inventory,
                    new StrongerBeaconDataAccess(beacon),
                    ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()));
        }
        BeaconBlockEntity self = (BeaconBlockEntity) (Object) this;
        BaseContainerBlockEntity.sendChestLockedNotifications(
                Vec3.atCenterOf(self.getBlockPos()), player, self.getDisplayName());
        return null;
    }

    @Override
    public int strongerbeacon$getExtraQuarterLevels() {
        return this.strongerbeacon$extraQuarterLevels;
    }

    @Override
    public void strongerbeacon$setExtraQuarterLevels(int extraQuarterLevels) {
        this.strongerbeacon$extraQuarterLevels =
                Math.max(0, Math.min(StrongerBeaconRules.MAX_QUARTER_LEVELS, extraQuarterLevels));
    }

    @Override
    public int strongerbeacon$getBaseLevels() {
        return this.levels;
    }

    @Override
    public int strongerbeacon$getTotalQuarterLevels() {
        if (this.levels <= 0) {
            return 0;
        }
        return Math.min(
                StrongerBeaconRules.MAX_QUARTER_LEVELS,
                this.levels * StrongerBeaconRules.QUARTERS_PER_LEVEL + this.strongerbeacon$extraQuarterLevels);
    }

    @Override
    public RightMode strongerbeacon$getRightMode() {
        return RightMode.byId(this.strongerbeacon$rightMode);
    }

    @Override
    @Nullable
    public Holder<MobEffect> strongerbeacon$getPrimaryPower() {
        return this.primaryPower;
    }

    @Override
    public void strongerbeacon$applyPrimaryData(int encodedEffect) {
        Holder<MobEffect> effect = BeaconMenu.decodeEffect(encodedEffect);
        if (!StrongerBeaconRules.isPrimaryEffect(effect)) {
            effect = null;
        }

        BlockEntity blockEntity = (BlockEntity) (Object) this;
        Level level = blockEntity.getLevel();
        if (level != null && !level.isClientSide() && !this.beamSections.isEmpty()) {
            BeaconBlockEntity.playSound(
                    level, blockEntity.getBlockPos(), SoundEvents.BEACON_POWER_SELECT);
        }
        this.primaryPower = effect;
        this.strongerbeacon$refreshSecondaryPower();
    }

    @Override
    public void strongerbeacon$applyRightModeData(int modeId) {
        RightMode mode = StrongerBeaconRules.normalizeMode(this.primaryPower, RightMode.byId(modeId));
        this.strongerbeacon$rightMode = mode.id();
        this.secondaryPower = StrongerBeaconRules.secondaryPowerFor(this.primaryPower, mode);
    }

    @Unique
    private void strongerbeacon$refreshSecondaryPower() {
        RightMode mode = StrongerBeaconRules.normalizeMode(
                this.primaryPower, RightMode.byId(this.strongerbeacon$rightMode));
        this.strongerbeacon$rightMode = mode.id();
        this.secondaryPower = StrongerBeaconRules.secondaryPowerFor(this.primaryPower, mode);
    }
}
