## 28.0.0 · Three Legendary Darren Cards

- Added Darren The Holiday Cheerlord, Darren The Dapper Tycoon, and Darren The Culinary Master as Legendary cards with the same pack, binder, duel, tooltip, foil, Chaos Pack, and Gold Pack pipeline as the existing roster.
- Each new card has its own quest, relic effects, 3D summon, and flight landscape.
- The original 53 card-face hashes are unchanged. The card-art manifest now includes the 3 new faces.
- Install 28.0.0 on clients and servers together (network protocol 8, unchanged).

## 27.0.0 · Arena & Dueling Menu Overhaul

- Eclipse Colosseum blocks now use obsidian-slate stone, titanium frames, burnished gold trim, and cyan/amber/magenta energy conduits.
- Arena floor, carpet, and duel felt animate holographic circuits and a pulsing center emblem.
- Pillars, floodlights, bleachers, and glass rails gained layered capitals, lamp housings, gold nosing, and neon-trimmed glass.
- Live duel tables gained a deeper pedestal, side vents, rotating holo-rings, light shafts, ambient motes, clash bursts, low-LP tension, and a victory celebration.
- Duel lobby, challenge, practice, and live battle screens use obsidian-glass panels, ghost HP drain bars, energy pips, phase banners, and a hover-lift hand fan.
- Card face artwork is unchanged.
- Install 27.0.0 on clients and servers together (network protocol 8, unchanged).

## 26.0.0 · Placeable Station Overhaul

- Vending Machine, Gacha, Fusion Anvil, arcade machines, spectacle stations, displays, racks, tables, and fixtures now face the player, check headroom for tall models, and play a placement chime with particles.
- Fusion Anvil is a facing animated forge with a hammer strike, energy burst, and card reveal.
- Vending Machine gained brass feet, goat-horn finials, chasing marquee bulbs, and smoother coil/gantry/chute timing.
- Every arcade, spectacle, and display station now has an idle/use base glow so interactions read clearly in-world.
- Card face artwork is unchanged.
- Install 26.0.0 on clients and servers together (network protocol 8, unchanged).

## 25.0.0 · Chaos Overlays & Solid Gold Editions

- Chaos Pack pulls now carry an exclusive crackling void/magenta overlay with rift accents and a shimmering chaos glint.
- God Pack pulls are Solid Gold Editions: metallic gold tinting plus an ornate gold frame and sheen, while the original character art stays readable.
- Pack finishes render on inventory icons, tooltips, held cards, booster rip reveals, binder/menus, inspectors, and placed displays.
- Pack-finish cards stay in the inventory instead of vault storage so the exclusive overlay cannot be stripped.
- Card face artwork is unchanged.
- Install 25.0.0 on clients and servers together (network protocol 8).

## 24.0.0 · Booster Rip-Open & Foil Pack Icons

- Opening a booster, God Pack, or Chaos Pack now plays the five-beat rip-open: foil shimmer, tear, light burst, card fan/flip, and showcase hold.
- Redrew the booster, God Pack, and Chaos Pack icons as detailed 64×64 foil pouches with crimped edges, seal bands, and thematic emblems.
- The rip-open animation uses those updated pack textures.
- Card face artwork is unchanged.
- Install 24.0.0 on clients and servers together (network protocol 7, unchanged).

## 23.0.0 · Hand-Finished Item Icons

- Redrew every item icon with a unique silhouette, dark outline, and deliberate shading so each object is recognizable in the inventory.
- Replaced the shared gold-rectangle station icons with distinct machines, boards, cases, packs, slabs, tools, and displays.
- Card face artwork is unchanged.
- Install 23.0.0 on clients and servers together (network protocol 7, unchanged).

## 22.0.0 · Item, Model & Animation Remake

- Remade every item inventory icon with a new midnight-lacquer, champagne-gold and ion-cyan look.
- Remade handheld 3D models and first/third-person display transforms for packs, slabs, books, tools and station items.
- Remade placed arena pieces, the fusion anvil and the duel table, with matching collision for carpet, pillars, lights, bleachers and balcony glass.
- Remade block material textures, including animated holo pads and light strips.
- Remade held-card sway, pack tear/reveal, sky booster timing, relic staff crown, scratch-ticket timing and station/arcade interact animations.
- Card face artwork is unchanged.
- Install 22.0.0 on clients and servers together (network protocol 7, unchanged).

## 21.0.0 · Collection, Stations & Duel Integrity Overhaul

- Restored the missing survival crafting path: stations, arcade machines, spectacle blocks, arena pieces and tools now have recipes and recipe-book advancements. God/Chaos packs, Golden Slab, Foil Spray, Astral Crown, Admin Tome and the merchant egg stay reward-only or Creative-only.
- Removed the lily-pad → Donovan exploit recipe.
- Added mineable tags so every FatGoats block harvests with the correct tool.
- Restored 18.3.0 protections that had fallen out of the 20.0.0 tree:
  - `/fatgoats booster` and `/fatgoats pvp` are OP-only again.
  - Trophy Photos can no longer be deposited, salvaged, fused, sold, traded, auctioned, graded, sleeved, displayed or summoned.
  - Vault storage tracks foil per copy. Withdraw prefers a non-foil copy. Salvage pays foil value only for foil copies.
  - Binder foil infusion charges every time and foils exactly one copy.
  - Restorer and Foil Spray upgrade exactly one copy of a stack.
  - Fusion, vending and merchant sales only accept raw unprotected cards.
  - Grading preserves prestige, sleeve and other card NBT.
  - Relic Staff socketing preserves prestige.
- Offline auction refunds, sale proceeds, trade-table swaps, grading/cracker rewards and booster-rack earnings now go to a persistent mailbox and arrive on next login.
- Breaking an auction podium refunds the bidder and returns the card to the seller.
- Daily bounty claims are per player. Tournaments need two real entrants, can only be started by an entrant, and pay once per day.
- NPC duelists now spend summon Energy and keep an 8-card deck.
- Lightning skill text now matches the 38% stun chance.
- Expired duel challenges notify both players.
- Menus share a tighter vault header, footer hints and safer inventory pickers. Station block items now explain what they do.
- Follow-up GUI and station fixes: Admin item buttons no longer fire off-panel, practice ULT requires full charge, challenge timeout no longer runs on the render path, booster Close reveals first, unlock toasts use screen height, duel HUD shows rival skill cooldown, Shift-right-click opens Vending/Gacha screens, arena sounds are registered, merchants spawn on safe ground and despawn when far, collection reset requires a Binder, and table/jumbotron sync now includes energy, statuses and weather.
- Card face artwork is unchanged.
- Install 21.0.0 on clients and servers together (network protocol 7, unchanged).

## 20.0.0 · Duel System Overhaul (Duel Rules 2.0)

- **Complete Duel Rules Engine (`DuelRules`)** powering both **PvP** and **NPC** duels:
  - **Summon Energy & Rarity Costs:** Start with **50 Energy** (max 100, **+25/turn**, Guard **+20E**). Costs scale by rarity (`Rare 0E`, `Ultra 15E`, `Legendary 25E`, `Mythic 40E`, `Secret 55E`) — with an anti-softlock fallback so you can never be stuck unable to play a card!
  - **All 4 Card Stats Matter:** Real `DEF` mitigation (up to 34% damage reduction), `SPD` Quick-Dodge evasion (up to 24%), and **Speed Crits (+20% DMG)** when outspeeding by 300+!
  - **13 Playable Elemental `SKILL`s (`30 Energy`, 2-turn cooldown):**
    - `FIRE` Inferno Burst (`BURN` 180/t, 3t) · `WATER` Tidal Mend (`+520 HP` & cleanse) · `EARTH` Fortress Wall (`SHIELD 600` + `DEF`) · `WIND` Gale Strike (pierce Guard + `HASTE`) · `LIGHTNING` Volt Shock (`38% STUN`) · `NATURE` Bloom Restore (`+350 LP` + `REGEN`) · `DARK`/`SHADOW` Siphon (40% drain + `CURSE`) · `ARCANE` Surge (`+40% ULT`, `+25% HYPE`) · `DIVINE`/`CELESTIAL` Sacred Aegis (cleanse + `SHIELD 450` + `+300 LP`) · `CHAOS` Wild Dice (burn / steal 30E + curse / stun) · `STEEL` Iron Counter (`THORNS 40% reflect` + `SHIELD 350`).
  - **7 Live Status Effects:** `BURN`, `REGEN`, `CURSE`, `HASTE`, `STUN`, `SHIELD`, and `THORNS` (tracked & rendered cleanly on both HUD card plates).
  - **Dynamic Field Weather (shifts every 4 rounds):** `Clear Skies`, `Solar Flare`, `Monsoon`, `Eclipse`, and `Verdant Bloom` with real elemental buffs/debuffs, bonus energy, and regen!
  - **Squad Tag Synergy:** Playing a card sharing your previous card's `character` tag grants **`+15% ATK` & `+15 Energy`**!
  - **Win Rules & Overtime:** First to **3 KOs OR 0 LP** wins, with **Sudden-Death Overtime (+35% DMG)** after Round 12!
