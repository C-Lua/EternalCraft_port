EternalCraft port (Minecraft 26.4.1 / Forge 68.0.4)

Build and run
1. Install JDK 25.
2. Extract the Forge 26.4.1-68.0.4 MDK.
3. Replace the MDK "src" folder with the "src" folder from this package.
4. Inside the MDK run:  ./gradlew runClient   (Windows: gradlew runClient)
5. If something fails, keep the terminal output or run/logs/latest.log.

In game
- G: switch between the mod level bar and the vanilla XP bar.
- Inventory (survival): attribute panel with + buttons, Reset Masteries and Runes.
- Runes only work inside the 3 rune slots.
- Commands: /ec  /ec shop  /ec runes  /ec resetmasteries  /ec add damage|health|mining

v92
- Nightmare takes at most 10 damage per hit until you have beaten him once, then 20 (bonuses can't go over it).
- Nightmare Necklace: no longer drawn on the character when worn.
- Permafrost Sword bar: drawn at the art's real width.
- Frenetic Sword bar uses the same original art (blue, red when about to run out).

v91
- Story messages on the first kill: Colossus (chat), Nightmare and Infernos (above the XP bar).
- No haunting near the Nightmare boss.
- Infernos: no more 30 damage cap per hit or damage reduction from the player's level; at most 6 Fel Guards alive; health stops at 666 until the last stand.
- Hundir: goes after the player and hits in melee between abilities; the enraged ice vanishes without water.
- Nightmare Ghost: no natural spawns on the surface. After the first Colossus kill: message in chat, extra ghosts
  in caves (2 days without sleeping) and the rare new moon event.

v90
- Titan's map is named "???" until the player has killed the Colossus.
- Nightmare Ghost: more frequent in caves, rare on the surface on new moon nights, chat warning.

v89
- Nightmare summons drop nothing (no experience orbs either). Nightmare takes up to 20 damage per hit.
- Nightmare dimension: exit portal, no rain, no natural spawns. No arm swing while walking, only on attacks.
- Level Upper removed from chests.

v88
- Crypt Guardian throws at the start of its ability (shorter animation, Speed II, 0.5 s Blindness).
- Permafrost Sword bar uses the original art and stays while the sword is held.
- Skeletal Warriors and Leaders burn in the sun. Reaper has no spell particles or teleport.
- Nightmare Ghost gives Darkness. Spirit Walker disabled (scroll recipe removed).

v87
- Colossus silverfish no longer turn against him.
- Ground air blasts: fewer particles and sounds, only on free floor, stop at the ceiling, one launch each.
- Colossus temple uses the mod's own decorative blocks and has no chest (new chunks only).
- Titan, Hundir and surface chests: less titanium, adamantite, sapphire and spirit diamond.

v10
- Cataclysm is a crossbow: hold right click to load, click to shoot. Infernal Arrows explode (no block damage).
- Hundir starts dormant: right click him with a Life Essence to wake him.
- Titan: summons stone creepers, calls meteors, or leaps and throws you into the air.
- Test quickly: /give @s eternalcraft:inferno_bow , /give @s eternalcraft:infernal_arrow 64 ,
  /give @s eternalcraft:life_essence , spawn eggs for titan, hundir, decaying_giant, skeletal_warrior (spawn 2 together).

v12
- Juggernaut and Reaper spawn on the Overworld surface; Reaper and Nether Hound spawn in the Nether.
- Titan and Infernos spawners only work on the spawner block of their arenas (the block stays).
- Boss chests: smaller loot, mod items only; Titan and Colossus spawners guaranteed; Hundir has a Life Essence.
- Surface chests (about 1 in 60 new chunks). Life Essence: 20 uses, Regeneration II.
- Mod mobs drop Life Essence (50% to 85%) and non-boss mobs scale with the player's level.
- Chests and arenas only appear in newly generated chunks.

v13
- Juggernaut always drops a piece of its armor and the War Hammer, has a heat/cool particle cycle.
- Juggernaut and Reaper also spawn in daylight (limited).
- Bone Crusher throws nearby mobs into the air (bigger and higher with the Seismic Rune).
- Life Essence: stacks to 16, 20 uses each, 7 s of Regeneration II, 1 s cooldown; Hundir consumes one.
- A mob hit of 80% max health or more gives a 0.1 s Blindness.

v14
- Bone Crusher: right click on a block to use it; 6.7 s cooldown.

v16
- Armor held in a hand no longer triggers the level penalty (wearing it still does).
- Juggernaut: left arm attached, slower (0.23), 16 attack damage, drops exactly one of its items.
- Titan chest: no Spirit Diamond; 50% chance of 1 diamond.

v17
- Juggernaut: no fire particles; periodic burning sound with smoke only while it plays.
- Heavy-hit Blindness lasts 0.5 s.

v18
- Juggernaut: immune to knockback; fire-extinguish sound with its smoke; 2 extra hurt sounds.

v19
- Bone Crusher: white smoke wave and smash sound.
- Titan slam: white smoke instead of explosion particles.
- Titan meteors: smaller blast (power 2.2 -> 1.2).
- Reaper: 10% chance to drop the Life Reaper.

v20
- Permafrost Sword: blue smoke freezing ray (damage + Slowness), temporary ice on water.

v27
- Skeletal Warrior: 2 attack damage (the iron sword is only for looks now); sword aligned in the spin.
- Spin: starts slow, speeds up, then brakes quickly.
- Social moments: 25 s internal cooldown, no critical-hit particles, spin show with applause,
  salute to the Skeletal Leader, rock/paper/scissors with speech bubbles (15% chance the loser gets angry).
- Decaying Giant: slam when close, venom beam when far, shared 7 s cooldown, one sound for each.

v28
- Every skull lost while socializing ends in the headless run.
- Reaper holds the Life Reaper and drops it 25% of the time; it also drops Spirit Dust (50%).
- Life Reaper: 32 uses, attack speed 1.2. Ghoul drops 1-2 rotten flesh. Leviathan disabled.
- Nether Hound breathes fire every 12 s. Force Sword: mobs thrown into walls take 20 damage.

v29
- Every mob has a 35% chance to drop a blank rune.
- Skeletal packs (leader + 3-4 warriors) are more common: spawn weight 30 -> 90.

v30
- Fixed two compile errors. Skeletal pack spawn weight 90 -> 60.

v31
- Skeletal Warrior spin: blade rolled 90 degrees, hips back. Socializes more (15 s cooldown),
  follows the leader, stays close to other warriors without one.
- Decaying Giant: charges 1.5 s, then a slower beam that can be dodged.
- Crypt Guardian toss: smash sound, white smoke at the player's feet, 3 s of extra speed.
- Blindness on a hit of 60% of max health.

v32
- Juggernaut spawns a bit more often (spawn weight 18, looser limit).
- Frenetic Sword: combo counter and stamina bar at the bottom left (Net.sendStamina can be reused).
- Skeletal Warriors: a new reaction 6.7 s after the last one ends.

v34
- Ice Elemental: slow ice bolt when you are 5 to 16 blocks away (1 s charge, it backs away); wristlets stay on; 50% blaze rod.
- Frenetic combo bar next to the hotbar. Frenetic Sword and Bone Crusher are unbreakable; Plague Sword 750.
- Colossus: rises from the stone, ground stomp (jump over it) and boulder throw.
- Powered Ancient Stone + redstone = Colossus (becomes Ancient Stone); the Colossus Spawner recharges it. Right click no longer summons.
- Crypt Guardian toss is ranged (12 blocks). Eternium: diamond pickaxe, rare, near lava. Ores redistributed; Saphir now generates.
- Juggernaut spawns more. Blank rune 1%. Wraith floats and burns in the sun. Assassin: only the eyes. More damage for both.
- Every 5 levels: blue flash and the "masteries" sound.

v36
- Colossus temple: only in deserts and badlands, on the surface, made of sandstone (1 in 100 chunks, new chunks only). It replaces the two underground buildings.

v37
- Colossus is neutral (only fights back) and does not despawn in Peaceful. The powered stone is only spent if he appears.

v39
- Ice Elemental bolt uses the ice orb sprite and the new throw sound.

v40
- Ice Elemental keeps casting (a bolt every 2 s) while you are 5 to 16 blocks away, moving slowly.

v41
- Ice Elemental joins its hands lower, near its middle.
- Juggernaut: extra surface spawn (every 3 min, 30%, 24 to 48 blocks from you, at most 2 nearby).

v42
- Hundir rewritten (Hundir.java): intro over start.ogg, ice vortex, big blast, chase, cascade, ice shards, hail,
  freezing (mash movement/jump/attack to break out), enraged form at 1300 health, ghost for 3 Minecraft days.
- Test in survival: /give @s eternalcraft:life_essence , spawn a hundir, right click him.

v43
- Enraged Hundir: blue energy swirl made from effect1 (textures/entity/hundir_aura.png).

v47
- Life Reaper: 15 uses. Plague Sword: 8 damage.
- Health scaling: all hostile and neutral mobs (vanilla too), +8% per 2 player levels; bosses +4%.
- Health bar for every mob. Life Essence mob drop: 40% to 70%.
- No level up chat messages. Eternium Ore sparkles.
- Titan chest: no Titan Gem or Titan Soul. More Adamantite (+25%) and Eternium (+33%) veins.

v48
- Mining efficiency also speeds up the bare hand. Passive creatures give 1 XP.
- Skeletal packs also spawn in caves (15% with a Nightmare Ghost).
- Decaying Giant: slam adds Wither, contact damage 14, ranged attack throws venom balls.
- Ice Elemental: 10 damage, Slowness on melee and bolts, arms no longer cross.
- Juggernaut turns red while heating.

v49
- Crypt Guardian: skeleton hurt and death sounds, lower pitch.
- Ghoul drops: Plague Sword 5%, Regeneration Plate 10%.
- Reaper: much slower, 50% more damage.
- Armor max health is now in full hearts (values doubled).
- Life Essence: 5% mob drop, 5 s of Regeneration II.

v50
- Titan: the meteor cast lasts 6 s (was 3 s); during it he takes 35% less damage and has a white energy aura.
- Titan leap: the area that throws players has twice the radius (5 -> 10).
- Nightmare Necklace can be worn on the head; sleeping with it takes you to the Nightmare dimension.

v52
- Nightmare Ghost: natural spawn weight 2 -> 15.
- In caves (below sea level), after 2 in-game days without sleeping, extra ghosts appear: every 10 s,
  3% + 0.5% per mod level (max 28%), up to 2 nearby, only in dark spots.

v53
- A Nightmare Ghost within 32 blocks appears on the screen (with 3 s of Blindness and a curse sound) and glows for 5 s.
  At most once every 2 minutes per player; each ghost only does it once.
- Every Nightmare Ghost also glows for 5 s every minute.

v54
- Titan: summoning stone creepers takes 1.2 s (was 3 s).
- While the Titan fights, the arena adds one stone creeper every 4 s (at most 6 summoned alive).

v55
- Nightmare Ghost: when it haunts you, one of 5 new sounds plays (instead of the Elder Guardian curse).

v56
- Nightmare Ghost: faster (0.3 -> 0.42), weaker (1 -> 0.5 damage), teleport dash toward the target every 2.5 s.
- When it hits a player: Blindness X for 20 s, drops a Nightmare Necklace and a Nightmare Spawner, and vanishes.
- New haunt animation: only its face, watching you.

v57
- Titan: no more purple magic (witch) particles.
- Nightmare Ghost: new sound on the dash, and one of 3 new sounds when it hits you.

v58
- Decaying Giant: faster venom (0.45 -> 0.75), now a vomit of balls in 4 sprites of different sizes.
- Its melee slam: Poison and Wither last 7 s.

v59
- Titan leap: damage only within 5 blocks; the throw reaches 10 blocks and is lower the farther you are.

v60
- Titan leap: damage only within 3 blocks of where he lands (throw and fall damage unchanged).
- War Hammer needs level 8, Plague Sword level 7.

v61
- Decaying Giant: the vomit balls come one after the other, in trios (big, medium, small/drops).

v62
- Decaying Giant: the vomit is now a continuous beam (2 balls per tick, no gaps).

v63
- Assassin: becomes visible (with a burst of white particles) when it gets within 3.5 blocks to attack;
  hides again 2 s after you get away.

v64
- Wraith: arms held forward, floats higher, hops and falls slowly.
- Fel Guards hold the Fatality (looks only). Skeletal Leader now holds the Crypt Sword and has a golden skull.
- Titan drops a map to the nearest Colossus temple.
- Skeletal Leader drops the Crypt Sword (5%) instead of the Fatality.
- Skeletal Warrior spin: blade tipped up, lasts 5-9 s, no damage while starting or braking, hits other mobs.
- Knighting replaces the salute (at most once a minute per leader, 25% chance).
- Ice Elemental: faster bolt, arms reach farther forward.

v66
- Hundir arena buried in snowy biomes: only the chest pillar stands above ground (new chunks only).
- Hundir: song starts on waking; dies in a blue and white burst and stays slumped with the ghost sprite.
- Summon attack done in the air, with dust and water; the water drains after 1 s.
- Vortex: four curved arms. Ice rays: machine gun. Explosive shot: giant ball. Chase: big particles.
- Permafrost Sword has the Frenetic combo bar; bar moved closer to the hotbar.

v67
- Hundir's water balls burst in mid-air; he no longer rises.
- Permafrost Sword: stamina bar (5 s of beam) instead of the combo.
- Only one boss song at a time.
- Titan skips the creeper attack with more than 4 Stone Creepers alive.

v68
- Vortex and hail: particle trails on every projectile; the vortex no longer gives Slowness.
- Hail: only slanted falling projectiles (the rising ones are gone).
- Machine gun: white trail. Giant ball: particles disperse faster.
- Chase: particles only from the hands down. Water balls: cross-shaped water.

v69 (Hundir)
- Hail: thrown from above him in falling arcs; bigger, heavier impacts.
- Ice breaking near a player cracks like the elemental bolts; more white flakes on surfaces.
- Freeze text in English, above the XP bar.
- At most 6 summoned elementals; with 4 or more he skips the cascade. Less cascade water.
- Vortex: bigger and slightly higher; enraged form adds a tornado around him.
- Machine gun: 4-8 s of fire, no snowball sound. Particle colour matches the Ice Elemental.
- Enrage charges during his line before going off.
- Death: longer, the ice floor melts, the song cuts to its ending and fades out.

v70 (Hundir)
- Vortex: longer, faster, fewer particles and no white flakes (jump rope).
- Chase: much faster, always pressing; no hit cooldown.
- Wider hail, blast, shard fan and cascade spread for the arena size.
- No struggle bar when frozen. Death: neutral pose.

v71 (Hundir, closer to the original fight video)
- Vortex: two opposite arms (four when enraged); he floats above it.
- Hail: fountain from above his head with white streaks, arms spread.
- Ice cluster always churning under him; ice glints on the frozen screen.

v72 (Hundir, vortex as in the original video)
- Normal: four spiral arms, one passing every 0.8 s, 5 s long, no particle trails.
- Enraged: still cross on the floor under a turning dome of six strings that opens and closes (about 18 s).

v73 (Hundir)
- Enraged vortex: the floor uses the same turning spiral as the normal one; the dome starts higher (12.5 blocks).
- Hail: smaller stones, explosions with a 3 block radius (area damage, bigger particles and floor warning).
- At 1300 health a new ice layer is laid on top of the arena floor (the floor is kept); it melts away afterwards.
- Hundir arena: all vanilla ice and snow biomes accepted (new chunks only).

v74 (Hundir hail, checked against the fight video)
- Hailstones smaller again; each explosion leaves a wide blue and teal cloud.

v75 (Hundir)
- Chase: throws ice balls from both hands and slows down as he gets close.
- Vortex: thick column of big particles in the center.

v76 (Hundir)
- Machine gun: 3 to 5 s (was 4 to 8 s).
- Chase: the ice balls drop from his hands straight to the floor (no fan).

v77 (Hundir ice vortex, translated from the original EntityIceBoss / EntityIceBolt)
- Normal: 4 arms, angle +8.182 a tick, bolts speed up from zero, 144 ticks, he floats 4 blocks up, 9 damage.
- Enraged: floor arms turn +2 a tick; upper vortex falls from 14 blocks up on a circle that opens and closes.
- Not translated: the water bolts at the end of the enraged spell.

v78
- Hundir: original frost ray (2 s to aim, freezes; break line of sight to dodge), awakening blast, repel during hail and cascade,
  each attack used once before repeating, water balls closing the enraged vortex, original sound cues and pitches.
- Poses taken from the original ModelIceBoss, blended between attacks. Pause between attacks 3 s -> 1 s (enraged 2 s -> 0.5 s),
  and he keeps moving during it.

v79
- Enraged ice sheet: square of 49 x 49 blocks. Frozen screen uses the original frozenOverlay.png.
- Hundir pauses 4 s between abilities, 3 s enraged, 2 s at 10% health or less.

v80
- Infernos ported from the original: conflagrate, flamethrower, fire storm, Soul Mark, leap, fireballs,
  meteor opening and last stand at 40% health, with arm/head poses, orange aura and all boss sounds.
- Fire immune, each hit capped at 30, blocks placed in his arena vanish, drops one piece of his gear and a rune.
- Network version is now 8 (client and server must both be updated).
- Test: build the arena (new Nether chunks), use the Infernos Spawner on the infernal stone, in Survival.

v81
- Infernos eyes glow in the dark.
- Nightmare port prepared: sounds, textures and docs/PORTE_NIGHTMARE.md (no gameplay change yet).

v82
- Nightmare ported: teleport, dash, shadow missile, phases 1 and 2, last stand, glowing eyes, aura, sounds and loot.
- If the player he is fighting dies, he and his mobs vanish and a Nightmare Spawner is left where he was.
- Network version is now 9.

v83
- Decaying Giant drops: Plague Sword 25%, Living Chestplate 30%, Rune of Stamina 5% (independent rolls).
- At night, half as many Juggernaut and Decaying Giant spawns.
- Colossus attacks and arm animations translated from the original: Rockfall, Sand Throw, Boulder Avalanche,
  Eruptions, a falling rock every 6 s, loose eruptions; rocks release silverfish. Stomp and aimed boulder removed.
- He stays near where he rose (leash 18 blocks) and heals when nobody is fighting him.
- Test in Survival: power the Powered Ancient Stone in the temple with redstone.

v84
- Mining efficiency from armor, plates, masteries and the Infinite Necklace is halved, as in the original mod
  (speed = tool speed + mining points / 2). Tool speeds and the vanilla Efficiency enchantment are unchanged.
