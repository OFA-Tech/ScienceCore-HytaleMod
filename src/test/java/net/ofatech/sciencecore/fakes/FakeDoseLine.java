package net.ofatech.sciencecore.fakes;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.DoseLine;

public final class FakeDoseLine implements DoseLine {

    private final Map<PlayerId, String> shown = new ConcurrentHashMap<>();

    public String of(PlayerId player) {
        return shown.getOrDefault(player, "(no line)");
    }

    @Override
    public void show(PlayerId player, Optional<String> text) {
        text.ifPresentOrElse(line -> shown.put(player, line), () -> shown.remove(player));
    }
}
