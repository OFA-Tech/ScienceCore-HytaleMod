package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.application.component.FeatureModule;
import net.ofatech.sciencecore.application.component.ModuleContext;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** Connects the doses to the worlds. */
@AutoService(FeatureModule.class)
public final class RadiationModule implements FeatureModule {

    private final Bodies bodies;
    private final RadiationService radiation;

    public RadiationModule(Bodies bodies, RadiationService radiation) {
        this.bodies = bodies;
        this.radiation = radiation;
    }

    @Override
    public void setup(ModuleContext context) {
        context.events()
                .subscribe(
                        PlayerLeft.class, left -> radiation.leave(left.player().id()));
        bodies.onRevived(radiation::revive);
        bodies.everySecond(radiation::turn);
    }

    @Override
    public void shutdown() {
        radiation.leaveAll();
    }
}
