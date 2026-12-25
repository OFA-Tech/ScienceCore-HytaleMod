package net.ofatech.sciencecore.application.materials;

import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.controlcore.domain.model.text.Translator;
import net.ofatech.sciencecore.application.component.ModCommand;
import net.ofatech.sciencecore.application.text.Texts;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.domain.ports.command.ArgType;
import net.ofatech.sciencecore.domain.ports.command.CommandContext;
import net.ofatech.sciencecore.domain.ports.command.CommandSpec;
import net.ofatech.sciencecore.domain.ports.command.Reply;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(ModCommand.class)
public final class MaterialCommand implements ModCommand {

    private final MaterialService materials;
    private final Texts texts;

    public MaterialCommand(MaterialService materials, Texts texts) {
        this.materials = materials;
        this.texts = texts;
    }

    @Override
    public CommandSpec spec() {
        return CommandSpec.named("sc-material")
                .description("sciencecore.commands.sc-material.desc")
                .arg("id", ArgType.STRING, "The material's id, for example sciencecore:iron");
    }

    @Override
    public Result<Reply> execute(CommandContext context) {
        Optional<Material> found = materials.find(context.string("id"));
        if (found.isEmpty()) {
            return MaterialService.unknown(context.string("id"));
        }
        Material material = found.get();
        Translator tr = texts.forSender(context.sender());
        MaterialWords words = new MaterialWords(materials, tr);
        List<String> lines = new ArrayList<>();
        lines.add(words.name(material) + " (" + material.id() + "), " + words.type(material.type()));
        for (ValueKind kind : materials.kinds()) {
            lines.add("- " + tr.translate(kind.name()) + " (" + kind.id() + "): " + words.value(material, kind));
        }
        for (String form : materials.forms(material.id())) {
            lines.add("- " + form + ": " + String.join(", ", materials.items(material.id(), form)));
        }
        List<String> liquids = materials.liquids(material.id());
        if (!liquids.isEmpty()) {
            lines.add("- " + tr.t("sciencecore.materials.liquids") + ": " + String.join(", ", liquids));
        }
        return Result.success(Reply.of(String.join("\n", lines)));
    }
}
