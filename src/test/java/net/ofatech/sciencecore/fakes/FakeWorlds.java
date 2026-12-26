package net.ofatech.sciencecore.fakes;

import java.util.HashSet;
import java.util.Set;
import net.ofatech.sciencecore.domain.ports.game.Worlds;

public final class FakeWorlds implements Worlds {

    public final Set<String> closed = new HashSet<>();
    public final Set<String> pvp = new HashSet<>();
    public int pvpAsked;

    @Override
    public boolean isLoaded(String world) {
        return !closed.contains(world);
    }

    @Override
    public boolean isPvpOn(String world) {
        pvpAsked++;
        return pvp.contains(world);
    }
}
