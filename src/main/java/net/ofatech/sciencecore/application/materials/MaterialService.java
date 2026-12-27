package net.ofatech.sciencecore.application.materials;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.ofatech.controlcore.api.AddonTable;
import net.ofatech.controlcore.api.ClashesApi;
import net.ofatech.controlcore.api.Save;
import net.ofatech.controlcore.api.SaveFormat;
import net.ofatech.controlcore.api.SavesApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.event.MaterialChanged;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.MaterialValue.Basis;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.domain.ports.config.MaterialFile;
import net.ofatech.sciencecore.domain.ports.config.MaterialFile.Changes;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;
import net.ofatech.sciencecore.domain.ports.game.GameItems;
import net.ofatech.sciencecore.domain.ports.game.Permissions;
import net.ofatech.sciencecore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.result.Error;
import net.ofatech.sciencecore.domain.result.Result;

/** The shared materials. Events are sent outside the lock, because a listener may change them again. */
public final class MaterialService {

    // Ids cannot hold it, so it can join two of them.
    private static final String SEPARATOR = "/";
    private static final String OURS = "sciencecore";
    // An undo is VALUE or ITEM, what it was before and what it became, with nothing for the default.
    private static final String UNDO_SEPARATOR = "|";
    private static final String VALUE = "value";
    private static final String ITEM = "item";

    /** The tables fold ids, so an item or liquid id is kept as it was written. */
    private record ItemLink(String itemId, String modId, MaterialForm of) {}

    private record LiquidLink(String liquidId, String materialId) {}

    private final AddonTable<Material> materials;
    private final AddonTable<ValueKind> kinds;
    private final AddonTable<MaterialValue> changes;
    private final AddonTable<ItemLink> items;
    private final AddonTable<LiquidLink> liquids;
    private final SavesApi saves;
    private final MaterialFile file;
    private final Permissions permissions;
    private final ChangeHistory history;
    private final EventPublisher publisher;
    private final Log log;

    // Never changed in place, so machines can read it without the lock.
    private volatile Changes server;
    private boolean unreadable;

    public MaterialService(
            ClashesApi clashes,
            SavesApi saves,
            MaterialFile file,
            GameItems game,
            Permissions permissions,
            ChangeHistory history,
            EventPublisher publisher,
            Log log) {
        this.materials = clashes.table("sciencecore:materials", Text.key("sciencecore.materials.table", "Materials"));
        this.kinds = clashes.table(
                "sciencecore:material-kinds",
                Text.key("sciencecore.materials.table_kinds", "Kinds of material values"));
        this.changes = clashes.table(
                "sciencecore:material-values",
                Text.key("sciencecore.materials.table_values", "Changed material values"));
        this.items = clashes.table(
                "sciencecore:material-items",
                Text.key("sciencecore.materials.table_items", "Items and their materials"));
        this.liquids = clashes.table(
                "sciencecore:material-liquids",
                Text.key("sciencecore.materials.table_liquids", "Liquids and their materials"));
        this.saves = saves;
        this.file = file;
        this.permissions = permissions;
        this.history = history;
        this.publisher = publisher;
        this.log = log;
        BuiltInMaterials.kinds().forEach(kind -> kinds.put(OURS, kind.id(), 0, kind));
        BuiltInMaterials.materials().forEach(material -> materials.put(OURS, material.id(), 0, material));
        game.items().forEach((item, of) -> items.put(OURS, item, 0, new ItemLink(item, OURS, of)));
        game.liquids().forEach((liquid, material) -> liquids.put(OURS, liquid, 0, new LiquidLink(liquid, material)));
        game.markWith(this::ofItem);
    }

    public Subscription add(String modId, int priority, Material material) {
        Guard.notNull(material, "material");
        return announced(material.id(), materials.put(modId, material.id(), priority, material)::close);
    }

    public Subscription addKind(String modId, int priority, ValueKind kind) {
        return kinds.put(modId, Guard.notNull(kind, "kind").id(), priority, kind)::close;
    }

