package net.ofatech.sciencecore.domain.science;

import java.util.Optional;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Sunlight, how light bends, how thin lenses and curved mirrors form images, and how discs in the sky look and cover each other.
 *
 * @since API 1.0.0
 */
public final class Light {

    Light() {}

    /**
     * Sunlight at a distance: L / (4 pi d^2). Source: NASA, "The Inverse Square Law of Light".
     *
     * @param luminosity W the star gives off
     * @param distance m
     * @return W/m2 on a surface that faces the star
     */
    public double sunlight(double luminosity, double distance) {
        double d = Guard.aboveZero(distance, "distance");
        return Guard.aboveZero(luminosity, "luminosity") / (4 * Math.PI * (d * d));
    }

    /**
     * Half the width a ball has in the sky: asin(r / d). Source: geometry, the right triangle between the eye,
     * the middle of the ball and the edge of what is seen.
     *
     * @param radius of the ball, in any unit
     * @param distance to its centre, in the same unit; not inside the ball
     * @return radians
     */
    public double apparentRadius(double radius, double distance) {
        double share = Guard.aboveZero(radius, "radius") / Guard.aboveZero(distance, "distance");
        if (share > 1) {
            throw new DomainException("distance must not be inside the ball: " + distance + " is less than " + radius);
        }
        return Math.asin(share);
    }

    /**
     * Share of one disc that another covers: the two circle segments they have in common. Source: geometry, the law of
     * cosines. For the Sun and the Moon this is what NASA's eclipse glossary calls obscuration.
     *
     * @param disc radius of the disc that is covered, in any unit
     * @param cover radius of the disc in front, in the same unit
     * @param apart distance between their middles, in the same unit
     * @return from 0 to 1
     */
    public double covered(double disc, double cover, double apart) {
        Guard.aboveZero(disc, "disc");
        Guard.aboveZero(cover, "cover");
        Guard.zeroOrMore(apart, "apart");
        if (apart >= disc + cover) {
            return 0;
        }
        if (apart <= Math.abs(disc - cover)) {
            return Math.min(1, cover * cover / (disc * disc));
        }
        double one = angle(disc, cover, apart);
        double two = angle(cover, disc, apart);
        double shared = disc * disc * (one - Math.sin(2 * one) / 2) + cover * cover * (two - Math.sin(2 * two) / 2);
        return Math.clamp(shared / (Math.PI * disc * disc), 0.0, 1.0);
    }

    /** Rounding can push the cosine just past 1 when the discs barely touch. */
    private static double angle(double own, double other, double apart) {
        return Math.acos(Math.clamp((apart * apart + own * own - other * other) / (2 * apart * own), -1.0, 1.0));
    }

    /**
     * Light's speed in a material: light speed divided by the refractive index. Source: Millikan and Gale,
     * "A First Course in Physics", page 365. The book compares with air and this with empty space, about 0.03% apart.
     *
     * @param index refractive index, 1 or more; 1 is empty space
     * @return m/s
     */
    public double speedIn(double index) {
        checkIndex(index, "index");
        return Constants.LIGHT_SPEED / index;
    }

    /**
     * Where a thin converging lens forms the image, for light near its middle: f o / (o - f). Source: Millikan and
     * Gale, "A First Course in Physics", page 373, equation 1, 1/i = 1/f - 1/o, solved for i.
     *
     * @param focalLength m, above 0
     * @param objectDistance m from the lens, above 0
     * @return m from the lens; below 0 when the object is closer than the focal length, so the image is seen through
     *     the lens and not on a screen; empty when it is exactly at the focal length, because there is no image
     */
    public Optional<Double> imageDistance(double focalLength, double objectDistance) {
        Guard.aboveZero(focalLength, "focal length");
        Guard.aboveZero(objectDistance, "object distance");
        if (objectDistance == focalLength) {
            return Optional.empty();
        }
        double result = Calculations.ratio(focalLength, objectDistance, 1, objectDistance - focalLength, 1);
        return Optional.of(Guard.finite(result, "image distance"));
    }

    /**
     * Size of the image a thin lens forms: object size times image distance divided by object distance.
     * Source: Millikan and Gale, "A First Course in Physics", page 374, equation 2.
     *
     * @param objectSize m, 0 or more
     * @param objectDistance m from the lens, above 0
     * @param imageDistance m from the lens; above 0 the image is upside down on a screen, below 0 it is upright and
     *     seen through the lens
     * @return m, 0 or more
     */
    public double imageSize(double objectSize, double objectDistance, double imageDistance) {
        Guard.zeroOrMore(objectSize, "object size");
        Guard.aboveZero(objectDistance, "object distance");
        Guard.finite(imageDistance, "image distance");
        double result = Calculations.ratio(objectSize, Math.abs(imageDistance), 1, objectDistance, 1);
        return result == 0 ? 0 : Guard.finite(result, "image size");
    }

    /**
     * Focal length of a shallow curved mirror, for light near its middle: half its radius. Source: Millikan and Gale,
     * "A First Course in Physics", page 378.
     *
     * @param radius m, of the ball the mirror is a piece of, above 0
     * @return m
     */
    public double mirrorFocalLength(double radius) {
        return Guard.aboveZero(radius, "radius") / 2;
    }

    /**
     * New angle of light that goes through a flat, clear surface: sin(new angle) = sin(angle) index / new index. Angles
     * are from the line at right angles to the surface. Source: Millikan and Mills, "A Short University Course in
     * Electricity, Sound, and Light", page 275, equations 5 and 6.
     *
     * @param angle radians, from 0 to below pi / 2
     * @param index refractive index the light comes from, 1 or more; 1 is empty space
     * @param newIndex refractive index the light goes into, 1 or more
     * @return radians; empty when the light cannot leave, because all of it is reflected
     */
    public Optional<Double> bend(double angle, double index, double newIndex) {
        if (Guard.zeroOrMore(angle, "angle") >= Math.PI / 2) {
            throw new DomainException("angle must be below pi/2 (90 degrees), not " + angle);
        }
        checkIndex(index, "index");
        checkIndex(newIndex, "new index");
        if (index == newIndex) {
            return Optional.of(angle == 0 ? 0 : angle);
        }
        double share = Calculations.ratio(Math.sin(angle), index, 1, newIndex, 1);
        // at the limiting angle rounding lands a few steps beside 1, on either side
        if (Math.abs(share - 1) <= 4 * Math.ulp(1.0)) {
            return Optional.of(Math.PI / 2);
        }
        if (share > 1) {
            return Optional.empty();
        }
        double result = Math.asin(share);
        return Optional.of(result == 0 ? 0 : result);
    }

    private static void checkIndex(double index, String name) {
        if (Guard.finite(index, name) < 1) {
            throw new DomainException(name + " must be 1 or more, not " + index);
        }
    }
}
