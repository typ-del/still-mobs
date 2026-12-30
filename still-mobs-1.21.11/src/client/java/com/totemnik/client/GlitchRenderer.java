package com.totemnik.client;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totemnik.client.mixin.ModelPartAccessor;

import net.minecraft.client.model.geom.ModelPart;

/** Draws a second, twisted copy of the body parts of a model. */
public final class GlitchRenderer {
	private GlitchRenderer() {
	}

	public static void render(ModelPart part, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
			int seed, boolean insideCopy) {
		if (!part.visible) return;
		pose.pushPose();
		part.translateAndRotate(pose);
		for (Map.Entry<String, ModelPart> entry : ((ModelPartAccessor) (Object) part).stillMobs$children().entrySet()) {
			ModelPart child = entry.getValue();
			// Every head is doubled; otherwise only the outermost part that has visible geometry.
			boolean copy = child.visible && (entry.getKey().equals("head")
					|| !insideCopy && !((ModelPartAccessor) (Object) child).stillMobs$cubes().isEmpty());
			int childSeed = 31 * seed + entry.getKey().hashCode();
			if (copy) copy(child, pose, buffer, light, overlay, color, childSeed);
			render(child, pose, buffer, light, overlay, color, childSeed, insideCopy || copy);
		}
		pose.popPose();
	}

	private static void copy(ModelPart part, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color, int seed) {
		int mixed = seed * 0x9E3779B9;
		float degrees = 12 + ((mixed >>> 16) / 65535F) * 13; // 12 to 25, turned to the right
		float shift = 0.5F + ((mixed >>> 8) & 255) / 255F; // model units (1/16 of a block)
		float x = part.x, z = part.z, yRot = part.yRot;
		part.x += (mixed & 1) == 0 ? shift : -shift;
		part.z += (mixed & 2) == 0 ? shift : -shift;
		part.yRot += (float) Math.toRadians(degrees);
		part.render(pose, buffer, light, overlay, color);
		part.x = x;
		part.z = z;
		part.yRot = yRot;
	}
}
