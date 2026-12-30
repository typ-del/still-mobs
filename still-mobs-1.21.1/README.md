# Still Mobs (Fabric, Minecraft 1.21.1)

Some chunks are "false": mobs there freeze, cannot be hit, and glitch into themselves.

## Build
    ./gradlew build        (Windows: gradlew.bat build), needs Java 21
The mod is build/libs/still-mobs-1.0.0.jar (not the -sources one). Fabric API is required.

## Where to install
- Singleplayer: your own mods folder.
- Multiplayer: the server's mods folder. Players also need it to see the glitches and hear the sounds;
  without it they can still join, and mobs are still frozen and unhittable.

## Pets and clones
- Tamed animals keep walking in false chunks.
- A pet leaves a still clone where it entered, once it has moved about 2.5 blocks away.
- Players have a 3% chance to do the same, rolled each time they enter.
- 1.21.1 has no mannequins: a player clone is a locked armor stand. With the mod it looks like the player;
  without it, an armor stand wearing their head and gear.
- One clone per chunk, ever (saved in the world's still-mobs-clones.txt). Remove one with
  /kill @e[tag=still-mobs.clone,limit=1,sort=nearest]

## Commands (operator / cheats)
- /stillmobs find    nearest false chunk
- /stillmobs on      make this chunk false
- /stillmobs off     make this chunk normal
- /stillmobs reset   undo on/off for this chunk

## Settings
config/still-mobs.properties: false_chunk_percent (default 5). Restart after editing.
## Sounds
Every .ogg (Vorbis) in assets/music is a music track, every .ogg in assets/sounds is a random effect.
Use mono files so they sound like they come from the mob. Rebuild after adding or removing files.
Volume and range are at the top of StillSounds.java. Uses the Ambient/Environment volume slider.
