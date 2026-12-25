package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.result.Result;

/**
 * What radiation has done to the players online. Get it from {@link ScienceCoreApi#radiation()}.
 *
 * <p>There are two doses, and one is never turned into the other: the quick dose of strong sources in Gy, which makes sick,
 * and the slow dose of places in mSv, which fills the game bar.
 *
 * <p>Every call but {@link #placeRate} fails with {@code Radiation.NotOnline} if the player is away.
 *
 * @since API 1.1.0
 */
public interface RadiationApi {

    /**
     * The same API with one player's rights: everyone may read their own dose, only admins may read others and change
     * any, and History names the player. Without it a mod acts with full rights and History says that a mod did it.
     *
     * @param player the player to act for
     * @return the API limited to that player's rights
     */
    RadiationApi actingFor(PlayerId player);

    /**
     * Both doses, the sickness and the real record.
     *
     * @param player the player
     * @return the dose, or an error such as {@code Radiation.Forbidden}
     */
    Result<Dose> dose(PlayerId player);

    /**
     * The real dose rate where a player is, before suit and race.
     *
     * @param player the player
     * @return mSv per day; empty if it is unknown, which is not the same as 0
     */
    Optional<Double> placeRate(PlayerId player);

    /**
     * Gives quick dose all at once, exactly as much as asked: suit and race are not taken off. Does nothing while radiation
     * is switched off.
     *
     * @param modId the mod that gives it, for the log
     * @param player the player
     * @param gray above 0, at most 1000
     * @return success, or an error such as {@code Radiation.BadNumber}
     */
    Result<Void> add(String modId, PlayerId player, double gray);

    /**
     * Works like medicine: each one takes the quick dose down to the next milder row. The slow dose stays.
     *
     * @param modId the mod that treats, for the log
     * @param player the player
     * @param medicines how many, 1 or more
     * @return success, or an error such as {@code Radiation.BadNumber}
     */
    Result<Void> treat(String modId, PlayerId player, int medicines);

    /**
     * Sets the quick dose, as an admin does. It is in History.
     *
     * @param player the player
     * @param gray from 0 to 1000
     * @return success, or an error such as {@code Radiation.Forbidden} or {@code Radiation.BadNumber}
     */
    Result<Void> setQuick(PlayerId player, double gray);

    /**
     * Sets the game bar of the slow dose, as an admin does. It is in History. The real record stays.
     *
     * @param player the player
     * @param millisievert from 0 to 100
     * @return success, or an error such as {@code Radiation.Forbidden} or {@code Radiation.BadNumber}
     */
    Result<Void> setSlow(PlayerId player, double millisievert);

    /**
     * Takes both doses and the sickness away, as an admin does. It is in History, and publishes
     * {@link net.ofatech.sciencecore.domain.event.RadiationCleared}. The real record stays.
     *
     * @param player the player
     * @return success, or an error such as {@code Radiation.Forbidden}
     */
    Result<Void> clear(PlayerId player);
}
