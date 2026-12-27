# Architecture

Goal: your features never import Hytale or another mod, except the API of ControlCore, which is
always there. Everything else external is reached through an interface (a *port*) in `domain`, implemented in
`infrastructure`: by a *translation module* in `platforms/<system>/` for Hytale and other mods. A Hytale update means fixing `platforms/hytale/`; a change in
another mod means fixing `platforms/<thatmod>/`. Features, the API and their tests stay untouched.

## Layers

```
api             what other mods call       interfaces, implemented directly by application classes
application     our features               commands, handlers, modules, tasks; the runtime
domain          our vocabulary             models, Result/Error, events, calculations, ports
infrastructure  implementations of ports
  ├── system          JDK
  ├── i18n            language files
  ├── persistence     storage
  └── platforms/
      ├── hytale/     Hytale (required host)
      └── <mod>/      another mod (optional)
```

| Package | May depend on |
|---|---|
| `domain` | JDK, `controlcore.domain` |
| `api` | `domain`, `controlcore.domain` |
| `application` | `domain`, `api`, `controlcore.api`, `controlcore.domain`, AutoService annotations |
| `infrastructure.system`, `.persistence` | `domain`, Gson |
| `infrastructure.i18n` | `domain` |
| `infrastructure.platforms.hytale` | everything, `com.hypixel..` |
| `infrastructure.platforms.<mod>` | everything, `com.hypixel..`, that mod's packages |
| `Main` | `JavaPlugin`, `ModRuntime`, `HytalePlatform` |

## Package map

```
net/ofatech/sciencecore/
├── Main.java                          plugin entry point (manifest "Main"), delegates to ModRuntime
├── api/                               MaterialsApi, RadiationApi, ScienceCoreApi, ScienceCoreApiProvider,
│                                      ScienceCoreEvents;
│                                      offered by other mods: PlaceRadiation, RadiationSuit, RadiationRating,
│                                      RadiationGuard, RadiationNote
├── domain/
│   ├── result/                        Result, Error, ErrorType
│   ├── model/                         Ids, PlayerId, PlayerInfo; material/ Material, MaterialForm,
│   │                                  MaterialValue, ValueKind; radiation/ Dose, Emission, Rules, Stage,
│   │                                  WholeHits, BlockSpot, BlockLine, Shield, Healing, HealingWatch,
│   │                                  SourcesHurt
│   ├── event/                         DomainEvent, Subscription, MaterialChanged, PlayerJoined,
│   │                                  PlayerLeft, WorldAdded, RadiationStageChanged, RadiationCleared,
│   │                                  RadiationDoseStarted, RadiationDoseEnded, RadiationTreated
│   ├── guard/                         Guard, DomainException
│   ├── science/                       Calculations: Heat, Gas, Gravity, Orbits, Light, Radiation, Sound, Acidity, Fluids,
│   │                                  Motion, Force, Energy, Turning, Relativity, Swinging, Waves, Electricity, Magnetism;
│   │                                  Constants, GasShare, HytaleScale, Unit
│   └── ports/
│       ├── platform/                  Platform, PortBinder, ModPlatform, CapabilityBinder, Capabilities
│       ├── game/                      Players, Messenger, Permissions, Scheduler, PlayerData,
│       │                              GameItems, ChangeHistory, Bodies, DoseStore, DoseLine, Worlds
│       ├── config/                    MaterialFile, RadiationSettings
│       ├── command/                   CommandSpec, ArgSpec, ArgType, CommandContext, CommandSender,
│       │                              CommandHandler, CommandRegistrar, Reply
│       ├── event/                     EventPublisher
│       ├── mods/                      ModLookup, RadiationAnswers, Claims
│       └── system/                    Clock, Log, Translations
├── application/
│   ├── component/                     ModCommand, ModEventHandler, FeatureModule, ModTask,
│   │                                  TaskSchedule, ModuleContext
│   ├── runtime/                       ModRuntime, ComponentIndex, Injector, CapabilityRegistry,
│   │                                  ScienceCoreApiService, MaterialsApiService,
│   │                                  RadiationApiService
│   ├── materials/                     MaterialService, the built-in list, the hub page, the commands
│   ├── radiation/                     RadiationService: each player's dose and what it does; Doses: who
│   │                                  may read and change it; Sources: what materials and items give
│   │                                  off; PlacedSources: the blocks of mods that radiate;
│   │                                  FoundSources: stacks on the ground and in containers, with a
│   │                                  limit per second; Shields: what blocks let
│   │                                  through; Harm: whose sources may hurt a player;
│   │                                  Exposure: what reaches a player, as
│   │                                  Reaching; SourceLog: whose source it was, for the server log;
│   │                                  the hub page, the commands
│   ├── text/                          Texts (each player in their own language)
│   ├── event/                         DomainEventBus
│   └── persistence/                   PlayerDataFlushTask
└── infrastructure/
    ├── system/                        SystemClock
    ├── i18n/                          BundledTranslations
    ├── persistence/                   JsonPlayerDataStore, GsonMaterialFile
    └── platforms/
        └── hytale/                    HytalePlatform + command/ controlcore/ event/ log/ mapping/
                                       materials/ mods/ player/ world/
```

