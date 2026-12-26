package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.model.text.Translator;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.GameItems;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;
import net.ofatech.sciencecore.domain.result.Result;

/** Says what radiation has done to a player, the same way on the page and in chat. */
public final class RadiationWords {

    record Line(String id, Text label, Text value) {}

    private final Doses doses;
    private final RadiationSettings settings;
    private final GameItems items;
    private final RadiationAnswers answers;

    public RadiationWords(Doses doses, RadiationSettings settings, GameItems items, RadiationAnswers answers) {
        this.doses = doses;
        this.settings = settings;
        this.items = items;
        this.answers = answers;
    }

    static Text off() {
        return Text.key(
                "sciencecore.radiation.off", "Radiation is switched off on this server. Doses wait and do nothing.");
    }

    List<Line> lines(PlayerId player, Dose dose, Translator tr) {
        List<Line> lines = new ArrayList<>();
        int notes = 0;
        lines.add(new Line(
                "quick",
                Text.key("sciencecore.radiation.quick", "Quick dose"),
                Text.of(Doses.number(dose.quick()) + " Gy")));
        lines.add(new Line("stage", Text.key("sciencecore.radiation.stage", "Sickness"), stage(dose.stage())));
        if (dose.stage() != Stage.NONE) {
            lines.add(new Line(
                    "time-left",
                    Text.key("sciencecore.radiation.time_left", "Time left"),
                    Text.of(time(dose.stageLeft()))));
        }
        List<String> adding = adding(player, tr);
        if (!adding.isEmpty()) {
            lines.add(new Line(
                    "adding",
                    Text.key("sciencecore.radiation.adding", "Adds dose now"),
                    Text.of(String.join("; ", adding))));
        }
        lines.add(new Line("next", Text.key("sciencecore.radiation.next", "What comes next"), next(dose)));
        for (Text note : answers.notes(player)) {
            lines.add(new Line("note-" + ++notes, Text.key("sciencecore.radiation.note", "Note"), note));
        }
        lines.add(new Line(
                "bar",
                Text.key("sciencecore.radiation.bar", "Slow dose in the game"),
                Text.key("sciencecore.radiation.bar.value", "{now} of {most} mSv")
                        .with("now", Doses.number(dose.bar()), "most", Doses.number(Dose.FULL_BAR))));
        Healing healing = doses.healing(player);
        if (healing.weakened()) {
            lines.add(new Line(
                    "healing",
                    Text.key("sciencecore.radiation.healing", "Healing from food and potions"),
                    healing.cause() == Healing.Cause.ILLNESS
                            ? Text.key("sciencecore.radiation.healing.none", "None until the illness is over")
                            : Text.key(
                                    "sciencecore.radiation.healing.half", "Half until the slow dose is below half")));
        }
        lines.add(new Line(
                "real",
                Text.key("sciencecore.radiation.real", "Real slow dose for the time played"),
                Text.of(Doses.number(dose.real()) + " mSv")));
        Optional<Double> place = doses.placeRate(player);
        lines.add(new Line(
                "place",
                Text.key("sciencecore.radiation.place", "This place, real"),
                place.map(rate -> Text.key("sciencecore.radiation.per_day", "{rate} mSv per day")
                                .with("rate", Doses.number(rate)))
                        .orElseGet(RadiationWords::unknown)));
        lines.add(new Line(
                "place-game",
                Text.key("sciencecore.radiation.place_game", "This place, in the game"),
                place.map(rate -> Text.key(
                                        "sciencecore.radiation.per_hour", "{rate} mSv per hour, before suit and race")
                                .with("rate", Doses.number(settings.rules().barRate(rate))))
                        .orElseGet(RadiationWords::unknown)));
        return lines;
    }

