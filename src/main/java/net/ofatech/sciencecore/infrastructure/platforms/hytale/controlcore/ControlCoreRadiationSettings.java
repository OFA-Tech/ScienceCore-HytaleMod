package net.ofatech.sciencecore.infrastructure.platforms.hytale.controlcore;

import net.ofatech.controlcore.api.Setting;
import net.ofatech.controlcore.api.SettingsApi;
import net.ofatech.controlcore.domain.model.settings.SettingDefinition;
import net.ofatech.controlcore.domain.model.settings.SettingType;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;

/** Our settings in ControlCore's registry, so they show in its panel and commands. */
public final class ControlCoreRadiationSettings implements RadiationSettings {

    private static final String MOD = "sciencecore";
    private static final String EVERYONE = "Everyone";
    private static final String WHERE_PVP = "Where PvP is on";
    private static final String ONLY_OWNER = "Only their owner";

    private final SettingsApi registry;
    private final Setting<Boolean> on;
    private final Setting<Boolean> kills;
    private final Setting<Double> pace;
    private final Setting<Double> fall;
    private final Setting<Double> speed;
    private final Setting<Double> length;
    private final Setting<Boolean> strong;
    private final Setting<Boolean> gear;
    private final Setting<Boolean> containers;
    private final Setting<String> hurt;

    public ControlCoreRadiationSettings(SettingsApi settings) {
        registry = settings;
        settings.setModName(MOD, text("mod_name", "ScienceCore"));
        Rules rules = Rules.DEFAULT;
        on = register(
                "radiation",
                SettingType.bool(),
                true,
                "Radiation",
                "Radiation gives players a dose and can make them sick. Off: doses wait and do nothing.");
        kills = register(
                "radiation-kills",
                SettingType.bool(),
                rules.deadly(),
                "Radiation can kill",
                "From 10 Gy the illness kills a player who is not treated. Off: it stops at 10% health.");
        // 108 is worked out from 0.67 mSv per day on Mars.
        // Source: NASA, "NASA Curiosity: First Mars Age Measurement and Human Exploration Help".
        pace = register(
                "radiation-pace",
                SettingType.decimal(1, 1000),
                rules.pace(),
                "Pace of slow radiation",
                "How many hours of a place's real radiation one hour played counts as. 1 is real time. Below 108 the bar never fills on Mars.");
        fall = register(
                "radiation-fall",
                SettingType.decimal(0, 100),
                rules.fall(),
                "Fall of the radiation bar",
                "How many mSv the game bar loses per hour played.");
        speed = register(
                "radiation-speed",
                SettingType.decimal(0.1, 10),
                rules.speed(),
                "Speed of quick radiation",
                "How fast strong sources give a dose. 1 is normal, 2 is twice as fast.");
        length = register(
                "radiation-length",
                SettingType.decimal(0.1, 10),
                rules.length(),
                "Length of the radiation sickness",
                "How long the sickness lasts. 1 is normal, 2 is twice as long.");
        strong = register(
                "radiation-sources",
                SettingType.bool(),
                true,
                "Radiation from items and blocks",
                "Radioactive items and blocks give a dose, also those of other mods. Off: none of them does, wherever they are. Places such as other planets still do.");
        gear = register(
                "radiation-gear",
                SettingType.bool(),
                false,
                "Thorium gear gives off radiation",
                "Hytale's thorium armor, tools and weapons give off radiation like its ore. Warning: whoever wears the armor then gets sick, and can't recover while wearing it. Off: only the ores and the bar do.");
        containers = register(
                "radiation-containers",
                SettingType.bool(),
                true,
                "Radiation from containers",
                "Radioactive items in chests and other containers give a dose to everybody nearby. Off: they give none while they are inside.");
        hurt = register(
                "radiation-hurt",
                SettingType.choice(EVERYONE, WHERE_PVP, ONLY_OWNER),
                EVERYONE,
                "Sources hurt",
                "Whom radioactive items and blocks give a dose. What players carry always counts for them. Where PvP is on: others only if the world has PvP on and neither their claim nor another mod protects them. Only their owner: nothing on the ground or in containers counts.");
    }

    @Override
    public boolean on() {
        return on.get();
    }

    @Override
    public boolean strongSources() {
        return strong.get();
    }

    @Override
    public Rules rules() {
        return new Rules(pace.get(), fall.get(), speed.get(), length.get(), kills.get());
    }

    @Override
    public boolean gearRadiates() {
        return gear.get();
    }

    @Override
    public boolean containersRadiate() {
        return containers.get();
    }

    @Override
    public SourcesHurt sourcesHurt() {
        return switch (hurt.get()) {
            case WHERE_PVP -> SourcesHurt.WHERE_PVP;
            case ONLY_OWNER -> SourcesHurt.ONLY_OWNER;
            default -> SourcesHurt.EVERYONE;
        };
    }

    private <T> Setting<T> register(String key, SettingType<T> type, T normal, String name, String description) {
        String id = "settings." + key.replace('-', '_');
        return registry.register(SettingDefinition.server(MOD, key, type, normal)
                        .named(text(id, name))
                        .describedAs(text(id + ".desc", description))
                        .inCategory(text("settings.category.radiation", "Radiation"))
                        .optionsKey(MOD + "." + id))
                .value();
    }

    /** The English text must match the English language file. */
    private static Text text(String key, String english) {
        return Text.key(MOD + "." + key, english);
    }
}
