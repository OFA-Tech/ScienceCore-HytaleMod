package net.ofatech.sciencecore.application.radiation;

import com.google.auto.service.AutoService;
import java.util.Locale;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.application.component.ModCommand;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.ports.command.ArgType;
import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.result.Error;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class DoseSetCommand implements ModCommand {

    private final Doses doses;
    private final RadiationSettings settings;
    private final Texts texts;

    public DoseSetCommand(Doses doses, RadiationSettings settings, Texts texts) {
        this.doses = doses;
        this.settings = settings;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-dose-set")
                .description("sciencecore.commands.sc-dose-set.desc")
                .arg("player", ArgType.PLAYER, "A player who is online")
                .arg("kind", ArgType.STRING, "quick (in Gy) or slow (in mSv)")
                .arg("amount", ArgType.DECIMAL, "From 0 to 1000 for quick, from 0 to 100 for slow");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        PlayerInfo player = context.player("player");
        Optional<PlayerId> who = context.sender().player().map(PlayerInfo::id);
        double amount = context.decimal("amount");
        Result<Void> result = switch (context.string("kind").strip().toLowerCase(Locale.ROOT)) {
            case "quick" -> doses.setQuick(player.id(), amount, who);
            case "slow" -> doses.setSlow(player.id(), amount, who);
            default ->
                Result.failure(Error.validation(
                        "Radiation.BadKind",
                        Text.key("sciencecore.errors.radiation.bad_kind", "Write quick or slow.")));
        };
        return result.flatMap(
                done -> new RadiationWords(doses, settings).reply(player, who, texts.forSender(context.sender())));
    }
}
