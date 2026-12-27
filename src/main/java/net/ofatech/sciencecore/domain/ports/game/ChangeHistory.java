package net.ofatech.sciencecore.domain.ports.game;

import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.result.Result;

/** Where admins see who changed what. */
public interface ChangeHistory {

    /**
     * @param who the player who made the change; empty for the console or a mod
     * @param undo what {@link Undoer} needs to undo it; blank if it can't be undone
     */
    void record(Optional<PlayerId> who, String target, Text what, String before, String after, String undo);

    /** Sets who undoes the entries. Closing it takes that back. */
    Subscription onUndo(Undoer undoer);

    /** Must not record: a success is written down as an undo by itself. */
    @FunctionalInterface
    interface Undoer {

        /**
         * @param who the admin who asked; empty for the console or a mod
         */
        Result<Void> undo(Optional<PlayerId> who, String target, String undo);
    }
}
