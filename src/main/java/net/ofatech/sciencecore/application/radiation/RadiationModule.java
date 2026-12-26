package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.List;
import net.ofatech.sciencecore.application.component.FeatureModule;
import net.ofatech.sciencecore.application.component.ModuleContext;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** Connects the doses to the worlds. */
@AutoService(FeatureModule.class)
public final class RadiationModule implements FeatureModule {

    private final Bodies bodies;
    private final RadiationService radiation;
    private final RadiationLine line;

    public RadiationModule(Bodies bodies, RadiationService radiation, RadiationLine line) {
        this.bodies = bodies;
        this.radiation = radiation;
        this.line = line;
    }

    @Override
    public void setup(ModuleContext context) {
        context.events().subscribe(PlayerLeft.class, left -> {
            radiation.leave(left.player().id());
            bodies.forget(left.player().id());
        });
        bodies.onRevived(radiation::revive);
        bodies.everySecond(body -> {
            // Carried items (Sources.of(body.carried())) wait for TechnicalCore's medicine.
            radiation.turn(body, List.of());
            line.update(body.player());
        });
    }

    @Override
    public void shutdown() {
        radiation.leaveAll();
    }
}
