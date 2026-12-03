package com.castlewar.mob;

import com.castlewar.game.CastleData;
import com.castlewar.game.CwConfig;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import com.castlewar.game.MobKind;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.text.Text;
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
		if (tickLifetime(world, mob, kind, team)) return;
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
				aim = castle.idlePoint();
				moveTo = castle.idlePoint();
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
				mob.getNavigation().startMovingTo(moveTo.x, moveTo.y, moveTo.z, 1.0);
			}
			return;
		}

		mob.getNavigation().stop();
		mob.setAttacking(true);
		if (cooldown > 0) return;
		cooldown = kind.attackInterval();
		float atk = (float) CwConfig.get().stats(kind).atk;

		if (kind == MobKind.SNOW_GOLEM) {
			Vec3d from = mob.getEyePos();
			trail(world, new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL)), from, aim);
			world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_SNOW_GOLEM_SHOOT, SoundCategory.HOSTILE, 1.0f, 1.0f);
			world.spawnParticles(ParticleTypes.SNOWFLAKE, aim.x, aim.y, aim.z, 8, 0.3, 0.3, 0.3, 0.05);
		} else if (kind.ranged()) {
			Vec3d from = mob.getEyePos();
			trail(world, ParticleTypes.CRIT, from, aim);
			world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_SKELETON_SHOOT, SoundCategory.HOSTILE, 1.0f, 1.0f);
			mob.swingHand(Hand.MAIN_HAND);
		} else {
			attackAnim(world, mob);
		}

		if (gateAlive) {
			GameManager.damageGate(world, enemy, Math.round(atk));
		} else if (targetEntity != null) {
			targetEntity.damage(world.getDamageSources().mobAttack(mob), atk);
		}
	}

	/** 근접 공격 모션 (철골렘/워든은 팔 휘두르기 상태값, 나머지는 손 휘두르기) */
	public static void attackAnim(ServerWorld world, MobEntity mob) {
		if (mob instanceof IronGolemEntity || mob instanceof WardenEntity) {
			world.sendEntityStatus(mob, EntityStatuses.PLAY_ATTACK_SOUND);
			if (mob instanceof WardenEntity) {
				world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.0f, 1.0f);
			} else {
				world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 1.0f, 1.0f);
			}
		} else {
			mob.swingHand(Hand.MAIN_HAND);
		}
	}

	/** 지속 시간이 끝난 몬스터를 없앤다. 없앴으면 true. 남은 시간은 이름표에 표시. */
	public static boolean tickLifetime(ServerWorld world, MobEntity mob, MobKind kind, CwTeam team) {
		if (kind.lifetimeSeconds() <= 0 || world.getTime() % 20 != 0) return false;
		long at = MobSetup.expireAt(mob);
		if (at < 0) return false;
		long left = (at - world.getTime()) / 20;
		if (left <= 0) {
			world.spawnParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1, mob.getZ(), 20, 0.5, 0.8, 0.5, 0.02);
			mob.discard();
			return true;
		}
		mob.setCustomName(Text.literal("[" + team.korean + "] " + kind.korean + " (" + left / 60 + ":" + String.format("%02d", left % 60) + ")").formatted(team.formatting));
		return false;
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
				moveTo = p != null ? p.getPos() : castle.idlePoint();
			}
			mob.getNavigation().startMovingTo(moveTo.x, moveTo.y, moveTo.z, 1.1);
		}
	}

	private void explode(ServerWorld world, CastleData castle, boolean gateAlive) {
		float atk = (float) CwConfig.get().stats(kind).atk;
		Vec3d c = mob.getPos();
		world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
		world.playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 4.0f, 0.8f);
		if (gateAlive && distToBox(c, castle.gateBox()) < 4.0) {
			GameManager.damageGate(world, team.opposite(), Math.round(atk));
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
		Vec3d dir = aim.subtract(from).normalize();
		CwFireballEntity fb = new CwFireballEntity(world, ghast, team, (float) CwConfig.get().stats(kind).atk);
		Vec3d start = from.add(dir.multiply(1.5));
		fb.refreshPositionAndAngles(start.x, start.y, start.z, 0, 0);
		fb.setVelocity(dir.multiply(0.6));
		world.spawnEntity(fb);
		world.playSound(null, ghast.getBlockPos(), SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.HOSTILE, 2.0f, 1.0f);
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
