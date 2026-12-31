# Ghost Store

Personal Fire TV marketplace catalog. Permanent hosting for Ghost Store and its games.

- Catalog: https://raw.githubusercontent.com/anmolchugh-columbia/Ghost-store/main/catalog.json
- APKs are stored base64-encoded (`*.apk.b64`); Ghost Store downloads, decodes, and SHA-256-verifies them before handing off to the Fire TV system installer.

## Apps
- Ghost Store — the marketplace itself (self-updates from here)
- Neon Rush — split-screen neon racing, phones as controllers
- Neon Trivia — neon party trivia

## Install (once)
1. Sideload Ghost Store once (ADB or Downloader app).
2. Fire TV: Device & Software → Developer Options → Install unknown apps → Ghost Store ON.
3. Open Ghost Store → Install/Update games directly on TV.
