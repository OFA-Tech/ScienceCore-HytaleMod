package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.api.ScienceCoreEvents;

@AutoService(ScienceCoreApi.class)
public final class ScienceCoreApiService implements ScienceCoreApi {

    private final ScienceCoreEvents events;
    private final MaterialsApi materials;

    public ScienceCoreApiService(ScienceCoreEvents events, MaterialsApi materials) {
        this.events = events;
        this.materials = materials;
    }

    @Override
    public ScienceCoreEvents events() {
        return events;
    }

    @Override
    public MaterialsApi materials() {
        return materials;
    }
}