Tests mirror this under `src/test/java/...`, plus `architecture/` (ArchUnit) and `fakes/` (in-memory
ports and `FakePlatform`).

## Rules

Checked by `src/test/java/.../architecture/ArchitectureTest.java` on every `./gradlew build`. One
source set holds all code, so these tests are the only thing that stops a stray import. Keep them
green and run CI on every pull request.

1. `domain` depends only on the JDK and ControlCore's `domain`.
2. `api` depends only on `domain` and ControlCore's `domain`.
3. `application` depends only on `domain`, `api` and ControlCore's `api` and `domain`.
4. `infrastructure.system` and `.persistence` depend only on `domain` (and Gson).
5. `com.hypixel..` is used only in `infrastructure.platforms..` and `Main`.
6. A mod's packages are used only in its own `infrastructure.platforms.<mod>` folder. There is no such folder yet;
   the first one brings its own test (see [platforms.md](platforms.md)).
7. Nothing outside `platforms` depends on `platforms`, except `Main`.
8. `ModPlatform` descriptors use only the JDK and our classes, so they load even when the mod is
   absent. Foreign code is reached through a bridge class after the presence check; linkage errors
   are caught and logged and only that integration stays off.
9. `Main` only extends `JavaPlugin` and delegates to `ModRuntime`.
10. Every concrete `ModCommand`, `ModEventHandler`, `FeatureModule`, `ModTask` and `ModPlatform` has
    `@AutoService(<interface>)` and exactly one public constructor. Without the annotation a class
    would silently never register.
11. Expected failures are returned as `Result`, never thrown. Errors carry a stable code such as
    `Materials.Unknown`. This rule is checked in review, not by `ArchitectureTest`.
12. Classes are `final` (or records/enums/interfaces); no mutable static state. The single exception
    is the `ScienceCoreApiProvider` holder, which uses a `final AtomicReference`.

**Allowed exception.** Code that must run every tick on the world thread (ECS systems, packet
handlers) may live in `platforms/hytale/` and call our services. List each one here:

- `player/HytaleBodies`: gives each player a turn every second, and hears when a player's inventory changes or a player is
  back from death
- `player/HytaleHealing`: compares health before and after the systems in which items and effects heal.
  `player/HealingWatches` keeps one watch per player and stays off if a part of it could not be added

## Lifecycle

```
Main(init)  → new ModRuntime(new HytalePlatform(this), classLoader)
setup()     → platform binds ports; event bus created
              → every ModCommand registered, every ModEventHandler subscribed
              → every enabled FeatureModule.setup(ctx)
              → Hytale events connected; ScienceCoreApi published
start()     → each ModPlatform whose mod is loaded binds its capabilities (isolated)
              → FeatureModule.start(ctx)
              → every ModTask scheduled
shutdown()  → API withdrawn, tasks cancelled (runOnShutdown tasks run once), modules shut down,
              mod platforms released, subscriptions closed
```

If any component cannot be built, `setup()` logs every failure with its dependency path and fails,
so Hytale marks the plugin as failed instead of running half-configured.

## Discovery and injection

- `@AutoService` (Google AutoService) writes `META-INF/services/<interface>` at compile time.
- `ComponentIndex` reads those files and loads the listed classes without instantiating them. It
  ignores entries from other mods sharing the class path, by checking that the class was defined by
  our class loader. It reads the files itself rather than using `ServiceLoader`, because
  `ServiceLoader` insists on a public no-arg constructor.
- `Injector` builds classes through their single public constructor:
  - ports bound by the platform are returned as is;
  - an interface with exactly one `@AutoService` provider resolves to that provider (that is how
    `ScienceCoreApi` resolves to `ScienceCoreApiService`);
  - our concrete classes are created once (singletons).
- `ModRuntimeTest` builds every discovered component against fake ports, so a missing dependency
  fails `./gradlew build`, not the server.

## Errors

`Result<T>` is either `Success(value)` or `Failure(Error)`. `Error(code, message, type)` uses
`ErrorType` (`VALIDATION`, `NOT_FOUND`, `CONFLICT`, `FORBIDDEN`, `UNAVAILABLE`, `FAILURE`). The Hytale
command bridge turns a failure into a red chat message, in the player's language when the message has a key. Exceptions are for
programmer errors (`Guard`, `DomainException`).

## Data folder in development

`runServer` links `run/mods/<Group>_<Name>`, which is also the plugin's data folder, to
`src/main/resources`. Runtime files (`players.json`, `materials.json`) therefore appear there while
developing. They are git-ignored and excluded from the jar (`build.gradle.kts`).
