# Mjonter's Collection Cases - 0.1.0-beta

A Minecraft 1.21.1 NeoForge addon for TACZ and MCPSkins, with Counter-Strike-style
skin cases and animated reveals inspired by the Zombies mystery box.

## Installation

Install the mod on both client and server alongside:

- NeoForge 21.1.248 or newer for Minecraft 1.21.1
- MCPSkins / TACZ: Advanced Skin System 1.2.0 or newer
- Java 21

MCPSkins 1.2.0+ and TACZ 1.2.0+ are required.
The development build uses MCPSkins 1.2.0 and TACZ 1.2.0-hotfix.

Create and Create Numismatics are optional. The Create recipe is selected when Create
is installed. Numismatics adds personal bank payments when the inventory has no
configured currency. Bank prices use Spurs; configure inventory denominations to match.

## Features

- Collection cases with configurable rarity weights, exclusions, colors, and key requirements.
- Exchange Terminal with fixed shop tabs, name/price sorting, and owned-skin counts.
- Case rewards give the corresponding MCPSkins skin item, usable for unlocking or trade-ups.
- Rotatable, zoomable skin previews with ownership checkmarks.
- Datapack items, custom shop tabs, and individually enabled and priced TACZ weapons.
- Inventory currency conversion with exact change and optional Numismatics bank payments.
- A Cases Opened counter in Minecraft's General statistics.

## Configuration and datapacks

New configs default to Numismatics coins at their native Spur values when Numismatics is installed;
otherwise they use emeralds, diamonds, netherite ingots, and nether stars. Existing configs and
default templates keep their currency settings.

Launching the game generates `defaultconfigs/collectioncases-server.toml` if it is missing.
Edit this template before creating a world to choose its initial settings. Existing templates
are preserved. Active server settings remain in each world's `serverconfig/collectioncases-server.toml`;
edit that file for existing worlds. Server settings still sync to joining clients.
See the [shop datapack guide](docs/shop-datapacks.md).

- [General example](examples/shop-datapack): normal items and disabled weapon templates.
- [Weapons example](examples/weapons-shop-datapack): enables 54 default-pack guns at example prices.
- [Installable weapons ZIP](examples/weapons-shop-datapack.zip).

Weapons are unavailable by default. A datapack must explicitly enable each weapon and
set a positive price. Example packs are distributed separately from the mod JAR.

## Building

Run `./gradlew build --offline` when dependencies are cached, or `./gradlew build` to
resolve them. The build requires `libs/mcpskins-1.2.0-neoforge-1.21.1.jar`.
TACZ is loaded from `run/mods/tacz-neoforge-1.21.1-1.2.0-hotfix.jar`.
The output is `build/libs/collectioncases-0.1.0-beta.jar`.

See [release notes](CHANGELOG.md) for validation and remaining in-game checks.

Bank payments require at least one configured Numismatics coin currency. All configured
Numismatics coins must use their native Spur values (1, 8, 16, 64, 512, 4096).
The default emerald/diamond currency configuration does not enable bank payments.