- **Overhauled Live Duel HUD (`PvPDuelScreen`):** Energy bars, `KO 0/3`, live Weather pill, Overtime badge, status tags on both card plates, **7-button action bar** with **`SKILL`**, Energy cost badges + Skill rules in the card picker, and a toggleable **`[R]` Rules Cheat-Sheet overlay**.
- **Smarter NPC AI:** Uses elemental `SKILL`s, switches stances, guards tactically, and plays by the exact same rules.
- Added `DuelRules` unit assertions to `RulesCheck`.
- Install 20.0.0 on clients and servers together (network protocol 7, unchanged).

## 19.2.0 · Real GLB Summon Portal & Fiery Burning Card Hand

- Replaced the procedural world-companion summon/recall portal & hand in `CompanionRenderer` with your **exact supplied `meshy_1798074543210.glb` 3D model** (`ExternalRiftModel`):
  - Decimated cleanly in Blender 5.3 from `2,115,736` triangles down to **`20,000` triangles (`821 KB` gzipped)** with `KHR_texture_transform` quantized UVs unpacked and **`1024×1024` PBR color texture** (ornate crimson-and-gold card frame, hot magenta cosmic fire, electric cyan lightning vortex, bulging vortex cone, and crimson-clawed obsidian demon hand).
  - Auto-aligned the card frame flush to `z = 0` (`-18.02°` tilt correction) so it sits seamlessly over the flying card face.
  - **Animated hand reach & claw grasp:** On summon the clawed hand surges forward as the fighter breaks free; on recall it extends outward toward the companion, curls its claws inward to grab them, and pulls them straight back into the pulsing vortex!
  - **Fiery card ignition:** Blazing **magenta, crimson, electric cyan & gold flame tongues + rising embers** wrap all 4 edges of the trading card as it tears open the dimensional portal (matching the GLB portal palette).
  - Procedural `Rift.java` remains intact as fallback for `FlightCheck` and missing-asset safety.
- Install 19.2.0 on clients and servers together (network protocol 7, unchanged).

## 19.1.0 · Rigged Animations & Signature Attacks for All 15 GLB 3D Models

- **Smooth Articulated Auto-Rigging (`ExternalSummonRig`)**: Added continuous C1 smoothstep vertex-skinning rigs for **all 15 real GLB models** (`aaron`, `camila`, `donovan`, `high_on_stealth`, `jacob_block_survivor`, `jacob_the_celebrant`, `lord_toaster_bedroom_vigilante`, `mikey_bear`, `nickolas`, `stealth_lee_clan`, `toaster`, `toaster_brave_knight`, `toaster_paper_bag_vigilante`, `yungdueler`, and `yungdueler_new_kid`) — zero seam tearing, zero heap allocations per frame, shared cached pose VBO across the Duel Table and Jumbotron screens (~40 Hz smooth update).
  - **Independent articulated motion:** Breathing chest expansion & twist, head look-around & anticipation nod, right-arm wind-up & weapon swing/punch/cast, left-arm guard raise & counterbalance, traveling wave cape/cloak/ribbon flutter, grounded feet on fighters, anchored couches/beds on seated models, and sweeping **butterfly wingbeat flaps** + figure-8 flight on `camila`!
- **Individualized Attack Choreography & 3D Elemental VFX (`ExternalSummonVfx`)**:
  - Subtle floating **elemental idle motes** around every GLB fighter matching its card's palette.
  - **15 tailored multi-stage attacks:** `FLAME_SLASH` (diagonal molten slash arc & embers), `MAGMA_PUNCH` (explosive shockwave rings & impact rays), `RAINBOW_DIVE` (prism wave rings & rainbow stars), `SHOTGUN_BLAST` (recoil kickback, bright muzzle flash & pellet streaks), `DUEL_BOLT` / `DUEL_BURST` (shooting glowing hologram card fan & pulse ring), `BLOCK_SLAM` (ground diamond shockwave & flying cube shards), `WIND_SPIN` (twisting spin-dash & wind-chakra rays), plus arcane rings & bursts for `FROG_SURGE`, `SMOKE_BLAST`, `MENORAH_WAVE`, `MARTINI_SPLASH`, `COUCH_PULSE`, `ROYAL_DECREE`, and `CRUMB_VORTEX`!
- Install 19.1.0 on clients and servers together (network protocol 7, unchanged).

## 19.0.1 · Compact Card Tooltips

- Made trading card hover tooltips **compact and clean** in the Creative Inventory and regular inventory so they no longer block the screen:
  - By default, shows only the card name, compact rarity + element line, any active badge (`Foil`, `Prismatic`, `PSA`, sleeve, or `Trophy Photo`), and `[Shift] details`.
  - Holding **Shift** reveals the full wrapped stats (`HP`/`ATK` and `DEF`/`SPD` on two compact lines), squad tag, quote, Relic Staff hint, and controls.
- Install 19.0.1 on clients and servers together (network protocol 7, unchanged).

## 19.0.0 · 8 More Exact GLB 3D Models (15 Total!)

- Added **8 more exact supplied GLB 3D models** via `ExternalSummonModels` (decimated cleanly in Blender 5.3 with `KHR_texture_transform` quantized UVs unpacked pixel-for-pixel and `1024×1024` PBR color textures):
  - **`donovan`**, **`high_on_stealth`**, **`jacob_block_survivor`**, **`mikey_bear`**, **`nickolas`**, **`toaster`**, **`toaster_paper_bag_vigilante`**, and **`yungdueler`**.
- All **15 real GLB models** render across the Duel Table, Eclipse Coliseum live Jumbotron screens, and World Companions with full idle, spawn, strike, guard, and recoil animations:
  `aaron`, `camila`, `donovan`, `high_on_stealth`, `jacob_block_survivor`, `jacob_the_celebrant`, `lord_toaster_bedroom_vigilante`, `mikey_bear`, `nickolas`, `stealth_lee_clan`, `toaster`, `toaster_brave_knight`, `toaster_paper_bag_vigilante`, `yungdueler`, and `yungdueler_new_kid`.
- Install 19.0.0 on clients and servers together (network protocol 7, unchanged).

## 18.9.0 · Exact GLB 3D Models: Lord Toaster, Stealth Lee Clan & Jacob The Celebrant

- Replaced **3 more in-game duel & companion 3D models** via `ExternalSummonModels` with their **exact supplied GLB meshes** (decimated cleanly in Blender 5.3 with `KHR_texture_transform` quantized UVs unpacked pixel-for-pixel and `1024×1024` PBR color textures):
  - **`lord_toaster_bedroom_vigilante` (Lord Toaster The Bedroom Vigilante):** `20,000` tris — leather tufted bed & pillows, zebra-striped blanket, martini glass with olive.
  - **`stealth_lee_clan` (Stealth Leader of the Stealth Lee Clan):** `24,000` tris — tattered flowing cloak, headband, leaping pose over mossy gnarled branch with swirling green wind chakra & shuriken.
  - **`jacob_the_celebrant` (Jacob The Celebrant):** `24,000` tris — top hat, suit & tallit prayer shawl, menorah, challah bread, cash stacks, kiddush cup & swirling musical aura ribbons.
- Now shipping **7 real GLB models**: `toaster_brave_knight`, `yungdueler_new_kid`, `aaron`, `camila`, `lord_toaster_bedroom_vigilante`, `stealth_lee_clan`, and `jacob_the_celebrant`.
- Install 18.9.0 on clients and servers together (network protocol 7, unchanged).

## 18.8.0 · Exact Camila (The Superbutterfly) GLB 3D Model

- Replaced **`camila` (Camila The Superbutterfly)** in-game with the **exact supplied `meshy_1798065801711.glb` 3D model** via `ExternalSummonModels`:
  - Decimated cleanly in Blender 5.3 from `2,697,644` triangles down to **`26,000` triangles** preserving UVs (including `KHR_texture_transform` quantized UV unpacking!) and normals pixel-for-pixel.
  - Real embedded **`1024×1024` PBR color texture** with linear filtering — Camila with rainbow butterfly wings, rainbow skirt & superhero mask, soaring alongside her winged golden retriever and two winged cats on a rainbow trail!
  - Renders across the Duel Table, Eclipse Coliseum live Jumbotron screens, and World Companions with full idle, spawn, strike, guard, and recoil animations.
- Install 18.8.0 on clients and servers together (network protocol 7, unchanged).

## 18.7.0 · Exact Aaron (Fire Fist Adventurer) GLB 3D Model

- Replaced **`aaron`** in-game with the **exact supplied `Fire Fist Adventurer.glb` 3D model** via `ExternalSummonModels`:
  - Decimated cleanly in Blender 5.3 from `2,592,274` triangles down to **`20,000` triangles** preserving UVs & normals pixel-for-pixel.
  - Real embedded **`1024×1024` PBR color texture** with linear filtering — straw hat on back, backwards red cap, red vest with yellow buttons & sash, chest X-scar, swirling white steam clouds, and blazing magma-cracked Haki fire fist.
  - Renders across the Duel Table, Eclipse Coliseum live Jumbotron screens, and World Companions with full idle, spawn, strike, guard, and recoil animations.
