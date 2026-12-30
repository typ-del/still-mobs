package com.totemnik.client.mixin;

import com.totemnik.client.ClientFrozen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	/** The crosshair goes straight through frozen mobs. */
	@Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
	private void stillMobs$untargetable(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (ClientFrozen.isStillBody(self)) cir.setReturnValue(false);
	}
}
