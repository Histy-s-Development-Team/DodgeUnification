# Dodge Unification

A NeoForge compatibility mod that merges the dodge rolls of **Combat Roll** and **Bosses'Rise** into one.

Combat Roll stays in charge of the roll itself: the key, cooldown, distance, invulnerability and roll count. Bosses'Rise contributes its roll animation and sound. Bosses'Rise's own, separate roll is switched off, so players have exactly one roll.

This is a compatibility layer, not a fork. Both mods run unchanged and are patched at runtime.

## Requirements

| Mod | Version | |
| --- | --- | --- |
| Minecraft | 1.21.1 | required |
| NeoForge | 21.1.262 – 21.1.267 | required |
| [Combat Roll](https://modrinth.com/mod/combat-roll) | 2.0.6+ | required (needs Player Animator and Cloth Config) |
| [Bosses'Rise](https://modrinth.com/mod/bossesrise) | 2.1.2+ | required (needs GeckoLib) |
| [Attributification](https://modrinth.com/mod/attributification) | 2.0.5+ | optional |
| [Effectification](https://modrinth.com/mod/effectification) | 2.0.4+ | optional |

The NeoForge range is capped on purpose. A newer NeoForge build will refuse to load the mod until the range in `gradle.properties` is raised.

Install the mod on both the server and every client.

## What it does

### One roll, with Bosses'Rise's look and sound

- When Combat Roll starts a roll, the server plays Bosses'Rise's directional roll animation (forward, back, left or right, worked out from the roll's direction and where the player is facing) and Bosses'Rise's roll sound. Bosses'Rise sends the animation to everyone nearby, so other players see it too.
- Combat Roll's own roll animation and sound are muted on the client. Its smoke puff stays.
- Bosses'Rise's own roll is blocked (its key does nothing), and its dash counter is hidden from the screen.

### One roll count

Both mods have a roll-count attribute: `combat_roll:count` and `block_factorys_bosses:roll_count`. Dodge Unification redirects Bosses'Rise's into Combat Roll's. Anything that adds roll count through Bosses'Rise, gear included, then gives Combat Roll rolls.

- Every lookup of `block_factorys_bosses:roll_count` resolves to the player's `combat_roll:count`: reading the value, adding bonuses and removing them.
- Loading a save and copying attributes on respawn are left alone. Older saves still contain a Bosses'Rise entry, and redirecting it would overwrite Combat Roll's count.
- If Attributification already maps `block_factorys_bosses:roll_count`, Dodge Unification steps aside and lets Attributification do it. A mapping that only renames the attribute doesn't count.

### Optional compatibility

Code for Effectification and Attributification lives in its own packages and only runs when that mod is installed. Without them, those classes are never loaded, so their absence can't crash the game.

- **Attributification:** the mod ships a built-in datapack mapping `block_factorys_bosses:roll_count` → `combat_roll:count`, which Attributification 2.1+ reads. Attributification 2.0.x keeps its mappings in its own config, so there the built-in redirect above does the job unless you add the mapping yourself. The server log says at startup which of the two is handling it.
- **Effectification:** neither roll mod adds status effects, so for now this is a hook for future roll logic that checks effects. It resolves effect IDs through Effectification's mappings.

## Checking whether the roll counts are unified

The mod can report which attribute is really in use for a player, and whether the two are unified or still tracked separately. It reads the player's stored attributes directly and compares them with what the game actually resolves, so the answer is measured, not taken from config.

- **Automatically:** about two seconds after each player logs in, the report is written to the server log (`latest.log` in single player). Look for lines starting with `[Roll attributes]`.
- **`/dodgeunification attributes`** sends the server's copy to chat and the log. Operators can add a player name or selector to check someone else.
- **`/dodgeunification_client attributes`** reports the client's copy. Combat Roll counts rolls on the client, so this is the copy it actually uses.

The verdict is one of:

- **UNIFIED:** both IDs resolve to one attribute; only one value exists.
- **PARTLY UNIFIED:** reading one returns the other's value, but each keeps its own modifiers (Attributification's unidirectional mode).
- **NOT UNIFIED:** the two are tracked independently.

The report also lists each attribute's stored base value, value and modifiers, how many rolls Combat Roll will give, and whether Dodge Unification or Attributification is doing the redirect. If any modifiers are stuck on Bosses'Rise's attribute and never reach Combat Roll, it warns about those too.

## Configuration

Server config: `serverconfig/dodgeunification-server.toml` inside the world folder. NeoForge sends it to clients when they join.

| Option | Default | What it does |
| --- | --- | --- |
| `disableBossesRiseRoll` | `true` | Blocks Bosses'Rise's own roll and hides its dash counter. |
| `useBossesRiseAnimation` | `true` | Plays Bosses'Rise's roll animation instead of Combat Roll's. |
| `useBossesRiseSound` | `true` | Plays Bosses'Rise's roll sound instead of Combat Roll's. |
| `animationDurationTicks` | `0` | Length of the animation in ticks. `0` matches Combat Roll's `roll_duration` (8 by default); Bosses'Rise itself uses 14. |
| `redirectRollCount` | `true` | Redirects `block_factorys_bosses:roll_count` into `combat_roll:count`. |
| `logAttributeReportOnLogin` | `true` | Logs the roll attribute report after each login. |

Everything about the roll itself is set in **Combat Roll's** config, since Combat Roll is in charge. Note that Combat Roll gives 0 invulnerability ticks by default, while Bosses'Rise's roll gave 7. Raise `invulnerable_ticks_upon_roll` in Combat Roll's server config if rolls should dodge damage.

## How it works

| File | Role |
| --- | --- |
| `roll/RollPresentation.java` | Listens to Combat Roll's server-side roll event; plays the Bosses'Rise animation and sound. |
| `roll/RollDirection.java` | Classifies a roll as forward, back, left or right relative to the player's facing. |
| `roll/RollCountRedirect.java` | Decides when `roll_count` is redirected and to which attribute. |
| `mixin/AttributeMapRedirectMixin.java` | Applies the redirect to every attribute lookup that takes an attribute, plus adding and removing modifiers; skips save loading and respawn copies. |
| `mixin/AttributeMapAccessor.java` | Reads the raw attribute storage, bypassing redirects, for the report. |
| `mixin/combatroll/client/RollEffectMixin.java` | Mutes Combat Roll's own animation and sound. |
| `mixin/bossesrise/DodgeRollMessageMixin.java` | Blocks Bosses'Rise's roll on both client and server. |
| `mixin/bossesrise/client/ClientEventsMixin.java` | Hides Bosses'Rise's dash counter. |
| `mixin/DodgeUnificationMixinPlugin.java` | Skips mixins for optional mods that aren't installed (for mixins under `mixin/compat/<modid>/`). |
| `compat/attributification/`, `compat/effectification/` | Optional compatibility; only loaded when that mod is present. |
| `diagnostics/`, `client/ClientDiagnostics.java` | The roll attribute report and its commands. |

All paths are under `src/main/java/net/dodgeunification/`.

## Building

Requires JDK 21. Gradle downloads everything else, including the four mods (from Modrinth's Maven) for compiling and dev runs.

```bash
./gradlew build
```

The jar is written to `build/libs/dodgeunification-<version>.jar`.

Dev runs:

```bash
./gradlew runClient
```

- `./gradlew runClient -PquickPlayWorld="New World"` launches straight into that saved world.
- Set `run_with_optional_compat=false` in `gradle.properties` to launch without Effectification and Attributification.

Several mods on Modrinth share a version number across loaders, which can download the wrong-loader file. Those dependencies are pinned in `gradle.properties` by Modrinth version ID instead.

## License

Dodge Unification is under **Histy's Anti-Abandonware Mod Protection License 1.0**; the full text is in [LICENSE](LICENSE). It is source-available, not OSI "open source", because it restricts commercial use. In short:

- **You may** use the mod, read and change the code, share modified source (for example as a public fork or a pull request), and put the official jar in any modpack or server.
- **Forks stay open:** anything based on this code that you distribute must come with its full source, free, under the same license.
- **No profiting from forks:** no selling, paywalls, early access, ad or reward payouts on a fork's pages, or donations asked for a fork.
- **Videos are fine:** you may make and monetize videos, streams, reviews, showcases and other creative works featuring the mod or a fork, as long as you don't charge for the mod itself.
- **Publishing a fork as its own mod** (its own CurseForge or Modrinth project, or a playable build) needs the author's written permission, unless the project is abandoned.
- **Abandonment:** after one year with no commit, merged pull request or release in the official repository, anyone may publish a fork as its own project. It must use a different name, credit and link this project, and follow the rest of the license. A fork published this way can keep going even if work here resumes.

Combat Roll, Bosses'Rise, Attributification, Effectification, NeoForge and Minecraft keep their own licenses and terms; this license covers only this project's own code.
