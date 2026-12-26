package net.ofatech.sciencecore.domain.ports.game;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Healing;

/** The bodies of the players online and what they carry. The only way this mod touches health, healing and speed. */
public interface Bodies {

    /** Runs once a second for each player online, on the thread of their world. */
    void everySecond(Consumer<Body> turn);

    /** Runs when a player is back after a death. */
    void onRevived(Consumer<PlayerId> listener);

    /**
     * Weakens what food, potions and other items and effects heal. A respawn and an admin's command heal as always.
     *
     * @param healing asked on the thread of the player's world, each time something healed them
     */
    void weakenHealing(Function<PlayerId, Healing> healing);

    /** Call it when a player leaves. */
    void forget(PlayerId player);

    /** Where a player looks from. */
    record Eyes(String world, double x, double y, double z) {}

    /**
     * What is in one block.
     *
     * @param itemId empty if there is no block
     * @param full whether it fills the whole block, unlike a door, a plant or glass
     * @param liquidId empty if there is no liquid
     */
    record Block(String itemId, boolean full, String liquidId) {}

    /** One stack on the ground and the block it lies in. */
    record Dropped(String itemId, BlockSpot spot) {}

    /** What is in one container block, by item id of each stack. */
    record Contents(BlockSpot spot, List<String> stacks) {}

    /** One loaded container block, equal to itself in a later second. Only to be used on the thread of its world. */
    interface Container {

        /** Empty if it cannot be read now: broken, unloaded or not filled by the game yet. Never loads land. */
        Optional<Contents> look();
    }

    /** One player's body, only to be used during its turn. */
    interface Body {

        PlayerId player();

        boolean dead();

        /** False in creative mode and for everybody else the game does not let be hurt. */
        boolean canBeHurt();

        /** The item id of each stack in the hotbar, storage, backpack, utility and armour slots. */
        List<String> carried();

        /** The stacks on the ground within reach of radiation, nearest first, and never more than {@code most}. */
        List<Dropped> dropped(int most);

        /** The loaded container blocks within reach of radiation, in no order and without looking into them. */
        List<Container> containers();

        Eyes eyes();

        /** Empty if that land is not loaded; it is never loaded for this. */
        Optional<Block> block(BlockSpot spot);

        /**
         * Takes health that armour does not protect.
         *
         * @param share of full health
         * @param floor share of full health below which nothing more is taken; 0 can kill
         */
        void takeHealth(double share, double floor);

        /** Holds for a few seconds, so it ends by itself if the turns ever stop. */
        void slow(boolean slow);
    }
}
