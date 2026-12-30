package com.totemnik.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totemnik.client.GlitchRenderer;
import com.totemnik.client.GlitchState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;

@Mixin(ModelFeatureRenderer.class)
public class ModelFeatureRendererMixin {
	@Redirect(method = "renderModel", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
	private void stillMobs$duplicateParts(Model<?> model, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
			SubmitNodeStorage.ModelSubmit<?> submit) {
		model.renderToBuffer(pose, buffer, light, overlay, color);
		if (submit.state() instanceof GlitchState state && state.stillMobs$getSeed() != 0) {
			GlitchRenderer.render(model.root(), pose, buffer, light, overlay, color, state.stillMobs$getSeed(), false);
		}
	}
}
