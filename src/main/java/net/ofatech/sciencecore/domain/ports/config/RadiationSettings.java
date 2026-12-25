package net.ofatech.sciencecore.domain.ports.config;

import net.ofatech.sciencecore.domain.model.radiation.Rules;

/** What an admin has chosen, read again in every turn. */
public interface RadiationSettings {

    boolean on();

    Rules rules();
}
