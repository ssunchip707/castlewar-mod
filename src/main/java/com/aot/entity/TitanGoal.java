package com.aot.entity;

import com.aot.game.WaveManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

/**
 * 거인 행동: 플레이어가 있으면 쫓아가서 휘두르고, 없으면 성문 → 마을 중심으로 걸어간다.
 * 덩치가 커서 길찾기 대신 목표점으로 직진하고, 막히면 옆으로 비켜 걷는다.
 */
public class TitanGoal extends Goal {
	private final TitanEntity mob;
	private int cooldown = 20;
	private Vec3d lastPos = Vec3d.ZERO;
	private int stuck = 0;
	private int detourTicks = 0;
	private Vec3d detour = null;

	public TitanGoal(TitanEntity mob) {
		this.mob = mob;
		this.setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
	}

	@Override
	public boolean canStart() {
		return true;
	}

	@Override
	public boolean shouldContinue() {
		return true;
	}

	@Override
	public boolean shouldRunEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (cooldown > 0) cooldown--;
		LivingEntity t = mob.getTarget();
		Vec3d goal = null;
		if (t != null && t.isAlive() && !t.isSpectator()) {
			goal = t.getPos();
			mob.getLookControl().lookAt(t, 30.0f, 30.0f);
			tryHit(t);
		} else {
			goal = WaveManager.goalFor(mob);
		}
		if (goal == null) return;

		// 막힘 감지 (1초마다)
		if (mob.age % 20 == 0) {
			double moved = mob.getPos().subtract(lastPos).horizontalLength();
			double far = mob.getPos().subtract(goal).horizontalLength();
			if (moved < 0.4 && far > mob.reach()) stuck++;
			else stuck = 0;
			lastPos = mob.getPos();
			if (stuck >= 3 && detourTicks <= 0) {
				Vec3d to = goal.subtract(mob.getPos()).multiply(1, 0, 1).normalize();
				Vec3d side = new Vec3d(-to.z, 0, to.x).multiply(mob.getRandom().nextBoolean() ? 1 : -1);
				detour = mob.getPos().add(side.multiply(10 + mob.kind().width * 2)).add(to.multiply(4));
				detourTicks = 60;
				stuck = 0;
			}
		}
		if (detourTicks > 0) {
			detourTicks--;
			goal = detour;
		}
		double dist = mob.getPos().subtract(goal).horizontalLength();
		if (t == null || dist > mob.reach() * 0.7) {
			mob.getMoveControl().moveTo(goal.x, goal.y, goal.z, 1.0);
		}
		if (mob.horizontalCollision && mob.isOnGround()) mob.getJumpControl().setActive();
	}

	private void tryHit(LivingEntity t) {
		if (cooldown > 0) return;
		TitanKind k = mob.kind();
		double dx = t.getX() - mob.getX(), dz = t.getZ() - mob.getZ();
		double horiz = Math.sqrt(dx * dx + dz * dz);
		double dy = t.getY() - mob.getY();
		if (horiz > mob.reach() || dy < -2 || dy > k.height + 1) return;
		mob.swingHand(Hand.MAIN_HAND);
		mob.playAction(mob.getRandom().nextBoolean() ? "attack_grab" : "attack_swipe");
		mob.tryAttack(t);
		mob.getWorld().playSound(null, mob.getX(), mob.getY() + k.height * 0.5, mob.getZ(),
				SoundEvents.ENTITY_RAVAGER_ATTACK, SoundCategory.HOSTILE, 1.5f, 0.6f);
		cooldown = k.shifter ? 22 : 30;
	}
}
