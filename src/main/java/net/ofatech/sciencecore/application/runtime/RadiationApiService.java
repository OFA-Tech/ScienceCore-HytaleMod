package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import java.util.Objects;
import java.util.Optional;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.application.radiation.Doses;
import net.ofatech.sciencecore.application.radiation.PlacedSources;
import net.ofatech.sciencecore.application.radiation.Shields;
import net.ofatech.sciencecore.application.radiation.Sources;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(RadiationApi.class)
public final class RadiationApiService implements RadiationApi {

    private final Doses doses;
    private final Sources sources;
    private final PlacedSources placed;
    private final Shields shields;
    private final RadiationSettings settings;
    private final Optional<PlayerId> who;

    public RadiationApiService(
            Doses doses, Sources sources, PlacedSources placed, Shields shields, RadiationSettings settings) {
        this(doses, sources, placed, shields, settings, Optional.empty());
    }

    private RadiationApiService(
            Doses doses,
            Sources sources,
            PlacedSources placed,
            Shields shields,
            RadiationSettings settings,
            Optional<PlayerId> who) {
        this.doses = doses;
        this.sources = sources;
        this.placed = placed;
        this.shields = shields;
        this.settings = settings;
        this.who = who;
    }

    @Override
    public RadiationApi actingFor(PlayerId player) {
        return new RadiationApiService(
                doses, sources, placed, shields, settings, Optional.of(Objects.requireNonNull(player, "player")));
    }

    @Override
    public Result<Dose> dose(PlayerId player) {
        return doses.dose(player, who);
    }

    @Override
    public Result<Healing> healing(PlayerId player) {
        return doses.healing(player, who);
    }

    @Override
    public Result<Boolean> onHold(PlayerId player) {
        return doses.onHold(player, who);
    }

    @Override
    public Optional<Double> placeRate(PlayerId player) {
        return doses.placeRate(player);
    }

    @Override
    public double barRate(double millisievertPerDay) {
        return settings.rules().barRate(millisievertPerDay);
    }

    @Override
    public double barFall() {
        return settings.rules().fall();
    }

    @Override
    public Subscription registerMaterial(String modId, int priority, String materialId, Emission emission) {
        return sources.registerMaterial(modId, priority, materialId, emission);
    }

    @Override
    public Subscription registerItem(String modId, int priority, String itemId, Emission emission) {
        return sources.registerItem(modId, priority, itemId, emission);
    }

    @Override
    public Subscription placeSource(String modId, BlockSpot spot, Emission emission, Optional<PlayerId> owner) {
        return placed.place(modId, spot, emission, owner);
    }

    @Override
    public Subscription registerShield(String modId, int priority, String blockId, double share) {
        return shields.register(modId, priority, blockId, share);
    }

    @Override
    public Optional<Emission> ofMaterial(String materialId) {
        return sources.ofMaterial(materialId);
    }

    @Override
    public Optional<Emission> ofItem(String itemId) {
        return sources.ofItem(itemId);
    }

    @Override
    public Result<Void> add(String modId, PlayerId player, double gray) {
        return doses.add(modId, player, gray, who);
    }

    @Override
    public Result<Void> add(String modId, PlayerId player, double gray, Optional<PlayerId> owner) {
        return doses.add(modId, player, gray, owner, who);
    }

    @Override
    public Result<Void> treat(String modId, PlayerId player, int medicines) {
        return doses.treat(modId, player, medicines, who);
    }

    @Override
    public Result<Void> setQuick(PlayerId player, double gray) {
        return doses.setQuick(player, gray, who);
    }

    @Override
    public Result<Void> setSlow(PlayerId player, double millisievert) {
        return doses.setSlow(player, millisievert, who);
    }

    @Override
    public Result<Void> clear(PlayerId player) {
        return doses.clear(player, who);
    }
}
