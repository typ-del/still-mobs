package com.totemnik.client;

import java.util.HashMap;
import java.util.Map;

import com.totemnik.CloneInfo;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class CloneDisplays {
	private static final Map<Integer, CloneDisplay> DISPLAYS = new HashMap<>();

	private CloneDisplays() {
	}

	/** The player to draw instead of this armor stand, or null if it isn't a clone. */
	public static CloneDisplay get(ArmorStand stand) {
		CloneInfo info = ClientFrozen.clone(stand.getId());
		if (info == null || !(stand.level() instanceof ClientLevel level)) return null;
		CloneDisplay display = DISPLAYS.get(stand.getId());
		if (display == null || display.level() != level
				|| !display.profile().equals(info.profile().gameProfile())) {
			display = new CloneDisplay(level, info.profile().gameProfile());
			DISPLAYS.put(stand.getId(), display);
		}
		display.copyFrom(stand, info);
		return display;
	}

	static void clear() {
		DISPLAYS.clear();
	}
}
