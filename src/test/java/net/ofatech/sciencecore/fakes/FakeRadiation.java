package net.ofatech.sciencecore.fakes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.DoseStore;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;

/** The saves, the settings and the other mods, as far as radiation asks them. */
public final class FakeRadiation implements DoseStore, RadiationSettings, RadiationAnswers {

    public final Map<PlayerId, Dose> saved = new ConcurrentHashMap<>();
    public boolean on = true;
    public Rules rules = Rules.DEFAULT;
    public boolean strong = true;
    public boolean gear;
    public boolean containers = true;
    public SourcesHurt hurt = SourcesHurt.EVERYONE;
    public boolean guards = true;
    public final List<Optional<PlayerId>> guardsAsked = new ArrayList<>();
    public Optional<Double> place = Optional.empty();
    public final Map<PlayerId, List<Text>> notes = new ConcurrentHashMap<>();

    @Override
    public Optional<Dose> read(PlayerId player) {
        return Optional.ofNullable(saved.get(player));
    }

    @Override
    public void write(PlayerId player, Dose dose) {
        saved.put(player, dose);
    }

    @Override
    public boolean on() {
        return on;
    }

    @Override
    public boolean strongSources() {
        return strong;
    }

    @Override
    public boolean gearRadiates() {
        return gear;
    }

    @Override
    public boolean containersRadiate() {
        return containers;
    }

    @Override
    public SourcesHurt sourcesHurt() {
        return hurt;
    }

    @Override
    public boolean guardsAllow(PlayerId victim, Optional<PlayerId> owner) {
        guardsAsked.add(owner);
        return guards;
    }

    @Override
    public List<Text> notes(PlayerId player) {
        return notes.getOrDefault(player, List.of());
    }

    @Override
    public Rules rules() {
        return rules;
    }

    @Override
    public Optional<Double> place(PlayerId player) {
        return place;
    }

    @Override
    public double suit(PlayerId player, String kind) {
        return 0;
    }

    @Override
    public Rating rating(PlayerId player, String kind) {
        return new Rating(Optional.empty(), false);
    }
}
