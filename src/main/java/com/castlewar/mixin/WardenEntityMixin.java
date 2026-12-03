package com.castlewar.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.WardenEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 성 전쟁 워든은 바닐라 두뇌(냄새 맡기, 분노, 땅파기, 음파)를 끄고 성 전쟁 AI만 쓴다. */
@Mixin(WardenEntity.class)
public abstract class WardenEntityMixin {
	@Inject(method = "mobTick", at = @At("HEAD"), cancellable = true)
	private void castlewar$skipBrain(CallbackInfo ci) {
		if (((Entity) (Object) this).getCommandTags().contains("cw_mob")) ci.cancel();
	}
}
