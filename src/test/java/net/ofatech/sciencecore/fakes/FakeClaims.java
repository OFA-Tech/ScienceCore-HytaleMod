package net.ofatech.sciencecore.fakes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.mods.Claims;

public final class FakeClaims implements Claims {

    public record Question(PlayerId victim, String world, int blockX, int blockZ, Optional<PlayerId> owner) {}

    public final List<Question> asked = new ArrayList<>();
    public boolean letHurt = true;

    @Override
    public boolean letHurt(PlayerId victim, String world, int blockX, int blockZ, Optional<PlayerId> owner) {
        asked.add(new Question(victim, world, blockX, blockZ, owner));
        return letHurt;
    }
}
