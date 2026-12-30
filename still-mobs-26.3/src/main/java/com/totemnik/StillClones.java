package com.totemnik;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.totemnik.mixin.MannequinInvoker;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Pets (always) and players (sometimes) leave a still copy behind in a false chunk. One per chunk, ever. */
final class StillClones {
	private static final String FILE = "still-mobs-clones.txt";
	private static final float PLAYER_CHANCE = 0.03F;
	private static final double LEAVE_DISTANCE = 2.5;

	/** Chunks that have had their clone. Saved with the world. */
	private static final Set<String> USED = new HashSet<>();
	private static final Map<UUID, Visit> VISITS = new HashMap<>();

	/** spot is null when no clone is waiting to be left in this chunk. */
	private record Visit(String chunk, Spot spot) {
	}

	private record Spot(ServerLevel level, ChunkPos chunk, Vec3 pos, float yRot, float xRot, float headRot, Pose pose) {
	}

	private StillClones() {
	}

	static void load(MinecraftServer server) {
		USED.clear();
		VISITS.clear();
		try {
			Path path = file(server);
			if (Files.exists(path)) USED.addAll(Files.readAllLines(path));
		} catch (IOException e) {
			StillMobs.LOGGER.warn("Could not read clone list", e);
		}
	}

	private static Path file(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve(FILE);
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 2 != 0) return;
		for (ServerLevel level : server.getAllLevels()) {
			// Collect first: spawning while iterating the entity list is not safe.
			var walkers = new java.util.ArrayList<LivingEntity>();
			for (Entity entity : level.getAllEntities()) {
				if (entity instanceof Mob mob && mob.isAlive() && !FalseChunks.isClone(mob) && FalseChunks.isTamed(mob)) {
					walkers.add(mob);
				}
			}
			for (ServerPlayer player : level.players()) {
				if (player.isAlive() && !player.isSpectator()) walkers.add(player);
			}
			for (LivingEntity walker : walkers) visit(level, walker);
		}
	}

	private static void visit(ServerLevel level, LivingEntity walker) {
		ChunkPos chunk = walker.chunkPosition();
		String key = level.dimension().identifier() + " " + chunk.x() + " " + chunk.z();
		Visit visit = VISITS.get(walker.getUUID());

		if (visit != null && visit.spot() != null && visit.spot().level() == level && !USED.contains(visit.chunk())) {
			double distance = walker.position().distanceTo(visit.spot().pos());
			boolean left = !visit.chunk().equals(key);
			if (distance >= LEAVE_DISTANCE || left && distance >= 1) {
				if (spawn(walker, visit.spot())) markUsed(level.getServer(), visit.chunk());
				VISITS.put(walker.getUUID(), new Visit(visit.chunk(), null));
				visit = VISITS.get(walker.getUUID());
			}
		}

		if (visit != null && visit.chunk().equals(key)) return;

		if (USED.contains(key) || !FalseChunks.isFalse(level, chunk)) {
			VISITS.put(walker.getUUID(), new Visit(key, null));
		} else if (walker.onGround() || walker.isInWater()) {
			// Players get one 3% roll each time they enter the chunk.
			boolean leaves = !(walker instanceof ServerPlayer) || level.getRandom().nextFloat() < PLAYER_CHANCE;
			Spot spot = leaves ? new Spot(level, chunk, walker.position(), walker.getYRot(), walker.getXRot(),
					walker.getYHeadRot(), walker.getPose()) : null;
			VISITS.put(walker.getUUID(), new Visit(key, spot));
		}
	}

	private static void markUsed(MinecraftServer server, String chunk) {
		USED.add(chunk);
		try {
			Files.write(file(server), USED);
		} catch (IOException e) {
			StillMobs.LOGGER.warn("Could not save clone list", e);
		}
	}

	private static boolean spawn(LivingEntity original, Spot spot) {
		ServerLevel level = spot.level();
		if (!level.hasChunk(spot.chunk().x(), spot.chunk().z())) return false;
		LivingEntity clone = original instanceof ServerPlayer player ? playerClone(level, player) : petClone(level, original);
		if (clone == null) return false;

		clone.addTag(FalseChunks.CLONE_TAG);
		clone.snapTo(spot.pos(), spot.yRot(), spot.xRot());
		clone.setYHeadRot(spot.headRot());
		clone.setYBodyRot(spot.yRot());
		clone.setPose(spot.pose());
		clone.setDeltaMovement(Vec3.ZERO);
		return level.addFreshEntity(clone);
	}

	private static LivingEntity playerClone(ServerLevel level, ServerPlayer player) {
		Mannequin clone = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
		if (clone == null) return null;
		MannequinInvoker invoker = (MannequinInvoker) clone;
		invoker.stillMobs$setProfile(ResolvableProfile.createResolved(player.getGameProfile()));
		invoker.stillMobs$setImmovable(true);
		invoker.stillMobs$setHideDescription(true);
		clone.setMainArm(player.getMainArm());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			clone.setItemSlot(slot, player.getItemBySlot(slot).copy());
		}
		return clone;
	}

	private static LivingEntity petClone(ServerLevel level, LivingEntity pet) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		pet.saveWithoutId(output);
		CompoundTag data = output.buildResult();
		// Keep the looks, drop identity, riders, leads and chest contents.
		data.remove("UUID");
		data.remove("Passengers");
		data.remove("leash");
		data.remove("Items");
		if (!(pet.getType().create(level, EntitySpawnReason.COMMAND) instanceof LivingEntity clone)) return null;
		clone.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
		return clone;
	}
}
