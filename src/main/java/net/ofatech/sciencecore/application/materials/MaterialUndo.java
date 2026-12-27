package net.ofatech.sciencecore.application.materials;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.application.component.FeatureModule;
import net.ofatech.sciencecore.application.component.ModuleContext;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;

/** Lets admins undo changes to materials from ControlCore's History. */
@AutoService(FeatureModule.class)
public final class MaterialUndo implements FeatureModule {

    private final ChangeHistory history;
    private final MaterialService materials;
    private Subscription undoer;

    public MaterialUndo(ChangeHistory history, MaterialService materials) {
        this.history = history;
        this.materials = materials;
    }

    @Override
    public void setup(ModuleContext context) {
        undoer = history.onUndo(materials::undo);
    }

    @Override
    public void shutdown() {
        undoer.close();
    }
}
