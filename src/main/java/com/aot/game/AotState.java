package com.aot.game;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

/** 월드에 저장되는 맵 정보 (성벽 중심, 반지름). */
public class AotState extends PersistentState {
	public static final Type<AotState> TYPE = new Type<>(AotState::new, AotState::fromNbt, null);

	public boolean hasMap = false;
	public BlockPos center = BlockPos.ORIGIN;
	public int radius = 110;

	public static AotState get(MinecraftServer server) {
		return server.getWorld(World.OVERWORLD).getPersistentStateManager().getOrCreate(TYPE, "aot");
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		nbt.putBoolean("hasMap", hasMap);
		nbt.putInt("cx", center.getX());
		nbt.putInt("cy", center.getY());
		nbt.putInt("cz", center.getZ());
		nbt.putInt("radius", radius);
		return nbt;
	}

	public static AotState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		AotState s = new AotState();
		s.hasMap = nbt.getBoolean("hasMap");
		s.center = new BlockPos(nbt.getInt("cx"), nbt.getInt("cy"), nbt.getInt("cz"));
		s.radius = nbt.contains("radius") ? nbt.getInt("radius") : 110;
		return s;
	}
}
