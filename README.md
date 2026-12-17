# IRONBOUND: Echoes of the Last Forge

IRONBOUND is a single-player 2.5D action RPG set in Valdren, a ruined industrial kingdom. It combines belt-scrolling exploration and pixel art with dark fantasy, steampunk machinery, and Gothic architecture.

After the Night of Fallen Embers, a smith with no memory wakes among the wreckage. Ashen Camp needs a fragment of the Ember Core to keep its forge alive. The search leads through a forgotten dungeon and into the remains of the machines that once kept Valdren running.

![Smith at Ashen Camp in the current desktop build](docs/images/ashen-camp.png)

## Current build

- Explore Ashen Camp and the dungeon entrance as the Smith Engineer. Speak with the master blacksmith to take the first quest and unlock the gate.
- Move along two axes, dodge using stamina, and navigate around props and obstacles. The exploration interface uses Vietnamese text.
- Fight the cellar rats at the dungeon entrance. Smith can swing, charge a heavy strike, guard, parry and follow up with a counter.
- Play from the Dark Forge main menu. New Game starts the campaign, Settings controls audio for the current session, and Exit closes the desktop client. Continue becomes available when campaign saves are implemented.

The campaign is in development. The roadmap covers four playable heroes, six weapon families, five chapters, RPG progression, forging, and checkpoints.

## Technology and architecture

| Path | Responsibility |
| --- | --- |
| `frontend/core` | Shared Java/libGDX client with fixed-step gameplay, scene simulation and rendering |
| `frontend/html` | GWT/WebGL launcher and standalone static web build |
| `frontend/lwjgl3` | LWJGL3 desktop launcher and distribution |
| `frontend/assets` | Processed runtime assets included in both clients |
| `frontend/art-source` | R4 source art and design manifests. Archive copies and the earlier reference import are kept locally |
| `backend`, `database` | Spring Boot and H2/MySQL experiments. Standalone gameplay runs independently |
| `tools` | Asset audit/import and desktop smoke test |

## Prerequisites

- JDK 26.0.1 for the tested build environment. The shared client targets Java 8 bytecode for Web compatibility.
- A WebGL-capable browser for the web client.
- The repository includes Gradle Wrapper 9.4.1. The first build downloads Gradle and project dependencies.
- Node.js is needed only for the optional React shell build (`:html:dist`).

## Run on Windows

Clone the repository and run commands from its root. On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`.

### Desktop

```powershell
.\gradlew.bat :lwjgl3:run
```

To build a desktop distribution, run `.\gradlew.bat :lwjgl3:installDist` and launch `frontend\lwjgl3\build\install\lwjgl3\bin\lwjgl3.bat`.

### Developer Mode

Windows Desktop can opt in from the same launcher with `.\gradlew.bat :lwjgl3:run --args="--developer"` or by passing `--developer` to the installed script. Press **F2** from that menu to open the three-wave combat test room.

### Web

```powershell
.\gradlew.bat :html:standalone
$webRoot = (Resolve-Path frontend/html/build/standalone).Path
java -m jdk.httpserver -b 127.0.0.1 -p 8091 -d $webRoot
```

Open [localhost:8091](http://localhost:8091).

## Controls

| Input | Action |
| --- | --- |
| Enter / left click | Activate a menu choice. Select New Game to explore Ashen Camp |
| WASD / arrow keys | Move |
| E | Speak with the master blacksmith or pass through a gate |
| Space | Dodge |
| F2 | Open the combat test room from the Developer Mode menu |
| Left click / F | Attack in the dungeon entrance or combat test room. After a parry, use F to counter |
| Hold and release R / right mouse | Charge and release a heavy strike in the dungeon entrance |
| Shift | Guard in the dungeon entrance. Time the start of a guard to parry |
| Esc | Return to the main menu |

## Development status

The [roadmap](docs/ROADMAP.md) describes the remaining single-player stages. See [progress](docs/PROGRESS.md), [testing](docs/TESTING.md), [architecture](docs/ARCHITECTURE.md), [asset audit](docs/ASSET_AUDIT.md), and [contributor instructions](AGENTS.md).
