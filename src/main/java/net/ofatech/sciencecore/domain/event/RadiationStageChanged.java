package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Stage;

/**
 * A player's radiation sickness began, went on to its next stage or ended.
 *
 * @param before the stage until now
 * @param now the stage from now on; {@link Stage#NONE} when it is over
 * @since API 1.1.0
 */
public record RadiationStageChanged(PlayerId player, Stage before, Stage now) implements DomainEvent {}
