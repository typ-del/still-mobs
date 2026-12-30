package com.totemnik.client;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totemnik.client.mixin.ModelPartAccessor;

import net.minecraft.client.model.geom.ModelPart;

/** Draws a second, twisted copy of the body parts of a model, while the model itself is being drawn. */
public final class GlitchRenderer {
	/** 0 means "draw normally". */
	private static int seed;
	private static int depth;
	private static boolean copying;

	private GlitchRenderer() {
	}

	public static void begin(int newSeed) {
		seed = newSeed;
		depth = 0;
	}

	public static void end() {
		seed = 0;
		depth = 0;
		copying = false;
	}

	public static void enter() {
		if (seed != 0 && !copying) depth++;
	}

	/** Once a top level part has been drawn, adds its copies. */
	public static void leave(ModelPart part, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
		if (seed == 0 || copying || --depth > 0 || !part.visible) return;
		copying = true;
		// Based on the pivot, so layers such as hat and head twist together.
		int partSeed = 31 * (31 * (31 * seed + Float.hashCode(part.x)) + Float.hashCode(part.y)) + Float.hashCode(part.z);
		boolean hasCubes = !((ModelPartAccessor) (Object) part).stillMobs$cubes().isEmpty();
		if (hasCubes) copy(part, pose, buffer, light, overlay, color, partSeed);
		children(part, pose, buffer, light, overlay, color, partSeed, hasCubes);
		copying = false;
	}

	private static void children(ModelPart part, PoseStack pose, VertexConsumer buffer, int light, int overlay, int color,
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
			children(child, pose, buffer, light, overlay, color, childSeed, insideCopy || copy);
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
