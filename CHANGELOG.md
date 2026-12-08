# 0.1.0-beta

Beta release of Mjonter's Collection Cases for Minecraft 1.21.1 NeoForge.

- Animated cases with configurable rarity weights, exclusions, keys, and rarity odds.
- Exchange Terminal with datapack tabs, item listings, weapon sales, and sorting.
- Smooth scrolling, cached shop catalogs, and reusable preview items.
- Skin ownership indicators and per-weapon preview zoom.
- Melee skin previews and case reveals, with case-only Y-axis rotation.
- Wall display panels and stationary podiums with single-slot gun inventories.
- Currency conversion, change-making, and optional Numismatics bank payments.
- Optional Create crafting recipe and Cases Opened statistic.

## Dependencies

MCPSkins 1.2.0+ and TACZ 1.2.0+ are required.
Minecraft 1.21.1, NeoForge 21.1.248+, and Java 21 are still required.
Built against MCPSkins 1.2.0 and TACZ 1.2.0-hotfix.

## Release notes

- Install the same Collection Cases version on the client and server.
- Existing item and block IDs are unchanged, including `armory_computer`.
- Case rewards are MCPSkins unlock items, usable for unlocking or trade-ups.
- Model backups and Blockbench project files are excluded from the release JAR.

## Validation

The build runs shop loading/network checks and currency-planning comparisons.
Release resources and packaged metadata are checked separately.
In-game startup, dedicated-server compatibility, and older dependency versions
are not covered by these checks.
