package com.totemnik;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;

/** Decides which chunks are "false". Picked from the world seed, so they stay put between restarts. */
public final class FalseChunks {
	static final String CLONE_TAG = "still-mobs.clone";
	private static final String FILE = "still-mobs-chunks.txt";
	/** Chunks changed with /stillmobs, keyed "dimension x z". */
	private static final Map<String, Boolean> OVERRIDES = new ConcurrentHashMap<>();
	private static int percent = 5;

	private FalseChunks() {
	}

	public static void load(MinecraftServer server) {
		OVERRIDES.clear();
		percent = 5;
		try {
			Path config = FabricLoader.getInstance().getConfigDir().resolve("still-mobs.properties");
			if (Files.exists(config)) {
				Properties properties = new Properties();
				try (var reader = Files.newBufferedReader(config)) {
					properties.load(reader);
				}
				percent = Math.clamp(Integer.parseInt(properties.getProperty("false_chunk_percent", "5").trim()), 0, 100);
			} else {
				Files.writeString(config, "# How many chunks out of 100 are false (0-100)\nfalse_chunk_percent=5\n");
			}
			Path saved = server.getWorldPath(LevelResource.ROOT).resolve(FILE);
			if (Files.exists(saved)) {
				for (String line : Files.readAllLines(saved)) {
					int split = line.lastIndexOf('=');
					if (split > 0) OVERRIDES.put(line.substring(0, split), Boolean.parseBoolean(line.substring(split + 1)));
				}
			}
		} catch (IOException | NumberFormatException e) {
			StillMobs.LOGGER.warn("Could not read Still Mobs settings", e);
		}
	}

	/** value == null returns the chunk to its natural state. */
	public static void set(ServerLevel level, ChunkPos pos, Boolean value) {
		if (value == null) OVERRIDES.remove(key(level, pos));
		else OVERRIDES.put(key(level, pos), value);
		List<String> lines = new ArrayList<>();
		OVERRIDES.forEach((k, v) -> lines.add(k + "=" + v));
		try {
			Files.write(level.getServer().getWorldPath(LevelResource.ROOT).resolve(FILE), lines);
		} catch (IOException e) {
			StillMobs.LOGGER.warn("Could not save false chunks", e);
		}
	}

	private static String key(ServerLevel level, ChunkPos pos) {
		return level.dimension().identifier() + " " + pos.x() + " " + pos.z();
	}

	public static boolean isFalse(ServerLevel level, ChunkPos pos) {
		if (!OVERRIDES.isEmpty()) {
			Boolean forced = OVERRIDES.get(key(level, pos));
			if (forced != null) return forced;
		}
		long h = level.getSeed() ^ (pos.pack() * 0x9E3779B97F4A7C15L) ^ level.dimension().identifier().hashCode();
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		return Math.floorMod(h ^ (h >>> 31), 100) < percent;
	}

	/** True for still mobs: wild mobs in a false chunk, and every clone. */
	public static boolean isFrozenMob(Entity entity) {
		if (!(entity instanceof LivingEntity living) || !living.isAlive() || !(living.level() instanceof ServerLevel level)) {
			return false;
		}
		if (isClone(living)) return true;
		return living instanceof Mob mob && !isTamed(mob) && !carriesPlayer(mob) && isFalse(level, mob.chunkPosition());
	}

	public static boolean isClone(Entity entity) {
		return entity.entityTags().contains(CLONE_TAG);
	}

	/** Tamed pets and mounts keep working in false chunks. */
	public static boolean isTamed(Mob mob) {
		if (mob instanceof TamableAnimal pet && pet.isTame()) return true;
		if (mob instanceof AbstractHorse horse && horse.isTamed()) return true;
		return mob instanceof OwnableEntity owned && owned.getOwnerReference() != null;
	}

	/** Should this entity stop ticking? Includes boats and minecarts carrying a frozen mob. */
	public static boolean isHeld(Entity entity) {
		if (entity instanceof Player || carriesPlayer(entity)) return false;
		if (isFrozenMob(entity)) return true;
		if (entity instanceof Mob) return false;
		for (Entity passenger : entity.getIndirectPassengers()) {
			if (isFrozenMob(passenger)) return true;
		}
		return false;
	}

	private static boolean carriesPlayer(Entity entity) {
		if (!entity.isVehicle()) return false; // cheap exit, this runs for every entity every tick
		for (Entity passenger : entity.getIndirectPassengers()) {
			if (passenger instanceof Player) return true;
		}
		return false;
	}
}
