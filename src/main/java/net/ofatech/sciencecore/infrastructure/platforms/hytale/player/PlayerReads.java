package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.ports.system.Log;

/** Reads one kind of source for each player. A failure costs that player one turn, and nobody else anything. */
final class PlayerReads {

    private final String what;
    private final Log log;
    private final Set<UUID> failed = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean off = new AtomicBoolean();

    /** @param what starts a sentence in the log, for example "Stacks on the ground" */
    PlayerReads(String what, Log log) {
        this.what = what;
        this.log = log;
    }

    <T> List<T> of(UUID player, Supplier<List<T>> read) {
        if (off.get()) {
            return List.of();
        }
        try {
            return read.get();
        } catch (LinkageError e) {
            // This Hytale version lacks what we need, so it would fail for everybody.
            switchOff(e);
        } catch (Throwable e) {
            if (failed.add(player)) {
                log.error(what + " could not be read for player " + player + ", so it is tried again each time", e);
            }
            Failures.throwIfFatal(e);
        }
        return List.of();
    }

    void switchOff(Throwable e) {
        if (off.compareAndSet(false, true)) {
            log.error(what + " can't be read on this server, so they give nobody radiation", e);
        }
        Failures.throwIfFatal(e);
    }

    void forget(UUID player) {
        failed.remove(player);
    }
}
