package com.aot.build;

import com.aot.AotMod;
import com.aot.build.gen.Sink;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 생성기의 "블럭 문자열"을 실제 월드에 놓는 어댑터. 파싱 결과는 캐시. */
public class WorldSink implements Sink {
	private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;
	private final ServerWorld world;
	private final BlockPos origin;
	private final Map<String, BlockState> cache = new HashMap<>();
	private final BlockPos.Mutable m = new BlockPos.Mutable();
	/** 울타리/판유리/담장/계단: 다 지은 뒤 모양(연결)을 다시 계산 */
	final List<BlockPos> fix = new ArrayList<>();

	public WorldSink(ServerWorld world, BlockPos origin) {
		this.world = world;
		this.origin = origin;
	}

	private BlockState parse(String st) {
		BlockState s = cache.get(st);
		if (s != null) return s;
		try {
			s = BlockArgumentParser.block(Registries.BLOCK.getReadOnlyWrapper(), st, false).blockState();
		} catch (Exception e) {
			AotMod.LOGGER.warn("알 수 없는 블럭: {}", st);
			s = Blocks.STONE.getDefaultState();
		}
		cache.put(st, s);
		return s;
	}

	@Override
	public void set(int x, int y, int z, String st) {
		m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
		if (world.isOutOfHeightLimit(m)) return;
		BlockState s = parse(st);
		if (world.getBlockState(m) == s) return;
		world.setBlockState(m, s, FLAGS);
		Block b = s.getBlock();
		if (b instanceof FenceBlock || b instanceof PaneBlock || b instanceof WallBlock || b instanceof StairsBlock) fix.add(m.toImmutable());
	}

	@Override
	public String get(int x, int y, int z) {
		m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
		if (world.isOutOfHeightLimit(m)) return "air";
		return Registries.BLOCK.getId(world.getBlockState(m).getBlock()).getPath();
	}

	@Override
	public void clear(int x, int z, int y0, int y1) {
		BlockState air = Blocks.AIR.getDefaultState();
		for (int y = y0; y <= y1; y++) {
			m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
			if (world.isOutOfHeightLimit(m)) continue;
			if (!world.getBlockState(m).isAir()) world.setBlockState(m, air, FLAGS);
		}
	}

	/** 연결 모양 다시 계산. from..to 범위만 (여러 틱에 나눠서) */
	void fixShapes(int from, int to) {
		for (int i = from; i < Math.min(to, fix.size()); i++) {
			BlockPos p = fix.get(i);
			BlockState s = world.getBlockState(p);
			BlockState n = Block.postProcessState(s, world, p);
			if (n != s) world.setBlockState(p, n, FLAGS);
		}
	}
}
