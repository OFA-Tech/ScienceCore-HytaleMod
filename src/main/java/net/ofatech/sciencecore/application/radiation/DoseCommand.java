package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.Optional;
import net.ofatech.sciencecore.application.component.ModCommand;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class DoseCommand implements ModCommand {

    private final RadiationWords words;
    private final Texts texts;

    public DoseCommand(RadiationWords words, Texts texts) {
        this.words = words;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-dose")
                .description("sciencecore.commands.sc-dose.desc")
                .requirePlayer();
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        PlayerInfo player = context.sender().player().orElseThrow();
        Optional<PlayerId> who = Optional.of(player.id());
        return words.reply(player, who, texts.forSender(context.sender()));
    }
}
