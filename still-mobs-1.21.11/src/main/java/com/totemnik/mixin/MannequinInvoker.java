package com.totemnik.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;

@Mixin(Mannequin.class)
public interface MannequinInvoker {
	@Invoker("setProfile")
	void stillMobs$setProfile(ResolvableProfile profile);

	@Invoker("setImmovable")
	void stillMobs$setImmovable(boolean immovable);

	@Invoker("setHideDescription")
	void stillMobs$setHideDescription(boolean hide);
}
