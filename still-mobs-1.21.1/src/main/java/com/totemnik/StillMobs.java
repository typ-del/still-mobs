package com.totemnik;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StillMobs implements ModInitializer {
	public static final String MOD_ID = "still-mobs";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CloneInfo.register();
		PayloadTypeRegistry.playS2C().register(FrozenPayload.TYPE, FrozenPayload.CODEC);

		ServerLifecycleEvents.SERVER_STARTED.register(FalseChunks::load);
		ServerLifecycleEvents.SERVER_STARTED.register(StillClones::load);
		ServerTickEvents.END_SERVER_TICK.register(StillClones::tick);
		ServerTickEvents.END_SERVER_TICK.register(FrozenSync::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> StillMobsCommand.register(dispatcher));

		// No damage from anything, except /kill and the void.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!FalseChunks.isFrozenMob(entity) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));

		// Also covers players who join without the client mod.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> block(level.isClientSide(), entity));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> block(level.isClientSide(), entity));
	}

	private static InteractionResult block(boolean clientSide, Entity entity) {
		Entity target = entity instanceof EnderDragonPart part ? part.parentMob : entity;
		return !clientSide && target.level() instanceof ServerLevel && FalseChunks.isFrozenMob(target)
				? InteractionResult.FAIL : InteractionResult.PASS;
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
