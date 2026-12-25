package net.ofatech.sciencecore.application.radiation;

import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.DoseLine;

/** Shows the line on the screen only while a player is sick or takes in dose. */
public final class RadiationLine {

    private final RadiationService radiation;
    private final RadiationSettings settings;
    private final DoseLine line;
    private final Texts texts;

    public RadiationLine(RadiationService radiation, RadiationSettings settings, DoseLine line, Texts texts) {
        this.radiation = radiation;
        this.settings = settings;
        this.line = line;
        this.texts = texts;
    }

    public void update(PlayerId player) {
        line.show(player, settings.on() ? text(player) : Optional.empty());
    }

    private Optional<String> text(PlayerId player) {
        Dose dose = radiation.dose(player);
        var tr = texts.forPlayer(Optional.of(player));
        if (dose.stage() != Stage.NONE) {
            return Optional.of(tr.translate(Text.key("sciencecore.radiation.line.sick", "Radiation: {stage}, {time}")
                    .with(
                            "stage",
                            tr.translate(RadiationWords.stage(dose.stage())),
                            "time",
                            RadiationWords.time(dose.stageLeft()))));
        }
        if (!radiation.comingIn(player)) {
            return Optional.empty();
        }
        return Optional.of(tr.translate(Text.key(
                        "sciencecore.radiation.line.coming_in",
                        "Radiation is coming in: {quick} Gy, {now} of {most} mSv")
                .with(
                        "quick",
                        Doses.number(dose.quick()),
                        "now",
                        Doses.number(dose.bar()),
                        "most",
                        Doses.number(Dose.FULL_BAR))));
    }
}
