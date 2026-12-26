package net.ofatech.sciencecore.infrastructure.platforms.hytale.world;

import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import net.ofatech.sciencecore.domain.ports.game.Worlds;

public final class HytaleWorlds implements Worlds {

    @Override
    public boolean isLoaded(String world) {
        return Universe.get().getWorld(world) != null;
    }

    @Override
    public boolean isPvpOn(String world) {
        World found = Universe.get().getWorld(world);
        return found != null && found.getWorldConfig().isPvpEnabled();
    }
}
