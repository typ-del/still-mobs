package com.totemnik;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** /stillmobs on | off | reset | find */
final class StillMobsCommand {
	private StillMobsCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("stillmobs")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("on").executes(c -> set(c, true, "This chunk is now false")))
				.then(Commands.literal("off").executes(c -> set(c, false, "This chunk is now normal")))
				.then(Commands.literal("reset").executes(c -> set(c, null, "This chunk is back to its natural state")))
				.then(Commands.literal("find").executes(StillMobsCommand::find)));
	}

	private static ChunkPos here(CommandSourceStack source) {
		var pos = source.getPosition();
		return new ChunkPos(Math.floorDiv((int) Math.floor(pos.x), 16), Math.floorDiv((int) Math.floor(pos.z), 16));
	}

	private static int set(CommandContext<CommandSourceStack> context, Boolean value, String message) {
		CommandSourceStack source = context.getSource();
		FalseChunks.set(source.getLevel(), here(source), value);
		source.sendSuccess(() -> Component.literal(message), true);
		return 1;
	}

	private static int find(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getLevel();
		ChunkPos start = here(source);
		for (int r = 0; r <= 64; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
					ChunkPos pos = new ChunkPos(start.x() + dx, start.z() + dz);
					if (FalseChunks.isFalse(level, pos)) {
						source.sendSuccess(() -> Component.literal(
								"False chunk at x=" + (pos.x() * 16 + 8) + " z=" + (pos.z() * 16 + 8)), false);
						return 1;
					}
				}
			}
		}
		source.sendFailure(Component.literal("No false chunk within 64 chunks"));
		return 0;
	}
}
