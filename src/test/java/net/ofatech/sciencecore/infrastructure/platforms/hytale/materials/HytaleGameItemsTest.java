package net.ofatech.sciencecore.infrastructure.platforms.hytale.materials;

import static org.assertj.core.api.Assertions.assertThat;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.sciencecore.domain.model.material.MaterialForm;
import net.ofatech.sciencecore.fakes.RecordingLog;
import org.junit.jupiter.api.Test;

class HytaleGameItemsTest {

    private final RecordingLog log = new RecordingLog();
    private final List<String> marked = new ArrayList<>();

    @Test
    void anItemThatFailsDoesNotKeepTheOthersFromTheirTag() {
        HytaleGameItems.markEach(List.of("Iron", "Bad_A", "Gold", "Bad_B", "Tin"), id -> id, this::mark, log);

        assertThat(marked).containsExactly("Iron", "Gold", "Tin");
        assertThat(log.lines)
                .singleElement()
                .satisfies(line ->
                        assertThat(line).startsWith("ERROR").contains("2 ").contains("Bad_A"));
    }

    @Test
    void anItemWithoutAReadableIdIsCountedToo() {
        HytaleGameItems.markEach(
                List.of("Bad_A", "Tin"),
                id -> {
                    if (id.startsWith("Bad")) {
                        throw new IllegalStateException("no id");
                    }
                    return id;
                },
                this::mark,
                log);

        assertThat(marked).containsExactly("Tin");
        assertThat(log.lines).hasSize(1);
    }

    @Test
    void nothingIsLoggedWhenAllWork() {
        HytaleGameItems.markEach(List.of("Iron", "Tin"), id -> id, this::mark, log);

        assertThat(marked).containsExactly("Iron", "Tin");
        assertThat(log.lines).isEmpty();
    }

    /** Hytale's own item and tag classes, as a recipe's ItemTag looks them up. */
    @Test
    void hytaleFindsAMarkedItemByItsMaterialTag() {
        LoadedItem bar = new LoadedItem("Ingredient_Bar_Iron");
        LoadedItem stick = new LoadedItem("Ingredient_Stick");
        LoadedItem withoutData = new LoadedItem("Broken");
        withoutData.forgetData();
        bar.getData().putTags(Map.of("Type", new String[] {"Ingredient"}));

        new HytaleGameItems(null, log)
                .mark(
                        List.of(withoutData, bar, stick),
                        id -> id.equals("Ingredient_Stick")
                                ? Optional.empty()
                                : Optional.of(new MaterialForm("sciencecore:iron", "bar")));

        int tag = AssetRegistry.getTagIndex("Material=sciencecore:iron/bar");
        assertThat(tag).isNotEqualTo(AssetRegistry.TAG_NOT_FOUND);
        assertThat(bar.getData().getExpandedTagIndexes().contains(tag)).isTrue();
        assertThat(bar.getData().getRawTags()).containsKeys("Type", "Material");
        assertThat(stick.getData().getRawTags()).isEmpty();
        assertThat(bar.packetsForgotten).as("players get the new tag").isEqualTo(1);
        assertThat(log.lines).isEmpty();
    }

    /** An item as Hytale has it after loading its file. */
    private static final class LoadedItem extends Item {

        private int packetsForgotten;

        LoadedItem(String id) {
            super(id);
            data = new AssetExtraInfo.Data(Item.class, id, null);
        }

        @Override
        public void invalidatePacketCache() {
            super.invalidatePacketCache();
            packetsForgotten++;
        }

        void forgetData() {
            data = null;
        }
    }

    private void mark(String id) {
        if (id.equals("Bad_A")) {
            throw new IllegalStateException(id);
        }
        if (id.equals("Bad_B")) {
            throw new NoSuchMethodError(id);
        }
        marked.add(id);
    }
}
