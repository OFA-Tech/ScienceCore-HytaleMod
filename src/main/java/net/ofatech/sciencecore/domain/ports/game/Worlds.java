package net.ofatech.sciencecore.domain.ports.game;

public interface Worlds {

    boolean isLoaded(String world);

    /** Whether players may hurt each other there; false if the world is not loaded. */
    boolean isPvpOn(String world);
}
