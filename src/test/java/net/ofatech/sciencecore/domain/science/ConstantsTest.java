package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

/** The two that are worked out here, against the values CODATA prints. */
class ConstantsTest {

    @Test
    void theWorkedOutConstantsMatchThePublishedOnes() {
        assertThat(Constants.GAS).isCloseTo(8.314462618, within(1e-9));
        assertThat(Constants.STEFAN_BOLTZMANN).isCloseTo(5.670374419e-8, within(1e-17));
    }
}
