package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.ofatech.controlcore.api.Answers;
import net.ofatech.controlcore.api.ControlCoreEvents;
import net.ofatech.controlcore.api.Link;
import net.ofatech.controlcore.application.links.LinksService;
import net.ofatech.controlcore.application.runtime.LinksApiService;
import net.ofatech.controlcore.application.settings.ModNames;
import net.ofatech.controlcore.application.settings.SettingsRegistry;
import net.ofatech.controlcore.application.text.Texts;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.controlcore.domain.ports.config.SettingLayers;
import net.ofatech.controlcore.domain.ports.config.SettingStore;
import net.ofatech.controlcore.domain.ports.event.EventPublisher;
import net.ofatech.controlcore.domain.ports.game.PlayerData;
import net.ofatech.controlcore.domain.ports.game.PlayerWorlds;
import net.ofatech.controlcore.domain.ports.game.Players;
import net.ofatech.controlcore.domain.ports.mods.ModCatalog;
import net.ofatech.controlcore.domain.ports.system.Log;
import net.ofatech.controlcore.domain.ports.system.Translations;
import net.ofatech.sciencecore.api.PlaceRadiation;
import net.ofatech.sciencecore.api.RadiationGuard;
import net.ofatech.sciencecore.api.RadiationNote;
import net.ofatech.sciencecore.api.RadiationRating;
import net.ofatech.sciencecore.api.RadiationSuit;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers.Rating;
import net.ofatech.sciencecore.fakes.Empty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Asks through ControlCore's own links. */
class ControlCoreRadiationAnswersTest {

    private static final String KIND = "sciencecore:cosmic";

    private final PlayerId player = PlayerId.of(UUID.randomUUID());
    private final LinksService service = new LinksService(
            new SettingsRegistry(
                    Empty.of(SettingStore.class),
                    Empty.of(PlayerData.class),
                    Empty.of(EventPublisher.class),
                    Empty.of(ControlCoreEvents.class),
                    Empty.of(Log.class),
                    new ModNames(),
                    Empty.of(PlayerWorlds.class),
                    Empty.of(Players.class),
                    Empty.of(SettingLayers.class)),
            Empty.of(ModCatalog.class),
            Empty.of(ControlCoreEvents.class),
            null,
            new Texts(Empty.of(Translations.class), Empty.of(Players.class)),
            Empty.of(Log.class));
    private final LinksApiService links = new LinksApiService(service, null);
    private final ControlCoreRadiationAnswers answers = new ControlCoreRadiationAnswers(links);

    @BeforeEach
    void start() throws ReflectiveOperationException {
        // ControlCore calls it from its own package when the server has started.
        var started = LinksService.class.getDeclaredMethod("serverStarted");
        started.setAccessible(true);
        started.invoke(service);
    }

    @Test
    void withoutOtherModsThePlaceIsUnknownAndNothingProtects() {
        assertThat(answers.place(player)).isEmpty();
        assertThat(answers.suit(player, KIND)).isZero();
        assertThat(answers.rating(player, KIND)).isEqualTo(new Rating(Optional.empty(), false));
    }

    @Test
    void whatTheModsSayArrives() {
        offer("places", PlaceRadiation.class, who -> Optional.of(who.equals(player) ? 0.67 : 9));
        offer("suit", RadiationSuit.class, (who, kind) -> kind.equals(KIND) ? 0.5 : 0);
        offer("better-suit", RadiationSuit.class, (who, kind) -> 0.8);
        offer("race", RadiationRating.class, (who, kind) -> Optional.of(kind.equals(KIND) ? 2.0 : 1.0));

        assertThat(answers.place(player)).contains(0.67);
        assertThat(answers.suit(player, KIND)).isEqualTo(0.8);
        assertThat(answers.rating(player, KIND)).isEqualTo(new Rating(Optional.of(2.0), false));
    }

    @Test
    void anUnknownPlaceStaysUnknown() {
        offer("places", PlaceRadiation.class, who -> Optional.empty());

        assertThat(answers.place(player)).isEmpty();
    }

    @Test
    void aRaceAnswerThatFailsIsToldApartFromNone() {
        offer("race", RadiationRating.class, (who, kind) -> {
            throw new IllegalStateException("broken");
        });

        assertThat(answers.rating(player, KIND)).isEqualTo(new Rating(Optional.empty(), true));
    }

    @Test
    void impossibleAnswersAreFailures() {
        offer("places", PlaceRadiation.class, who -> Optional.of(-1.0));
        offer("suit", RadiationSuit.class, (who, kind) -> 1.5);
        offer("race", RadiationRating.class, (who, kind) -> Optional.of(Double.NaN));

        assertThat(answers.place(player)).isEmpty();
        assertThat(answers.suit(player, KIND)).isZero();
        assertThat(answers.rating(player, KIND)).isEqualTo(new Rating(Optional.empty(), true));
        assertThat(failed(PlaceRadiation.class, mod -> mod.millisievertPerDay(player)))
                .as("one bad answer does not switch the link off")
                .isEmpty();
    }

    @Test
    void everyModsNoteArrivesAndAFailingOrSilentModIsLeftOut() {
        assertThat(answers.notes(player)).as("without other mods").isEmpty();
        Text genes = Text.key("helixcore.warning", "Your genes may change.");

        offer("throws", RadiationNote.class, who -> {
            throw new IllegalStateException("broken");
        });
        offer("old", RadiationNote.class, who -> {
            throw new NoClassDefFoundError("gone");
        });
        offer("null", RadiationNote.class, who -> null);
        offer("silent", RadiationNote.class, who -> Optional.empty());
        offer("blank", RadiationNote.class, who -> Optional.of(Text.of(" ")));
        offer("genes", RadiationNote.class, who -> Optional.of(genes).filter(text -> who.equals(player)));
        offer("other", RadiationNote.class, who -> Optional.of(Text.of("Rest.")));

        assertThat(answers.notes(player)).containsExactlyInAnyOrder(genes, Text.of("Rest."));
        assertThat(answers.notes(PlayerId.of(UUID.randomUUID()))).containsExactly(Text.of("Rest."));
    }

    @Test
    void oneGuardThatRefusesIsEnough() {
        PlayerId owner = PlayerId.of(UUID.randomUUID());
        assertThat(answers.guardsAllow(player, Optional.of(owner)))
                .as("without guards")
                .isTrue();

        offer("groups", RadiationGuard.class, (victim, whose) -> !victim.equals(player) || whose.isEmpty());
        offer("kind", RadiationGuard.class, (victim, whose) -> true);

        assertThat(answers.guardsAllow(player, Optional.of(owner))).isFalse();
        assertThat(answers.guardsAllow(owner, Optional.of(player))).isTrue();
        assertThat(answers.guardsAllow(player, Optional.empty())).isTrue();
    }

    @Test
    void aGuardThatFailsRefuses() {
        offer("kind", RadiationGuard.class, (victim, whose) -> true);
        offer("broken", RadiationGuard.class, (victim, whose) -> {
            throw new IllegalStateException("broken");
        });

        assertThat(answers.guardsAllow(player, Optional.empty())).isFalse();
    }

    private <S> List<String> failed(Class<S> service, Function<S, Object> question) {
        Answers<Object> all = links.askAll(service, question);
        return all.failedLinks();
    }

    private <S> void offer(String id, Class<S> service, S provider) {
        links.register(
                new Link("test:" + id, Text.of(id), Text.of(id), List.of(), link -> link.offer(service, 0, provider)));
    }
}
