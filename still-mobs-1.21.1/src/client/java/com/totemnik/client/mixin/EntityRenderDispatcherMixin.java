package com.totemnik.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totemnik.client.ClientFrozen;
import com.totemnik.client.CloneDisplay;
import com.totemnik.client.CloneDisplays;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	/** A fixed partial tick stops frozen mobs from jittering between frames. Ordinal 1: ordinal 0 is the yaw. */
	@ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float stillMobs$lockPose(float partialTick, Entity entity) {
		return ClientFrozen.isSettled(entity) ? 1.0F : partialTick;
	}

	/** Draws a player in place of a clone's armor stand. */
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void stillMobs$drawClone(Entity entity, double x, double y, double z, float yaw, float partialTick,
			PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (!(entity instanceof ArmorStand stand)) return;
		CloneDisplay clone = CloneDisplays.get(stand);
		if (clone == null) return;
		((EntityRenderDispatcher) (Object) this).render(clone, x, y, z, yaw, 1.0F, pose, buffers, light);
		ci.cancel();
	}
}
