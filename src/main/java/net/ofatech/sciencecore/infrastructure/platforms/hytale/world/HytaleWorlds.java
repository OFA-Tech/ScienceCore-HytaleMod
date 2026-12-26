package net.ofatech.sciencecore.infrastructure.platforms.hytale.world;

import com.hypixel.hytale.server.core.universe.Universe;
import net.ofatech.sciencecore.domain.ports.game.Worlds;

public final class HytaleWorlds implements Worlds {

    @Override
    public boolean isLoaded(String world) {
        return Universe.get().getWorld(world) != null;
    }
}
