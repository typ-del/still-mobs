package com.totemnik.mixin;

import com.totemnik.FalseChunks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public class LivingEntityServerMixin {
	/** Pets and monsters ignore still mobs, so they don't get stuck attacking something unhittable. */
	@Inject(method = "canBeSeenAsEnemy", at = @At("HEAD"), cancellable = true)
	private void stillMobs$notAnEnemy(CallbackInfoReturnable<Boolean> cir) {
		if (FalseChunks.isFrozenMob((LivingEntity) (Object) this)) cir.setReturnValue(false);
	}

	/** Clones never drop items or experience, so they can't be used to duplicate gear. */
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void stillMobs$noCloneLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (FalseChunks.isClone((LivingEntity) (Object) this)) ci.cancel();
	}
}