- Install 18.7.0 on clients and servers together (network protocol 7, unchanged).

## 18.6.0 · Exact Yungdueler New Kid GLB 3D Model

- Replaced **`yungdueler_new_kid` (Yungdueler The New Kid)** in-game with the **exact supplied `Street Duelist Figure.glb` 3D model** via `ExternalSummonModels`:
  - Decimated cleanly in Blender 5.3 from `2,771,330` triangles down to **`20,000` triangles (`22,578` verts, `742 KB` gzipped)** preserving UVs & normals pixel-for-pixel.
  - Real embedded **`1024×1024` PBR color texture (`1.38 MB` PNG)** with linear filtering — fluffy hair, glasses, mustache, silver dog-tags, yellow-trimmed brown & black hoodie, emblem patch, fanned cards, held card, chunky red-and-silver Duel Disk with glowing blue card slots, and sneakers.
  - Renders across the Duel Table, Eclipse Coliseum live Jumbotron screens, and World Companions with full idle, spawn, strike, guard, and recoil animations.
- Install 18.6.0 on clients and servers together (network protocol 7, unchanged).

## 18.5.0 · Real Textured GLB 3D Model Support (Sir Toast-a-Lot)

- Added **`ExternalSummonModels`**: a GPU-cached binary `.fgm.gz` textured 3D mesh loader and renderer hooked into `CardCharacterModels` so cards can display **real, high-detail GLB-exported 3D models** across the Duel Table, Eclipse Coliseum live Jumbotron screens, and World Companions (with smooth spawn bounce, idle breathing, strike lunge/glow, guard brace, and hit recoil animations).
- Replaced **`toaster_brave_knight` (Toaster The Brave Knight / Sir Toast-a-Lot)** in-game with the **exact supplied `Sir Toastalot.glb` 3D model** — decimated cleanly in Blender 5.3 from 2.54M triangles down to **`19,999` triangles (`22,762` verts, `747 KB` gzipped)** with its **real embedded `1024×1024` PBR color texture (`1.78 MB` PNG)** preserved pixel-for-pixel (chrome two-slot toaster helmet, glowing angry eyes, chainmail joints, crimson lightning shield, billowing red cape, and molten flame sword).
- Preserved the procedural `Summons.java` sculpt as automatic fallback for `SummonCheck` and missing-asset safety.
- Install 18.5.0 on clients and servers together (network protocol 7, unchanged).

## 18.4.0 · Custom Sculpted 3D Card Models

- Redesigned **10 duel summon 3D models** in the sculpted `com.fatgoats.tcg.client.render.summon` engine to match the uploaded character concept art:
  - **Toaster The Brave Knight (`toaster_brave_knight`)**: Brushed-chrome **two-slot toaster helmet** with dark recessed toast slots & glowing amber angry eyes, chainmail collar & waist, rounded steel pauldrons, **crimson heater shield with golden lightning bolt** on his chest, wide billowing crimson cape, and a sculpted **blazing molten-orange flame sword**.
  - **Toaster Six Paths (`toaster_six_paths`)**: Radiant golden high-collar chakra cloak over dark jumpsuit with golden belly seal & collar magatama, spiky blond hair + golden headband & cheek marks, **6 glossy black Truth-Seeking Orbs** in a semicircular halo arc, long diagonal black shakujo staff, and a **swirling blue-gold Rasengan orb**.
  - **Toaster Tailed Beast (`toaster_tailed_beast`)**: Radiant golden chakra coat with dark inner opening & concentric belly seal, spiky blond hair + golden headband, **towering blazing orange Nine-Tailed Fox (Kurama) spirit head** with fierce glowing yellow eyes, fangs, pointed ears & roaring flame mane cocoon, and a **swirling purple-gold Tailed Beast orb**.
  - **Toaster Ninja Hero (`toaster_ninja_hero`)**: Bright orange tracksuit with dark navy shoulder yoke, **chunky ribbed cream fleece high collar**, black thigh holster, spiky dark brown hair + headband & cheek marks, **swirling cyan Rasengan**, and sleek **cyan-blue & orange wind-chakra trails**.
  - **Toaster Sage Toads (`toaster_sage_toads`)**: Open crimson Sage Cloak with flared collar, black flame hem & **oversized maroon-and-green summoning scroll** on his back, seated cross-legged atop a massive **grumpy olive-green Giant Toad** with orange bulbous eyes, horizontal slit pupils, brow ridges, wide downturned mouth & webbed forelegs.
  - **Toaster Ranger (`toaster_ranger`)**: Crimson Red Ranger suit with **white diamond chest panel**, sculpted **gold Dragon Shield shoulder armor**, white belt with gold coin morpher buckle, unmasked bearded head with spiky brown hair, dynamic leaping punch pose, and a **floating Red Ranger helmet** hovering beside his head.
  - **Toaster Paper Bag Vigilante (`toaster_paper_bag_vigilante`)**: Crinkled brown kraft grocery bag mask with pinked bottom edge, drawn angry brows, sunglasses, mustache & bowtie, **black curved-brim baseball cap**, charcoal short-sleeve button-up shirt, faded blue jeans, bare arms, and sleek **swirling golden wind/crumb aura ribbons**.
  - **Yungdoor (`yungdoor`)**: Carved oak archway with **branching oak crown & emerald jewel**, gnarled spreading roots, draped green leafy vines, **purple-blue cosmic spiral galaxy portal** visible inside the cracked-open doorway, smiling carved glasses face, **golden lion-head door knocker**, **two wooden thumbs-up arms wrapped in dangling key chains**, and **two glowing lime-green slimes** at the base.
  - **Yungdueler (`yungdueler`)**: **Royal-purple high-collar duelist trench coat** with bold gold piping over black tee, silver dog-tags, black jeans & purple sneakers, fluffy black hair, thin rectangular glasses, single held card, and ornate **purple-and-gold Duel Disk** with glowing cards.
  - **Yungdueler New Kid (`yungdueler_new_kid`)**: Chibi **brown quilted hooded puffer jacket with golden-yellow trim** over black tee & silver dog-tags, fluffy brown hair, mustache & rectangular glasses, brown snow boots in **fluffy white snow mounds**, single held card, and chunky **silver-and-red mechanical Duel Disk** with glowing blue cards.
- Finished the incomplete `jacob_the_celebrant` rename from `18.3.0` (`ModCards`, `CardRelicEffects`, `en_us.json`, `SummonGallery`, and `Summons` alias preserving `Cast.jewcob_the_celebrant`) so `rulesCheck` and `tools/check.py` pass cleanly.
- Regenerated `docs/summons.png` showcasing the updated 48-card roster.
- Install 18.4.0 on clients and servers together (network protocol 7, unchanged).

## 18.3.0 · Jacob The Celebrant, craftable stations, audit fixes

- Completed the celebrant rename: the card is now **Jacob The Celebrant** (`card_jacob_the_celebrant`) everywhere — item, model, texture, name, summon, relic effect and quest. Existing copies in inventories and chests, plus unlocks, foils, stored counts, squads and pinned quests, migrate automatically. The card artwork itself is byte-identical.
- Every station, arcade and arena block and most tools are now craftable in survival (45 new recipes). Station blocks follow the existing pattern of gold, iron, a booster pack and a themed core; arena pieces craft in batches. God/Chaos packs, the Golden Slab, Foil Spray and the Astral Crown remain reward-only, and the Admin Tome and merchant spawn egg remain Creative-only.
- Added missing display names for the coliseum structure block and spectator seat.
- Hardened `tools/check.py`: it can no longer pass silently under `python3 -O`, checks every JAR passed to it, rejects stale/extra files inside the JAR, duplicate JSON keys, missing parent/blockstate models, missing lang entries, card-texture/manifest drift, and version disagreement between `gradle.properties`, the README, the changelog and the JAR.
- README refreshed: install/compatibility notes, complete controls list, and the coliseum described as the physical build it now is.
- Exploit and loss fixes from a full audit: `/fatgoats booster` and `/fatgoats pvp` are now OP-only; daily streak, bounty and tournament prizes are per-player per day (tournament needs 2+ real entrants and only an entrant can start it); Trophy Photos can no longer be deposited, salvaged, fused, sold, traded, auctioned, graded or summoned from; binder stored copies now track foil per copy, foil infusion charges every time and foils exactly one copy, and Prestige/graded/sleeved copies are never eaten by accident; Restorer and Foil Spray upgrade exactly one copy; grading and staff-socketing preserve Prestige and sleeve.
- Nothing owed is lost when someone logs out: auction refunds/winnings, booster-rack earnings, grading/cracker show cards and trade offers go into persistent pending delivery and arrive on next login. Breaking an auction podium mid-auction refunds the bidder and returns the card to the seller.
- Duel gravity is restored on logout, death, dimension change and server stop; duels forfeit cleanly on death/dimension change. Trades check distance, cannot hijack a player who is already trading, and survive server stops via pending delivery.
- Meteor drops no longer fire immediately after a restart, overwrite an active drop, or get claimed by spectators. Merchant spawns check for safe ground and despawn when far away. Boss drop multiplier 0 now really means no boss drops. Admin config actions work even if the selected player went offline.
- Shift-click the Vending Stand or Gacha Machine to open their screens (direct on-machine use unchanged). Duel Arena item uses its flat icon. All blocks have mineable tags, all 62 recipes have recipe-book unlock advancements, and arena sounds are registered so `/playsound fatgoats:arena.cheer` works.
- Build is reproducible: Gradle wrapper added, ForgeGradle pinned, CI runs the GameTests and gates publishing on them, and release notes come from this changelog.
- Install 18.3.0 on clients and servers together (network protocol 7, unchanged). Back up your world before upgrading.

