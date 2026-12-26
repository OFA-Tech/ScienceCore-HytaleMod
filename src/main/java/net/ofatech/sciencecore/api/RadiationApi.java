package net.ofatech.sciencecore.api;

import java.util.Optional;
import net.ofatech.sciencecore.domain.event.Subscription;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.result.Result;

/**
 * What radiation has done to the players online. Get it from {@link ScienceCoreApi#radiation()}.
 *
 * <p>There are two doses, and one is never turned into the other: the quick dose of strong sources in Gy, which makes sick,
 * and the slow dose of places in mSv, which fills the game bar.
 *
 * <p>Every call that returns a {@link Result} fails with {@code Radiation.NotOnline} if the player is away.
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
     * How much of what food, potions and other items and effects heal still works, and why it is less. Already taken off
     * for these, also when your mod uses one. Health that your mod changes directly is not weakened reliably: heal with an
     * effect or an item instead.
     *
     * @param player the player
     * @return the share and its cause, or an error such as {@code Radiation.Forbidden}
     */
    Result<Healing> healing(PlayerId player);

    /**
     * Whether radiation sickness stands still for a player now because nothing can hurt them: creative mode, spawn
     * protection, a zone or world without damage and the like. Also told for a player who is not sick, so that your mod can
     * hold its own time with it. Looked at once a second, so it can be a second old, and is false in the first second after
     * a player joins. It says nothing about radiation being switched off or about death.
     *
     * @param player the player
     * @return whether it is on hold, or an error such as {@code Radiation.Forbidden}
     */
    Result<Boolean> onHold(PlayerId player);

    /**
     * The real dose rate where a player is, before suit and race.
     *
     * @param player the player
     * @return mSv per day; empty if it is unknown, which is not the same as 0
     */
    Optional<Double> placeRate(PlayerId player);

    /**
     * What a place's real rate brings into the game bar, at the pace the admins chose. Before suit, race and roofs, and
     * without the bar's fall, see {@link #barFall()}. Show it apart from the real rate. Ask again each time you show it,
     * because the pace can change. While radiation is switched off this is what would come in.
     *
     * @param millisievertPerDay the real rate, 0 or more; an unknown one has no game rate
     * @return mSv per hour played
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the rate is below 0 or not a finite number
     */
    double barRate(double millisievertPerDay);

    /**
     * What the game bar loses all the time, also while dose comes in, as the admins chose. It never goes below 0.
     *
     * @return mSv per hour played, 0 or more
     */
    double barFall();

    /**
     * Says what one stack of a material gives off. Every item linked to the material gets this rate.
     *
     * <p>This is the mod's own entry: {@link #actingFor} does not limit it. Never call it because a player asked.
     *
     * @param modId the mod that says it
     * @param priority the higher one wins; use 0 unless it is meant to replace another mod's
     * @param materialId the material
     * @param emission the kind and the rate, not {@link Emission#NONE}
     * @return close it to take the rate out again
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the id is not {@code modId:name} or the rate is 0
     */
    Subscription registerMaterial(String modId, int priority, String materialId, Emission emission);

    /**
     * Says what one stack of one item gives off. It wins over the rate of the item's material, and counts for armour,
     * tools and weapons whatever the admin chose for thorium gear. {@link Emission#NONE} says that it gives off nothing.
     *
     * <p>This is the mod's own entry: {@link #actingFor} does not limit it. Never call it because a player asked.
     *
     * @param modId the mod that says it
     * @param priority the higher one wins; use 0 unless it is meant to replace another mod's
     * @param itemId the item's id in Hytale
     * @param emission the kind and the rate
     * @return close it to take the rate out again
     */
    Subscription registerItem(String modId, int priority, String itemId, Emission emission);

    /**
     * Says that a block or a machine gives off radiation. Call it when the block is placed and each time its land is loaded.
     * Close it when the block is broken, its land is unloaded or the machine stops. If the block moves, close it and place
     * it anew. A second source at the same spot takes the place of the first, whoever placed it.
     *
     * <p>Sources are not saved. They go away by themselves within 5 seconds after their world or your mod is closed, not
     * when only the land around them is unloaded. Safe to call from any thread. Never call it because a player asked.
     *
     * @param modId the mod that owns the block, as {@code Group:Name} of its manifest
     * @param spot the block
     * @param emission the kind and the rate at 1 block, not {@link Emission#NONE}
     * @param owner who placed the block, for the server log and the setting "Sources hurt"; empty if you do not know. Without
     *     it the source hurts nobody while only owners are hurt
     * @return close it to take the source away; closing it after another source took its place does nothing
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if no such mod is loaded or the rate is 0
     */
    Subscription placeSource(String modId, BlockSpot spot, Emission emission, Optional<PlayerId> owner);

    /**
     * Says how much radiation one block lets through, for example a door of lead. It wins over what ScienceCore works out
     * from the block's material, also for blocks that do not fill their whole space.
     *
     * <p>This is the mod's own entry: {@link #actingFor} does not limit it. Never call it because a player asked.
     *
     * @param modId the mod that says it
     * @param priority the higher one wins; use 0 unless it is meant to replace another mod's
     * @param blockId the block's id in Hytale
     * @param share from 0, which stops everything, to 1, which lets everything through
     * @return close it to take the value out again
     * @throws net.ofatech.sciencecore.domain.guard.DomainException if the share is not a number from 0 to 1
     */
    Subscription registerShield(String modId, int priority, String blockId, double share);

    /**
     * What one stack of a material gives off.
     *
     * @param materialId the material
     * @return the kind and the rate; empty if it is unknown, which is not the same as 0
     */
    Optional<Emission> ofMaterial(String materialId);

    /**
     * What one stack of an item gives off.
     *
     * @param itemId the item's id in Hytale
     * @return the kind and the rate; {@link Emission#NONE} if it gives off nothing; empty if it is unknown
     */
    Optional<Emission> ofItem(String itemId);

    /**
     * Gives quick dose all at once, exactly as much as asked: suit and race are not taken off. Does nothing while radiation
     * is switched off, in the 60 seconds after a respawn, and for whoever cannot be hurt, such as in creative mode. It is
     * still a success then; read the dose to know.
     *
     * <p>The setting "Sources hurt" does not limit it, because it does not say whose dose it is. If a player causes it, such as
     * with a spell, use {@link #add(String, PlayerId, double, Optional)}.
     *
     * @param modId the mod that gives it, for the log
     * @param player the player
     * @param gray above 0, at most 1000
     * @return success, or an error such as {@code Radiation.BadNumber}
     */
    Result<Void> add(String modId, PlayerId player, double gray);

    /**
     * The same for a dose that somebody causes, such as a spell or a thrown item. The setting "Sources hurt" decides whether
     * it counts, as for a block that the owner placed. If it does not, nothing is given and the error is
     * {@code Radiation.Protected}. Where PvP has to be on, that is also so until the player has been in the world for a second.
     *
     * <p>Call it on the thread of the player's world: claims and the {@link RadiationGuard}s of other mods may be asked.
     *
     * @param modId the mod that gives it, for the log
     * @param player the player who gets the dose
     * @param gray above 0, at most 1000
     * @param owner who causes it; empty if you do not know. Without it nobody is hurt while only owners are
     * @return success, or an error such as {@code Radiation.Protected} or {@code Radiation.BadNumber}
     */
    Result<Void> add(String modId, PlayerId player, double gray, Optional<PlayerId> owner);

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
