package net.ofatech.sciencecore.application.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.ofatech.sciencecore.api.RadiationApi;
import net.ofatech.sciencecore.api.ScienceCoreApi;
import net.ofatech.sciencecore.domain.event.PlayerLeft;
import net.ofatech.sciencecore.domain.event.RadiationCleared;
import net.ofatech.sciencecore.domain.event.RadiationStageChanged;
import net.ofatech.sciencecore.domain.event.RadiationTreated;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.result.Result;
import net.ofatech.sciencecore.fakes.ErrorCode;
import net.ofatech.sciencecore.fakes.FakeBodies;
import net.ofatech.sciencecore.fakes.FakeHistory.Change;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RadiationRuntimeTest extends RuntimeTestBase {

    private PlayerInfo admin;
    private PlayerInfo guest;
    private RadiationApi radiation;

    @BeforeEach
    void start() {
        runtime.setup();
        runtime.start();
        admin = platform.players.join("Admin");
        guest = platform.players.join("Guest");
        platform.deniedNodesFor.put(guest.id(), List.of("settings", "admin"));
        radiation = ScienceCoreApi.get().radiation();
    }

    @Test
    void theWorldsTurnsReachTheDoseAndTheBody() {
        List<Stage> stages = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(RadiationStageChanged.class, event -> stages.add(event.now()));
        var body = platform.bodies.of(guest.id());

        assertThat(radiation.add("mymod", guest.id(), 1).isSuccess()).isTrue();
        platform.bodies.seconds(31);

        assertThat(body.slowed).isTrue();
        assertThat(stages).containsExactly(Stage.BEFORE_SICKNESS, Stage.FIRST_SICKNESS);
    }

    @Test
    void otherModsHearWhetherTheSicknessIsOnHold() {
        FakeBodies.FakeBody body = platform.bodies.of(guest.id());
        for (double gray : new double[] {0, 5}) {
            radiation.setQuick(guest.id(), gray);
            body.canBeHurt = true;
            platform.bodies.seconds(2);
            assertThat(radiation.onHold(guest.id()).value()).as(gray + " Gy").isFalse();

            body.canBeHurt = false;
            platform.bodies.seconds(1);
            Dose held = dose(guest);
            platform.bodies.seconds(5);
            assertThat(radiation.onHold(guest.id()).value()).as(gray + " Gy").isTrue();
            assertThat(dose(guest)).isEqualTo(held);
        }
        assertThat(radiation.actingFor(guest.id()).onHold(guest.id()).value()).isTrue();
        assertThat(ErrorCode.of(radiation.actingFor(guest.id()).onHold(admin.id())))
                .isEqualTo("Radiation.Forbidden");
        assertThat(ErrorCode.of(radiation.onHold(PlayerId.of(UUID.randomUUID()))))
                .isEqualTo("Radiation.NotOnline");

        body.canBeHurt = true;
        platform.bodies.seconds(1);
        assertThat(radiation.onHold(guest.id()).value()).isFalse();
    }

    @Test
    void theHoldIsStillRightWhileRadiationIsOff() {
        FakeBodies.FakeBody body = platform.bodies.of(guest.id());
        platform.bodies.seconds(1);
        platform.radiation.on = false;

        body.canBeHurt = false;
        platform.bodies.seconds(1);
        assertThat(radiation.onHold(guest.id()).value()).isTrue();

        body.canBeHurt = true;
        platform.bodies.seconds(1);
        assertThat(radiation.onHold(guest.id()).value()).isFalse();
    }

    @Test
    void theGameAndOtherModsHearHowMuchHealingIsLeftAndWhy() {
        radiation.setSlow(guest.id(), 100);

        Healing half = new Healing(0.5, Healing.Cause.SLOW_DOSE);
        assertThat(platform.bodies.healing.apply(guest.id())).isEqualTo(half);
        assertThat(radiation.healing(guest.id()).value()).isEqualTo(half);
        assertThat(radiation.actingFor(guest.id()).healing(guest.id()).value()).isEqualTo(half);
        assertThat(ErrorCode.of(radiation.actingFor(guest.id()).healing(admin.id())))
                .isEqualTo("Radiation.Forbidden");
        assertThat(ErrorCode.of(radiation.healing(PlayerId.of(UUID.randomUUID()))))
                .isEqualTo("Radiation.NotOnline");
    }

    @Test
    void aPlacesRealRateIsToldAsTheGameRateOfTheCurrentSettings() {
        assertThat(radiation.barRate(0.67)).isCloseTo(8.10, within(0.005)); // Mars, radiation-design.md 4.2
        assertThat(radiation.barRate(0)).isZero();
        assertThat(radiation.barFall()).isEqualTo(3);

        platform.radiation.rules = new Rules(145, 5, 1, 1, true);

        assertThat(radiation.barRate(0.67)).isCloseTo(4.05, within(0.005));
        assertThat(radiation.actingFor(guest.id()).barRate(0.67)).isCloseTo(4.05, within(0.005));
        assertThat(radiation.barFall()).isEqualTo(5);
    }

    @Test
    void theBarMovesByTheRateAndTheFallThatAreTold() {
        platform.radiation.rules = new Rules(200, 2, 1, 1, true);
        platform.radiation.place = Optional.of(0.67);
        platform.bodies.of(guest.id());

        platform.bodies.seconds(3600);

        assertThat(dose(guest).bar()).isCloseTo(radiation.barRate(0.67) - radiation.barFall(), within(1e-6));
    }

    @Test
    void aRateThatIsNegativeOrNoNumberIsRefused() {
        for (double wrong : new double[] {-0.1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> radiation.barRate(wrong))
                    .as("" + wrong)
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("millisievertPerDay");
        }
    }

    @Test
    void aPlayerBackFromDeathHasNoDose() {
        radiation.setSlow(guest.id(), 40);

        platform.bodies.revive(guest.id());

        assertThat(dose(guest)).isEqualTo(Dose.NONE);
    }

    @Test
    void theDoseIsSavedWhenAPlayerLeavesAndWhenTheServerStops() {
        platform.radiation.place = Optional.of(0.67);
        platform.bodies.of(guest.id());
        platform.bodies.of(admin.id());
        platform.bodies.seconds(10);
        assertThat(platform.radiation.saved).isEmpty();

        platform.connectedPublisher.publish(new PlayerLeft(guest));
        assertThat(platform.radiation.saved).containsOnlyKeys(guest.id());

        runtime.shutdown();
        assertThat(platform.radiation.saved).containsOnlyKeys(guest.id(), admin.id());
    }

    @Test
    void everyoneReadsTheirOwnDoseAndOnlyAdminsReadOthers() {
        radiation.setSlow(guest.id(), 40);
        radiation.setSlow(admin.id(), 20);

        assertThat(ErrorCode.of(radiation.actingFor(guest.id()).dose(guest.id())))
                .isEqualTo("(success)");
        assertThat(radiation.actingFor(guest.id()).dose(guest.id()).value().bar())
                .isEqualTo(40);
        assertThat(radiation.actingFor(admin.id()).dose(guest.id()).value().bar())
                .isEqualTo(40);
        assertThat(ErrorCode.of(radiation.actingFor(guest.id()).dose(admin.id())))
                .isEqualTo("Radiation.Forbidden");
    }

    @Test
    void onlyAdminsChangeADoseAlsoTheirOwn() {
        radiation.setSlow(guest.id(), 40);
        RadiationApi asGuest = radiation.actingFor(guest.id());

        List<Result<Void>> refused = List.of(
                asGuest.add("mymod", guest.id(), 1),
                asGuest.treat("mymod", guest.id(), 1),
                asGuest.setQuick(guest.id(), 0),
                asGuest.setSlow(guest.id(), 0),
                asGuest.clear(guest.id()));

        assertThat(refused)
                .allSatisfy(result -> assertThat(ErrorCode.of(result)).isEqualTo("Radiation.Forbidden"));
        assertThat(dose(guest).bar()).isEqualTo(40);
    }

    @Test
    void whatAnAdminChangesIsInHistoryWithTheOldValue() {
        RadiationApi asAdmin = radiation.actingFor(admin.id());
        platform.history.changes.clear();

        asAdmin.setQuick(guest.id(), 2);
        asAdmin.setSlow(guest.id(), 40);
        asAdmin.clear(guest.id());

        String target = "sciencecore:dose/" + guest.id().value();
        assertThat(platform.history.changes)
                .containsExactly(
                        new Change(
                                Optional.of(admin.id()),
                                target,
                                "Guest: radiation dose",
                                "2 Gy, 40 mSv",
                                "0 Gy, 0 mSv"),
                        new Change(
                                Optional.of(admin.id()),
                                target,
                                "Guest: radiation dose",
                                "2 Gy, 0 mSv",
                                "2 Gy, 40 mSv"),
                        new Change(
                                Optional.of(admin.id()),
                                target,
                                "Guest: radiation dose",
                                "0 Gy, 0 mSv",
                                "2 Gy, 0 mSv"));
    }

    @Test
    void clearingTellsOtherModsAndKeepsTheRealRecord() {
        List<PlayerId> cleared = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(RadiationCleared.class, event -> cleared.add(event.player()));
        platform.radiation.saved.put(guest.id(), new Dose(5, Stage.ILLNESS, 100, 60, 80, false, 7));

        radiation.clear(guest.id());

        assertThat(dose(guest)).isEqualTo(new Dose(0, Stage.NONE, 0, 0, 0, false, 7));
        assertThat(cleared).containsExactly(guest.id());
    }

    @Test
    void medicineTakesTheQuickDoseDownOneRow() {
        radiation.setQuick(guest.id(), 3);

        radiation.treat("mymod", guest.id(), 1);

        assertThat(dose(guest).quick()).isEqualTo(0.7);
    }

    @Test
    void medicineAgainstASicknessIsToldAndCanAlreadyBeReadThen() {
        List<Boolean> told = new ArrayList<>();
        ScienceCoreApi.get()
                .events()
                .subscribe(
                        RadiationTreated.class,
                        event -> told.add(radiation.dose(event.player()).value().treated()));
        radiation.setQuick(guest.id(), 5);

        radiation.treat("mymod", guest.id(), 1);
        assertThat(told).containsExactly(true);

        radiation.treat("mymod", guest.id(), 2);
        assertThat(dose(guest).quick()).isZero();
        assertThat(told).as("also the medicine that ends it").containsExactly(true, false);
    }

    @Test
    void whatIsNoMedicineAgainstASicknessIsNotToldAsOne() {
        List<PlayerId> told = new ArrayList<>();
        ScienceCoreApi.get().events().subscribe(RadiationTreated.class, event -> told.add(event.player()));

        radiation.treat("mymod", guest.id(), 1);
        radiation.setQuick(guest.id(), 0.2);
        radiation.treat("mymod", guest.id(), 1);
        radiation.setQuick(guest.id(), 5);
        radiation.actingFor(guest.id()).treat("mymod", guest.id(), 1);
        radiation.treat("mymod", guest.id(), 0);
        radiation.setQuick(guest.id(), 3);
        assertThat(dose(guest).treated()).isFalse();
        radiation.clear(guest.id());

        assertThat(told).isEmpty();
    }

    @Test
    void theMedicineIsStillKnownAfterARejoinButNotAfterADeath() {
        radiation.setQuick(guest.id(), 5);
        radiation.treat("mymod", guest.id(), 1);

        platform.connectedPublisher.publish(new PlayerLeft(guest));
        assertThat(dose(guest).treated()).isTrue();

        platform.bodies.revive(guest.id());
        radiation.setQuick(guest.id(), 5);
        assertThat(dose(guest).treated()).isFalse();
    }

    @Test
    void severalMedicinesAtOnceWorkLikeOneAfterAnother() {
        radiation.setQuick(guest.id(), 9);
        radiation.treat("mymod", guest.id(), 1);
        radiation.treat("mymod", guest.id(), 1);
        double oneByOne = dose(guest).quick();

        radiation.setQuick(guest.id(), 9);
        radiation.treat("mymod", guest.id(), 2);

        assertThat(dose(guest).quick()).isEqualTo(oneByOne);
    }

    @Test
    void aBarAnAdminFillsHealsSlowlyUntilItIsBelowHalf() {
        radiation.setSlow(guest.id(), 99);
        assertThat(dose(guest).healsSlowly()).isFalse();
        radiation.setSlow(guest.id(), 100);
        assertThat(dose(guest).healsSlowly()).isTrue();
        radiation.setSlow(guest.id(), 50);
        assertThat(dose(guest).healsSlowly()).isTrue();
        radiation.setSlow(guest.id(), 49);
        assertThat(dose(guest).healsSlowly()).isFalse();
    }

    @Test
    void impossibleNumbersAreRefusedAndChangeNothing() {
        List<Supplier<Result<Void>>> calls = new ArrayList<>();
        for (double bad : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY, 1001}) {
            calls.add(() -> radiation.add("mymod", guest.id(), bad));
            calls.add(() -> radiation.setQuick(guest.id(), bad));
            calls.add(() -> radiation.setSlow(guest.id(), bad));
        }
        calls.add(() -> radiation.add("mymod", guest.id(), 0));
        calls.add(() -> radiation.setSlow(guest.id(), 100.1));
        calls.add(() -> radiation.treat("mymod", guest.id(), 0));
        List<Result<Void>> refused = new ArrayList<>();
        assertThatCode(() -> calls.forEach(call -> refused.add(call.get()))).doesNotThrowAnyException();

        assertThat(refused)
                .allSatisfy(result -> assertThat(ErrorCode.of(result)).isEqualTo("Radiation.BadNumber"));
        assertThat(dose(guest)).isEqualTo(Dose.NONE);
    }

    @Test
    void aPlayerWhoIsAwayIsAnErrorAndGetsNoSave() {
        PlayerId away = PlayerId.of(UUID.randomUUID());

        assertThat(ErrorCode.of(radiation.dose(away))).isEqualTo("Radiation.NotOnline");
        assertThat(ErrorCode.of(radiation.setSlow(away, 40))).isEqualTo("Radiation.NotOnline");
        assertThat(platform.radiation.saved).isEmpty();
    }

    @Test
    void anUnknownPlaceIsEmptyAndNotZero() {
        assertThat(radiation.placeRate(guest.id())).isEmpty();
        platform.radiation.place = Optional.of(0.0);
        assertThat(radiation.placeRate(guest.id())).contains(0.0);
    }

    private Dose dose(PlayerInfo player) {
        return radiation.dose(player.id()).value();
    }
}
