package net.ofatech.sciencecore.domain.ports.game;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;

public interface DoseStore {

    /** Empty if there is none, or if it is damaged; a damaged one is set aside and logged. */
    Optional<Dose> read(PlayerId player);

    void write(PlayerId player, Dose dose);
}
