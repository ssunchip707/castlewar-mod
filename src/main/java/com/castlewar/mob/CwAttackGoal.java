package com.castlewar.mob;

import com.castlewar.game.CastleData;
import com.castlewar.game.CwConfig;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import com.castlewar.game.MobKind;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * 성 전쟁 몬스터 AI.
 * - 상대 성문이 살아있으면: 성문이 최우선 공격 대상 (플레이어 무시)
 * - 성문이 부서지면: 상대 팀 플레이어를 공격 (코어는 공격하지 않음)
 */
public class CwAttackGoal extends Goal {
	private final MobEntity mob;
	private final MobKind kind;
	private final CwTeam team;
	private int cooldown = 10;
	private int repath = 0;
	private int fuse = -1;
	private int shootAnim = 0;

	public CwAttackGoal(MobEntity mob, MobKind kind, CwTeam team) {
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

	private static double distToBox(Vec3d p, Box b) {
		double dx = Math.max(Math.max(b.minX - p.x, 0), p.x - b.maxX);
		double dy = Math.max(Math.max(b.minY - p.y, 0), p.y - b.maxY);
		double dz = Math.max(Math.max(b.minZ - p.z, 0), p.z - b.maxZ);
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private ServerPlayerEntity nearestEnemyPlayer(ServerWorld world, GameState gs, double range) {
		ServerPlayerEntity best = null;
		double bestD = range * range;
		for (ServerPlayerEntity p : world.getPlayers()) {
			if (!GameManager.isTargetablePlayer(p)) continue;
			if (gs.teamOf(p.getUuid()) != team.opposite()) continue;
			double d = p.squaredDistanceTo(mob);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	@Override
	public void tick() {
		if (!(mob.getWorld() instanceof ServerWorld world)) return;
		GameState gs = GameState.get(world.getServer());
		CwTeam enemy = team.opposite();
		CastleData castle = gs.castle(enemy);
		if (castle == null) return;
		if (cooldown > 0) cooldown--;
		if (shootAnim > 0 && --shootAnim == 0 && mob instanceof GhastEntity g) g.setShooting(false);

		boolean gateAlive = gs.gate(enemy) > 0;
		LivingEntity targetEntity = null;
		Vec3d aim;
		Vec3d moveTo;
		double dist;
		if (gateAlive) {
			Box gate = castle.gateBox();
			aim = gate.getCenter();
			moveTo = castle.gateFront();
			dist = distToBox(mob.getPos(), gate);
			if (kind.ranged()) dist = distToBox(mob.getEyePos(), gate);
		} else {
			targetEntity = nearestEnemyPlayer(world, gs, 80);
			if (targetEntity != null) {
				aim = targetEntity.getEyePos();
				moveTo = targetEntity.getPos();
				dist = mob.distanceTo(targetEntity) - targetEntity.getWidth() / 2.0;
			} else {
				aim = castle.coreVec();
				moveTo = castle.coreVec().add(-castle.facing * 4, 0, 0);
				dist = Double.MAX_VALUE;
			}
		}

		if (kind == MobKind.GHAST) {
			tickGhast(world, gs, castle, aim, dist, targetEntity, gateAlive);
			return;
		}

		mob.getLookControl().lookAt(aim.x, aim.y, aim.z, 30.0f, 30.0f);

		if (kind == MobKind.CREEPER) {
			tickCreeper(world, gs, castle, dist, gateAlive);
			return;
		}

		double range = kind.range() + mob.getWidth() / 2.0;
		if (dist > range) {
			mob.setAttacking(false);
			if (--repath <= 0) {
				repath = 10;
				mob.getNavigation().startMovingTo(moveTo.x, moveTo.y, moveTo.z, kind == MobKind.SPEAR_ZOMBIE ? 1.6 : 1.0);
			}
			return;
		}

		mob.getNavigation().stop();
		mob.setAttacking(true);
		if (cooldown > 0) return;
		cooldown = kind.attackInterval();
		int atk = CwConfig.get().stats(kind).atk;

		if (kind.ranged()) {
			Vec3d from = mob.getEyePos();
			trail(world, ParticleTypes.CRIT, from, aim);
			world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_SKELETON_SHOOT, SoundCategory.HOSTILE, 1.0f, 1.0f);
			mob.swingHand(Hand.MAIN_HAND);
		} else {
			mob.swingHand(Hand.MAIN_HAND);
			if (mob.hasPassengers() && mob.getFirstPassenger() instanceof LivingEntity rider) {
				rider.swingHand(Hand.MAIN_HAND);
			}
		}

		if (gateAlive) {
			GameManager.damageGate(world, enemy, atk);
		} else if (targetEntity != null) {
			targetEntity.damage(world.getDamageSources().mobAttack(mob), atk);
		}
	}

	private void tickCreeper(ServerWorld world, GameState gs, CastleData castle, double dist, boolean gateAlive) {
		CreeperEntity creeper = (CreeperEntity) mob;
		if (fuse >= 0) {
			mob.getNavigation().stop();
			fuse++;
			if (fuse >= 24) explode(world, castle, gateAlive);
			return;
		}
		if (dist <= kind.range() + 0.3) {
			fuse = 0;
			creeper.setFuseSpeed(1);
			world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.HOSTILE, 1.0f, 0.5f);
			mob.getNavigation().stop();
			return;
		}
		if (--repath <= 0) {
			repath = 10;
			Vec3d moveTo;
			if (gateAlive) moveTo = castle.gateFront();
			else {
				ServerPlayerEntity p = nearestEnemyPlayer(world, gs, 80);
				moveTo = p != null ? p.getPos() : castle.coreVec().add(-castle.facing * 4, 0, 0);
			}
			mob.getNavigation().startMovingTo(moveTo.x, moveTo.y, moveTo.z, 1.1);
		}
	}

	private void explode(ServerWorld world, CastleData castle, boolean gateAlive) {
		int atk = CwConfig.get().stats(kind).atk;
		Vec3d c = mob.getPos();
		world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
		world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 4.0f, 0.8f);
		if (gateAlive && distToBox(c, castle.gateBox()) < 4.0) {
			GameManager.damageGate(world, team.opposite(), atk);
		}
		GameState gs = GameState.get(world.getServer());
		for (ServerPlayerEntity p : world.getPlayers()) {
			if (!GameManager.isTargetablePlayer(p) || gs.teamOf(p.getUuid()) != team.opposite()) continue;
			double d = p.getPos().distanceTo(c);
			if (d < 4.5) {
				float dmg = (float) (atk * (1.0 - d / 6.0));
				if (dmg > 0) p.damage(world.getDamageSources().mobAttack(mob), dmg);
			}
		}
		mob.discard();
	}

	private void tickGhast(ServerWorld world, GameState gs, CastleData castle, Vec3d aim, double dist, LivingEntity targetEntity, boolean gateAlive) {
		GhastEntity ghast = (GhastEntity) mob;
		double cruiseY = castle.center.getY() + CastleData.WALL_HEIGHT + 5;
		Vec3d pos = ghast.getPos();
		Vec3d flat = new Vec3d(aim.x - pos.x, 0, aim.z - pos.z);
		double horiz = flat.length();
		double range = kind.range();
		Vec3d vel = Vec3d.ZERO;
		if (dist > range - 2 && horiz > 1.0) {
			vel = flat.normalize().multiply(0.12);
		}
		double vy = MathHelper.clamp((cruiseY - pos.y) * 0.05, -0.08, 0.08);
		ghast.setVelocity(vel.x, vy, vel.z);
		ghast.velocityDirty = true;

		float yaw = (float) (MathHelper.atan2(aim.z - pos.z, aim.x - pos.x) * (180.0 / Math.PI)) - 90.0f;
		ghast.setYaw(yaw);
		ghast.setBodyYaw(yaw);
		ghast.setHeadYaw(yaw);

		if (dist > range || cooldown > 0) return;
		cooldown = kind.attackInterval();
		ghast.setShooting(true);
		shootAnim = 10;
		Vec3d from = ghast.getPos().add(0, ghast.getHeight() / 2.0, 0);
		trail(world, ParticleTypes.FLAME, from, aim);
		world.spawnParticles(ParticleTypes.EXPLOSION, aim.x, aim.y, aim.z, 1, 0, 0, 0, 0);
		world.playSound(null, ghast.getBlockPos(), SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.HOSTILE, 2.0f, 1.0f);
		int atk = CwConfig.get().stats(kind).atk;
		if (gateAlive) {
			GameManager.damageGate(world, team.opposite(), atk);
		} else if (targetEntity != null) {
			targetEntity.damage(world.getDamageSources().mobAttack(ghast), atk);
		}
	}

	public static void trail(ServerWorld world, ParticleEffect particle, Vec3d from, Vec3d to) {
		Vec3d d = to.subtract(from);
		double len = d.length();
		if (len < 0.01) return;
		Vec3d step = d.multiply(0.6 / len);
		Vec3d p = from;
		for (double t = 0; t < len; t += 0.6) {
			world.spawnParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
			p = p.add(step);
		}
	}
}
