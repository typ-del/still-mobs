package com.totemnik.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totemnik.client.ClientFrozen;
import com.totemnik.client.CloneDisplay;
import com.totemnik.client.GlitchRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
	private void stillMobs$duplicateParts(EntityModel<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay,
			int color, LivingEntity entity) {
		int seed = 0;
		if (entity instanceof CloneDisplay clone) seed = clone.seed();
		else if (ClientFrozen.isStillBody(entity)) seed = entity.getUUID().hashCode() | 1;

		GlitchRenderer.begin(seed);
		try {
			model.renderToBuffer(pose, buffer, light, overlay, color);
		} finally {
			GlitchRenderer.end();
		}
	}

	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void stillMobs$noCloneName(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof CloneDisplay) cir.setReturnValue(false);
	}
}
