package net.ofatech.sciencecore.application.component;

import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;

/** A chat command. Annotate implementations with {@code @AutoService(ModCommand.class)}. */
public interface ModCommand {

    CommandSpec spec();

    Result<Reply> execute(CommandContext context);
}
