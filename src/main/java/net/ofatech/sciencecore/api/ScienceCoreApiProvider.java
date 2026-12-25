package net.ofatech.sciencecore.api;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/** Holds the running {@link ScienceCoreApi}. Registration is done by this mod's runtime only. */
public final class ScienceCoreApiProvider {

    private static final AtomicReference<ScienceCoreApi> CURRENT = new AtomicReference<>();

    private ScienceCoreApiProvider() {}

    static ScienceCoreApi get() {
        ScienceCoreApi api = CURRENT.get();
        if (api == null) {
            throw new IllegalStateException("The mod API is not available: the mod is not loaded or not set up yet");
        }
        return api;
    }

    static Optional<ScienceCoreApi> find() {
        return Optional.ofNullable(CURRENT.get());
    }

    /** Internal: called by this mod at the end of setup. */
    public static void register(ScienceCoreApi api) {
        if (!CURRENT.compareAndSet(null, Objects.requireNonNull(api, "api"))) {
            throw new IllegalStateException("The mod API is already registered");
        }
    }

    /** Internal: called by this mod at shutdown. */
    public static void unregister(ScienceCoreApi api) {
        CURRENT.compareAndSet(api, null);
    }
}
