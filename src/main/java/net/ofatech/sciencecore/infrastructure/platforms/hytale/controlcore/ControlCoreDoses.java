package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Optional;
import net.ofatech.controlcore.api.PlayerDataApi;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.game.DoseStore;
import net.ofatech.sciencecore.domain.ports.system.Log;

/** One entry per player in ControlCore's player data. */
public final class ControlCoreDoses implements DoseStore {

    private static final String MOD = "sciencecore";
    private static final String KEY = "dose";
    private static final int VERSION = 1;

    private final PlayerDataApi data;
    private final Log log;

    public ControlCoreDoses(PlayerDataApi data, Log log) {
        this.data = data;
        this.log = log;
    }

    @Override
    public Optional<Dose> read(PlayerId player) {
        var id = id(player);
        Optional<String> text = data.get(id, MOD, KEY);
        if (text.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(parse(text.get()));
        } catch (RuntimeException e) {
            String aside = KEY + "-damaged-" + System.currentTimeMillis();
            data.put(id, MOD, aside, text.get());
            data.remove(id, MOD, KEY);
            log.error(
                    "Could not read the radiation dose of " + player.value() + "; kept it as " + aside
                            + " and starting at 0",
                    e);
            return Optional.empty();
        }
    }

    @Override
    public void write(PlayerId player, Dose dose) {
        JsonObject json = new JsonObject();
        json.addProperty("version", VERSION);
        json.addProperty("quick", dose.quick());
        json.addProperty("stage", dose.stage().name());
        json.addProperty("stageLeft", dose.stageLeft());
        json.addProperty("restLeft", dose.restLeft());
        json.addProperty("bar", dose.bar());
        json.addProperty("healsSlowly", dose.healsSlowly());
        json.addProperty("real", dose.real());
        json.addProperty("treated", dose.treated());
        data.put(id(player), MOD, KEY, json.toString());
    }

    /** Throws on anything missing or impossible, so that it never becomes 0 in silence. */
    private static Dose parse(String text) {
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        int version = json.get("version").getAsInt();
        if (version != VERSION) {
            throw new IllegalArgumentException("version " + version + " is not known");
        }
        return new Dose(
                json.get("quick").getAsDouble(),
                Stage.valueOf(json.get("stage").getAsString()),
                json.get("stageLeft").getAsDouble(),
                json.get("restLeft").getAsDouble(),
                json.get("bar").getAsDouble(),
                json.get("healsSlowly").getAsBoolean(),
                json.get("real").getAsDouble(),
                // Saves from before medicine was remembered do not have it.
                json.has("treated") && json.get("treated").getAsBoolean());
    }

    private static net.ofatech.controlcore.domain.model.PlayerId id(PlayerId player) {
        return net.ofatech.controlcore.domain.model.PlayerId.of(player.value());
    }
}
