# FatGoats TCG — Minecraft Forge 1.20.1

The complete overhauled **FatGoats Trading Card Game** mod for **Minecraft Java `1.20.1` (Forge `47.3.0`)**.

> Grab the latest compiled JAR (`fatgoats-1.20.1-16.1.0.jar`) or any past build from [Releases](https://github.com/youngtoaster/fatgoats-tcg-forge/releases).
> See [CHANGELOG.md](CHANGELOG.md) for full version-by-version history.

## Playing a card in 16.1.0

The card appears upright, glides to your side of the table and settles face-up. Your fighter rises facing you, then turns toward the opposing monster. The sequence takes 3.3 seconds at normal game speed. Both sides can fill empty slots together. Combat resumes when both fighters are ready.

[![Camila landing and turning to face Donovan](docs/summon-sequence.gif)](docs/summon-sequence.gif)

This preview uses the mod's models and animation timing in a standalone renderer.

## The roster

All 48 cards have new 3D summons. Start a duel, choose **Summon** and pick a card you own. Watch the same fighters on the arena displays or press **V** as a spectator to follow them up close.

[![All 48 FatGoats summons in card order](docs/summons.png)](docs/summons.png)

This gallery renders the tabletop geometry outside Minecraft. Regenerate it with `gradle summonGallery`. Run `gradle rulesCheck` to check each fighter's motion and geometry in both table and broadcast views.

## Eclipse Coliseum

Search Creative inventory for **Duel Stadium Kit**, or run `/give @s fatgoats:duel_stadium_kit`. Place it at the center of a flat, open area. Only the center table occupies a block. The projected crowd, spires, lights and screens extend about 16 blocks outward and upward, so walls, roofs and hills can obscure them. Break the core to dismiss the show. Existing physical stadiums remain in your world.

Right-click with at least one unlocked or carried card. Pick a solo rival or challenge a nearby player. Hold Shift in battle for the last six moves. **Relay** spends 50% Ultimate charge and your turn to replace your fighter with a different owned card once per match.

Spectators can press **V** within 20 blocks of a visible live table. Choose **1** Director, **2** Orbit, **3** Overhead, **4** Side A or **5** Side B. Scroll to zoom, press **M** to toggle arena sound or **Esc** to exit. Your player stays in the world and can still take damage. The scoreboard uses live match data and animated 3D models. The spectator camera gives you a direct view of the field.

## Astral Vault

![The 31 new item icons](docs/inventory.png)

Install the same build on the server and clients. Version 16.1 changes the network protocol to synchronize the animations. Remove the previous JAR before starting Minecraft. The existing card IDs and player save format are unchanged.

The [update notes](CHANGELOG.md) cover the redesigned screens, item art, new recipes, combat changes and animation work. The [latest release](https://github.com/youngtoaster/fatgoats-tcg-forge/releases/latest) includes the installable mod.

## Changes in 9.1

- Duel with a card you have unlocked or currently carry. A trade counts immediately while you have the card. An empty binder and inventory no longer give access to a practice deck.
- Walk around the table to spectate. During a duel, the whole expanded field is reserved for the two scripted positions.
- Right-click a Card Protector Sleeve and pick a raw card. One copy slides into a sleeve and returns to inventory, with a minimum grade of PSA 5.
- The Relic Staff uses its 3D model in both hands and keeps its icon in inventory.
- The Astral Crown now creates a halo. The pet and its spawn egg are removed from older worlds on upgrade. Back up your world before upgrading.

## Highlights
- **48 Unique Cards** with custom 3D beveled rendering, double-sided duel display, animated holographic foil sheen, and authentic PSA `1–10` wear/creases/folded corners.
- **Eclipse Coliseum** projects three tiers of fans, twin triple-screen displays and an original score around one playable table.
- **Live Shrunk-Down Tabletop Duels (PvP & NPC):** Challenge nearby players (within 10 blocks, `FIGHT` / `FLEE` popup) or solo **Rookie / Champion / Mythic** NPCs. Players float in magic vortex rings, shrink to `0.18x` tiny size with matching `0.30m` 1st-person eye height, duel with flat cards and 3D summoned fighters & huge VFX, then shoot out in a parabolic grow-back arc with **15-second `WINNER` gold / `LOSER` red auras & overhead signs**.
- **Elemental Relic Staff:** Sculpted 3D staff showing the **live equipped 3D card** inside its crescent-claw crown with full-body elemental power aura & active magic blast (the sole way to wield card powers).
- **Sky Showcases:** Supernova **Booster Pack** explosion reveals, **Suit-Wearing Fairy Grading** slabbing shows, **Thor's Hammer Card Cracker** de-slabbing cinematics, and **Quest Unlock** floating orbital animations — all visible in world-space to nearby players.
- **Collector's Vault Binder (`B`), Admin Command Tome (OPs only), 7+ Display Blocks, Vending Stand, Fusion Anvil, Gacha Machine & Card Trading.**

## Controls
- **`B`** — Open Collector's Vault Binder
- **`R`** — Flip held card

- **Ctrl+F** — Focus search in Vault and Forge
- **Page Up / Page Down** — Browse binder pages or lists
- **Right-click** — Cycle rarity, element or sort backwards
- **Mouse wheel** — Browse inventory choices and duel opponents

## Building from Source
Requires **JDK 17** and **Gradle 8.9**:
```powershell
gradle build --no-daemon
```
Output JAR is written to `build/libs/fatgoats-1.20.1-<mod_version>.jar`.


Run `python3 tools/check.py build/libs/*.jar` after a clean build to check resource references and preserved card artwork. Gradle runs the game rule and player data checks during the build.

The Forge workflow builds on mod changes to main, runs checks, and publishes the reobfuscated JAR to GitHub Releases. Bump `mod_version` for a named release. If that version is already released, subsequent builds get a unique build suffix. Pull requests and forge development branches only build and test.

### Forge integration tests

Run `gradle -PgameTests runGameTestServer` to exercise player and merchant collision, card eligibility, stacked sleeves, full inventories and the animation packet in a test world. Use `gradle clean build` without the test flag for distribution.
