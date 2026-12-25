package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.api.ScienceCoreEvents;

@AutoService(ScienceCoreApi.class)
public final class ScienceCoreApiService implements ScienceCoreApi {

    private final ScienceCoreEvents events;

    public ScienceCoreApiService(ScienceCoreEvents events) {
        this.events = events;
    }

    @Override
    public ScienceCoreEvents events() {
        return events;
    }
}
