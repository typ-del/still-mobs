package com.totemnik;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.world.item.component.ResolvableProfile;

/** What a player clone looks like. 1.21.1 has no mannequins, so this is saved on an armor stand. */
public record CloneInfo(ResolvableProfile profile, boolean leftHanded, float headYaw, String pose) {
	public static final Codec<CloneInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ResolvableProfile.CODEC.fieldOf("profile").forGetter(CloneInfo::profile),
			Codec.BOOL.fieldOf("left_handed").forGetter(CloneInfo::leftHanded),
			Codec.FLOAT.fieldOf("head_yaw").forGetter(CloneInfo::headYaw),
			Codec.STRING.fieldOf("pose").forGetter(CloneInfo::pose))
			.apply(instance, CloneInfo::new));

	public static final AttachmentType<CloneInfo> ATTACHMENT =
			AttachmentRegistry.createPersistent(StillMobs.id("clone"), CODEC);

	/** Loads this class at startup, so the attachment exists before any world is read. */
	static void register() {
	}
}
