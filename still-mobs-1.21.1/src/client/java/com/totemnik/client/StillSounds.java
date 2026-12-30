package com.totemnik.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.totemnik.StillMobs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** All sound comes out of still mobs, never out of chunks. Uses the Ambient volume slider. */
final class StillSounds {
	// Change these to taste. Volume is 0 to 1, ranges are in blocks.
	private static final float MUSIC_VOLUME = 0.12F;
	private static final double MUSIC_RANGE = 6;
	private static final float EFFECT_VOLUME = 1.0F;
	private static final double EFFECT_RANGE = 10;
	/** Music speed. In Minecraft, speed and pitch are one value, so they always match. */
	private static final float MIN_SPEED = 0.7F;
	private static final float MAX_SPEED = 1.3F;

	private static final RandomSource RANDOM = RandomSource.create();
	/** Tracks not yet played in this shuffle round. */
	private static final List<ResourceLocation> QUEUE = new ArrayList<>();

	private static MobSound music;
	private static ResourceLocation lastTrack;
	private static int musicWait;
	private static int countdown = nextDelay();

	private StillSounds() {
	}

	/** 1.5 to 3 minutes. */
	private static int nextDelay() {
		return 1800 + RANDOM.nextInt(1801);
	}

	static void tick(Minecraft client) {
		if (client.isPaused() || client.level == null || client.player == null) return;

		if (musicWait > 0) musicWait--;
		if (music == null || !client.getSoundManager().isActive(music)) {
			Entity mob = nearest(client, MUSIC_RANGE);
			if (mob != null && musicWait == 0) {
				ResourceLocation track = nextTrack(client);
				if (track != null) {
					float speed = MIN_SPEED + RANDOM.nextFloat() * (MAX_SPEED - MIN_SPEED);
					music = new MobSound(client, track, mob, MUSIC_VOLUME, MUSIC_RANGE, speed);
					client.getSoundManager().play(music);
				}
				musicWait = 20;
			}
		}

		Entity mob = nearest(client, EFFECT_RANGE);
		if (mob != null && --countdown <= 0) {
			List<ResourceLocation> effects = find(client, "effect/");
			if (!effects.isEmpty()) {
				ResourceLocation effect = effects.get(RANDOM.nextInt(effects.size()));
				client.getSoundManager().play(new MobSound(client, effect, mob, EFFECT_VOLUME, EFFECT_RANGE, 1.0F));
			}
			countdown = nextDelay();
		}
	}

	static void reset(Minecraft client) {
		if (music != null) client.getSoundManager().stop(music);
		music = null;
		countdown = nextDelay();
	}

	private static List<ResourceLocation> find(Minecraft client, String prefix) {
		return new ArrayList<>(client.getSoundManager().getAvailableSounds().stream()
				.filter(id -> id.getNamespace().equals(StillMobs.MOD_ID) && id.getPath().startsWith(prefix))
				.toList());
	}

	/** Every track once in random order, then reshuffle. */
	private static ResourceLocation nextTrack(Minecraft client) {
		if (QUEUE.isEmpty()) {
			QUEUE.addAll(find(client, "music/"));
			Collections.shuffle(QUEUE);
			// Don't open a new round with the track that just played.
			if (QUEUE.size() > 1 && QUEUE.getFirst().equals(lastTrack)) Collections.swap(QUEUE, 0, QUEUE.size() - 1);
		}
		lastTrack = QUEUE.isEmpty() ? null : QUEUE.removeFirst();
		return lastTrack;
	}

	private static Entity nearest(Minecraft client, double range) {
		Entity best = null;
		double bestDistance = range;
		for (int id : ClientFrozen.ids()) {
			Entity entity = client.level.getEntity(id);
			if (entity == null || !ClientFrozen.isStillBody(entity)) continue;
			double distance = entity.distanceTo(client.player);
			if (distance < bestDistance) {
				best = entity;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** A sound positioned on one mob, fading out with distance from it. */
	private static final class MobSound extends AbstractTickableSoundInstance {
		private final Minecraft client;
		private final Entity mob;
		private final float maxVolume;
		private final double range;

		MobSound(Minecraft client, ResourceLocation id, Entity mob, float maxVolume, double range, float speed) {
			// Not registered on purpose: registering would stop players without the mod from joining.
			super(SoundEvent.createVariableRangeEvent(id), SoundSource.AMBIENT, RandomSource.create());
			this.client = client;
			this.mob = mob;
			this.maxVolume = maxVolume;
			this.range = range;
			this.pitch = speed;
			this.attenuation = SoundInstance.Attenuation.NONE; // distance is handled in tick()
			follow();
			this.volume = Math.max(targetVolume(), 0.001F);
		}

		private void follow() {
			x = mob.getX();
			y = mob.getEyeY();
			z = mob.getZ();
		}

		/** Full within a third of the range, silent at the edge. */
		private float targetVolume() {
			if (client.player == null || mob.level() != client.level || mob.isRemoved() || !ClientFrozen.isFrozen(mob)) return 0;
			double distance = mob.distanceTo(client.player);
			return maxVolume * (float) Math.clamp((range - distance) / (range * 2 / 3), 0, 1);
		}

		@Override
		public void tick() {
			follow();
			float target = targetVolume();
			float step = maxVolume / 10;
			volume += Math.clamp(target - volume, -step, step);
			if (target <= 0 && volume <= 0.001F) stop();
		}
	}
}
