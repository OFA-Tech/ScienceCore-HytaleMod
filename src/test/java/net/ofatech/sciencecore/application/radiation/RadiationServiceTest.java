package net.ofatech.sciencecore.application.radiation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.event.DomainEvent;
import net.ofatech.sciencecore.domain.event.RadiationDoseEnded;
import net.ofatech.sciencecore.domain.event.RadiationDoseStarted;
import net.ofatech.sciencecore.domain.event.RadiationStageChanged;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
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
    private static final RadiationService.Adding NOTHING = new RadiationService.Adding(List.of(), false);
    private static final Emission THORIUM = Emission.game(Emission.GAMMA, 0.1);
    private static final Emission WASTE = Emission.game(Emission.GAMMA, 6);

    private final PlayerId player = PlayerId.of(UUID.randomUUID());
    private final World world = new World();
    private final List<RadiationStageChanged> heard = new ArrayList<>();
    private final List<DomainEvent> doses = new ArrayList<>();
    private final DomainEvent started = new RadiationDoseStarted(player);
    private final DomainEvent ended = new RadiationDoseEnded(player);
    private RadiationService radiation = service();

    @Test
    void anHourOnMarsAddsWhatTheTableSays() {
        world.place = Optional.of(MARS);

        turns(HOUR);

        assertThat(dose().bar()).isCloseTo(5.10, within(0.01));
        assertThat(dose().real()).isCloseTo(MARS / 24, within(1e-9));
    }

    @Test
    void whatReachesAPlayerAddsQuickDoseAtItsRate() {
        world.reaching = List.of(THORIUM);

        turns(HOUR);

        assertThat(dose().quick()).isCloseTo(0.1, within(1e-6));
        assertThat(dose().real()).as("never turned into slow dose").isZero();
        assertThat(radiation.comingIn(player)).isTrue();

        world.reaching = List.of();
        turns(1);
        assertThat(radiation.comingIn(player)).isFalse();
        turns(5 * 60);
        assertThat(dose().quick()).as("gone soon after it is put away").isZero();
    }

    @Test
    void suitAndRaceEachCountOnceForQuickDose() {
        world.reaching = List.of(Emission.game(Emission.GAMMA, 0.2));
        world.suit = 0.5;
        turns(HOUR);
        assertThat(dose().quick()).isCloseTo(0.1, within(1e-6));

        radiation.clear(player);
        world.rating = new RadiationAnswers.Rating(Optional.of(2.0), false);
        turns(HOUR);
        assertThat(dose().quick()).isCloseTo(0.2, within(1e-6));
    }

    @Test
    void aSuitHelpsAlsoAgainstMoreThanTheMostThatCounts() {
        world.reaching = Collections.nCopies(8, Emission.game(Emission.GAMMA, 60));
        world.suit = 0.5;

        turns(60);

        assertThat(dose().quick()).isCloseTo(0.5, within(1e-6));
    }

    @Test
    void aSuitAndARaceAreAskedForEachKind() {
        world.reaching = List.of(THORIUM, Emission.game("mymod:rays", 0.1));
        world.suit = 1;
        world.suitStops = Emission.GAMMA;

        turns(HOUR);

        assertThat(dose().quick()).isCloseTo(0.1, within(1e-6));
    }

    @Test
    void nothingThatReachesCountsInTheMinuteAfterADeathOrForWhoCannotBeHurt() {
        world.reaching = List.of(WASTE);
        radiation.revive(player);
        turns(60);
        assertThat(dose().quick()).isZero();
        turns(1);
        assertThat(dose().quick()).isPositive();

        radiation.clear(player);
        world.canBeHurt = false;
        turns(HOUR);
        assertThat(dose().quick()).isZero();
    }

    @Test
    void whatAddsDoseIsTheEightStrongestAndThePlace() {
        List<Emission> many = new ArrayList<>(Collections.nCopies(8, THORIUM));
        many.add(Emission.game(Emission.GAMMA, 0.01));
        many.add(WASTE);
        world.reaching = many;
        world.place = Optional.of(MARS);

        turns(1);

        assertThat(Reaching.emissions(radiation.adding(player).strong()))
                .hasSize(8)
                .startsWith(WASTE)
                .doesNotContain(Emission.game(Emission.GAMMA, 0.01));
        assertThat(radiation.adding(player).place()).isTrue();

        world.reaching = List.of();
        world.place = Optional.of(0.0);
        turns(1);
        assertThat(radiation.adding(player)).isEqualTo(NOTHING);
    }

    @Test
    void aDoseStartsOnceAndEndsAfterTenSecondsWithoutOne() {
        turns(5);
        assertThat(doses).isEmpty();

        world.reaching = List.of(THORIUM);
        turns(1);
        assertThat(doses).containsExactly(started);
        turns(100);
        world.reaching = List.of();
        turns(9);
        assertThat(doses).containsExactly(started);

        turns(1);
        assertThat(doses).containsExactly(started, ended);
        turns(100);
        assertThat(doses).containsExactly(started, ended);
    }

    @Test
    void atTheEdgeOfASourceTheEventsDoNotFlicker() {
        for (int i = 0; i < 100; i++) {
            world.reaching = List.of(THORIUM);
            turns(1);
            world.reaching = List.of();
            turns(9);
        }

        assertThat(doses).containsExactly(started);
    }

    @Test
    void fromASourceToAPlaceIsOneDoseAndADoseAllAtOnceIsNone() {
        radiation.add(player, 1);
        turns(1);
        assertThat(doses).isEmpty();

        world.reaching = List.of(THORIUM);
        turns(1);
        world.reaching = List.of();
        world.place = Optional.of(MARS);
        turns(100);
        assertThat(doses).containsExactly(started);
    }

    @Test
    void aDoseAlsoEndsForWhoGetsNoneAnyMoreAndForWhoLeaves() {
        world.reaching = List.of(THORIUM);
        List<Runnable> none = List.of(() -> world.canBeHurt = false, () -> world.on = false, () -> world.dead = true);
        for (Runnable reason : none) {
            world.canBeHurt = true;
            world.on = true;
            world.dead = false;
            doses.clear();
            turns(1);
            reason.run();
            turns(10);
            assertThat(doses).containsExactly(started, ended);
        }
        world.dead = false;
        doses.clear();
        turns(1);

        radiation.leave(player);
        radiation.leave(player);

        assertThat(doses).containsExactly(started, ended);
    }

    @Test
    void whoNeverTookADoseLeavesWithoutAnEvent() {
        turns(1);

        radiation.leave(player);

        assertThat(doses).isEmpty();
    }

    @Test
    void whatASuitStopsWholeDoesNotAddDose() {
        Emission rays = Emission.game("mymod:rays", 0.1);
        world.reaching = List.of(THORIUM, rays);
        world.place = Optional.of(MARS);
        world.suit = 1;
        world.suitStops = Emission.GAMMA;
        turns(1);
        assertThat(Reaching.emissions(radiation.adding(player).strong())).containsExactly(rays);

        world.suitStops = RadiationService.COSMIC;
        turns(1);
        assertThat(radiation.adding(player).place()).isFalse();
        assertThat(radiation.adding(player).strong()).hasSize(2);
    }

    @Test
    void nothingAddsDoseToWhoGetsNone() {
        world.reaching = List.of(WASTE);
        world.place = Optional.of(MARS);
        List<Runnable> none = List.of(
                () -> world.canBeHurt = false,
                () -> world.on = false,
                () -> world.dead = true,
                () -> radiation.revive(player));
        for (Runnable reason : none) {
            world.canBeHurt = true;
            world.on = true;
            world.dead = false;
            turns(1);
            assertThat(radiation.adding(player).strong()).hasSize(1);
            reason.run();
            turns(1);
            assertThat(radiation.adding(player)).isEqualTo(NOTHING);
        }
    }

    @Test
    void hotWasteKillsWhoKeepsItAndNobodyRecoversWhileItComesIn() {
        world.reaching = List.of(WASTE);
        turns(100 * 60 - 1);
        assertThat(world.health).isPositive();
        assertThat(dose().stage()).isEqualTo(Stage.ILLNESS);

        turns(2);

        assertThat(world.health).isZero();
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
    void theStagesSlowAndTakeHealingAwayInOrder() {
        radiation.add(player, 1);

        turns(31);
        assertThat(world.slowed).isTrue();
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);
        turns(120);
        assertThat(world.slowed).isFalse();
        turns(600);
        assertThat(radiation.healing(player)).isEqualTo(new Healing(0, Healing.Cause.ILLNESS));
        turns(600);
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);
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
    void aFullBarHalvesHealingUntilItIsUnderHalf() {
        radiation.change(player, dose -> dose.withBar(Dose.FULL_BAR));
        assertThat(radiation.healing(player)).isEqualTo(new Healing(0.5, Healing.Cause.SLOW_DOSE));

        radiation.change(player, dose -> dose.withBar(50));
        assertThat(radiation.healing(player).weakened()).isTrue();
        radiation.change(player, dose -> dose.withBar(49));
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);
    }

    @Test
    void theIllnessCountsMoreThanAFullBar() {
        world.saved.put(player, new Dose(5, Stage.ILLNESS, 100, 60, Dose.FULL_BAR, true, 0));

        assertThat(radiation.healing(player)).isEqualTo(new Healing(0, Healing.Cause.ILLNESS));
    }

    @Test
    void healingIsWholeWhileThePlayerCannotBeHurtAndAfterADeath() {
        world.saved.put(player, new Dose(5, Stage.ILLNESS, 100, 60, 80, false, 0));
        world.canBeHurt = false;
        turns(1);
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);

        world.canBeHurt = true;
        turns(1);
        assertThat(radiation.healing(player).share()).isZero();
        radiation.revive(player);
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);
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

    @ParameterizedTest
    @ValueSource(ints = {10, 100, 500, 1000, 1349})
    void theSicknessWaitsWhileThePlayerCannotBeHurtAndThenGoesOn(int sickFor) {
        radiation.add(player, 10);
        turns(sickFor);
        Dose before = dose();
        float health = world.health;

        world.canBeHurt = false;
        world.reaching = List.of(WASTE);
        turns(2 * HOUR);
        assertThat(dose()).isEqualTo(before);
        assertThat(world.health).isEqualTo(health);
        assertThat(world.slowed).isFalse();

        world.canBeHurt = true;
        world.reaching = List.of();
        turns(1348 - sickFor);
        assertThat(world.health).as("not sooner than without the wait").isPositive();
        turns(3);
        assertThat(world.health).as("and not saved by it").isZero();
    }

    @Test
    void leavingDuringTheWaitNeitherLosesTheSicknessNorSkipsTime() {
        radiation.add(player, 10);
        turns(1000);
        Dose before = dose();
        world.canBeHurt = false;
        turns(30);

        radiation.leave(player);
        radiation = service();
        turns(HOUR);

        assertThat(dose()).isEqualTo(before);
        assertThat(world.saved).containsEntry(player, before);
    }

    @Test
    void theGameBarStillFallsWhileTheSicknessWaits() {
        world.saved.put(player, new Dose(5, Stage.ILLNESS, 100, 60, 80, false, 7));
        world.canBeHurt = false;

        turns(HOUR);

        assertThat(dose().bar()).isCloseTo(80 - Rules.DEFAULT.fall(), within(1e-6));
        assertThat(dose().stageLeft()).isEqualTo(100);
        assertThat(dose().real()).isEqualTo(7);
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

    @ParameterizedTest
    @ValueSource(floats = {0.0004f, 0.5f, 1.5f, 99.5f})
    void aDeadlyIllnessTakesTheLastPartOfAPointAtItsEnd(float health) {
        world.health = health;
        radiation.add(player, 10);

        turns(30 + 120 + 600 + 598);
        assertThat(world.health).isPositive();
        turns(3);

        assertThat(world.health).isZero();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0125, 0.333, 1.0007})
    void aDeadlyIllnessOfAnyLengthTakesTheLastPartOfAPoint(double length) {
        world.rules = new Rules(290, 3, 1, length, true);
        world.health = 0.5f;
        radiation.add(player, 10);

        turns(1400);

        assertThat(world.health).isZero();
    }

    @Test
    void reachingADeadlyDoseAfterTheIllnessIsOverTakesTheLastPartOfAPoint() {
        world.saved.put(player, new Dose(9.9, Stage.ILLNESS, 0, 60, 0, false, 0));
        world.health = 0.5f;
        turns(1);
        assertThat(world.health).isEqualTo(0.5f);

        radiation.add(player, 0.1);
        turns(1);

        assertThat(world.health).isZero();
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
        radiation.change(player, dose -> dose.withBar(Dose.FULL_BAR));
        turns(40);
        assertThat(world.slowed).isTrue();
        Dose before = dose();

        world.on = false;
        radiation.add(player, 1);
        turns(HOUR);

        assertThat(world.slowed).isFalse();
        assertThat(radiation.healing(player)).isEqualTo(Healing.FULL);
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
            radiation.turn(world, world.reaching.stream().map(this::carried).toList());
        }
    }

    private Reaching carried(Emission emission) {
        return new Reaching(emission, Reaching.From.CARRIED, "Waste", Optional.empty(), Optional.of(player));
    }

    private RadiationService service() {
        return new RadiationService(world, world, world, new EventPublisher() {
            @Override
            public <E extends DomainEvent> E publish(E event) {
                if (event instanceof RadiationStageChanged stage) {
                    heard.add(stage);
                } else {
                    doses.add(event);
                }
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
        private List<Emission> reaching = List.of();
        private double suit;
        private String suitStops = "";
        private Rating rating = new Rating(Optional.empty(), false);
        private boolean dead;
        private boolean canBeHurt = true;
        private float most = 100;
        private float health = most;
        private final WholeHits hits = new WholeHits();
        private boolean slowed;

        @Override
        public List<Text> notes(PlayerId player) {
            return List.of();
        }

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
        public List<String> carried() {
            return List.of();
        }

        @Override
        public List<Bodies.Dropped> dropped(int most) {
            return List.of();
        }

        @Override
        public List<Bodies.Container> containers() {
            return List.of();
        }

        @Override
        public Bodies.Eyes eyes() {
            throw new AssertionError("the service does not look around");
        }

        @Override
        public Optional<Bodies.Block> block(BlockSpot spot) {
            throw new AssertionError("the service does not look around");
        }

        @Override
        public void takeHealth(double share, double floor) {
            health = Math.max(0, health - hits.next(health, most, share, floor));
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
        public boolean strongSources() {
            return true;
        }

        @Override
        public boolean containersRadiate() {
            return true;
        }

        @Override
        public SourcesHurt sourcesHurt() {
            return SourcesHurt.EVERYONE;
        }

        @Override
        public boolean guardsAllow(PlayerId victim, Optional<PlayerId> owner) {
            return true;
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
            return suitStops.isEmpty() || suitStops.equals(kind) ? suit : 0;
        }

        @Override
        public Rating rating(PlayerId who, String kind) {
            return rating;
        }
    }
}
