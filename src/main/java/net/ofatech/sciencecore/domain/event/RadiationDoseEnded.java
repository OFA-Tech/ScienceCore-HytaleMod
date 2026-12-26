package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * A player has taken in no radiation dose for 10 seconds, or left while taking it in. Always follows a {@link RadiationDoseStarted}. A dose given all at once, such as with {@code add},
 * does not count.
 *
 * @since API 1.1.0
 */
public record RadiationDoseEnded(PlayerId player) implements DomainEvent {}
