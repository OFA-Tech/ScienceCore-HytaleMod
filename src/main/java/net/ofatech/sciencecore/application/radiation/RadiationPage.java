package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.ofatech.controlcore.domain.model.hub.HubButton;
import net.ofatech.controlcore.domain.model.hub.HubClick;
import net.ofatech.controlcore.domain.model.hub.HubElement;
import net.ofatech.controlcore.domain.model.hub.HubReply;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.model.text.Translator;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.Players;
import net.ofatech.sciencecore.domain.result.Result;

/** The doses for one open panel, which remembers whom its admin chose. Only admins get the controls. */
final class RadiationPage {

    record Shown(List<HubElement> elements, Function<HubClick, HubReply> onClick) {}

    private static final int NUMBER_LENGTH = 30;

    private final PlayerId viewer;
    private final Doses doses;
    private final RadiationSettings settings;
    private final RadiationWords words;
    private final Players players;
    private final Translator tr;
    private volatile String chosen;

    RadiationPage(
            PlayerId viewer,
            Doses doses,
            RadiationSettings settings,
            RadiationWords words,
            Players players,
            Translator tr) {
        this.viewer = viewer;
        this.doses = doses;
        this.settings = settings;
        this.words = words;
        this.players = players;
        this.tr = tr;
        chosen = id(viewer);
    }

    Shown read() {
        Map<String, Function<HubClick, HubReply>> actions = new HashMap<>();
        List<HubElement> elements = new ArrayList<>();
        if (!settings.on()) {
            elements.add(HubElement.Paragraph.of("off", RadiationWords.off()));
        }
        PlayerId target = viewer;
        boolean admin = doses.mayChange(Optional.of(viewer));
        if (admin) {
            Map<String, Text> names = new LinkedHashMap<>();
            for (var player : players.online()) {
                names.put(id(player.id()), Text.of(player.name()));
                if (id(player.id()).equals(chosen)) {
                    target = player.id();
                }
            }
            elements.add(HubElement.Dropdown.of(
                    "player", Text.key("sciencecore.radiation.player", "Player"), id(target), names));
            actions.put("player", click -> {
                chosen = click.value().orElse(id(viewer));
                return HubReply.none();
            });
        }
        Result<Dose> dose = doses.dose(target, Optional.of(viewer));
        if (dose.isFailure()) {
            elements.add(HubElement.Empty.of("none", dose.error().message()));
        } else {
            show(target, dose.value(), elements);
            if (admin) {
                controls(target, dose.value(), elements, actions);
            }
        }
        return new Shown(
                List.copyOf(elements),
                click -> Optional.ofNullable(actions.get(click.elementId()))
                        .map(action -> action.apply(click))
                        .orElseGet(HubReply::none));
    }

    private void show(PlayerId target, Dose dose, List<HubElement> elements) {
        elements.add(HubElement.Progress.of(
                "progress", Text.key("sciencecore.radiation.bar", "Slow dose in the game"), dose.bar(), Dose.FULL_BAR));
        words.lines(target, dose, tr)
                .forEach(line -> elements.add(HubElement.Fact.of(line.id(), line.label(), line.value())));
    }

    /** Every id has the player in it, so that a control of somebody who just left never hits another player. */
    private void controls(
            PlayerId target, Dose dose, List<HubElement> elements, Map<String, Function<HubClick, HubReply>> actions) {
        String on = ":" + id(target);
        elements.add(HubElement.Field.of(
                "set-quick" + on,
                Text.key("sciencecore.radiation.set_quick", "Set the quick dose ({unit})")
                        .with("unit", "Gy"),
                Doses.number(dose.quick()),
                NUMBER_LENGTH));
        actions.put("set-quick" + on, click -> reply(doses.setQuick(target, number(click), Optional.of(viewer))));
        elements.add(HubElement.Field.of(
                "set-slow" + on,
                Text.key("sciencecore.radiation.set_slow", "Set the slow dose ({unit})")
                        .with("unit", "mSv"),
                Doses.number(dose.bar()),
                NUMBER_LENGTH));
        actions.put("set-slow" + on, click -> reply(doses.setSlow(target, number(click), Optional.of(viewer))));
        elements.add(HubElement.Buttons.of(
                "clears" + on,
                HubButton.of("clear" + on, Text.key("sciencecore.radiation.clear", "Clear both doses"))));
        actions.put("clear" + on, click -> reply(doses.clear(target, Optional.of(viewer))));
    }

    /** Text that is no number becomes NaN, which is refused with its own message. */
    private static double number(HubClick click) {
        try {
            return Double.parseDouble(click.value().orElse("").strip());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private HubReply reply(Result<Void> result) {
        return HubReply.of(Text.of(result.fold(done -> "", error -> tr.translate(error.message()))));
    }

    private static String id(PlayerId player) {
        return player.value().toString();
    }
}
