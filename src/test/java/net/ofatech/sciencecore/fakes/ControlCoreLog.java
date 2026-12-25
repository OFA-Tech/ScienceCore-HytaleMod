package net.ofatech.sciencecore.fakes;

import net.ofatech.controlcore.domain.ports.system.Log;

record ControlCoreLog(RecordingLog log) implements Log {

    @Override
    public void debug(String message) {
        log.debug(message);
    }

    @Override
    public void info(String message) {
        log.info(message);
    }

    @Override
    public void warn(String message) {
        log.warn(message);
    }

    @Override
    public void error(String message, Throwable cause) {
        log.error(message, cause);
    }
}
