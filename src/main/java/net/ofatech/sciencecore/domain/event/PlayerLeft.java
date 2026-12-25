package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerInfo;

/** A player disconnected. */
public record PlayerLeft(PlayerInfo player) implements DomainEvent {}
