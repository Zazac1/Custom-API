# Changelog

## 1.0.0-rc.2 · First public beta

- Added Fabric builds for Minecraft Java 26.3 and 26.4.
- Added the `customapi:client_v1` entry point, owner checks and optional local service queries.
- Coordinated participating title and pause shortcuts, Mod Menu routing and keyboard access. A provider can query its actual destination after layout.
- Added the CA icon to the mod list. The client contract is unchanged from the private RC1.

### Limitations

Two older mods can still overlap if neither delegates its shortcuts. Dedicated servers load no client integration. The library sends no packets. Shared scrollbars, pickers and editor dialogs are excluded from this release.
