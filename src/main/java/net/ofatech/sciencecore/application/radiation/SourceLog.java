package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.ports.game.Players;
import net.ofatech.sciencecore.domain.ports.system.Log;

/**
 * Writes to the server log whose sources give a player dose, so that admins can look into it. Each source once for as
 * long as the player stays, and at most one line a minute for each player.
 */
public final class SourceLog {

    private static final int SECONDS_BETWEEN = 60;
    private static final int MOST_NAMED = 8;

    /** Sources remembered for one player. After more than these the oldest would be logged again. */
    private static final int MOST_KNOWN = 1000;

    private final RadiationService radiation;
    private final Players players;
    private final Log log;
    private final Map<PlayerId, Seen> seen = new ConcurrentHashMap<>();

    public SourceLog(RadiationService radiation, Players players, Log log) {
        this.radiation = radiation;
        this.players = players;
        this.log = log;
    }

    /** Call it once a second for each player, after their turn. */
    public void update(PlayerId player) {
        Optional<PlayerInfo> found = players.find(player);
        if (found.isEmpty()) {
            return;
        }
        Seen mine = seen.computeIfAbsent(player, id -> new Seen(found.get().name()));
        synchronized (mine) {
            for (Reaching source : radiation.adding(player).strong()) {
                if (source.spot().isPresent()
                        && !source.owner().equals(Optional.of(player))
                        && mine.isNew(new Known(
                                source.from(), source.itemId(), source.spot().get()))) {
                    mine.waiting.add(describe(source, source.spot().get()));
                }
            }
            if (mine.wait > 0) {
                mine.wait--;
            }
            if (mine.wait == 0 && !mine.waiting.isEmpty()) {
                write(mine);
            }
        }
    }

    /** Call it when a player leaves. */
    public void forget(PlayerId player) {
        Seen mine = seen.remove(player);
        if (mine != null) {
            synchronized (mine) {
                if (!mine.waiting.isEmpty()) {
                    write(mine);
                }
            }
        }
    }

    private void write(Seen mine) {
        int more = mine.waiting.size() - MOST_NAMED;
        log.info("Radiation: " + mine.name + " gets a dose from "
                + String.join("; ", mine.waiting.subList(0, Math.min(MOST_NAMED, mine.waiting.size())))
                + (more > 0 ? "; and " + more + " more" : ""));
        mine.waiting.clear();
        mine.wait = SECONDS_BETWEEN;
    }

    private String describe(Reaching source, BlockSpot spot) {
        String what = source.itemId().isEmpty() ? "an unknown block" : source.itemId();
        String how = switch (source.from()) {
            case CARRIED -> "carried";
            case GROUND -> "on the ground";
            case CONTAINER -> "in a container";
            case BLOCK -> "a block";
        };
        String owner = source.owner()
                .map(id ->
                        players.find(id).map(PlayerInfo::name).orElse(id.value().toString()))
                .orElse("unknown");
        return what + " (" + how + ") in " + spot.world() + " at " + spot.x() + " " + spot.y() + " " + spot.z()
                + ", owner " + owner;
    }

    private record Known(Reaching.From from, String itemId, BlockSpot spot) {}

    private static final class Seen {

        private final String name;
        private final Set<Known> known = new LinkedHashSet<>();
        private final List<String> waiting = new ArrayList<>();
        private int wait;

        Seen(String name) {
            this.name = name;
        }

        boolean isNew(Known source) {
            if (!known.add(source)) {
                return false;
            }
            if (known.size() > MOST_KNOWN) {
                known.remove(known.iterator().next());
            }
            return true;
        }
    }
}
