package net.ofatech.sciencecore.application.materials;

import com.google.auto.service.AutoService;
import net.ofatech.sciencecore.application.component.ModCommand;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.ports.command.ArgType;
import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class MaterialSetCommand implements ModCommand {

    private final MaterialService materials;
    private final Texts texts;

    public MaterialSetCommand(MaterialService materials, Texts texts) {
        this.materials = materials;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-material-set")
                .description("sciencecore.commands.sc-material-set.desc")
                .arg("id", ArgType.STRING, "The material's id, for example sciencecore:iron")
                .arg("value", ArgType.STRING, "The kind of value, for example sciencecore:density")
                .arg("number", ArgType.DECIMAL, "The number, above 0, in the unit /sc-material shows");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        return materials
                .setValue(
                        context.string("id"),
                        context.string("value"),
                        (Double) context.arg("number").orElseThrow(),
                        context.sender().player().map(PlayerInfo::id))
                .map(done -> Reply.of(new MaterialWords(materials, texts.forSender(context.sender()))
                        .line(context.string("id"), context.string("value"))));
    }
}
