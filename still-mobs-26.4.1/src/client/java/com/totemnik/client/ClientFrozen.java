package com.totemnik.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;

/** The client's copy of what the server says is frozen. */
public final class ClientFrozen {
	/** Entity id to ticks spent frozen. */
	private static final Map<Integer, Integer> AGES = new HashMap<>();

	private ClientFrozen() {
	}

	static void update(int[] ids) {
		Map<Integer, Integer> next = new HashMap<>();
		for (int id : ids) next.put(id, AGES.getOrDefault(id, 0));
		AGES.clear();
		AGES.putAll(next);
	}

	static void tick() {
		AGES.replaceAll((id, age) -> Math.min(age + 1, 100));
	}

	static void clear() {
		AGES.clear();
	}

	static Iterable<Integer> ids() {
		return AGES.keySet();
	}

	public static boolean isFrozen(Entity entity) {
		return entity.level().isClientSide() && AGES.containsKey(entity.getId());
	}

	/** Frozen mobs and player clones, as opposed to held boats and minecarts. */
	public static boolean isStillBody(Entity entity) {
		return (entity instanceof Mob || entity instanceof Mannequin) && isFrozen(entity);
	}

	/** True after a few ticks, so the last position update (or a clone's skin) can arrive before the pose locks. */
	public static boolean isSettled(Entity entity) {
		return isFrozen(entity) && AGES.get(entity.getId()) >= (entity instanceof Mannequin ? 40 : 5);
	}
}
