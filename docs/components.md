# Components

A component is a class the runtime finds and wires for you. Write the class, annotate it with
`@AutoService(<interface>.class)` and give it one public constructor listing what it needs.

| Interface | What it is | Registered |
|---|---|---|
| `ModCommand` | a chat command: `spec()` + `execute(ctx)` | `setup()` |
| `ModEventHandler<E>` | reacts to one event type | `setup()` |
| `FeatureModule` | a feature with `setup` / `start` / `shutdown` hooks | `setup()`, started in `start()` |
| `ModTask` | delayed or repeating work | scheduled in `start()` |
| `ModPlatform` | descriptor of another mod (see [platforms.md](platforms.md)) | bound in `start()` |

All of them live in `application/<feature>/` except `ModPlatform`, which lives in
`infrastructure/platforms/<mod>/`.

## Injection

Constructor parameters are resolved by type:

- **Ports** (`Players`, `Messenger`, `Permissions`, `Scheduler`, `PlayerData`,
  `CommandRegistrar`, `ModLookup`, `GameItems`, `ChangeHistory`, `MaterialFile`, `Translations`, `Clock`, `Log`,
  `Bodies`, `Worlds`, `DoseStore`, `DoseLine`, `RadiationSettings`, `RadiationAnswers`, `Claims`), bound by the platform.
- **ControlCore**: `ClashesApi`, `SavesApi` and `HubPagesApi`, bound by the platform too.
- **Runtime objects**: `EventPublisher`, `ScienceCoreEvents`, `Capabilities`, `ModuleContext`.
- **Your own classes**, created once and shared, for example a feature's service.
- **Interfaces with one `@AutoService` provider**, for example `ScienceCoreApi` →
  `ScienceCoreApiService`.

Generic parameters (`Optional<X>`, `List<X>`) are not supported. Ask `Capabilities` for optional
things instead.

## Commands

```java
@AutoService(ModCommand.class)
public final class MaterialResetCommand implements ModCommand {

    private final MaterialService materials;
    private final Texts texts;

    public MaterialResetCommand(MaterialService materials, Texts texts) { ... }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-material-reset")
                .description("sciencecore.commands.sc-material-reset.desc") // a key in the language files
                .arg("id", ArgType.STRING, "The material's id, for example sciencecore:iron")
                .arg("value", ArgType.STRING, "The kind of value, for example sciencecore:density");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        return materials
                .resetValue(context.string("id"), context.string("value"), context.sender().player().map(PlayerInfo::id))
                .map(done -> Reply.of(...));
    }
}
```

- Names start with `sc-`, and every command has a control on a screen, listed in [commands.md](commands.md).
- Argument types: `STRING`, `GREEDY_STRING`, `INTEGER`, `DECIMAL`, `BOOLEAN`, `PLAYER`.
- Without `.permission(...)` everyone can run the command. `.requirePlayer()` rejects the console.
- Return `Result.failure(Error.notFound(...))` and the player gets its message in red. Give it a `Text.key(...)`, so
  that it is in their language.
- Exceptions are caught, logged, and answered with a generic message.

## Event handlers

ScienceCore has none of its own yet; its modules subscribe through `ModuleContext.events()`. A handler looks like
this (`SayBye` is only an example):

```java
@SuppressWarnings("rawtypes") // AutoService cannot name generic interfaces exactly
@AutoService(ModEventHandler.class)
public final class SayBye implements ModEventHandler<PlayerLeft> {
    public SayBye(Messenger messenger) { ... }
    @Override public Class<PlayerLeft> eventType() { return PlayerLeft.class; }
    @Override public void handle(PlayerLeft event) { ... }
}
```

Events available today: `PlayerJoined`, `PlayerLeft`, `WorldAdded`, `MaterialChanged`, `RadiationStageChanged`,
`RadiationDoseStarted`, `RadiationDoseEnded`, `RadiationCleared`, `RadiationTreated`. To get a new Hytale event, translate it in
`platforms/hytale/event/HytaleGameEvents` (see [platforms.md](platforms.md)).

## Feature modules

```java
@AutoService(FeatureModule.class)
public final class MaterialsHubPage implements FeatureModule {
    public MaterialsHubPage(HubPagesApi pages, MaterialService materials, Texts texts) { ... }
    @Override public void setup(ModuleContext context) {
        context.events().subscribe(PlayerLeft.class, left -> open.remove(left.player().id()));
        page = pages.register("sciencecore", 0, ...);
    }
    @Override public void shutdown() { page.close(); }
}
```

ScienceCore has four modules. `MaterialsHubPage` and `RadiationHubPage` put their pages in ControlCore's hub,
`MaterialUndo` undoes changes to materials from ControlCore's History, and `RadiationModule` gives every player their turn
of radiation each second. Every hook is optional, `isEnabled` and `start`
too.

Use a module when a feature needs lifecycle hooks or depends on another mod's capability (only
available from `start()` on).

## Tasks

```java
@AutoService(ModTask.class)
public final class PlayerDataFlushTask implements ModTask {
    public PlayerDataFlushTask(PlayerData playerData) { ... }
    @Override public TaskSchedule schedule() { return TaskSchedule.every(Duration.ofMinutes(5)); }
    @Override public void run() { playerData.flush(); }
    @Override public boolean runOnShutdown() { return true; }
}
```

ScienceCore has two tasks: this one, and `PlacedSourcesTask`, which every 5 seconds forgets the radiation sources of worlds
and mods that are gone.

Tasks run off the world thread. Do not touch world or entity state directly from a task.

## Testing

Build the class with fakes from `src/test/java/.../fakes`, or run the whole runtime with
`FakePlatform` as `ModRuntimeTest` does. No server is needed.