    public Subscription changeValue(String modId, int priority, String materialId, String kindId, MaterialValue value) {
        String material = Ids.of(materialId);
        return announced(material, changes.put(modId, target(material, Ids.of(kindId)), priority, value)::close);
    }

    private Subscription announced(String materialId, Subscription added) {
        publisher.publish(new MaterialChanged(materialId));
        return () -> {
            added.close();
            publisher.publish(new MaterialChanged(materialId));
        };
    }

    public Subscription addItem(String modId, int priority, String itemId, String materialId, String form) {
        MaterialForm of = new MaterialForm(materialId, form);
        String item = Guard.notBlank(itemId, "itemId").strip();
        String mod = Guard.notBlank(modId, "modId").strip().toLowerCase(Locale.ROOT);
        return linked(
                () -> ofItem(item).map(MaterialForm::materialId),
                () -> items.put(mod, item, priority, new ItemLink(item, mod, of))::close);
    }

    public Subscription addLiquid(String modId, int priority, String liquidId, String materialId) {
        String material = Ids.of(materialId);
        String liquid = Guard.notBlank(liquidId, "liquidId").strip();
        return linked(
                () -> ofLiquid(liquid),
                () -> liquids.put(modId, liquid, priority, new LiquidLink(liquid, material))::close);
    }

    /** Taking an item or a liquid over changes two materials: the one that loses it and the one that gets it. */
    private Subscription linked(Supplier<Optional<String>> material, Supplier<Subscription> link) {
        Optional<String> before = material.get();
        Subscription added = link.get();
        announce(before, material.get());
        return () -> {
            Optional<String> until = material.get();
            added.close();
            announce(until, material.get());
        };
    }

    private void announce(Optional<String> before, Optional<String> now) {
        Stream.concat(before.stream(), now.stream())
                .distinct()
                .forEach(material -> publisher.publish(new MaterialChanged(material)));
    }

    public Optional<MaterialForm> ofItem(String itemId) {
        return items.find(itemId).map(ItemLink::of);
    }

    public Optional<String> ofLiquid(String liquidId) {
        return liquids.find(liquidId).map(LiquidLink::materialId);
    }

    /** The game's own items first, then by mod id: the order in which machines choose one. */
    public List<String> items(String materialId, String form) {
        return form(materialId, form).stream()
                .flatMap(wanted ->
                        items.all().values().stream().filter(link -> link.of().equals(wanted)))
                .sorted(Comparator.comparing((ItemLink link) -> !link.modId().equals(OURS))
                        .thenComparing(ItemLink::modId)
                        .thenComparing(ItemLink::itemId))
                .map(ItemLink::itemId)
                .toList();
    }

    /** Also a form that only an admin's choice still names, so that the choice can be taken back. */
    public List<String> forms(String materialId) {
        return Stream.concat(
                        items.all().values().stream()
                                .filter(link -> link.of().materialId().equals(materialId))
                                .map(link -> link.of().form()),
                        server().items().getOrDefault(materialId, Map.of()).keySet().stream())
                .distinct()
                .sorted()
                .toList();
    }

    public List<String> liquids(String materialId) {
        return liquids.all().values().stream()
                .filter(link -> link.materialId().equals(materialId))
                .map(LiquidLink::liquidId)
                .toList();
    }

    /** What an admin chose, also while that item is not linked. */
    public Optional<String> chosenItem(String materialId, String form) {
        return form(materialId, form)
                .map(of ->
                        server().items().getOrDefault(of.materialId(), Map.of()).get(of.form()));
    }

    public Optional<String> preferredItem(String materialId, String form) {
        List<String> all = items(materialId, form);
        return chosenItem(materialId, form)
                .filter(all::contains)
                .or(() -> all.stream().findFirst());
    }

    private static Optional<MaterialForm> form(String materialId, String form) {
        try {
            return Optional.of(new MaterialForm(materialId, form));
        } catch (DomainException e) {
            return Optional.empty();
        }
    }

