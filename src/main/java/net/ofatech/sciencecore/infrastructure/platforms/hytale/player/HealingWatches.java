package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.ofatech.controlcore.domain.guard.Failures;
import net.ofatech.sciencecore.domain.model.radiation.HealingWatch;
import net.ofatech.sciencecore.domain.ports.system.Log;

/** One watch per player. A failure costs that player one tick of weakened healing, and nobody else anything. */
final class HealingWatches {

    private final Map<UUID, HealingWatch> watches = new ConcurrentHashMap<>();
    private final Set<UUID> failed = ConcurrentHashMap.newKeySet();
    private final Log log;
    private volatile boolean on;

    HealingWatches(Log log) {
        this.log = log;
    }

    /** Watches only once every part was added: with some of them it would take back the wrong amount. */
    void start(Runnable... parts) {
        try {
            for (Runnable part : parts) {
                part.run();
            }
            on = true;
        } catch (Throwable e) {
            log.error("Radiation can't weaken healing, so food and potions heal as always", e);
            Failures.throwIfFatal(e);
        }
    }

    void with(UUID player, Consumer<HealingWatch> work) {
        if (!on) {
            return;
        }
        try {
            work.accept(watches.computeIfAbsent(player, id -> new HealingWatch()));
        } catch (Throwable e) {
            watches.remove(player);
            if (failed.add(player)) {
                log.error("What healed player " + player + " could not be worked out, so it heals as always", e);
            }
            Failures.throwIfFatal(e);
        }
    }

    void forget(UUID player) {
        watches.remove(player);
        failed.remove(player);
    }
}
