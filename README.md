# LFDmg · Looking For Damage

LFDmg is a client-side Fabric mod for organizing equipment candidates in Hypixel SkyBlock. Alpha 4 targets **Minecraft Java Edition 26.3**. The damage recommendation engine and personal DPS meter are on hold. LFDmg is an independent project and has no confirmed approval from Hypixel.

## Install and use

1. Install Minecraft Java Edition 26.3, Java 25, Fabric Loader 0.20.1, and Fabric API 0.170.0+26.3.
2. Build the mod using the commands below. Put `build/LFDmg-0.1.0-alpha.4-mc26.3.jar` and Fabric API into the instance's `mods` directory. Remove any earlier LFDmg JAR from that instance.
3. In a world, run `/lfdmg` and choose **Select Item**. Click an inventory or hotbar slot to add the item to the panel on the right. Click either the original slot or the selected item to remove it. Hover over either slot to see the game tooltip.
4. Use the top-left arrow to return to the main menu. X or Esc closes the mod screen. Reopening it in the same world restores your previous screen and valid selections. Actual inventory slots and equipped items stay in place.

## Build and verify

Use JDK 25 and Python 3.10 or newer. Set `JAVA_HOME` to the JDK directory if Java 25 is not on your PATH.

```sh
python3 build.py
python3 tools/smoke.py
```

The build verifies dependency checksums, compiles the mod and runs the regression suite and mock backend checks. The Linux smoke test loads the mod with Fabric and exercises a button callback without launching a game window. The same commands run in CI. [CI workflow](.github/workflows/ci.yml)

## Hypixel API and privacy

Item selection reads the local inventory. A separately hosted backend is prepared for explicit, authenticated self-profile lookups with a four-hour cache. The client does not expose a lookup UI yet. Keep real keys in backend environment variables or a Secret Manager. Develop and test with official documentation and fictional data. Keep live responses, cached responses and credentials outside AI tools, MCP, version control and release artifacts. [.env.example](.env.example) · [Hypixel API policy](https://developer.hypixel.net/policies)

## Project documentation

- Contribution and review workflow. [CONTRIBUTING.md](CONTRIBUTING.md)
- Architecture and backend deployment boundaries. [ARCHITECTURE.md](ARCHITECTURE.md)
- Current priorities and handoff. [TODO.md](TODO.md) · [HANDOFF.md](HANDOFF.md)
- Mechanics research and coverage. [DESIGN.md](DESIGN.md) · [Coverage matrix](data/coverage.csv)
- Security and change history. [SECURITY.md](SECURITY.md) · [CHANGELOG.md](CHANGELOG.md)

The repository owner will choose the LFDmg project license. Existing third-party notices apply to their respective material. [NEU notice](data/NEU-LICENSE)
