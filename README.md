# Fence Counter

Fence Counter is a client-side Fabric mod for Minecraft 26.3. It displays live animal counts on the player-facing side of nearby fenced enclosures. Adjacent pens are counted separately, and the panel distinguishes adults from young animals.

The mod includes icons for the 34 vanilla animal types it counts. Mod Menu lets you customize the panel's layout, appearance, and top-edge height in block-pixel increments. Diorama is not required.

## Requirements

- Minecraft 26.3 and Java 25
- Fabric Loader 0.20.1 or later and Fabric API 0.170.0 or later
- Cloth Config 26.3.172 or later
- Mod Menu 21.0.3 or later for the settings screen

## Build and Test

The current Windows PowerShell build script uses a local Modrinth installation. It expects the `ModrinthApp` directory next to the project directory, Minecraft `26.3-0.20.1` in the launcher cache, and Fabric API `0.170.0+26.3`, Cloth Config `26.3.172`, and Mod Menu `21.0.3` in the `How_s Vanilla+ (1)` profile. These dependencies are not included in the repository.

```powershell
.\build.ps1 -Jdk 'C:\path\to\jdk-25'
```

The script runs the enclosure and icon tests and writes the mod JAR to `build/`. Add `-Install` to install it in the specified local profile.