package com.totemnik.mixin;

import com.totemnik.FalseChunks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

@Mixin(Projectile.class)
public class ProjectileMixin {
	@Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
	private void stillMobs$passThrough(Entity target, CallbackInfoReturnable<Boolean> cir) {
		if (FalseChunks.isFrozenMob(target)) cir.setReturnValue(false);
	}
}
