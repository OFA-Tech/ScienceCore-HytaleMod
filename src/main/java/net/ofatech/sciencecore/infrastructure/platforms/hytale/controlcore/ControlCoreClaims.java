package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import java.util.Optional;
import net.ofatech.controlcore.api.ClaimsApi;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.mods.Claims;

public final class ControlCoreClaims implements Claims {

    private final ClaimsApi claims;

    public ControlCoreClaims(ClaimsApi claims) {
        this.claims = claims;
    }

    @Override
    public boolean letHurt(PlayerId victim, String world, int blockX, int blockZ, Optional<PlayerId> owner) {
        // With a copy or nothing to read, claims may be missing, so no land is treated as free.
        if (claims.problem().isPresent()) {
            return false;
        }
        if (owner.isPresent()) {
            return claims.mayBuild(id(owner.get()), world, blockX, blockZ);
        }
        return claims.at(world, blockX, blockZ).isEmpty() || !claims.mayBuild(id(victim), world, blockX, blockZ);
    }

    private static net.ofatech.controlcore.domain.model.PlayerId id(PlayerId player) {
        return net.ofatech.controlcore.domain.model.PlayerId.of(player.value());
    }
}
