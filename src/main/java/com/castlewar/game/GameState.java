package com.castlewar.game;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 월드에 저장되는 게임 상태 (재접속/재시작해도 유지). */
public class GameState extends PersistentState {
	public static final Type<GameState> TYPE = new Type<>(GameState::new, GameState::fromNbt, null);

	public final Map<CwTeam, CastleData> castles = new EnumMap<>(CwTeam.class);
	public final Map<UUID, CwTeam> players = new HashMap<>();
	public final Map<CwTeam, Integer> gateHp = new EnumMap<>(CwTeam.class);
	public final Map<CwTeam, Integer> coreHp = new EnumMap<>(CwTeam.class);
	public final Map<CwTeam, int[]> turretLevel = new EnumMap<>(CwTeam.class);
	public final Map<CwTeam, UUID[]> turretUuid = new EnumMap<>(CwTeam.class);
	public boolean running = false;
	/** 탑 4개 × 탑당 최대 4마리 */
	public static final int TURRET_SLOTS = 16;

	public GameState() {
		for (CwTeam t : CwTeam.values()) {
			gateHp.put(t, 0);
			coreHp.put(t, 0);
			turretLevel.put(t, new int[4]);
			turretUuid.put(t, new UUID[TURRET_SLOTS]);
		}
	}

	public static GameState get(MinecraftServer server) {
		return server.getWorld(World.OVERWORLD).getPersistentStateManager().getOrCreate(TYPE, "castlewar");
	}

	public CastleData castle(CwTeam t) {
		return castles.get(t);
	}

	public CwTeam teamOf(UUID player) {
		return players.get(player);
	}

	public int gate(CwTeam t) {
		return gateHp.getOrDefault(t, 0);
	}

	public int core(CwTeam t) {
		return coreHp.getOrDefault(t, 0);
	}

	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		NbtList cl = new NbtList();
		for (CastleData c : castles.values()) cl.add(c.toNbt());
		nbt.put("castles", cl);

		NbtList pl = new NbtList();
		for (Map.Entry<UUID, CwTeam> e : players.entrySet()) {
			NbtCompound p = new NbtCompound();
			p.putUuid("id", e.getKey());
			p.putString("team", e.getValue().id);
			pl.add(p);
		}
		nbt.put("players", pl);

		for (CwTeam t : CwTeam.values()) {
			NbtCompound tn = new NbtCompound();
			tn.putInt("gate", gate(t));
			tn.putInt("core", core(t));
			tn.putIntArray("turretLevel", turretLevel.get(t));
			UUID[] ids = turretUuid.get(t);
			for (int i = 0; i < TURRET_SLOTS; i++) if (ids[i] != null) tn.putUuid("turret" + i, ids[i]);
			nbt.put(t.id, tn);
		}
		nbt.putBoolean("running", running);
		return nbt;
	}

	public static GameState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		GameState s = new GameState();
		NbtList cl = nbt.getList("castles", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < cl.size(); i++) {
			CastleData c = CastleData.fromNbt(cl.getCompound(i));
			if (c != null) s.castles.put(c.team, c);
		}
		NbtList pl = nbt.getList("players", NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < pl.size(); i++) {
			NbtCompound p = pl.getCompound(i);
			CwTeam t = CwTeam.byId(p.getString("team"));
			if (t != null && p.containsUuid("id")) s.players.put(p.getUuid("id"), t);
		}
		for (CwTeam t : CwTeam.values()) {
			NbtCompound tn = nbt.getCompound(t.id);
			s.gateHp.put(t, tn.getInt("gate"));
			s.coreHp.put(t, tn.getInt("core"));
			int[] lv = tn.getIntArray("turretLevel");
			if (lv.length == 4) s.turretLevel.put(t, lv);
			UUID[] ids = s.turretUuid.get(t);
			for (int i = 0; i < TURRET_SLOTS; i++) if (tn.containsUuid("turret" + i)) ids[i] = tn.getUuid("turret" + i);
		}
		s.running = nbt.getBoolean("running");
		return s;
	}
}
