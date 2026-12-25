package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.science.Calculations;

/**
 * Entry point for other mods. Available once this mod finished {@code setup()}; declare this mod
 * in your manifest {@code Dependencies} (or {@code OptionalDependencies}) so it loads first.
 *
 * <pre>{@code
 * ScienceCoreApi.find().ifPresent(api -> api.events().subscribe(PlayerJoined.class, e -> welcome(e.player())));
 * }</pre>
 */
public interface ScienceCoreApi {

    /** Version of this API contract (semantic versioning). */
    String VERSION = "1.1.0";

    /**
     * @return the running API
     * @throws IllegalStateException if the mod is not loaded or not set up yet
     */
    static ScienceCoreApi get() {
        return ScienceCoreApiProvider.get();
    }

    /** @return the running API, or empty if the mod is not loaded or not set up yet */
    static Optional<ScienceCoreApi> find() {
        return ScienceCoreApiProvider.find();
    }

    default String apiVersion() {
        return VERSION;
    }

    ScienceCoreEvents events();

    /** @return the materials all mods share, and their values */
    MaterialsApi materials();

    /**
     * @return the radiation doses of the players online
     * @since API 1.1.0
     */
    RadiationApi radiation();

    /** @return the science calculations; they also work without a server, see {@link Calculations#get()} */
    default Calculations calculations() {
        return Calculations.get();
    }
}
