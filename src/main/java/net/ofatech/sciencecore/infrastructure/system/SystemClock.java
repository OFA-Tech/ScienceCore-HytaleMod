package net.ofatech.sciencecore.infrastructure.system;

import java.time.Instant;
import net.ofatech.sciencecore.domain.ports.system.Clock;

public final class SystemClock implements Clock {

    @Override
    public Instant now() {
        return Instant.now();
    }
}
