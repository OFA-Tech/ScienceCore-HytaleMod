package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.List;
import net.ofatech.sciencecore.application.component.FeatureModule;
import net.ofatech.sciencecore.application.component.ModuleContext;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.event.WorldAdded;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** Connects the doses to the worlds. */
@AutoService(FeatureModule.class)
public final class RadiationModule implements FeatureModule {

    private final Bodies bodies;
    private final RadiationService radiation;
    private final RadiationLine line;
    private final SourceLog log;
    private final PlacedSources placed;
    private final FoundSources found;
    private final Harm harm;

    public RadiationModule(
            Bodies bodies,
            RadiationService radiation,
            RadiationLine line,
            SourceLog log,
            PlacedSources placed,
            FoundSources found,
            Harm harm) {
        this.bodies = bodies;
        this.radiation = radiation;
        this.line = line;
        this.log = log;
        this.placed = placed;
        this.found = found;
        this.harm = harm;
    }

    @Override
    public void setup(ModuleContext context) {
        context.events().subscribe(PlayerLeft.class, left -> {
            radiation.leave(left.player().id());
            bodies.forget(left.player().id());
            log.forget(left.player().id());
            harm.forget(left.player().id());
        });
        context.events().subscribe(WorldAdded.class, added -> {
            placed.startWorld(added.world());
            found.startWorld(added.world());
        });
        bodies.onRevived(radiation::revive);
        bodies.weakenHealing(radiation::healing);
        bodies.everySecond(body -> {
            harm.see(body);
            // Sources (Exposure.reaching(body), and Exposure.forget above) wait for TechnicalCore's medicine.
            radiation.turn(body, List.of());
            line.update(body.player());
            log.update(body.player());
        });
    }

    @Override
    public void shutdown() {
        radiation.leaveAll();
    }
}
