package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.time.Duration;
import net.ofatech.sciencecore.application.component.ModTask;
import net.ofatech.sciencecore.application.component.TaskSchedule;

@AutoService(ModTask.class)
public final class PlacedSourcesTask implements ModTask {

    private final PlacedSources placed;
    private final FoundSources found;

    public PlacedSourcesTask(PlacedSources placed, FoundSources found) {
        this.placed = placed;
        this.found = found;
    }

    @Override
    public TaskSchedule schedule() {
        return TaskSchedule.every(Duration.ofSeconds(5));
    }

    @Override
    public void run() {
        placed.dropClosed();
        found.dropClosed();
    }
}
