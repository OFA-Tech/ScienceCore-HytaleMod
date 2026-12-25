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
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class DoseCommand implements ModCommand {

    private final Doses doses;
    private final RadiationSettings settings;
    private final Texts texts;

    public DoseCommand(Doses doses, RadiationSettings settings, Texts texts) {
        this.doses = doses;
        this.settings = settings;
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
        return new RadiationWords(doses, settings).reply(player, who, texts.forSender(context.sender()));
    }
}
