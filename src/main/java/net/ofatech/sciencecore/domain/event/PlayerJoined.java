package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerInfo;

/** A player finished joining a world and is ready to receive messages. */
public record PlayerJoined(PlayerInfo player) implements DomainEvent {}
