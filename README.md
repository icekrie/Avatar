# Avatar Bending (Fabric, Minecraft 26.2)

## Controls
Z X C V = abilities 1-4 | R = switch sub-element (lvl 10+) | G = switch element (Avatar) | B = Avatar State (Avatar)
Riding Appa: W fly where you look, Space up, Sprint down, Shift dismount.

## Elements
Air: Blast, Jet, Tornado, Barrier
Water: Whip, Bullet, Healing, Tidal Wave   -> Ice: Shards, Freeze, Spikes, Blizzard
Earth: Rock, Wall, Launch, Earthquake      -> Sand: Blast, Sandstorm, Quicksand, Surf
                                           -> Metal: Shards, Cable, Armor, Prison
Fire: Blast, Flamethrower, Wall, Combustion -> Lightning: Spark, Strike, Chain, Thunderstorm

## Getting started
Craft a scroll (paper + feather/prismarine shard/iron ingot/blaze powder + diamond) and right-click,
or use /bending choose <air|water|earth|fire>.
Avatar Crystal (4 scrolls + nether star) makes you the Avatar. Admin: /bending avatar, level, refill, reset.
Chi-Blocking Gloves: hit a target to block its bending. Appa Whistle: calls Appa. /summon avatarbending:momo

## Effects
avatarbending:stun, frostbite, shocked, chi_blocked

Build: Java 25 + Gradle 9 (see .github/workflows/build.yml for GitHub Actions).

## Temples & enemies
Temples generate on new Overworld chunks: Air (mountains), Water (cold biomes), Fire (hot biomes), Earth (everything else).
Each has an altar chest (scroll + loot), a Bending Master (right-click: first time gives the element,
later gives xp lessons for that element) and 2 Guardians that shoot that element at you (25% scroll drop).
Admin: /bending locate <element>, /bending buildtemple <element> (builds 8 blocks in front of you, good for testing).
Custom enemy: /summon minecraft:vindicator ~ ~ ~ {Tags:["avatarbending_enemy_fire"]}
