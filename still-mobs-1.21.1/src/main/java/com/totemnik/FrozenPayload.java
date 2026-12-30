package com.totemnik;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.component.ResolvableProfile;

/** Server to client: ids of the frozen entities near this player, and the looks of any player clones. */
public record FrozenPayload(int[] ids, List<Clone> clones) implements CustomPacketPayload {
	public record Clone(int id, CloneInfo info) {
	}

	public static final Type<FrozenPayload> TYPE = new Type<>(StillMobs.id("frozen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FrozenPayload> CODEC = StreamCodec.of(
			FrozenPayload::write, FrozenPayload::read);

	private static void write(RegistryFriendlyByteBuf buf, FrozenPayload payload) {
		buf.writeVarIntArray(payload.ids());
		buf.writeVarInt(payload.clones().size());
		for (Clone clone : payload.clones()) {
			buf.writeVarInt(clone.id());
			ResolvableProfile.STREAM_CODEC.encode(buf, clone.info().profile());
			buf.writeBoolean(clone.info().leftHanded());
			buf.writeFloat(clone.info().headYaw());
			buf.writeUtf(clone.info().pose());
		}
	}

	private static FrozenPayload read(RegistryFriendlyByteBuf buf) {
		int[] ids = buf.readVarIntArray();
		int count = buf.readVarInt();
		List<Clone> clones = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			int id = buf.readVarInt();
			clones.add(new Clone(id, new CloneInfo(ResolvableProfile.STREAM_CODEC.decode(buf),
					buf.readBoolean(), buf.readFloat(), buf.readUtf())));
		}
		return new FrozenPayload(ids, clones);
	}

	@Override
	public Type<FrozenPayload> type() {
		return TYPE;
	}
}
