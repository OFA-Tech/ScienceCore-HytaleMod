package net.ofatech.sciencecore.domain.science;

/**
 * How much of a mix one gas can be, from 0 to 1. Both ends are the same when it is known.
 *
 * @since API 1.0.0
 */
public record GasShare(double least, double most) {

    public boolean isKnown() {
        return least == most;
    }
}
