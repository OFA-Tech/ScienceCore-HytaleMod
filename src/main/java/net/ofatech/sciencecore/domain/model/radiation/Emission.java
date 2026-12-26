package net.ofatech.sciencecore.domain.model.radiation;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.Ids;

/**
 * What one stack or one block gives off. A stack counts once, however many pieces it has. An unknown rate is an empty
 * {@link Optional} and never a number, so 0 is refused. Only {@link #NONE} says that something gives off nothing.
 *
 * @param kind the kind of radiation, {@code modId:key}, for example {@link #GAMMA}
 * @param grayPerHour quick dose at 1 block, in Gy per hour
 * @param source where a real rate comes from; empty for a value made for the game
 * @since API 1.1.0
 */
public record Emission(String kind, double grayPerHour, Optional<String> source) {

    /** Gamma rays. */
    public static final String GAMMA = "sciencecore:gamma";

    private static final String NOTHING = "sciencecore:none";

    /** For an item that is known to give off nothing, such as a sealed container. Not for a rate you do not know. */
    public static final Emission NONE = new Emission(NOTHING, 0, Optional.empty());

    /** Blocks. Nothing gives a dose from further away. */
    public static final double REACH = 16;

    private static final int MOST_SOURCES = 8;
    private static final double MOST = 60;

    /** Checks the values. */
    public Emission {
        kind = Ids.of(kind);
        if (kind.equals(NOTHING)) {
            Guard.atMost(Guard.zeroOrMore(grayPerHour, "grayPerHour"), 0, "grayPerHour");
        } else {
            Guard.aboveZero(grayPerHour, "grayPerHour");
        }
        Guard.notNull(source, "source").ifPresent(text -> Guard.notBlank(text, "source"));
    }

    /**
     * A rate made for the game. Screens say so.
     *
     * @param kind the kind of radiation
     * @param grayPerHour Gy per hour at 1 block, above 0
     * @return the emission
     */
    public static Emission game(String kind, double grayPerHour) {
        return new Emission(kind, grayPerHour, Optional.empty());
    }

    /**
     * A real rate.
     *
     * @param kind the kind of radiation
     * @param grayPerHour Gy per hour at 1 block, above 0
     * @param source where the number comes from
     * @return the emission
     */
    public static Emission real(String kind, double grayPerHour, String source) {
        return new Emission(kind, grayPerHour, Optional.of(source));
    }

    /**
     * The rate at a distance, with nothing in between.
     *
     * @param blocks the distance; closer than 1 counts as 1
     * @return Gy per hour, 0 further away than {@link #REACH}
     */
    public double at(double blocks) {
        double distance = Math.max(1, Guard.zeroOrMore(blocks, "blocks"));
        return distance > REACH ? 0 : grayPerHour / (distance * distance);
    }

    /**
     * What several sources give one player: the 8 strongest, and never more than 60 Gy per hour.
     *
     * @param rates Gy per hour that reach the player, one for each source
     * @return Gy per hour in all
     */
    public static double together(Collection<Double> rates) {
        return Math.min(
                MOST,
                rates.stream()
                        .sorted(Comparator.reverseOrder())
                        .limit(MOST_SOURCES)
                        .mapToDouble(Double::doubleValue)
                        .sum());
    }
}
