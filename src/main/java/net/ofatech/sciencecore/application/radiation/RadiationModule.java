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
    private final Exposure exposure;
    private final Harm harm;

    public RadiationModule(
            Bodies bodies,
            RadiationService radiation,
            RadiationLine line,
            SourceLog log,
            PlacedSources placed,
            FoundSources found,
            Exposure exposure,
            Harm harm) {
        this.bodies = bodies;
        this.radiation = radiation;
        this.line = line;
        this.log = log;
        this.placed = placed;
        this.found = found;
        this.exposure = exposure;
        this.harm = harm;
    }

    @Override
    public void setup(ModuleContext context) {
        context.events().subscribe(PlayerLeft.class, left -> {
            radiation.leave(left.player().id());
            bodies.forget(left.player().id());
            log.forget(left.player().id());
            harm.forget(left.player().id());
            exposure.forget(left.player().id());
        });
        context.events().subscribe(WorldAdded.class, added -> {
            placed.startWorld(added.world());
            found.startWorld(added.world());
        });
        bodies.onRevived(radiation::revive);
        bodies.weakenHealing(radiation::healing);
        bodies.everySecond(body -> {
            List<Reaching> reaching = List.of();
            try {
                harm.see(body);
                if (radiation.takesDose(body)) {
                    reaching = exposure.reaching(body);
                }
            } finally {
                // A sickness also goes on in a second in which the surroundings cannot be read.
                radiation.turn(body, reaching);
                line.update(body.player());
                log.update(body.player());
            }
        });
    }

    @Override
    public void shutdown() {
        radiation.leaveAll();
    }
}
