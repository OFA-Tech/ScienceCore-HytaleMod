package net.ofatech.sciencecore.domain.ports.game;

import java.util.List;
import java.util.function.Consumer;
import net.ofatech.sciencecore.domain.model.PlayerId;

/** The bodies of the players online and what they carry. The only way this mod touches health, healing and speed. */
public interface Bodies {

    /** Runs once a second for each player online, on the thread of their world. */
    void everySecond(Consumer<Body> turn);

    /** Runs when a player is back after a death. */
    void onRevived(Consumer<PlayerId> listener);

    /** Call it when a player leaves. */
    void forget(PlayerId player);

    /** One player's body, only to be used during its turn. */
    interface Body {

        PlayerId player();

        boolean dead();

        /** False in creative mode and for everybody else the game does not let be hurt. */
        boolean canBeHurt();

        /** The item id of each stack in the hotbar, storage, backpack, utility and armour slots. */
        List<String> carried();

        /**
         * Takes health that armour does not protect.
         *
         * @param share of full health
         * @param floor share of full health below which nothing more is taken; 0 can kill
         */
        void takeHealth(double share, double floor);

        /** Holds until it is ended; asked for in every turn, because another mod may end it too. */
        void stopHealing(boolean stop);

        /** Holds for a few seconds, so it ends by itself if the turns ever stop. */
        void slow(boolean slow);
    }
}
