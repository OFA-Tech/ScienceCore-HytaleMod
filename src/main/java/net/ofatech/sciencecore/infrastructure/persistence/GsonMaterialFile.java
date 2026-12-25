package net.ofatech.sciencecore.infrastructure.persistence;

import com.google.gson.Gson;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.ports.config.MaterialFile;

public record GsonMaterialFile(Path path) implements MaterialFile {

    private static final Gson GSON = new Gson();

    @Override
    public String write(Changes changes) {
        return GSON.toJson(changes);
    }

    @Override
    public Changes read(String json) {
        Changes written = GSON.fromJson(json, Changes.class);
        Map<String, Map<String, Double>> values = new TreeMap<>();
        Guard.notNull(written.values(), "values")
                .forEach((material, kinds) -> kinds.forEach((kind, number) -> {
                    if (number == null || !MaterialValue.valid(number)) {
                        throw new DomainException(material + ", " + kind + ": " + number + " is not above 0");
                    }
                    values.computeIfAbsent(Ids.of(material), key -> new TreeMap<>())
                            .put(Ids.of(kind), number);
                }));
        Map<String, Map<String, String>> items = new TreeMap<>();
        if (written.items() != null) {
            written.items()
                    .forEach((material, forms) -> forms.forEach((form, item) -> {
                        MaterialForm of = new MaterialForm(material, form);
                        items.computeIfAbsent(of.materialId(), key -> new TreeMap<>())
                                .put(of.form(), Guard.notBlank(item, "item"));
                    }));
        }
        return new Changes(values, items);
    }
}
