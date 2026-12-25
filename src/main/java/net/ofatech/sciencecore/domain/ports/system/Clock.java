package net.ofatech.sciencecore.domain.ports.system;

import java.time.Instant;

@FunctionalInterface
public interface Clock {

    Instant now();
}
