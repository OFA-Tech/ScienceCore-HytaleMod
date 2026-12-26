# Platforms

`infrastructure/platforms/` contains one translation module per external system:

```
platforms/
└── hytale/           required host: Hytale ↔ our ports
```

A platform contains translations only, never feature logic.

## The Hytale platform

`HytalePlatform` implements the `Platform` port. `bind(...)` provides every port, and
`connect(...)` starts translating Hytale events.

| Port | Translator | Hytale API used |
|---|---|---|
| `CommandRegistrar` | `command/HytaleCommandRegistrar`, `SpecCommand` | `AbstractCommand`, `ArgTypes`, `requirePermission`, `requireNoPermission` |
| events | `event/HytaleGameEvents` | `PlayerReadyEvent` → `PlayerJoined`, `PlayerDisconnectEvent` → `PlayerLeft`, `AddWorldEvent` → `WorldAdded` |
| `Players`, `Messenger`, `Permissions` | `player/` | `Universe`, `PlayerRef`, `PermissionsModule` |
| `Scheduler` | `world/HytaleScheduler` | `TaskRegistry` |
| `Worlds` | `world/HytaleWorlds` | `Universe` |
| `Claims` | `controlcore/ControlCoreClaims` | none; ControlCore's `ClaimsApi` |
| `ModLookup` | `mods/HytaleModLookup` | `PluginManager`, `PluginIdentifier` |
| `Log` | `log/HytaleLog` | `HytaleLogger` |
| `PlayerData` | `infrastructure/persistence/JsonPlayerDataStore` | none; `players.json` in the plugin data folder |
| `GameItems` | `materials/HytaleGameItems`, `HytaleMaterialIds` | the item assets and their tags |
| `Bodies` | `player/HytaleBodies`, `HytaleHealing`, `HytaleContainers` | `EntityStatMap`, `DamageSystems`, `EffectControllerComponent`, `DeathComponent`, `InventoryComponent`, `InventoryChangeEvent`, `ItemComponent`, `ItemContainerBlock` |
| `DoseStore` | `controlcore/ControlCoreDoses` | none; ControlCore's player data |
| `DoseLine` | `controlcore/ControlCoreDoseLine`, `player/HytaleDoseLine` | `CustomUIHud`, `HudManager` |
| `RadiationSettings` | `controlcore/ControlCoreRadiationSettings` | none; ControlCore's `SettingsApi` |
| `RadiationAnswers` | `controlcore/ControlCoreRadiationAnswers` | none; ControlCore's links to other mods |
| `ChangeHistory` | `controlcore/ControlCoreHistory` | none; ControlCore's `HistoryApi` |
| `MaterialFile` | `infrastructure/persistence/GsonMaterialFile` | none; `materials.json`, kept by ControlCore's `SavesApi` |
| `Translations` | `i18n/HytaleTranslations`, `infrastructure/i18n/BundledTranslations` | `I18nModule`, for names that are not ours, such as items; our language files in the jar come first |
| `Clock` | `infrastructure/system/SystemClock` | none |

`bind` also passes on three parts of ControlCore's API as they are: `ClashesApi`, `SavesApi` and `HubPagesApi`.
ControlCore is required, so it needs no `ModPlatform`.

`PlayerData`, `MaterialFile`, `BundledTranslations` and `Clock` are not Hytale code, but `HytalePlatform.bind`
creates them because it binds every port and knows the data folder.

### Updating Hytale

1. Bump `hytale_version`, `server_version` and `manifestServerVersion` in `gradle.properties`.
2. Run `./gradlew updatePluginManifest build`.
3. Compile errors can only appear in `platforms/`, its tests and `Main`. Fix them there.
4. Compare `HytaleMaterialIds` with the item and liquid ids of the new version. Its test reads them from
   `hytale-0.8.3-ids.txt`, a list of names saved from Hytale 0.8.3, so it does not notice new ones by itself.