    public List<Material> all() {
        Map<String, Map<String, MaterialValue>> changed = new HashMap<>();
        changes.all().forEach((target, value) -> {
            String[] ids = target.split(SEPARATOR);
            changed.computeIfAbsent(ids[0], key -> new HashMap<>()).put(ids[1], value);
        });
        return materials.all().values().stream()
                .map(material -> withChanges(material, changed.getOrDefault(material.id(), Map.of())))
                .toList();
    }

    public Optional<Material> find(String materialId) {
        return id(materialId).flatMap(materials::find).map(material -> {
            Map<String, MaterialValue> changed = new HashMap<>();
            changes.all().forEach((target, value) -> {
                String[] ids = target.split(SEPARATOR);
                if (ids[0].equals(material.id())) {
                    changed.put(ids[1], value);
                }
            });
            return withChanges(material, changed);
        });
    }

    private Material withChanges(Material material, Map<String, MaterialValue> changed) {
        Map<String, MaterialValue> values = new HashMap<>(material.values());
        values.putAll(changed);
        server().values()
                .getOrDefault(material.id(), Map.of())
                .forEach((kind, number) -> values.put(kind, set(number)));
        return new Material(
                material.id(), material.name(), material.type(), material.element(), material.madeOf(), values);
    }

    public List<ValueKind> kinds() {
        return List.copyOf(kinds.all().values());
    }

    public Optional<MaterialValue> value(String materialId, String kindId) {
        Optional<Material> material = id(materialId).flatMap(materials::find);
        Optional<String> kind = id(kindId);
        if (material.isEmpty() || kind.isEmpty()) {
            return Optional.empty();
        }
        String id = material.get().id();
        return Optional.ofNullable(server().values().getOrDefault(id, Map.of()).get(kind.get()))
                .map(MaterialService::set)
                .or(() -> changes.find(target(id, kind.get())))
                .or(() -> Optional.ofNullable(material.get().values().get(kind.get())));
    }

    public Result<Void> setValue(String materialId, String kindId, double number, Optional<PlayerId> who) {
        Optional<Material> material = id(materialId).flatMap(materials::find);
        Optional<ValueKind> kind = id(kindId).flatMap(kinds::find);
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        if (material.isEmpty()) {
            return unknown(materialId);
        }
        if (kind.isEmpty()) {
            return unknownKind(kindId);
        }
        if (!MaterialValue.valid(number)) {
            return Result.failure(Error.validation(
                    "Materials.BadNumber",
                    Text.key("sciencecore.errors.materials.bad_number", "Write a number above 0.")));
        }
        return changeValue(material.get().id(), kind.get().id(), Optional.of(number), who);
    }

    public Result<Void> resetValue(String materialId, String kindId, Optional<PlayerId> who) {
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        Optional<String> material = id(materialId);
        Optional<String> kind = id(kindId);
        return material.isEmpty() || kind.isEmpty()
                ? Result.success()
                : changeValue(material.get(), kind.get(), Optional.empty(), who);
    }

    public Result<Void> setPreferredItem(String materialId, String form, String itemId, Optional<PlayerId> who) {
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        Optional<String> item = items(materialId, form).stream()
                .filter(one -> one.equalsIgnoreCase(itemId.strip()))
                .findFirst();
        if (item.isEmpty()) {
            return notThatItem(itemId, materialId, form);
        }
        return changeItem(new MaterialForm(materialId, form), item, who);
    }

    public Result<Void> resetPreferredItem(String materialId, String form, Optional<PlayerId> who) {
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        return form(materialId, form)
                .map(of -> changeItem(of, Optional.empty(), who))
                .orElseGet(Result::success);
    }

    private Result<Void> changeValue(String material, String kind, Optional<Double> number, Optional<PlayerId> who) {
        String unit = kinds.find(kind).map(ValueKind::unit).orElse("");
        Text what = Text.key("sciencecore.history.what.material", "{material}: {kind}")
                .with("material", name(material))
                .with(
                        "kind",
                        kinds.find(kind)
                                .map(found -> found.name().fallbackText())
                                .orElse(kind));
        return change(
                material,
                kind,
                number,
                Changes::values,
                MaterialService::withValues,
                VALUE,
                what,
                value -> (BigDecimal.valueOf(value).toPlainString() + " " + unit).strip(),
                who);
    }

