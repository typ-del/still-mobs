package com.totemnik.mixin;

import com.totemnik.FalseChunks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void stillMobs$freeze(Entity entity, CallbackInfo ci) {
		if (FalseChunks.isHeld(entity)) {
			entity.setOldPosAndRot();
			entity.setDeltaMovement(Vec3.ZERO);
			ci.cancel();
		}
	}
}
