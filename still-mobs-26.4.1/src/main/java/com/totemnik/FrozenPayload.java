package com.totemnik;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: ids of the frozen entities near this player. */
public record FrozenPayload(int[] ids) implements CustomPacketPayload {
	public static final Type<FrozenPayload> TYPE = new Type<>(StillMobs.id("frozen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FrozenPayload> CODEC = StreamCodec.of(
			(buf, payload) -> buf.writeVarIntArray(payload.ids()),
			buf -> new FrozenPayload(buf.readVarIntArray()));

	@Override
	public Type<FrozenPayload> type() {
		return TYPE;
	}
}
