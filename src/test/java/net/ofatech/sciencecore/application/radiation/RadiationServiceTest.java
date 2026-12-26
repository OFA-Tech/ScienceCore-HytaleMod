package net.ofatech.sciencecore.application.radiation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.sciencecore.domain.event.DomainEvent;
import net.ofatech.sciencecore.domain.event.RadiationStageChanged;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.model.radiation.WholeHits;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.game.DoseStore;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RadiationServiceTest {

    private static final double MARS = 0.67;
    private static final int HOUR = 3600;

    private final PlayerId player = PlayerId.of(UUID.randomUUID());
    private final World world = new World();
    private final List<RadiationStageChanged> heard = new ArrayList<>();
    private RadiationService radiation = service();

    @Test
    void anHourOnMarsAddsWhatTheTableSays() {
        world.place = Optional.of(MARS);

        turns(HOUR);

        assertThat(dose().bar()).isCloseTo(5.10, within(0.01));
        assertThat(dose().real()).isCloseTo(MARS / 24, within(1e-9));
    }

    @Test
    void anUnknownPlaceAddsNothingAndIsNotZero() {
        turns(HOUR);

        assertThat(dose()).isEqualTo(Dose.NONE);
        assertThat(radiation.placeRate(player)).isEmpty();
        world.place = Optional.of(0.0);
        assertThat(radiation.placeRate(player)).contains(0.0);
    }

    @Test
    void suitAndRaceEachCountOnce() {
        world.place = Optional.of(MARS);
        world.suit = 0.5;
        world.rating = new RadiationAnswers.Rating(Optional.of(2.0), false);

        turns(HOUR);

        assertThat(dose().bar()).isCloseTo(5.10, within(0.01));
    }

    @Test
    void anImmunePlayerStaysImmuneWhileTheAnswerFails() {
        world.place = Optional.of(MARS);
        world.rating = new RadiationAnswers.Rating(Optional.of(0.0), false);
        turns(1);

        world.rating = new RadiationAnswers.Rating(Optional.empty(), true);
        turns(HOUR);
        assertThat(dose().real()).isZero();

        radiation.leave(player);
        turns(HOUR);
        assertThat(dose().real()).as("no good answer since they joined").isPositive();
    }

    @Test
    void theIllnessKillsFromTenGrayAndStopsAtATenthBelow() {
        assertThat(healthAfterIllness(10)).isZero();
        assertThat(healthAfterIllness(9.9)).isCloseTo(0.1, within(1e-6));
        world.rules = new Rules(290, 3, 1, 1, false);
        assertThat(healthAfterIllness(10)).isCloseTo(0.1, within(1e-6));
    }

    @Test
    void theStagesSlowAndStopHealingInOrder() {
        radiation.add(player, 1);

        turns(31);
        assertThat(world.slowed).isTrue();
        assertThat(world.healingStopped).isFalse();
        turns(120);
        assertThat(world.slowed).isFalse();
        turns(600);
        assertThat(world.healingStopped).isTrue();
        turns(600);
        assertThat(world.healingStopped).isFalse();
        assertThat(heard)
                .extracting(RadiationStageChanged::now)
                .containsExactly(
                        Stage.BEFORE_SICKNESS, Stage.FIRST_SICKNESS, Stage.FALSE_RECOVERY, Stage.ILLNESS, Stage.NONE);
    }

    @Test
    void aDoseLateInTheIllnessPutsRecoveryOff() {
        radiation.add(player, 1);
        turns(1340);
        radiation.add(player, 0.1);

        turns(30);
        assertThat(dose().stage()).isEqualTo(Stage.ILLNESS);
        turns(60);
        assertThat(dose().stage()).isEqualTo(Stage.NONE);
    }

    @Test
    void aFullBarStopsHealingEveryOtherSecond() {
        world.saved.put(player, new Dose(0, Stage.NONE, 0, 0, Dose.FULL_BAR, true, 0));
        int stopped = 0;
        for (int i = 0; i < 100; i++) {
            turns(1);
            stopped += world.healingStopped ? 1 : 0;
        }

        assertThat(stopped).isEqualTo(50);
        assertThat(world.health).isEqualTo(world.most);
    }

    @Test
    void whoCannotBeHurtGetsNoDoseAndLosesNoHealth() {
        world.place = Optional.of(MARS);
        world.canBeHurt = false;
        turns(1);
        radiation.add(player, 10);
        assertThat(dose()).isEqualTo(Dose.NONE);

        turns(2 * HOUR);
        assertThat(dose()).isEqualTo(Dose.NONE);

        world.canBeHurt = true;
        world.place = Optional.empty();
        turns(HOUR);
        assertThat(dose()).isEqualTo(Dose.NONE);
        assertThat(world.health).isEqualTo(world.most);

        radiation.add(player, 1);
        assertThat(dose().quick()).isEqualTo(1);
    }

    @Test
    void anAdminCanStillSetTheDoseOfWhoCannotBeHurt() {
        world.canBeHurt = false;
        turns(1);

        radiation.change(player, dose -> dose.withQuick(2));

        assertThat(dose().quick()).isEqualTo(2);
    }

    @Test
    void quickDoseIsRefusedInTheMinuteAfterADeath() {
        radiation.revive(player);
        turns(59);
        radiation.add(player, 10);
        assertThat(dose()).isEqualTo(Dose.NONE);

        turns(1);
        radiation.add(player, 10);
        assertThat(dose().quick()).isEqualTo(10);
    }

    @ParameterizedTest
    @ValueSource(floats = {1, 20, 100, 120, 133, 200, 999})
    void aDeadlyDoseKillsWhateverTheMostHealthIs(float most) {
        world.most = most;

        assertThat(healthAfterIllness(10)).isZero();
    }

    @Test
    void healingUpInTheIllnessSavesNobodyFromADeadlyDose() {
        world.health = world.most;
        radiation.add(player, 10);
        turns(30 + 120 + 600 + 599);
        world.health = world.most;

        turns(5);

        assertThat(world.health).isZero();
    }

    @Test
    void medicineInTheIllnessSavesFromADeadlyDose() {
        radiation.add(player, 10);
        turns(30 + 120 + 600 + 599);
        radiation.change(player, dose -> dose.treated(1));

        turns(5);

        assertThat(world.health).isPositive();
    }

    @Test
    void deathClearsAllButTheRealRecordAndGivesAMinute() {
        world.saved.put(player, new Dose(5, Stage.ILLNESS, 100, 60, 80, false, 7));
        world.place = Optional.of(MARS);
        turns(1);
        world.dead = true;
        turns(5);
        assertThat(world.healingStopped).isFalse();

        world.dead = false;
        radiation.revive(player);
        double real = dose().real();
        turns(60);
        assertThat(dose()).isEqualTo(new Dose(0, Stage.NONE, 0, 0, 0, false, real));

        turns(1);
        assertThat(dose().real()).isGreaterThan(real);
    }

    @Test
    void theDoseWaitsWhileThePlayerIsAway() {
        radiation.add(player, 1);
        turns(100);
        Dose before = dose();

        radiation.leave(player);
        assertThat(world.saved).containsEntry(player, before);

        radiation = service();
        assertThat(dose()).isEqualTo(before);
    }

    @Test
    void aCrashCostsAtMostAMinute() {
        world.place = Optional.of(MARS);

        turns(60);

        assertThat(world.saved.get(player)).isEqualTo(dose());
    }

    @Test
    void switchedOffDoesNothingAndLetsGo() {
        radiation.add(player, 1);
        turns(40);
        assertThat(world.slowed).isTrue();
        Dose before = dose();

        world.on = false;
        radiation.add(player, 1);
        turns(HOUR);

        assertThat(world.slowed).isFalse();
        assertThat(world.healingStopped).isFalse();
        assertThat(dose()).isEqualTo(before);
    }

    private double healthAfterIllness(double gray) {
        world.health = world.most;
        radiation.clear(player);
        radiation.add(player, gray);
        turns(30 + 120 + 600 + 600 + 5);
        return (double) world.health / world.most;
    }

    private Dose dose() {
        return radiation.dose(player);
    }

    private void turns(int seconds) {
        for (int i = 0; i < seconds; i++) {
            radiation.turn(world);
        }
    }

    private RadiationService service() {
        return new RadiationService(world, world, world, new EventPublisher() {
            @Override
            public <E extends DomainEvent> E publish(E event) {
                heard.add((RadiationStageChanged) event);
                return event;
            }
        });
    }

    /** One player's body, its save, the settings and the other mods. */
    private final class World implements Bodies.Body, DoseStore, RadiationSettings, RadiationAnswers {

        private final Map<PlayerId, Dose> saved = new HashMap<>();
        private boolean on = true;
        private Rules rules = Rules.DEFAULT;
        private Optional<Double> place = Optional.empty();
        private double suit;
        private Rating rating = new Rating(Optional.empty(), false);
        private boolean dead;
        private boolean canBeHurt = true;
        private float most = 100;
        private float health = most;
        private final WholeHits hits = new WholeHits();
        private boolean healingStopped;
        private boolean slowed;

        @Override
        public PlayerId player() {
            return player;
        }

        @Override
        public boolean dead() {
            return dead;
        }

        @Override
        public boolean canBeHurt() {
            return canBeHurt;
        }

        @Override
        public void takeHealth(double share, double floor) {
            health = Math.max(0, health - hits.next(health, most, share, floor));
        }

        @Override
        public void stopHealing(boolean stop) {
            healingStopped = stop;
        }

        @Override
        public void slow(boolean slow) {
            slowed = slow;
        }

        @Override
        public Optional<Dose> read(PlayerId who) {
            return Optional.ofNullable(saved.get(who));
        }

        @Override
        public void write(PlayerId who, Dose dose) {
            saved.put(who, dose);
        }

        @Override
        public boolean on() {
            return on;
        }

        @Override
        public boolean gearRadiates() {
            return false;
        }

        @Override
        public Rules rules() {
            return rules;
        }

        @Override
        public Optional<Double> place(PlayerId who) {
            return place;
        }

        @Override
        public double suit(PlayerId who, String kind) {
            return suit;
        }

        @Override
        public Rating rating(PlayerId who, String kind) {
            return rating;
        }
    }
}
