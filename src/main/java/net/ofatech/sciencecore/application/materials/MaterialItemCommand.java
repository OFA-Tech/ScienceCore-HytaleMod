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
public final class MaterialItemCommand implements ModCommand {

    private final MaterialService materials;
    private final Texts texts;

    public MaterialItemCommand(MaterialService materials, Texts texts) {
        this.materials = materials;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-material-item")
                .description("sciencecore.commands.sc-material-item.desc")
                .arg("id", ArgType.STRING, "The material's id, for example sciencecore:iron")
                .arg("form", ArgType.STRING, "The form, for example bar")
                .arg("item", ArgType.STRING, "One of the items /sc-material lists");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        return materials
                .setPreferredItem(
                        context.string("id"),
                        context.string("form"),
                        context.string("item"),
                        context.sender().player().map(PlayerInfo::id))
                .map(done -> Reply.of(texts.forSender(context.sender())
                        .t(
                                "sciencecore.materials.item_now",
                                "item",
                                materials
                                        .preferredItem(context.string("id"), context.string("form"))
                                        .orElse("-"))));
    }
}
