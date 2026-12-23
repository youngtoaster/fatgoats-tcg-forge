# FatGoats TCG — Minecraft Forge 1.20.1

The complete overhauled **FatGoats Trading Card Game** mod for **Minecraft Java `1.20.1` (Forge `47.3.0`)**.

> Grab the latest compiled JAR (`fatgoats-1.20.1-18.4.0.jar`) or any past build from [Releases](https://github.com/youngtoaster/fatgoats-tcg-forge/releases).
> See [CHANGELOG.md](CHANGELOG.md) for full version-by-version history.

## 18.4.0 · New figure designs

Brave Knight, Ranger, Paper Bag Vigilante, Ninja Hero, Sage of Toads, Tailed Beast, Six Paths, YungDueler, New Kid and YungDoor use new full-body poses and equipment on the field, in broadcasts and as companions. All 48 share updated lighting. Card illustrations and backs are unchanged.

## World companions in 18.1.0

Hold a trading card and **Shift + right-click**. Choose **Summon Card** beneath the flip button. The card shoots forward from your casting hand, a rift opens and the fighter flies free. Your companion follows your movement and hovers to one side when you stop. Look directly at it to see it up close. The projection is cosmetic and has no hitbox.

[![Camila leaving the card and returning through a rift](docs/world-summon.gif)](docs/world-summon.gif)

The animation above is a standalone render of the model, card and rift. Press **F5** to cycle through both third-person views. Nearby players within 48 blocks can watch the throw and recall, including those who arrive during the animation. The direction locks when you cast. The card and rift turn toward each viewer.

- **Recall Card** on the same copy brings it back. A hand reaches through the rift and pulls the fighter home. Summon a different card to recall your current companion first.
- Only the active copy shows an empty landscape. Each card has a new background inspired by its original setting. The normal face returns on recall. The back, foil, sleeve and grading stay intact.
- Summoning from a stack separates one copy. Leave one inventory slot free for the other copies. Keep the card in your inventory while it is out. Changing your selected slot is fine.
- Your companion disappears if the source leaves your inventory, you die or you disconnect. During a table duel the follower is hidden so you can see the match.
- Install the same 18.3.0 JAR on clients and server.

## Duel miniatures in 17.0.0

All 48 fighters have redesigned faces, silhouettes, equipment and poses. Watch Camila bank with her winged companions, see the tiny frog on Donovan's staff and look for the Brave Knight's crest when he turns.

[![Rotating 3D models of Donovan, Camila and the Brave Knight](docs/summon-turntable.gif)](docs/summon-turntable.gif)

Choose **Summon** in a duel and pick a card you own. The card appears upright, glides to your side and settles face-up. Your fighter rises facing you and turns toward the rival. The sequence takes 3.3 seconds at normal game speed. Both sides can fill empty slots together. Combat resumes when both fighters are ready.

### Full roster

[![All 48 FatGoats summons in card order](docs/summons.png)](docs/summons.png)

Both previews render the mod’s geometry outside Minecraft. Regenerate the roster image (`docs/summons.png`) with `gradle summonGallery`; the GIFs are standalone renders. Run `gradle rulesCheck` to check each fighter's motion and geometry in both table and broadcast views.

## Eclipse Coliseum

Craft a **Duel Stadium Kit** from gold blocks, arena trim and an Eclipse Duel Table, find it in Creative inventory, or run `/give @s fatgoats:duel_stadium_kit`. Place the center table in an open **31 × 31** area with 16 blocks of headroom. Use a clear site for a complete floor. The kit fills air and leaves existing blocks in place. Older Eclipse tables build their physical stands the first time the area loads after updating.

- Enter through any of four gates. Follow the stairs beside each entrance to choose one of **48 gold-trimmed red seats** across three tiers.
- Right-click a seat to sit. Sneak to stand back up. Other players can see you in the stands, and each seat holds one spectator.
- Both screen banks show the duel through moving spotlights. The floor, stairs, seats, fans, walls, pillars and screens have collision. The light beams stay passable.
- Break the center table to remove its stadium. **Move spectators off elevated builds first.** The floor goes away with the core.

Right-click with at least one unlocked or carried card. Pick a solo rival or challenge a nearby player. Hold Shift in battle for the last six moves. **Relay** spends 50% Ultimate charge and your turn to replace your fighter with a different owned card once per match.

Spectators can press **V** within 20 blocks of a visible live table. Choose **1** Director, **2** Orbit, **3** Overhead, **4** Side A or **5** Side B. Scroll to zoom and press **Esc** to exit. Your player stays in the world and can still take damage. The scoreboard uses live match data and animated 3D models. The spectator camera gives you a direct view of the field.

### Duel audio

Press **C** during a table duel or spectator broadcast to mute just the audience. **M** toggles the arena music and crowd together. You can also click either control in the duel HUD. These choices last for the current game session.

For finer control in Minecraft’s Music & Sounds menu, adjust **Ambient/Environment** for the crowd, **Jukebox/Note Blocks** for the score and **Players** for combat effects.

## Install & compatibility

![FatGoats item icons](docs/inventory.png)

Install the same build on the server and clients. The mod uses network protocol 7, so clients and server must run the same version. Remove the previous JAR before starting Minecraft. Card IDs and the player save format are unchanged, except the celebrant card was renamed to **Jacob The Celebrant** in 18.3.0 — existing copies, unlocks, foils, stored counts, squads and pinned quests migrate automatically. Back up your world before upgrading, as always.

Every station, arcade and arena block and most tools now have survival crafting recipes (station blocks use gold, iron, a booster pack and a themed core item). God/Chaos packs, the Golden Slab, Foil Spray and the Astral Crown stay reward-only.

The [update notes](CHANGELOG.md) cover the redesigned screens, item art, new recipes, combat changes and animation work. The [latest release](https://github.com/youngtoaster/fatgoats-tcg-forge/releases/latest) includes the installable mod.

## Good to know

- Duel with a card you have unlocked or currently carry. A trade counts immediately while you have the card. An empty binder and inventory no longer give access to a practice deck.
- Walk around the table to spectate. During a duel, the whole expanded field is reserved for the two scripted positions.
- Right-click a Card Protector Sleeve and pick a raw card. One copy slides into a sleeve and returns to inventory, with a minimum grade of PSA 5.
- The Relic Staff uses its 3D model in both hands and keeps its icon in inventory.
- The Astral Crown now creates a halo. The pet and its spawn egg are removed from older worlds on upgrade. Back up your world before upgrading.

## Highlights
- **48 Unique Cards** with custom 3D beveled rendering, double-sided duel display, animated holographic foil sheen, and authentic PSA `1–10` wear/creases/folded corners.
- **Eclipse Coliseum** builds three physical tiers of fans, twin triple-screen displays and an original score around one playable table.
- **Live Shrunk-Down Tabletop Duels (PvP & NPC):** Challenge nearby players (within 10 blocks, `FIGHT` / `FLEE` popup) or solo **Rookie / Champion / Mythic** NPCs. Players float in magic vortex rings, shrink to `0.18x` tiny size with matching `0.30m` 1st-person eye height, duel with flat cards and 3D summoned fighters & huge VFX, then shoot out in a parabolic grow-back arc with **15-second `WINNER` gold / `LOSER` red auras & overhead signs**.
- **Elemental Relic Staff:** Sculpted 3D staff showing the **live equipped 3D card** inside its crescent-claw crown with full-body elemental power aura & active magic blast (the sole way to wield card powers).
- **Sky Showcases:** Supernova **Booster Pack** explosion reveals, **Suit-Wearing Fairy Grading** slabbing shows, **Thor's Hammer Card Cracker** de-slabbing cinematics, and **Quest Unlock** floating orbital animations — all visible in world-space to nearby players.
- **Collector's Vault Binder (`B`), Admin Command Tome (OPs only), 8 Display Blocks, Vending Stand, Fusion Anvil, Gacha Machine & Card Trading.**

## Controls
- **`B`** — Open Collector's Vault Binder
- **`R`** — Flip held card
- **Shift + right-click** (holding a card) — Flip, Summon Card or Recall Card
- **Shift + right-click** Vending Stand or Gacha Machine — open its screen (plain right-click uses the machine directly)
- **`V`** — Watch the nearest live duel (within 20 blocks); **`1`–`5`** pick the broadcast camera, **mouse wheel** zooms, **`Esc`** exits
- **`C`** — Mute the duel crowd only; **`M`** — toggle crowd and arena music together

- **Ctrl+F** — Focus search in Vault and Forge
- **Page Up / Page Down** — Browse binder pages or lists
- **Right-click** — Cycle rarity, element or sort backwards
- **Mouse wheel** — Browse inventory choices and duel opponents

## Building from Source

The uploaded 18.3.0 Git tag omits gameplay and recipe changes present in the published mod. For 18.4.0, use **build** for distribution. The figureRelease task uses Python 3.10+ to fetch the official 18.3.0 JAR, verify its SHA-256, update the model classes and version metadata, and compare every other entry byte for byte. For an offline build, place that JAR in build/figure-base/ after cleaning. The development client and plain jar task use the incomplete source tree. Restore the missing 18.3.0 sources before making a future gameplay release.
Requires **JDK 17** (the Gradle wrapper provides Gradle 8.9):
```powershell
./gradlew build --no-daemon
```
Output JAR is written to `build/libs/fatgoats-1.20.1-<mod_version>.jar`.


Run `python3 tools/check.py build/libs/fatgoats-1.20.1-18.4.0.jar` after a clean build (on Windows, `py` works instead of `python3`) to check resource references and preserved card artwork. Gradle runs the game rule and player data checks during the build.

The Forge workflow builds on mod changes to main, runs checks, and publishes the reobfuscated JAR to GitHub Releases. Bump `mod_version` for a named release. If that version is already released, subsequent builds get a unique build suffix. Pull requests and forge development branches only build and test.

### Forge integration tests

Run `gradle -PgameTests runGameTestServer` to exercise player and merchant collision, card eligibility, stacked sleeves, full inventories and the animation packet in a test world. Use `gradle clean build` without the test flag for distribution.
