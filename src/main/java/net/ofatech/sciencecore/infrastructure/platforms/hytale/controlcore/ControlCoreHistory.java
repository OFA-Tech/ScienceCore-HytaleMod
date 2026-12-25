package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import java.util.Optional;
import net.ofatech.controlcore.api.HistoryApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;
import net.ofatech.sciencecore.domain.ports.system.Log;

public final class ControlCoreHistory implements ChangeHistory {

    private static final String MOD = "OFATech:ScienceCore";

    private final HistoryApi history;
    private final Log log;

    public ControlCoreHistory(HistoryApi history, Log log) {
        this.history = history;
        this.log = log;
    }

    @Override
    public void record(Optional<PlayerId> who, String target, Text what, String before, String after) {
        var player = who.map(id -> net.ofatech.controlcore.domain.model.PlayerId.of(id.value()));
        var recorded = history.record(MOD, player, target, what, before, after, false);
        if (recorded.isFailure()) {
            log.warn("The change of " + target + " is not in History: "
                    + recorded.error().description());
        }
    }
}