## 18.2.1 · Quieter duel crowds

- Replaced the harsh cheer and looping stands noise with quieter crowd recordings. Cheers have a short fade and cannot stack, even on rapid knockouts or a finishing hit.
- Removed extra horn, firework and jingle layers. The score dips under the crowd, and standard tables now use the same score as Eclipse Coliseum.
- Press **C** to mute only the crowd. **M** toggles the score and crowd together. Both work while playing and watching.
- Softened the intro, attack and victory sounds in both NPC and player duels. Update clients and server together for the complete mix.

## 18.2.0 · Take a seat in Eclipse Coliseum

- Kept all eight moving spotlights. They now draw after both banks of screens and leave the depth buffer intact so the picture stays visible through the beams.
- The kit builds a tiled arena floor, four entrances, eight stairways, three solid seating tiers, walls and pillars. Fans and scoreboards have collision too.
- Right-click a red and gold chair among the crowd to sit. Sneak to stand. The 48 seats support one player each and only occupied seats use entities.
- Existing Eclipse cores upgrade on load. The kit fills air only and records the blocks it supplies so removing the core preserves existing terrain. Clear a 31 × 31 area with 16 blocks of headroom.
- Install 18.2.0 on clients and servers together. Original card images remain unchanged.

## 18.1.0 · Companion visibility and card throws

- Looking directly at a companion keeps it visible at full size. Turning in place no longer swings it away from you.
- Summon and recall send the card forward past the casting shoulder. Both third-person cameras and nearby players can see the rift and the hand. The held copy hides while the card is in flight.
- The server shares the casting hand, aim and animation timing with tracking players, including late arrivals. Update clients and server together for protocol 7.
- Card art, collection data and duel rules are unchanged.

## 18.0.0 · World companions

- Hold any of the 48 cards, Shift + right-click and choose **Summon Card**. Watch the fighter tear free and fly alongside you. Nearby players can see it, including players arriving mid-flight.
- Choose **Recall Card** to see a hand emerge from the card and draw the fighter back in. Switching cards recalls the old fighter first.
- Each active card has a character-free landscape. Only one physical copy changes. The original art returns on recall. Foil, grade and sleeve stay with the item.
- Added server checks for the held copy, stack splitting, swapping and recall. Clients and server must update together for protocol 6.

## 17.0.0 · Redesigned duel miniatures

- Reworked all 48 duel summons for the table and live displays with sculpted faces, hair, expressive eyes, layered armor and clothing, new stances and more detailed equipment.
- Added details visible after the turn, including cloak panels, emblems, knapsacks, decorated thrones and an inset portal on Yungdoor.
- Camila flies with two winged companions, Donovan carries a crowned frog staff and the Brave Knight wears a plumed helmet. The [roster gallery](docs/summons.png) and [rotating preview](docs/summon-turntable.gif) show the new geometry.
- Expanded motion and clearance checks across both render paths, including the entire entry sequence. Card faces, backs, save data, stats and play timing are unchanged.

## 16.1.0 · Card reveals and summon animations

- Each card stands upright before gliding onto the field. Once it lands, the fighter rises facing its owner, pauses, then turns toward the opponent.
- The table, arena screens and spectator Director camera follow the same timing for all 48 cards, Relay swaps and NPC replacements. Spectators joining mid-play see the current phase.
- Both players can fill empty slots together. Combat waits until the last fighter has turned. You can still forfeit at any time.
- Update both server and clients for the new network protocol. Card faces, backs and save data are unchanged.

## 16.0.1 · Table clearance

- Raised the lowest sweep of the nine tails and adjusted the guarded golf swing. Recoil and summoning sparks now clear the table.
- Added a regression check sampling 33 frames each of idle, strike, guard and recoil for all 48 models.

## 16.0.0 · All 48 duel summons rebuilt

