package com.totemnik.client;

import com.mojang.authlib.GameProfile;
import com.totemnik.CloneInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

/** A player that is never added to the world. It is only drawn in place of a clone's armor stand. */
public final class CloneDisplay extends RemotePlayer {
	private final GameProfile profile;
	private int seed;

	CloneDisplay(ClientLevel level, GameProfile profile) {
		super(level, profile);
		this.profile = profile;
	}

	@Override
	public PlayerSkin getSkin() {
		return Minecraft.getInstance().getSkinManager().getInsecureSkin(profile);
	}

	@Override
	public boolean isModelPartShown(PlayerModelPart part) {
		return true;
	}

	GameProfile profile() {
		return profile;
	}

	public int seed() {
		return seed;
	}

	void copyFrom(ArmorStand stand, CloneInfo info) {
		seed = stand.getUUID().hashCode() | 1;
		setPos(stand.getX(), stand.getY(), stand.getZ());
		setOldPosAndRot();
		// Keeps the cape hanging straight.
		xCloak = xCloakO = stand.getX();
		yCloak = yCloakO = stand.getY();
		zCloak = zCloakO = stand.getZ();
		setYRot(stand.getYRot());
		setXRot(stand.getXRot());
		yRotO = stand.getYRot();
		xRotO = stand.getXRot();
		yBodyRot = yBodyRotO = stand.getYRot();
		yHeadRot = yHeadRotO = info.headYaw();
		setPose(Pose.valueOf(info.pose()));
		setMainArm(info.leftHanded() ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
				EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
			ItemStack stack = stand.getItemBySlot(slot);
			// The head on the stand is only there for players without the mod.
			ResolvableProfile head = stack.get(DataComponents.PROFILE);
			if (slot == EquipmentSlot.HEAD && head != null && head.gameProfile().getId().equals(profile.getId())) {
				stack = ItemStack.EMPTY;
			}
			if (!ItemStack.matches(getItemBySlot(slot), stack)) setItemSlot(slot, stack.copy());
		}
	}
}
