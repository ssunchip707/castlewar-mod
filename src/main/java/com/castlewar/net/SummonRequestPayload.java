package com.castlewar.net;

import com.castlewar.CastleWar;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

/** 클라 → 서버: 이 위치에 몬스터 소환 요청 */
public record SummonRequestPayload(int kind, BlockPos ground) implements CustomPayload {
	public static final Id<SummonRequestPayload> ID = new Id<>(CastleWar.id("summon_request"));
	public static final PacketCodec<PacketByteBuf, SummonRequestPayload> CODEC = CustomPayload.codecOf(SummonRequestPayload::write, SummonRequestPayload::read);

	private void write(PacketByteBuf buf) {
		buf.writeVarInt(kind);
		buf.writeBlockPos(ground);
	}

	private static SummonRequestPayload read(PacketByteBuf buf) {
		return new SummonRequestPayload(buf.readVarInt(), buf.readBlockPos());
	}

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