    /** What adds dose now, strongest first and the place last. Never says where: that would find hidden chests. */
    List<String> adding(PlayerId player, Translator tr) {
        RadiationService.Adding adding = doses.adding(player);
        List<String> names = new ArrayList<>();
        adding.strong().forEach(source -> names.add(tr.translate(name(source, tr))));
        if (adding.place()) {
            names.add(tr.translate(Text.key("sciencecore.radiation.from.place", "this place")));
        }
        return names.stream().distinct().toList();
    }

    private Text name(Reaching source, Translator tr) {
        String item = source.itemId();
        if (item.isEmpty()) {
            return Text.key("sciencecore.radiation.from.unknown_block", "a block nearby");
        }
        Text name = switch (source.from()) {
            case CARRIED -> Text.key("sciencecore.radiation.from.carried", "{item}, carried");
            case GROUND -> Text.key("sciencecore.radiation.from.ground", "{item}, on the ground");
            case CONTAINER -> Text.key("sciencecore.radiation.from.container", "{item}, in a container");
            case BLOCK -> Text.key("sciencecore.radiation.from.block", "{item}, a block nearby");
        };
        return name.with(
                "item",
                tr.translate(items.nameKey(item).map(key -> Text.key(key, item)).orElseGet(() -> Text.of(item))));
    }

    /** The answer of a command: the player's name and every line. */
    Result<Reply> reply(PlayerInfo player, Optional<PlayerId> who, Translator tr) {
        return doses.dose(player.id(), who)
                .map(dose -> Reply.of(player.name() + "\n"
                        + (settings.on() ? "" : tr.translate(off()) + "\n")
                        + lines(player.id(), dose, tr).stream()
                                .map(line -> tr.translate(line.label()) + ": " + tr.translate(line.value()))
                                .collect(Collectors.joining("\n"))));
    }

    private static Text unknown() {
        return Text.key("sciencecore.radiation.unknown", "unknown");
    }

    static Text stage(Stage stage) {
        return switch (stage) {
            case NONE -> Text.key("sciencecore.radiation.stage.none", "None");
            case BEFORE_SICKNESS -> Text.key("sciencecore.radiation.stage.before", "No symptoms yet");
            case FIRST_SICKNESS -> Text.key("sciencecore.radiation.stage.first", "First sickness");
            case FALSE_RECOVERY -> Text.key("sciencecore.radiation.stage.false_recovery", "False recovery");
            case ILLNESS -> Text.key("sciencecore.radiation.stage.illness", "Illness");
        };
    }

    private Text next(Dose dose) {
        return switch (dose.stage()) {
            case NONE ->
                Text.key("sciencecore.radiation.next.none", "No sickness. A small quick dose goes away by itself.");
            case BEFORE_SICKNESS ->
                Text.key("sciencecore.radiation.next.before", "The first sickness, which makes walking slow.");
            case FIRST_SICKNESS ->
                dose.illnessComes()
                        ? Text.key(
                                "sciencecore.radiation.next.first",
                                "It will seem to be over, but that is not the end: the illness follows.")
                        : recovery();
            case FALSE_RECOVERY ->
                Text.key(
                        "sciencecore.radiation.next.false_recovery",
                        "This is not the end: the illness follows. Medicine still helps.");
            case ILLNESS -> afterIllness(dose.healthFloor(settings.rules()));
        };
    }

    private static Text afterIllness(double healthFloor) {
        if (healthFloor == 0) {
            return Text.key("sciencecore.radiation.next.death", "Without medicine the illness ends in death.");
        }
        return healthFloor < 1
                ? Text.key(
                        "sciencecore.radiation.next.illness",
                        "The illness takes health, but leaves a tenth. Recovery comes after it.")
                : recovery();
    }

    private static Text recovery() {
        return Text.key("sciencecore.radiation.next.recovery", "Recovery, once no more quick dose comes in.");
    }

    static String time(double seconds) {
        long whole = (long) Math.ceil(seconds);
        return whole / 60 + ":" + (whole % 60 < 10 ? "0" : "") + whole % 60;
    }
}
