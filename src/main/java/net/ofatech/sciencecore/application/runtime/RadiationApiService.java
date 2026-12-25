package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import java.util.Objects;
import java.util.Optional;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.application.radiation.Doses;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(RadiationApi.class)
public final class RadiationApiService implements RadiationApi {

    private final Doses doses;
    private final Optional<PlayerId> who;

    public RadiationApiService(Doses doses) {
        this(doses, Optional.empty());
    }

    private RadiationApiService(Doses doses, Optional<PlayerId> who) {
        this.doses = doses;
        this.who = who;
    }

    @Override
    public RadiationApi actingFor(PlayerId player) {
        return new RadiationApiService(doses, Optional.of(Objects.requireNonNull(player, "player")));
    }

    @Override
    public Result<Dose> dose(PlayerId player) {
        return doses.dose(player, who);
    }

    @Override
    public Optional<Double> placeRate(PlayerId player) {
        return doses.placeRate(player);
    }

    @Override
    public Result<Void> add(String modId, PlayerId player, double gray) {
        return doses.add(modId, player, gray, who);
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
