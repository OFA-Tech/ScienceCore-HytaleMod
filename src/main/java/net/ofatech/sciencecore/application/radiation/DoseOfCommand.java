package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.Optional;
import net.ofatech.sciencecore.application.component.ModCommand;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.ports.command.ArgType;
import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class DoseOfCommand implements ModCommand {

    private final RadiationWords words;
    private final Texts texts;

    public DoseOfCommand(RadiationWords words, Texts texts) {
        this.words = words;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-dose-of")
                .description("sciencecore.commands.sc-dose-of.desc")
                .arg("player", ArgType.PLAYER, "A player who is online");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        PlayerInfo player = context.player("player");
        Optional<PlayerId> who = context.sender().player().map(PlayerInfo::id);
        return words.reply(player, who, texts.forSender(context.sender()));
    }
}
