package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The radiation line on the screen. */
class RadiationLineRuntimeTest extends RuntimeTestBase {

    private static final String NO_LINE = "(no line)";
    private static final double MARS = 0.67;

    private PlayerInfo player;
    private RadiationApi radiation;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        player = platform.players.join("Player");
        platform.bodies.of(player.id());
        radiation = ScienceCoreApi.get().radiation();
    }

    @Test
    void aHealthyPlayerWithNoDoseComingInHasNoLine() {
        assertThat(afterOneSecond()).isEqualTo(NO_LINE);
    }

    @Test
    void aSickPlayerSeesTheStageAndTheTimeLeft() {
        platform.radiation.saved.put(player.id(), new Dose(1.5, Stage.FIRST_SICKNESS, 81, 0, 0, false, 0));

        assertThat(afterOneSecond()).isEqualTo("Radiation: First sickness, 1:20");
    }

    @Test
    void theLineIsThereWhileThePlaceFillsTheBarAndGoesWhenItStops() {
        radiation.setSlow(player.id(), 40);
        platform.radiation.place = Optional.of(MARS);
        assertThat(afterOneSecond()).startsWith("Radiation is coming in from this place: 0 Gy, 40");

        platform.radiation.place = Optional.of(0.0);
        assertThat(afterOneSecond()).isEqualTo(NO_LINE);
    }

    @Test
    void aFullBarThatIsKeptFullStillShowsTheLine() {
        radiation.setSlow(player.id(), Dose.FULL_BAR);
        platform.radiation.place = Optional.of(MARS);

        assertThat(afterOneSecond()).contains("100 of 100 mSv");
    }

    @Test
    void aQuickDoseShowsTheLineOnlyInTheSecondItComesIn() {
        afterOneSecond();
        radiation.setQuick(player.id(), 0.1);
        assertThat(afterOneSecond()).startsWith("Radiation is coming in: 0.1 Gy");
        assertThat(afterOneSecond()).isEqualTo(NO_LINE);
    }

    @Test
    void thereIsNoLineWhileRadiationIsOff() {
        platform.radiation.saved.put(player.id(), new Dose(1.5, Stage.FIRST_SICKNESS, 81, 0, 0, false, 0));
        assertThat(afterOneSecond()).isNotEqualTo(NO_LINE);

        platform.radiation.on = false;

        assertThat(afterOneSecond()).isEqualTo(NO_LINE);
    }

    private String afterOneSecond() {
        platform.bodies.seconds(1);
        return platform.doseLine.of(player.id());
    }
}
