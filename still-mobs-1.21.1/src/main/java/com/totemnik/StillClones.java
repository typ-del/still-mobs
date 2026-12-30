package com.totemnik;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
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
		String key = level.dimension().location() + " " + chunk.x + " " + chunk.z;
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
		if (!level.hasChunk(spot.chunk().x, spot.chunk().z)) return false;
		LivingEntity clone = original instanceof ServerPlayer player ? playerClone(level, player, spot) : petClone(level, original);
		if (clone == null) return false;

		clone.addTag(FalseChunks.CLONE_TAG);
		clone.moveTo(spot.pos().x, spot.pos().y, spot.pos().z, spot.yRot(), spot.xRot());
		clone.setYBodyRot(spot.yRot());
		clone.setYHeadRot(spot.headRot());
		clone.setPose(spot.pose());
		clone.setDeltaMovement(Vec3.ZERO);
		return level.addFreshEntity(clone);
	}

	/** An armor stand with the player's gear. Players with the mod see it as the player. */
	private static LivingEntity playerClone(ServerLevel level, ServerPlayer player, Spot spot) {
		ArmorStand clone = EntityType.ARMOR_STAND.create(level);
		if (clone == null) return null;
		CompoundTag data = new CompoundTag();
		clone.saveWithoutId(data);
		data.putBoolean("ShowArms", true);
		data.putBoolean("NoBasePlate", true);
		data.putBoolean("NoGravity", true);
		data.putBoolean("Invulnerable", true);
		data.putInt("DisabledSlots", 4144959); // nothing can be taken, swapped or added
		clone.load(data);

		ResolvableProfile profile = new ResolvableProfile(player.getGameProfile());
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
				EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
			clone.setItemSlot(slot, player.getItemBySlot(slot).copy());
		}
		if (clone.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
			ItemStack head = new ItemStack(Items.PLAYER_HEAD);
			head.set(DataComponents.PROFILE, profile);
			clone.setItemSlot(EquipmentSlot.HEAD, head);
		}
		clone.setAttached(CloneInfo.ATTACHMENT, new CloneInfo(profile, player.getMainArm() == HumanoidArm.LEFT,
				spot.headRot(), spot.pose().name()));
		return clone;
	}

	private static LivingEntity petClone(ServerLevel level, LivingEntity pet) {
		CompoundTag data = new CompoundTag();
		pet.saveWithoutId(data);
		// Keep the looks, drop identity, riders, leads and chest contents.
		data.remove("UUID");
		data.remove("Passengers");
		data.remove("leash");
		data.remove("Items");
		if (!(pet.getType().create(level) instanceof LivingEntity clone)) return null;
		clone.load(data);
		return clone;
	}
}
