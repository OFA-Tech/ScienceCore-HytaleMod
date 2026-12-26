package net.ofatech.sciencecore.fakes;

import java.util.HashSet;
import java.util.Set;
import net.ofatech.sciencecore.domain.ports.game.Worlds;

public final class FakeWorlds implements Worlds {

    public final Set<String> closed = new HashSet<>();

    @Override
    public boolean isLoaded(String world) {
        return !closed.contains(world);
    }
}
