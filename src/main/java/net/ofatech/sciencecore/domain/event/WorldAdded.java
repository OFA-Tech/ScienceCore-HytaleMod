package net.ofatech.sciencecore.domain.event;

/** A world is about to start. None of its blocks are loaded yet. */
public record WorldAdded(String world) implements DomainEvent {}
