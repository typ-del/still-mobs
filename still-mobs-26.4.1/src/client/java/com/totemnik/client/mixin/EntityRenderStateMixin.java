package com.totemnik.client.mixin;

import com.totemnik.client.GlitchState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements GlitchState {
	@Unique
	private int stillMobs$seed;

	@Override
	public int stillMobs$getSeed() {
		return stillMobs$seed;
	}

	@Override
	public void stillMobs$setSeed(int seed) {
		stillMobs$seed = seed;
	}
}
