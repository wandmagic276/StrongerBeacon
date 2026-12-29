package com.strongerbeacon.network;

import com.strongerbeacon.StrongerBeacon;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

/**
 * Client-to-server confirmation of a complete beacon selection. The primary
 * effect is registry-aware and the right-column mode is a small var-int id.
 */
public record SetBeaconEffectsPayload(Optional<Holder<MobEffect>> primary, int rightMode)
        implements CustomPacketPayload {
    public static final Type<SetBeaconEffectsPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(StrongerBeacon.MOD_ID, "set_beacon_effects"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetBeaconEffectsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    MobEffect.STREAM_CODEC.apply(ByteBufCodecs::optional),
                    SetBeaconEffectsPayload::primary,
                    ByteBufCodecs.VAR_INT,
                    SetBeaconEffectsPayload::rightMode,
                    SetBeaconEffectsPayload::new);

    @Override
    public Type<SetBeaconEffectsPayload> type() {
        return TYPE;
    }
}
