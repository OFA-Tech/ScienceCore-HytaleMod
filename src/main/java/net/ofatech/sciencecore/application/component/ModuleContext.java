package net.ofatech.sciencecore.application.component;

import net.ofatech.sciencecore.api.ScienceCoreEvents;
import net.ofatech.sciencecore.domain.ports.command.CommandRegistrar;
import net.ofatech.sciencecore.domain.ports.game.Scheduler;
import net.ofatech.sciencecore.domain.ports.platform.Capabilities;
import net.ofatech.sciencecore.domain.ports.system.Log;

/** What a {@link FeatureModule} receives in its lifecycle hooks. */
public record ModuleContext(
        Capabilities capabilities, CommandRegistrar commands, ScienceCoreEvents events, Scheduler scheduler, Log log) {}
