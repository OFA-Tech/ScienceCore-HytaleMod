package net.ofatech.sciencecore.application.runtime;

import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.application.materials.MaterialService;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.material.Material;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.domain.model.material.MaterialValue;
import net.ofatech.sciencecore.domain.model.material.ValueKind;
import net.ofatech.sciencecore.domain.result.Result;

@AutoService(MaterialsApi.class)
public final class MaterialsApiService implements MaterialsApi {

    private final MaterialService materials;
    private final Optional<PlayerId> who;

    public MaterialsApiService(MaterialService materials) {
        this(materials, Optional.empty());
    }

    private MaterialsApiService(MaterialService materials, Optional<PlayerId> who) {
        this.materials = materials;
        this.who = who;
    }

    @Override
    public MaterialsApi actingFor(PlayerId player) {
        return new MaterialsApiService(materials, Optional.of(Objects.requireNonNull(player, "player")));
    }

    @Override
    public Subscription add(String modId, int priority, Material material) {
        return materials.add(modId, priority, material);
    }

    @Override
    public Subscription addKind(String modId, int priority, ValueKind kind) {
        return materials.addKind(modId, priority, kind);
    }

    @Override
    public Subscription changeValue(String modId, int priority, String materialId, String kindId, MaterialValue value) {
        return materials.changeValue(modId, priority, materialId, kindId, value);
    }

    @Override
    public Subscription addItem(String modId, int priority, String itemId, String materialId, String form) {
        return materials.addItem(modId, priority, itemId, materialId, form);
    }

    @Override
    public Subscription addLiquid(String modId, int priority, String liquidId, String materialId) {
        return materials.addLiquid(modId, priority, liquidId, materialId);
    }

    @Override
    public Optional<MaterialForm> ofItem(String itemId) {
        return materials.ofItem(itemId);
    }

    @Override
    public Optional<String> ofLiquid(String liquidId) {
        return materials.ofLiquid(liquidId);
    }

    @Override
    public List<String> items(String materialId, String form) {
        return materials.items(materialId, form);
    }

    @Override
    public Optional<String> preferredItem(String materialId, String form) {
        return materials.preferredItem(materialId, form);
    }

    @Override
    public Result<Void> setPreferredItem(String materialId, String form, String itemId) {
        return materials.setPreferredItem(materialId, form, itemId, who);
    }

    @Override
    public Result<Void> resetPreferredItem(String materialId, String form) {
        return materials.resetPreferredItem(materialId, form, who);
    }

    @Override
    public List<Material> all() {
        return materials.all();
    }

    @Override
    public Optional<Material> find(String materialId) {
        return materials.find(materialId);
    }

    @Override
    public List<ValueKind> kinds() {
        return materials.kinds();
    }

    @Override
    public Optional<MaterialValue> value(String materialId, String kindId) {
        return materials.value(materialId, kindId);
    }

    @Override
    public Result<Void> setValue(String materialId, String kindId, double number) {
        return materials.setValue(materialId, kindId, number, who);
    }

    @Override
    public Result<Void> resetValue(String materialId, String kindId) {
        return materials.resetValue(materialId, kindId, who);
    }
}
