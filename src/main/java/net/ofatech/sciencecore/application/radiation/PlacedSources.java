package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.game.Worlds;
import net.ofatech.sciencecore.domain.ports.mods.ModLookup;

/** The loaded blocks that mods say give off radiation. Safe to use from any thread. */
public final class PlacedSources {

    /**
     * @param itemId empty if it is not known
     * @param owner empty if it is not known
     */
    public record Placed(
            BlockSpot spot, Emission emission, Reaching.From from, String itemId, Optional<PlayerId> owner) {}

    /** @param rate Gy per hour at the place that was asked for, with nothing in between */
    public record Near(Placed source, double rate) {}

    /** A cube as wide as radiation reaches, so whatever reaches a player is in theirs or in one beside it. */
    private record Cell(String world, int x, int y, int z) {

        private static final int BITS = 4;

        static Cell of(BlockSpot spot) {
            return new Cell(spot.world(), spot.x() >> BITS, spot.y() >> BITS, spot.z() >> BITS);
        }
    }

    /** Not a record: two entries are never equal, so a handle closes only its own. */
    private static final class Entry {

        private final String modId;
        private final Placed placed;

        Entry(String modId, Placed placed) {
            this.modId = modId;
            this.placed = placed;
        }
    }

    private final Map<Cell, Map<BlockSpot, Entry>> cells = new ConcurrentHashMap<>();
    private final ModLookup mods;
    private final Worlds worlds;

    public PlacedSources(ModLookup mods, Worlds worlds) {
        this.mods = mods;
        this.worlds = worlds;
    }

    public Subscription place(String modId, BlockSpot spot, Emission emission, Optional<PlayerId> owner) {
        Guard.notNull(spot, "spot");
        Guard.notNull(owner, "owner");
        Guard.aboveZero(Guard.notNull(emission, "emission").grayPerHour(), "grayPerHour");
        if (!mods.isLoaded(Guard.notBlank(modId, "modId"))) {
            throw new DomainException("no loaded mod is called '" + modId + "'. Use Group:Name of its manifest");
        }
        Cell cell = Cell.of(spot);
        Entry entry = new Entry(modId, new Placed(spot, emission, Reaching.From.BLOCK, "", owner));
        cells.compute(cell, (key, there) -> {
            Map<BlockSpot, Entry> sources = there == null ? new ConcurrentHashMap<>() : there;
            sources.put(spot, entry);
            return sources;
        });
        return () -> cells.computeIfPresent(cell, (key, there) -> {
            there.remove(spot, entry);
            return there.isEmpty() ? null : there;
        });
    }

    /** The strongest sources of these owners that reach a place, strongest first, whatever is in between. */
    public List<Near> near(String world, double x, double y, double z, int most, Predicate<Optional<PlayerId>> owners) {
        // Kept in order while going through them: sorting all is slow where a mod puts a thousand in one hall.
        List<Near> strongest = new ArrayList<>(most + 1);
        Cell middle = Cell.of(new BlockSpot(world, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Cell cell = new Cell(world, middle.x() + dx, middle.y() + dy, middle.z() + dz);
                    for (Entry entry : cells.getOrDefault(cell, Map.of()).values()) {
                        double rate = entry.placed.emission().at(distance(entry.placed.spot(), x, y, z));
                        if (rate > 0 && owners.test(entry.placed.owner())) {
                            insert(strongest, new Near(entry.placed, rate), most);
                        }
                    }
                }
            }
        }
        return strongest;
    }

    /** Keeps the strongest ones, strongest first. */
    static void insert(List<Near> strongest, Near source, int most) {
        if (strongest.size() >= most && source.rate() <= strongest.getLast().rate()) {
            return;
        }
        int at = strongest.size();
        while (at > 0 && strongest.get(at - 1).rate() < source.rate()) {
            at--;
        }
        strongest.add(at, source);
        if (strongest.size() > most) {
            strongest.removeLast();
        }
    }

    static double distance(BlockSpot spot, double x, double y, double z) {
        double dx = spot.x() + 0.5 - x;
        double dy = spot.y() + 0.5 - y;
        double dz = spot.z() + 0.5 - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Takes away what is left of an older world of the same name. */
    public void startWorld(String world) {
        cells.keySet().removeIf(cell -> cell.world().equals(world));
    }

    /**
     * Takes away what closed worlds and mods left behind. Hytale does not tell when a mod is switched off, and another mod
     * can still stop the closing of a world after we heard of it, so this has to be asked from time to time.
     */
    public void dropClosed() {
        Set<String> closedWorlds = cells.keySet().stream()
                .map(Cell::world)
                .distinct()
                .filter(world -> !worlds.isLoaded(world))
                .collect(Collectors.toSet());
        cells.keySet().removeIf(cell -> closedWorlds.contains(cell.world()));
        Set<String> closed = cells.values().stream()
                .flatMap(there -> there.values().stream())
                .map(entry -> entry.modId)
                .distinct()
                .filter(modId -> !mods.isLoaded(modId))
                .collect(Collectors.toSet());
        if (closed.isEmpty()) {
            return;
        }
        for (Cell cell : cells.keySet()) {
            cells.computeIfPresent(cell, (key, there) -> {
                there.values().removeIf(entry -> closed.contains(entry.modId));
                return there.isEmpty() ? null : there;
            });
        }
    }

    boolean isEmpty() {
        return cells.isEmpty();
    }
}