    private Result<Void> changeItem(MaterialForm of, Optional<String> item, Optional<PlayerId> who) {
        Text what = Text.key("sciencecore.history.what.material_item", "{material} ({form}): item machines make")
                .with("material", name(of.materialId()))
                .with("form", of.form());
        return change(
                of.materialId(),
                of.form(),
                item,
                Changes::items,
                MaterialService::withItems,
                ITEM,
                what,
                Function.identity(),
                who);
    }

    private static Changes withValues(Changes now, Map<String, Map<String, Double>> values) {
        return new Changes(values, now.items());
    }

    private static Changes withItems(Changes now, Map<String, Map<String, String>> items) {
        return new Changes(now.values(), items);
    }

    private String name(String materialId) {
        return materials
                .find(materialId)
                .map(found -> found.name().fallbackText())
                .orElse(materialId);
    }

    private <V> Result<Void> change(
            String material,
            String key,
            Optional<V> to,
            Function<Changes, Map<String, Map<String, V>>> part,
            BiFunction<Changes, Map<String, Map<String, V>>, Changes> with,
            String undoAs,
            Text what,
            Function<V, String> shown,
            Optional<PlayerId> who) {
        Result<Optional<V>> written = write(material, key, to, part, with, before -> true);
        if (written.isFailure()) {
            return Result.failure(written.error());
        }
        Optional<V> before = written.value();
        if (before.equals(to)) {
            return Result.success();
        }
        // Outside the lock: both run other mods' code.
        history.record(
                who,
                target(material, key),
                what,
                text(before.map(shown)),
                text(to.map(shown)),
                String.join(UNDO_SEPARATOR, undoAs, plain(before), plain(to)));
        publisher.publish(new MaterialChanged(material));
        return Result.success();
    }

    private static String plain(Optional<?> value) {
        return value.map(Object::toString).orElse("");
    }

    /**
     * @param expected refuses the change if what is there now is not this
     * @return what was there before; the same as {@code to} if nothing had to change
     */
    private <V> Result<Optional<V>> write(
            String material,
            String key,
            Optional<V> to,
            Function<Changes, Map<String, Map<String, V>>> part,
            BiFunction<Changes, Map<String, Map<String, V>>, Changes> with,
            Predicate<Optional<V>> expected) {
        synchronized (this) {
            Changes now = server();
            if (unreadable) {
                return Result.failure(Error.unavailable(
                        "Materials.Unreadable",
                        Text.key(
                                        "sciencecore.errors.materials.unreadable",
                                        "{file} has a mistake in it, so materials can't be changed. Fix or delete it and restart.")
                                .with("file", file.path().getFileName().toString())));
            }
            Map<String, Map<String, V>> next = new TreeMap<>();
            part.apply(now).forEach((id, kept) -> next.put(id, new TreeMap<>(kept)));
            Map<String, V> mine = next.computeIfAbsent(material, id -> new TreeMap<>());
            Optional<V> before = Optional.ofNullable(to.isPresent() ? mine.put(key, to.get()) : mine.remove(key));
            if (!expected.test(before)) {
                return Result.failure(Error.conflict(
                        "Materials.ChangedSince",
                        Text.key(
                                "sciencecore.errors.materials.changed_since",
                                "This was changed again since, so it can't be undone.")));
            }
            if (before.equals(to)) {
                return Result.success(before);
            }
            if (mine.isEmpty()) {
                next.remove(material);
            }
            Changes changed = with.apply(now, next);
            var saved = save().write(file.write(changed));
            if (saved.isFailure()) {
                return Result.failure(
                        Error.unavailable(saved.error().code(), saved.error().message()));
            }
            server = changed;
            return Result.success(before);
        }
    }

