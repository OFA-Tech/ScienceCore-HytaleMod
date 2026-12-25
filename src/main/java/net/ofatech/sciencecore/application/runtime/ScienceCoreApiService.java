package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.api.ScienceCoreEvents;

@AutoService(ScienceCoreApi.class)
public final class ScienceCoreApiService implements ScienceCoreApi {

    private final ScienceCoreEvents events;
    private final MaterialsApi materials;
    private final RadiationApi radiation;

    public ScienceCoreApiService(ScienceCoreEvents events, MaterialsApi materials, RadiationApi radiation) {
        this.events = events;
        this.materials = materials;
        this.radiation = radiation;
    }

    @Override
    public ScienceCoreEvents events() {
        return events;
    }

    @Override
    public MaterialsApi materials() {
        return materials;
    }

    @Override
    public RadiationApi radiation() {
        return radiation;
    }
}
