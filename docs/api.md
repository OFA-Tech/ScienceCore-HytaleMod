# Public API

Other mods use this mod through the interfaces in `net.ofatech.sciencecore.api`. The services
implement them directly; there are no copies or adapters. Signatures use plain Java and `domain`
types (`Result`, `Error`, `PlayerId`, `PlayerInfo`, events), never Hytale types, so the
API survives Hytale updates.

| Type | Purpose |
|---|---|
| `ScienceCoreApi` | entry point: `get()`, `find()`, `apiVersion()`, `events()` |
| `ScienceCoreEvents` | `subscribe(eventType, listener)` returning a closable `Subscription` |

Translated game events (`PlayerJoined`, `PlayerLeft`) are delivered on the events bus.

## Using it from another mod

1. **Repository and dependency** (GitHub Packages needs a token with `read:packages`):

   ```kotlin
   repositories {
       maven {
           url = uri("https://maven.pkg.github.com/OFA-Tech/ScienceCore-HytaleMod")
           credentials {
               username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
               password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
           }
       }
   }
   dependencies {
       compileOnly("net.ofatech:sciencecore:0.1.0")
       vineImplementation("net.ofatech:sciencecore:0.1.0") // run it in your dev server (not vineMod: see docs/platforms.md)
   }
   ```

   Until a release is published, run `./gradlew publishToMavenLocal` in this project and use
   `mavenLocal()` in the other mod instead of the GitHub Packages repository. Once releases exist you
   can also download the jar and use `compileOnly(files("libs/ScienceCore-0.1.0.jar"))`.
2. **Manifest.** Use `manifest_dependencies = OFATech:ScienceCore=>=0.1.0`, or
   `manifest_opt_dependencies` if your mod should work without it.
3. **Code.**

   ```java
   @Override
   protected void start() {
       ScienceCoreApi.find().ifPresent(api -> {
           api.events().subscribe(PlayerJoined.class, event -> onJoin(event.player()));
       });
   }
   ```

   `get()` throws if the mod is not loaded or not set up yet; `find()` returns empty instead. With an
   optional dependency, keep calls to our classes in a separate class that you only touch after
   `PluginManager.get().getPlugin(PluginIdentifier.fromString("OFATech:ScienceCore"))` is non-null.

## Rules for maintainers

- Only interfaces and the provider live in `api`. Add a method to the interface and implement it in
  the service; never copy models.
- Everything public in `api` (and the `domain` types it exposes) has Javadoc.
- Semantic versioning on `ScienceCoreApi.VERSION` and the mod version. Removing or changing a method is
  a major version bump; adding one is minor.
- The API is published at the end of `setup()` and withdrawn at the start of `shutdown()`.

## Publishing

`maven-publish` publishes `net.ofatech:sciencecore` (the plugin jar plus sources and javadoc). The
artifact id is `mod_id` in lower case, the repository is `github_repository` in `gradle.properties`.

Pushing a `vX.Y.Z` tag runs `.github/workflows/release.yml`, which publishes to GitHub Packages and
attaches the mod jar to a GitHub Release (see "Releasing" in the README).

## Materials

```java
MaterialsApi materials = ScienceCoreApi.get().materials();
materials.value("sciencecore:iron", "sciencecore:density").ifPresent(value -> use(value.low()));
materials.addItem("mymod", 0, "MyMod_Iron_Dust", "sciencecore:iron", "dust");
```

An unknown value is an empty `Optional`, never 0. When you act because a player asked, use
`materials.actingFor(player)`: only players with ScienceCore's `admin` permission may change anything.

## Calculations

```java
Calculations science = ScienceCoreApi.get().calculations(); // or Calculations.get(), without a server
double kelvin = science.heat().sunlitTemperature(1361);
double celsius = Unit.CELSIUS.fromSi(kelvin);
GasShare oxygen = science.gas().share(Map.of("N2", 0.7), "O2"); // not listed: from 0 to 0.3, not 0
```

Everything is in SI units: kelvin, pascal, joule, watt, metre, kilogram, second, radians. `Unit` converts others and
`Constants` has the constants of nature. Each formula names its source in its javadoc.

Impossible input, such as a temperature below 0 K or no mass, throws a `DomainException` that names the value. When you
do not know a value, skip the calculation; never pass 0 for it.
