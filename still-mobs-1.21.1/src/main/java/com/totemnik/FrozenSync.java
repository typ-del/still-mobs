package com.totemnik;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

final class FrozenSync {
	private FrozenSync() {
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 5 != 0) return;
		for (ServerLevel level : server.getAllLevels()) {
			if (level.players().isEmpty()) continue;
			List<Entity> held = new ArrayList<>();
			for (Entity entity : level.getAllEntities()) {
				if (FalseChunks.isHeld(entity)) held.add(entity);
			}
			for (ServerPlayer player : level.players()) {
				if (!ServerPlayNetworking.canSend(player, FrozenPayload.TYPE)) continue;
				int[] ids = held.stream().filter(e -> e.distanceToSqr(player) < 160 * 160).mapToInt(Entity::getId).toArray();
				List<FrozenPayload.Clone> clones = held.stream()
						.filter(e -> e.distanceToSqr(player) < 160 * 160 && e.hasAttached(CloneInfo.ATTACHMENT))
						.map(e -> new FrozenPayload.Clone(e.getId(), e.getAttached(CloneInfo.ATTACHMENT)))
						.toList();
				ServerPlayNetworking.send(player, new FrozenPayload(ids, clones));
			}
		}
	}
}
