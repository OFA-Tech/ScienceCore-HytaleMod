package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import net.ofatech.sciencecore.api.MaterialsApi;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.application.radiation.PlacedSources;
import net.ofatech.sciencecore.application.radiation.Shields;
import net.ofatech.sciencecore.application.radiation.Sources;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.event.WorldAdded;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.fakes.FakePlatform;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RadiationSourcesRuntimeTest extends RuntimeTestBase {

    private static final Emission THORIUM = Emission.game(Emission.GAMMA, 0.1);
    private static final Emission URANIUM = Emission.game(Emission.GAMMA, 0.3);
    private static final Emission WASTE = Emission.game(Emission.GAMMA, 6);

    private RadiationApi radiation;
    private MaterialsApi materials;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        radiation = ScienceCoreApi.get().radiation();
        materials = ScienceCoreApi.get().materials();
    }

    @Test
    void thoriumAndUraniumHaveTheRatesOfTheDesignMarkedAsGameValues() {
        assertThat(radiation.ofMaterial("sciencecore:thorium")).contains(THORIUM);
        assertThat(radiation.ofMaterial("sciencecore:uranium")).contains(URANIUM);
        assertThat(THORIUM.source()).isEmpty();
    }

    @Test
    void everyOtherMaterialIsUnknown() {
        assertThat(materials.all())
                .filteredOn(material -> radiation.ofMaterial(material.id()).isPresent())
                .extracting(material -> material.id())
                .containsExactlyInAnyOrder("sciencecore:thorium", "sciencecore:uranium");
        assertThat(radiation.ofItem("Ingredient_Bar_Iron")).isEmpty();
        assertThat(radiation.ofItem("Some_Item_Without_A_Link")).isEmpty();
    }

    @Test
    void hytalesThoriumOresAndBarGiveOffRadiationButItsGearDoesNot() {
        for (String id : new String[] {
            "Ore_Thorium",
            "Ore_Thorium_Mud",
            "Ore_Thorium_Mud_Cracked",
            "Ore_Thorium_Sandstone",
            "Ingredient_Bar_Thorium"
        }) {
            assertThat(radiation.ofItem(id)).as(id).contains(THORIUM);
        }
        assertThat(platform.gameItems.gear()).hasSize(19);
        for (String id : platform.gameItems.gear().keySet()) {
            assertThat(radiation.ofItem(id)).as(id).contains(Emission.NONE);
        }
    }

    @Test
    void anAdminCanMakeTheGearGiveOffRadiationToo() {
        platform.radiation.gear = true;

        for (String id : platform.gameItems.gear().keySet()) {
            assertThat(radiation.ofItem(id)).as(id).contains(THORIUM);
        }
    }

    @Test
    void aMaterialLinkDoesNotGetAroundTheGearSetting() {
        materials.addItem("mymod", 0, "Armor_Thorium_Chest", "sciencecore:thorium", "armor");
        assertThat(radiation.ofItem("Armor_Thorium_Chest")).contains(Emission.NONE);

        radiation.registerItem("mymod", 0, "Armor_Thorium_Chest", WASTE);
        assertThat(radiation.ofItem("Armor_Thorium_Chest")).contains(WASTE);
    }

    @Test
    void anItemGetsTheRateOfItsMaterialAndItsOwnRateWins() {
        materials.addItem("mymod", 0, "MyMod_Uranium_Dust", "sciencecore:uranium", "dust");
        assertThat(radiation.ofItem("MyMod_Uranium_Dust")).contains(URANIUM);

        Subscription own = radiation.registerItem("mymod", 0, "MyMod_Uranium_Dust", WASTE);
        assertThat(radiation.ofItem("MyMod_Uranium_Dust")).contains(WASTE);

        own.close();
        assertThat(radiation.ofItem("MyMod_Uranium_Dust")).contains(URANIUM);
    }

    @Test
    void aModCanSayThatAnItemGivesOffNothing() {
        materials.addItem("mymod", 0, "MyMod_Sealed_Uranium", "sciencecore:uranium", "sealed");

        Subscription sealed = radiation.registerItem("mymod", 0, "MyMod_Sealed_Uranium", Emission.NONE);
        assertThat(radiation.ofItem("MyMod_Sealed_Uranium")).contains(Emission.NONE);
        assertThat(radiation.ofItem("Some_Item_Without_A_Link"))
                .as("unknown stays unknown")
                .isEmpty();

        sealed.close();
        assertThat(radiation.ofItem("MyMod_Sealed_Uranium")).contains(URANIUM);
    }

    @Test
    void aWholeMaterialCannotBeSaidToGiveOffNothing() {
        assertThatThrownBy(() -> radiation.registerMaterial("mymod", 1, "sciencecore:uranium", Emission.NONE))
                .isInstanceOf(DomainException.class);
        assertThat(radiation.ofMaterial("sciencecore:uranium")).contains(URANIUM);
    }

    @Test
    void anImpossibleShieldIsRefusedAndAPossibleOneIsKeptUntilItIsClosed() {
        Shields shields = runtime.get(Shields.class);
        for (double share :
                new double[] {-0.01, 1.01, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> radiation.registerShield("mymod", 0, "Lead_Door", share))
                    .as("%s", share)
                    .isInstanceOf(DomainException.class);
        }
        assertThatThrownBy(() -> radiation.registerShield("mymod", 0, " ", 0.5)).isInstanceOf(DomainException.class);
        assertThat(shields.registered("Lead_Door")).isEmpty();

        Subscription door = radiation.registerShield("mymod", 0, "Lead_Door", 0.1);
        assertThat(shields.registered("Lead_Door")).contains(0.1);
        door.close();
        assertThat(shields.registered("Lead_Door")).isEmpty();
    }

    @Test
    void whatIsCarriedCountsOncePerStackAndWhatIsUnknownGivesNothing() {
        FakePlatform other = new FakePlatform();
        Injector injector = new Injector(new ComponentIndex(getClass().getClassLoader()));
        other.bind(injector::bind);
        injector.bind(EventPublisher.class, platform.connectedPublisher);
        Sources sources = injector.get(Sources.class);
        sources.registerItem("mymod", 0, "MyMod_Sealed_Uranium", Emission.NONE);

        assertThat(sources.of(List.of(
                        "Ore_Thorium",
                        "Ore_Thorium",
                        "Ingredient_Bar_Iron",
                        "MyMod_Sealed_Uranium",
                        "Armor_Thorium_Chest",
                        "Some_Item_Without_A_Link")))
                .extracting(Sources.Stack::emission)
                .containsExactly(THORIUM, THORIUM);
    }

    /** Until TechnicalCore has a medicine. */
    @Test
    void carriedItemsDoNotReachPlayersYet() {
        PlayerId player = platform.players.join("Player").id();
        platform.bodies.of(player).carried = List.of("Ore_Thorium");

        platform.bodies.seconds(3600);

        assertThat(radiation.dose(player).value().quick()).isZero();
    }

    /** Until TechnicalCore has a medicine. */
    @Test
    void stacksOnTheGroundAndInContainersDoNotReachPlayersYet() {
        PlayerId player = platform.players.join("Player").id();
        platform.bodies.of(player).containers = List.of(
                () -> Optional.of(new Bodies.Contents(new BlockSpot("home", 1, 64, 0), List.of("Ore_Thorium"))));
        platform.bodies.of(player).dropped =
                List.of(new Bodies.Dropped("Ore_Thorium", new BlockSpot("home", 1, 64, 0)));

        platform.bodies.seconds(3600);

        assertThat(radiation.dose(player).value().quick()).isZero();
        assertThat(platform.bodies.of(player).droppedReads)
                .as("and cost nothing")
                .isZero();
        assertThat(platform.bodies.of(player).searches).as("and cost nothing").isZero();
    }

    /** Until TechnicalCore has a medicine. */
    @Test
    void placedSourcesDoNotReachPlayersYet() {
        PlayerId player = platform.players.join("Player").id();
        platform.mods.loaded.add("Mine:MyMod");
        radiation.placeSource("Mine:MyMod", new BlockSpot("home", 1, 64, 0), WASTE, Optional.empty());

        platform.bodies.seconds(3600);

        assertThat(radiation.dose(player).value().quick()).isZero();
    }

    @Test
    void placedSourcesOfClosedWorldsAndModsAreTakenAwayByTheRunningMod() {
        PlacedSources placed = runtime.get(PlacedSources.class);
        platform.mods.loaded.add("Mine:MyMod");
        radiation.placeSource("Mine:MyMod", new BlockSpot("home", 1, 64, 0), WASTE, Optional.empty());
        platform.connectedPublisher.publish(new WorldAdded("home"));
        assertThat(placed.near("home", 0, 64, 0, 32, owner -> true)).isEmpty();

        radiation.placeSource("Mine:MyMod", new BlockSpot("home", 1, 64, 0), WASTE, Optional.empty());
        platform.mods.loaded.remove("Mine:MyMod");
        platform.scheduler.runAll();
        assertThat(placed.near("home", 0, 64, 0, 32, owner -> true)).isEmpty();
    }

    @Test
    void whatAPlayerCarriedIsForgottenWhenTheyLeave() {
        PlayerInfo player = platform.players.join("Player");

        platform.connectedPublisher.publish(new PlayerLeft(player));

        assertThat(platform.bodies.forgotten).containsExactly(player.id());
    }

    @Test
    void aModCanGiveItsMaterialARateAndReplaceOurs() {
        radiation.registerMaterial("mymod", 0, "mymod:waste", WASTE);
        assertThat(radiation.ofMaterial("mymod:waste")).contains(WASTE);

        Subscription higher = radiation.registerMaterial("mymod", 1, "sciencecore:thorium", WASTE);
        assertThat(radiation.ofItem("Ore_Thorium_Mud")).contains(WASTE);
        higher.close();
        assertThat(radiation.ofItem("Ore_Thorium_Mud")).contains(THORIUM);
    }
}
