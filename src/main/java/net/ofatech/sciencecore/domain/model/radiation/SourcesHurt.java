package net.ofatech.sciencecore.domain.model.radiation;

/** Whom radioactive items and blocks give a dose. What a player carries always counts for them. */
public enum SourcesHurt {
    EVERYONE,
    /** Others only if the world, the claim they stand in and every guard allow it. */
    WHERE_PVP,
    ONLY_OWNER
}
