package net.ofatech.sciencecore.domain.ports.command;

import net.ofatech.sciencecore.domain.result.Result;

@FunctionalInterface
public interface CommandHandler {

    Result<Reply> handle(CommandContext context);
}
