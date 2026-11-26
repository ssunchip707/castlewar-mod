package com.castlewar.net;

import com.castlewar.CastleWar;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** 서버 → 클라: 하늘 시점 소환 화면 열기 */
public record OpenSummonPayload(int kind, int cx, int cy, int cz, int zone, int outer, float yaw) implements CustomPayload {
	public static final Id<OpenSummonPayload> ID = new Id<>(CastleWar.id("open_summon"));
	public static final PacketCodec<PacketByteBuf, OpenSummonPayload> CODEC = CustomPayload.codecOf(OpenSummonPayload::write, OpenSummonPayload::read);

	private void write(PacketByteBuf buf) {
		buf.writeVarInt(kind);
		buf.writeInt(cx);
		buf.writeInt(cy);
		buf.writeInt(cz);
		buf.writeVarInt(zone);
		buf.writeVarInt(outer);
		buf.writeFloat(yaw);
	}

	private static OpenSummonPayload read(PacketByteBuf buf) {
		return new OpenSummonPayload(buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat());
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
