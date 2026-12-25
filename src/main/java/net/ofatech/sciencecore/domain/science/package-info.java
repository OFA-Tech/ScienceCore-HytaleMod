/**
 * Science calculations in plain Java. They work without a running server. All values are in SI units: kelvin, pascal,
 * joule, watt, metre, kilogram, second, and radians for angles; {@link net.ofatech.sciencecore.domain.science.Unit}
 * converts others.
 *
 * <p>Impossible input, such as a temperature below 0 K, no mass, or NaN, throws a
 * {@link net.ofatech.sciencecore.domain.guard.DomainException} that names the value. A value you do not know has no
 * number: do not pass 0 for it, skip the calculation.
 */
package net.ofatech.sciencecore.domain.science;