5. Run `./gradlew runServer` and check the log line `Set up on Hytale`.

### Adding a Hytale capability

Example: a feature needs to know when a block breaks.

1. Add a domain event, `domain/event/BlockBroken(PlayerInfo player, String blockType)`.
2. Translate it in `HytaleGameEvents.register()`. Listen to the Hytale event, convert it to plain
   values, and `publisher.publish(new BlockBroken(...))`.
3. Write a `ModEventHandler<BlockBroken>` in `application/`.

For a new kind of action (teleport, give item, ...), add a port interface in `domain/ports/game/`,
implement it in `platforms/hytale/`, and bind it in `HytalePlatform.bind`.

## Integrating another mod

ScienceCore integrates no other mod yet, so it has no `ModPlatform` and no port for one. Only the tests have some, in
`TestModPlatforms`. This is how to add one.

Ports for other mods are named after the capability, never after the mod. The one in the tests is `Shout`: a feature
asks `Capabilities.find(Shout.class)` and does not care which mod provides it.

### Steps

1. **Port.** Add the capability interface in a new package `domain/ports/capability/`, and name it in the package map of
   [architecture.md](architecture.md).
2. **Folder.** Create `platforms/<mod>/` with:
   - a descriptor `<Mod>Platform implements ModPlatform`, annotated `@AutoService(ModPlatform.class)`;
     `modId()` returns the mod's `"Group:Name"`. The descriptor must not use the mod's classes;
   - a package-private bridge class with a static `bind(CapabilityBinder)`, called by the descriptor;
   - adapters that implement our port using the mod's API (inbound), and optionally adapters that
     expose our API inside the mod (outbound).
3. **Gradle.**

   ```kotlin
   repositories { maven("https://repo.example.com/releases") } // if hytale-tools doesn't add it
   dependencies {
       compileOnly("com.example:their-mod-api:1.2.3")         // never shipped in our jar
       vineImplementation("com.example:their-mod:1.2.3")      // loaded by runServer for testing
   }
   ```

   Use `vineImplementation`, not `vineMod`, for a mod whose classes our code calls: `runServer`
   loads this mod from the class path, while `vineMod` jars get their own plugin class loader, so our
   code would hit `ClassNotFoundException`. `vineImplementation` stages the jar in `run/mods` and on
   the shared class path, and still does not bundle it. On a real server both jars sit in `mods/`.

   hytale-tools already adds the Hytale, hytalemodding, hytale-mods, HelpChat, CurseMaven,
   AzureDoom, Modtale and Modifold repositories.
4. **Manifest.** Add the mod to `manifest_opt_dependencies` (`Group:Name=*`) so it loads before us,
   then run `./gradlew updatePluginManifest`.
5. **Rule.** Add an ArchUnit rule that allows the mod's package only in its own platform folder.

### How it stays safe

- The descriptor is always loaded. `bind` only runs if `ModLookup` reports the mod as loaded.
- The bridge and adapters are loaded lazily inside `bind`. A missing or incompatible mod throws
  `NoClassDefFoundError` / `LinkageError`, which the runtime catches. That integration is rolled back
  and logged, and the rest of the mod keeps working.
- Capabilities are only bound in `start()`, after other mods finished their `setup()`.

### Example

The platform of the tests, which `ModRuntimeTest` runs:

```java
/** A capability only the working test mod offers. */
public interface Shout {
    String of(String text);
}

@AutoService(ModPlatform.class)
public static final class Working implements ModPlatform {
    @Override public String modId() { return "Test:Working"; }
    @Override public void bind(CapabilityBinder binder) { binder.provide(Shout.class, () -> text -> text + "!"); }
}
```

It has no bridge, because there is no real mod behind it. With one, `bind` only calls the bridge class, and the bridge
calls `binder.provide` with an adapter that uses the mod's API. `TestModPlatforms.Broken` shows the other case: its
`bind` fails like a mod whose API is missing, and the rest of ScienceCore keeps working.
