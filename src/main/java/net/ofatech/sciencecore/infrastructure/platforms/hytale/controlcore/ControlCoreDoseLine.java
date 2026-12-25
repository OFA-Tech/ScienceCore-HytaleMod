package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import java.util.Optional;
import net.ofatech.controlcore.api.HudApi;
import net.ofatech.controlcore.domain.model.hud.HudElement;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.DoseLine;

/** Lets players hide the line in ControlCore's HUD preferences. */
public final class ControlCoreDoseLine implements DoseLine {

    private static final HudElement ELEMENT = HudElement.of("sciencecore", "radiation")
            .displayName(Text.key("sciencecore.hud.radiation", "Radiation line"))
            .describedAs(Text.key(
                    "sciencecore.hud.radiation.desc", "Shows while you take in radiation or are sick from it."));

    private final HudApi huds;
    private final DoseLine drawing;

    public ControlCoreDoseLine(HudApi huds, DoseLine drawing) {
        this.huds = huds;
        this.drawing = drawing;
        huds.register(ELEMENT);
    }

    @Override
    public void show(PlayerId player, Optional<String> text) {
        drawing.show(
                player,
                text.filter(line -> huds.isVisible(
                        net.ofatech.controlcore.domain.model.PlayerId.of(player.value()), ELEMENT.id())));
    }
}
