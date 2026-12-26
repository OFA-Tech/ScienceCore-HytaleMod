package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.api.Answers;
import net.ofatech.controlcore.api.LinksApi;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.api.PlaceRadiation;
import net.ofatech.sciencecore.api.RadiationGuard;
import net.ofatech.sciencecore.api.RadiationNote;
import net.ofatech.sciencecore.api.RadiationRating;
import net.ofatech.sciencecore.api.RadiationSuit;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;

/** Asks other mods through ControlCore's links. An impossible answer counts as a failure of the mod that gave it. */
public final class ControlCoreRadiationAnswers implements RadiationAnswers {

    private final LinksApi links;

    public ControlCoreRadiationAnswers(LinksApi links) {
        this.links = links;
    }

    @Override
    public Optional<Double> place(PlayerId player) {
        return links.askFirst(
                PlaceRadiation.class,
                mod -> mod.millisievertPerDay(player)
                        .map(rate -> Guard.zeroOrMore(rate, "millisievertPerDay"))
                        .orElse(null));
    }

    @Override
    public double suit(PlayerId player, String kind) {
        return links
                .askAll(
                        RadiationSuit.class,
                        mod -> Guard.atMost(Guard.zeroOrMore(mod.cover(player, kind), "cover"), 1, "cover"))
                .values()
                .stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);
    }

    @Override
    public Rating rating(PlayerId player, String kind) {
        Answers<Double> answers = links.askAll(
                RadiationRating.class,
                mod -> mod.factor(player, kind)
                        .map(factor -> Guard.zeroOrMore(factor, "factor"))
                        .orElse(null));
        return new Rating(
                answers.values().stream().findFirst(), !answers.failedLinks().isEmpty());
    }

    @Override
    public List<Text> notes(PlayerId player) {
        return links.askAll(
                        RadiationNote.class,
                        mod -> mod.note(player)
                                .filter(note -> !note.fallbackText().isBlank())
                                .orElse(null))
                .values();
    }

    @Override
    public boolean guardsAllow(PlayerId victim, Optional<PlayerId> owner) {
        Answers<Boolean> answers = links.askAll(RadiationGuard.class, mod -> mod.allows(victim, owner));
        return answers.failedLinks().isEmpty() && !answers.values().contains(false);
    }
}
