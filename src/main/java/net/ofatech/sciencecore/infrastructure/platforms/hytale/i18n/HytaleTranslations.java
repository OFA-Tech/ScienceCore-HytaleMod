package net.ofatech.sciencecore.infrastructure.platforms.hytale.i18n;

import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import java.util.Optional;
import net.ofatech.sciencecore.domain.ports.system.Translations;

/** Our own texts, and Hytale's for everything else, such as the names of items. */
public final class HytaleTranslations implements Translations {

    private final Translations ours;

    public HytaleTranslations(Translations ours) {
        this.ours = ours;
    }

    @Override
    public Optional<String> lookup(String language, String key) {
        return ours.lookup(language, key)
                .or(() -> Optional.ofNullable(I18nModule.get()).map(module -> module.getMessage(language, key)));
    }
}