    /** Does not record: ControlCore writes the undo in History itself. */
    public Result<Void> undo(Optional<PlayerId> who, String target, String undo) {
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        String[] ids = target.split(SEPARATOR, -1);
        String[] data = undo.split(Pattern.quote(UNDO_SEPARATOR), -1);
        if (ids.length != 2 || data.length != 3) {
            return cannotUndo();
        }
        if (materials.find(ids[0]).isEmpty()) {
            return unknown(ids[0]);
        }
        Result<?> undone = switch (data[0]) {
            case VALUE -> undoValue(ids[0], ids[1], data[1], data[2]);
            case ITEM -> undoItem(ids[0], ids[1], data[1], data[2]);
            default -> cannotUndo();
        };
        if (undone.isFailure()) {
            return Result.failure(undone.error());
        }
        publisher.publish(new MaterialChanged(ids[0]));
        return Result.success();
    }

    private Result<?> undoValue(String material, String kind, String before, String after) {
        if (kinds.find(kind).isEmpty()) {
            return unknownKind(kind);
        }
        Optional<Double> to;
        Optional<Double> from;
        try {
            to = present(before).map(Double::valueOf);
            from = present(after).map(Double::valueOf);
        } catch (NumberFormatException e) {
            return cannotUndo();
        }
        if (to.isPresent() && !MaterialValue.valid(to.get())) {
            return cannotUndo();
        }
        return write(material, kind, to, Changes::values, MaterialService::withValues, from::equals);
    }

    private Result<?> undoItem(String material, String form, String before, String after) {
        Optional<String> to = present(before);
        if (to.isPresent() && !items(material, form).contains(to.get())) {
            return notThatItem(to.get(), material, form);
        }
        return write(material, form, to, Changes::items, MaterialService::withItems, present(after)::equals);
    }

    private static Optional<String> present(String text) {
        return Optional.of(text).filter(some -> !some.isEmpty());
    }

    private static <T> Result<T> cannotUndo() {
        return Result.failure(Error.validation(
                "Materials.CannotUndo",
                Text.key("sciencecore.errors.materials.cannot_undo", "This entry can't be undone.")));
    }

    public boolean mayChange(Optional<PlayerId> who) {
        return who.isEmpty() || permissions.hasOwn(who.get(), "admin");
    }

    private Changes server() {
        Changes now = server;
        return now != null ? now : load();
    }

    private synchronized Changes load() {
        if (server == null) {
            try {
                server = save().read().map(file::read).orElse(Changes.NONE);
            } catch (RuntimeException e) {
                log.error(
                        "Could not understand " + file.path() + ", so this server's own changes to materials are off ("
                                + e.getClass().getSimpleName() + ")",
                        null);
                unreadable = true;
                server = Changes.NONE;
            }
        }
        return server;
    }

    private Save save() {
        return saves.file("sciencecore", file.path(), SaveFormat.version(1));
    }

    private static MaterialValue set(double number) {
        return MaterialValue.of(number, "").withBasis(Basis.SERVER);
    }

    private static Optional<String> id(String text) {
        return Ids.parse(text);
    }

    private static String target(String material, String kind) {
        return material + SEPARATOR + kind;
    }

    private static String text(Optional<String> value) {
        return value.orElseGet(() -> Text.key("sciencecore.history.value.material_default", "(default)")
                .fallbackText());
    }

    static <T> Result<T> unknown(String materialId) {
        return Result.failure(Error.notFound(
                "Materials.Unknown",
                Text.key("sciencecore.errors.materials.unknown", "There is no material {id}.")
                        .with("id", materialId)));
    }

    private static <T> Result<T> unknownKind(String kindId) {
        return Result.failure(Error.notFound(
                "Materials.UnknownKind",
                Text.key("sciencecore.errors.materials.unknown_kind", "There is no kind of value {id}.")
                        .with("id", kindId)));
    }

    private static <T> Result<T> notThatItem(String itemId, String materialId, String form) {
        return Result.failure(Error.validation(
                "Materials.NotThatItem",
                Text.key("sciencecore.errors.materials.not_that_item", "{item} isn't linked to {material} as {form}.")
                        .with("item", itemId)
                        .with("material", materialId)
                        .with("form", form)));
    }

    private static Error forbidden() {
        return Error.forbidden(
                "Materials.Forbidden",
                Text.key("sciencecore.errors.materials.forbidden", "Only admins can change materials."));
    }
}
