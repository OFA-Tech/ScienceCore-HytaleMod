package net.ofatech.sciencecore.domain.ports.platform;

@FunctionalInterface
public interface PortBinder {

    <T> void bind(Class<T> port, T implementation);
}
