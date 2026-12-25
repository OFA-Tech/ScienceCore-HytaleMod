package net.ofatech.sciencecore.domain.ports.command;

public interface CommandRegistrar {

    void register(CommandSpec spec, CommandHandler handler);
}
