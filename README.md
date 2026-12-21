# FatGoats TCG — Minecraft Forge 1.20.1

The complete overhauled **FatGoats Trading Card Game** mod for **Minecraft Java `1.20.1` (Forge `47.3.0`)**.

> **Downloads:** Grab the latest compiled JAR (`fatgoats-1.20.1-9.1.0.jar`) or any past build from [Releases](https://github.com/youngtoaster/fatgoats-tcg-forge/releases).
> See [CHANGELOG.md](CHANGELOG.md) for full version-by-version history.

## Astral Vault

![The 31 new item icons](docs/inventory.png)

Install the same build on the server and clients. Version 9.1 changes the network protocol. Remove the previous JAR before starting Minecraft. The existing card IDs and player save format are unchanged.

The [update notes](CHANGELOG.md) cover the redesigned screens, item art, new recipes, combat changes and animation work. The [latest release](https://github.com/youngtoaster/fatgoats-tcg-forge/releases/latest) includes the installable mod.

## Changes in 9.1

- Duel with a card you have unlocked or currently carry. A trade counts immediately while you have the card. An empty binder and inventory no longer give access to a practice deck.
- Walk around the table to spectate. During a duel, the whole expanded field is reserved for the two scripted positions.
- Right-click a Card Protector Sleeve and pick a raw card. One copy slides into a sleeve and returns to inventory, with a minimum grade of PSA 5.
- The Relic Staff uses its 3D model in both hands and keeps its icon in inventory.
- The Astral Crown now creates a halo. The pet and its spawn egg are removed from older worlds on upgrade. Back up your world before upgrading.

## Highlights
- **48 Unique Cards** with custom 3D beveled rendering, double-sided duel display, animated holographic foil sheen, and authentic PSA `1–10` wear/creases/folded corners.
- **Grand Duel Arena Stadium (`duel_stadium_kit`):** Placeable `25W × 14H × 21D` stadium built from **10 all-new custom blocks** featuring tiered bleachers, panoramic balcony glass, royal walkways, **1 grand centerpiece Duel Table**, **3 giant overhead live camera screens** (`CAM 1: Player A`, `CAM 2: Cards at Play`, `CAM 3: Player B / NPC`), and floating holograms directly below them.
- **Live Shrunk-Down Tabletop Duels (PvP & NPC):** Challenge nearby players (within 10 blocks, `FIGHT` / `FLEE` popup) or solo **Rookie / Champion / Mythic** NPCs. Players float in magic vortex rings, shrink to `0.18x` tiny size with matching `0.30m` 1st-person eye height, duel with hovering double-sided 3D cards & huge VFX, then shoot out in a parabolic grow-back arc with **15-second `WINNER` gold / `LOSER` red auras & overhead signs**.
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
