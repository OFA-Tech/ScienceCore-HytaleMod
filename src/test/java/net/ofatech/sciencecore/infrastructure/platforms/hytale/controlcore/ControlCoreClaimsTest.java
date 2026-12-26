package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.ofatech.controlcore.api.ClaimsApi;
import net.ofatech.controlcore.domain.model.claim.ClaimInfo;
import net.ofatech.sciencecore.domain.model.PlayerId;
import org.junit.jupiter.api.Test;

class ControlCoreClaimsTest {

    private final PlayerId victim = PlayerId.of(UUID.randomUUID());
    private final PlayerId other = PlayerId.of(UUID.randomUUID());
    /** Who may build in the one claim, at x 5 and z 7 of "home". */
    private final Set<UUID> builders = new HashSet<>();

    private Optional<ClaimsApi.Problem> problem = Optional.empty();

    private final ControlCoreClaims claims = new ControlCoreClaims((ClaimsApi) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[] {ClaimsApi.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "problem" -> problem;
                case "at" ->
                    claimed(args[0], args[1], args[2])
                            ? Optional.of(new ClaimInfo("Base", Optional.empty(), false, Optional.empty()))
                            : Optional.empty();
                case "mayBuild" ->
                    !claimed(args[1], args[2], args[3])
                            || builders.contains(((net.ofatech.controlcore.domain.model.PlayerId) args[0]).value());
                default -> throw new UnsupportedOperationException(method.getName());
            }));

    private static boolean claimed(Object world, Object x, Object z) {
        return world.equals("home") && x.equals(5) && z.equals(7);
    }

    private boolean inTheClaim(Optional<PlayerId> owner) {
        return claims.letHurt(victim, "home", 5, 7, owner);
    }

    @Test
    void onFreeLandSourcesHurt() {
        assertThat(claims.letHurt(victim, "home", 7, 5, Optional.of(other))).isTrue();
        assertThat(claims.letHurt(victim, "home", 7, 5, Optional.empty())).isTrue();
    }

    @Test
    void inAClaimOnlySourcesOfWhoMayBuildThereHurt() {
        builders.add(victim.value());
        assertThat(inTheClaim(Optional.of(other))).isFalse();

        builders.add(other.value());
        assertThat(inTheClaim(Optional.of(other))).isTrue();
    }

    @Test
    void sourcesOfNobodyKnownDoNotHurtPeopleAtHome() {
        assertThat(inTheClaim(Optional.empty())).as("a stranger there").isTrue();

        builders.add(victim.value());
        assertThat(inTheClaim(Optional.empty())).as("at home").isFalse();
    }

    @Test
    void claimsThatCannotBeReadProtectEverywhere() {
        for (ClaimsApi.Problem one : ClaimsApi.Problem.values()) {
            problem = Optional.of(one);
            assertThat(claims.letHurt(victim, "home", 7, 5, Optional.of(other)))
                    .as("%s", one)
                    .isFalse();
            assertThat(claims.letHurt(victim, "home", 7, 5, Optional.empty()))
                    .as("%s", one)
                    .isFalse();
        }
    }
}
