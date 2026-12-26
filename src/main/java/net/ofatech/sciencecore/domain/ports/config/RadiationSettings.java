package net.ofatech.sciencecore.domain.ports.config;

import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;

/** What an admin has chosen, read again in every turn. */
public interface RadiationSettings {

    boolean on();

    /** Whether radioactive items and blocks give a dose at all, also those of other mods. */
    boolean strongSources();

    Rules rules();

    /** Whether armour, tools and weapons of a radioactive metal give off radiation too. */
    boolean gearRadiates();

    /** Whether radioactive items in chests and other containers count. */
    boolean containersRadiate();

    SourcesHurt sourcesHurt();
}
