# Ducklay Inject — source package

This is the Ducklay-branded source package based on the supplied Ducklay Inject v1.8.1 source.

## Whitelist Servers
The `/config` UI now has a **Whitelist Servers** page. The actual list is stored in `whitelist_servers.txt` beside the injected DLL:
- Initial entry: `hypixel.net`
- Add one hostname per line; matching subdomains are accepted.
- Remove a line to stop allowing that server.
- Whitelist matching does not depend on API keys.

The page explains where the list is stored; editing entries is currently done in the text file, not with in-game add/remove buttons.

## API behavior
API keys remain optional. Without keys, local/game-derived features can still run; API-backed player statistics may be unavailable.
Add keys in the existing settings UI if you want API-backed statistics.

## Default overlay
- Colored team hitboxes: enabled
- Overlay background: translucent (35% opacity)
- Default stats columns are restricted to Stars, FKDR, Wins, Winstreak and Ping where that game mode supports them.

## Build
Requirements and build commands remain the same as the original source:
- Windows, CMake, Visual Studio C++ tools, JDK 8 and a Minecraft 1.8.9 jar
- Vanilla: `powershell -File scripts\rebuild_all.ps1`
- Lunar: `powershell -File scripts\rebuild_lunar.ps1`

Both Vanilla and Lunar builds are verified by the GitHub Actions workflow.
