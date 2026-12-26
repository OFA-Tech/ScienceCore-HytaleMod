package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * A player began to take in radiation dose, from strong sources or from a place. Every one is followed by a {@link RadiationDoseEnded}. A dose given all at once, such as with {@code add},
 * does not count.
 *
 * @since API 1.1.0
 */
public record RadiationDoseStarted(PlayerId player) implements DomainEvent {}
