# ScienceCore

A Hytale library of materials and real-world science for other mods. Built on
[ControlCore](https://github.com/OFA-Tech/ControlCore-HytaleMod) and following its architecture.

**Status: early development, not released.** It has the materials that all mods share: 118 elements, 7 isotopes
and 56 more materials with their values, items and liquids, in the API, on a page in ControlCore's hub and as
`/sc-material` commands. It also has science calculations for other mods: units, heat, gases, gravity, orbits, light
and radiation. Radioactive items and blocks give players a dose that can make them sick and kill, with a page, settings and
`/sc-dose` commands. The medicine is in TechnicalCore.

- Hytale server **0.8.3** (`>=0.8.0 <0.9.0`), Java 25, Gradle 9.8.1 and
  [`com.azuredoom.hytale-tools`](https://github.com/AzureDoom/Hytale-Gradle-Plugin)
- Needs ControlCore 0.29.0 or newer on the server

## Building

The build takes the released ControlCore (`controlcore_version` in `gradle.properties`) from GitHub Packages, which asks for
a login even to read a public package. Set the environment variables `GITHUB_ACTOR` to your GitHub name and `GITHUB_TOKEN` to
a token with the `read:packages` right.

```bash
./gradlew build -Pstrict         # what CI runs: compile, test, architecture rules, warnings as errors
./gradlew runServer              # local dev server with ControlCore and ScienceCore
./gradlew setupHytaleDev         # decompiled server sources and assets for your IDE
./gradlew updatePluginManifest   # regenerate src/main/resources/manifest.json from gradle.properties
./gradlew spotlessApply          # format the code
```

First run:

1. `runServer` asks you to sign in to Hytale (device code in the console) to download the server
   assets once; they are cached in `~/.gradle/caches/hytale-assets/`. To use the assets of your
   installed game instead, pass `-PhytaleHomeOverride=<path to Assets.zip>` (on Windows:
   `%APPDATA%\Hytale\install\release\package\game\latest\Assets.zip`).
2. In the server console, run `/auth login browser` so game clients can join. Credentials are saved.
3. Join `localhost` with the game client.

## Layout

```
src/main/java/net/ofatech/sciencecore/
├── Main.java            entry point Hytale loads; only delegates to ModRuntime
├── api/                 what other mods use (interfaces)
├── domain/              models, Result/Error, events, the calculations and ports (interfaces for everything external)
├── application/         features: materials and radiation with their pages and commands, texts, tasks; the runtime
└── infrastructure/
    ├── system/          JDK implementations (clock)
    ├── i18n/            the language files
    ├── persistence/     storage (materials and player data as JSON)
    └── platforms/
        └── hytale/      Hytale ↔ our ports (the only place that knows Hytale)
```

## Documentation

| Document | Contents |
|---|---|
| [docs/architecture.md](docs/architecture.md) | Layers, rules, lifecycle, why |
| [docs/components.md](docs/components.md) | Commands, event handlers, modules, tasks, injection |
| [docs/platforms.md](docs/platforms.md) | Translating new Hytale features; integrating another mod |
| [docs/commands.md](docs/commands.md) | Every command and the screen that does the same |
| [docs/in-game-checks.md](docs/in-game-checks.md) | What still has to be seen in the game |
| [wiki/](wiki/Home.md) | The public wiki; `.github/workflows/wiki.yml` publishes it |
| [docs/api.md](docs/api.md) | Using ScienceCore's API from another mod; publishing |

## Releasing

1. Set `version` in `gradle.properties` and run `./gradlew updatePluginManifest`.
2. Rename `## Unreleased` in `CHANGELOG.md` to `## X.Y.Z - <date>`; it becomes the release notes.
3. Push the tag `vX.Y.Z`.

`.github/workflows/release.yml` checks that the tag matches the version, builds with `-Pstrict`,
publishes the jar, sources and javadoc to GitHub Packages, and attaches the mod jar to a GitHub
Release. Versions below 1.0.0 are marked as pre-releases.

## License

MIT, see [LICENSE](LICENSE). The values of the materials come from the sources in [NOTICE](NOTICE).
