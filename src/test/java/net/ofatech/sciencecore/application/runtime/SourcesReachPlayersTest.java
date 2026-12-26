package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.fakes.FakeBodies;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Strong sources give players a dose in the running mod, with the settings a new server has. */
class SourcesReachPlayersTest extends RuntimeTestBase {

    private static final String ORE = "Ore_Thorium";
    private static final double THORIUM = 0.1;
    private static final BlockSpot NEXT_TO_THEM = new BlockSpot("home", 1, 64, 0);

    private RadiationApi radiation;
    private PlayerInfo player;
    private FakeBodies.FakeBody body;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        radiation = ScienceCoreApi.get().radiation();
        platform.mods.loaded.add("Mine:MyMod");
        player = platform.players.join("Player");
        body = platform.bodies.of(player.id());
    }

    private static List<Bodies.Dropped> onTheGround(int stacks) {
        return Collections.nCopies(stacks, new Bodies.Dropped(ORE, NEXT_TO_THEM));
    }

    private static List<Bodies.Container> chest(int stacks) {
        return List.of(() -> Optional.of(new Bodies.Contents(NEXT_TO_THEM, Collections.nCopies(stacks, ORE))));
    }

    private void place(int z, double grayPerHour) {
        radiation.placeSource(
                "Mine:MyMod",
                new BlockSpot("home", 1, 64, z),
                Emission.game(Emission.GAMMA, grayPerHour),
                Optional.empty());
    }

    private double quick(PlayerId id) {
        return radiation.dose(id).value().quick();
    }

    /** Gy per hour, once everything around them has been looked at. */
    private double perHour() {
        platform.bodies.seconds(6);
        double before = quick(player.id());
        platform.bodies.seconds(1);
        return (quick(player.id()) - before) * 3600;
    }

    private void givesPerHour(double gray) {
        assertThat(perHour()).isCloseTo(gray, within(1e-6));
    }

    @Test
    void whatTheyCarryReachesThem() {
        body.carried = List.of(ORE);
        givesPerHour(THORIUM);
    }

    @Test
    void whatLiesOnTheGroundReachesThem() {
        body.dropped = onTheGround(1);
        givesPerHour(THORIUM);
    }

    @Test
    void whatIsInAContainerReachesThem() {
        body.containers = chest(1);
        givesPerHour(THORIUM);
    }

    @Test
    void whatAModPlacedReachesThem() {
        place(0, 6);
        givesPerHour(6);
    }

    @Test
    void theEightStrongestOfAllKindsCount() {
        body.carried = Collections.nCopies(5, ORE);
        body.dropped = onTheGround(5);
        body.containers = chest(5);
        givesPerHour(8 * THORIUM);

        place(0, 6);
        givesPerHour(6 + 7 * THORIUM);
    }

    @Test
    void allTogetherNeverGiveMoreThan60GrayPerHour() {
        radiation.registerItem("mymod", 0, "MyMod_Rod", Emission.game(Emission.GAMMA, 25));
        body.carried = List.of("MyMod_Rod", "MyMod_Rod");
        place(0, 25);
        givesPerHour(60);
    }

    @Test
    void whoCannotBeHurtGetsNothingAndCostsNoReads() {
        everythingAround();
        body.canBeHurt = false;
        givesNothingAndCostsNoReads(100);

        body.canBeHurt = true;
        assertThat(perHour()).isPositive();
    }

    @Test
    void theDeadGetNothingAndCostNoReads() {
        everythingAround();
        body.dead = true;
        givesNothingAndCostsNoReads(100);
    }

    @Test
    void for60SecondsAfterARespawnTheyGetNothing() {
        everythingAround();
        platform.bodies.revive(player.id());
        givesNothingAndCostsNoReads(60);

        platform.bodies.seconds(1);
        assertThat(quick(player.id())).isPositive();
    }

    private void everythingAround() {
        body.carried = List.of(ORE);
        body.dropped = onTheGround(1);
        body.containers = chest(1);
        place(0, 6);
    }

    private void givesNothingAndCostsNoReads(int seconds) {
        platform.bodies.seconds(seconds);
        assertThat(quick(player.id())).isZero();
        assertThat(body.droppedReads + body.searches + body.blockReads).isZero();
    }

    @Test
    void aFailedReadCostsOnlyThatPlayerTheirDoseAndOnlyWhileItFails() {
        for (String read : List.of("eyes", "block")) { // PlayerReadsTest has the others
            FakeBodies.FakeBody broken = beside("Broken " + read);
            FakeBodies.FakeBody works = beside("Works " + read);
            place(0, 6);
            broken.broken = read;

            platform.bodies.seconds(12);

            assertThat(platform.bodies.failed).as(read).contains(broken.player());
            assertThat(quick(broken.player())).as(read).isZero();
            assertThat(quick(works.player())).as(read).isPositive();
            assertThat(platform.bodies.failed).as(read).doesNotContain(works.player());

            broken.broken = "";
            platform.bodies.seconds(1);
            assertThat(quick(broken.player())).as(read).isPositive();
        }
    }

    @Test
    void aSicknessGoesOnWhileAReadFails() {
        everythingAround();
        platform.radiation.saved.put(player.id(), new Dose(1.5, Stage.FIRST_SICKNESS, 81, 0, 0, false, 0));
        body.broken = "eyes";

        platform.bodies.seconds(1);

        assertThat(radiation.dose(player.id()).value().stageLeft()).isEqualTo(80);
        assertThat(body.slowed).isTrue();
        assertThat(platform.doseLine.of(player.id())).isEqualTo("Radiation: First sickness, 1:20");
        assertThat(platform.bodies.failed).contains(player.id());
    }

    private FakeBodies.FakeBody beside(String name) {
        FakeBodies.FakeBody found =
                platform.bodies.of(platform.players.join(name).id());
        found.carried = List.of(ORE);
        found.dropped = onTheGround(1);
        found.containers = chest(1);
        return found;
    }

    @Test
    void radiationSwitchedOffStopsAllAndCostsNoReads() {
        everythingAround();
        platform.radiation.on = false;
        givesNothingAndCostsNoReads(10);

        platform.radiation.on = true;
        assertThat(perHour()).isPositive();
    }

    @Test
    void itemsAndBlocksSwitchedOffStopsAllAndCostsNoReads() {
        everythingAround();
        platform.radiation.strong = false;
        givesNothingAndCostsNoReads(10);

        platform.radiation.strong = true;
        assertThat(perHour()).isPositive();
    }

    @Test
    void containersSwitchedOffStopsOnlyThem() {
        body.carried = List.of(ORE);
        body.containers = chest(1);
        givesPerHour(2 * THORIUM);

        platform.radiation.containers = false;
        givesPerHour(THORIUM);

        platform.radiation.containers = true;
        givesPerHour(2 * THORIUM);
    }

    @Test
    void thoriumGearGivesNothingUntilItIsSwitchedOn() {
        body.carried = List.of("Armor_Thorium_Chest");
        givesPerHour(0);

        platform.radiation.gear = true;
        givesPerHour(THORIUM);
    }

    @Test
    void sourcesHurtDecidesAboutWhatTheyDoNotCarry() {
        everythingAround();
        givesPerHour(6 + 3 * THORIUM);

        platform.radiation.hurt = SourcesHurt.ONLY_OWNER;
        givesPerHour(THORIUM);

        platform.radiation.hurt = SourcesHurt.WHERE_PVP;
        givesPerHour(THORIUM);
        platform.worlds.pvp.add("home");
        givesPerHour(6 + 3 * THORIUM);
    }

    @Test
    void theyAreWarnedInTheFirstSecondAndLongBeforeAnythingHappensToThem() {
        radiation.registerItem("mymod", 0, "MyMod_Core", Emission.game(Emission.GAMMA, 60));
        body.carried = List.of("MyMod_Core");
        platform.bodies.seconds(1);

        assertThat(platform.doseLine.of(player.id())).contains("Radiation is coming in from", "carried");
        int second = 1;
        while (!body.slowed && body.healthTaken == 0 && second < 3600) {
            platform.bodies.seconds(1);
            second++;
        }

        assertThat(body.slowed).as("the first effect").isTrue();
        assertThat(body.healthTaken).isZero();
        assertThat(second).as("seconds after the first dose").isBetween(40, 3599);
    }

    @Test
    void theLogNamesWhatIsNotTheirsInTheRunningMod() {
        body.containers = chest(1);
        platform.bodies.seconds(2);
        assertThat(platform.log.lines).anyMatch(line -> line.contains("Player") && line.contains(ORE));
    }

    @Test
    void whatWasSeenAroundThemIsForgottenWhenTheyLeave() {
        place(3, 6);
        platform.bodies.seconds(1);
        int reads = body.blockReads;
        assertThat(reads).isPositive();
        platform.bodies.seconds(1);
        assertThat(body.blockReads).as("kept while they stand still").isEqualTo(reads);

        platform.connectedPublisher.publish(new PlayerLeft(player));
        platform.bodies.seconds(1);

        assertThat(body.blockReads).isEqualTo(2 * reads);
    }
}
