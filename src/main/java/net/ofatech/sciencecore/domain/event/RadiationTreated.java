package net.ofatech.sciencecore.domain.event;

import net.ofatech.sciencecore.domain.model.PlayerId;

/**
 * A player took medicine against a quick dose that makes sick, also if it ended the sickness at once. Medicine without such a
 * dose, and an admin's clear, are not told here.
 *
 * @since API 1.1.0
 */
public record RadiationTreated(PlayerId player) implements DomainEvent {}