- Summon a card to see the new articulated miniature on the table and on both live screen banks. The new models have moving joints, expressions, individually styled costumes and equipment, with twelve attack motions across the roster.
- Mikey sits beside his bear, Camila flies on multicolored wings, Cyrus rides a breaking wave and Yungdoor opens a moving portal. The Brotherhood brings six members onto the field.
- Attacks now animate through knockouts. Guards bring up the fighter's arms and a hit drives the model back. The live screens use simplified curves for smaller details.
- Added automated checks for every summon and a [gallery of the actual 3D models](https://github.com/youngtoaster/fatgoats-tcg-forge/blob/v16.0.0/docs/summons.png). The gallery is a standalone render. In-game lighting and camera angles vary.
- Card faces and backs, ownership requirements, stats and save data are unchanged. Replace the previous JAR on the server and clients.

## 15.0.0 · Eclipse Coliseum

- Place the Duel Stadium Kit in Creative to unfold the arena around a single center table. Allow about 32 blocks across and 16 high for the best view. The stands and lighting are projections, so surrounding terrain stays intact. Break the table to dismiss them.
- Watch 252 animated fans, moving spotlights and a rotating crystal crown. A new 128 BPM score and crowd mix react to match events and low LP.
- Two banks of three displays track duelist avatars, card art and 3D fighters. Press V within 20 blocks of an unobstructed live duel to spectate. Use 1–5 for Director, Orbit, Overhead or either side, scroll to zoom, M for sound and Esc to leave.
- Right-click the table to see your ready cards, previous results, solo rewards and nearby challengers. The new field tracks LP and Ultimate charge on its edges. Hold Shift for recent moves.
- Relay once per match on your turn. Spend 50% Ultimate charge and end your turn to bring in a different card you own. The server checks ownership for summons and relays.
- Added knockout tumbles, diagonal Ultimate beams and a victory marquee. The original card faces and backs remain unchanged.
- Replace the previous JAR on every client and the server. Older physical stadiums stay in place. Use a fresh kit for the projected venue.

## 14.0.0 · Solid-Vision 3D Character Summons (All 48 Cards)

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **Cards Lay Flat on the Duel Table (`DuelTableWorldRenderer`):** Placed cards now rest **flat on their glowing Monster Slots** (`-1.36, -0.88` and `+1.36, +0.88`) — upright for **Attack Position**, rotated `90°` sideways for **Defense Position** — just like classic Yu-Gi-Oh!
- **Smooth, Non-Blocky 3D Character Summons for ALL 48 Cards (`SolidVisionMesh` & `CardCharacterModels`):** Built a procedural smooth-shaded OpenGL mesh library (UV ellipsoids, tapered cylinders, cones, torus halos & double-sided curved wings/blades with analytical normals — NOT Minecraft blocks!). Every single card in `ModCards.ALL` (`48/48`) summons its own unique **3D sculpted character** straight out of the flat card:
  - Distinct silhouettes including **Frog King**, **Bear Duo**, **Squirrel Knight**, **Butterfly Hero**, **Interdimensional Door Portal**, **Couch Champion**, **Rat King**, **Cat Swashbuckler**, **Giant Boot**, **Brotherhood Trio**, and stylized heroic humanoids with bespoke outfits, hair, headgear (`Crown`, `Wizard Hat`, `Straw Hat`, `Pirate Hat`, `Conical Hat`, `Top Hat`, `Pumpkin`, `Paper Bag`, `Beanie`, `Ranger/Knight Helm`, `Saiyan Spikes`), weapons/props (`Scepter`, `Wand`, `Sword`, `Katana`, `Lance`, `Rapier`, `Cracker Sword`, `Guitar`, `Duel Disk`, `Briefcase`, `Martini`, `Camera`, `Microphone`), and backpieces (`Butterfly Wings`, `9-Tails Fox Tails`, `Truth-Seeking Orbs`, `Ki Aura`, `Shadow Flame`, `Cape`, `Crown/Rainbow Halo`).
- **Dynamic Attack, Recoil & KO Animations:** Each summoned character turns directly toward its rival across the table, **lunges, slashes, slams, or fires smooth elemental beams & energy orbs** on Strike & Ultimate, **visibly recoils** when hit, and flares a glowing Solid-Vision summoning seal when materializing!
- **Buffer-Safe Rendering:** Refreshed `whiteSolid` cleanly after card texture switches so every pedestal, NPC, and summon renders crisply with zero dropped geometry.

## 13.0.0 · Royal Merchant & Rival Duelist Overhaul

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **Overhauled Wandering Card Merchant (`CardMerchantRenderer`):** Completely redesigned into a detailed Royal Arcane TCG Dealer featuring articulated walking boots with brass buckles, split flared obsidian trench coat with crimson satin vest, gilded lapels, emerald cravat jewel & brass buttons, swaying crimson velvet cape, **collector's leather backpack with 3 peeking foil cards**, right-hand **brass-and-crystal Dealer's Cane**, glowing golden monocle with cyan lens & dangling chain, grand velvet top-hat with **tucked Ace card & aqua plume feather**, a **floating 3-card holographic foil fan**, and a crisp close-range `"✦ CARD MERCHANT ✦"` nameplate!
- **Overhauled Arena NPC Rival Duelists (`DuelTableWorldRenderer.renderNpcRivalAvatar`):** Upgraded **both** the tabletop Duelist AND the **Millennium Colosseum Jumbotron `CAM 3`** portrait into high-detail Yu-Gi-Oh!-inspired characters with armored greaves, high-collar trench coats, pointed shoulder pauldrons, split billowing coat-tails, **strapped 3D Duel Disks with glowing card slots**, swept spiky anime hair, glowing cyber visors, and curved multi-segment golden goat horns — with **3 distinct difficulty tiers**:
  - **Rookie (`0`):** Emerald duelist coat, bronze Duel Disk & lime visor.
  - **Champion (`1`):** Royal sapphire high-collar coat, gilded sovereign crown & cyan Duel Disk.
  - **Shadow Master (`2`):** Crimson-obsidian Millennium armor, burning shoulder spikes, and a **giant spinning golden Millennium Eye Halo**!

## 12.1.0 · Grand Spectacle Polish & QA

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

Full QA & animation overhaul across all `v11.0` & `v12.0` objects and items:
- **Claw Machine Joystick Hitbox Fix (`claw_machine`):** Clicking directly on the 3D joystick (`y < 1.05, x < 0`) now tilts & nudges the gantry properly instead of accidentally dropping the claw!
- **Lucky Scratch-Off 1st-Person Animation (`scratch_ticket`):** Added `ScratchTicketHandAnim` — right-clicking lifts the 3-panel golden ticket cleanly in 1st person and scrubs a **3D Golden Goat Coin** back and forth scraping sparkling silver foil flakes off panels `1 → 2 → 3`! (Dedicated-server safe via `DistExecutor`.)
- **Orbiting Holo-Drone Real Magnet (`card_drone`):** Active Holo-Drones now genuinely **magnetically pull nearby dropped cards, packs & items** within `5.5` blocks straight toward you!
- **Prismatic & Trophy Photo Tooltips + Relic Power Scaling:** Cards ascended at the Prestige Shrine display **`★1–★3`**, rainbow purple titles, **`+20%` Relic Staff damage per tier**, and Trophy Photo prints show **`▣ Trophy Photo • <Owner> (<Date>)`**!
- **Tournament Bracket Board (`tournament_board`):** Now renders glowing golden bracket connector rails and all **4 live seated player names** before starting!
- **Daily Streak Kiosk (`streak_kiosk`):** Now lights up the **local player's real consecutive day orbs (`1–7`)** and displays live `STREAK: X/7`!
- **Bounty Wanted Board (`bounty_board`):** Added a physical **3D slamming red rubber stamp block** on claim and clarified `FOIL (KEPT)` on bounty #3!
- **Holo Photo Booth (`photo_booth`):** Added a **sliding brass photo dispenser tray** pushing the framed Trophy Card outward after the camera flash!
- **Walkout Gate (`walkout_gate`):** Added **twin sweeping golden volumetric spotlight cones** during walkouts!
- **Airdrop & Meteor Overhaul:** Golden Supply Crate now flashes a sky flare column + **4 swinging brass latch doors bursting open** on touchdown + **`TOUCHDOWN!`** plaque; Cosmic Meteor adds a **5-cube fiery comet tail**, pulsing **Celestial Crater Crystal**, and **`IMPACT!`** plaque!
- **Pack Ripper & Appraisal Desk:** Added **flying ripped top-foil wrapper strip** on slice, and live **Rarity · Element · FOIL** status lines on the Appraisal hologram!

## 12.0.0 · Grand Spectacle

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

Added **all 15 high-spectacle animated features, blocks, items & cutscenes** — every single one built buffer-safe with zero-Z-fight plaques, custom 3D models, bespoke `32×32` inventory sprites, and multiplayer sync:

1. **Dragon Summon Altar (`summon_altar`):** Offer `3` cards onto orbiting rune pillars — triggers converging lightning bolts, golden magic circle, sky beam & guaranteed **Mythic or Secret Rare** pull!
2. **Tournament Bracket Board (`tournament_board`):** Automatic 4-player knockout bracket (auto-fills NPC rivals on Shift-click START) with sliding scoreboard, spinning **3D Championship Cup**, fireworks & `300◆ + GOD PACK` champion prize!
3. **TCG Supply Airdrop Flare (`airdrop_flare`):** Throwable flare that calls down a **glowing golden parachute Supply Crate** from the sky packed with Booster/Chaos/God Packs & `120◆`!
4. **Card-Scanner Archway (`deck_portal`):** Walk-through gate with sweeping element-matched laser curtain, live collection count & floating card hologram!
5. **Lucky Scratch-Off Ticket (`scratch_ticket`):** 3-stage interactive scratch ticket — coin-scratch panels `1 → 3` for confetti bursts & **Shards, Foil Spray, Golden Slab, or God Pack**!
6. **Bounty Wanted Board (`bounty_board`):** Rotating 3D pinned wanted posters with red **`CLAIMED!`** stamp burst & Shard + Booster Pack rewards!
7. **Prismatic Prestige Shrine (`prestige_shrine`):** Fuse `3` identical copies of a card to ascend it to **PRISMATIC `★1–★3`** (`CardHelper.TAG_PRESTIGE`) with rainbow halo rings & supernova burst!
8. **Party Pack Mortar Cannon (`pack_cannon`):** Load up to `8` Booster Packs and fire them in a booming recoil blast showering collectible spinning packs across your plaza!
9. **360° Museum Holo Carousel (`showcase_ring`):** Rotating glass dome showcasing up to `6` real cards/slabs with one-click spotlight zoom!
10. **Duelist Walkout Pyro Tunnel (`walkout_gate`):** Walk-through entrance gate firing twin golden pyro fountains, raid horn & huge **`NOW ENTERING: <NAME>`** marquee!
11. **Daily Check-In Streak Kiosk (`streak_kiosk`):** Persistent Day `1 → 7` login streak stamper with 7 glowing day orbs, escalating Shards & **Day 7 God Pack jackpot**!
12. **Holo Photo Booth (`photo_booth`):** Red carpet booth with **`3-2-1` countdown**, camera flash, ring light & framed **Trophy Photo** copy stamped with owner + date (`25◆`)!
13. **Cosmic Card Meteor Beacon (`meteor_beacon`):** Calls down a blazing fiery meteor streaking across the sky leaving a pulsing light pillar, guaranteed **Foil Mythic/Secret Rare + `150◆`**!
14. **Orbiting Card Holo-Drone (`card_drone`):** Toggleable brass-and-cyan hovering companion displaying your favorite card (offhand a card to project!) with **360° barrel-roll sparks**!
15. **Signature Ultimate Finisher Cutscenes (`S2CSpectacleShowPacket`):** Mythic & Secret Rare cards fired from the **Relic Staff** trigger **5 distinct 3D elemental sky finishers** (`Golden Crown Slam`, `Lightning Storm Vortex`, `Shadow Eclipse Slash`, `Rainbow Prism Beam`, `Chaos Meteor Barrage`) visible to everyone nearby!

Also fixed `ArcadeObjectBlockEntity.dummyStrike` to read `RelicStaffItem.TAG_CARD` (`"SocketedCard"`) so elemental matchups on the **Holographic Training Bot** calculate accurately with the Relic Staff.

## 11.0.1 · Wheel of Goats Overhaul & Buffer Safety Fix

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **Fixed Invisible Wheel & Prize Reveal (`prize_wheel`):** Eliminated the stale `MultiBufferSource` `VertexConsumer` bug where calling `drawPlaque()` / `font.drawInBatch()` invalidated cached `solid`/`brass`/`obs` buffers mid-frame — applied across **all 10 Arcade & Collector's Hall objects** so every part, card, shard burst, and plaque renders rock-solid!
- **True Circular 3D Wheel of Goats:** Rebuilt the wheel from scratch with a **16-segment circular golden outer rim**, 16 chasing bulbs, **8 true triangular pie wedges** with **printed prize labels directly on every slice** (`PACK`, `+100`, `FOIL`, `BUST`, `CHAOS`, `+250`, `GOD`, `+50`), brass divider spokes & clicking rim pegs, exact landing-angle alignment under the top pointer, a `2.3s` winning reveal burst with winner nameplate, and a persistent `"LAST: <PRIZE>"` tag on the pedestal!

## 11.0.0 · Arcade & Collector's Hall

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

Added **10 fully animated, zero-menu diegetic 3D arcade & collector's hall objects** — each with its own custom 3D model, live hover prompts, synced multiplayer animations, 1st/3rd-person hand gestures, bespoke 32×32 inventory sprite, and self-drop loot table:

1. **Claw Machine (`claw_machine`):** Neon-pink arcade claw cabinet with 6 floating packs/slabs inside, tiltable **3D joystick** (left-side click / Shift-click nudges across a 3×3 grid), glowing **DROP** button (`45◆`), retracting cable & 3-prong animated claw with dramatic grab-or-slip drop!
2. **Wheel of Goats (`prize_wheel`):** Towering **8-wedge rotating game-show wheel** (`50◆`) with 16 chasing bulbs, realistic cubic deceleration, clicking brass flapper pointer, confetti shard bursts, and weighted prizes (`BOOSTER`, `CHAOS`, `GOD PACK`, `FOIL SPRAY`, `+50/+100/+250◆`, or `BUST`).
3. **Diegetic Trade Table (`trade_table`):** Two-sided illuminated glass table where two players place real 3D cards (preserving Foil, Wear & PSA Grade) and slap physical glowing **`LOCK A` / `LOCK B`** pads to swap face-to-face with a golden shockwave burst!
4. **Card Vault Safe (`card_vault`):** Armored obsidian-and-gold owner-locked safe holding up to **8 real 3D cards/slabs** with a spinning combination dial, retracting locking bolts, wide-swinging bank door, and interior spotlights.
5. **Foil Infusion Chamber (`foil_chamber`):** Sci-fi plasma glass containment tube with 3 orbiting energy rings where you infuse **Holographic Foil** onto any raw card (`120◆`, 80% success — cards are always safely returned on fizzle!).
6. **Live Auction Podium (`auction_podium`):** Royal velvet pedestal for multiplayer live **30s auctions** with rotating listed card, live countdown & top bidder plaque, **`+50◆` / `+250◆`** bid paddles, instant outbid refunds, and a **giant floating brass gavel slam** announcing **`SOLD!`**.
7. **Holographic Training Bot (`holo_dummy`):** Futuristic arena target dummy — right-click holding any card to load it into its chest projector, then strike it (especially with the **Relic Staff!**) for spring recoil, shockwaves, **crit & elemental advantage numbers**!
8. **Booster Box Dispenser (`booster_rack`):** Retail angled glass counter holding up to **12 visible physical Booster Packs** (`75◆` each), live `X/12 LEFT` badge, and a brass cash tray with glowing Shard cubes the owner collects with one click!
9. **Card Appraisal Lamp (`appraisal_desk`):** Walnut collector's desk with emerald velvet mat and articulated **2-joint swinging brass magnifying lamp** projecting overhead **centering %, estimated PSA grade range & live Shard salvage value**.
10. **Pack Ripper Guillotine (`pack_ripper`):** Theatrical tabletop laser cutter — right-click holding a Booster, Chaos, or God Pack to pull the brass lever, slice the top seam with a cyan laser blade, and fan out **all pulled cards flipping over in midair** for everyone nearby to watch!

## 10.2.0 · Diegetic Machines & Coin Insert

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **Direct On-Machine Controls (Zero Menu Screens):** Right-clicking the **Gacha Machine** or **Vending Stand** now operates the machine directly in the world — no GUI popups or prize screens! Full-height collision & selection hitboxes let you aim straight at any physical zone on the cabinet:
  - **Gacha Machine:** Right-click to insert a coin and spin immediately (`60◆`).
  - **Vending Top Shelf:** Aim & right-click to buy a **God Pack (`400◆`)**.
  - **Vending Middle Shelf:** Aim & right-click to buy a **Booster Pack (`75◆`)**.
  - **Vending Card Scanner (or holding any card):** Right-click to sell your held card for Shards (`×2` for Foil!).
- **1st-Person, 3rd-Person & Multiplayer Coin-Insert Animations (`StationInteractAnimHandler`):** Interacting triggers a synced `0.65s` coin-insert intro visible to YOU in **1st person** (your actual skin arm thrusts a chunky beveled **3D Golden Goat Coin** vertically into the slot — or slides the **actual sold card** into the scanner!), in **3rd person (F5)**, and to **every nearby player** (golden coin arcs from the actor's hand into the exact slot with sparkling trail cubes, metallic *clink*, and slot flash ring!).
- **Diegetic On-Machine UI:** Built-in shelf price tags (`"GOD · 400◆"`, `"PACK · 75◆"`, `"SELL → ◆"`), live player Shard balance on the Vending Stand's glowing cyan reader screen, and pulsing aim-zone highlight frames with live affordability prompts (`"RMB · INSERT COIN (60◆)"` / `"NEED X◆ · HAVE Y◆"` / `"RMB · SELL FOR +XX◆"`).
- **Tighter Action Choreography:** The machine's crank spin, capsule vortex, gantry arm dispense, and card-sell shard burst now kick off right at the moment the coin or card lands in the slot!

## 10.1.0 · Animated Gacha & Vending Machines

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **3D Animated Gacha Machine (`gacha_machine`):** Fully rebuilt as an interactive `~1.92`-block-tall crimson, obsidian & brass arcade capsule cabinet (`StationMachineRenderer`) with a translucent crystal globe, **14 bouncing two-tone 3D capsules**, spinning golden crown jewel finial, chasing **10-bulb marquee sign** (`"GACHA"`), glowing coin slot, recessed hinged chute flap, and a **3D rotating brass turn-crank handle**.
- **Full Gacha Spin & Capsule Crack Animation:** Triggering a spin broadcasts live to all nearby players — rapid 3-turn crank spin, capsules swirling into a tornado vortex inside the glowing globe, racing rainbow bulbs, oversized prize-colored capsule blasting out the swinging chute flap, cracking open into halves with double shockwave rings, **18 radiating prism burst shards**, spinning prize crystal, and a crisp zero-Z-fight prize plaque!
- **3D Animated Vending Stand (`vending_stand`):** Fully rebuilt as a `~2.04`-block-tall obsidian & brass smart vending monolith with glowing LED chamber, side vents, sweeping light scan bar, **3 stocked display shelves** (miniature 3D God/Chaos/Booster Packs + **3 live rotating FatGoats trading cards**), spinning spiral coils, glowing shard screen, 3×4 flashing keypad, glowing card intake scanner slot, hinged pickup flap, and `"FATGOATS TCG"` header marquee.
- **Full Vending Buy & Card Sale Animations:** Buying a Booster or God Pack sends a **3D robotic brass gantry arm** to the shelf, spins the spiral coil, drops the pack down to the swinging pickup flap, and pops it upward with shockwave rings, prism sparkles, and a floating plaque (`"+1 BOOSTER PACK"` / `"+1 GOD PACK"`). Selling a card projects a glowing intake beam, floats the **actual sold 3D card** straight into the scanner slot while shrinking, and erupts into **16 aqua-gold Shard cubes** + crisp `"+XX SHARDS"` label!
- **Synced Machine State (`StationMachineBlockEntity`):** Both blocks now orient cleanly on all 4 horizontal facings (`north`/`east`/`south`/`west`) with synced animation packets so nearby players watch spins, purchases, and sales in real time.

## 10.0.0 · Millennium Colosseum

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. All original card faces, backs, wear textures, and foils remain unchanged.

- **Millennium Colosseum (`duel_stadium_kit`):** Completely rebuilt as a flashy `27W × 17H × 23D` Yu-Gi-Oh!-inspired obsidian, gold & cyan colosseum featuring a stepped golden Millennium Pyramid entrance with twin glowing obelisk braziers, 3-tier amphitheater spectator bowl, 4 corner obelisk floodlight spires, open-sky star truss ring, and ONE centerpiece Duel Field strictly linked to the curved broadcast monolith.
- **Animated Crowd & Volumetric Spotlights:** 54 animated 3D fans with jerseys and glowing light-sticks wave across all 3 bleacher tiers and erupt on Strikes, Ultimates & KOs beneath 4 sweeping stadium spotlights and a floating golden Millennium Eye emblem.
- **Duel Soundtrack & Crowd Roars (`DuelArenaAudio`):** Procedural 120 BPM heroic battle soundtrack (`HARP`/`BASS`/`SNARE`/`BELL`) automatically plays inside/near active duels with summon chimes, crowd roar impacts, and a one-click `♪ ON / OFF` toggle in the duel HUD.
- **Enhanced 3-Screen Live Broadcast Cameras (`ArenaJumbotronRenderer`):** Upgraded `CAM 1` (Duelist A skin portrait + pedestal + live 3D LP bar), `CAM 2` (Cards at Play mirroring vertical ATK vs horizontal DEF stance + HYPE bar + synchronized VFX), and `CAM 3` (Duelist B / NPC Rival portrait + pedestal + live 3D LP bar), complete with `[ ]` camera reticles, blinking `● ON AIR` indicator, turn glow bezels, and crisp zero-Z-fight holograms directly underneath.
- **Overhauled Holographic Duel Table & New Duel Features:** Spinning golden Millennium Compass center ring, 2-row Monster + Spell/Trap holo slots, 3D Deck & Graveyard KO stacks, golden Summoning Portal light pillars, **Attack / Defense Position toggle (`TOGGLE_MODE`)** rotating the 3D card horizontally to cut incoming damage by `42%`, and a **Stadium HYPE Meter (`0–100%`)** granting a **`+25% HYPE CRIT`** at max hype!

## 9.1.0 · Duel tables and card sleeves

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Replace the previous JAR on every client and server. The sleeve animation uses network protocol 3. Back up your world before upgrading, as existing Astral Goat pets and spawn eggs are removed.

- The placed table blocks player and mob movement and routes NPCs around it. The expanded field keeps bystanders clear while the duelists occupy their assigned pads.
- The server and summon picker both require a permanent unlock or a card in the player's inventory. Saved squad entries alone cannot grant access. Players need at least one card to begin.
- The flat Relic Staff icon no longer renders over the 3D staff in either hand.
- Removed the Astral Goat companion, egg, command and admin controls. The collector crown now creates a halo. Vanilla goats and NPC duel opponents remain.
- One sleeve protects one raw card, preserving foil and other card data. The card flies up, slides into a tinted pocket and returns to inventory. Nearby players can watch. If a split stack needs more room, the server leaves both items untouched.
- The original card faces and backs are unchanged.

## 9.0.0 · Astral Vault

Minecraft Java 1.20.1 • Forge 47.3.0 • Java 17

Install the same 9.0.0 JAR on the server and all clients. Remove the previous version from the mods folder first. The network protocol changed. Card IDs and saved player data use the existing format.

- All 15 screens share scaled layouts and input handling. The new midnight, turquoise and brass palette extends to the arena, 31 inventory icons, display materials and three sculpted stations.
- Use Ctrl+F in the Vault or Forge tab to find a card by ability, quest, name, rarity or element. Page Up and Page Down navigate lists. Right-click rarity, element or sort to cycle backwards.
- Choose the exact card for trades, display inserts, sales, both grading slabs and fusion. Review the sale value or fusion tier before confirming. Bulk storage and salvage skip sleeved cards. The staff returns the sleeve when you swap cards.
- The new gacha reel highlights the server's prize. Craft the gacha machine, fusion anvil, vending stand and Hall of Fame in survival. All four drop their items when broken.
- Booster slot three always draws Ultra Rare or better. With sky shows off, the interactive pack opens with a staggered flip. Grading also has a results screen when the sky show is disabled.
- Held cards turn smoothly with R. New slab grade marks, glints, merchant gestures, goat expressions, quest orbits and duel impacts bring the collection to life.
- Live duels show elemental advantage, animated life totals and a confirmation before forfeiting. Active cards stay in play until knocked out. Server-managed matches award prizes. Empty collections retain a practice deck.
- Scroll through all nearby duelists. Challenge acceptance checks distance and table availability. Trades cancel if the agreed shard balance is no longer available.
- Stadium placement checks the entire 25 × 14 × 21 space before building. Admin resets require a second click within four seconds.
- Every original face, back, wear texture and foil image is preserved. Builds verify the card assets and check the packaged JAR before release.

# Changelog — FatGoats TCG (Minecraft Forge 1.20.1)

All notable releases for the **FatGoats TCG** Minecraft Java `1.20.1` Forge mod (`mod_id: fatgoats`, Forge `47.3.0`).
Compiled JARs for every version below are attached to their matching [GitHub Release](https://github.com/youngtoaster/fatgoats-tcg-forge/releases).

---

## [v8.3.0] — 2026-12-21
### Fixed & Improved
- **Booster Pack & Card Cracker Sky Text:** Eliminated coplanar `drawInBatch` depth-clipping that blacked out letters; every floating label now renders over a crisp solid dark backing plaque with `backgroundColor = 0` and `dropShadow = false`.
- **Full Card & Player Names:** Removed truncation on booster pack sky reveals, tabletop flank scoreboards, overhead Jumbotron screens/holograms, and added a full-name active cards status pill above the duel action bar.
- **Ghost Shadow Fix:** Disabled floating midair drop shadows on 3D world-space text (`DuelTableWorldRenderer`, `ArenaJumbotronRenderer`, `DuelExitShowRenderer`) caused by `scaleZ = 1.0f`.
- **Upgraded Booster Pack Reveal Animation:**
  - Swirling 8-cube golden/magenta launch trail.
  - Pulsing inner supernova core with 3 tilted shrinking vortex rings.
  - Vertical golden sky light pillar + triple tilted shockwave rings + 56 bursting 3D prism shards on detonation.
  - Per-card anticipation flash beam, snappy `540°` flip with forward lunge & `1.30x` overshoot bounce, double shockwaves + 16 starburst shards, and tall sky pillar + spinning crown halo for 4★+ / Foil pulls.
- **Unobstructed Dual-Card Visibility:** Widened diagonal table card lanes to `±1.04` angled `±18°` (`0.98x`) so both players clearly see both double-sided cards and each other.
- **Responsive Duel Action Bar:** Unified all 5 duel buttons (`PLACE CARD`, `STRIKE`, `GUARD`, `ULTIMATE!`, `Forfeit`) across the bar with synced click hitboxes.

## [v8.2.0] — 2026-12-21
### Added & Changed
- **Enlarged Grand Duel Field Table (`5.20 × 6.00`):** Expanded deck, 3 larger glowing card slots per side, taller corner energy pylons + `3.6m` light beams, wider center divider, bigger flank scoreboards, and standing pads at `dz = ±2.45`.
- **Double-Sided 3D Duel Cards:** Added `CardRenderUtil.renderCardDoubleSided3D(...)` displaying full crisp front artwork on both `+Z` and `-Z` faces in left/right diagonal lanes so both duelists can read their own card and their opponent's.
- **Single Center Stadium Table Linked to Jumbotron:** Updated `DuelStadiumKitItem` (`25W × 14H × 21D`) to place one centerpiece Duel Arena Table strictly linked (`linkedTablePos` NBT) to all 3 overhead camera screens and holograms below them; skipped duplicate standalone table holograms when linked.
- **Centered NPC Rival Avatar:** Removed hardcoded Z-offset in `renderNpcRivalAvatar` so the rival centers cleanly on both the enlarged table pad and `CAM 3`.

## [v8.1.1] — 2026-12-21
### Fixed
- **Tiny-Player Eye Height & Hitbox:** Added synced client + server `EntityEvent.Size` handlers scaling active duelists to `0.22 × 0.36` with **`0.30m` eye height** so 1st-person view matches their shrunken tabletop size; restores `1.62m` cleanly on exit.
- **Full 3rd-Person Win/Lose Aura Lock:** Kept players in `THIRD_PERSON_BACK` for the entire shoot-out grow-back animation and full 15-second `WINNER` gold / `LOSER` red aura (`16.15s` total).
- **Top HUD Overlap Fix:** Moved the duel action log onto its own slim pill directly below the LP/KO bar so `0 KO` never collides with log text.

## [v8.1.0] — 2026-12-21
### Added & Fixed
- **Shoot-Out Grow-Back Exit Animation (`1.15s`):** Duelists blast out of the Duel Table in a parabolic arc with rocket launch sound, shockwave rings, and comet particles, growing smoothly from `0.18x → 1.15x → 1.0x` back to their original position (`S2CDuelExitShowPacket`, `DuelExitShowRenderer`).
- **15-Second `WINNER` / `LOSER` World Auras & Overhead Signs:** Winners get a crazy bright gold double-ring aura, golden pillar, 10 star wisps, totem/end-rod sparks, and `★ WINNER! ★` overhead sign; losers get a crimson red aura, rising ember wisps, smoke, and `✖ LOSER ✖` sign.
- **Jumbotron Text Z-Fighting Fix:** Switched world-space text to `backgroundColor = 0` with `scaleZ = 1.0f` and separate solid dark backing plaques so Jumbotron letters never slice diagonally or pop in/out.

## [v8.0.1] — 2026-12-21
### Fixed
- **No Falling Through Duel Field:** Enabled `setNoGravity(true)`, zeroed velocity, and tightly pinned duelists to their table pads both server-side and client-side; restored gravity cleanly on exit.
- **Cleared Center Block Clipping:** Raised rendered Duel Field deck surface and standing pads from `y + 0.72` to `y + 0.80` to cleanly cover the green `DuelArenaBlock`.
- **Auto 1st-Person Entry:** Kept intro lift & shrink in 3rd-person, then automatically switched to `FIRST_PERSON` once seated on the field (without fighting subsequent `F5` toggles).

## [v8.0.0] — 2026-12-21
### Added
- **Placeable Grand Duel Arena Stadium Kit (`duel_stadium_kit`):** Right-click ground to construct the full stadium from 10 brand-new custom FatGoats stadium blocks (`arena_floor_tile`, `arena_carpet`, `arena_wall_panel`, `arena_pillar`, `arena_light_strip`, `arena_bleacher`, `arena_rail_glass`, `arena_trim_gold`, `arena_jumbotron_frame`, `arena_jumbotron_core`).
- **3 Giant Overhead Live Camera Screens + Holograms Below (`ArenaJumbotronRenderer`, `ArenaJumbotronBlockEntity`):**
  - Left (`CAM 1`): Live 3D Player A avatar using real Minecraft skin, `LP`, `KO`, `GUARD`, turn glow border.
  - Middle (`CAM 2`): Live 3D Cards at Play action feed with synchronized battle animations.
  - Right (`CAM 3`): Live 3D Player B skin avatar or animated NPC Goat Duelist.
  - Projected live scoreboard & full card stat holograms descending directly beneath all 3 screens, plus animated standby broadcast when idle.
- Generated pixel-art textures, blockstates, models, item models, loot tables, and `en_us.json` entries for all stadium blocks & kit item.

## [v7.1.0] — 2026-12-21
### Added
- **Recreated 3D Elemental Relic Staff (`RelicStaffRenderer`):**
  - First-person player arm gripping a sculpted obsidian-and-brass 3D staff with crescent-claw crown cradling the **live equipped 3D card** (with Foil shimmer & PSA slab/wear), orbiting elemental energy rings, glowing runes, and rising wisps.
  - Third-person held 3D staff + full-body swirling elemental power aura + ambient particles visible to all players (scales automatically if shrunk on a duel table).
  - Upgraded 32×32 pixel-art `relic_staff.png` icon.
- **NPC Battles Upgraded to Live Shrunk-Down Tabletop Duels:** Right-click lobby now offers **Rookie**, **Champion**, and **Mythic** AI tiers launching the exact same 3D shrink intro, tabletop arena, animated 3D NPC Goat Duelist, hovering cards, battle VFX, scoreboard, holograms, and rewards as live PvP.

## [v7.0.0] — 2026-12-21
### Added
- **Live Shrunk-Down Tabletop PvP Duels Overhaul:**
  - Right-click Duel Arena opens `DuelLobbyScreen` listing players within a **10-block radius** plus **NPC Battle**.
  - Challenged players receive `DuelChallengeScreen` popup with **20s countdown**, **Fight!**, and **Flee** (`S2CDuelChallengePacket`, `C2SDuelLobbyPacket`).
  - Accepted duels lift both players in swirling magic, shrink them down to **`0.18x` tiny size** via pure Forge `RenderPlayerEvent.Pre/Post`, and seat them on opposite sides of the 3D Duel Field Table (`PvPDuelManager`, `DuelTableWorldRenderer`, `S2CTableDuelPacket`).
  - Includes 3 glowing card slots per side, hovering 3D cards, **Strike / Guard / Ultimate laser / KO burst** animations, tabletop flank scoreboards, and giant overhead spectator holograms.
  - Open-view transparent `PvPDuelScreen` with compact top scoreboard bar, `PLACE CARD` deck drawer, action bar, and click-drag sky look.

## [v6.2.0] — 2026-12-21
### Fixed
- **Card Cracker Thor's Hammer Grip:** Attached Thor's Hammer (`renderHeldThorsHammer`) directly to the player's live right-hand grip, placed the slab at `1.65m` arm's reach, lifted the player to `baseY + 1.15m`, and swung the player's arm on impact.

## [v6.1.0] — 2026-12-21
### Added
- **Card Cracker (De-Slaber) Cinematic:** Full 3rd-person animation sending the graded slab into the sky, striking it with Thor's Hammer + lightning bolts, shattering the acrylic slab into flying shards, and returning the raw card to inventory (`S2CCrackerShowPacket`, `CrackerShowManager`, `CrackerSkyRenderer`).

## [v6.0.0] — 2026-12-21
### Added
- **Elemental Relic Staff (`RelicStaffItem`):** Moved passive card powers exclusively off raw held cards onto the socketed staff.
- **New Tools & Stations:** `Card Cracker (De-Slaber)`, `Card Protector Sleeve` (min PSA 5 protection + visual overlay), `Binder Bomb (Card Duplicator)`, `Trade Contract Scroll` (`TradeManager`, `TradeScreen`), `Hall of Fame` trophy case with 32-block beacon, `TCG Vending Stand`, `Card Fusion Anvil`, `Pack Gacha Machine` (`SpecialTcgBlocks`, `StationScreen`), live PvP duels foundation, and `MeteorDropManager`.

## [v5.1.0] — 2026-12-21
### Added & Fixed
- **Booster Pack Text Readability:** Added high-contrast dark backing pills, larger scale, and wider card spacing.
- **Removed Astral Goat Whistle:** Completely removed code and assets.
- **Interactive Tool Picker (`CardToolPickerScreen`):** Lets players pick which inventory card to apply `Card Minting Cream` or `Holographic Foil Spray` to (`C2SUseCardToolPacket`).

## [v5.0.0] — 2026-12-21
### Added
- **Admin Command Tome (`AdminBookItem`, `AdminBookScreen`):** Ops-only creative item (`hasPermissions(2)` server gate) synced via `FatGoatsConfig` SavedData, `S2CSyncAdminConfigPacket`, and `C2SAdminActionPacket`.
- **Upgraded Displays:** Enhanced all 7 display blocks with `spinMode`, `bobbing`, `auraColor`, `showLabel`, and upgraded brass/pillar/beam geometry.
- **10 New Fun & Flashy Items (`SpecialTcgItems`):** `God Pack`, `Chaos Pack`, `Golden Slab`, `Card Minting Cream`, `Holographic Foil Spray`, `Goat Shard Pouch`, `Merchant Summon Bell`, `Lucky Collector Magnet`, `TCG Confetti Cannon`, and more.

## [v4.5.1] — 2026-12-21
### Fixed
- **Held Card & Hand Alignment:** Fine-tuned `HeldCardHandRenderer` card `(0.62, -0.21, -1.25)` and arm grip `(0.14, 0.02, -0.02)` so the player's hand grips the very corner naturally.

## [v4.5.0] — 2026-12-21
### Added
- **Suit-Wearing Fairy Grading Sky Showcase (`S2CGradingShowPacket`, `GradingShowManager`, `GradingSkyRenderer`):** Full PSA `1–10` grading range happening in the sky visible to all players, complete with inspecting suit-wearing fairy, sliding acrylic slab, spinning reveal, and return to inventory.
- **Authentic Card Wear & Folded Corners:** Added `wear_light.png`, `wear_medium.png`, and `wear_heavy.png` plus yellowing, creases, stains, and 3D popped folded corners for lower grades (`1–8`).

## [v4.4.0] — 2026-12-21
### Added
- **Sky Booster Pack Explosion Showcase (`S2CBoosterShowPacket`, `BoosterShowManager`, `BoosterSkyRenderer`):** Replaced boxy pack GUI with a floating sky pack launch, explosion flash, radial shards, and card flips visible to all nearby players.

## [v4.3.0] — 2026-12-21
### Fixed
- **Bright GUI 3D Card Lighting:** Added `beginBrightGuiCard()` / `endBrightGuiCard()` and softened foil overlay alpha (`78 → 44`) so cards stay vibrant in menus.
- **Responsive Zero-Overlap Menus & Modal Layering:** Fixed `BinderScreen` and `CardUnlockScreen` layouts and flushed batch before warning modals.
- **Zoomed-Out First-Person Held Card (`HeldCardHandRenderer`):** Full card visible above the hotbar with the player's arm gripping the outer corner.

## [v4.2.0] — 2026-12-21
### Added
- **Overhauled Collection Binder (`BinderScreen`):** Collector Rank, segmented rarity progress bar, icon tabs, 3D preview rail, trophy track, hero forge cards, and quest board.
- **Reset All Collection Button:** Crimson button with 2-second armed confirmation modal wiping collection and inventory cards/crowns (`C2SBinderActionPacket.RESET_COLLECTION`).
- **New Card Unlock Menu (`CardUnlockScreen`):** Celebratory unlock presentation screen.

## [v4.1.0] — 2026-12-20
### Added
- **Quest Completion Magical Unlock Animation (`QuestUnlockAnimator`):** Switches player into 3rd-person, floats upward, pulls card from a thin-air portal rift, orbits 3 times around the player, drops into 1st-person hand, and absorbs into inventory.

## [v4.0.0] — 2026-12-20
### Added
- **Initial Full Minecraft Java `1.20.1` Forge Port & Overhaul (`48` Cards):** Complete Forge `47.3.0` remake featuring all 48 FatGoats TCG cards, 3D beveled card rendering, foil sheen, PSA grading slabs, 7 museum-grade display blocks, soulbound collector binder, booster packs, quests, NPC duel arena, Wandering Card Merchant, and Astral Goat companion.
