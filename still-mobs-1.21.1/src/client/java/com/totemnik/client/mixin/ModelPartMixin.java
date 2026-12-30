package com.totemnik.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totemnik.client.GlitchRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.geom.ModelPart;

@Mixin(ModelPart.class)
public class ModelPartMixin {
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"))
	private void stillMobs$enter(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
		GlitchRenderer.enter();
	}

	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("RETURN"))
	private void stillMobs$leave(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
		GlitchRenderer.leave((ModelPart) (Object) this, pose, buffer, light, overlay, color);
	}
}
