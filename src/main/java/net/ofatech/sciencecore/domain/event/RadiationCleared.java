package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * An admin or a mod took a player's dose away. A mod with a radiation meter of its own empties it now. A death is not told
 * here.
 *
 * @since API 1.1.0
 */
public record RadiationCleared(PlayerId player) implements DomainEvent {}
