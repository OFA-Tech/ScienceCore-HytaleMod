package net.ofatech.sciencecore.domain.guard;

public final class Guard {

    private Guard() {}

    public static <T> T notNull(T value, String name) {
        if (value == null) {
            throw new DomainException(name + " must not be null");
        }
        return value;
    }

    public static String notBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new DomainException(name + " must not be blank");
        }
        return value;
    }

    public static double finite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new DomainException(name + " must be a finite number, not " + value);
        }
        return value;
    }

    public static double aboveZero(double value, String name) {
        if (!(finite(value, name) > 0)) {
            throw new DomainException(name + " must be above 0, not " + value);
        }
        return value;
    }

    public static double zeroOrMore(double value, String name) {
        if (finite(value, name) < 0) {
            throw new DomainException(name + " must be 0 or more, not " + value);
        }
        return value;
    }

    public static double atMost(double value, double most, String name) {
        if (finite(value, name) > most) {
            throw new DomainException(name + " must be at most " + most + ", not " + value);
        }
        return value;
    }
}
