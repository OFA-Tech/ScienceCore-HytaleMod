package net.ofatech.sciencecore.fakes;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;

public final class FakeHistory implements ChangeHistory {

    public record Change(Optional<PlayerId> who, String target, String what, String before, String after) {}

    /** The newest first. */
    public final List<Change> changes = new CopyOnWriteArrayList<>();

    @Override
    public void record(Optional<PlayerId> who, String target, Text what, String before, String after, String undo) {
        changes.addFirst(new Change(who, target, what.fallbackText(), before, after));
    }

    @Override
    public Subscription onUndo(Undoer undoer) {
        return () -> {};
    }
}
