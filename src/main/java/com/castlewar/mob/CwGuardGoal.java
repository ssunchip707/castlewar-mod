package com.castlewar.mob;

import com.castlewar.game.CastleData;
import com.castlewar.game.CwConfig;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import com.castlewar.game.MobKind;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * 수비 철골렘: 내 성 안에 들어온 적(몬스터/플레이어)을 공격하고,
 * 적이 없으면 성 안에 있는 우리 팀 플레이어를 따라다닌다.
 */
public class CwGuardGoal extends Goal {
	private static final double ZONE = CastleData.OUTER + 6;
	private final MobEntity mob;
	private final MobKind kind;
	private final CwTeam team;
	private int cooldown = 10;
	private int repath = 0;

	public CwGuardGoal(MobEntity mob, MobKind kind, CwTeam team) {
		this.mob = mob;
		this.kind = kind;
		this.team = team;
		this.setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		return true;
	}

	@Override
	public boolean shouldContinue() {
		return mob.isAlive();
	}

	@Override
	public boolean shouldRunEveryTick() {
		return true;
	}

	private static boolean inZone(CastleData c, Vec3d p) {
		double dx = p.x - (c.center.getX() + 0.5), dz = p.z - (c.center.getZ() + 0.5);
		return Math.abs(dx) <= ZONE && Math.abs(dz) <= ZONE;
	}

	@Override
	public void tick() {
		if (!(mob.getWorld() instanceof ServerWorld world)) return;
		GameState gs = GameState.get(world.getServer());
		CastleData home = gs.castle(team);
		if (home == null) return;
		if (cooldown > 0) cooldown--;

		LivingEntity target = null;
		double best = 24 * 24;
		for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, mob.getBoundingBox().expand(24),
				e -> GameManager.isEnemyOf(team, e, gs))) {
			if (!inZone(home, e.getPos())) continue;
			if (Math.abs(e.getY() - mob.getY()) > 5) continue; // 하늘의 가스트 등은 무시
			double d = e.squaredDistanceTo(mob);
			if (d < best) {
				best = d;
				target = e;
			}
		}

		if (target != null) {
			mob.getLookControl().lookAt(target, 30.0f, 30.0f);
			double dist = mob.distanceTo(target) - target.getWidth() / 2.0;
			if (dist > kind.range() + mob.getWidth() / 2.0) {
				if (--repath <= 0) {
					repath = 8;
					mob.getNavigation().startMovingTo(target, 1.0);
				}
				return;
			}
			mob.getNavigation().stop();
			if (cooldown > 0) return;
			cooldown = kind.attackInterval();
			CwAttackGoal.attackAnim(world, mob);
			if (target.damage(world.getDamageSources().mobAttack(mob), (float) CwConfig.get().stats(kind).atk)) {
				target.addVelocity(0, 0.4, 0);
				target.velocityModified = true;
			}
			return;
		}

		// 적이 없으면: 성 안의 우리 팀 플레이어 곁으로, 없으면 성 가운데로
		Vec3d goal = null;
		for (ServerPlayerEntity p : world.getPlayers()) {
			if (gs.teamOf(p.getUuid()) != team || !p.isAlive() || p.isSpectator()) continue;
			if (!inZone(home, p.getPos())) continue;
			if (goal == null || p.squaredDistanceTo(mob) < mob.squaredDistanceTo(goal)) goal = p.getPos();
		}
		if (goal == null) goal = Vec3d.ofBottomCenter(home.spawnPoint());
		if (mob.squaredDistanceTo(goal) > 16) {
			if (--repath <= 0) {
				repath = 20;
				mob.getNavigation().startMovingTo(goal.x, goal.y, goal.z, 0.8);
			}
		} else {
			mob.getNavigation().stop();
		}
	}
}
