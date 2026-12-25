package net.ofatech.sciencecore.domain.model.radiation;

/** How far a radiation sickness has come, in the order in which the stages follow each other. */
public enum Stage {
    NONE(0),
    BEFORE_SICKNESS(30),
    FIRST_SICKNESS(120),
    /** Feels healthy, but the illness still comes. */
    FALSE_RECOVERY(600),
    ILLNESS(600);

    private final int seconds;

    Stage(int seconds) {
        this.seconds = seconds;
    }

    /** How long it lasts at normal length: a game rule. */
    public int seconds() {
        return seconds;
    }
}
