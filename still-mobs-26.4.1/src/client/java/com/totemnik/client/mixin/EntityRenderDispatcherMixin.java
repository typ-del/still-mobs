package com.totemnik.client.mixin;

import com.totemnik.client.ClientFrozen;
import com.totemnik.client.GlitchState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	/** A fixed partial tick stops frozen mobs from jittering between frames. */
	@ModifyVariable(method = "extractEntity", at = @At("HEAD"), argsOnly = true)
	private float stillMobs$lockPose(float partialTick, Entity entity) {
		return ClientFrozen.isSettled(entity) ? 1.0F : partialTick;
	}

	@Inject(method = "extractEntity", at = @At("RETURN"))
	private void stillMobs$mark(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
		boolean glitched = ClientFrozen.isStillBody(entity);
		((GlitchState) cir.getReturnValue()).stillMobs$setSeed(glitched ? entity.getUUID().hashCode() | 1 : 0);
	}
}
