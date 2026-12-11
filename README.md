# IronCube

> Automated defense systems that guard your base and keep phantoms away, and can be configured to attack other hostile mobs and players too.

![Minecraft](https://img.shields.io/badge/minecraft-1.21.1-blue)
![Loaders](https://img.shields.io/badge/loader-fabric%20%7C%20forge%20%7C%20neoforge-orange)
![GeckoLib](https://img.shields.io/badge/requires-GeckoLib-red)
![License](https://img.shields.io/badge/license-CC%20BY--NC--SA%204.0-blue)

---

## SAM Site

![SAM Site on a castle tower](docs/sam_ingame.jpg)

---

## C-RAM

![C-RAM on a castle tower](docs/cram_ingame.jpg)

---

## Targeting

| Target | Description |
|---|---|
| Phantoms | Toggles phantom targeting |
| Other hostile mobs | Toggles targeting of other hostile mobs |
| Players | Toggles player targeting |

| Team only access | Only your team can open the turret |
|---|---|

---

<!-- screenshot of the GUI open -->

## Crafting

### SAM Site

![SAM Site recipe](docs/sam_site.png)

### C-RAM

![C-RAM recipe](docs/cram.png)

### Interceptor Missile

![Interceptor Missile recipe](docs/interceptor_missile.png)

### C-RAM Rounds

![C-RAM Rounds recipe](docs/cram_rounds.png)

20 shots per C-RAM round

---

## Supported versions

| Minecraft | Fabric | Forge | NeoForge |
|---|---|---|---|
| 1.21.1 | `ironcube-0.1.0+1.21.1-fabric.jar` | `ironcube-0.1.0+1.21.1-forge.jar` | `ironcube-0.1.0+1.21.1-neoforge.jar` |

All loaders require [GeckoLib](https://modrinth.com/mod/geckolib) 4.9.3+. Fabric also requires [Fabric API](https://modrinth.com/mod/fabric-api).

---

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/), [Forge](https://files.minecraftforge.net/) or [NeoForge](https://neoforged.net/)
2. Drop the **IronCube jar for your loader** and [GeckoLib](https://modrinth.com/mod/geckolib) into your `mods` folder, plus [Fabric API](https://modrinth.com/mod/fabric-api) on Fabric
3. Launch

Install it on both the server and the client.

---

## Config

Set any of these to `false` in `config/ironcube.properties`:

```properties
allowPhantoms=true
allowHostiles=true
allowPlayers=true
```

Or use the in-game config screen (needs [Mod Menu](https://modrinth.com/mod/modmenu) on Fabric).

---

## Issues & Suggestions

Found a bug or have an idea? [Open an issue on GitHub](https://github.com/kytxii/IronCube/issues).
